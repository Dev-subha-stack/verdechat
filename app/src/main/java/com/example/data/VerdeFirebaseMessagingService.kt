package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray

/**
 * Receives high-priority data-only FCM pushes from VerdeChat Cloud Functions so incoming
 * messages, message requests, and calls alert the user even when the app is backgrounded
 * or terminated — with zero persistent foreground services or polling notifications.
 */
class VerdeFirebaseMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        if (FirebaseApp.getApps(this).isEmpty()) {
            FirebaseApp.initializeApp(this)
        }
        NotificationHelper.ensureChannel(this)
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val appContext = applicationContext
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseApp.initializeApp(appContext)
        }
        val uid = Firebase.auth.currentUser?.uid ?: return
        serviceScope.launch {
            val enabled = runCatching {
                PreferencesManager(appContext).backgroundNotificationsEnabled.first()
            }.getOrDefault(true)
            if (enabled) {
                FcmTokenManager.registerToken(appContext, uid, token)
            }
        }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        val data = remoteMessage.data
        if (data.isEmpty()) return

        val appContext = applicationContext
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseApp.initializeApp(appContext)
        }

        val currentUid = Firebase.auth.currentUser?.uid
        val targetRecipientUid = data["recipientUid"].orEmpty()
        if (currentUid.isNullOrBlank()) return
        if (targetRecipientUid.isNotBlank() && targetRecipientUid != currentUid) return

        val notificationsEnabled = runCatching {
            runBlocking {
                withTimeoutOrNull(1_500L) {
                    PreferencesManager(appContext).backgroundNotificationsEnabled.first()
                } ?: true
            }
        }.getOrDefault(true)
        if (!notificationsEnabled) return

        when (data["type"].orEmpty()) {
            TYPE_CHAT_MESSAGE -> handleChatMessagePush(currentUid, data)
            TYPE_MESSAGE_REQUEST -> handleMessageRequestPush(data)
            TYPE_INCOMING_CALL -> handleIncomingCallPush(data)
            TYPE_CALL_ENDED -> handleCallEndedPush(data)
            else -> {
                // Fallback if a generic message push arrives without explicit type
                if (!data["chatId"].isNullOrBlank()) {
                    handleChatMessagePush(currentUid, data)
                }
            }
        }
    }

    private fun handleChatMessagePush(currentUid: String, data: Map<String, String>) {
        val chatId = data["chatId"]?.trim().orEmpty()
        if (chatId.isEmpty()) return

        val senderId = data["senderId"]?.trim().orEmpty()
        if (senderId.isBlank() || senderId == currentUid) return

        val messageId = data["messageId"]?.trim().orEmpty()
        if (messageId.isNotEmpty() && !MessageNotificationState.tryClaimMessageId(applicationContext, messageId)) {
            return
        }

        // Skip if user already has this conversation open on screen
        if (MessageNotificationState.isAppInForeground &&
            chatId == MessageNotificationState.activeOpenChatId
        ) {
            return
        }

        val chatTitle = data["chatTitle"]?.trim().orEmpty().ifBlank {
            data["senderName"]?.trim().orEmpty().ifBlank { "VerdeChat" }
        }
        val senderName = data["senderName"]?.trim().orEmpty().ifBlank { chatTitle }
        val senderPhotoUrl = data["senderPhotoUrl"]?.trim().takeUnless { it.isNullOrBlank() }
        val isGroup = data["isGroup"].equals("true", ignoreCase = true)
        val messageType = data["messageType"]?.trim().orEmpty().ifBlank { "TEXT" }
        val rawText = data["messageText"].orEmpty()
        val previewText = NotificationHelper.formatMessagePreview(messageType, rawText)
        val timestampMs = data["timestampMs"]?.toLongOrNull() ?: System.currentTimeMillis()
        val memberUids = parseMemberUids(data["memberUids"])

        val seenKey = MessageNotificationState.snapshotKeyRaw(
            updatedSeconds = timestampMs / 1000L,
            senderId = senderId,
            type = messageType,
            text = rawText.ifBlank { previewText },
        )
        // Coordinate with foreground Firestore listener so we never double-notify
        if (!MessageNotificationState.tryClaimIncomingAlert(
                context = applicationContext,
                chatId = chatId,
                senderId = senderId,
                text = rawText.ifBlank { previewText },
                timestampMs = timestampMs,
                seenKey = seenKey,
            )
        ) {
            return
        }

        val avatarBitmap = runCatching {
            runBlocking {
                withTimeoutOrNull(4_500L) {
                    NotificationHelper.loadAvatarBitmap(
                        context = applicationContext,
                        avatarKey = if (isGroup) "chat_$chatId" else "user_$senderId",
                        remoteUrl = senderPhotoUrl,
                        senderId = senderId,
                        chatId = chatId,
                        isGroup = isGroup,
                    )
                }
            }
        }.getOrNull()

        NotificationHelper.showIncomingMessageNotification(
            context = applicationContext,
            chatId = chatId,
            chatTitle = chatTitle,
            senderName = senderName,
            senderId = senderId,
            senderPhotoUrl = senderPhotoUrl,
            avatarBitmap = avatarBitmap,
            isGroup = isGroup,
            messageText = previewText,
            memberUids = memberUids,
            timestampMs = timestampMs,
        )
    }

    private fun handleMessageRequestPush(data: Map<String, String>) {
        val chatId = data["chatId"]?.trim().orEmpty()
        if (chatId.isEmpty()) return
        if (MessageNotificationState.isAppInForeground &&
            chatId == MessageNotificationState.activeOpenChatId
        ) {
            return
        }
        val senderId = data["senderId"]?.trim().orEmpty()
        val senderName = data["senderName"]?.trim().orEmpty().ifBlank { "Someone" }
        val senderPhotoUrl = data["senderPhotoUrl"]?.trim().takeUnless { it.isNullOrBlank() }
        val timestampMs = data["timestampMs"]?.toLongOrNull() ?: System.currentTimeMillis()
        val messageId = data["messageId"]?.trim().orEmpty()
        if (messageId.isNotEmpty() && !MessageNotificationState.tryClaimMessageId(applicationContext, messageId)) {
            return
        }

        val avatarBitmap = if (senderId.isNotEmpty()) {
            runCatching {
                runBlocking {
                    withTimeoutOrNull(4_000L) {
                        NotificationHelper.loadAvatarBitmap(
                            context = applicationContext,
                            avatarKey = "user_$senderId",
                            remoteUrl = senderPhotoUrl,
                            senderId = senderId,
                            chatId = chatId,
                            isGroup = false,
                        )
                    }
                }
            }.getOrNull()
        } else null

        NotificationHelper.showMessageRequestNotification(
            context = applicationContext,
            chatId = chatId,
            senderName = senderName,
            avatarBitmap = avatarBitmap,
            timestampMs = timestampMs,
        )
    }

    private fun handleIncomingCallPush(data: Map<String, String>) {
        val sessionId = data["sessionId"]?.trim().orEmpty()
        if (sessionId.isEmpty()) return
        if (MessageNotificationState.activeCallSessionId == sessionId) return
        val callerName = data["callerName"]?.trim().orEmpty().ifBlank { "VerdeChat" }
        val isVideo = data["callType"].equals("VIDEO", ignoreCase = true)
        val createdMs = data["timestampMs"]?.toLongOrNull() ?: System.currentTimeMillis()
        if (System.currentTimeMillis() - createdMs > CALL_STALE_WINDOW_MS) {
            Log.d(TAG, "Ignoring stale incoming call push for $sessionId")
            return
        }
        NotificationHelper.showIncomingCallNotification(
            context = applicationContext,
            sessionId = sessionId,
            callerName = callerName,
            isVideo = isVideo,
        )
    }

    private fun handleCallEndedPush(data: Map<String, String>) {
        val sessionId = data["sessionId"]?.trim().orEmpty()
        if (sessionId.isEmpty()) return
        NotificationHelper.cancelCallNotification(applicationContext, sessionId)
    }

    private fun parseMemberUids(raw: String?): List<String> {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return emptyList()
        return if (value.startsWith("[")) {
            runCatching {
                val arr = JSONArray(value)
                buildList {
                    for (i in 0 until arr.length()) {
                        val item = arr.optString(i).trim()
                        if (item.isNotEmpty()) add(item)
                    }
                }
            }.getOrDefault(emptyList())
        } else {
            value.split(',').mapNotNull { it.trim().takeIf(String::isNotEmpty) }
        }
    }

    private companion object {
        const val TAG = "VerdeFcmService"
        const val TYPE_CHAT_MESSAGE = "chat_message"
        const val TYPE_MESSAGE_REQUEST = "message_request"
        const val TYPE_INCOMING_CALL = "incoming_call"
        const val TYPE_CALL_ENDED = "call_ended"
        const val CALL_STALE_WINDOW_MS = 90_000L
    }
}
