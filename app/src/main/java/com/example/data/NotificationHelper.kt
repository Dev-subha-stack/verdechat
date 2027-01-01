package com.example.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import android.util.Base64
import android.util.Log
import android.util.LruCache
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.min

/**
 * Shared notification coordination state between the foreground MessagingViewModel
 * and VerdeFirebaseMessagingService so incoming messages are never double-notified,
 * message histories stack per conversation, and group summaries update accurately.
 */
object MessageNotificationState {
    private const val PREFS_NAME = "verdechat_notif_state"
    private const val KEY_SEEN_PREFIX = "seen_"
    private const val KEY_HISTORY_PREFIX = "hist_"
    private const val KEY_LAST_ALERT_PREFIX = "last_alert_"
    private const val KEY_SEEN_MSG_IDS = "seen_msg_ids"
    private const val KEY_ACTIVE_CHATS = "active_notif_chats"
    private const val MAX_HISTORY_LINES = 6
    private const val MAX_SEEN_MSG_IDS = 120
    private const val DUPLICATE_ALERT_WINDOW_MS = 12_000L

    @Volatile
    var isAppInForeground: Boolean = false

    @Volatile
    var activeOpenChatId: String? = null

    @Volatile
    var activeCallSessionId: String? = null

    data class CachedLine(
        val senderName: String,
        val text: String,
        val timestampMs: Long,
        val isFromMe: Boolean,
    )

    data class ActiveConversationSummary(
        val chatId: String,
        val chatTitle: String,
        val lastLine: String,
        val timestampMs: Long,
        val unreadCount: Int,
    )

    fun snapshotKey(chat: ChatThread): String =
        "${chat.updatedAt?.seconds ?: 0L}|${chat.lastMessageSenderId}|${chat.lastMessageType}|${chat.lastMessageText}"

    fun snapshotKeyRaw(
        updatedSeconds: Long,
        senderId: String,
        type: String,
        text: String,
    ): String = "$updatedSeconds|$senderId|$type|$text"

    @Synchronized
    fun tryClaimMessageId(context: Context, messageId: String): Boolean {
        if (messageId.isBlank()) return true
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_SEEN_MSG_IDS, null).orEmpty()
        val list = if (raw.isBlank()) mutableListOf() else raw.split('\n').toMutableList()
        if (messageId in list) return false
        list.add(messageId)
        val trimmed = list.takeLast(MAX_SEEN_MSG_IDS)
        prefs.edit().putString(KEY_SEEN_MSG_IDS, trimmed.joinToString("\n")).apply()
        return true
    }

    /**
     * Prevents duplicate alerts when both FCM and the foreground Firestore listener observe
     * the same incoming message a few milliseconds apart (with slightly different server timestamps).
     */
    @Synchronized
    fun tryClaimIncomingAlert(
        context: Context,
        chatId: String,
        senderId: String,
        text: String,
        timestampMs: Long,
        seenKey: String,
    ): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existingSeen = prefs.getString(KEY_SEEN_PREFIX + chatId, null)
        if (existingSeen == seenKey) return false

        val lastAlertRaw = prefs.getString(KEY_LAST_ALERT_PREFIX + chatId, null)
        if (!lastAlertRaw.isNullOrBlank()) {
            val parts = lastAlertRaw.split('\u001f')
            if (parts.size == 3) {
                val prevTs = parts[0].toLongOrNull() ?: 0L
                val prevSender = parts[1]
                val prevText = parts[2]
                if (prevSender == senderId &&
                    prevText == text &&
                    abs(timestampMs - prevTs) < DUPLICATE_ALERT_WINDOW_MS
                ) {
                    prefs.edit().putString(KEY_SEEN_PREFIX + chatId, seenKey).apply()
                    return false
                }
            }
        }

        prefs.edit()
            .putString(KEY_SEEN_PREFIX + chatId, seenKey)
            .putString(KEY_LAST_ALERT_PREFIX + chatId, "$timestampMs\u001f$senderId\u001f$text")
            .apply()
        return true
    }

    @Synchronized
    fun markSeen(context: Context, chatId: String, key: String) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SEEN_PREFIX + chatId, key)
            .apply()
    }

    fun getHistory(context: Context, chatId: String): List<CachedLine> {
        val raw = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_HISTORY_PREFIX + chatId, null)
            ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val text = obj.optString("text").trim()
                    if (text.isEmpty()) continue
                    add(
                        CachedLine(
                            senderName = obj.optString("sender"),
                            text = text,
                            timestampMs = obj.optLong("ts", System.currentTimeMillis()),
                            isFromMe = obj.optBoolean("me", false),
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun appendHistory(context: Context, chatId: String, line: CachedLine): List<CachedLine> {
        val current = getHistory(context, chatId).toMutableList()
        val last = current.lastOrNull()
        val isDuplicate = last != null &&
            last.text == line.text &&
            last.senderName == line.senderName &&
            last.isFromMe == line.isFromMe &&
            abs(last.timestampMs - line.timestampMs) < 3_000L
        if (!isDuplicate) {
            current.add(line)
        }
        val trimmed = current.takeLast(MAX_HISTORY_LINES)
        val arr = JSONArray()
        trimmed.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("sender", item.senderName)
                    put("text", item.text)
                    put("ts", item.timestampMs)
                    put("me", item.isFromMe)
                }
            )
        }
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_HISTORY_PREFIX + chatId, arr.toString())
            .apply()
        return trimmed
    }

    fun clearHistory(context: Context, chatId: String) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_HISTORY_PREFIX + chatId)
            .apply()
        removeActiveConversation(context, chatId)
    }

    @Synchronized
    fun recordActiveConversation(context: Context, summary: ActiveConversationSummary) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val map = parseActiveMap(prefs.getString(KEY_ACTIVE_CHATS, null))
        map[summary.chatId] = summary
        prefs.edit().putString(KEY_ACTIVE_CHATS, serializeActiveMap(map)).apply()
    }

    @Synchronized
    fun removeActiveConversation(context: Context, chatId: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val map = parseActiveMap(prefs.getString(KEY_ACTIVE_CHATS, null))
        if (map.remove(chatId) != null) {
            prefs.edit().putString(KEY_ACTIVE_CHATS, serializeActiveMap(map)).apply()
        }
    }

    @Synchronized
    fun getActiveConversations(context: Context): List<ActiveConversationSummary> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return parseActiveMap(prefs.getString(KEY_ACTIVE_CHATS, null))
            .values
            .sortedByDescending { it.timestampMs }
    }

    private fun parseActiveMap(raw: String?): MutableMap<String, ActiveConversationSummary> {
        val result = mutableMapOf<String, ActiveConversationSummary>()
        if (raw.isNullOrBlank()) return result
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val chatId = obj.optString("id")
                if (chatId.isBlank()) continue
                result[chatId] = ActiveConversationSummary(
                    chatId = chatId,
                    chatTitle = obj.optString("title", "Chat"),
                    lastLine = obj.optString("line", "New message"),
                    timestampMs = obj.optLong("ts", System.currentTimeMillis()),
                    unreadCount = obj.optInt("count", 1).coerceAtLeast(1),
                )
            }
        }
        return result
    }

    private fun serializeActiveMap(map: Map<String, ActiveConversationSummary>): String {
        val arr = JSONArray()
        map.values.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.chatId)
                    put("title", s.chatTitle)
                    put("line", s.lastLine)
                    put("ts", s.timestampMs)
                    put("count", s.unreadCount)
                }
            )
        }
        return arr.toString()
    }

    fun clearAll(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }
}

object NotificationHelper {
    const val CHANNEL_ID = "verdechat_messages"
    const val GROUP_KEY_MESSAGES = "com.example.verdechat.MESSAGES"
    const val KEY_TEXT_REPLY = "key_text_reply"
    const val EXTRA_CHAT_ID = "extra_chat_id"
    const val EXTRA_CHAT_TITLE = "extra_chat_title"
    const val EXTRA_SENDER_NAME = "extra_sender_name"
    const val EXTRA_SENDER_ID = "extra_sender_id"
    const val EXTRA_SENDER_PHOTO_URL = "extra_sender_photo_url"
    const val EXTRA_IS_GROUP = "extra_is_group"
    const val EXTRA_MESSAGE_TEXT = "extra_message_text"
    const val EXTRA_MEMBER_UIDS = "extra_member_uids"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val ACTION_REPLY = "com.example.ACTION_NOTIFICATION_REPLY"
    const val ACTION_MARK_READ = "com.example.ACTION_NOTIFICATION_MARK_READ"
    const val ACTION_DISMISS = "com.example.ACTION_NOTIFICATION_DISMISS"

    const val EXTRA_INCOMING_CALL_SESSION_ID = "extra_incoming_call_session_id"
    const val EXTRA_AUTO_ANSWER_CALL = "extra_auto_answer_call"
    const val ACTION_DECLINE_CALL = "com.example.ACTION_DECLINE_CALL"

    const val CALL_CHANNEL_ID = "verdechat_calls_v2"
    private const val SUMMARY_NOTIFICATION_ID = 42000
    private const val AVATAR_SIZE_PX = 160

    private val avatarMemoryCache = LruCache<String, Bitmap>(24)
    private val avatarScope = CoroutineScope(Dispatchers.IO)

    fun chatNotificationId(chatId: String): Int =
        ((chatId.hashCode() and 0x0FFFFFFF) * 4) + 50_000

    fun formatMessagePreview(messageType: String, rawText: String): String {
        val clean = rawText.trim()
        return when (messageType.uppercase()) {
            "IMAGE" -> if (clean.isNotEmpty() && !clean.equals("Photo", true)) "📷 $clean" else "📷 Photo"
            "VIDEO" -> if (clean.isNotEmpty() && !clean.equals("Video", true)) "🎥 $clean" else "🎥 Video"
            "AUDIO" -> "🎤 Voice message"
            "GIF" -> "GIF"
            "STICKER" -> "Sticker"
            "DOCUMENT" -> if (clean.isNotEmpty()) "📄 $clean" else "📄 Document"
            "LOCATION" -> if (clean.isNotEmpty()) "📍 $clean" else "📍 Location"
            "POLL" -> if (clean.isNotEmpty()) "📊 $clean" else "📊 Poll"
            "SPLIT_BILL" -> if (clean.isNotEmpty()) "💸 $clean" else "💸 Split bill"
            else -> clean.ifBlank { "New message" }
        }
    }

    fun ensureChannel(context: Context) {
        val appContext = context.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val channel = NotificationChannel(
                CHANNEL_ID,
                "Messages",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Incoming chat messages with quick direct reply"
                enableVibration(true)
                enableLights(true)
                lightColor = 0xFF00A884.toInt()
                setShowBadge(true)
            }
            nm.createNotificationChannel(channel)

            val callChannel = NotificationChannel(
                CALL_CHANNEL_ID,
                "Incoming Calls",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Full-screen voice and video call alerts"
                setSound(null, null)
                enableVibration(false)
                setShowBadge(true)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(callChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun cancelNotification(context: Context, chatId: String) {
        val appContext = context.applicationContext
        val notificationId = chatNotificationId(chatId)
        MessageNotificationState.clearHistory(appContext, chatId)
        NotificationManagerCompat.from(appContext).cancel(notificationId)
        updateGroupSummaryNotification(appContext)
    }

    fun cancelCallNotification(context: Context, sessionId: String) {
        CallAudioCuePlayer.stopForSession(sessionId)
        val notificationId = ("call_$sessionId").hashCode() and 0x7FFFFFFF
        NotificationManagerCompat.from(context.applicationContext).cancel(notificationId)
    }

    fun clearAllChatNotifications(context: Context) {
        val appContext = context.applicationContext
        val nm = NotificationManagerCompat.from(appContext)
        MessageNotificationState.getActiveConversations(appContext).forEach { convo ->
            nm.cancel(chatNotificationId(convo.chatId))
        }
        nm.cancel(SUMMARY_NOTIFICATION_ID)
        MessageNotificationState.clearAll(appContext)
    }

    suspend fun loadAvatarBitmap(
        context: Context,
        avatarKey: String,
        remoteUrl: String?,
        senderId: String,
        chatId: String,
        isGroup: Boolean,
    ): Bitmap? = withContext(Dispatchers.IO) {
        avatarMemoryCache.get(avatarKey)?.let { return@withContext it }

        val cacheFile = avatarCacheFile(context, avatarKey)
        if (cacheFile.exists() && System.currentTimeMillis() - cacheFile.lastModified() < 6 * 60 * 60 * 1000L) {
            BitmapFactory.decodeFile(cacheFile.absolutePath)?.let { cached ->
                avatarMemoryCache.put(avatarKey, cached)
                return@withContext cached
            }
        }

        val resolvedSource = remoteUrl?.takeIf { it.isNotBlank() }
            ?: fetchPhotoUrlFromFirestore(context, senderId, chatId, isGroup)
            ?: return@withContext null

        val rawBitmap = when {
            resolvedSource.startsWith("http://", true) || resolvedSource.startsWith("https://", true) ->
                downloadBitmap(resolvedSource)
            resolvedSource.startsWith("data:image", true) || resolvedSource.length > 200 ->
                decodeBase64Bitmap(resolvedSource)
            else -> null
        } ?: return@withContext null

        val circular = toCircularBitmap(rawBitmap, AVATAR_SIZE_PX)
        if (rawBitmap !== circular && !rawBitmap.isRecycled) {
            rawBitmap.recycle()
        }
        avatarMemoryCache.put(avatarKey, circular)
        runCatching {
            FileOutputStream(cacheFile).use { out ->
                circular.compress(Bitmap.CompressFormat.PNG, 90, out)
            }
        }
        circular
    }

    private fun getCachedAvatarBitmap(context: Context, avatarKey: String): Bitmap? {
        avatarMemoryCache.get(avatarKey)?.let { return it }
        val file = avatarCacheFile(context, avatarKey)
        if (!file.exists()) return null
        return BitmapFactory.decodeFile(file.absolutePath)?.also {
            avatarMemoryCache.put(avatarKey, it)
        }
    }

    private fun avatarCacheFile(context: Context, avatarKey: String): File {
        val dir = File(context.applicationContext.cacheDir, "notif_avatars")
        if (!dir.exists()) dir.mkdirs()
        val safeName = avatarKey.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(80)
        return File(dir, "$safeName.png")
    }

    private suspend fun fetchPhotoUrlFromFirestore(
        context: Context,
        senderId: String,
        chatId: String,
        isGroup: Boolean,
    ): String? {
        return try {
            val appContext = context.applicationContext
            if (FirebaseApp.getApps(appContext).isEmpty()) {
                FirebaseApp.initializeApp(appContext)
            }
            val db = FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
            if (isGroup && chatId.isNotBlank()) {
                db.collection("chats").document(chatId).get().await()
                    .getString("avatarUrl")?.takeIf { it.isNotBlank() }
            } else if (senderId.isNotBlank()) {
                db.collection("users_public").document(senderId).get().await()
                    .getString("photoUrl")?.takeIf { it.isNotBlank() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun downloadBitmap(urlStr: String): Bitmap? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 4_000
                readTimeout = 4_000
                instanceFollowRedirects = true
            }
            if (conn.responseCode !in 200..299) return null
            conn.inputStream.use { stream -> BitmapFactory.decodeStream(stream) }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun decodeBase64Bitmap(dataUrl: String): Bitmap? {
        return try {
            val base64Part = if (dataUrl.contains(',')) dataUrl.substringAfter(',') else dataUrl
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    private fun toCircularBitmap(source: Bitmap, sizePx: Int): Bitmap {
        val output = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val radius = sizePx / 2f
        canvas.drawCircle(radius, radius, radius, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)

        val side = min(source.width, source.height)
        val left = (source.width - side) / 2
        val top = (source.height - side) / 2
        val srcRect = Rect(left, top, left + side, top + side)
        val dstRect = Rect(0, 0, sizePx, sizePx)
        canvas.drawBitmap(source, srcRect, dstRect, paint)
        return output
    }

    fun showIncomingCallNotification(
        context: Context,
        sessionId: String,
        callerName: String,
        isVideo: Boolean,
    ) {
        val appContext = context.applicationContext
        if (!hasNotificationPermission(appContext)) return
        ensureChannel(appContext)
        val notificationId = ("call_$sessionId").hashCode() and 0x7FFFFFFF

        val fullScreenIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            data = Uri.parse("verdechat://call/$sessionId")
            putExtra(EXTRA_INCOMING_CALL_SESSION_ID, sessionId)
            putExtra(EXTRA_AUTO_ANSWER_CALL, false)
        }
        val fullScreenPending = PendingIntent.getActivity(
            appContext,
            notificationId,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val answerIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            data = Uri.parse("verdechat://call/$sessionId/answer")
            putExtra(EXTRA_INCOMING_CALL_SESSION_ID, sessionId)
            putExtra(EXTRA_AUTO_ANSWER_CALL, true)
        }
        val answerPending = PendingIntent.getActivity(
            appContext,
            notificationId + 1,
            answerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val declineIntent = Intent(appContext, CallActionReceiver::class.java).apply {
            `package` = appContext.packageName
            action = ACTION_DECLINE_CALL
            data = Uri.parse("verdechat://call/$sessionId/decline")
            putExtra(EXTRA_INCOMING_CALL_SESSION_ID, sessionId)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        val declinePending = PendingIntent.getBroadcast(
            appContext,
            notificationId + 2,
            declineIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val callLabel = if (isVideo) "Incoming video call" else "Incoming voice call"
        val notification = NotificationCompat.Builder(appContext, CALL_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_chat)
            .setColor(0xFF00A884.toInt())
            .setContentTitle(callerName.ifBlank { "VerdeChat" })
            .setContentText(callLabel)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setSilent(true)
            .setContentIntent(fullScreenPending)
            .setFullScreenIntent(fullScreenPending, true)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Decline", declinePending)
            .addAction(android.R.drawable.ic_menu_call, "Answer", answerPending)
            .build()
        try {
            NotificationManagerCompat.from(appContext).notify(notificationId, notification)
            CallAudioCuePlayer.startIncomingRingtone(appContext, sessionId)
        } catch (se: SecurityException) {
            Log.w("NotificationHelper", "Notification permission missing", se)
        }
    }

    fun showIncomingMessageNotification(
        context: Context,
        chatId: String,
        chatTitle: String,
        senderName: String,
        messageText: String,
        memberUids: List<String> = emptyList(),
        senderId: String = "",
        senderPhotoUrl: String? = null,
        avatarBitmap: Bitmap? = null,
        isGroup: Boolean = false,
        sentReplyPreview: String? = null,
        replyErrorText: String? = null,
        onlyAlertOnce: Boolean = false,
        timestampMs: Long = System.currentTimeMillis(),
    ) {
        val appContext = context.applicationContext
        if (!hasNotificationPermission(appContext)) return
        ensureChannel(appContext)

        val notificationId = chatNotificationId(chatId)
        val cleanText = messageText.ifBlank { "New message" }
        val cleanSender = senderName.ifBlank { chatTitle }
        val resolvedIsGroup = isGroup || (chatTitle != cleanSender && chatTitle.isNotBlank())
        val avatarKey = if (resolvedIsGroup) "chat_$chatId" else "user_${senderId.ifBlank { cleanSender }}"
        val effectiveAvatar = avatarBitmap ?: getCachedAvatarBitmap(appContext, avatarKey)

        // If avatar isn't cached yet (e.g. foreground ViewModel path), fetch it asynchronously and refresh silently
        if (effectiveAvatar == null && (senderId.isNotBlank() || !senderPhotoUrl.isNullOrBlank())) {
            avatarScope.launch {
                val loaded = loadAvatarBitmap(
                    context = appContext,
                    avatarKey = avatarKey,
                    remoteUrl = senderPhotoUrl,
                    senderId = senderId,
                    chatId = chatId,
                    isGroup = resolvedIsGroup,
                )
                if (loaded != null) {
                    val stillActive = MessageNotificationState.getActiveConversations(appContext)
                        .any { it.chatId == chatId }
                    if (stillActive) {
                        postMessageNotification(
                            appContext = appContext,
                            notificationId = notificationId,
                            chatId = chatId,
                            chatTitle = chatTitle,
                            cleanSender = cleanSender,
                            senderId = senderId,
                            senderPhotoUrl = senderPhotoUrl,
                            avatarBitmap = loaded,
                            isGroup = resolvedIsGroup,
                            cleanText = cleanText,
                            memberUids = memberUids,
                            history = MessageNotificationState.getHistory(appContext, chatId),
                            replyErrorText = null,
                            onlyAlertOnce = true,
                            timestampMs = timestampMs,
                        )
                    }
                }
            }
        }

        val history = when {
            !replyErrorText.isNullOrBlank() -> MessageNotificationState.getHistory(appContext, chatId)
            !sentReplyPreview.isNullOrBlank() -> MessageNotificationState.appendHistory(
                appContext,
                chatId,
                MessageNotificationState.CachedLine(
                    senderName = "You",
                    text = sentReplyPreview,
                    timestampMs = System.currentTimeMillis(),
                    isFromMe = true,
                ),
            )
            else -> MessageNotificationState.appendHistory(
                appContext,
                chatId,
                MessageNotificationState.CachedLine(
                    senderName = cleanSender,
                    text = cleanText,
                    timestampMs = timestampMs,
                    isFromMe = false,
                ),
            )
        }

        val lastLine = history.lastOrNull()
        val summaryPreview = when {
            !replyErrorText.isNullOrBlank() -> replyErrorText
            lastLine?.isFromMe == true -> "You: ${lastLine.text}"
            resolvedIsGroup && lastLine != null -> "${lastLine.senderName}: ${lastLine.text}"
            else -> lastLine?.text ?: cleanText
        }
        val unreadCount = history.count { !it.isFromMe }.coerceAtLeast(1)
        MessageNotificationState.recordActiveConversation(
            appContext,
            MessageNotificationState.ActiveConversationSummary(
                chatId = chatId,
                chatTitle = chatTitle,
                lastLine = summaryPreview,
                timestampMs = lastLine?.timestampMs ?: timestampMs,
                unreadCount = unreadCount,
            ),
        )

        postMessageNotification(
            appContext = appContext,
            notificationId = notificationId,
            chatId = chatId,
            chatTitle = chatTitle,
            cleanSender = cleanSender,
            senderId = senderId,
            senderPhotoUrl = senderPhotoUrl,
            avatarBitmap = effectiveAvatar,
            isGroup = resolvedIsGroup,
            cleanText = cleanText,
            memberUids = memberUids,
            history = history,
            replyErrorText = replyErrorText,
            onlyAlertOnce = onlyAlertOnce,
            timestampMs = timestampMs,
        )
        updateGroupSummaryNotification(appContext)
    }

    private fun postMessageNotification(
        appContext: Context,
        notificationId: Int,
        chatId: String,
        chatTitle: String,
        cleanSender: String,
        senderId: String,
        senderPhotoUrl: String?,
        avatarBitmap: Bitmap?,
        isGroup: Boolean,
        cleanText: String,
        memberUids: List<String>,
        history: List<MessageNotificationState.CachedLine>,
        replyErrorText: String?,
        onlyAlertOnce: Boolean,
        timestampMs: Long,
    ) {
        val remoteInput = RemoteInput.Builder(KEY_TEXT_REPLY)
            .setLabel("Reply")
            .build()

        val replyIntent = Intent(appContext, NotificationReplyReceiver::class.java).apply {
            `package` = appContext.packageName
            action = ACTION_REPLY
            data = Uri.parse("verdechat://reply/$chatId")
            putExtra(EXTRA_CHAT_ID, chatId)
            putExtra(EXTRA_CHAT_TITLE, chatTitle)
            putExtra(EXTRA_SENDER_NAME, cleanSender)
            putExtra(EXTRA_SENDER_ID, senderId)
            putExtra(EXTRA_SENDER_PHOTO_URL, senderPhotoUrl)
            putExtra(EXTRA_IS_GROUP, isGroup)
            putExtra(EXTRA_MESSAGE_TEXT, cleanText)
            putStringArrayListExtra(EXTRA_MEMBER_UIDS, ArrayList(memberUids))
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        val replyPendingIntent = PendingIntent.getBroadcast(
            appContext,
            notificationId,
            replyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
        )
        val replyAction = NotificationCompat.Action.Builder(
            android.R.drawable.ic_menu_send,
            "Reply",
            replyPendingIntent,
        )
            .addRemoteInput(remoteInput)
            .setAllowGeneratedReplies(true)
            .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_REPLY)
            .setShowsUserInterface(false)
            .build()

        val markReadIntent = Intent(appContext, NotificationReplyReceiver::class.java).apply {
            `package` = appContext.packageName
            action = ACTION_MARK_READ
            data = Uri.parse("verdechat://read/$chatId")
            putExtra(EXTRA_CHAT_ID, chatId)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        val markReadPendingIntent = PendingIntent.getBroadcast(
            appContext,
            notificationId + 1,
            markReadIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val markReadAction = NotificationCompat.Action.Builder(
            0,
            "Mark as read",
            markReadPendingIntent,
        )
            .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_MARK_AS_READ)
            .setShowsUserInterface(false)
            .build()

        val openAppIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            data = Uri.parse("verdechat://chat/$chatId")
            putExtra(EXTRA_CHAT_ID, chatId)
        }
        val openPendingIntent = PendingIntent.getActivity(
            appContext,
            notificationId + 2,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val dismissIntent = Intent(appContext, NotificationReplyReceiver::class.java).apply {
            `package` = appContext.packageName
            action = ACTION_DISMISS
            data = Uri.parse("verdechat://dismiss/$chatId")
            putExtra(EXTRA_CHAT_ID, chatId)
            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
        }
        val dismissPendingIntent = PendingIntent.getBroadcast(
            appContext,
            notificationId + 3,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val mePerson = Person.Builder().setName("You").build()
        val peerIcon = avatarBitmap?.let { IconCompat.createWithBitmap(it) }
        val messagingStyle = NotificationCompat.MessagingStyle(mePerson)
            .setConversationTitle(if (isGroup) chatTitle else null)
            .setGroupConversation(isGroup)

        if (history.isEmpty()) {
            val peerPerson = Person.Builder()
                .setName(cleanSender)
                .apply { if (peerIcon != null && !isGroup) setIcon(peerIcon) }
                .build()
            messagingStyle.addMessage(cleanText, timestampMs, peerPerson)
        } else {
            history.forEach { item ->
                val person = if (item.isFromMe) {
                    mePerson
                } else {
                    Person.Builder()
                        .setName(item.senderName.ifBlank { cleanSender })
                        .apply {
                            if (peerIcon != null && (!isGroup || item.senderName == cleanSender)) {
                                setIcon(peerIcon)
                            }
                        }
                        .build()
                }
                messagingStyle.addMessage(item.text, item.timestampMs, person)
            }
        }

        val lastLine = history.lastOrNull()
        val summaryText = when {
            !replyErrorText.isNullOrBlank() -> replyErrorText
            lastLine?.isFromMe == true -> "You: ${lastLine.text}"
            else -> lastLine?.text ?: cleanText
        }

        val publicNotification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_chat)
            .setColor(0xFF00A884.toInt())
            .setContentTitle(chatTitle)
            .setContentText("New message")
            .build()

        val builder = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_chat)
            .setColor(0xFF00A884.toInt())
            .setContentTitle(chatTitle)
            .setContentText(summaryText)
            .setWhen(lastLine?.timestampMs ?: timestampMs)
            .setShowWhen(true)
            .setStyle(messagingStyle)
            .setContentIntent(openPendingIntent)
            .setDeleteIntent(dismissPendingIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(onlyAlertOnce)
            .setGroup(GROUP_KEY_MESSAGES)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicNotification)
            .addAction(replyAction)
            .addAction(markReadAction)

        if (avatarBitmap != null) {
            builder.setLargeIcon(avatarBitmap)
        }
        if (!replyErrorText.isNullOrBlank()) {
            builder.setSubText(replyErrorText)
        }
        if (!onlyAlertOnce) {
            builder.setDefaults(NotificationCompat.DEFAULT_ALL)
        }

        try {
            NotificationManagerCompat.from(appContext).notify(notificationId, builder.build())
        } catch (se: SecurityException) {
            Log.w("NotificationHelper", "Notification permission missing", se)
        }
    }

    private fun updateGroupSummaryNotification(appContext: Context) {
        if (!hasNotificationPermission(appContext)) return
        val nm = NotificationManagerCompat.from(appContext)
        val active = MessageNotificationState.getActiveConversations(appContext)
        if (active.size < 2) {
            nm.cancel(SUMMARY_NOTIFICATION_ID)
            return
        }

        val totalMessages = active.sumOf { it.unreadCount }
        val summaryTitle = "$totalMessages messages from ${active.size} chats"
        val inboxStyle = NotificationCompat.InboxStyle()
            .setBigContentTitle(summaryTitle)
            .setSummaryText(appContext.getString(R.string.app_name))
        active.take(6).forEach { convo ->
            inboxStyle.addLine("${convo.chatTitle}: ${convo.lastLine}")
        }

        val openAppIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPending = PendingIntent.getActivity(
            appContext,
            SUMMARY_NOTIFICATION_ID,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val summaryNotification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_chat)
            .setColor(0xFF00A884.toInt())
            .setContentTitle(appContext.getString(R.string.app_name))
            .setContentText(summaryTitle)
            .setStyle(inboxStyle)
            .setNumber(totalMessages)
            .setGroup(GROUP_KEY_MESSAGES)
            .setGroupSummary(true)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            .setContentIntent(openPending)
            .setAutoCancel(true)
            .build()

        try {
            nm.notify(SUMMARY_NOTIFICATION_ID, summaryNotification)
        } catch (se: SecurityException) {
            Log.w("NotificationHelper", "Notification permission missing for summary", se)
        }
    }

    fun showMessageRequestNotification(
        context: Context,
        chatId: String,
        senderName: String,
        avatarBitmap: Bitmap? = null,
        timestampMs: Long = System.currentTimeMillis(),
    ) {
        val appContext = context.applicationContext
        ensureChannel(appContext)
        if (!hasNotificationPermission(appContext)) return
        val notificationId = chatNotificationId(chatId)
        val openIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            data = Uri.parse("verdechat://chat/$chatId")
            putExtra(EXTRA_CHAT_ID, chatId)
        }
        val openPendingIntent = PendingIntent.getActivity(
            appContext,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_chat)
            .setColor(0xFF00A884.toInt())
            .setContentTitle("New message request")
            .setContentText("$senderName wants to message you")
            .setWhen(timestampMs)
            .setShowWhen(true)
            .setContentIntent(openPendingIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setGroup(GROUP_KEY_MESSAGES)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)

        if (avatarBitmap != null) {
            builder.setLargeIcon(avatarBitmap)
        }

        try {
            NotificationManagerCompat.from(appContext).notify(notificationId, builder.build())
        } catch (se: SecurityException) {
            Log.w("NotificationHelper", "Notification permission missing", se)
        }
    }
}

class NotificationReplyReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val appContext = context.applicationContext
        val chatId = intent.getStringExtra(NotificationHelper.EXTRA_CHAT_ID) ?: return
        val chatTitle = intent.getStringExtra(NotificationHelper.EXTRA_CHAT_TITLE) ?: "Chat"
        val originalSenderName = intent.getStringExtra(NotificationHelper.EXTRA_SENDER_NAME) ?: chatTitle
        val originalSenderId = intent.getStringExtra(NotificationHelper.EXTRA_SENDER_ID).orEmpty()
        val originalSenderPhotoUrl = intent.getStringExtra(NotificationHelper.EXTRA_SENDER_PHOTO_URL)
        val isGroup = intent.getBooleanExtra(NotificationHelper.EXTRA_IS_GROUP, false)
        val originalMessageText = intent.getStringExtra(NotificationHelper.EXTRA_MESSAGE_TEXT) ?: "New message"
        val fallbackMemberUids = intent.getStringArrayListExtra(NotificationHelper.EXTRA_MEMBER_UIDS)?.toList().orEmpty()
        val notificationId = intent.getIntExtra(
            NotificationHelper.EXTRA_NOTIFICATION_ID,
            NotificationHelper.chatNotificationId(chatId),
        )

        if (intent.action == NotificationHelper.ACTION_DISMISS) {
            NotificationHelper.cancelNotification(appContext, chatId)
            return
        }

        if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseApp.initializeApp(appContext)
        }

        if (intent.action == NotificationHelper.ACTION_MARK_READ) {
            NotificationHelper.cancelNotification(appContext, chatId)
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val user = awaitCurrentUser() ?: return@launch
                    val db = FirebaseFirestore.getInstance(
                        appContext.getString(R.string.firestore_database_id)
                    )
                    val chatRef = db.collection("chats").document(chatId)
                    val chatSnap = runCatching { chatRef.get().await() }.getOrNull()
                    val requestStatus = chatSnap?.getString("requestStatus") ?: "ACCEPTED"
                    if (requestStatus == "PENDING") {
                        // Respect firestore.rules: pending requests hide read receipts
                        return@launch
                    }

                    val unread = chatRef.collection("messages")
                        .whereArrayContains("memberUids", user.uid)
                        .orderBy("createdAt", Query.Direction.DESCENDING)
                        .limit(50L)
                        .get()
                        .await()

                    val batch = db.batch()
                    batch.update(
                        chatRef,
                        mapOf("lastMessageReadBy" to FieldValue.arrayUnion(user.uid)),
                    )
                    unread.documents.forEach { doc ->
                        val senderId = doc.getString("senderId")
                        val readBy = (doc.get("readBy") as? List<*>)?.filterIsInstance<String>().orEmpty()
                        if (senderId != user.uid && user.uid !in readBy) {
                            batch.update(
                                doc.reference,
                                mapOf(
                                    "readBy" to FieldValue.arrayUnion(user.uid),
                                    "updatedAt" to FieldValue.serverTimestamp(),
                                )
                            )
                        }
                    }
                    batch.commit().await()
                } catch (e: Exception) {
                    Log.w("NotificationReply", "Failed marking messages read from notification", e)
                } finally {
                    pendingResult.finish()
                }
            }
            return
        }

        val replyText = RemoteInput.getResultsFromIntent(intent)
            ?.getCharSequence(NotificationHelper.KEY_TEXT_REPLY)
            ?.toString()
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: run {
                NotificationHelper.cancelNotification(appContext, chatId)
                return
            }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val user = awaitCurrentUser()
                if (user == null) {
                    Log.w("NotificationReply", "No signed-in user available for inline reply")
                    NotificationHelper.cancelNotification(appContext, chatId)
                    return@launch
                }

                val db = FirebaseFirestore.getInstance(
                    appContext.getString(R.string.firestore_database_id)
                )
                val chatRef = db.collection("chats").document(chatId)
                val chat = runCatching {
                    chatRef.get().await().toObject(ChatThread::class.java)
                }.getOrNull()

                if (chat != null && user.uid !in chat.memberUids) {
                    Log.w("NotificationReply", "Blocked inline reply: user not a member of chat $chatId")
                    NotificationHelper.showIncomingMessageNotification(
                        context = appContext,
                        chatId = chatId,
                        chatTitle = chatTitle,
                        senderName = originalSenderName,
                        senderId = originalSenderId,
                        senderPhotoUrl = originalSenderPhotoUrl,
                        isGroup = isGroup,
                        messageText = originalMessageText,
                        memberUids = fallbackMemberUids,
                        replyErrorText = "Open VerdeChat to reply safely",
                        onlyAlertOnce = true,
                    )
                    return@launch
                }

                if (chat != null && (chat.isPendingRequest() || chat.isDeclinedRequest())) {
                    NotificationHelper.showIncomingMessageNotification(
                        context = appContext,
                        chatId = chatId,
                        chatTitle = chatTitle,
                        senderName = originalSenderName,
                        senderId = originalSenderId,
                        senderPhotoUrl = originalSenderPhotoUrl,
                        isGroup = isGroup,
                        messageText = originalMessageText,
                        memberUids = chat.memberUids,
                        replyErrorText = "Open VerdeChat to respond to this message request",
                        onlyAlertOnce = true,
                    )
                    return@launch
                }

                val memberUids = chat?.memberUids?.takeIf { it.isNotEmpty() }
                    ?: fallbackMemberUids.takeIf { it.isNotEmpty() }
                    ?: listOf(user.uid)

                val profileName = runCatching {
                    db.collection("users").document(user.uid).get().await()
                        .getString("displayName")?.takeIf { it.isNotBlank() }
                }.getOrNull()
                val senderName = (
                    profileName
                        ?: chat?.memberNames?.get(user.uid)?.takeIf { it.isNotBlank() }
                        ?: user.displayName?.takeIf { it.isNotBlank() }
                        ?: "VerdeChat User"
                    ).take(80)

                val msgId = "m_${UUID.randomUUID().toString().replace("-", "").take(18)}"
                val cleanReply = replyText.take(4000)
                val replySummary = replyText.take(500)

                val payload = mapOf(
                    "chatId" to chatId,
                    "senderId" to user.uid,
                    "senderName" to senderName,
                    "memberUids" to memberUids.take(50),
                    "messageType" to MessageType.TEXT.name,
                    "text" to cleanReply,
                    "reactions" to emptyMap<String, String>(),
                    "starredBy" to emptyList<String>(),
                    "readBy" to listOf(user.uid),
                    "forwarded" to false,
                    "edited" to false,
                    "deletedForEveryone" to false,
                    "deletedForUids" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                val batch = db.batch()
                batch.set(chatRef.collection("messages").document(msgId), payload)
                batch.update(
                    chatRef,
                    mapOf(
                        "lastMessageText" to replySummary,
                        "lastMessageType" to MessageType.TEXT.name,
                        "lastMessageSenderId" to user.uid,
                        "lastMessageSenderName" to senderName,
                        "lastMessageReadBy" to listOf(user.uid),
                        "typingUids" to FieldValue.arrayRemove(user.uid),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.commit().await()

                if (memberUids.size > 1) {
                    NotificationWorkScheduler.enqueueMessageNotify(appContext, chatId, msgId)
                }

                val approxSeconds = System.currentTimeMillis() / 1000L
                MessageNotificationState.tryClaimMessageId(appContext, msgId)
                MessageNotificationState.markSeen(
                    appContext,
                    chatId,
                    MessageNotificationState.snapshotKeyRaw(
                        updatedSeconds = approxSeconds,
                        senderId = user.uid,
                        type = MessageType.TEXT.name,
                        text = replySummary,
                    ),
                )

                val avatarBitmap = if (originalSenderId.isNotBlank() || !originalSenderPhotoUrl.isNullOrBlank()) {
                    withTimeoutOrNull(2_000L) {
                        NotificationHelper.loadAvatarBitmap(
                            context = appContext,
                            avatarKey = if (isGroup) "chat_$chatId" else "user_${originalSenderId.ifBlank { originalSenderName }}",
                            remoteUrl = originalSenderPhotoUrl,
                            senderId = originalSenderId,
                            chatId = chatId,
                            isGroup = isGroup,
                        )
                    }
                } else null

                NotificationHelper.showIncomingMessageNotification(
                    context = appContext,
                    chatId = chatId,
                    chatTitle = chatTitle,
                    senderName = originalSenderName,
                    senderId = originalSenderId,
                    senderPhotoUrl = originalSenderPhotoUrl,
                    avatarBitmap = avatarBitmap,
                    isGroup = isGroup,
                    messageText = originalMessageText,
                    memberUids = memberUids,
                    sentReplyPreview = replyText,
                    onlyAlertOnce = true,
                )
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.WRITE, "chats/$chatId/messages")
                NotificationHelper.showIncomingMessageNotification(
                    context = appContext,
                    chatId = chatId,
                    chatTitle = chatTitle,
                    senderName = originalSenderName,
                    senderId = originalSenderId,
                    senderPhotoUrl = originalSenderPhotoUrl,
                    isGroup = isGroup,
                    messageText = originalMessageText,
                    memberUids = fallbackMemberUids,
                    replyErrorText = "Reply failed to send — tap to open VerdeChat",
                    onlyAlertOnce = true,
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun awaitCurrentUser(): FirebaseUser? {
        val auth = Firebase.auth
        auth.currentUser?.let { return it }
        return withTimeoutOrNull(5000L) {
            suspendCancellableCoroutine { cont ->
                lateinit var listener: FirebaseAuth.AuthStateListener
                listener = FirebaseAuth.AuthStateListener { fa ->
                    val user = fa.currentUser
                    if (user != null && cont.isActive) {
                        fa.removeAuthStateListener(listener)
                        cont.resume(user)
                    }
                }
                auth.addAuthStateListener(listener)
                cont.invokeOnCancellation { auth.removeAuthStateListener(listener) }
            }
        } ?: auth.currentUser
    }
}

class CallActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != NotificationHelper.ACTION_DECLINE_CALL) return
        val appContext = context.applicationContext
        val sessionId = intent.getStringExtra(NotificationHelper.EXTRA_INCOMING_CALL_SESSION_ID) ?: return
        val notificationId = intent.getIntExtra(
            NotificationHelper.EXTRA_NOTIFICATION_ID,
            ("call_$sessionId").hashCode() and 0x7FFFFFFF,
        )
        CallAudioCuePlayer.stopForSession(sessionId)
        NotificationManagerCompat.from(appContext).cancel(notificationId)

        if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseApp.initializeApp(appContext)
        }
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val user = Firebase.auth.currentUser ?: return@launch
                val db = FirebaseFirestore.getInstance(
                    appContext.getString(R.string.firestore_database_id)
                )
                val ref = db.collection("call_sessions").document(sessionId)
                val snap = ref.get().await()
                val memberUids = (snap.get("memberUids") as? List<*>)?.filterIsInstance<String>().orEmpty()
                if (user.uid in memberUids) {
                    ref.update(
                        mapOf(
                            "status" to CallStatus.DECLINED.name,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            } catch (e: Exception) {
                Log.w("CallActionReceiver", "Unable to decline incoming call $sessionId", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
