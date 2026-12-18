package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class MessagingRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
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
            val displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "VerdeChat User"
            val photoUrl = user.photoUrl?.toString()?.take(1000)

            val privateRef = db.collection("users").document(uid)
            val privateSnap = privateRef.get().await()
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
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null }
                privateRef.set(payload).await()
            } else if (photoUrl != null && privateSnap.getString("photoUrl") != photoUrl) {
                privateRef.update(
                    mapOf(
                        "photoUrl" to photoUrl,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            currentPath = "users_public/$uid"
            val publicRef = db.collection("users_public").document(uid)
            val publicSnap = publicRef.get().await()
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
                publicRef.set(publicPayload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "online" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (photoUrl != null && publicSnap.getString("photoUrl") != photoUrl) {
                    updates["photoUrl"] = photoUrl
                }
                publicRef.update(updates).await()
            }

            // Ensure WhatsApp's "Message Yourself" self-chat exists for instant real messaging
            val selfChatId = "self_$uid"
            currentPath = "chats/$selfChatId"
            val selfChatRef = db.collection("chats").document(selfChatId)
            val selfChatSnap = selfChatRef.get().await()
            if (!selfChatSnap.exists()) {
                val selfChatPayload = mapOf(
                    "chatType" to ChatType.DIRECT.name,
                    "title" to displayName.take(80),
                    "avatarUrl" to photoUrl,
                    "createdBy" to uid,
                    "memberUids" to listOf(uid),
                    "adminUids" to listOf(uid),
                    "memberNames" to mapOf(uid to displayName.take(80)),
                    "lastMessageText" to "Message yourself — notes, reminders, media",
                    "lastMessageType" to MessageType.TEXT.name,
                    "lastMessageSenderId" to uid,
                    "lastMessageSenderName" to displayName.take(80),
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

    fun observePublicUsers(): Flow<List<UserPublic>> = flow {
        requireUserId()
        val path = "users_public"
        emitAll(
            db.collection("users_public")
                .whereEqualTo("discoverable", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserPublic::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayName.lowercase() }
                }
                .wrapFirestoreFlow(path)
        )
    }

    fun observeChats(uid: String): Flow<List<ChatThread>> = flow {
        val current = requireUserId()
        check(current == uid) { "Cross-user chat query forbidden" }
        val path = "chats"
        emitAll(
            db.collection("chats")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareByDescending<ChatThread> { uid in it.pinnedBy }
                                .thenByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .wrapFirestoreFlow(path)
        )
    }

    fun observeMessages(chatId: String, uid: String): Flow<List<ChatMessage>> = flow {
        val current = requireUserId()
        check(current == uid) { "Cross-user message query forbidden" }
        val path = "chats/$chatId/messages"
        emitAll(
            db.collection("chats").document(chatId).collection("messages")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { uid !in it.deletedForUids }
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreFlow(path)
        )
    }

    fun observeStatuses(): Flow<List<StatusUpdate>> = flow {
        requireUserId()
        val path = "statuses"
        emitAll(
            db.collection("statuses")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(StatusUpdate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreFlow(path)
        )
    }

    fun observeChannels(): Flow<List<Channel>> = flow {
        requireUserId()
        val path = "channels"
        emitAll(
            db.collection("channels")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Channel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.followerCount }
                }
                .wrapFirestoreFlow(path)
        )
    }

    fun observeChannelPosts(channelId: String): Flow<List<ChannelPost>> = flow {
        requireUserId()
        val path = "channels/$channelId/posts"
        emitAll(
            db.collection("channels").document(channelId).collection("posts")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChannelPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreFlow(path)
        )
    }

    fun observeCommunities(uid: String): Flow<List<Community>> = flow {
        val current = requireUserId()
        check(current == uid) { "Cross-user community query forbidden" }
        val path = "communities"
        emitAll(
            db.collection("communities")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Community::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .wrapFirestoreFlow(path)
        )
    }

    fun observeCallLogs(uid: String): Flow<List<CallLog>> = flow {
        val current = requireUserId()
        check(current == uid) { "Cross-user call query forbidden" }
        val path = "users/$uid/calls"
        emitAll(
            db.collection("users").document(uid).collection("calls")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CallLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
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
                return Result.success("self_$myUid")
            }
            val sorted = listOf(myUid, peer.userId).sorted()
            val chatId = "dm_${sorted[0].take(20)}_${sorted[1].take(20)}"
            val existingChats = db.collection("chats")
                .whereArrayContains("memberUids", myUid)
                .get()
                .await()
            val alreadyExists = existingChats.documents.any { it.id == chatId }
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
                    "lastMessageText" to "Tap to start chatting",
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
            val msgRef = db.collection("chats").document(chat.id).collection("messages").document(msgId)
            val replyPreview = replyTo?.let {
                when (MessageType.fromRaw(it.messageType)) {
                    MessageType.IMAGE -> "Photo"
                    MessageType.AUDIO -> "Voice message (${it.mediaDurationSec ?: 0}s)"
                    MessageType.POLL -> "Poll: ${it.pollQuestion.orEmpty()}"
                    MessageType.LOCATION -> "Location: ${it.locationName.orEmpty()}"
                    MessageType.DOCUMENT -> "Document: ${it.text}"
                    MessageType.SPLIT_BILL -> "Split bill: ${it.text}"
                    else -> it.text
                }.take(180)
            }

            val payload = mapOf(
                "chatId" to chat.id,
                "senderId" to uid,
                "senderName" to cleanSender,
                "memberUids" to chat.memberUids.take(50),
                "messageType" to messageType.name,
                "text" to cleanText,
                "mediaData" to mediaData?.take(895_000),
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

            msgRef.set(payload).await()

            val previewSummary = when {
                burnAfterRead -> "Secret message"
                messageType == MessageType.IMAGE -> if (cleanText.isBlank()) "Photo" else "Photo: $cleanText"
                messageType == MessageType.AUDIO -> "Voice message (${mediaDurationSec ?: 0}s)"
                messageType == MessageType.POLL -> "Poll: ${pollQuestion.orEmpty()}"
                messageType == MessageType.LOCATION -> "Location: ${locationName.orEmpty()}"
                messageType == MessageType.DOCUMENT -> "Document: $cleanText"
                messageType == MessageType.SPLIT_BILL -> "Split bill: $cleanText"
                else -> cleanText
            }.take(500)

            db.collection("chats").document(chat.id).update(
                mapOf(
                    "lastMessageText" to previewSummary,
                    "lastMessageType" to messageType.name,
                    "lastMessageSenderId" to uid,
                    "lastMessageSenderName" to cleanSender,
                    "lastMessageReadBy" to listOf(uid),
                    "typingUids" to FieldValue.arrayRemove(uid),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleReaction(chatId: String, message: ChatMessage, emoji: String): Result<Unit> {
        val path = "chats/$chatId/messages/${message.id}"
        return try {
            val uid = requireUserId()
            val updated = message.reactions.toMutableMap()
            if (updated[uid] == emoji) {
                updated.remove(uid)
            } else {
                updated[uid] = emoji
            }
            db.document(path).update(
                mapOf(
                    "reactions" to updated,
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
            val updated = if (uid in message.starredBy) {
                message.starredBy - uid
            } else {
                (message.starredBy + uid).distinct().take(50)
            }
            db.document(path).update(
                mapOf(
                    "starredBy" to updated,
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
            val updatedVotes = (message.pollVotes ?: emptyMap()).toMutableMap()
            updatedVotes[uid] = optionIndex.toString()
            db.document(path).update(
                mapOf(
                    "pollVotes" to updatedVotes,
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

    suspend fun markMessageRead(chatId: String, message: ChatMessage): Result<Unit> {
        val path = "chats/$chatId/messages/${message.id}"
        return try {
            val uid = requireUserId()
            if (uid in message.readBy) return Result.success(Unit)
            val updated = (message.readBy + uid).distinct().take(50)
            db.document(path).update(
                mapOf(
                    "readBy" to updated,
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
            requireUserId()
            db.document(path).update(
                mapOf(
                    "text" to "This message was deleted",
                    "deletedForEveryone" to true,
                    "messageType" to MessageType.TEXT.name,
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

    suspend fun deleteMessageForMe(chatId: String, message: ChatMessage): Result<Unit> {
        val path = "chats/$chatId/messages/${message.id}"
        return try {
            val uid = requireUserId()
            val updated = (message.deletedForUids + uid).distinct().take(50)
            db.document(path).update(
                mapOf(
                    "deletedForUids" to updated,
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
                else -> emptyList()
            }
            val updated = if (uid in currentList) currentList - uid else (currentList + uid).distinct().take(50)
            db.document(path).update(
                mapOf(
                    field to updated,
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
            val updated = if (uid in message.splitPaidUids) {
                message.splitPaidUids - uid
            } else {
                (message.splitPaidUids + uid).distinct().take(50)
            }
            db.document(path).update(
                mapOf(
                    "splitPaidUids" to updated,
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
    ): Result<Unit> {
        val statusId = "st_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "statuses/$statusId"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to authorName.ifBlank { "You" }.take(80),
                "authorPhotoUrl" to authorPhotoUrl?.take(1000),
                "statusType" to statusType.name,
                "text" to text.trim().take(500),
                "backgroundColorHex" to backgroundColorHex,
                "mediaData" to mediaData?.take(895_000),
                "visibility" to "PUBLIC",
                "viewedBy" to listOf(uid),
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

    suspend fun markStatusViewed(status: StatusUpdate): Result<Unit> {
        val path = "statuses/${status.id}"
        return try {
            val uid = requireUserId()
            if (uid in status.viewedBy) return Result.success(Unit)
            val updated = (status.viewedBy + uid).distinct().take(200)
            db.document(path).update(
                mapOf(
                    "viewedBy" to updated,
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
            val updatedList = if (following) channel.followerUids - uid else (channel.followerUids + uid).distinct().take(200)
            val newCount = if (following) (channel.followerCount - 1L).coerceAtLeast(0L) else channel.followerCount + 1L
            db.document(path).update(
                mapOf(
                    "followerUids" to updatedList,
                    "followerCount" to newCount,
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
            db.document(path).set(
                mapOf(
                    "channelId" to channelId,
                    "ownerId" to uid,
                    "text" to clean,
                    "visibility" to "PUBLIC",
                    "reactions" to emptyMap<String, String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            db.collection("channels").document(channelId).update(
                mapOf(
                    "lastPostText" to clean.take(500),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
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
    ): Result<Unit> {
        val commId = "cm_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "communities/$commId"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(100)
            require(cleanName.isNotEmpty()) { "Community name required" }
            db.document(path).set(
                mapOf(
                    "ownerId" to uid,
                    "name" to cleanName,
                    "description" to description.trim().take(300),
                    "memberUids" to listOf(uid),
                    "linkedGroupIds" to linkedGroupIds.take(20),
                    "announcementText" to "Welcome to $cleanName!",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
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
    ): Result<Unit> {
        val callId = "call_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        return try {
            val uid = requireUserId()
            val path = "users/$uid/calls/$callId"
            val payload = mapOf(
                "userId" to uid,
                "peerUid" to peerUid.ifBlank { uid }.take(128),
                "peerName" to peerName.ifBlank { "Contact" }.take(80),
                "peerPhotoUrl" to peerPhotoUrl?.take(1000),
                "callType" to callType.name,
                "direction" to direction.name,
                "durationSeconds" to durationSeconds.coerceIn(0L, 86400L),
                "createdAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            db.document(path).set(payload).await()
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
    ): Result<Unit> {
        return try {
            val uid = requireUserId()
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            val publicUpdates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())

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
            wallpaperId?.let { updates["wallpaperId"] = it }

            db.collection("users").document(uid).update(updates).await()
            if (publicUpdates.size > 1) {
                db.collection("users_public").document(uid).update(publicUpdates).await()
            }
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

    fun observeCallSessions(uid: String): Flow<List<CallSession>> = flow {
        val current = requireUserId()
        check(current == uid) { "Cross-user call session query forbidden" }
        val path = "call_sessions"
        emitAll(
            db.collection("call_sessions")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(CallSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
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
                "callerPhotoUrl" to callerPhotoUrl?.take(1000),
                "calleeUid" to calleeUid.take(128),
                "calleeName" to calleeName.ifBlank { "Contact" }.take(80),
                "calleePhotoUrl" to calleePhotoUrl?.take(1000),
                "memberUids" to listOf(uid, calleeUid.take(128)),
                "callType" to callType.name,
                "status" to CallStatus.RINGING.name,
                "offerSdp" to offerSdp.take(30_000),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            db.document(path).set(payload).await()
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
}
