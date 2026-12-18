package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CallDirection
import com.example.data.CallLog
import com.example.data.CallSession
import com.example.data.CallStatus
import com.example.data.CallType
import com.example.data.Channel
import com.example.data.ChannelPost
import com.example.data.ChatMessage
import com.example.data.ChatThread
import com.example.data.ChatType
import com.example.data.Community
import com.example.data.IceCandidateRecord
import com.example.data.MessageType
import com.example.data.MessagingRepository
import com.example.data.NotificationHelper
import com.example.data.ScheduledMessageItem
import com.example.data.StatusType
import com.example.data.StatusUpdate
import com.example.data.UiState
import com.example.data.UserPrivate
import com.example.data.UserPublic
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private data class SeenChatSnapshot(
    val updatedMs: Long,
    val lastSenderId: String,
    val lastType: String,
    val lastText: String,
)

class MessagingViewModel(
    private val appContext: Context,
    private val repository: MessagingRepository,
    val currentUserId: String,
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    private val _scheduledMessages = MutableStateFlow<List<ScheduledMessageItem>>(emptyList())
    val scheduledMessages: StateFlow<List<ScheduledMessageItem>> = _scheduledMessages.asStateFlow()

    private val _optimisticReadFingerprints = MutableStateFlow<Map<String, String>>(emptyMap())
    val optimisticReadFingerprints: StateFlow<Map<String, String>> = _optimisticReadFingerprints.asStateFlow()

    private val _incomingCall = MutableStateFlow<CallSession?>(null)
    val incomingCall: StateFlow<CallSession?> = _incomingCall.asStateFlow()

    private val dismissedCallIds = mutableSetOf<String>()
    private var activeCallSessionId: String? = null

    private val typingStateByChat = mutableMapOf<String, Boolean>()
    private val seenChatSnapshots = mutableMapOf<String, SeenChatSnapshot>()
    private var initialChatSnapshotProcessed = false
    private var isAppInForeground = true
    private var activeOpenChatId: String? = null

    fun setAppForeground(inForeground: Boolean) {
        isAppInForeground = inForeground
    }

    fun setOpenChatId(chatId: String?) {
        activeOpenChatId = chatId
    }

    fun setActiveCallSessionId(sessionId: String?) {
        activeCallSessionId = sessionId
        if (!sessionId.isNullOrBlank()) {
            NotificationHelper.cancelCallNotification(appContext, sessionId)
            if (_incomingCall.value?.id == sessionId) {
                _incomingCall.value = null
            }
        }
    }

    fun emitNotice(message: String) {
        _events.tryEmit(message)
    }

    fun chatMessageFingerprint(chat: ChatThread): String =
        "${chat.lastMessageSenderId}|${chat.lastMessageType}|${chat.lastMessageText}|${chat.updatedAt?.seconds ?: 0L}"

    fun markChatOpened(chat: ChatThread) {
        val fingerprint = chatMessageFingerprint(chat)
        val alreadyOptimistic = _optimisticReadFingerprints.value[chat.id] == fingerprint
        if (!alreadyOptimistic) {
            _optimisticReadFingerprints.value = _optimisticReadFingerprints.value + (chat.id to fingerprint)
        }
        NotificationHelper.cancelNotification(appContext, chat.id)
        if (chat.isUnreadFor(currentUserId)) {
            viewModelScope.launch {
                repository.markChatAsRead(chat.id)
            }
        }
    }

    private fun <T> Flow<T>.toUiStateFlow(
        tag: String,
        fallbackError: String,
        started: SharingStarted = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
    ): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "$tag stream error", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = started,
                initialValue = UiState.Loading,
            )

    val userPrivate: StateFlow<UiState<UserPrivate?>> =
        repository.observeUserPrivate(currentUserId)
            .toUiStateFlow("userPrivate", "Unable to load profile")

    val publicUsers: StateFlow<UiState<List<UserPublic>>> =
        repository.observePublicUsers()
            .toUiStateFlow("publicUsers", "Unable to load directory")

    val chats: StateFlow<UiState<List<ChatThread>>> =
        repository.observeChats(currentUserId)
            .toUiStateFlow("chats", "Unable to load chats", SharingStarted.Eagerly)

    init {
        viewModelScope.launch {
            chats.collect { state ->
                val list = (state as? UiState.Success)?.data ?: return@collect
                if (Firebase.auth.currentUser?.uid != currentUserId) return@collect
                if (!initialChatSnapshotProcessed) {
                    list.forEach { chat ->
                        seenChatSnapshots[chat.id] = SeenChatSnapshot(
                            updatedMs = chat.updatedAt?.toDate()?.time ?: 0L,
                            lastSenderId = chat.lastMessageSenderId,
                            lastType = chat.lastMessageType,
                            lastText = chat.lastMessageText,
                        )
                    }
                    initialChatSnapshotProcessed = true
                    return@collect
                }
                list.forEach { chat ->
                    val updatedMs = chat.updatedAt?.toDate()?.time ?: 0L
                    val prev = seenChatSnapshots[chat.id]
                    val currentSnapshot = SeenChatSnapshot(
                        updatedMs = updatedMs,
                        lastSenderId = chat.lastMessageSenderId,
                        lastType = chat.lastMessageType,
                        lastText = chat.lastMessageText,
                    )
                    val isNewTimestamp = prev == null || updatedMs > prev.updatedMs
                    val messageMetadataChanged = prev == null ||
                        prev.lastSenderId != currentSnapshot.lastSenderId ||
                        prev.lastType != currentSnapshot.lastType ||
                        prev.lastText != currentSnapshot.lastText
                    seenChatSnapshots[chat.id] = currentSnapshot

                    val shouldNotifyHere = !isAppInForeground || chat.id != activeOpenChatId
                    if (chat.id == activeOpenChatId && isAppInForeground && chat.isUnreadFor(currentUserId)) {
                        markChatOpened(chat)
                    }
                    if ((isNewTimestamp || messageMetadataChanged) &&
                        updatedMs > 0L &&
                        shouldNotifyHere &&
                        chat.lastMessageSenderId.isNotBlank() &&
                        chat.lastMessageSenderId != currentUserId &&
                        currentUserId !in chat.mutedBy &&
                        (prev != null || updatedMs > System.currentTimeMillis() - 60_000L)
                    ) {
                        val title = chat.resolveDisplayName(currentUserId)
                        NotificationHelper.showIncomingMessageNotification(
                            context = appContext,
                            chatId = chat.id,
                            chatTitle = title,
                            senderName = chat.lastMessageSenderName.ifBlank { title },
                            messageText = chat.lastMessageText,
                            memberUids = chat.memberUids,
                        )
                    }
                }
            }
        }

        // Observe incoming WebRTC call sessions
        viewModelScope.launch {
            repository.observeCallSessions(currentUserId)
                .catch { error ->
                    Log.w(TAG, "callSessions stream error", error)
                }
                .collect { sessions ->
                    if (Firebase.auth.currentUser?.uid != currentUserId) return@collect
                    val nowMs = System.currentTimeMillis()
                    val ringing = sessions.firstOrNull { session ->
                        session.calleeUid == currentUserId &&
                            CallStatus.fromRaw(session.status) == CallStatus.RINGING &&
                            session.id !in dismissedCallIds &&
                            session.id != activeCallSessionId &&
                            ((session.createdAt?.toDate()?.time ?: nowMs) > nowMs - 120_000L)
                    }
                    val prevIncoming = _incomingCall.value
                    _incomingCall.value = ringing
                    if (ringing != null && ringing.id != prevIncoming?.id && !isAppInForeground) {
                        NotificationHelper.showIncomingCallNotification(
                            context = appContext,
                            sessionId = ringing.id,
                            callerName = ringing.callerName,
                            isVideo = CallType.fromRaw(ringing.callType) == CallType.VIDEO,
                        )
                    } else if (prevIncoming != null && ringing == null) {
                        NotificationHelper.cancelCallNotification(appContext, prevIncoming.id)
                    }
                }
        }
    }

    val statuses: StateFlow<UiState<List<StatusUpdate>>> =
        repository.observeStatuses()
            .toUiStateFlow("statuses", "Unable to load status updates")

    val channels: StateFlow<UiState<List<Channel>>> =
        repository.observeChannels()
            .toUiStateFlow("channels", "Unable to load channels")

    val communities: StateFlow<UiState<List<Community>>> =
        repository.observeCommunities(currentUserId)
            .toUiStateFlow("communities", "Unable to load communities")

    val callLogs: StateFlow<UiState<List<CallLog>>> =
        repository.observeCallLogs(currentUserId)
            .toUiStateFlow("callLogs", "Unable to load call logs")

    private val messageFlows = mutableMapOf<String, StateFlow<UiState<List<ChatMessage>>>>()
    private val channelPostFlows = mutableMapOf<String, StateFlow<UiState<List<ChannelPost>>>>()

    fun messagesForChat(chatId: String): StateFlow<UiState<List<ChatMessage>>> {
        return messageFlows.getOrPut(chatId) {
            repository.observeMessages(chatId, currentUserId)
                .toUiStateFlow("messages/$chatId", "Unable to load messages")
        }
    }

    fun postsForChannel(channelId: String): StateFlow<UiState<List<ChannelPost>>> {
        return channelPostFlows.getOrPut(channelId) {
            repository.observeChannelPosts(channelId)
                .toUiStateFlow("posts/$channelId", "Unable to load channel posts")
        }
    }

    fun ensureInitialized(user: FirebaseUser) {
        viewModelScope.launch {
            repository.ensureUserInitialized(user).onFailure {
                _events.tryEmit(it.localizedMessage ?: "Account sync failed")
            }
        }
    }

    private fun currentDisplayName(): String {
        val state = userPrivate.value
        return (state as? UiState.Success)?.data?.displayName?.takeIf { it.isNotBlank() } ?: "You"
    }

    fun openDirectChat(peer: UserPublic, onOpened: (String) -> Unit) {
        viewModelScope.launch {
            repository.openOrCreateDirectChat(peer, currentDisplayName())
                .onSuccess(onOpened)
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not open chat") }
        }
    }

    fun createGroup(
        title: String,
        description: String,
        peers: List<UserPublic>,
        onCreated: (String) -> Unit,
    ) {
        viewModelScope.launch {
            repository.createGroupChat(title, description, peers, currentDisplayName(), ChatType.GROUP)
                .onSuccess(onCreated)
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not create group") }
        }
    }

    fun sendText(
        chat: ChatThread,
        text: String,
        replyTo: ChatMessage? = null,
        burnAfterRead: Boolean = false,
        effect: String? = null,
    ) {
        if (text.isBlank()) return
        typingStateByChat[chat.id] = false
        viewModelScope.launch {
            repository.sendMessage(
                chat = chat,
                senderName = currentDisplayName(),
                messageType = MessageType.TEXT,
                text = text,
                replyTo = replyTo,
                burnAfterRead = burnAfterRead,
                effect = effect,
            ).onFailure { _events.tryEmit(it.localizedMessage ?: "Message failed to send") }
        }
    }

    fun scheduleMessage(
        chat: ChatThread,
        text: String,
        delaySeconds: Long,
        burnAfterRead: Boolean = false,
        effect: String? = null,
    ) {
        if (text.isBlank()) return
        val id = "sched_${UUID.randomUUID().toString().take(8)}"
        val sendAt = System.currentTimeMillis() + (delaySeconds * 1000L)
        val item = ScheduledMessageItem(
            id = id,
            chatId = chat.id,
            text = text.trim(),
            sendAtMillis = sendAt,
            burnAfterRead = burnAfterRead,
            effect = effect,
        )
        _scheduledMessages.value = _scheduledMessages.value + item
        _events.tryEmit("Scheduled for ${delaySeconds}s from now")

        viewModelScope.launch {
            delay(delaySeconds * 1000L)
            val stillPending = _scheduledMessages.value.any { it.id == id }
            if (stillPending) {
                _scheduledMessages.value = _scheduledMessages.value.filterNot { it.id == id }
                repository.sendMessage(
                    chat = chat,
                    senderName = currentDisplayName(),
                    messageType = MessageType.TEXT,
                    text = item.text,
                    burnAfterRead = item.burnAfterRead,
                    effect = item.effect,
                )
            }
        }
    }

    fun sendScheduledNow(chat: ChatThread, item: ScheduledMessageItem) {
        _scheduledMessages.value = _scheduledMessages.value.filterNot { it.id == item.id }
        sendText(chat, item.text, burnAfterRead = item.burnAfterRead, effect = item.effect)
    }

    fun cancelScheduledMessage(id: String) {
        _scheduledMessages.value = _scheduledMessages.value.filterNot { it.id == id }
    }

    fun sendSplitBill(chat: ChatThread, title: String, totalAmount: Double) {
        if (title.isBlank() || totalAmount <= 0.0) return
        viewModelScope.launch {
            repository.sendMessage(
                chat = chat,
                senderName = currentDisplayName(),
                messageType = MessageType.SPLIT_BILL,
                text = title.trim(),
                splitTotal = totalAmount,
            ).onFailure { _events.tryEmit(it.localizedMessage ?: "Could not send split bill") }
        }
    }

    fun toggleSplitBillPaid(chatId: String, message: ChatMessage) {
        viewModelScope.launch {
            repository.toggleSplitBillPaid(chatId, message)
        }
    }

    fun pinMessageToChat(chatId: String, message: ChatMessage?) {
        viewModelScope.launch {
            repository.pinMessageToChat(chatId, message).onSuccess {
                _events.tryEmit(if (message == null) "Pinned message removed" else "Message pinned to chat top")
            }
        }
    }

    fun sendImage(chat: ChatThread, caption: String, dataUrl: String, replyTo: ChatMessage? = null) {
        viewModelScope.launch {
            repository.sendMessage(
                chat = chat,
                senderName = currentDisplayName(),
                messageType = MessageType.IMAGE,
                text = caption,
                mediaData = dataUrl,
                replyTo = replyTo,
            ).onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to send photo") }
        }
    }

    fun sendVoiceNote(
        chat: ChatThread,
        dataUrl: String?,
        durationSec: Long,
        waveform: List<Long>,
        replyTo: ChatMessage? = null,
    ) {
        viewModelScope.launch {
            repository.sendMessage(
                chat = chat,
                senderName = currentDisplayName(),
                messageType = MessageType.AUDIO,
                text = "Voice message",
                mediaData = dataUrl,
                mediaDurationSec = durationSec,
                waveform = waveform,
                replyTo = replyTo,
            ).onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to send voice note") }
        }
    }

    fun sendPoll(chat: ChatThread, question: String, options: List<String>) {
        if (question.isBlank() || options.size < 2) return
        viewModelScope.launch {
            repository.sendMessage(
                chat = chat,
                senderName = currentDisplayName(),
                messageType = MessageType.POLL,
                text = question,
                pollQuestion = question,
                pollOptions = options,
            ).onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to send poll") }
        }
    }

    fun sendLocation(chat: ChatThread, locationName: String, latitude: Double, longitude: Double) {
        viewModelScope.launch {
            repository.sendMessage(
                chat = chat,
                senderName = currentDisplayName(),
                messageType = MessageType.LOCATION,
                text = locationName,
                locationName = locationName,
                latitude = latitude,
                longitude = longitude,
            ).onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to share location") }
        }
    }

    fun sendDocument(chat: ChatThread, docTitle: String) {
        viewModelScope.launch {
            repository.sendMessage(
                chat = chat,
                senderName = currentDisplayName(),
                messageType = MessageType.DOCUMENT,
                text = docTitle,
            ).onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to share document") }
        }
    }

    fun forwardMessage(targetChat: ChatThread, original: ChatMessage) {
        viewModelScope.launch {
            repository.sendMessage(
                chat = targetChat,
                senderName = currentDisplayName(),
                messageType = MessageType.fromRaw(original.messageType),
                text = original.text,
                mediaData = original.mediaData,
                mediaDurationSec = original.mediaDurationSec,
                waveform = original.waveform,
                pollQuestion = original.pollQuestion,
                pollOptions = original.pollOptions,
                locationName = original.locationName,
                latitude = original.latitude,
                longitude = original.longitude,
                forwarded = true,
            ).onSuccess {
                _events.tryEmit("Message forwarded")
            }.onFailure {
                _events.tryEmit(it.localizedMessage ?: "Forward failed")
            }
        }
    }

    fun toggleReaction(chatId: String, message: ChatMessage, emoji: String) {
        viewModelScope.launch {
            repository.toggleReaction(chatId, message, emoji)
        }
    }

    fun toggleStar(chatId: String, message: ChatMessage) {
        viewModelScope.launch {
            repository.toggleStarMessage(chatId, message)
        }
    }

    fun votePoll(chatId: String, message: ChatMessage, optionIndex: Int) {
        viewModelScope.launch {
            repository.votePoll(chatId, message, optionIndex)
        }
    }

    fun markRead(chatId: String, message: ChatMessage) {
        viewModelScope.launch {
            repository.markMessageRead(chatId, message)
        }
    }

    fun editMessage(chatId: String, messageId: String, newText: String) {
        viewModelScope.launch {
            repository.editMessage(chatId, messageId, newText)
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Edit failed") }
        }
    }

    fun deleteForEveryone(chatId: String, messageId: String) {
        viewModelScope.launch {
            repository.deleteMessageForEveryone(chatId, messageId)
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Delete failed") }
        }
    }

    fun deleteForMe(chatId: String, message: ChatMessage) {
        viewModelScope.launch {
            repository.deleteMessageForMe(chatId, message)
        }
    }

    fun toggleChatFlag(chat: ChatThread, field: String) {
        viewModelScope.launch {
            repository.toggleChatFlag(chat, field)
        }
    }

    fun setDisappearingTimer(chatId: String, seconds: Long) {
        viewModelScope.launch {
            repository.setDisappearingTimer(chatId, seconds).onSuccess {
                _events.tryEmit(if (seconds == 0L) "Disappearing messages turned off" else "Disappearing messages updated")
            }
        }
    }

    fun setTyping(chatId: String, isTyping: Boolean) {
        if (typingStateByChat[chatId] == isTyping) return
        typingStateByChat[chatId] = isTyping
        viewModelScope.launch {
            repository.updateTypingStatus(chatId, isTyping).onFailure {
                typingStateByChat.remove(chatId)
            }
        }
    }

    fun postStatus(statusType: StatusType, text: String, bgHex: Long, mediaData: String? = null) {
        viewModelScope.launch {
            val profile = (userPrivate.value as? UiState.Success)?.data
            repository.postStatus(
                authorName = profile?.displayName ?: "You",
                authorPhotoUrl = profile?.photoUrl,
                statusType = statusType,
                text = text,
                backgroundColorHex = bgHex,
                mediaData = mediaData,
            ).onSuccess {
                _events.tryEmit("Status posted")
            }.onFailure {
                _events.tryEmit(it.localizedMessage ?: "Could not post status")
            }
        }
    }

    fun markStatusViewed(status: StatusUpdate) {
        viewModelScope.launch {
            repository.markStatusViewed(status)
        }
    }

    fun createChannel(name: String, description: String) {
        viewModelScope.launch {
            repository.createChannel(name, description)
                .onSuccess { _events.tryEmit("Channel created") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not create channel") }
        }
    }

    fun toggleFollowChannel(channel: Channel) {
        viewModelScope.launch {
            repository.toggleFollowChannel(channel)
        }
    }

    fun postToChannel(channelId: String, text: String) {
        viewModelScope.launch {
            repository.postToChannel(channelId, text)
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not publish post") }
        }
    }

    fun createCommunity(name: String, description: String, linkedGroupIds: List<String>) {
        viewModelScope.launch {
            repository.createCommunity(name, description, linkedGroupIds)
                .onSuccess { _events.tryEmit("Community created") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not create community") }
        }
    }

    fun logCall(
        peerUid: String,
        peerName: String,
        peerPhotoUrl: String?,
        callType: CallType,
        direction: CallDirection,
        durationSeconds: Long,
    ) {
        viewModelScope.launch {
            repository.logCall(peerUid, peerName, peerPhotoUrl, callType, direction, durationSeconds)
        }
    }

    fun observeCallSession(sessionId: String): Flow<CallSession?> =
        repository.observeCallSession(sessionId)

    fun observeCallCandidates(sessionId: String): Flow<List<IceCandidateRecord>> =
        repository.observeCallCandidates(sessionId, currentUserId)

    suspend fun createCallSession(
        sessionId: String,
        calleeUid: String,
        calleeName: String,
        calleePhotoUrl: String?,
        callType: CallType,
        offerSdp: String,
    ): Result<String> {
        val profile = (userPrivate.value as? UiState.Success)?.data
        val callerName = profile?.displayName?.takeIf { it.isNotBlank() }
            ?: Firebase.auth.currentUser?.displayName
            ?: "VerdeChat User"
        val callerPhoto = profile?.photoUrl ?: Firebase.auth.currentUser?.photoUrl?.toString()
        return repository.createCallSession(
            sessionId = sessionId,
            callerName = callerName,
            callerPhotoUrl = callerPhoto,
            calleeUid = calleeUid,
            calleeName = calleeName,
            calleePhotoUrl = calleePhotoUrl,
            callType = callType,
            offerSdp = offerSdp,
        )
    }

    suspend fun answerCallSession(sessionId: String, answerSdp: String): Result<Unit> =
        repository.answerCallSession(sessionId, answerSdp)

    suspend fun updateCallSessionStatus(sessionId: String, status: CallStatus): Result<Unit> =
        repository.updateCallSessionStatus(sessionId, status)

    suspend fun sendIceCandidate(
        sessionId: String,
        memberUids: List<String>,
        sdpMid: String,
        sdpMLineIndex: Int,
        candidate: String,
    ): Result<Unit> = repository.sendIceCandidate(sessionId, memberUids, sdpMid, sdpMLineIndex, candidate)

    fun declineIncomingCall(session: CallSession) {
        dismissedCallIds.add(session.id)
        _incomingCall.value = null
        NotificationHelper.cancelCallNotification(appContext, session.id)
        viewModelScope.launch {
            repository.updateCallSessionStatus(session.id, CallStatus.DECLINED)
            repository.logCall(
                peerUid = session.callerUid,
                peerName = session.callerName,
                peerPhotoUrl = session.callerPhotoUrl,
                callType = CallType.fromRaw(session.callType),
                direction = CallDirection.MISSED,
                durationSeconds = 0L,
            )
        }
    }

    fun dismissIncomingCallBanner(sessionId: String) {
        dismissedCallIds.add(sessionId)
        if (_incomingCall.value?.id == sessionId) {
            _incomingCall.value = null
        }
        NotificationHelper.cancelCallNotification(appContext, sessionId)
    }

    fun updateProfile(
        displayName: String? = null,
        about: String? = null,
        readReceipts: Boolean? = null,
        themeMode: String? = null,
        wallpaperId: String? = null,
    ) {
        viewModelScope.launch {
            repository.updateProfileAndSettings(displayName, about, readReceipts, themeMode, wallpaperId)
                .onSuccess { _events.tryEmit("Settings saved") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Update failed") }
        }
    }

    private companion object {
        const val TAG = "MessagingVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
