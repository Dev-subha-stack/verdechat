package com.example.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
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
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlin.coroutines.resume

/**
 * Shared notification coordination state between the foreground MessagingViewModel
 * and the background MessageListenerService so incoming messages are never double-notified
 * and direct-reply notifications stack message history like WhatsApp.
 */
object MessageNotificationState {
    private const val PREFS_NAME = "verdechat_notif_state"
    private const val KEY_SEEN_PREFIX = "seen_"
    private const val KEY_HISTORY_PREFIX = "hist_"
    private const val MAX_HISTORY_LINES = 6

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

    fun snapshotKey(chat: ChatThread): String =
        "${chat.updatedAt?.seconds ?: 0L}|${chat.lastMessageSenderId}|${chat.lastMessageType}|${chat.lastMessageText}"

    fun snapshotKeyRaw(
        updatedSeconds: Long,
        senderId: String,
        type: String,
        text: String,
    ): String = "$updatedSeconds|$senderId|$type|$text"

    fun getSeenKey(context: Context, chatId: String): String? =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_SEEN_PREFIX + chatId, null)

    @Synchronized
    fun tryClaimSeen(context: Context, chatId: String, key: String): Boolean {
        val prefs = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = prefs.getString(KEY_SEEN_PREFIX + chatId, null)
        if (existing == key) return false
        prefs.edit().putString(KEY_SEEN_PREFIX + chatId, key).apply()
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

    fun clearAll(context: Context) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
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
            kotlin.math.abs(last.timestampMs - line.timestampMs) < 3_000L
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
    }
}

object NotificationHelper {
    const val CHANNEL_ID = "verdechat_messages"
    const val GROUP_KEY_MESSAGES = "com.example.verdechat.MESSAGES"
    const val KEY_TEXT_REPLY = "key_text_reply"
    const val EXTRA_CHAT_ID = "extra_chat_id"
    const val EXTRA_CHAT_TITLE = "extra_chat_title"
    const val EXTRA_SENDER_NAME = "extra_sender_name"
    const val EXTRA_MESSAGE_TEXT = "extra_message_text"
    const val EXTRA_MEMBER_UIDS = "extra_member_uids"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val ACTION_REPLY = "com.example.ACTION_NOTIFICATION_REPLY"
    const val ACTION_MARK_READ = "com.example.ACTION_NOTIFICATION_MARK_READ"

    const val EXTRA_INCOMING_CALL_SESSION_ID = "extra_incoming_call_session_id"
    const val EXTRA_AUTO_ANSWER_CALL = "extra_auto_answer_call"
    const val ACTION_DECLINE_CALL = "com.example.ACTION_DECLINE_CALL"

    const val CALL_CHANNEL_ID = "verdechat_calls_v2"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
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
        val notificationId = chatId.hashCode() and 0x7FFFFFFF
        MessageNotificationState.clearHistory(appContext, chatId)
        NotificationManagerCompat.from(appContext).cancel(notificationId)
    }

    fun cancelCallNotification(context: Context, sessionId: String) {
        CallAudioCuePlayer.stopForSession(sessionId)
        val notificationId = ("call_$sessionId").hashCode() and 0x7FFFFFFF
        NotificationManagerCompat.from(context.applicationContext).cancel(notificationId)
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
        sentReplyPreview: String? = null,
        onlyAlertOnce: Boolean = false,
        timestampMs: Long = System.currentTimeMillis(),
    ) {
        val appContext = context.applicationContext
        if (!hasNotificationPermission(appContext)) return
        ensureChannel(appContext)

        val notificationId = chatId.hashCode() and 0x7FFFFFFF
        val cleanText = messageText.ifBlank { "New message" }
        val cleanSender = senderName.ifBlank { chatTitle }

        val history = if (!sentReplyPreview.isNullOrBlank()) {
            MessageNotificationState.appendHistory(
                appContext,
                chatId,
                MessageNotificationState.CachedLine(
                    senderName = "You",
                    text = sentReplyPreview,
                    timestampMs = System.currentTimeMillis(),
                    isFromMe = true,
                ),
            )
        } else {
            MessageNotificationState.appendHistory(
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

        val remoteInput = RemoteInput.Builder(KEY_TEXT_REPLY)
            .setLabel("Reply to $chatTitle")
            .build()

        val replyIntent = Intent(appContext, NotificationReplyReceiver::class.java).apply {
            `package` = appContext.packageName
            action = ACTION_REPLY
            data = Uri.parse("verdechat://reply/$chatId")
            putExtra(EXTRA_CHAT_ID, chatId)
            putExtra(EXTRA_CHAT_TITLE, chatTitle)
            putExtra(EXTRA_SENDER_NAME, cleanSender)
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

        val mePerson = Person.Builder().setName("You").build()
        val isGroupStyle = chatTitle != cleanSender
        val messagingStyle = NotificationCompat.MessagingStyle(mePerson)
            .setConversationTitle(if (isGroupStyle) chatTitle else null)
            .setGroupConversation(isGroupStyle)

        if (history.isEmpty()) {
            val peerPerson = Person.Builder().setName(cleanSender).build()
            messagingStyle.addMessage(cleanText, timestampMs, peerPerson)
        } else {
            history.forEach { item ->
                val person = if (item.isFromMe) {
                    mePerson
                } else {
                    Person.Builder().setName(item.senderName.ifBlank { cleanSender }).build()
                }
                messagingStyle.addMessage(item.text, item.timestampMs, person)
            }
        }

        val lastLine = history.lastOrNull()
        val summaryText = if (lastLine?.isFromMe == true) {
            "You: ${lastLine.text}"
        } else {
            lastLine?.text ?: cleanText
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
            .setAutoCancel(true)
            .setOnlyAlertOnce(onlyAlertOnce)
            .setGroup(GROUP_KEY_MESSAGES)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicNotification)
            .addAction(replyAction)
            .addAction(markReadAction)

        if (!onlyAlertOnce) {
            builder.setDefaults(NotificationCompat.DEFAULT_ALL)
        }

        try {
            NotificationManagerCompat.from(appContext).notify(notificationId, builder.build())
        } catch (se: SecurityException) {
            Log.w("NotificationHelper", "Notification permission missing", se)
        }
    }

    fun showMessageRequestNotification(
        context: Context,
        chatId: String,
        senderName: String,
        timestampMs: Long = System.currentTimeMillis(),
    ) {
        val appContext = context.applicationContext
        ensureChannel(appContext)
        if (!hasNotificationPermission(appContext)) return
        val notificationId = chatId.hashCode() and 0x7FFFFFFF
        val openIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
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
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)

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
        val originalMessageText = intent.getStringExtra(NotificationHelper.EXTRA_MESSAGE_TEXT) ?: "New message"
        val fallbackMemberUids = intent.getStringArrayListExtra(NotificationHelper.EXTRA_MEMBER_UIDS)?.toList().orEmpty()
        val notificationId = intent.getIntExtra(NotificationHelper.EXTRA_NOTIFICATION_ID, 0)

        if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseApp.initializeApp(appContext)
        }

        if (intent.action == NotificationHelper.ACTION_MARK_READ) {
            MessageNotificationState.clearHistory(appContext, chatId)
            NotificationManagerCompat.from(appContext).cancel(notificationId)
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val user = awaitCurrentUser() ?: return@launch
                    val db = FirebaseFirestore.getInstance(
                        appContext.getString(R.string.firestore_database_id)
                    )
                    val chatRef = db.collection("chats").document(chatId)
                    val unread = chatRef.collection("messages")
                        .whereArrayContains("memberUids", user.uid)
                        .orderBy("createdAt", Query.Direction.DESCENDING)
                        .limit(50L)
                        .get()
                        .await()
                    val batch = db.batch()
                    batch.update(chatRef, mapOf("lastMessageReadBy" to FieldValue.arrayUnion(user.uid)))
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
                NotificationManagerCompat.from(appContext).cancel(notificationId)
                return
            }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val user = awaitCurrentUser()
                if (user == null) {
                    Log.w("NotificationReply", "No signed-in user available for inline reply")
                    NotificationManagerCompat.from(appContext).cancel(notificationId)
                    return@launch
                }

                val db = FirebaseFirestore.getInstance(
                    appContext.getString(R.string.firestore_database_id)
                )
                val chatRef = db.collection("chats").document(chatId)
                val chat = runCatching {
                    chatRef.get().await().toObject(ChatThread::class.java)
                }.getOrNull()
                val memberUids = chat?.memberUids?.takeIf { it.isNotEmpty() }
                    ?: fallbackMemberUids.takeIf { it.isNotEmpty() }
                    ?: listOf(user.uid)
                val senderName = (user.displayName?.takeIf { it.isNotBlank() } ?: "You").take(80)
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

                val approxSeconds = System.currentTimeMillis() / 1000L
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

                NotificationHelper.showIncomingMessageNotification(
                    context = appContext,
                    chatId = chatId,
                    chatTitle = chatTitle,
                    senderName = originalSenderName,
                    messageText = originalMessageText,
                    memberUids = memberUids,
                    sentReplyPreview = replyText,
                    onlyAlertOnce = true,
                )
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.WRITE, "chats/$chatId/messages")
                NotificationManagerCompat.from(appContext).cancel(notificationId)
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
