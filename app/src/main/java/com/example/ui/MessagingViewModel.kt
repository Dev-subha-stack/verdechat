package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminOverviewStats
import com.example.data.CallDirection
import com.example.data.CallLog
import com.example.data.CallSession
import com.example.data.CallStatus
import com.example.data.CallType
import com.example.data.FeatureFlagsConfig
import com.example.data.SystemStatusConfig
import com.example.data.Channel
import com.example.data.ChannelPost
import com.example.data.ChatMessage
import com.example.data.ChatRequestStatus
import com.example.data.ChatThread
import com.example.data.ChatType
import com.example.data.Community
import com.example.data.CustomChatList
import com.example.data.FeedbackCategory
import com.example.data.FeedbackReport
import com.example.data.FeedbackStatus
import com.example.data.IceCandidateRecord
import com.example.data.MediaHelper
import com.example.data.MediaPreviewDraft
import com.example.data.MediaUploadStatus
import com.example.data.MessageNotificationState
import com.example.data.MessageSearchHit
import com.example.data.MessageType
import com.example.data.PendingMediaUpload
import com.example.data.SavedSticker
import com.example.data.MessagingRepository
import com.example.data.NotificationHelper
import com.example.data.ScheduledMessageItem
import com.example.data.StatusType
import com.example.data.StatusUpdate
import com.example.data.UiState
import com.example.data.UserPrivate
import com.example.data.UserPublic
import com.example.data.VerdeAiClient
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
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

    private val _smartRepliesByChat = MutableStateFlow<Map<String, List<String>>>(emptyMap())
    val smartRepliesByChat: StateFlow<Map<String, List<String>>> = _smartRepliesByChat

    private val _smartRepliesLoadingChatId = MutableStateFlow<String?>(null)
    val smartRepliesLoadingChatId: StateFlow<String?> = _smartRepliesLoadingChatId

    private val _verdeAiThinkingChatIds = MutableStateFlow<Set<String>>(emptySet())
    val verdeAiThinkingChatIds: StateFlow<Set<String>> = _verdeAiThinkingChatIds

    private val smartRepliesCacheByChat = mutableMapOf<String, Pair<String, List<String>>>()
    private val summaryCacheByChat = mutableMapOf<String, Pair<String, String>>()
    private val lastAiMentionByChat = mutableMapOf<String, Pair<String, Long>>()
    private val cleaningExpiredMessageIds = java.util.Collections.synchronizedSet(mutableSetOf<String>())

    val scheduledMessages: StateFlow<List<ScheduledMessageItem>> =
        repository.observeScheduledMessages(currentUserId)
            .catch { error ->
                Log.w(TAG, "scheduledMessages stream error", error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = emptyList(),
            )

    val chatLists: StateFlow<List<CustomChatList>> =
        repository.observeChatLists(currentUserId)
            .catch { error ->
                Log.w(TAG, "chatLists stream error", error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList(),
            )

    val savedStickers: StateFlow<List<SavedSticker>> =
        repository.observeSavedStickers(currentUserId)
            .catch { error ->
                Log.w(TAG, "savedStickers stream error", error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList(),
            )

    val isAdmin: Boolean = repository.isCurrentUserAdmin()

    val myFeedbackReports: StateFlow<List<FeedbackReport>> =
        repository.observeMyFeedbackReports(currentUserId)
            .catch { error ->
                Log.w(TAG, "myFeedbackReports stream error", error)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList(),
            )

    val adminFeedbackReports: StateFlow<List<FeedbackReport>> =
        if (isAdmin) {
            repository.observeAllFeedbackReportsForAdmin()
                .catch { error ->
                    Log.w(TAG, "adminFeedbackReports stream error", error)
                    emit(emptyList())
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = emptyList(),
                )
        } else {
            MutableStateFlow(emptyList<FeedbackReport>()).asStateFlow()
        }

    val systemStatus: StateFlow<SystemStatusConfig> =
        repository.observeSystemStatus()
            .catch { error ->
                if (error is CancellationException) throw error
                emit(SystemStatusConfig())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = SystemStatusConfig(),
            )

    val featureFlags: StateFlow<FeatureFlagsConfig> =
        repository.observeFeatureFlags()
            .catch { error ->
                if (error is CancellationException) throw error
                emit(FeatureFlagsConfig())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.Eagerly,
                initialValue = FeatureFlagsConfig(),
            )

    private val _adminOverviewStats = MutableStateFlow<UiState<AdminOverviewStats>>(UiState.Loading)
    val adminOverviewStats: StateFlow<UiState<AdminOverviewStats>> = _adminOverviewStats.asStateFlow()

    private val dispatchingScheduledIds = mutableSetOf<String>()

    private val _optimisticReadFingerprints = MutableStateFlow<Map<String, String>>(emptyMap())
    val optimisticReadFingerprints: StateFlow<Map<String, String>> = _optimisticReadFingerprints.asStateFlow()

    private val _incomingCall = MutableStateFlow<CallSession?>(null)
    val incomingCall: StateFlow<CallSession?> = _incomingCall.asStateFlow()

    private val _downloadingProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val downloadingProgress: StateFlow<Map<String, Float>> = _downloadingProgress.asStateFlow()

    private val _pendingUploads = MutableStateFlow<List<PendingMediaUpload>>(emptyList())
    val pendingUploads: StateFlow<List<PendingMediaUpload>> = _pendingUploads.asStateFlow()

    private val uploadJobs = mutableMapOf<String, Job>()
    private val uploadChatThreads = mutableMapOf<String, ChatThread>()

    private val dismissedCallIds = mutableSetOf<String>()
    private var activeCallSessionId: String? = null

    private val typingStateByChat = mutableMapOf<String, Boolean>()
    private val seenChatSnapshots = mutableMapOf<String, SeenChatSnapshot>()
    private var initialChatSnapshotProcessed = false
    private var isAppInForeground = true
    private var activeOpenChatId: String? = null

    fun setAppForeground(inForeground: Boolean) {
        isAppInForeground = inForeground
        MessageNotificationState.isAppInForeground = inForeground
    }

    fun setOpenChatId(chatId: String?) {
        activeOpenChatId = chatId
        MessageNotificationState.activeOpenChatId = chatId
    }

    fun setActiveCallSessionId(sessionId: String?) {
        activeCallSessionId = sessionId
        MessageNotificationState.activeCallSessionId = sessionId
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

    private val chatsLimit = MutableStateFlow(50L)

    @OptIn(ExperimentalCoroutinesApi::class)
    val chats: StateFlow<UiState<List<ChatThread>>> =
        chatsLimit
            .flatMapLatest { limit -> repository.observeChats(currentUserId, limit) }
            .toUiStateFlow("chats", "Unable to load chats", SharingStarted.Eagerly)

    fun loadMoreChats() {
        val next = (chatsLimit.value + 50L).coerceAtMost(100L)
        if (next != chatsLimit.value) {
            chatsLimit.value = next
        }
    }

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
                        MessageNotificationState.markSeen(
                            appContext,
                            chat.id,
                            MessageNotificationState.snapshotKey(chat),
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
                    val sharedKey = MessageNotificationState.snapshotKey(chat)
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
                    val claimedShared = if (
                        (isNewTimestamp || messageMetadataChanged) &&
                        updatedMs > 0L &&
                        shouldNotifyHere &&
                        chat.lastMessageSenderId.isNotBlank() &&
                        chat.lastMessageSenderId != currentUserId &&
                        chat.lastMessageText != "This message was deleted" &&
                        currentUserId !in chat.mutedBy &&
                        (prev != null || updatedMs > System.currentTimeMillis() - 60_000L)
                    ) {
                        MessageNotificationState.tryClaimIncomingAlert(
                            context = appContext,
                            chatId = chat.id,
                            senderId = chat.lastMessageSenderId,
                            text = chat.lastMessageText,
                            timestampMs = updatedMs,
                            seenKey = sharedKey,
                        )
                    } else {
                        MessageNotificationState.markSeen(appContext, chat.id, sharedKey)
                        false
                    }
                    if (claimedShared) {
                        val title = chat.resolveDisplayName(currentUserId)
                        val isGroupChat = ChatType.fromRaw(chat.chatType) != ChatType.DIRECT
                        val usersList = (publicUsers.value as? UiState.Success)?.data.orEmpty()
                        val avatarUrl = if (isGroupChat) {
                            chat.avatarUrl
                        } else {
                            usersList.firstOrNull { it.userId == chat.lastMessageSenderId }?.photoUrl
                        }
                        if (chat.isPendingIncomingFor(currentUserId)) {
                            if (chat.requestIntroSent) {
                                NotificationHelper.showMessageRequestNotification(
                                    context = appContext,
                                    chatId = chat.id,
                                    senderName = title,
                                    timestampMs = updatedMs,
                                )
                            }
                        } else if (!chat.isDeclinedRequest()) {
                            NotificationHelper.showIncomingMessageNotification(
                                context = appContext,
                                chatId = chat.id,
                                chatTitle = title,
                                senderName = chat.lastMessageSenderName.ifBlank { title },
                                senderId = chat.lastMessageSenderId,
                                senderPhotoUrl = avatarUrl,
                                isGroup = isGroupChat,
                                messageText = NotificationHelper.formatMessagePreview(
                                    chat.lastMessageType,
                                    chat.lastMessageText,
                                ),
                                memberUids = chat.memberUids,
                                timestampMs = updatedMs,
                            )
                        }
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

        // Cloud-synced scheduled message dispatcher (fires due messages even across restarts)
        viewModelScope.launch {
            while (true) {
                delay(2_000L)
                val now = System.currentTimeMillis()
                val dueItems = scheduledMessages.value.filter { it.sendAtMillis <= now && it.id !in dispatchingScheduledIds }
                if (dueItems.isNotEmpty()) {
                    val activeChats = (chats.value as? UiState.Success)?.data.orEmpty()
                    dueItems.forEach { item ->
                        val targetChat = activeChats.firstOrNull { it.id == item.chatId } ?: return@forEach
                        dispatchingScheduledIds.add(item.id)
                        launch {
                            repository.deleteScheduledMessage(item.id)
                            repository.sendMessage(
                                chat = targetChat,
                                senderName = currentDisplayName(),
                                messageType = MessageType.TEXT,
                                text = item.text,
                                burnAfterRead = item.burnAfterRead,
                                effect = item.effect,
                            ).onFailure {
                                _events.tryEmit(it.localizedMessage ?: "Failed sending scheduled message")
                            }
                            dispatchingScheduledIds.remove(item.id)
                        }
                    }
                }
            }
        }

        // Purge any of the user's own statuses that have passed the 24-hour window
        viewModelScope.launch {
            while (true) {
                repository.purgeExpiredOwnStatuses(currentUserId)
                delay(15 * 60 * 1000L)
            }
        }
    }

    private var legacyStatusesLockedDown = false

    private fun computeAcceptedPeerUids(
        chatList: List<ChatThread>,
        blockedUids: Set<String>,
    ): Set<String> {
        val accepted = mutableSetOf<String>()
        val restricted = blockedUids.toMutableSet()
        chatList.forEach { chat ->
            if (ChatType.fromRaw(chat.chatType) != ChatType.DIRECT || chat.memberUids.size <= 1) {
                return@forEach
            }
            val peerUid = chat.memberUids.firstOrNull { it != currentUserId } ?: return@forEach
            when (chat.effectiveRequestStatus()) {
                ChatRequestStatus.ACCEPTED -> accepted.add(peerUid)
                ChatRequestStatus.PENDING, ChatRequestStatus.DECLINED -> restricted.add(peerUid)
            }
        }
        return accepted - restricted
    }

    val acceptedPeerUids: StateFlow<Set<String>> = combine(chats, userPrivate) { chatsState, privState ->
        val chatList = (chatsState as? UiState.Success)?.data.orEmpty()
        val blocked = (privState as? UiState.Success)?.data?.blockedUids.orEmpty().toSet()
        computeAcceptedPeerUids(chatList, blocked)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptySet(),
    )

    val statuses: StateFlow<UiState<List<StatusUpdate>>> =
        combine(
            repository.observeStatuses(currentUserId),
            acceptedPeerUids,
        ) { rawList, acceptedUids ->
            if (!legacyStatusesLockedDown && rawList.any { it.authorId == currentUserId && it.visibility == "PUBLIC" }) {
                legacyStatusesLockedDown = true
                viewModelScope.launch {
                    repository.lockDownLegacyPublicOwnStatuses(currentUserId, acceptedUids)
                }
            }
            rawList.filter { st ->
                st.authorId == currentUserId ||
                    (st.authorId in acceptedUids && currentUserId in st.allowedUids)
            }
        }.toUiStateFlow("statuses", "Unable to load status updates")

    private val channelsLimit = MutableStateFlow(30L)
    private val callLogsLimit = MutableStateFlow(50L)

    @OptIn(ExperimentalCoroutinesApi::class)
    val channels: StateFlow<UiState<List<Channel>>> =
        channelsLimit
            .flatMapLatest { limit -> repository.observeChannels(limit) }
            .toUiStateFlow("channels", "Unable to load channels")

    fun loadMoreChannels() {
        val next = (channelsLimit.value + 30L).coerceAtMost(120L)
        if (next != channelsLimit.value) {
            channelsLimit.value = next
        }
    }

    val communities: StateFlow<UiState<List<Community>>> =
        repository.observeCommunities(currentUserId)
            .toUiStateFlow("communities", "Unable to load communities")

    @OptIn(ExperimentalCoroutinesApi::class)
    val callLogs: StateFlow<UiState<List<CallLog>>> =
        callLogsLimit
            .flatMapLatest { limit -> repository.observeCallLogs(currentUserId, limit) }
            .toUiStateFlow("callLogs", "Unable to load call logs")

    fun loadMoreCallLogs() {
        val next = (callLogsLimit.value + 50L).coerceAtMost(200L)
        if (next != callLogsLimit.value) {
            callLogsLimit.value = next
        }
    }

    private val messageLimits = mutableMapOf<String, MutableStateFlow<Long>>()
    private val messageFlows = mutableMapOf<String, StateFlow<UiState<List<ChatMessage>>>>()
    private val channelPostFlows = mutableMapOf<String, StateFlow<UiState<List<ChannelPost>>>>()

    fun messageLimitForChat(chatId: String): StateFlow<Long> {
        return messageLimits.getOrPut(chatId) {
            MutableStateFlow(MessagingRepository.DEFAULT_MESSAGE_PAGE_SIZE)
        }.asStateFlow()
    }

    fun loadOlderMessages(chatId: String) {
        val limitFlow = messageLimits.getOrPut(chatId) {
            MutableStateFlow(MessagingRepository.DEFAULT_MESSAGE_PAGE_SIZE)
        }
        val next = (limitFlow.value + MessagingRepository.DEFAULT_MESSAGE_PAGE_SIZE).coerceAtMost(500L)
        if (next != limitFlow.value) {
            limitFlow.value = next
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun messagesForChat(chatId: String): StateFlow<UiState<List<ChatMessage>>> {
        return messageFlows.getOrPut(chatId) {
            val limitFlow = messageLimits.getOrPut(chatId) {
                MutableStateFlow(MessagingRepository.DEFAULT_MESSAGE_PAGE_SIZE)
            }
            limitFlow
                .flatMapLatest { limit ->
                    repository.observeMessages(chatId, currentUserId, limit)
                }
                .toUiStateFlow("messages/$chatId", "Unable to load messages")
        }
    }

    fun allStarredMessages(chatIds: List<String>): Flow<List<ChatMessage>> {
        if (chatIds.isEmpty()) return flowOf(emptyList())
        val flows = chatIds.distinct().take(25).map { messagesForChat(it) }
        return combine(flows) { states ->
            states.flatMap { state ->
                (state as? UiState.Success)?.data.orEmpty()
            }
                .filter { currentUserId in it.starredBy && !it.deletedForEveryone }
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
        }
    }

    fun globalSearchMessages(
        chats: List<ChatThread>,
        query: String,
    ): Flow<List<MessageSearchHit>> {
        val clean = query.trim().lowercase()
        val eligibleChats = chats.filter { !it.isPendingIncomingFor(currentUserId) && !it.isDeclinedRequest() }
        if (clean.length < 2 || eligibleChats.isEmpty()) return flowOf(emptyList())
        val titleById = eligibleChats.associate { it.id to it.resolveDisplayName(currentUserId) }
        val flows = eligibleChats.distinctBy { it.id }.take(25).map { chat ->
            messagesForChat(chat.id)
        }
        return combine(flows) { states ->
            states.flatMap { state ->
                (state as? UiState.Success)?.data.orEmpty()
            }
                .filter { msg ->
                    !msg.deletedForEveryone &&
                        MessageType.fromRaw(msg.messageType) != MessageType.SYSTEM &&
                        (msg.text.lowercase().contains(clean) ||
                            msg.senderName.lowercase().contains(clean) ||
                            msg.pollQuestion?.lowercase()?.contains(clean) == true ||
                            msg.locationName?.lowercase()?.contains(clean) == true)
                }
                .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                .take(40)
                .map { msg ->
                    MessageSearchHit(
                        chatId = msg.chatId,
                        chatTitle = titleById[msg.chatId] ?: "Chat",
                        message = msg,
                    )
                }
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
        val authUser = Firebase.auth.currentUser
        return (state as? UiState.Success)?.data?.displayName?.takeIf { it.isNotBlank() }
            ?: authUser?.displayName?.takeIf { it.isNotBlank() }
            ?: authUser?.email?.substringBefore('@')?.takeIf { it.isNotBlank() }
            ?: "You"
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
        avatarUrl: String? = null,
        editSettingsAdminsOnly: Boolean = false,
        sendMessagesAdminsOnly: Boolean = false,
        addMembersAdminsOnly: Boolean = false,
        approveNewMembers: Boolean = false,
        onCreated: (String) -> Unit,
    ) {
        viewModelScope.launch {
            repository.createGroupChat(
                title = title,
                description = description,
                memberPeers = peers,
                currentUserName = currentDisplayName(),
                chatType = ChatType.GROUP,
                avatarUrl = avatarUrl,
                editSettingsAdminsOnly = editSettingsAdminsOnly,
                sendMessagesAdminsOnly = sendMessagesAdminsOnly,
                addMembersAdminsOnly = addMembersAdminsOnly,
                approveNewMembers = approveNewMembers,
            )
                .onSuccess(onCreated)
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not create group") }
        }
    }

    fun updateGroupPermissions(
        chatId: String,
        editSettingsAdminsOnly: Boolean,
        sendMessagesAdminsOnly: Boolean,
        addMembersAdminsOnly: Boolean,
        approveNewMembers: Boolean,
    ) {
        viewModelScope.launch {
            repository.updateGroupPermissions(
                chatId = chatId,
                editSettingsAdminsOnly = editSettingsAdminsOnly,
                sendMessagesAdminsOnly = sendMessagesAdminsOnly,
                addMembersAdminsOnly = addMembersAdminsOnly,
                approveNewMembers = approveNewMembers,
            ).onFailure { _events.tryEmit(it.localizedMessage ?: "Could not update permissions") }
        }
    }

    fun updateGroupInfo(
        chatId: String,
        title: String,
        description: String,
        avatarUrl: String?,
        avatarChanged: Boolean,
    ) {
        viewModelScope.launch {
            repository.updateGroupInfo(
                chatId = chatId,
                title = title,
                description = description,
                avatarUrl = avatarUrl,
                avatarChanged = avatarChanged,
            )
                .onSuccess { _events.tryEmit("Group info updated") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not update group info") }
        }
    }

    fun addGroupMembers(chat: ChatThread, newPeers: List<UserPublic>) {
        if (newPeers.isEmpty()) return
        viewModelScope.launch {
            repository.addGroupMembers(chat.id, chat, newPeers, currentDisplayName())
                .onSuccess {
                    _events.tryEmit(
                        if (newPeers.size == 1) "Added ${newPeers.first().displayName}"
                        else "Added ${newPeers.size} participants"
                    )
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not add participants") }
        }
    }

    fun removeGroupMember(chat: ChatThread, targetUid: String, targetName: String) {
        viewModelScope.launch {
            repository.removeGroupMember(chat.id, chat, targetUid, targetName, currentDisplayName())
                .onSuccess { _events.tryEmit("Removed $targetName") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not remove participant") }
        }
    }

    fun toggleGroupAdmin(chat: ChatThread, targetUid: String, targetName: String, makeAdmin: Boolean) {
        viewModelScope.launch {
            repository.toggleGroupAdmin(chat.id, chat, targetUid, makeAdmin)
                .onSuccess {
                    _events.tryEmit(
                        if (makeAdmin) "$targetName is now an admin"
                        else "Dismissed $targetName as admin"
                    )
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not update admin role") }
        }
    }

    fun exitGroup(chat: ChatThread, onExited: () -> Unit) {
        viewModelScope.launch {
            repository.exitGroup(chat.id, chat, currentDisplayName())
                .onSuccess {
                    _events.tryEmit("You left ${chat.title}")
                    onExited()
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not exit group") }
        }
    }

    fun deleteGroup(chatId: String, title: String, onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteGroup(chatId)
                .onSuccess {
                    _events.tryEmit("Deleted $title")
                    onDeleted()
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not delete group") }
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
        val sendAt = System.currentTimeMillis() + (delaySeconds * 1000L)
        viewModelScope.launch {
            repository.saveScheduledMessage(
                chatId = chat.id,
                text = text.trim(),
                sendAtMillis = sendAt,
                burnAfterRead = burnAfterRead,
                effect = effect,
            ).onSuccess {
                _events.tryEmit("Scheduled for ${delaySeconds}s from now (cloud-synced)")
            }.onFailure {
                _events.tryEmit(it.localizedMessage ?: "Could not schedule message")
            }
        }
    }

    fun sendScheduledNow(chat: ChatThread, item: ScheduledMessageItem) {
        viewModelScope.launch {
            dispatchingScheduledIds.add(item.id)
            repository.deleteScheduledMessage(item.id)
            repository.sendMessage(
                chat = chat,
                senderName = currentDisplayName(),
                messageType = MessageType.TEXT,
                text = item.text,
                burnAfterRead = item.burnAfterRead,
                effect = item.effect,
            ).onFailure { _events.tryEmit(it.localizedMessage ?: "Message failed to send") }
            dispatchingScheduledIds.remove(item.id)
        }
    }

    fun cancelScheduledMessage(id: String) {
        viewModelScope.launch {
            repository.deleteScheduledMessage(id)
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not cancel scheduled message") }
        }
    }

    fun saveChatList(listId: String?, name: String, chatIds: List<String>) {
        viewModelScope.launch {
            repository.saveChatList(listId, name, chatIds)
                .onSuccess {
                    _events.tryEmit(if (listId.isNullOrBlank()) "List \"$name\" created" else "List \"$name\" updated")
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not save list") }
        }
    }

    fun deleteChatList(listId: String, name: String) {
        viewModelScope.launch {
            repository.deleteChatList(listId)
                .onSuccess { _events.tryEmit("Deleted list \"$name\"") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not delete list") }
        }
    }

    fun openIncomingCallFromNotification(
        sessionId: String,
        autoAnswer: Boolean,
        onAutoAnswer: (CallSession) -> Unit,
    ) {
        viewModelScope.launch {
            val session = repository.getCallSession(sessionId) ?: return@launch
            if (CallStatus.fromRaw(session.status) != CallStatus.RINGING) {
                NotificationHelper.cancelCallNotification(appContext, sessionId)
                return@launch
            }
            if (autoAnswer) {
                NotificationHelper.cancelCallNotification(appContext, sessionId)
                dismissedCallIds.add(sessionId)
                _incomingCall.value = null
                onAutoAnswer(session)
            } else {
                _incomingCall.value = session
            }
        }
    }

    fun sendSplitBill(chat: ChatThread, title: String, totalAmount: Double) {
        if (title.isBlank() || totalAmount <= 0.0) return
        typingStateByChat[chat.id] = false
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
        typingStateByChat[chat.id] = false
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

    fun sendGif(chat: ChatThread, caption: String, gifSource: String, replyTo: ChatMessage? = null) {
        typingStateByChat[chat.id] = false
        viewModelScope.launch {
            repository.sendMessage(
                chat = chat,
                senderName = currentDisplayName(),
                messageType = MessageType.GIF,
                text = caption,
                mediaData = gifSource,
                replyTo = replyTo,
            ).onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to send GIF") }
        }
    }

    fun sendSticker(
        chat: ChatThread,
        stickerSource: String,
        replyTo: ChatMessage? = null,
        label: String = "Sticker",
    ) {
        typingStateByChat[chat.id] = false
        viewModelScope.launch {
            repository.sendMessage(
                chat = chat,
                senderName = currentDisplayName(),
                messageType = MessageType.STICKER,
                text = "",
                mediaData = stickerSource,
                replyTo = replyTo,
            ).onSuccess {
                val knownExists = if (savedStickers.value.any { it.url == stickerSource.trim() }) true else null
                repository.recordStickerUsed(stickerSource, label, knownExists = knownExists)
            }.onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to send sticker") }
        }
    }

    fun toggleStickerFavorite(url: String, title: String, makeFavorite: Boolean) {
        viewModelScope.launch {
            val knownExists = if (savedStickers.value.any { it.url == url.trim() }) true else null
            repository.toggleStickerFavorite(url, title, makeFavorite, knownExists = knownExists)
                .onSuccess {
                    _events.tryEmit(
                        if (makeFavorite) "Sticker saved to Favorites" else "Removed from Favorite stickers"
                    )
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not update favorite sticker") }
        }
    }

    fun sendVideo(
        chat: ChatThread,
        caption: String,
        dataUrl: String,
        durationSec: Long,
        replyTo: ChatMessage? = null,
    ) {
        typingStateByChat[chat.id] = false
        viewModelScope.launch {
            repository.sendMessage(
                chat = chat,
                senderName = currentDisplayName(),
                messageType = MessageType.VIDEO,
                text = caption,
                mediaData = dataUrl,
                mediaDurationSec = durationSec,
                replyTo = replyTo,
            ).onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to send video") }
        }
    }

    fun sendMediaFromUri(
        context: Context,
        chat: ChatThread,
        caption: String,
        sourceUri: android.net.Uri,
        messageType: MessageType,
        durationSec: Long? = null,
        waveform: List<Long>? = null,
        replyTo: ChatMessage? = null,
        isHd: Boolean = false,
        onUploaded: (String) -> Unit = {},
        onProgress: (Float) -> Unit = {},
        onFinished: (Boolean, String?) -> Unit = { _, _ -> },
    ) {
        typingStateByChat[chat.id] = false
        viewModelScope.launch {
            repository.sendChunkedMediaMessage(
                context = context,
                chat = chat,
                senderName = currentDisplayName(),
                messageType = messageType,
                text = caption,
                sourceUri = sourceUri,
                replyTo = replyTo,
                mediaDurationSec = durationSec,
                waveform = waveform,
                isHd = isHd,
                onProgress = onProgress,
            ).onSuccess { msgId ->
                onUploaded(msgId)
                onFinished(true, null)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Failed to upload media"
                _events.tryEmit(msg)
                onFinished(false, msg)
            }
        }
    }

    /**
     * Enqueues one or more photos/videos immediately as optimistic chat bubbles and uploads
     * them sequentially in the background (viewModelScope) so switching chats never interrupts them.
     */
    fun enqueueMediaUploads(
        context: Context,
        chat: ChatThread,
        items: List<MediaPreviewDraft>,
        isHd: Boolean,
        replyTo: ChatMessage? = null,
        onUploaded: (String) -> Unit = {},
    ) {
        if (items.isEmpty()) return
        typingStateByChat[chat.id] = false
        val appCtx = context.applicationContext
        val newUploads = items.mapIndexed { idx, draft ->
            val type = if (draft.isVideo) MessageType.VIDEO else MessageType.IMAGE
            val sizeBytes = MediaHelper.getFileSizeBytes(appCtx, draft.uri)
            val fallbackName = if (draft.isVideo) "Video" else "Photo"
            PendingMediaUpload(
                id = "pending_${System.currentTimeMillis()}_${idx}_${draft.id.take(8)}",
                chatId = chat.id,
                uri = draft.uri,
                messageType = type,
                caption = draft.caption.trim(),
                displayName = fallbackName,
                sizeBytes = sizeBytes,
                replyTo = if (idx == 0) replyTo else null,
                isHd = isHd,
                progress = 0.04f,
                status = MediaUploadStatus.UPLOADING,
            )
        }
        newUploads.forEach { uploadChatThreads[it.id] = chat }
        _pendingUploads.value = _pendingUploads.value + newUploads
        newUploads.forEach { upload -> startUploadJob(appCtx, chat, upload, onUploaded) }
    }

    fun enqueueSingleMediaUpload(
        context: Context,
        chat: ChatThread,
        uri: android.net.Uri,
        messageType: MessageType,
        caption: String = "",
        durationSec: Long? = null,
        waveform: List<Long>? = null,
        replyTo: ChatMessage? = null,
        isHd: Boolean = false,
        onUploaded: (String) -> Unit = {},
    ) {
        typingStateByChat[chat.id] = false
        val appCtx = context.applicationContext
        val sizeBytes = MediaHelper.getFileSizeBytes(appCtx, uri)
        val upload = PendingMediaUpload(
            id = "pending_${System.currentTimeMillis()}_${java.util.UUID.randomUUID().toString().take(8)}",
            chatId = chat.id,
            uri = uri,
            messageType = messageType,
            caption = caption.trim(),
            displayName = when (messageType) {
                MessageType.AUDIO -> "Audio"
                MessageType.DOCUMENT -> "File"
                MessageType.VIDEO -> "Video"
                else -> "Photo"
            },
            sizeBytes = sizeBytes,
            durationSec = durationSec,
            waveform = waveform,
            replyTo = replyTo,
            isHd = isHd,
            progress = 0.04f,
            status = MediaUploadStatus.UPLOADING,
        )
        uploadChatThreads[upload.id] = chat
        _pendingUploads.value = _pendingUploads.value + upload
        viewModelScope.launch {
            val meta = MediaHelper.readUriMetadata(appCtx, uri, messageType)
            updatePendingUpload(upload.id) {
                it.copy(
                    displayName = meta.displayName,
                    sizeBytes = if (meta.sizeBytes > 0L) meta.sizeBytes else it.sizeBytes,
                    durationSec = it.durationSec ?: meta.durationSec,
                )
            }
        }
        startUploadJob(appCtx, chat, upload, onUploaded)
    }

    private fun startUploadJob(
        appCtx: Context,
        chat: ChatThread,
        upload: PendingMediaUpload,
        onUploaded: (String) -> Unit,
    ) {
        uploadJobs[upload.id]?.cancel()
        val job = viewModelScope.launch {
            repository.sendChunkedMediaMessage(
                context = appCtx,
                chat = chat,
                senderName = currentDisplayName(),
                messageType = upload.messageType,
                text = upload.caption,
                sourceUri = upload.uri,
                replyTo = upload.replyTo,
                mediaDurationSec = upload.durationSec,
                waveform = upload.waveform,
                isHd = upload.isHd,
                onProgress = { pct ->
                    updatePendingUpload(upload.id) {
                        it.copy(progress = pct.coerceIn(0.04f, 0.99f))
                    }
                },
            ).onSuccess { msgId ->
                onUploaded(msgId)
                updatePendingUpload(upload.id) {
                    it.copy(progress = 1f, committedMessageId = msgId)
                }
                // Brief handoff delay lets Firestore local snapshot insert the real bubble seamlessly
                delay(280L)
                _pendingUploads.value = _pendingUploads.value.filterNot { it.id == upload.id }
                uploadJobs.remove(upload.id)
                uploadChatThreads.remove(upload.id)
                if (activeOpenChatId != chat.id) {
                    val label = when (upload.messageType) {
                        MessageType.VIDEO -> "Video sent"
                        MessageType.AUDIO -> "Audio sent"
                        MessageType.DOCUMENT -> "File sent"
                        else -> "Photo sent"
                    }
                    _events.tryEmit("$label to ${chat.resolveDisplayName(currentUserId)}")
                }
            }.onFailure { err ->
                if (err is kotlinx.coroutines.CancellationException) throw err
                val msg = err.localizedMessage ?: "Upload failed"
                updatePendingUpload(upload.id) {
                    it.copy(
                        status = MediaUploadStatus.FAILED,
                        errorMessage = msg,
                    )
                }
                uploadJobs.remove(upload.id)
                _events.tryEmit(msg)
            }
        }
        uploadJobs[upload.id] = job
    }

    fun cancelPendingUpload(uploadId: String) {
        uploadJobs.remove(uploadId)?.cancel()
        uploadChatThreads.remove(uploadId)
        _pendingUploads.value = _pendingUploads.value.filterNot { it.id == uploadId }
    }

    fun retryPendingUpload(
        context: Context,
        uploadId: String,
        onUploaded: (String) -> Unit = {},
    ) {
        val target = _pendingUploads.value.firstOrNull { it.id == uploadId } ?: return
        val chat = uploadChatThreads[uploadId]
            ?: (chats.value as? UiState.Success)?.data?.firstOrNull { it.id == target.chatId }
            ?: return
        val reset = target.copy(
            status = MediaUploadStatus.UPLOADING,
            progress = 0.04f,
            errorMessage = null,
        )
        updatePendingUpload(uploadId) { reset }
        startUploadJob(context.applicationContext, chat, reset, onUploaded)
    }

    private fun updatePendingUpload(uploadId: String, transform: (PendingMediaUpload) -> PendingMediaUpload) {
        _pendingUploads.value = _pendingUploads.value.map { item ->
            if (item.id == uploadId) transform(item) else item
        }
    }

    fun downloadMedia(
        context: Context,
        message: ChatMessage,
        onCompleted: (String) -> Unit,
    ) {
        if (_downloadingProgress.value.containsKey(message.id)) return
        _downloadingProgress.value = _downloadingProgress.value + (message.id to 0.05f)
        viewModelScope.launch {
            val file = repository.downloadChunkedMediaAndPurgeIfDelivered(context, message) { progress ->
                _downloadingProgress.value = _downloadingProgress.value + (message.id to progress)
            }
            _downloadingProgress.value = _downloadingProgress.value - message.id
            if (file != null) {
                onCompleted(message.id)
                val remaining = message.memberUids.filter { it != message.senderId && it !in (message.mediaDownloadedBy + currentUserId) }
                if (remaining.isEmpty() && !message.mediaPurged) {
                    _events.tryEmit("Saved to device & cleared from cloud")
                }
            } else {
                _events.tryEmit(
                    if (message.mediaPurged) "Media was already delivered and cleared from cloud"
                    else "Unable to download media"
                )
            }
        }
    }

    fun sendVoiceNote(
        chat: ChatThread,
        dataUrl: String?,
        durationSec: Long,
        waveform: List<Long>,
        replyTo: ChatMessage? = null,
    ) {
        typingStateByChat[chat.id] = false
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

    fun sendPoll(
        chat: ChatThread,
        question: String,
        options: List<String>,
        allowMultiple: Boolean = false,
    ) {
        if (question.isBlank() || options.size < 2) return
        typingStateByChat[chat.id] = false
        viewModelScope.launch {
            repository.sendMessage(
                chat = chat,
                senderName = currentDisplayName(),
                messageType = MessageType.POLL,
                text = question,
                pollQuestion = question,
                pollOptions = options,
                pollAllowMultiple = allowMultiple,
            ).onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to send poll") }
        }
    }

    fun sendLocation(chat: ChatThread, locationName: String, latitude: Double, longitude: Double) {
        typingStateByChat[chat.id] = false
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
        typingStateByChat[chat.id] = false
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
        forwardMessages(listOf(targetChat), listOf(original))
    }

    fun forwardMessages(targetChats: List<ChatThread>, originals: List<ChatMessage>) {
        if (targetChats.isEmpty() || originals.isEmpty()) return
        viewModelScope.launch {
            var successCount = 0
            var failMessage: String? = null
            for (targetChat in targetChats) {
                for (original in originals) {
                    val res = repository.sendMessage(
                        chat = targetChat,
                        senderName = currentDisplayName(),
                        messageType = MessageType.fromRaw(original.messageType),
                        text = original.text,
                        mediaData = original.mediaData,
                        mediaDurationSec = original.mediaDurationSec,
                        waveform = original.waveform,
                        pollQuestion = original.pollQuestion,
                        pollOptions = original.pollOptions,
                        pollAllowMultiple = original.pollAllowMultiple,
                        locationName = original.locationName,
                        latitude = original.latitude,
                        longitude = original.longitude,
                        forwarded = true,
                    )
                    res.onSuccess { successCount += 1 }
                        .onFailure { failMessage = it.localizedMessage ?: "Forward failed" }
                }
            }
            if (successCount > 0) {
                val msgLabel = if (originals.size == 1) "Message" else "${originals.size} messages"
                val chatLabel = if (targetChats.size == 1) targetChats.first().resolveDisplayName(currentUserId) else "${targetChats.size} chats"
                _events.tryEmit("$msgLabel forwarded to $chatLabel")
            } else if (failMessage != null) {
                _events.tryEmit(failMessage)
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
        val chat = (chats.value as? UiState.Success)?.data?.firstOrNull { it.id == chatId }
        if (chat?.isPendingRequest() == true || chat?.isDeclinedRequest() == true) return
        viewModelScope.launch {
            repository.markMessageRead(chatId, message)
        }
    }

    fun acceptChatRequest(chat: ChatThread, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.acceptChatRequest(chat.id)
                .onSuccess {
                    val peerUid = chat.memberUids.firstOrNull { it != currentUserId }
                    if (!peerUid.isNullOrBlank()) {
                        repository.syncStatusAudienceForPeer(peerUid, add = true)
                    }
                    _events.tryEmit("Chat request accepted")
                    onDone()
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Unable to accept request") }
        }
    }

    fun declineChatRequest(chat: ChatThread, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.declineChatRequest(chat.id)
                .onSuccess {
                    val peerUid = chat.memberUids.firstOrNull { it != currentUserId }
                    if (!peerUid.isNullOrBlank()) {
                        repository.syncStatusAudienceForPeer(peerUid, add = false)
                    }
                    NotificationHelper.cancelNotification(appContext, chat.id)
                    _events.tryEmit("Request declined")
                    onDone()
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Unable to decline request") }
        }
    }

    fun blockAndDeclineRequest(chat: ChatThread, senderUid: String, senderName: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.blockAndDeclineRequest(chat.id, senderUid)
                .onSuccess {
                    repository.syncStatusAudienceForPeer(senderUid, add = false)
                    NotificationHelper.cancelNotification(appContext, chat.id)
                    _events.tryEmit("Blocked $senderName")
                    onDone()
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Unable to block user") }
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

    fun cleanupExpiredMessages(chat: ChatThread, allLoadedMessages: List<ChatMessage>) {
        if (chat.disappearingSeconds <= 0L) return
        val nowMs = System.currentTimeMillis()
        val expiryMs = chat.disappearingSeconds * 1000L
        val candidates = allLoadedMessages.filter { msg ->
            if (MessageType.fromRaw(msg.messageType) == MessageType.SYSTEM) return@filter false
            if (msg.id.isBlank()) return@filter false
            val sentAt = msg.createdAt?.toDate()?.time ?: return@filter false
            val isExpired = (nowMs - sentAt) >= expiryMs
            val key = "${chat.id}:${msg.id}"
            isExpired && key !in cleaningExpiredMessageIds &&
                (msg.senderId == currentUserId || currentUserId !in msg.deletedForUids)
        }
        if (candidates.isEmpty()) return
        val keys = candidates.map { "${chat.id}:${it.id}" }
        cleaningExpiredMessageIds.addAll(keys)
        viewModelScope.launch {
            repository.cleanupExpiredMessages(chat, candidates, allLoadedMessages)
                .onFailure {
                    cleaningExpiredMessageIds.removeAll(keys.toSet())
                }
        }
    }

    fun clearSmartReplies(chatId: String) {
        _smartRepliesByChat.value = _smartRepliesByChat.value - chatId
    }

    fun generateSmartReplies(
        chat: ChatThread,
        messages: List<ChatMessage>,
        force: Boolean = false,
    ) {
        if (!VerdeAiClient.isConfigured()) return
        val recent = messages
            .filter { !it.deletedForEveryone && MessageType.fromRaw(it.messageType) != MessageType.SYSTEM }
            .takeLast(6)
        val latest = recent.lastOrNull() ?: return
        if (latest.senderId == currentUserId && !force) return

        // Serve cached replies instantly when the latest message hasn't changed
        val cached = smartRepliesCacheByChat[chat.id]
        if (!force && cached != null && cached.first == latest.id && cached.second.isNotEmpty()) {
            _smartRepliesByChat.value = _smartRepliesByChat.value + (chat.id to cached.second)
            return
        }
        if (_smartRepliesLoadingChatId.value == chat.id) return

        _smartRepliesLoadingChatId.value = chat.id

        val transcript = recent.joinToString("\n") { msg ->
            val speaker = if (msg.senderId == currentUserId) "Me" else msg.senderName.ifBlank { "Peer" }
            val body = msg.text.ifBlank { "[${msg.messageType.lowercase()}]" }.take(220)
            "$speaker: $body"
        }

        viewModelScope.launch {
            VerdeAiClient.generateSmartReplies(transcript)
                .onSuccess { replies ->
                    if (replies.isNotEmpty()) {
                        smartRepliesCacheByChat[chat.id] = latest.id to replies
                        _smartRepliesByChat.value = _smartRepliesByChat.value + (chat.id to replies)
                    }
                }
                .onFailure { err ->
                    if (force) {
                        _events.tryEmit(err.localizedMessage ?: "Couldn't generate smart replies")
                    }
                }
            if (_smartRepliesLoadingChatId.value == chat.id) {
                _smartRepliesLoadingChatId.value = null
            }
        }
    }

    fun summarizeChat(
        chat: ChatThread,
        messages: List<ChatMessage>,
        onResult: (Result<String>) -> Unit,
    ) {
        val visible = messages
            .filter { !it.deletedForEveryone && MessageType.fromRaw(it.messageType) != MessageType.SYSTEM }
            .takeLast(25)
        if (visible.isEmpty()) {
            onResult(Result.failure(IllegalStateException("There are no messages to summarize yet.")))
            return
        }
        val latestId = visible.last().id
        val cached = summaryCacheByChat[chat.id]
        if (cached != null && latestId.isNotBlank() && cached.first == latestId) {
            onResult(Result.success(cached.second))
            return
        }
        val transcript = visible.joinToString("\n") { msg ->
            val speaker = if (msg.senderId == currentUserId) "Me" else msg.senderName.ifBlank { "Member" }
            val body = msg.text.ifBlank { "[${msg.messageType.lowercase()}]" }.take(300)
            "$speaker: $body"
        }
        val chatTitle = chat.resolveDisplayName(currentUserId)
        viewModelScope.launch {
            val res = VerdeAiClient.summarizeConversation(chatTitle, transcript)
            res.onSuccess { summary ->
                if (latestId.isNotBlank() && summary.isNotBlank()) {
                    summaryCacheByChat[chat.id] = latestId to summary
                }
            }
            onResult(res)
        }
    }

    fun askVerdeAiInChat(
        chat: ChatThread,
        prompt: String,
        recentMessages: List<ChatMessage>,
    ) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) return
        if (!VerdeAiClient.isConfigured()) {
            _events.tryEmit("VerdeAI is temporarily unavailable right now.")
            return
        }
        if (chat.id in _verdeAiThinkingChatIds.value) return
        val now = System.currentTimeMillis()
        val normalized = cleanPrompt.lowercase()
        val lastCall = lastAiMentionByChat[chat.id]
        if (lastCall != null && lastCall.first == normalized && (now - lastCall.second) < 3_000L) return
        lastAiMentionByChat[chat.id] = normalized to now
        _verdeAiThinkingChatIds.value = _verdeAiThinkingChatIds.value + chat.id

        val transcript = recentMessages
            .filter { !it.deletedForEveryone && MessageType.fromRaw(it.messageType) != MessageType.SYSTEM }
            .takeLast(8)
            .joinToString("\n") { msg ->
                val speaker = when {
                    msg.effect == VerdeAiClient.VERDE_AI_EFFECT -> "VerdeAI"
                    msg.senderId == currentUserId -> currentDisplayName()
                    else -> msg.senderName.ifBlank { "Member" }
                }
                val body = msg.text.ifBlank { "[${msg.messageType.lowercase()}]" }.take(260)
                "$speaker: $body"
            }

        val chatTitle = chat.resolveDisplayName(currentUserId)
        viewModelScope.launch {
            VerdeAiClient.answerMentionInChat(chatTitle, transcript, cleanPrompt)
                .onSuccess { reply ->
                    repository.sendMessage(
                        chat = chat,
                        senderName = currentDisplayName(),
                        messageType = MessageType.TEXT,
                        text = reply,
                        effect = VerdeAiClient.VERDE_AI_EFFECT,
                    ).onFailure {
                        _events.tryEmit(it.localizedMessage ?: "VerdeAI reply could not be posted")
                    }
                }
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "VerdeAI couldn't respond right now")
                }
            _verdeAiThinkingChatIds.value = _verdeAiThinkingChatIds.value - chat.id
        }
    }

    fun setTyping(chatId: String, isTyping: Boolean) {
        val chat = (chats.value as? UiState.Success)?.data?.firstOrNull { it.id == chatId }
        if (chat?.isPendingRequest() == true || chat?.isDeclinedRequest() == true) return
        if (typingStateByChat[chatId] == isTyping) return
        typingStateByChat[chatId] = isTyping
        viewModelScope.launch {
            repository.updateTypingStatus(chatId, isTyping).onFailure {
                typingStateByChat.remove(chatId)
            }
        }
    }

    fun postStatus(
        statusType: StatusType,
        text: String,
        bgHex: Long,
        mediaData: String? = null,
        song: MediaHelper.AudioTrackInfo? = null,
        audienceMode: String = "ALL",
        selectedUids: List<String> = emptyList(),
    ) {
        viewModelScope.launch {
            val profile = (userPrivate.value as? UiState.Success)?.data
            val currentChats = (chats.value as? UiState.Success)?.data.orEmpty()
            val accepted = computeAcceptedPeerUids(
                chatList = currentChats,
                blockedUids = profile?.blockedUids.orEmpty().toSet(),
            )
            val allowedUids = when (audienceMode) {
                "ONLY" -> (selectedUids.filter { it in accepted } + currentUserId).distinct()
                "EXCEPT" -> ((accepted - selectedUids.toSet()) + currentUserId).distinct()
                else -> (accepted + currentUserId).distinct()
            }
            repository.postStatus(
                authorName = currentDisplayName(),
                authorPhotoUrl = profile?.photoUrl,
                statusType = statusType,
                text = text,
                backgroundColorHex = bgHex,
                mediaData = mediaData,
                songData = song?.dataUrl,
                songTitle = song?.title,
                songArtist = song?.artist,
                songDurationSec = song?.durationSec,
                audienceMode = audienceMode,
                allowedUids = allowedUids,
            ).onSuccess {
                val msg = when (audienceMode) {
                    "ONLY" -> "Status shared with selected accepted contacts"
                    "EXCEPT" -> "Status posted with exclusions"
                    else -> "Status shared with accepted contacts"
                }
                _events.tryEmit(msg)
            }.onFailure {
                _events.tryEmit(it.localizedMessage ?: "Could not post status")
            }
        }
    }

    fun replyToStatus(status: StatusUpdate, replyText: String) {
        val cleanReply = replyText.trim()
        if (cleanReply.isEmpty() || status.authorId == currentUserId) return
        viewModelScope.launch {
            val users = (publicUsers.value as? UiState.Success)?.data.orEmpty()
            val peer = users.firstOrNull { it.userId == status.authorId }
                ?: UserPublic(
                    userId = status.authorId,
                    displayName = status.authorName.ifBlank { "VerdeChat User" },
                    photoUrl = status.authorPhotoUrl,
                )
            val myName = currentDisplayName()
            val chatId = repository.openOrCreateDirectChat(peer, myName)
                .getOrElse { err ->
                    _events.tryEmit(err.localizedMessage ?: "Could not send reply")
                    return@launch
                }
            val existingChat = (chats.value as? UiState.Success)?.data?.firstOrNull { it.id == chatId }
            val targetChat = existingChat ?: ChatThread(
                id = chatId,
                chatType = ChatType.DIRECT.name,
                title = peer.displayName,
                memberUids = listOf(currentUserId, peer.userId),
                adminUids = listOf(currentUserId, peer.userId),
                memberNames = mapOf(
                    currentUserId to myName,
                    peer.userId to peer.displayName,
                ),
            )
            val statusPreview = buildString {
                val stType = StatusType.fromRaw(status.statusType)
                val hasCaption = status.text.isNotBlank() && status.text != "Photo update" && status.text != "GIF update"
                val hasSong = !status.songTitle.isNullOrBlank()
                when (stType) {
                    StatusType.IMAGE -> append(if (hasCaption) "Photo: ${status.text}" else "Photo status")
                    StatusType.GIF -> append(if (hasCaption) "GIF: ${status.text}" else "GIF status")
                    else -> append(status.text.ifBlank { "Status update" })
                }
                if (hasSong) {
                    append(" • ♫ ${status.songTitle}")
                }
            }.take(180)
            val statusQuote = ChatMessage(
                id = "status_${status.id}",
                chatId = chatId,
                senderId = status.authorId,
                senderName = "${peer.displayName} • Status".take(80),
                messageType = MessageType.TEXT.name,
                text = statusPreview,
            )
            repository.sendMessage(
                chat = targetChat,
                senderName = myName,
                messageType = MessageType.TEXT,
                text = cleanReply,
                replyTo = statusQuote,
            ).onSuccess {
                _events.tryEmit("Reply sent to ${peer.displayName}")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Could not send reply")
            }
        }
    }

    fun markStatusViewed(status: StatusUpdate) {
        viewModelScope.launch {
            repository.markStatusViewed(status)
        }
    }

    fun toggleStatusReaction(status: StatusUpdate, emoji: String) {
        viewModelScope.launch {
            repository.toggleStatusReaction(status, emoji)
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not save reaction") }
        }
    }

    fun toggleStatusLike(status: StatusUpdate, liked: Boolean) {
        viewModelScope.launch {
            repository.toggleStatusLike(status, liked)
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not update like") }
        }
    }

    fun deleteStatus(statusId: String) {
        viewModelScope.launch {
            repository.deleteStatus(statusId)
                .onSuccess { _events.tryEmit("Status deleted") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not delete status") }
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

    fun createCommunity(
        name: String,
        description: String,
        linkedGroupIds: List<String>,
        avatarUrl: String? = null,
    ) {
        viewModelScope.launch {
            repository.createCommunity(name, description, linkedGroupIds, avatarUrl)
                .onSuccess { _events.tryEmit("Community created") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not create community") }
        }
    }

    fun updateCommunity(
        communityId: String,
        linkedGroupIds: List<String>? = null,
        announcementText: String? = null,
    ) {
        viewModelScope.launch {
            repository.updateCommunity(communityId, linkedGroupIds, announcementText)
                .onSuccess {
                    if (announcementText != null) _events.tryEmit("Announcement updated")
                    else _events.tryEmit("Community updated")
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not update community") }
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
        photoUrl: String? = null,
        clearPhoto: Boolean = false,
        accentColorId: String? = null,
        lastSeenVisibility: String? = null,
        onlineVisibility: String? = null,
    ) {
        viewModelScope.launch {
            repository.updateProfileAndSettings(
                displayName = displayName,
                about = about,
                readReceipts = readReceipts,
                themeMode = themeMode,
                wallpaperId = wallpaperId,
                photoUrl = photoUrl,
                clearPhoto = clearPhoto,
                accentColorId = accentColorId,
                lastSeenVisibility = lastSeenVisibility,
                onlineVisibility = onlineVisibility,
            )
                .onSuccess { _events.tryEmit("Settings saved") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Update failed") }
        }
    }

    fun toggleBlockUser(targetUid: String, displayName: String, block: Boolean) {
        viewModelScope.launch {
            repository.toggleBlockedUser(targetUid, block)
                .onSuccess {
                    if (block) {
                        repository.syncStatusAudienceForPeer(targetUid, add = false)
                    } else {
                        val currentChats = (chats.value as? UiState.Success)?.data.orEmpty()
                        val remainingBlocked = ((userPrivate.value as? UiState.Success)?.data?.blockedUids.orEmpty().toSet()) - targetUid
                        if (targetUid in computeAcceptedPeerUids(currentChats, remainingBlocked)) {
                            repository.syncStatusAudienceForPeer(targetUid, add = true)
                        }
                    }
                    _events.tryEmit(
                        if (block) "Blocked $displayName" else "Unblocked $displayName"
                    )
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not update block list") }
        }
    }

    fun updateCustomAvatar(photoDataUrl: String?, resetToGoogle: Boolean = false) {
        viewModelScope.launch {
            val targetPhoto = if (resetToGoogle) {
                Firebase.auth.currentUser?.photoUrl?.toString()?.take(1000)
            } else {
                photoDataUrl
            }
            repository.updateProfileAndSettings(
                photoUrl = targetPhoto,
                clearPhoto = targetPhoto.isNullOrBlank(),
            )
                .onSuccess {
                    _events.tryEmit(
                        if (resetToGoogle) "Profile photo reset" else "Profile photo updated"
                    )
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not update profile photo") }
        }
    }

    fun submitFeedback(
        category: FeedbackCategory,
        subject: String,
        message: String,
        appVersion: String,
        deviceInfo: String,
        onFinished: (Boolean, String?) -> Unit = { _, _ -> },
    ) {
        viewModelScope.launch {
            repository.submitFeedbackReport(
                category = category,
                subject = subject,
                message = message,
                userName = currentDisplayName(),
                appVersion = appVersion,
                deviceInfo = deviceInfo,
            ).onSuccess {
                _events.tryEmit("Thanks! Your ${category.label.lowercase()} was sent.")
                onFinished(true, null)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Failed to send feedback"
                _events.tryEmit(msg)
                onFinished(false, msg)
            }
        }
    }

    fun updateFeedbackStatus(
        reportId: String,
        status: FeedbackStatus,
        adminNote: String?,
    ) {
        viewModelScope.launch {
            repository.updateFeedbackReportStatus(reportId, status, adminNote)
                .onSuccess {
                    _events.tryEmit("Report marked ${status.label}")
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not update report") }
        }
    }

    fun deleteFeedbackReport(reportId: String) {
        viewModelScope.launch {
            repository.deleteFeedbackReport(reportId)
                .onSuccess { _events.tryEmit("Report deleted") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not delete report") }
        }
    }

    fun clearCallLogs() {
        viewModelScope.launch {
            repository.clearCallLogs()
                .onSuccess { count ->
                    _events.tryEmit(if (count > 0) "Call log cleared" else "Call log is already empty")
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Could not clear call log") }
        }
    }

    fun refreshAdminOverviewStats() {
        if (!isAdmin) return
        viewModelScope.launch {
            _adminOverviewStats.value = UiState.Loading
            repository.fetchAdminOverviewStats()
                .onSuccess { stats ->
                    _adminOverviewStats.value = UiState.Success(stats)
                }
                .onFailure { err ->
                    _adminOverviewStats.value = UiState.Error(err.localizedMessage ?: "Unable to load stats")
                }
        }
    }

    fun saveSystemStatus(config: SystemStatusConfig, onDone: (Boolean) -> Unit = {}) {
        if (!isAdmin) {
            onDone(false)
            return
        }
        viewModelScope.launch {
            repository.saveSystemStatus(config)
                .onSuccess {
                    _events.tryEmit("System settings saved")
                    onDone(true)
                }
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Could not save system settings")
                    onDone(false)
                }
        }
    }

    fun saveFeatureFlags(flags: FeatureFlagsConfig, onDone: (Boolean) -> Unit = {}) {
        if (!isAdmin) {
            onDone(false)
            return
        }
        viewModelScope.launch {
            repository.saveFeatureFlags(flags)
                .onSuccess {
                    _events.tryEmit("Feature switches updated")
                    onDone(true)
                }
                .onFailure { err ->
                    _events.tryEmit(err.localizedMessage ?: "Could not update feature switches")
                    onDone(false)
                }
        }
    }

    fun deleteChannelPostAsAdmin(channelId: String, postId: String) {
        if (!isAdmin) return
        viewModelScope.launch {
            repository.deleteChannelPostAsAdmin(channelId, postId)
                .onSuccess { _events.tryEmit("Public post removed") }
                .onFailure { err -> _events.tryEmit(err.localizedMessage ?: "Could not remove post") }
        }
    }

    fun deleteChannelAsAdmin(channelId: String, channelName: String, onDeleted: () -> Unit = {}) {
        if (!isAdmin) return
        viewModelScope.launch {
            repository.deleteChannelAsAdmin(channelId)
                .onSuccess {
                    _events.tryEmit("Channel \"$channelName\" removed")
                    refreshAdminOverviewStats()
                    onDeleted()
                }
                .onFailure { err -> _events.tryEmit(err.localizedMessage ?: "Could not remove channel") }
        }
    }

    private companion object {
        const val TAG = "MessagingVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
