package com.example.data

import android.content.Context
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Date
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class MessagingRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val appContext: Context? = null,
) {
    constructor(context: Context) : this(
        db = createConfiguredFirestore(context),
        auth = Firebase.auth,
        appContext = context.applicationContext,
    )

    companion object {
        const val DEFAULT_MESSAGE_PAGE_SIZE = 50L
        private const val STATUS_TTL_MS = 24L * 60L * 60L * 1000L
        private const val FIRESTORE_CACHE_SIZE_BYTES = 50L * 1024L * 1024L // 50 MB local disk cache

        private fun createConfiguredFirestore(context: Context): FirebaseFirestore {
            val instance = FirebaseFirestore.getInstance(
                context.applicationContext.getString(R.string.firestore_database_id)
            )
            try {
                val settings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(
                        PersistentCacheSettings.newBuilder()
                            .setSizeBytes(FIRESTORE_CACHE_SIZE_BYTES)
                            .build()
                    )
                    .build()
                instance.firestoreSettings = settings
            } catch (_: IllegalStateException) {
                // Instance already started; keep existing settings.
            } catch (_: Exception) {
            }
            return instance
        }
    }

    private val cleanupScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val purgedExpiredStatusIds = ConcurrentHashMap.newKeySet<String>()

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in before accessing Firestore.")
    }

    private fun <T> Flow<T>.wrapFirestoreFlow(path: String): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val uid = auth.currentUser?.uid
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && !uid.isNullOrBlank()) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
        throw error
    }

    suspend fun ensureUserInitialized(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        var currentPath = "users/$uid"
        return try {
            require(uid.isNotBlank()) { "UID must not be blank" }
            val chosenName = pendingSignUpDisplayName?.takeIf { it.isNotBlank() }
            pendingSignUpDisplayName = null
            val displayName = chosenName
                ?: user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore('@')?.takeIf { it.isNotBlank() }
                ?: "VerdeChat User"
            val photoUrl = user.photoUrl?.toString()?.take(1000)

            val privateRef = db.collection("users").document(uid)
            val publicRef = db.collection("users_public").document(uid)
            val selfChatRef = db.collection("chats").document("self_$uid")
            val (privateSnap, publicSnap, selfChatSnap) = coroutineScope {
                val privDeferred = async { privateRef.get().await() }
                val pubDeferred = async { publicRef.get().await() }
                val selfDeferred = async { selfChatRef.get().await() }
                Triple(privDeferred.await(), pubDeferred.await(), selfDeferred.await())
            }

            val batch = db.batch()
            var hasWrites = false

            if (!privateSnap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName.take(80),
                    "email" to user.email?.take(200),
                    "about" to "Hey there! I am using VerdeChat.",
                    "photoUrl" to photoUrl,
                    "readReceipts" to true,
                    "themeMode" to "SYSTEM",
                    "wallpaperId" to "doodle",
                    "accentColorId" to "emerald",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                batch.set(privateRef, payload)
                hasWrites = true
            } else if (photoUrl != null && privateSnap.getString("photoUrl").isNullOrBlank()) {
                batch.update(
                    privateRef,
                    mapOf(
                        "photoUrl" to photoUrl,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                hasWrites = true
            }

            if (!publicSnap.exists()) {
                val publicPayload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName.take(80),
                    "about" to "Hey there! I am using VerdeChat.",
                    "photoUrl" to photoUrl,
                    "discoverable" to true,
                    "online" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                batch.set(publicRef, publicPayload)
                hasWrites = true
            } else {
                val updates = mutableMapOf<String, Any>(
                    "online" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (photoUrl != null && publicSnap.getString("photoUrl").isNullOrBlank()) {
                    updates["photoUrl"] = photoUrl
                }
                batch.update(publicRef, updates)
                hasWrites = true
            }

            // Ensure WhatsApp's "Message Yourself" self-chat exists for instant real messaging
            if (!selfChatSnap.exists()) {
                val safeName = displayName.ifBlank { "VerdeChat User" }.take(80)
                val selfChatPayload = mapOf(
                    "chatType" to ChatType.DIRECT.name,
                    "title" to safeName,
                    "avatarUrl" to photoUrl?.take(245_000),
                    "createdBy" to uid,
                    "memberUids" to listOf(uid),
                    "adminUids" to listOf(uid),
                    "memberNames" to mapOf(uid to safeName),
                    "lastMessageText" to "Message yourself — notes, reminders, media",
                    "lastMessageType" to MessageType.TEXT.name,
                    "lastMessageSenderId" to uid,
                    "lastMessageSenderName" to safeName,
                    "lastMessageReadBy" to listOf(uid),
                    "archivedBy" to emptyList<String>(),
                    "pinnedBy" to listOf(uid),
                    "mutedBy" to emptyList<String>(),
                    "favoritedBy" to emptyList<String>(),
                    "typingUids" to emptyList<String>(),
                    "disappearingSeconds" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                batch.set(selfChatRef, selfChatPayload)
                hasWrites = true
            }

            if (hasWrites) {
                currentPath = "users/$uid (init batch)"
                batch.commit().await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Result.failure(e)
        }
    }

    fun observeUserPrivate(uid: String): Flow<UserPrivate?> = flow {
        val current = requireUserId()
        check(current == uid) { "Cross-user observation forbidden" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap -> snap.toObject(UserPrivate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(path)
        )
    }

    fun observePublicUsers(limit: Long = 100L): Flow<List<UserPublic>> = flow {
        requireUserId()
        val path = "users_public"
        emitAll(
            db.collection("users_public")
                .whereEqualTo("discoverable", true)
                .orderBy("displayName", Query.Direction.ASCENDING)
                .limit(limit.coerceIn(1L, 200L))
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserPublic::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayName.lowercase() }
                }
                .distinctUntilChanged()
                .wrapFirestoreFlow(path)
        )
    }

    fun observeChats(uid: String, limit: Long = 50L): Flow<List<ChatThread>> = flow {
        val current = requireUserId()
        check(current == uid) { "Cross-user chat query forbidden" }
        val path = "chats"
        emitAll(
            db.collection("chats")
                .whereArrayContains("memberUids", uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(limit.coerceIn(1L, 100L))
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<ChatThread> { uid in it.pinnedBy }
                                .thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .distinctUntilChanged()
                .wrapFirestoreFlow(path)
        )
    }

    fun observeMessages(
        chatId: String,
        uid: String,
        limit: Long = DEFAULT_MESSAGE_PAGE_SIZE,
    ): Flow<List<ChatMessage>> = flow {
        val current = requireUserId()
        check(current == uid) { "Cross-user message query forbidden" }
        val path = "chats/$chatId/messages"
        emitAll(
            db.collection("chats").document(chatId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit.coerceIn(1L, 500L))
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { uid !in it.deletedForUids }
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .distinctUntilChanged()
                .wrapFirestoreFlow(path)
        )
    }

    fun observeStatuses(uid: String? = auth.currentUser?.uid): Flow<List<StatusUpdate>> = flow {
        val currentUid = requireUserId()
        val effectiveUid = uid?.takeIf { it.isNotBlank() } ?: currentUid
        val path = "statuses"
        val cutoff = Timestamp(Date(System.currentTimeMillis() - STATUS_TTL_MS))

        val sharedFlow = db.collection("statuses")
            .whereArrayContains("allowedUids", effectiveUid)
            .whereGreaterThan("createdAt", cutoff)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(60L)
            .snapshots()
            .map { it.toObjects(StatusUpdate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { emit(emptyList()) }

        val ownFlow = db.collection("statuses")
            .whereEqualTo("authorId", effectiveUid)
            .whereGreaterThan("createdAt", cutoff)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(60L)
            .snapshots()
            .map { it.toObjects(StatusUpdate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { emit(emptyList()) }

        val clockTickerFlow = flow {
            while (true) {
                emit(System.currentTimeMillis())
                delay(30_000L)
            }
        }

        emitAll(
            combine(sharedFlow, ownFlow, clockTickerFlow) { shared, own, nowMs ->
                (shared + own)
                    .distinctBy { it.id }
                    .filter { st -> !st.isExpiredAt(nowMs) }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }.distinctUntilChanged()
        )
    }

    suspend fun purgeExpiredOwnStatuses(uid: String? = auth.currentUser?.uid) {
        val currentUid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return
        val effectiveUid = uid?.takeIf { it.isNotBlank() } ?: currentUid
        if (effectiveUid != currentUid) return
        val nowMs = System.currentTimeMillis()
        val cutoff = Timestamp(Date(nowMs - STATUS_TTL_MS))
        runCatching {
            val snap = db.collection("statuses")
                .whereEqualTo("authorId", currentUid)
                .whereLessThanOrEqualTo("createdAt", cutoff)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(200L)
                .get()
                .await()
            val docs = snap.toObjects(StatusUpdate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val expired = docs.filter { st ->
                st.id.isNotBlank() && purgedExpiredStatusIds.add(st.id)
            }
            if (expired.isNotEmpty()) {
                batchDeleteRefs(expired.map { db.document("statuses/${it.id}") })
                    .onFailure { expired.forEach { st -> purgedExpiredStatusIds.remove(st.id) } }
            }
        }
    }

    fun observeChannels(limit: Long = 30L): Flow<List<Channel>> = flow {
        requireUserId()
        val path = "channels"
        emitAll(
            db.collection("channels")
                .whereEqualTo("visibility", "PUBLIC")
                .orderBy("followerCount", Query.Direction.DESCENDING)
                .limit(limit.coerceIn(1L, 120L))
                .snapshots()
                .map { snap ->
                    snap.toObjects(Channel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .distinctUntilChanged()
                .wrapFirestoreFlow(path)
        )
    }

    fun observeChannelPosts(channelId: String, limit: Long = 50L): Flow<List<ChannelPost>> = flow {
        requireUserId()
        val path = "channels/$channelId/posts"
        emitAll(
            db.collection("channels").document(channelId).collection("posts")
                .whereEqualTo("visibility", "PUBLIC")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit.coerceIn(1L, 100L))
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChannelPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .distinctUntilChanged()
                .wrapFirestoreFlow(path)
        )
    }

    fun observeCommunities(uid: String, limit: Long = 50L): Flow<List<Community>> = flow {
        val current = requireUserId()
        check(current == uid) { "Cross-user community query forbidden" }
        val path = "communities"
        emitAll(
            db.collection("communities")
                .whereArrayContains("memberUids", uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(limit.coerceIn(1L, 100L))
                .snapshots()
                .map { snap ->
                    snap.toObjects(Community::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .distinctUntilChanged()
                .wrapFirestoreFlow(path)
        )
    }

    fun observeCallLogs(uid: String, limit: Long = 50L): Flow<List<CallLog>> = flow {
        val current = requireUserId()
        check(current == uid) { "Cross-user call query forbidden" }
        val path = "users/$uid/calls"
        emitAll(
            db.collection("users").document(uid).collection("calls")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit.coerceIn(1L, 200L))
                .snapshots()
                .map { snap ->
                    snap.toObjects(CallLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .distinctUntilChanged()
                .wrapFirestoreFlow(path)
        )
    }

    suspend fun openOrCreateDirectChat(
        peer: UserPublic,
        currentUserName: String,
    ): Result<String> {
        val path = "chats"
        return try {
            val myUid = requireUserId()
            if (peer.userId == myUid) {
                val safeName = currentUserName.ifBlank { peer.displayName }.ifBlank { "You" }
                ensureSelfChatExists(myUid, safeName, peer.photoUrl)
                return Result.success("self_$myUid")
            }
            val sorted = listOf(myUid, peer.userId).sorted()
            val chatId = "dm_${sorted[0].take(20)}_${sorted[1].take(20)}"
            val chatRef = db.collection("chats").document(chatId)
            val alreadyExists = try {
                chatRef.get().await().exists()
            } catch (e: FirebaseFirestoreException) {
                // Strict allow get denies reading missing non-self chat documents
                if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) false else throw e
            }
            if (!alreadyExists) {
                val payload = mapOf(
                    "chatType" to ChatType.DIRECT.name,
                    "title" to peer.displayName.take(100),
                    "createdBy" to myUid,
                    "memberUids" to listOf(myUid, peer.userId),
                    "adminUids" to listOf(myUid, peer.userId),
                    "memberNames" to mapOf(
                        myUid to currentUserName.take(80),
                        peer.userId to peer.displayName.take(80),
                    ),
                    "lastMessageText" to "Send a message to start a chat request",
                    "lastMessageType" to MessageType.TEXT.name,
                    "lastMessageSenderId" to myUid,
                    "lastMessageSenderName" to currentUserName.take(80),
                    "lastMessageReadBy" to listOf(myUid),
                    "archivedBy" to emptyList<String>(),
                    "pinnedBy" to emptyList<String>(),
                    "mutedBy" to emptyList<String>(),
                    "favoritedBy" to emptyList<String>(),
                    "typingUids" to emptyList<String>(),
                    "disappearingSeconds" to 0L,
                    "requestStatus" to ChatRequestStatus.PENDING.name,
                    "requestedBy" to myUid,
                    "requestRecipientUid" to peer.userId,
                    "requestIntroSent" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                db.collection("chats").document(chatId).set(payload).await()
            }
            Result.success(chatId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createGroupChat(
        title: String,
        description: String,
        memberPeers: List<UserPublic>,
        currentUserName: String,
        chatType: ChatType = ChatType.GROUP,
        avatarUrl: String? = null,
        editSettingsAdminsOnly: Boolean = false,
        sendMessagesAdminsOnly: Boolean = false,
        addMembersAdminsOnly: Boolean = false,
        approveNewMembers: Boolean = false,
        communityId: String? = null,
    ): Result<String> {
        val chatId = "grp_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "chats/$chatId"
        return try {
            val myUid = requireUserId()
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "Group name cannot be empty" }
            val memberUids = (listOf(myUid) + memberPeers.map { it.userId }).distinct().take(50)
            val memberNames = buildMap {
                put(myUid, currentUserName.take(80))
                memberPeers.forEach { put(it.userId, it.displayName.take(80)) }
            }
            val payload = mapOf(
                "chatType" to chatType.name,
                "title" to cleanTitle,
                "description" to description.trim().take(300).ifBlank { null },
                "avatarUrl" to avatarUrl?.take(245_000),
                "createdBy" to myUid,
                "memberUids" to memberUids,
                "adminUids" to listOf(myUid),
                "memberNames" to memberNames,
                "lastMessageText" to "$currentUserName created group \"$cleanTitle\"",
                "lastMessageType" to MessageType.SYSTEM.name,
                "lastMessageSenderId" to myUid,
                "lastMessageSenderName" to currentUserName.take(80),
                "lastMessageReadBy" to listOf(myUid),
                "archivedBy" to emptyList<String>(),
                "pinnedBy" to emptyList<String>(),
                "mutedBy" to emptyList<String>(),
                "favoritedBy" to emptyList<String>(),
                "typingUids" to emptyList<String>(),
                "disappearingSeconds" to 0L,
                "editSettingsAdminsOnly" to editSettingsAdminsOnly,
                "sendMessagesAdminsOnly" to sendMessagesAdminsOnly,
                "addMembersAdminsOnly" to addMembersAdminsOnly,
                "approveNewMembers" to approveNewMembers,
                "communityId" to communityId?.take(128),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            db.collection("chats").document(chatId).set(payload).await()
            Result.success(chatId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        chat: ChatThread,
        senderName: String,
        messageType: MessageType,
        text: String,
        mediaData: String? = null,
        mediaDurationSec: Long? = null,
        waveform: List<Long>? = null,
        replyTo: ChatMessage? = null,
        pollQuestion: String? = null,
        pollOptions: List<String>? = null,
        pollAllowMultiple: Boolean = false,
        locationName: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        forwarded: Boolean = false,
        burnAfterRead: Boolean = false,
        effect: String? = null,
        splitTotal: Double? = null,
    ): Result<Unit> {
        val msgId = "m_${UUID.randomUUID().toString().replace("-", "").take(18)}"
        val path = "chats/${chat.id}/messages/$msgId"
        return try {
            val uid = requireUserId()
            val cleanSender = senderName.ifBlank { "You" }.take(80)
            val cleanText = text.trim().take(4000)
            require((mediaData?.length ?: 0) <= 895_000) { "Media exceeds cloud size limit. Please pick a smaller file." }
            val msgRef = db.collection("chats").document(chat.id).collection("messages").document(msgId)
            val replyPreview = replyTo?.let {
                when (MessageType.fromRaw(it.messageType)) {
                    MessageType.IMAGE -> "Photo"
                    MessageType.GIF -> "GIF"
                    MessageType.STICKER -> "Sticker"
                    MessageType.VIDEO -> "Video (${it.mediaDurationSec ?: 0}s)"
                    MessageType.AUDIO -> "Voice message (${it.mediaDurationSec ?: 0}s)"
                    MessageType.POLL -> "Poll: ${it.pollQuestion.orEmpty()}"
                    MessageType.LOCATION -> "Location: ${it.locationName.orEmpty()}"
                    MessageType.DOCUMENT -> "Document: ${it.text}"
                    MessageType.SPLIT_BILL -> "Split bill: ${it.text}"
                    else -> it.text
                }.take(180)
            }

            val safeMembers = (chat.memberUids + uid).filter { it.isNotBlank() }.distinct().take(50)
            val payload = mapOf(
                "chatId" to chat.id,
                "senderId" to uid,
                "senderName" to cleanSender,
                "memberUids" to safeMembers,
                "messageType" to messageType.name,
                "text" to cleanText,
                "mediaData" to mediaData,
                "mediaDurationSec" to mediaDurationSec?.coerceIn(0L, 3600L),
                "waveform" to waveform?.take(40),
                "replyToMessageId" to replyTo?.id?.takeIf { it.isNotBlank() },
                "replyToSenderName" to replyTo?.senderName?.take(80),
                "replyToPreview" to replyPreview,
                "reactions" to emptyMap<String, String>(),
                "starredBy" to emptyList<String>(),
                "readBy" to listOf(uid),
                "pollQuestion" to pollQuestion?.trim()?.take(300),
                "pollOptions" to pollOptions?.map { it.trim().take(80) }?.filter { it.isNotEmpty() }?.take(10),
                "pollVotes" to if (messageType == MessageType.POLL) emptyMap<String, String>() else null,
                "pollAllowMultiple" to if (messageType == MessageType.POLL) pollAllowMultiple else null,
                "locationName" to locationName?.trim()?.take(200),
                "latitude" to latitude,
                "longitude" to longitude,
                "forwarded" to forwarded,
                "edited" to false,
                "deletedForEveryone" to false,
                "burnAfterRead" to burnAfterRead,
                "effect" to effect?.take(30),
                "splitTotal" to splitTotal?.coerceIn(0.0, 1_000_000.0),
                "splitPaidUids" to if (messageType == MessageType.SPLIT_BILL) listOf(uid) else null,
                "deletedForUids" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            val previewSummary = when {
                burnAfterRead -> "Secret message"
                messageType == MessageType.IMAGE -> if (cleanText.isBlank()) "Photo" else "Photo: $cleanText"
                messageType == MessageType.GIF -> if (cleanText.isBlank()) "GIF" else "GIF: $cleanText"
                messageType == MessageType.STICKER -> "Sticker"
                messageType == MessageType.VIDEO -> if (cleanText.isBlank()) "Video (${mediaDurationSec ?: 0}s)" else "Video: $cleanText"
                messageType == MessageType.AUDIO -> "Voice message (${mediaDurationSec ?: 0}s)"
                messageType == MessageType.POLL -> "Poll: ${pollQuestion.orEmpty()}"
                messageType == MessageType.LOCATION -> "Location: ${locationName.orEmpty()}"
                messageType == MessageType.DOCUMENT -> "Document: $cleanText"
                messageType == MessageType.SPLIT_BILL -> "Split bill: $cleanText"
                else -> cleanText
            }.take(500)

            if (chat.isDeclinedRequest()) {
                return Result.failure(IllegalStateException("This message request was declined."))
            }
            if (chat.isPendingRequest()) {
                if (uid != chat.requestedBy) {
                    return Result.failure(IllegalStateException("Accept this message request before replying."))
                }
                if (chat.requestIntroSent) {
                    return Result.failure(IllegalStateException("Waiting for the recipient to accept your request."))
                }
                if (messageType != MessageType.TEXT) {
                    return Result.failure(IllegalStateException("Only one intro text message can be sent before acceptance."))
                }
            }

            val chatUpdates = mutableMapOf<String, Any>(
                "lastMessageText" to previewSummary,
                "lastMessageType" to messageType.name,
                "lastMessageSenderId" to uid,
                "lastMessageSenderName" to cleanSender,
                "lastMessageReadBy" to listOf(uid),
                "typingUids" to FieldValue.arrayRemove(uid),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (chat.isPendingRequest()) {
                chatUpdates["requestIntroSent"] = true
            }

            val batch = db.batch()
            batch.set(msgRef, payload)
            batch.update(
                db.collection("chats").document(chat.id),
                chatUpdates,
            )
            batch.commit().await()

            if (safeMembers.size > 1 && messageType != MessageType.SYSTEM && messageType != MessageType.CALL) {
                NotificationWorkScheduler.enqueueMessageNotify(appContext, chat.id, msgId)
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Store-and-forward chunked media relay:
     * - Saves a full copy locally on the sender's device immediately so sender always sees it.
     * - For multi-user chats, streams the file in ~400 KB raw chunks into
     *   `chats/{chatId}/messages/{messageId}/media_chunks/{chunk_XXXX}` (bypassing Firestore's 1 MB doc cap).
     * - For self-chat, skips uploading chunks to Firestore completely (zero cloud storage wasted).
     * - Commits only lightweight metadata (<2 KB) in the parent message document.
     */
    suspend fun sendChunkedMediaMessage(
        context: Context,
        chat: ChatThread,
        senderName: String,
        messageType: MessageType,
        text: String,
        sourceUri: Uri,
        replyTo: ChatMessage? = null,
        mediaDurationSec: Long? = null,
        waveform: List<Long>? = null,
        isHd: Boolean = false,
        onProgress: (Float) -> Unit = {},
    ): Result<String> = withContext(Dispatchers.IO) {
        val msgId = "m_${UUID.randomUUID().toString().replace("-", "").take(18)}"
        val path = "chats/${chat.id}/messages/$msgId"
        val uploadedChunkRefs = mutableListOf<com.google.firebase.firestore.DocumentReference>()
        try {
            val uid = requireUserId()
            if (chat.isPendingRequest() || chat.isDeclinedRequest()) {
                return@withContext Result.failure(
                    IllegalStateException("Only one intro text message can be sent before acceptance.")
                )
            }
            val cleanSender = senderName.ifBlank { "You" }.take(80)
            val meta = MediaHelper.readUriMetadata(context, sourceUri, messageType)
            val effectiveDuration = mediaDurationSec ?: meta.durationSec
            val effectiveFileName = meta.displayName.take(200)
            val effectiveMime = meta.mimeType.take(100)
            val cleanText = text.trim().ifBlank {
                if (messageType == MessageType.DOCUMENT) effectiveFileName else ""
            }.take(4000)

            onProgress(0.04f)
            val localFile = if (messageType == MessageType.IMAGE) {
                MediaHelper.compressImageForUpload(
                    context = context,
                    uri = sourceUri,
                    isHd = isHd,
                    messageId = msgId,
                    fileName = effectiveFileName,
                    mimeType = effectiveMime,
                )
            } else {
                MediaHelper.copyUriToLocalCache(
                    context = context,
                    uri = sourceUri,
                    messageId = msgId,
                    type = messageType,
                    fileName = effectiveFileName,
                    mimeType = effectiveMime,
                )
            } ?: return@withContext Result.failure(IllegalStateException("Could not read selected file."))

            val finalMime = if (messageType == MessageType.IMAGE && localFile.name.endsWith(".jpg", ignoreCase = true)) {
                "image/jpeg"
            } else {
                effectiveMime
            }
            val fileSizeBytes = localFile.length()
            val members = (chat.memberUids + uid).filter { it.isNotBlank() }.distinct().take(50)
            val hasRemoteRecipients = members.any { it != uid }
            val chunkCount: Int

            val msgRef = db.collection("chats").document(chat.id).collection("messages").document(msgId)
            val chunksCol = msgRef.collection("media_chunks")

            if (!hasRemoteRecipients) {
                // Self-chat: already saved on device, zero Firestore relay bytes needed
                chunkCount = 0
                onProgress(0.9f)
            } else {
                val rawChunkSize = MediaHelper.CHUNK_RAW_BYTES
                val totalChunks = ((fileSizeBytes + rawChunkSize - 1L) / rawChunkSize).toInt().coerceAtLeast(1)
                require(totalChunks <= 500) { "File exceeds maximum supported chunk limit." }

                val buffer = ByteArray(rawChunkSize)
                var chunkIndex = 0
                val maxChunksPerBatch = 8 // ~4.2 MB base64, safely below Firestore's 10 MB batch limit
                var chunkBatch = db.batch()
                var pendingInBatch = 0
                val pendingBatchRefs = mutableListOf<com.google.firebase.firestore.DocumentReference>()

                suspend fun flushChunkBatch() {
                    if (pendingInBatch == 0) return
                    chunkBatch.commit().await()
                    uploadedChunkRefs.addAll(pendingBatchRefs)
                    pendingBatchRefs.clear()
                    pendingInBatch = 0
                    chunkBatch = db.batch()
                    val frac = 0.08f + (chunkIndex.toFloat() / totalChunks.toFloat()) * 0.82f
                    onProgress(frac.coerceIn(0.08f, 0.9f))
                }

                FileInputStream(localFile).use { fis ->
                    while (true) {
                        var filled = 0
                        while (filled < rawChunkSize) {
                            val r = fis.read(buffer, filled, rawChunkSize - filled)
                            if (r <= 0) break
                            filled += r
                        }
                        if (filled <= 0) break
                        val b64 = Base64.encodeToString(buffer, 0, filled, Base64.NO_WRAP)
                        val chunkId = "c_${chunkIndex.toString().padStart(4, '0')}"
                        val chunkRef = chunksCol.document(chunkId)
                        val chunkPayload = mapOf(
                            "chatId" to chat.id,
                            "messageId" to msgId,
                            "senderId" to uid,
                            "memberUids" to members,
                            "chunkIndex" to chunkIndex,
                            "totalChunks" to totalChunks,
                            "data" to b64,
                            "createdAt" to FieldValue.serverTimestamp(),
                        )
                        chunkBatch.set(chunkRef, chunkPayload)
                        pendingBatchRefs.add(chunkRef)
                        pendingInBatch++
                        chunkIndex++
                        if (pendingInBatch >= maxChunksPerBatch) {
                            flushChunkBatch()
                        }
                    }
                }
                flushChunkBatch()
                chunkCount = chunkIndex
            }

            val replyPreview = replyTo?.let {
                when (MessageType.fromRaw(it.messageType)) {
                    MessageType.IMAGE -> "Photo"
                    MessageType.GIF -> "GIF"
                    MessageType.STICKER -> "Sticker"
                    MessageType.VIDEO -> "Video (${it.mediaDurationSec ?: 0}s)"
                    MessageType.AUDIO -> "Voice message (${it.mediaDurationSec ?: 0}s)"
                    MessageType.POLL -> "Poll: ${it.pollQuestion.orEmpty()}"
                    MessageType.LOCATION -> "Location: ${it.locationName.orEmpty()}"
                    MessageType.DOCUMENT -> "Document: ${it.mediaFileName ?: it.text}"
                    MessageType.SPLIT_BILL -> "Split bill: ${it.text}"
                    else -> it.text
                }.take(180)
            }

            val payload = mapOf(
                "chatId" to chat.id,
                "senderId" to uid,
                "senderName" to cleanSender,
                "memberUids" to members,
                "messageType" to messageType.name,
                "text" to cleanText,
                "mediaChunkCount" to chunkCount,
                "mediaSizeBytes" to fileSizeBytes,
                "mediaMimeType" to finalMime,
                "mediaFileName" to effectiveFileName,
                "mediaDownloadedBy" to listOf(uid),
                "mediaPurged" to !hasRemoteRecipients,
                "mediaDurationSec" to effectiveDuration?.coerceIn(0L, 3600L),
                "waveform" to waveform?.take(40),
                "replyToMessageId" to replyTo?.id?.takeIf { it.isNotBlank() },
                "replyToSenderName" to replyTo?.senderName?.take(80),
                "replyToPreview" to replyPreview,
                "reactions" to emptyMap<String, String>(),
                "starredBy" to emptyList<String>(),
                "readBy" to listOf(uid),
                "forwarded" to false,
                "edited" to false,
                "deletedForEveryone" to false,
                "burnAfterRead" to false,
                "deletedForUids" to emptyList<String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }

            val previewSummary = when (messageType) {
                MessageType.IMAGE -> if (cleanText.isBlank()) "Photo" else "Photo: $cleanText"
                MessageType.VIDEO -> if (cleanText.isBlank()) "Video (${effectiveDuration ?: 0}s)" else "Video: $cleanText"
                MessageType.AUDIO -> "Voice message (${effectiveDuration ?: 0}s)"
                MessageType.DOCUMENT -> "Document: $effectiveFileName"
                else -> cleanText
            }.take(500)

            val batch = db.batch()
            batch.set(msgRef, payload)
            batch.update(
                db.collection("chats").document(chat.id),
                mapOf(
                    "lastMessageText" to previewSummary,
                    "lastMessageType" to messageType.name,
                    "lastMessageSenderId" to uid,
                    "lastMessageSenderName" to cleanSender,
                    "lastMessageReadBy" to listOf(uid),
                    "typingUids" to FieldValue.arrayRemove(uid),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()

            if (hasRemoteRecipients) {
                NotificationWorkScheduler.enqueueMessageNotify(appContext, chat.id, msgId)
            }

            onProgress(1f)
            Result.success(msgId)
        } catch (e: CancellationException) {
            // Best-effort batched cleanup of partially uploaded relay chunks
            if (uploadedChunkRefs.isNotEmpty()) {
                batchDeleteRefs(uploadedChunkRefs)
            }
            throw e
        } catch (e: Exception) {
            if (uploadedChunkRefs.isNotEmpty()) {
                batchDeleteRefs(uploadedChunkRefs)
            }
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Downloads a media message (either reassembling chunked relay docs or decoding legacy inline base64)
     * into device-local storage, records delivery in `mediaDownloadedBy`, and automatically deletes
     * the cloud chunks + inline `mediaData` once every non-sender recipient has downloaded it.
     */
    suspend fun downloadChunkedMediaAndPurgeIfDelivered(
        context: Context,
        message: ChatMessage,
        onProgress: (Float) -> Unit,
    ): File? = withContext(Dispatchers.IO) {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return@withContext null
        val type = MessageType.fromRaw(message.messageType)

        // Already cached locally? Ensure receipt/purge is synced and return right away.
        MediaHelper.findLocalMediaFile(context, message)?.let { existing ->
            onProgress(1f)
            cleanupScope.launch { markMediaDownloadedAndMaybePurge(message, uid) }
            return@withContext existing
        }

        val savedFile: File? = if (message.isChunkedMedia() && !message.mediaPurged) {
            val outFile = MediaHelper.getDownloadedMediaFile(
                context = context,
                messageId = message.id,
                type = type,
                fileName = message.mediaFileName,
                mimeType = message.mediaMimeType,
            )
            val tmpFile = File(outFile.parentFile, "${outFile.name}.part")
            try {
                onProgress(0.06f)
                val snap = db.collection("chats").document(message.chatId)
                    .collection("messages").document(message.id)
                    .collection("media_chunks")
                    .whereArrayContains("memberUids", uid)
                    .get()
                    .await()

                val chunks = snap.documents
                    .mapNotNull { doc -> doc.toObject(MediaChunk::class.java) }
                    .sortedBy { it.chunkIndex }

                if (chunks.isEmpty() || (message.mediaChunkCount > 0 && chunks.size < message.mediaChunkCount)) {
                    tmpFile.delete()
                    return@withContext null
                }

                FileOutputStream(tmpFile).use { fos ->
                    chunks.forEachIndexed { idx, chunk ->
                        val bytes = Base64.decode(chunk.data, Base64.DEFAULT)
                        fos.write(bytes)
                        val frac = 0.1f + ((idx + 1).toFloat() / chunks.size.toFloat()) * 0.85f
                        onProgress(frac.coerceIn(0.1f, 0.95f))
                    }
                    fos.flush()
                }
                if (outFile.exists()) outFile.delete()
                if (!tmpFile.renameTo(outFile)) {
                    tmpFile.copyTo(outFile, overwrite = true)
                    tmpFile.delete()
                }
                onProgress(1f)
                outFile
            } catch (e: CancellationException) {
                tmpFile.delete()
                throw e
            } catch (e: Exception) {
                tmpFile.delete()
                Log.w("MessagingRepository", "Chunked media download failed for ${message.id}", e)
                null
            }
        } else {
            // Legacy inline base64 or document placeholder fallback
            MediaHelper.downloadMediaToCache(context, message, onProgress)
        }

        if (savedFile != null && savedFile.exists() && savedFile.length() > 0L) {
            markMediaDownloadedAndMaybePurge(message, uid)
        }
        savedFile
    }

    private suspend fun markMediaDownloadedAndMaybePurge(message: ChatMessage, uid: String) {
        if (message.chatId.isBlank() || message.id.isBlank()) return
        val msgRef = db.collection("chats").document(message.chatId)
            .collection("messages").document(message.id)
        try {
            val updatedDownloadedBy = (message.mediaDownloadedBy + uid).distinct().take(50)
            val requiredRecipients = message.memberUids.filter { it != message.senderId }
            val allRecipientsDelivered = requiredRecipients.all { it in updatedDownloadedBy }

            if (allRecipientsDelivered && !message.mediaPurged) {
                // Delete all temporary cloud relay chunks in batches
                purgeMediaChunks(message.chatId, message.id, uid)
                val purgeUpdates = mutableMapOf<String, Any>(
                    "mediaDownloadedBy" to FieldValue.arrayUnion(uid),
                    "mediaPurged" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (!message.mediaData.isNullOrBlank()) {
                    purgeUpdates["mediaData"] = FieldValue.delete()
                }
                msgRef.update(purgeUpdates).await()
            } else if (uid !in message.mediaDownloadedBy) {
                msgRef.update(
                    mapOf(
                        "mediaDownloadedBy" to FieldValue.arrayUnion(uid),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("MessagingRepository", "Failed to record delivery/purge for ${message.id}", e)
        }
    }

    private suspend fun purgeMediaChunks(chatId: String, messageId: String, uid: String) {
        try {
            val snap = db.collection("chats").document(chatId)
                .collection("messages").document(messageId)
                .collection("media_chunks")
                .whereArrayContains("memberUids", uid)
                .get()
                .await()
            if (snap.isEmpty) return
            val docs = snap.documents
            var idx = 0
            while (idx < docs.size) {
                val batch = db.batch()
                val end = (idx + 400).coerceAtMost(docs.size)
                for (i in idx until end) {
                    batch.delete(docs[i].reference)
                }
                batch.commit().await()
                idx = end
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("MessagingRepository", "Failed to purge media chunks for $messageId", e)
        }
    }

    suspend fun toggleReaction(chatId: String, message: ChatMessage, emoji: String): Result<Unit> {
        val path = "chats/$chatId/messages/${message.id}"
        return try {
            val uid = requireUserId()
            val value: Any = if (message.reactions[uid] == emoji) {
                FieldValue.delete()
            } else {
                emoji
            }
            db.document(path).update(
                mapOf(
                    "reactions.$uid" to value,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleStarMessage(chatId: String, message: ChatMessage): Result<Unit> {
        val path = "chats/$chatId/messages/${message.id}"
        return try {
            val uid = requireUserId()
            val op = if (uid in message.starredBy) {
                FieldValue.arrayRemove(uid)
            } else {
                FieldValue.arrayUnion(uid)
            }
            db.document(path).update(
                mapOf(
                    "starredBy" to op,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun votePoll(chatId: String, message: ChatMessage, optionIndex: Int): Result<Unit> {
        val path = "chats/$chatId/messages/${message.id}"
        return try {
            val uid = requireUserId()
            val msgRef = db.document(path)
            db.runTransaction { txn ->
                val snap = txn.get(msgRef)
                if (!snap.exists()) return@runTransaction
                val rawVotes = snap.get("pollVotes") as? Map<*, *>
                val currentVotes = buildMap {
                    rawVotes?.forEach { (k, v) ->
                        if (k is String && v is String) put(k, v)
                    }
                }
                val allowMultiple = snap.getBoolean("pollAllowMultiple") ?: message.pollAllowMultiple
                val updatedVotes = togglePollVoteMap(
                    currentVotes = currentVotes,
                    uid = uid,
                    optionIndex = optionIndex,
                    allowMultiple = allowMultiple,
                )
                val myVote: Any = updatedVotes[uid] ?: FieldValue.delete()
                txn.update(
                    msgRef,
                    mapOf(
                        "pollVotes.$uid" to myVote,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markMessageRead(chatId: String, message: ChatMessage): Result<Unit> {
        val path = "chats/$chatId/messages/${message.id}"
        return try {
            val uid = requireUserId()
            if (uid in message.readBy) return Result.success(Unit)
            db.document(path).update(
                mapOf(
                    "readBy" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun editMessage(chatId: String, messageId: String, newText: String): Result<Unit> {
        val path = "chats/$chatId/messages/$messageId"
        return try {
            requireUserId()
            val clean = newText.trim().take(4000)
            require(clean.isNotEmpty()) { "Message cannot be empty" }
            db.document(path).update(
                mapOf(
                    "text" to clean,
                    "edited" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMessageForEveryone(chatId: String, messageId: String): Result<Unit> {
        val path = "chats/$chatId/messages/$messageId"
        return try {
            val uid = requireUserId()
            val chatRef = db.collection("chats").document(chatId)
            val chatUpdates = mutableMapOf<String, Any>()

            // Read chat metadata and latest message ID in parallel so we can commit atomically in one batch
            runCatching {
                val (chatSnap, msgsSnap) = coroutineScope {
                    val cDef = async { chatRef.get().await() }
                    val mDef = async {
                        chatRef.collection("messages")
                            .whereArrayContains("memberUids", uid)
                            .orderBy("createdAt", Query.Direction.DESCENDING)
                            .limit(1L)
                            .get()
                            .await()
                    }
                    cDef.await() to mDef.await()
                }
                if (chatSnap.getString("pinnedMessageId") == messageId) {
                    chatUpdates["pinnedMessageId"] = FieldValue.delete()
                    chatUpdates["pinnedMessagePreview"] = FieldValue.delete()
                }
                if (msgsSnap.documents.firstOrNull()?.id == messageId) {
                    chatUpdates["lastMessageText"] = "This message was deleted"
                    chatUpdates["lastMessageType"] = MessageType.TEXT.name
                }
            }.onFailure { syncErr ->
                if (syncErr is CancellationException) throw syncErr
                Log.w("MessagingRepository", "Failed to read chat preview before delete", syncErr)
            }

            val batch = db.batch()
            batch.update(
                db.document(path),
                mapOf(
                    "text" to "This message was deleted",
                    "deletedForEveryone" to true,
                    "messageType" to MessageType.TEXT.name,
                    "edited" to false,
                    "burnAfterRead" to false,
                    "mediaData" to FieldValue.delete(),
                    "mediaChunkCount" to FieldValue.delete(),
                    "mediaSizeBytes" to FieldValue.delete(),
                    "mediaMimeType" to FieldValue.delete(),
                    "mediaFileName" to FieldValue.delete(),
                    "mediaDownloadedBy" to FieldValue.delete(),
                    "mediaPurged" to FieldValue.delete(),
                    "mediaDurationSec" to FieldValue.delete(),
                    "waveform" to FieldValue.delete(),
                    "replyToMessageId" to FieldValue.delete(),
                    "replyToSenderName" to FieldValue.delete(),
                    "replyToPreview" to FieldValue.delete(),
                    "reactions" to emptyMap<String, String>(),
                    "starredBy" to emptyList<String>(),
                    "pollQuestion" to FieldValue.delete(),
                    "pollOptions" to FieldValue.delete(),
                    "pollVotes" to FieldValue.delete(),
                    "pollAllowMultiple" to FieldValue.delete(),
                    "locationName" to FieldValue.delete(),
                    "latitude" to FieldValue.delete(),
                    "longitude" to FieldValue.delete(),
                    "effect" to FieldValue.delete(),
                    "splitTotal" to FieldValue.delete(),
                    "splitPaidUids" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            if (chatUpdates.isNotEmpty()) {
                chatUpdates["updatedAt"] = FieldValue.serverTimestamp()
                batch.update(chatRef, chatUpdates)
            }
            batch.commit().await()

            // Remove any lingering relay chunks from Firestore so deleted media never wastes storage
            cleanupScope.launch { purgeMediaChunks(chatId, messageId, uid) }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMessageForMe(chatId: String, message: ChatMessage): Result<Unit> {
        val path = "chats/$chatId/messages/${message.id}"
        return try {
            val uid = requireUserId()
            db.document(path).update(
                mapOf(
                    "deletedForUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleChatFlag(chat: ChatThread, field: String): Result<Unit> {
        val path = "chats/${chat.id}"
        return try {
            val uid = requireUserId()
            val currentList = when (field) {
                "pinnedBy" -> chat.pinnedBy
                "archivedBy" -> chat.archivedBy
                "mutedBy" -> chat.mutedBy
                "favoritedBy" -> chat.favoritedBy
                else -> return Result.failure(IllegalArgumentException("Unsupported chat flag: $field"))
            }
            val op = if (uid in currentList) FieldValue.arrayRemove(uid) else FieldValue.arrayUnion(uid)
            db.document(path).update(
                mapOf(
                    field to op,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSplitBillPaid(chatId: String, message: ChatMessage): Result<Unit> {
        val path = "chats/$chatId/messages/${message.id}"
        return try {
            val uid = requireUserId()
            val op = if (uid in message.splitPaidUids) {
                FieldValue.arrayRemove(uid)
            } else {
                FieldValue.arrayUnion(uid)
            }
            db.document(path).update(
                mapOf(
                    "splitPaidUids" to op,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun pinMessageToChat(chatId: String, message: ChatMessage?): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            requireUserId()
            val updates = if (message == null) {
                mapOf(
                    "pinnedMessageId" to FieldValue.delete(),
                    "pinnedMessagePreview" to FieldValue.delete(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            } else {
                mapOf(
                    "pinnedMessageId" to message.id.take(128),
                    "pinnedMessagePreview" to message.text.ifBlank { message.messageType }.take(180),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            }
            db.document(path).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setDisappearingTimer(chatId: String, seconds: Long): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "disappearingSeconds" to seconds.coerceIn(0L, 7_776_000L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Auto-cleans expired disappearing messages while respecting Firestore rules:
     * - Messages sent by the current user are permanently deleted (+ media chunks purged).
     * - Messages sent by peers are hidden via deletedForUids so they never reappear.
     */
    suspend fun cleanupExpiredMessages(
        chat: ChatThread,
        expiredMessages: List<ChatMessage>,
        allLoadedMessages: List<ChatMessage>,
    ): Result<Int> {
        if (chat.disappearingSeconds <= 0L || expiredMessages.isEmpty()) return Result.success(0)
        val path = "chats/${chat.id}"
        return try {
            val uid = requireUserId()
            val batchTargets = expiredMessages
                .filter { MessageType.fromRaw(it.messageType) != MessageType.SYSTEM && it.id.isNotBlank() }
                .take(40)
            if (batchTargets.isEmpty()) return Result.success(0)

            val ownExpiredIds = mutableListOf<String>()
            val batch = db.batch()
            var ops = 0
            for (msg in batchTargets) {
                val msgRef = db.collection("chats").document(chat.id).collection("messages").document(msg.id)
                if (msg.senderId == uid) {
                    batch.delete(msgRef)
                    ownExpiredIds.add(msg.id)
                    ops++
                } else if (uid !in msg.deletedForUids) {
                    batch.update(
                        msgRef,
                        mapOf(
                            "deletedForUids" to FieldValue.arrayUnion(uid),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                    ops++
                }
            }
            if (ops > 0) {
                // Include stale chat list preview reset in the same atomic batch
                val expiredIds = batchTargets.map { it.id }.toSet()
                val newestLoaded = allLoadedMessages.lastOrNull {
                    MessageType.fromRaw(it.messageType) != MessageType.SYSTEM
                }
                if (newestLoaded != null && newestLoaded.id in expiredIds) {
                    batch.update(
                        db.document(path),
                        mapOf(
                            "lastMessageText" to "Disappearing messages cleared",
                            "lastMessageType" to MessageType.TEXT.name,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                batch.commit().await()
                ownExpiredIds.forEach { msgId ->
                    cleanupScope.launch { purgeMediaChunks(chat.id, msgId, uid) }
                }
            }
            Result.success(ops)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("MessagingRepository", "Failed to cleanup expired disappearing messages", e)
            Result.failure(e)
        }
    }

    suspend fun updateGroupPermissions(
        chatId: String,
        editSettingsAdminsOnly: Boolean,
        sendMessagesAdminsOnly: Boolean,
        addMembersAdminsOnly: Boolean,
        approveNewMembers: Boolean,
    ): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "editSettingsAdminsOnly" to editSettingsAdminsOnly,
                    "sendMessagesAdminsOnly" to sendMessagesAdminsOnly,
                    "addMembersAdminsOnly" to addMembersAdminsOnly,
                    "approveNewMembers" to approveNewMembers,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGroupInfo(
        chatId: String,
        title: String,
        description: String,
        avatarUrl: String?,
        avatarChanged: Boolean,
    ): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            requireUserId()
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "Group name cannot be empty" }
            val updates = mutableMapOf<String, Any>(
                "title" to cleanTitle,
                "description" to description.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (avatarChanged) {
                if (avatarUrl.isNullOrBlank()) {
                    updates["avatarUrl"] = FieldValue.delete()
                } else {
                    updates["avatarUrl"] = avatarUrl.take(250_000)
                }
            }
            db.document(path).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addGroupMembers(
        chatId: String,
        chat: ChatThread,
        newPeers: List<UserPublic>,
        actorName: String,
    ): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            val uid = requireUserId()
            val existingIds = chat.memberUids.distinct()
            val additions = newPeers.filter { it.userId.isNotBlank() && it.userId !in existingIds }
            if (additions.isEmpty()) return Result.success(Unit)
            val nextMembers = (existingIds + additions.map { it.userId }).distinct().take(50)
            val nextNames = chat.memberNames.toMutableMap().apply {
                additions.forEach { put(it.userId, it.displayName.take(80)) }
            }
            val batch = db.batch()
            batch.update(
                db.document(path),
                mapOf(
                    "memberUids" to nextMembers,
                    "memberNames" to nextNames,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            if (!chat.sendMessagesAdminsOnly || uid in chat.adminUids) {
                val addedLabel = additions.joinToString(", ") { it.displayName }
                val sysId = "msg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
                val sysPayload = mapOf(
                    "chatId" to chatId,
                    "senderId" to uid,
                    "senderName" to actorName.ifBlank { "Member" }.take(80),
                    "memberUids" to nextMembers,
                    "messageType" to MessageType.SYSTEM.name,
                    "text" to "$actorName added $addedLabel".take(500),
                    "reactions" to emptyMap<String, String>(),
                    "starredBy" to emptyList<String>(),
                    "readBy" to listOf(uid),
                    "forwarded" to false,
                    "edited" to false,
                    "deletedForEveryone" to false,
                    "deletedForUids" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                batch.set(db.document("$path/messages/$sysId"), sysPayload)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeGroupMember(
        chatId: String,
        chat: ChatThread,
        targetUid: String,
        targetName: String,
        actorName: String,
    ): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            val uid = requireUserId()
            val nextMembers = chat.memberUids.filter { it != targetUid }.distinct()
            if (nextMembers.isEmpty()) return Result.failure(IllegalStateException("Cannot remove the last member"))
            val nextAdmins = chat.adminUids.filter { it != targetUid }.distinct()
                .ifEmpty { listOf(nextMembers.first()) }
            val nextNames = chat.memberNames.toMutableMap().apply { remove(targetUid) }
            val batch = db.batch()
            batch.update(
                db.document(path),
                mapOf(
                    "memberUids" to nextMembers,
                    "adminUids" to nextAdmins,
                    "memberNames" to nextNames,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            if (!chat.sendMessagesAdminsOnly || uid in chat.adminUids) {
                val sysId = "msg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
                val sysPayload = mapOf(
                    "chatId" to chatId,
                    "senderId" to uid,
                    "senderName" to actorName.ifBlank { "Admin" }.take(80),
                    "memberUids" to nextMembers,
                    "messageType" to MessageType.SYSTEM.name,
                    "text" to "$actorName removed $targetName".take(500),
                    "reactions" to emptyMap<String, String>(),
                    "starredBy" to emptyList<String>(),
                    "readBy" to listOf(uid),
                    "forwarded" to false,
                    "edited" to false,
                    "deletedForEveryone" to false,
                    "deletedForUids" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                batch.set(db.document("$path/messages/$sysId"), sysPayload)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleGroupAdmin(
        chatId: String,
        chat: ChatThread,
        targetUid: String,
        makeAdmin: Boolean,
    ): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            requireUserId()
            val nextAdmins = if (makeAdmin) {
                (chat.adminUids + targetUid).distinct().take(20)
            } else {
                chat.adminUids.filter { it != targetUid }.distinct()
            }
            if (nextAdmins.isEmpty()) {
                return Result.failure(IllegalStateException("A group must keep at least one admin"))
            }
            db.document(path).update(
                mapOf(
                    "adminUids" to nextAdmins,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun exitGroup(
        chatId: String,
        chat: ChatThread,
        myName: String,
    ): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            val uid = requireUserId()
            val remainingMembers = chat.memberUids.filter { it != uid }.distinct()
            if (remainingMembers.isEmpty()) {
                db.document(path).delete().await()
                return Result.success(Unit)
            }
            val remainingAdmins = chat.adminUids.filter { it != uid }.distinct()
                .ifEmpty { listOf(remainingMembers.first()) }
            val nextNames = chat.memberNames.toMutableMap().apply { remove(uid) }
            val cleanName = myName.ifBlank { "Member" }.take(80)
            db.document(path).update(
                mapOf(
                    "memberUids" to remainingMembers,
                    "adminUids" to remainingAdmins,
                    "memberNames" to nextNames,
                    "lastMessageText" to "$cleanName left".take(500),
                    "lastMessageType" to MessageType.SYSTEM.name,
                    "lastMessageSenderId" to uid,
                    "lastMessageSenderName" to cleanName,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteGroup(chatId: String): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTypingStatus(chatId: String, isTyping: Boolean): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            val uid = requireUserId()
            db.document(path).update(
                mapOf(
                    "typingUids" to if (isTyping) FieldValue.arrayUnion(uid) else FieldValue.arrayRemove(uid),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun postStatus(
        authorName: String,
        authorPhotoUrl: String?,
        statusType: StatusType,
        text: String,
        backgroundColorHex: Long,
        mediaData: String? = null,
        songData: String? = null,
        songTitle: String? = null,
        songArtist: String? = null,
        songDurationSec: Long? = null,
        audienceMode: String = "ALL",
        allowedUids: List<String> = emptyList(),
    ): Result<Unit> {
        val statusId = "st_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "statuses/$statusId"
        return try {
            val uid = requireUserId()
            val mediaLen = mediaData?.length ?: 0
            val songLen = songData?.length ?: 0
            require(songLen <= 700_000) { "Selected song is too large. Please pick a shorter clip." }
            require(mediaLen + songLen <= 895_000) { "Status photo and song exceed cloud size limit. Please pick a shorter song clip." }
            val safeAvatarUrl = authorPhotoUrl?.take(245_000)?.takeIf {
                it.length + mediaLen + songLen <= 920_000
            }
            val cleanMode = if (audienceMode in listOf("ALL", "ONLY", "EXCEPT")) audienceMode else "ALL"
            // Never broadcast statuses publicly: always scope to explicit allowedUids (accepted contacts + author).
            val visibility = "PRIVATE"
            val cleanAllowed = (allowedUids.filter { it.isNotBlank() } + uid).distinct().take(200)
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to authorName.ifBlank { "You" }.take(80),
                "authorPhotoUrl" to safeAvatarUrl,
                "statusType" to statusType.name,
                "text" to text.trim().take(500),
                "backgroundColorHex" to backgroundColorHex,
                "mediaData" to mediaData,
                "songData" to songData,
                "songTitle" to songTitle?.trim()?.take(100)?.takeIf { it.isNotEmpty() },
                "songArtist" to songArtist?.trim()?.take(80)?.takeIf { it.isNotEmpty() },
                "songDurationSec" to songDurationSec?.coerceIn(0L, 600L),
                "visibility" to visibility,
                "audienceMode" to cleanMode,
                "allowedUids" to cleanAllowed,
                "viewedBy" to emptyList<String>(),
                "viewerTimestamps" to emptyMap<String, Long>(),
                "reactions" to emptyMap<String, String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            db.document(path).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Keeps the current user's active statuses in sync when a chat request is accepted,
     * declined, or a user is blocked/unblocked.
     */
    suspend fun syncStatusAudienceForPeer(peerUid: String, add: Boolean) {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return
        if (peerUid.isBlank() || peerUid == uid) return
        val nowMs = System.currentTimeMillis()
        runCatching {
            val snap = db.collection("statuses")
                .whereEqualTo("authorId", uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(60L)
                .get()
                .await()
            val docs = snap.toObjects(StatusUpdate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val batch = db.batch()
            var ops = 0
            docs.filter { it.id.isNotBlank() && !it.isExpiredAt(nowMs) }.forEach { st ->
                val updatedAllowed = if (add) {
                    if (st.audienceMode != "ALL") return@forEach
                    (st.allowedUids + uid + peerUid).distinct().take(200)
                } else {
                    if (peerUid !in st.allowedUids && st.visibility != "PUBLIC") return@forEach
                    ((st.allowedUids - peerUid) + uid).distinct().take(200)
                }
                if (updatedAllowed != st.allowedUids || st.visibility != "PRIVATE") {
                    batch.update(
                        db.document("statuses/${st.id}"),
                        mapOf(
                            "visibility" to "PRIVATE",
                            "allowedUids" to updatedAllowed,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                    ops++
                }
            }
            if (ops > 0) batch.commit().await()
        }.onFailure { err ->
            Log.w("MessagingRepo", "Failed syncing status audience for $peerUid", err)
        }
    }

    /**
     * One-time safety migration converting any active legacy PUBLIC statuses owned by [uid]
     * to PRIVATE scoped strictly to [acceptedPeerUids] + [uid].
     */
    suspend fun lockDownLegacyPublicOwnStatuses(uid: String, acceptedPeerUids: Set<String>) {
        val currentUid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return
        if (uid != currentUid) return
        val nowMs = System.currentTimeMillis()
        val cutoff = Timestamp(Date(nowMs - STATUS_TTL_MS))
        runCatching {
            val snap = db.collection("statuses")
                .whereEqualTo("authorId", currentUid)
                .whereEqualTo("visibility", "PUBLIC")
                .whereGreaterThan("createdAt", cutoff)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(60L)
                .get()
                .await()
            val docs = snap.toObjects(StatusUpdate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val batch = db.batch()
            var ops = 0
            docs.filter { it.id.isNotBlank() && !it.isExpiredAt(nowMs) }.forEach { st ->
                val lockedAllowed = (acceptedPeerUids + currentUid).distinct().take(200)
                batch.update(
                    db.document("statuses/${st.id}"),
                    mapOf(
                        "visibility" to "PRIVATE",
                        "allowedUids" to lockedAllowed,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                ops++
            }
            if (ops > 0) batch.commit().await()
        }.onFailure { err ->
            Log.w("MessagingRepo", "Failed locking down legacy public statuses", err)
        }
    }

    suspend fun markStatusViewed(status: StatusUpdate): Result<Unit> {
        val path = "statuses/${status.id}"
        return try {
            val uid = requireUserId()
            if (uid == status.authorId) return Result.success(Unit)
            if (uid in status.viewedBy && status.viewerTimestamps.containsKey(uid)) {
                return Result.success(Unit)
            }
            db.document(path).update(
                mapOf(
                    "viewedBy" to FieldValue.arrayUnion(uid),
                    "viewerTimestamps.$uid" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleStatusReaction(status: StatusUpdate, emoji: String): Result<Unit> {
        val path = "statuses/${status.id}"
        return try {
            val uid = requireUserId()
            val cleanEmoji = emoji.trim().take(16)
            require(cleanEmoji.isNotEmpty()) { "Emoji must not be empty" }
            val value: Any = if (status.reactions[uid] == cleanEmoji) {
                FieldValue.delete()
            } else {
                cleanEmoji
            }
            db.document(path).update(
                mapOf(
                    "reactions.$uid" to value,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleStatusLike(status: StatusUpdate, liked: Boolean): Result<Unit> {
        val path = "statuses/${status.id}"
        return try {
            val uid = requireUserId()
            val op: FieldValue = if (liked) FieldValue.arrayUnion(uid) else FieldValue.arrayRemove(uid)
            db.document(path).update(
                mapOf(
                    "likedBy" to op,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStatus(statusId: String): Result<Unit> {
        val path = "statuses/$statusId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createChannel(name: String, description: String): Result<Unit> {
        val channelId = "ch_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "channels/$channelId"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Channel name required" }
            val payload = mapOf(
                "ownerId" to uid,
                "name" to cleanName,
                "description" to description.trim().take(300),
                "visibility" to "PUBLIC",
                "followerUids" to listOf(uid),
                "followerCount" to 1L,
                "lastPostText" to "Channel created",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.document(path).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFollowChannel(channel: Channel): Result<Unit> {
        val path = "channels/${channel.id}"
        return try {
            val uid = requireUserId()
            val following = uid in channel.followerUids
            db.document(path).update(
                mapOf(
                    "followerUids" to if (following) FieldValue.arrayRemove(uid) else FieldValue.arrayUnion(uid),
                    "followerCount" to FieldValue.increment(if (following) -1L else 1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun postToChannel(channelId: String, text: String): Result<Unit> {
        val postId = "p_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "channels/$channelId/posts/$postId"
        return try {
            val uid = requireUserId()
            val clean = text.trim().take(2000)
            require(clean.isNotEmpty()) { "Post cannot be empty" }
            val batch = db.batch()
            batch.set(
                db.document(path),
                mapOf(
                    "channelId" to channelId,
                    "ownerId" to uid,
                    "text" to clean,
                    "visibility" to "PUBLIC",
                    "reactions" to emptyMap<String, String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                db.collection("channels").document(channelId),
                mapOf(
                    "lastPostText" to clean.take(500),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createCommunity(
        name: String,
        description: String,
        linkedGroupIds: List<String>,
        avatarUrl: String? = null,
    ): Result<String> {
        val commId = "cm_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "communities/$commId"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(100)
            require(cleanName.isNotEmpty()) { "Community name required" }
            val payload = mapOf(
                "ownerId" to uid,
                "name" to cleanName,
                "description" to description.trim().take(300),
                "memberUids" to listOf(uid),
                "linkedGroupIds" to linkedGroupIds.distinct().take(20),
                "announcementText" to "Welcome to $cleanName!",
                "avatarUrl" to avatarUrl?.take(245_000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            db.document(path).set(payload).await()
            Result.success(commId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCommunity(
        communityId: String,
        linkedGroupIds: List<String>? = null,
        announcementText: String? = null,
    ): Result<Unit> {
        val path = "communities/$communityId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (linkedGroupIds != null) {
                updates["linkedGroupIds"] = linkedGroupIds.distinct().take(20)
            }
            if (announcementText != null) {
                updates["announcementText"] = announcementText.trim().take(500)
            }
            db.document(path).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun logCall(
        peerUid: String,
        peerName: String,
        peerPhotoUrl: String?,
        callType: CallType,
        direction: CallDirection,
        durationSeconds: Long,
        postInChat: Boolean = (direction != CallDirection.INCOMING),
    ): Result<Unit> {
        val callId = "call_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        return try {
            val uid = requireUserId()
            val safePeerUid = peerUid.ifBlank { uid }.take(128)
            val safeDuration = durationSeconds.coerceIn(0L, 86400L)
            val path = "users/$uid/calls/$callId"
            val payload = mapOf(
                "userId" to uid,
                "peerUid" to safePeerUid,
                "peerName" to peerName.ifBlank { "Contact" }.take(80),
                "peerPhotoUrl" to peerPhotoUrl?.take(245_000),
                "callType" to callType.name,
                "direction" to direction.name,
                "durationSeconds" to safeDuration,
                "createdAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            val batch = db.batch()
            batch.set(db.document(path), payload)

            // Also add a WhatsApp-style call log bubble inside the direct chat thread (direct doc lookup)
            if (postInChat && safePeerUid != uid) {
                try {
                    val sorted = listOf(uid, safePeerUid).sorted()
                    val dmChatId = "dm_${sorted[0].take(20)}_${sorted[1].take(20)}"
                    val dmRef = db.collection("chats").document(dmChatId)
                    val directChatDoc = try {
                        dmRef.get().await().takeIf { it.exists() }
                    } catch (e: FirebaseFirestoreException) {
                        if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) null else throw e
                    }
                    if (directChatDoc != null) {
                        val chatId = directChatDoc.id
                        @Suppress("UNCHECKED_CAST")
                        val members = (directChatDoc.get("memberUids") as? List<String> ?: listOf(uid, safePeerUid)).distinct().take(50)
                        val senderName = auth.currentUser?.displayName?.takeIf { it.isNotBlank() }
                            ?: (directChatDoc.get("memberNames") as? Map<*, *>)?.get(uid) as? String
                            ?: "You"
                        val kindLabel = if (callType == CallType.VIDEO) "Video call" else "Voice call"
                        val summaryText = when {
                            direction == CallDirection.MISSED -> "Missed ${kindLabel.lowercase()}"
                            safeDuration > 0L -> {
                                val mins = safeDuration / 60L
                                val secs = safeDuration % 60L
                                val durText = if (mins > 0L) "${mins}m ${secs}s" else "${secs}s"
                                "$kindLabel • $durText"
                            }
                            direction == CallDirection.OUTGOING -> "$kindLabel • No answer"
                            else -> kindLabel
                        }
                        val msgId = "m_call_${UUID.randomUUID().toString().replace("-", "").take(14)}"
                        val msgPayload = mapOf(
                            "chatId" to chatId,
                            "senderId" to uid,
                            "senderName" to senderName.take(80),
                            "memberUids" to members,
                            "messageType" to MessageType.CALL.name,
                            "text" to summaryText.take(200),
                            "mediaDurationSec" to safeDuration.coerceAtMost(3600L),
                            "mediaMimeType" to callType.name,
                            "mediaFileName" to direction.name,
                            "reactions" to emptyMap<String, String>(),
                            "starredBy" to emptyList<String>(),
                            "readBy" to listOf(uid),
                            "forwarded" to false,
                            "edited" to false,
                            "deletedForEveryone" to false,
                            "deletedForUids" to emptyList<String>(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                        batch.set(
                            db.collection("chats").document(chatId).collection("messages").document(msgId),
                            msgPayload,
                        )
                        batch.update(
                            dmRef,
                            mapOf(
                                "lastMessageText" to summaryText.take(500),
                                "lastMessageType" to MessageType.CALL.name,
                                "lastMessageSenderId" to uid,
                                "lastMessageSenderName" to senderName.take(80),
                                "lastMessageReadBy" to listOf(uid),
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w("MessagingRepository", "Could not stage in-chat call bubble", e)
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/${auth.currentUser?.uid}/calls/$callId")
            Result.failure(e)
        }
    }

    suspend fun updateProfileAndSettings(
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
        blockedUids: List<String>? = null,
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            val publicUpdates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            val selfChatUpdates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())

            displayName?.trim()?.take(80)?.takeIf { it.isNotEmpty() }?.let {
                updates["displayName"] = it
                publicUpdates["displayName"] = it
            }
            about?.trim()?.take(200)?.let {
                updates["about"] = it
                publicUpdates["about"] = it
            }
            readReceipts?.let { updates["readReceipts"] = it }
            themeMode?.let { updates["themeMode"] = it }
            wallpaperId?.trim()?.take(120)?.takeIf { it.isNotEmpty() }?.let { updates["wallpaperId"] = it }
            accentColorId?.trim()?.take(40)?.takeIf { it.isNotEmpty() }?.let { updates["accentColorId"] = it }
            val needsExistingUserDoc = (lastSeenVisibility != null && onlineVisibility == null) ||
                (onlineVisibility != null && lastSeenVisibility == null)
            val existingUserSnap = if (needsExistingUserDoc) {
                runCatching { db.collection("users").document(uid).get().await() }.getOrNull()
            } else {
                null
            }
            lastSeenVisibility?.takeIf { it in listOf("EVERYONE", "CONTACTS", "NOBODY") }?.let { vis ->
                updates["lastSeenVisibility"] = vis
                publicUpdates["showLastSeen"] = vis != "NOBODY"
                if (onlineVisibility == null) {
                    val currentOnlineVis = existingUserSnap?.getString("onlineVisibility") ?: "EVERYONE"
                    publicUpdates["showOnline"] = (currentOnlineVis == "EVERYONE") || (vis != "NOBODY")
                }
            }
            onlineVisibility?.takeIf { it in listOf("EVERYONE", "SAME_AS_LAST_SEEN") }?.let { oVis ->
                updates["onlineVisibility"] = oVis
                val effectiveLastSeen = lastSeenVisibility
                    ?: existingUserSnap?.getString("lastSeenVisibility")
                    ?: "EVERYONE"
                publicUpdates["showOnline"] = (oVis == "EVERYONE") || (effectiveLastSeen != "NOBODY")
            }
            blockedUids?.let { list ->
                updates["blockedUids"] = list.distinct().take(200)
            }

            if (clearPhoto) {
                updates["photoUrl"] = FieldValue.delete()
                publicUpdates["photoUrl"] = FieldValue.delete()
                selfChatUpdates["avatarUrl"] = FieldValue.delete()
            } else if (!photoUrl.isNullOrBlank()) {
                val safePhoto = photoUrl.take(245_000)
                updates["photoUrl"] = safePhoto
                publicUpdates["photoUrl"] = safePhoto
                selfChatUpdates["avatarUrl"] = safePhoto
            }

            val batch = db.batch()
            batch.update(db.collection("users").document(uid), updates)
            if (publicUpdates.size > 1) {
                batch.update(db.collection("users_public").document(uid), publicUpdates)
            }
            if (selfChatUpdates.size > 1) {
                val selfRef = db.collection("chats").document("self_$uid")
                val selfExists = runCatching { selfRef.get().await().exists() }.getOrDefault(false)
                if (selfExists) {
                    batch.update(selfRef, selfChatUpdates)
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}")
            Result.failure(e)
        }
    }

    suspend fun toggleBlockedUser(targetUid: String, block: Boolean): Result<Unit> {
        return try {
            val uid = requireUserId()
            check(targetUid.isNotBlank() && targetUid != uid) { "Invalid contact" }
            val op = if (block) FieldValue.arrayUnion(targetUid) else FieldValue.arrayRemove(targetUid)
            db.collection("users").document(uid).update(
                mapOf(
                    "blockedUids" to op,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/${auth.currentUser?.uid}")
            Result.failure(e)
        }
    }

    suspend fun markChatAsRead(chatId: String): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            val uid = requireUserId()
            db.document(path).update(
                mapOf("lastMessageReadBy" to FieldValue.arrayUnion(uid))
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptChatRequest(chatId: String): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "requestStatus" to ChatRequestStatus.ACCEPTED.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun declineChatRequest(chatId: String): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "requestStatus" to ChatRequestStatus.DECLINED.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun blockAndDeclineRequest(chatId: String, senderUid: String): Result<Unit> {
        val path = "chats/$chatId"
        return try {
            val uid = requireUserId()
            check(senderUid.isNotBlank() && senderUid != uid) { "Invalid contact" }
            val batch = db.batch()
            batch.update(
                db.document(path),
                mapOf(
                    "requestStatus" to ChatRequestStatus.DECLINED.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf(
                    "blockedUids" to FieldValue.arrayUnion(senderUid),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeCallSessions(uid: String, limit: Long = 20L): Flow<List<CallSession>> = flow {
        val current = requireUserId()
        check(current == uid) { "Cross-user call session query forbidden" }
        val path = "call_sessions"
        emitAll(
            db.collection("call_sessions")
                .whereArrayContains("memberUids", uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit.coerceIn(1L, 50L))
                .snapshots()
                .map { snap ->
                    snap.toObjects(CallSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .distinctUntilChanged()
                .wrapFirestoreFlow(path)
        )
    }

    fun observeCallSession(sessionId: String): Flow<CallSession?> = flow {
        requireUserId()
        val path = "call_sessions/$sessionId"
        emitAll(
            db.collection("call_sessions").document(sessionId)
                .snapshots()
                .map { snap -> snap.toObject(CallSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .wrapFirestoreFlow(path)
        )
    }

    fun observeCallCandidates(sessionId: String, uid: String): Flow<List<IceCandidateRecord>> = flow {
        val current = requireUserId()
        check(current == uid) { "Cross-user ICE candidate query forbidden" }
        val path = "call_sessions/$sessionId/candidates"
        emitAll(
            db.collection("call_sessions").document(sessionId).collection("candidates")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(IceCandidateRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .wrapFirestoreFlow(path)
        )
    }

    suspend fun createCallSession(
        sessionId: String,
        callerName: String,
        callerPhotoUrl: String?,
        calleeUid: String,
        calleeName: String,
        calleePhotoUrl: String?,
        callType: CallType,
        offerSdp: String,
    ): Result<String> {
        val path = "call_sessions/$sessionId"
        return try {
            val uid = requireUserId()
            require(calleeUid.isNotBlank() && calleeUid != uid) { "Invalid call recipient" }
            val payload = mapOf(
                "callerUid" to uid,
                "callerName" to callerName.ifBlank { "VerdeChat User" }.take(80),
                "callerPhotoUrl" to callerPhotoUrl?.take(245_000),
                "calleeUid" to calleeUid.take(128),
                "calleeName" to calleeName.ifBlank { "Contact" }.take(80),
                "calleePhotoUrl" to calleePhotoUrl?.take(245_000),
                "memberUids" to listOf(uid, calleeUid.take(128)),
                "callType" to callType.name,
                "status" to CallStatus.RINGING.name,
                "offerSdp" to offerSdp.take(30_000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            db.document(path).set(payload).await()
            NotificationWorkScheduler.enqueueCallNotify(
                appContext,
                NotificationDispatchWorker.TYPE_CALL_START,
                sessionId,
            )
            Result.success(sessionId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun answerCallSession(sessionId: String, answerSdp: String): Result<Unit> {
        val path = "call_sessions/$sessionId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "status" to CallStatus.CONNECTED.name,
                    "answerSdp" to answerSdp.take(30_000),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            NotificationWorkScheduler.enqueueCallNotify(
                appContext,
                NotificationDispatchWorker.TYPE_CALL_END,
                sessionId,
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCallSessionStatus(sessionId: String, status: CallStatus): Result<Unit> {
        val path = "call_sessions/$sessionId"
        return try {
            requireUserId()
            db.document(path).update(
                mapOf(
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            if (status != CallStatus.RINGING) {
                NotificationWorkScheduler.enqueueCallNotify(
                    appContext,
                    NotificationDispatchWorker.TYPE_CALL_END,
                    sessionId,
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendIceCandidate(
        sessionId: String,
        memberUids: List<String>,
        sdpMid: String,
        sdpMLineIndex: Int,
        candidate: String,
    ): Result<Unit> {
        val candId = "c_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "call_sessions/$sessionId/candidates/$candId"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "sessionId" to sessionId,
                "senderId" to uid,
                "memberUids" to memberUids.distinct().take(2),
                "sdpMid" to sdpMid.take(64),
                "sdpMLineIndex" to sdpMLineIndex.coerceIn(0, 32),
                "candidate" to candidate.take(2000),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            db.document(path).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeScheduledMessages(uid: String, limit: Long = 50L): Flow<List<ScheduledMessageItem>> = flow {
        val current = requireUserId()
        check(current == uid) { "Cross-user scheduled messages query forbidden" }
        val path = "users/$uid/scheduled_messages"
        emitAll(
            db.collection(path)
                .orderBy("sendAtMillis", Query.Direction.ASCENDING)
                .limit(limit.coerceIn(1L, 100L))
                .snapshots()
                .map { snap ->
                    snap.toObjects(ScheduledMessageItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.sendAtMillis }
                }
                .wrapFirestoreFlow(path)
        )
    }

    suspend fun saveScheduledMessage(
        chatId: String,
        text: String,
        sendAtMillis: Long,
        burnAfterRead: Boolean,
        effect: String?,
    ): Result<ScheduledMessageItem> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val id = "sched_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "users/$uid/scheduled_messages/$id"
        return try {
            val cleanText = text.trim().take(4000)
            require(cleanText.isNotEmpty()) { "Message cannot be empty" }
            val payload = mutableMapOf<String, Any>(
                "chatId" to chatId.take(128),
                "text" to cleanText,
                "sendAtMillis" to sendAtMillis.coerceAtLeast(1L),
                "burnAfterRead" to burnAfterRead,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            effect?.trim()?.take(30)?.takeIf { it.isNotEmpty() }?.let {
                payload["effect"] = it
            }
            db.document(path).set(payload).await()
            Result.success(
                ScheduledMessageItem(
                    id = id,
                    chatId = chatId,
                    text = cleanText,
                    sendAtMillis = sendAtMillis,
                    burnAfterRead = burnAfterRead,
                    effect = effect?.takeIf { it.isNotBlank() },
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteScheduledMessage(id: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/scheduled_messages/$id"
        return try {
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeChatLists(uid: String, limit: Long = 50L): Flow<List<CustomChatList>> = flow {
        val current = requireUserId()
        check(current == uid) { "Cross-user chat lists query forbidden" }
        val path = "users/$uid/chat_lists"
        emitAll(
            db.collection(path)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(limit.coerceIn(1L, 100L))
                .snapshots()
                .map { snap ->
                    snap.toObjects(CustomChatList::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreFlow(path)
        )
    }

    suspend fun saveChatList(
        listId: String?,
        name: String,
        chatIds: List<String>,
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanName = name.trim().take(40)
        if (cleanName.isEmpty()) return Result.failure(IllegalArgumentException("List name cannot be empty"))
        val cleanChats = chatIds.filter { it.isNotBlank() }.distinct().take(100)
        val isNew = listId.isNullOrBlank()
        val id = listId?.takeIf { it.isNotBlank() } ?: "list_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "users/$uid/chat_lists/$id"
        return try {
            if (isNew) {
                db.document(path).set(
                    mapOf(
                        "name" to cleanName,
                        "chatIds" to cleanChats,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                db.document(path).update(
                    mapOf(
                        "name" to cleanName,
                        "chatIds" to cleanChats,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteChatList(listId: String): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val path = "users/$uid/chat_lists/$listId"
        return try {
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun getCallSession(sessionId: String): CallSession? {
        val path = "call_sessions/$sessionId"
        return try {
            requireUserId()
            db.document(path).get().await().toObject(CallSession::class.java)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("MessagingRepo", "Failed to load call session $sessionId", e)
            null
        }
    }

    fun observeSavedStickers(uid: String, limit: Long = 80L): Flow<List<SavedSticker>> = flow {
        val current = requireUserId()
        check(current == uid) { "Cross-user saved stickers query forbidden" }
        val path = "users/$uid/saved_stickers"
        emitAll(
            db.collection(path)
                .orderBy("lastUsedMillis", Query.Direction.DESCENDING)
                .limit(limit.coerceIn(1L, 120L))
                .snapshots()
                .map { snap ->
                    snap.toObjects(SavedSticker::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .wrapFirestoreFlow(path)
        )
    }

    private fun savedStickerIdFor(url: String): String {
        val hash = java.security.MessageDigest.getInstance("SHA-256")
            .digest(url.trim().toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
            .take(24)
        return "stk_$hash"
    }

    suspend fun recordStickerUsed(
        url: String,
        title: String,
        knownExists: Boolean? = null,
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanUrl = url.trim()
        if (cleanUrl.isEmpty() || cleanUrl.length > 900_000) {
            return Result.failure(IllegalArgumentException("Invalid sticker source"))
        }
        val cleanTitle = title.trim().ifBlank { "Sticker" }.take(100)
        val id = savedStickerIdFor(cleanUrl)
        val path = "users/$uid/saved_stickers/$id"
        val nowMs = System.currentTimeMillis()
        return try {
            val docExists = knownExists ?: db.document(path).get().await().exists()
            if (docExists) {
                db.document(path).update(
                    mapOf(
                        "title" to cleanTitle,
                        "lastUsedMillis" to nowMs,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                db.document(path).set(
                    mapOf(
                        "url" to cleanUrl,
                        "title" to cleanTitle,
                        "isFavorite" to false,
                        "lastUsedMillis" to nowMs,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleStickerFavorite(
        url: String,
        title: String,
        makeFavorite: Boolean,
        knownExists: Boolean? = null,
    ): Result<Unit> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val cleanUrl = url.trim()
        if (cleanUrl.isEmpty() || cleanUrl.length > 900_000) {
            return Result.failure(IllegalArgumentException("Invalid sticker source"))
        }
        val cleanTitle = title.trim().ifBlank { "Sticker" }.take(100)
        val id = savedStickerIdFor(cleanUrl)
        val path = "users/$uid/saved_stickers/$id"
        val nowMs = System.currentTimeMillis()
        return try {
            val docExists = knownExists ?: db.document(path).get().await().exists()
            if (docExists) {
                db.document(path).update(
                    mapOf(
                        "title" to cleanTitle,
                        "isFavorite" to makeFavorite,
                        "lastUsedMillis" to nowMs,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                db.document(path).set(
                    mapOf(
                        "url" to cleanUrl,
                        "title" to cleanTitle,
                        "isFavorite" to makeFavorite,
                        "lastUsedMillis" to nowMs,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return isVerdeAdminUser(user.email, user.isEmailVerified)
    }

    fun observeMyFeedbackReports(uid: String, limit: Long = 50L): Flow<List<FeedbackReport>> = flow {
        val current = requireUserId()
        check(current == uid) { "Cross-user feedback query forbidden" }
        val path = "feedback_reports"
        emitAll(
            db.collection("feedback_reports")
                .whereEqualTo("userId", uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit.coerceIn(1L, 100L))
                .snapshots()
                .map { snap ->
                    snap.toObjects(FeedbackReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .distinctUntilChanged()
                .wrapFirestoreFlow(path)
        )
    }

    fun observeAllFeedbackReportsForAdmin(limit: Long = 100L): Flow<List<FeedbackReport>> = flow {
        requireUserId()
        if (!isCurrentUserAdmin()) {
            emit(emptyList())
            return@flow
        }
        val path = "feedback_reports"
        emitAll(
            db.collection("feedback_reports")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit.coerceIn(1L, 200L))
                .snapshots()
                .map { snap ->
                    snap.toObjects(FeedbackReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .distinctUntilChanged()
                .wrapFirestoreFlow(path)
        )
    }

    suspend fun submitFeedbackReport(
        category: FeedbackCategory,
        subject: String,
        message: String,
        userName: String,
        appVersion: String,
        deviceInfo: String,
    ): Result<Unit> {
        val reportId = "fb_${UUID.randomUUID().toString().replace("-", "").take(18)}"
        val path = "feedback_reports/$reportId"
        return try {
            val uid = requireUserId()
            val user = auth.currentUser
            val cleanSubject = subject.trim().take(120)
            val cleanMessage = message.trim().take(2000)
            require(cleanSubject.isNotEmpty()) { "Please enter a brief subject." }
            require(cleanMessage.isNotEmpty()) { "Please describe your feedback or bug report." }
            val cleanName = userName.trim().ifBlank {
                user?.displayName?.takeIf { it.isNotBlank() } ?: "VerdeChat User"
            }.take(80)
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "userName" to cleanName,
                "category" to category.name,
                "subject" to cleanSubject,
                "message" to cleanMessage,
                "status" to FeedbackStatus.OPEN.name,
                "appVersion" to appVersion.trim().take(40),
                "deviceInfo" to deviceInfo.trim().take(120),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            user?.email?.trim()?.takeIf { it.isNotEmpty() }?.let {
                payload["userEmail"] = it.take(200)
            }
            db.document(path).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateFeedbackReportStatus(
        reportId: String,
        status: FeedbackStatus,
        adminNote: String?,
    ): Result<Unit> {
        val path = "feedback_reports/$reportId"
        return try {
            requireUserId()
            check(isCurrentUserAdmin()) { "Admin access required." }
            val updates = mutableMapOf<String, Any>(
                "status" to status.name,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val cleanNote = adminNote?.trim().orEmpty().take(1000)
            if (cleanNote.isNotEmpty()) {
                updates["adminNote"] = cleanNote
            } else {
                updates["adminNote"] = FieldValue.delete()
            }
            db.document(path).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFeedbackReport(reportId: String): Result<Unit> {
        val path = "feedback_reports/$reportId"
        return try {
            requireUserId()
            check(isCurrentUserAdmin()) { "Admin access required." }
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun ensureSelfChatExists(uid: String, displayName: String, photoUrl: String?) {
        val selfChatId = "self_$uid"
        val selfChatRef = db.collection("chats").document(selfChatId)
        val selfChatSnap = selfChatRef.get().await()
        if (!selfChatSnap.exists()) {
            val safeName = displayName.ifBlank { "VerdeChat User" }.take(80)
            val selfChatPayload = mapOf(
                "chatType" to ChatType.DIRECT.name,
                "title" to safeName,
                "avatarUrl" to photoUrl?.take(245_000),
                "createdBy" to uid,
                "memberUids" to listOf(uid),
                "adminUids" to listOf(uid),
                "memberNames" to mapOf(uid to safeName),
                "lastMessageText" to "Message yourself — notes, reminders, media",
                "lastMessageType" to MessageType.TEXT.name,
                "lastMessageSenderId" to uid,
                "lastMessageSenderName" to safeName,
                "lastMessageReadBy" to listOf(uid),
                "archivedBy" to emptyList<String>(),
                "pinnedBy" to listOf(uid),
                "mutedBy" to emptyList<String>(),
                "favoritedBy" to emptyList<String>(),
                "typingUids" to emptyList<String>(),
                "disappearingSeconds" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            selfChatRef.set(selfChatPayload).await()
        }
    }

    private suspend fun batchDeleteRefs(
        refs: List<com.google.firebase.firestore.DocumentReference>,
        chunkSize: Int = 400,
    ): Result<Int> {
        if (refs.isEmpty()) return Result.success(0)
        return runCatching {
            var idx = 0
            while (idx < refs.size) {
                val batch = db.batch()
                val end = (idx + chunkSize).coerceAtMost(refs.size)
                for (i in idx until end) {
                    batch.delete(refs[i])
                }
                batch.commit().await()
                idx = end
            }
            refs.size
        }
    }

    suspend fun clearCallLogs(): Result<Int> {
        val uid = auth.currentUser?.uid
        val path = "users/$uid/calls"
        return try {
            val currentUid = requireUserId()
            val snap = db.collection("users").document(currentUid).collection("calls").get().await()
            if (snap.isEmpty) return Result.success(0)
            batchDeleteRefs(snap.documents.map { it.reference })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---- Privacy-First Admin Center & Remote Runtime Config ----

    fun observeSystemStatus(): Flow<SystemStatusConfig> = flow {
        requireUserId()
        val path = "app_config/system_status"
        emitAll(
            db.document(path)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) {
                        SystemStatusConfig()
                    } else {
                        snap.toObject(SystemStatusConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: SystemStatusConfig()
                    }
                }
                .distinctUntilChanged()
                .catch { e ->
                    if (e is CancellationException) throw e
                    Log.w("MessagingRepo", "system_status stream fallback to defaults", e)
                    emit(SystemStatusConfig())
                }
        )
    }

    fun observeFeatureFlags(): Flow<FeatureFlagsConfig> = flow {
        requireUserId()
        val path = "app_config/feature_flags"
        emitAll(
            db.document(path)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) {
                        FeatureFlagsConfig()
                    } else {
                        snap.toObject(FeatureFlagsConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: FeatureFlagsConfig()
                    }
                }
                .distinctUntilChanged()
                .catch { e ->
                    if (e is CancellationException) throw e
                    Log.w("MessagingRepo", "feature_flags stream fallback to defaults", e)
                    emit(FeatureFlagsConfig())
                }
        )
    }

    suspend fun saveSystemStatus(config: SystemStatusConfig): Result<Unit> {
        val path = "app_config/system_status"
        return try {
            requireUserId()
            check(isCurrentUserAdmin()) { "Admin access required." }
            val severity = AnnouncementSeverity.fromRaw(config.announcementSeverity).name
            val payload = mapOf(
                "announcementEnabled" to config.announcementEnabled,
                "announcementId" to config.announcementId.trim().take(80),
                "announcementTitle" to config.announcementTitle.trim().take(80),
                "announcementBody" to config.announcementBody.trim().take(280),
                "announcementSeverity" to severity,
                "maintenanceEnabled" to config.maintenanceEnabled,
                "maintenanceTitle" to config.maintenanceTitle.trim().ifBlank { "Under maintenance" }.take(80),
                "maintenanceMessage" to config.maintenanceMessage.trim().ifBlank { "We are improving VerdeChat. Please check back shortly." }.take(280),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.document(path).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveFeatureFlags(flags: FeatureFlagsConfig): Result<Unit> {
        val path = "app_config/feature_flags"
        return try {
            requireUserId()
            check(isCurrentUserAdmin()) { "Admin access required." }
            val payload = mapOf(
                "verdeAiEnabled" to flags.verdeAiEnabled,
                "callsEnabled" to flags.callsEnabled,
                "statusesEnabled" to flags.statusesEnabled,
                "channelsEnabled" to flags.channelsEnabled,
                "gifsEnabled" to flags.gifsEnabled,
                "stickersEnabled" to flags.stickersEnabled,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.document(path).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Fetches strictly anonymous aggregate counts via Firestore server-side count().
     * Zero personal profiles, chats, messages, statuses, calls, or AI threads are read.
     */
    suspend fun fetchAdminOverviewStats(): Result<AdminOverviewStats> {
        val path = "aggregate_stats"
        return try {
            requireUserId()
            check(isCurrentUserAdmin()) { "Admin access required." }
            val stats = coroutineScope {
                val usersDef = async {
                    db.collection("users_public")
                        .whereEqualTo("discoverable", true)
                        .count()
                        .get(AggregateSource.SERVER)
                        .await()
                        .count
                }
                val channelsDef = async {
                    db.collection("channels")
                        .whereEqualTo("visibility", "PUBLIC")
                        .count()
                        .get(AggregateSource.SERVER)
                        .await()
                        .count
                }
                val totalReportsDef = async {
                    db.collection("feedback_reports")
                        .count()
                        .get(AggregateSource.SERVER)
                        .await()
                        .count
                }
                val openReportsDef = async {
                    db.collection("feedback_reports")
                        .whereEqualTo("status", FeedbackStatus.OPEN.name)
                        .count()
                        .get(AggregateSource.SERVER)
                        .await()
                        .count
                }
                val reviewReportsDef = async {
                    db.collection("feedback_reports")
                        .whereEqualTo("status", FeedbackStatus.IN_REVIEW.name)
                        .count()
                        .get(AggregateSource.SERVER)
                        .await()
                        .count
                }
                val resolvedReportsDef = async {
                    db.collection("feedback_reports")
                        .whereEqualTo("status", FeedbackStatus.RESOLVED.name)
                        .count()
                        .get(AggregateSource.SERVER)
                        .await()
                        .count
                }
                AdminOverviewStats(
                    discoverableUserCount = usersDef.await(),
                    publicChannelCount = channelsDef.await(),
                    totalReports = totalReportsDef.await(),
                    openReports = openReportsDef.await(),
                    inReviewReports = reviewReportsDef.await(),
                    resolvedReports = resolvedReportsDef.await(),
                    lastRefreshedAtMs = System.currentTimeMillis(),
                )
            }
            Result.success(stats)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun deleteChannelPostAsAdmin(channelId: String, postId: String): Result<Unit> {
        val path = "channels/$channelId/posts/$postId"
        return try {
            requireUserId()
            check(isCurrentUserAdmin()) { "Admin access required." }
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteChannelAsAdmin(channelId: String): Result<Unit> {
        val path = "channels/$channelId"
        return try {
            requireUserId()
            check(isCurrentUserAdmin()) { "Admin access required." }
            val postsSnap = db.document(path)
                .collection("posts")
                .whereEqualTo("visibility", "PUBLIC")
                .limit(200L)
                .get()
                .await()
            val refs = postsSnap.documents.map { it.reference } + db.document(path)
            batchDeleteRefs(refs).getOrThrow()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
