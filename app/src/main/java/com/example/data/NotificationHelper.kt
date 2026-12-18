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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID
import kotlin.coroutines.resume

object NotificationHelper {
    const val CHANNEL_ID = "verdechat_messages"
    const val KEY_TEXT_REPLY = "key_text_reply"
    const val EXTRA_CHAT_ID = "extra_chat_id"
    const val EXTRA_CHAT_TITLE = "extra_chat_title"
    const val EXTRA_SENDER_NAME = "extra_sender_name"
    const val EXTRA_MESSAGE_TEXT = "extra_message_text"
    const val EXTRA_MEMBER_UIDS = "extra_member_uids"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val ACTION_REPLY = "com.example.ACTION_NOTIFICATION_REPLY"
    const val ACTION_MARK_READ = "com.example.ACTION_NOTIFICATION_MARK_READ"

    const val CALL_CHANNEL_ID = "verdechat_calls"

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
            }
            nm.createNotificationChannel(channel)

            val callChannel = NotificationChannel(
                CALL_CHANNEL_ID,
                "Incoming Calls",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Voice and video call alerts"
                enableVibration(true)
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
        val notificationId = chatId.hashCode() and 0x7FFFFFFF
        NotificationManagerCompat.from(context.applicationContext).cancel(notificationId)
    }

    fun cancelCallNotification(context: Context, sessionId: String) {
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
        val openAppIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPending = PendingIntent.getActivity(
            appContext,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val callLabel = if (isVideo) "Incoming video call" else "Incoming voice call"
        val notification = NotificationCompat.Builder(appContext, CALL_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_verdechat_fg)
            .setColor(0xFF00A884.toInt())
            .setContentTitle(callerName.ifBlank { "VerdeChat" })
            .setContentText(callLabel)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openPending)
            .build()
        try {
            NotificationManagerCompat.from(appContext).notify(notificationId, notification)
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
    ) {
        val appContext = context.applicationContext
        if (!hasNotificationPermission(appContext)) return
        ensureChannel(appContext)

        val notificationId = chatId.hashCode() and 0x7FFFFFFF
        val remoteInput = RemoteInput.Builder(KEY_TEXT_REPLY)
            .setLabel("Reply to $chatTitle")
            .build()

        val replyIntent = Intent(appContext, NotificationReplyReceiver::class.java).apply {
            `package` = appContext.packageName
            action = ACTION_REPLY
            data = Uri.parse("verdechat://reply/$chatId")
            putExtra(EXTRA_CHAT_ID, chatId)
            putExtra(EXTRA_CHAT_TITLE, chatTitle)
            putExtra(EXTRA_SENDER_NAME, senderName)
            putExtra(EXTRA_MESSAGE_TEXT, messageText)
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
        val peerPerson = Person.Builder().setName(senderName.ifBlank { chatTitle }).build()
        val now = System.currentTimeMillis()
        val messagingStyle = NotificationCompat.MessagingStyle(mePerson)
            .setConversationTitle(chatTitle)
            .addMessage(messageText.ifBlank { "New message" }, now, peerPerson)

        if (!sentReplyPreview.isNullOrBlank()) {
            messagingStyle.addMessage(sentReplyPreview, now + 1L, mePerson)
        }

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_verdechat_fg)
            .setColor(0xFF00A884.toInt())
            .setStyle(messagingStyle)
            .setContentIntent(openPendingIntent)
            .setAutoCancel(true)
            .setOnlyAlertOnce(onlyAlertOnce)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(replyAction)
            .addAction(markReadAction)
            .build()

        try {
            NotificationManagerCompat.from(appContext).notify(notificationId, notification)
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
            NotificationManagerCompat.from(appContext).cancel(notificationId)
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val user = awaitCurrentUser() ?: return@launch
                    val db = FirebaseFirestore.getInstance(
                        appContext.getString(R.string.firestore_database_id)
                    )
                    db.collection("chats").document(chatId).update(
                        mapOf("lastMessageReadBy" to FieldValue.arrayUnion(user.uid))
                    ).await()
                    val unread = db.collection("chats").document(chatId).collection("messages")
                        .whereArrayContains("memberUids", user.uid)
                        .get()
                        .await()
                    unread.documents.forEach { doc ->
                        val senderId = doc.getString("senderId")
                        val readBy = (doc.get("readBy") as? List<*>)?.filterIsInstance<String>().orEmpty()
                        if (senderId != user.uid && user.uid !in readBy) {
                            doc.reference.update(
                                mapOf(
                                    "readBy" to (readBy + user.uid).distinct().take(50),
                                    "updatedAt" to FieldValue.serverTimestamp(),
                                )
                            ).await()
                        }
                    }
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
                val payload = mapOf(
                    "chatId" to chatId,
                    "senderId" to user.uid,
                    "senderName" to senderName,
                    "memberUids" to memberUids.take(50),
                    "messageType" to MessageType.TEXT.name,
                    "text" to replyText.take(4000),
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
                chatRef.collection("messages").document(msgId).set(payload).await()
                chatRef.update(
                    mapOf(
                        "lastMessageText" to replyText.take(500),
                        "lastMessageType" to MessageType.TEXT.name,
                        "lastMessageSenderId" to user.uid,
                        "lastMessageSenderName" to senderName,
                        "lastMessageReadBy" to listOf(user.uid),
                        "typingUids" to FieldValue.arrayRemove(user.uid),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()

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
        return withTimeoutOrNull(2500L) {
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
