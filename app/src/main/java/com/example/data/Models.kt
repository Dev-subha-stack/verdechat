package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ChatType {
    DIRECT, GROUP, COMMUNITY;

    companion object {
        fun fromRaw(raw: String?): ChatType =
            entries.firstOrNull { it.name == raw } ?: DIRECT
    }
}

enum class ChatRequestStatus {
    PENDING, ACCEPTED, DECLINED;

    companion object {
        fun fromRaw(raw: String?): ChatRequestStatus =
            entries.firstOrNull { it.name == raw } ?: ACCEPTED
    }
}

enum class MessageType {
    TEXT, IMAGE, VIDEO, AUDIO, GIF, STICKER, POLL, LOCATION, DOCUMENT, SPLIT_BILL, SYSTEM, CALL;

    companion object {
        fun fromRaw(raw: String?): MessageType =
            entries.firstOrNull { it.name == raw } ?: TEXT
    }
}

enum class StatusType {
    TEXT, IMAGE, GIF;

    companion object {
        fun fromRaw(raw: String?): StatusType =
            entries.firstOrNull { it.name == raw } ?: TEXT
    }
}

enum class CallType {
    VOICE, VIDEO;

    companion object {
        fun fromRaw(raw: String?): CallType =
            entries.firstOrNull { it.name == raw } ?: VOICE
    }
}

enum class CallDirection {
    INCOMING, OUTGOING, MISSED;

    companion object {
        fun fromRaw(raw: String?): CallDirection =
            entries.firstOrNull { it.name == raw } ?: OUTGOING
    }
}

enum class CallStatus {
    RINGING, CONNECTED, ENDED, DECLINED, MISSED;

    companion object {
        fun fromRaw(raw: String?): CallStatus =
            entries.firstOrNull { it.name == raw } ?: RINGING
    }
}

@Keep
@IgnoreExtraProperties
data class CallSession(
    @DocumentId val id: String = "",
    val callerUid: String = "",
    val callerName: String = "",
    val callerPhotoUrl: String? = null,
    val calleeUid: String = "",
    val calleeName: String = "",
    val calleePhotoUrl: String? = null,
    val memberUids: List<String> = emptyList(),
    val callType: String = "VOICE",
    val status: String = "RINGING",
    val offerSdp: String? = null,
    val answerSdp: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class IceCandidateRecord(
    @DocumentId val id: String = "",
    val sessionId: String = "",
    val senderId: String = "",
    val memberUids: List<String> = emptyList(),
    val sdpMid: String = "",
    val sdpMLineIndex: Int = 0,
    val candidate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserPrivate(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val about: String = "Hey there! I am using VerdeChat.",
    val photoUrl: String? = null,
    val readReceipts: Boolean = true,
    val themeMode: String = "SYSTEM",
    val wallpaperId: String = "doodle",
    val accentColorId: String = "emerald",
    val lastSeenVisibility: String = "EVERYONE",
    val onlineVisibility: String = "EVERYONE",
    val blockedUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserPublic(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val about: String = "Hey there! I am using VerdeChat.",
    val photoUrl: String? = null,
    val discoverable: Boolean = true,
    val online: Boolean = true,
    val showOnline: Boolean = true,
    val showLastSeen: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CallLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val peerUid: String = "",
    val peerName: String = "",
    val peerPhotoUrl: String? = null,
    val callType: String = "VOICE",
    val direction: String = "OUTGOING",
    val durationSeconds: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatThread(
    @DocumentId val id: String = "",
    val chatType: String = "DIRECT",
    val title: String = "",
    val description: String? = null,
    val avatarUrl: String? = null,
    val createdBy: String = "",
    val memberUids: List<String> = emptyList(),
    val adminUids: List<String> = emptyList(),
    val memberNames: Map<String, String> = emptyMap(),
    val lastMessageText: String = "",
    val lastMessageType: String = "TEXT",
    val lastMessageSenderId: String = "",
    val lastMessageSenderName: String = "",
    val lastMessageReadBy: List<String> = emptyList(),
    val archivedBy: List<String> = emptyList(),
    val pinnedBy: List<String> = emptyList(),
    val mutedBy: List<String> = emptyList(),
    val favoritedBy: List<String> = emptyList(),
    val typingUids: List<String> = emptyList(),
    val disappearingSeconds: Long = 0L,
    val pinnedMessageId: String? = null,
    val pinnedMessagePreview: String? = null,
    val editSettingsAdminsOnly: Boolean = false,
    val sendMessagesAdminsOnly: Boolean = false,
    val addMembersAdminsOnly: Boolean = false,
    val approveNewMembers: Boolean = false,
    val communityId: String? = null,
    val requestStatus: String? = null,
    val requestedBy: String? = null,
    val requestRecipientUid: String? = null,
    val requestIntroSent: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun effectiveRequestStatus(): ChatRequestStatus =
        if (ChatType.fromRaw(chatType) != ChatType.DIRECT || memberUids.size <= 1) {
            ChatRequestStatus.ACCEPTED
        } else {
            ChatRequestStatus.fromRaw(requestStatus)
        }

    fun isPendingRequest(): Boolean =
        effectiveRequestStatus() == ChatRequestStatus.PENDING

    fun isDeclinedRequest(): Boolean =
        effectiveRequestStatus() == ChatRequestStatus.DECLINED

    fun isPendingIncomingFor(currentUserId: String): Boolean =
        isPendingRequest() &&
            !isSelfChat(currentUserId) &&
            (requestRecipientUid == currentUserId || (requestedBy != null && requestedBy != currentUserId))

    fun isPendingOutgoingFor(currentUserId: String): Boolean =
        isPendingRequest() &&
            !isSelfChat(currentUserId) &&
            requestedBy == currentUserId

    fun isUnreadFor(currentUserId: String): Boolean =
        !isSelfChat(currentUserId) &&
            !isPendingRequest() &&
            !isDeclinedRequest() &&
            lastMessageSenderId.isNotBlank() &&
            lastMessageSenderId != currentUserId &&
            currentUserId !in lastMessageReadBy

    fun resolveDisplayName(currentUserId: String): String {
        if (ChatType.fromRaw(chatType) != ChatType.DIRECT) {
            return title.ifBlank { "Group Chat" }
        }
        if (memberUids.size <= 1) {
            val selfName = memberNames[currentUserId] ?: title.ifBlank { "You" }
            return "$selfName (You)"
        }
        val peerUid = memberUids.firstOrNull { it != currentUserId } ?: currentUserId
        return memberNames[peerUid] ?: title.ifBlank { "Contact" }
    }

    fun isSelfChat(currentUserId: String): Boolean =
        ChatType.fromRaw(chatType) == ChatType.DIRECT &&
            memberUids.all { it == currentUserId }

    fun resolveAvatarUrl(
        currentUserId: String,
        publicUsers: List<UserPublic>,
        selfPhotoUrl: String? = null,
    ): String? {
        if (ChatType.fromRaw(chatType) != ChatType.DIRECT) {
            return avatarUrl
        }
        if (isSelfChat(currentUserId)) {
            return publicUsers.firstOrNull { it.userId == currentUserId }?.photoUrl
                ?: selfPhotoUrl
                ?: avatarUrl
        }
        val peerUid = memberUids.firstOrNull { it != currentUserId } ?: return null
        return publicUsers.firstOrNull { it.userId == peerUid }?.photoUrl
    }
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val chatId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val memberUids: List<String> = emptyList(),
    val messageType: String = "TEXT",
    val text: String = "",
    val mediaData: String? = null,
    val mediaChunkCount: Int = 0,
    val mediaSizeBytes: Long = 0L,
    val mediaMimeType: String? = null,
    val mediaFileName: String? = null,
    val mediaDownloadedBy: List<String> = emptyList(),
    val mediaPurged: Boolean = false,
    val mediaDurationSec: Long? = null,
    val waveform: List<Long>? = null,
    val replyToMessageId: String? = null,
    val replyToSenderName: String? = null,
    val replyToPreview: String? = null,
    val reactions: Map<String, String> = emptyMap(),
    val starredBy: List<String> = emptyList(),
    val readBy: List<String> = emptyList(),
    val pollQuestion: String? = null,
    val pollOptions: List<String>? = null,
    val pollVotes: Map<String, String>? = null,
    val pollAllowMultiple: Boolean = false,
    val locationName: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val forwarded: Boolean = false,
    val edited: Boolean = false,
    val deletedForEveryone: Boolean = false,
    val burnAfterRead: Boolean = false,
    val effect: String? = null,
    val splitTotal: Double? = null,
    val splitPaidUids: List<String> = emptyList(),
    val deletedForUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun isChunkedMedia(): Boolean = mediaChunkCount > 0
}

@Keep
@IgnoreExtraProperties
data class MediaChunk(
    @DocumentId val id: String = "",
    val chatId: String = "",
    val messageId: String = "",
    val senderId: String = "",
    val memberUids: List<String> = emptyList(),
    val chunkIndex: Int = 0,
    val totalChunks: Int = 1,
    val data: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

fun parsePollVoteIndices(raw: String?): Set<Int> {
    if (raw.isNullOrBlank()) return emptySet()
    return raw.split(',')
        .mapNotNull { it.trim().toIntOrNull() }
        .filter { it >= 0 }
        .toSet()
}

fun togglePollVoteMap(
    currentVotes: Map<String, String>?,
    uid: String,
    optionIndex: Int,
    allowMultiple: Boolean,
): Map<String, String> {
    val updated = (currentVotes ?: emptyMap()).toMutableMap()
    val currentSet = parsePollVoteIndices(updated[uid])
    if (allowMultiple) {
        val nextSet = if (optionIndex in currentSet) currentSet - optionIndex else currentSet + optionIndex
        if (nextSet.isEmpty()) updated.remove(uid)
        else updated[uid] = nextSet.sorted().joinToString(",")
    } else {
        if (optionIndex in currentSet && currentSet.size == 1) {
            updated.remove(uid)
        } else {
            updated[uid] = optionIndex.toString()
        }
    }
    return updated
}

@Keep
@IgnoreExtraProperties
data class ScheduledMessageItem(
    @DocumentId val id: String = "",
    val chatId: String = "",
    val text: String = "",
    val sendAtMillis: Long = 0L,
    val burnAfterRead: Boolean = false,
    val effect: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CustomChatList(
    @DocumentId val id: String = "",
    val name: String = "",
    val chatIds: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StatusUpdate(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorPhotoUrl: String? = null,
    val statusType: String = "TEXT",
    val text: String = "",
    val backgroundColorHex: Long = 0xFF00A884,
    val mediaData: String? = null,
    val songData: String? = null,
    val songTitle: String? = null,
    val songArtist: String? = null,
    val songDurationSec: Long? = null,
    val visibility: String = "PUBLIC",
    val audienceMode: String = "ALL",
    val allowedUids: List<String> = emptyList(),
    val viewedBy: List<String> = emptyList(),
    val viewerTimestamps: Map<String, Long> = emptyMap(),
    val reactions: Map<String, String> = emptyMap(),
    val likedBy: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

const val STATUS_LIFETIME_MS: Long = 24L * 60L * 60L * 1000L

fun StatusUpdate.createdAtMillis(): Long? =
    createdAt?.toDate()?.time ?: updatedAt?.toDate()?.time

fun StatusUpdate.expiresAtMillis(): Long? =
    createdAtMillis()?.plus(STATUS_LIFETIME_MS)

fun StatusUpdate.isExpiredAt(nowMs: Long = System.currentTimeMillis()): Boolean {
    val createdMs = createdAtMillis() ?: return true
    return nowMs - createdMs >= STATUS_LIFETIME_MS
}

@Keep
@IgnoreExtraProperties
data class Channel(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val description: String = "",
    val visibility: String = "PUBLIC",
    val followerUids: List<String> = emptyList(),
    val followerCount: Long = 0L,
    val lastPostText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChannelPost(
    @DocumentId val id: String = "",
    val channelId: String = "",
    val ownerId: String = "",
    val text: String = "",
    val visibility: String = "PUBLIC",
    val reactions: Map<String, String> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Community(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val name: String = "",
    val description: String = "",
    val memberUids: List<String> = emptyList(),
    val linkedGroupIds: List<String> = emptyList(),
    val announcementText: String = "",
    val avatarUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class MessageSearchHit(
    val chatId: String,
    val chatTitle: String,
    val message: ChatMessage,
)

@Keep
@IgnoreExtraProperties
data class SavedSticker(
    @DocumentId val id: String = "",
    val url: String = "",
    val title: String = "",
    val isFavorite: Boolean = false,
    val lastUsedMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

const val VERDE_ADMIN_EMAIL = "romendraroy4@gmail.com"
const val VERDE_TEST_ADMIN_EMAIL = "tester@verdechat.test"
val VERDE_ADMIN_EMAILS = setOf(VERDE_ADMIN_EMAIL, VERDE_TEST_ADMIN_EMAIL)

fun isVerdeAdminUser(email: String?, emailVerified: Boolean): Boolean =
    emailVerified && email?.lowercase()?.let { it in VERDE_ADMIN_EMAILS } == true

enum class FeedbackCategory(val label: String) {
    BUG("Bug Report"),
    FEATURE("Feature Request"),
    FEEDBACK("Feedback"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): FeedbackCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FEEDBACK
    }
}

enum class FeedbackStatus(val label: String) {
    OPEN("Open"),
    IN_REVIEW("In Review"),
    RESOLVED("Resolved");

    companion object {
        fun fromRaw(raw: String?): FeedbackStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class FeedbackReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userEmail: String = "",
    val category: String = FeedbackCategory.FEEDBACK.name,
    val subject: String = "",
    val message: String = "",
    val status: String = FeedbackStatus.OPEN.name,
    val adminNote: String? = null,
    val appVersion: String = "",
    val deviceInfo: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AnnouncementSeverity(val label: String) {
    INFO("Info"),
    UPDATE("Update"),
    WARNING("Warning");

    companion object {
        fun fromRaw(raw: String?): AnnouncementSeverity =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: INFO
    }
}

@Keep
@IgnoreExtraProperties
data class SystemStatusConfig(
    val announcementEnabled: Boolean = false,
    val announcementId: String = "",
    val announcementTitle: String = "",
    val announcementBody: String = "",
    val announcementSeverity: String = AnnouncementSeverity.INFO.name,
    val maintenanceEnabled: Boolean = false,
    val maintenanceTitle: String = "Under maintenance",
    val maintenanceMessage: String = "We are improving VerdeChat. Please check back shortly.",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FeatureFlagsConfig(
    val verdeAiEnabled: Boolean = true,
    val callsEnabled: Boolean = true,
    val statusesEnabled: Boolean = true,
    val channelsEnabled: Boolean = true,
    val gifsEnabled: Boolean = true,
    val stickersEnabled: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val enabledCount: Int
        get() = listOf(
            verdeAiEnabled,
            callsEnabled,
            statusesEnabled,
            channelsEnabled,
            gifsEnabled,
            stickersEnabled,
        ).count { it }

    companion object {
        const val TOTAL_FLAGS = 6
    }
}

data class AdminOverviewStats(
    val discoverableUserCount: Long = 0L,
    val publicChannelCount: Long = 0L,
    val totalReports: Long = 0L,
    val openReports: Long = 0L,
    val inReviewReports: Long = 0L,
    val resolvedReports: Long = 0L,
    val lastRefreshedAtMs: Long = 0L,
)
