package com.example.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Lightweight remote-messaging foreground service that keeps Firestore chat and incoming call
 * listeners alive outside the app (home screen, other apps, locked screen, swiped from recents)
 * so WhatsApp-style heads-up notifications with inline Direct Reply arrive immediately.
 */
class MessageListenerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var chatsListener: ListenerRegistration? = null
    private var callsListener: ListenerRegistration? = null
    private var activeUid: String? = null
    private var initialChatsSnapshotHandled = false
    private var initialCallsSnapshotHandled = false
    private val notifiedCallIds = mutableSetOf<String>()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureBackgroundChannel(this)
        if (FirebaseApp.getApps(this).isEmpty()) {
            FirebaseApp.initializeApp(this)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopListeners()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildServiceNotification()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    SERVICE_NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_REMOTE_MESSAGING,
                )
            } else {
                startForeground(SERVICE_NOTIFICATION_ID, notification)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to enter foreground for message alerts", e)
            stopSelf()
            return START_NOT_STICKY
        }

        serviceScope.launch {
            val enabled = runCatching {
                PreferencesManager(applicationContext).backgroundNotificationsEnabled.first()
            }.getOrDefault(true)
            val user = Firebase.auth.currentUser
            if (!enabled || user == null) {
                stopListeners()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return@launch
            }
            if (activeUid != user.uid || chatsListener == null) {
                attachListeners(user.uid)
            }
        }

        return START_STICKY
    }

    private fun attachListeners(uid: String) {
        stopListeners()
        activeUid = uid
        initialChatsSnapshotHandled = false
        initialCallsSnapshotHandled = false

        val db = try {
            FirebaseFirestore.getInstance(getString(R.string.firestore_database_id))
        } catch (e: Exception) {
            Log.w(TAG, "Unable to initialize Firestore in listener service", e)
            return
        }

        chatsListener = db.collection("chats")
            .whereArrayContains("memberUids", uid)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .limit(50L)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Background chats listener error", error)
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener
                if (Firebase.auth.currentUser?.uid != uid) {
                    stopSelf()
                    return@addSnapshotListener
                }

                val chats = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(ChatThread::class.java)?.copy(id = doc.id)
                }

                if (!initialChatsSnapshotHandled) {
                    initialChatsSnapshotHandled = true
                    chats.forEach { chat ->
                        val updatedMs = chat.updatedAt?.toDate()?.time ?: 0L
                        val key = MessageNotificationState.snapshotKey(chat)
                        val claimed = MessageNotificationState.tryClaimIncomingAlert(
                            context = applicationContext,
                            chatId = chat.id,
                            senderId = chat.lastMessageSenderId,
                            text = chat.lastMessageText,
                            timestampMs = updatedMs,
                            seenKey = key,
                        )
                        if (claimed && updatedMs > System.currentTimeMillis() - RECENT_CATCHUP_WINDOW_MS) {
                            notifyIncomingMessage(uid, chat, updatedMs)
                        }
                    }
                    return@addSnapshotListener
                }

                chats.forEach { chat ->
                    val updatedMs = chat.updatedAt?.toDate()?.time ?: 0L
                    val key = MessageNotificationState.snapshotKey(chat)
                    val claimed = MessageNotificationState.tryClaimIncomingAlert(
                        context = applicationContext,
                        chatId = chat.id,
                        senderId = chat.lastMessageSenderId,
                        text = chat.lastMessageText,
                        timestampMs = updatedMs,
                        seenKey = key,
                    )
                    if (claimed) {
                        notifyIncomingMessage(uid, chat, updatedMs)
                    }
                }
            }

        callsListener = db.collection("call_sessions")
            .whereArrayContains("memberUids", uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(10L)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.w(TAG, "Background call listener error", error)
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener
                if (Firebase.auth.currentUser?.uid != uid) return@addSnapshotListener

                val nowMs = System.currentTimeMillis()
                val sessions = snapshot.documents.mapNotNull { doc ->
                    doc.toObject(CallSession::class.java)?.copy(id = doc.id)
                }

                if (!initialCallsSnapshotHandled) {
                    initialCallsSnapshotHandled = true
                    sessions.forEach { s ->
                        if (CallStatus.fromRaw(s.status) == CallStatus.RINGING) {
                            val createdMs = s.createdAt?.toDate()?.time ?: nowMs
                            if (createdMs < nowMs - CALL_FRESHNESS_WINDOW_MS) {
                                notifiedCallIds.add(s.id)
                            }
                        }
                    }
                }

                sessions.forEach { session ->
                    val isRingingForMe = session.calleeUid == uid &&
                        CallStatus.fromRaw(session.status) == CallStatus.RINGING &&
                        (session.createdAt?.toDate()?.time ?: nowMs) > nowMs - CALL_FRESHNESS_WINDOW_MS
                    if (isRingingForMe) {
                        if (!MessageNotificationState.isAppInForeground &&
                            session.id != MessageNotificationState.activeCallSessionId &&
                            notifiedCallIds.add(session.id)
                        ) {
                            NotificationHelper.showIncomingCallNotification(
                                context = applicationContext,
                                sessionId = session.id,
                                callerName = session.callerName,
                                isVideo = CallType.fromRaw(session.callType) == CallType.VIDEO,
                            )
                        }
                    } else if (notifiedCallIds.remove(session.id)) {
                        NotificationHelper.cancelCallNotification(applicationContext, session.id)
                    }
                }
            }
    }

    private fun notifyIncomingMessage(currentUid: String, chat: ChatThread, updatedMs: Long) {
        val shouldNotify = !MessageNotificationState.isAppInForeground ||
            chat.id != MessageNotificationState.activeOpenChatId
        if (!shouldNotify) return
        if (updatedMs <= 0L) return
        if (chat.lastMessageSenderId.isBlank() || chat.lastMessageSenderId == currentUid) return
        if (chat.lastMessageText == "This message was deleted") return
        if (currentUid in chat.mutedBy) return

        val title = chat.resolveDisplayName(currentUid)
        if (chat.isPendingIncomingFor(currentUid)) {
            if (chat.requestIntroSent) {
                NotificationHelper.showMessageRequestNotification(
                    context = applicationContext,
                    chatId = chat.id,
                    senderName = title,
                    timestampMs = updatedMs,
                )
            }
            return
        }
        if (chat.isDeclinedRequest()) return
        val isGroupChat = ChatType.fromRaw(chat.chatType) != ChatType.DIRECT
        NotificationHelper.showIncomingMessageNotification(
            context = applicationContext,
            chatId = chat.id,
            chatTitle = title,
            senderName = chat.lastMessageSenderName.ifBlank { title },
            senderId = chat.lastMessageSenderId,
            senderPhotoUrl = if (isGroupChat) chat.avatarUrl else null,
            isGroup = isGroupChat,
            messageText = NotificationHelper.formatMessagePreview(
                chat.lastMessageType,
                chat.lastMessageText,
            ),
            memberUids = chat.memberUids,
            timestampMs = updatedMs,
        )
    }

    private fun stopListeners() {
        chatsListener?.remove()
        chatsListener = null
        callsListener?.remove()
        callsListener = null
        activeUid = null
    }

    override fun onDestroy() {
        stopListeners()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun buildServiceNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val openPending = PendingIntent.getActivity(
            this,
            SERVICE_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, BACKGROUND_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_chat)
            .setColor(0xFF00A884.toInt())
            .setContentTitle(getString(R.string.app_name))
            .setContentText("Checking for new messages")
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(openPending)
            .setShowWhen(false)
            .build()
    }

    companion object {
        private const val TAG = "MsgListenerService"
        const val BACKGROUND_CHANNEL_ID = "verdechat_background_sync"
        private const val SERVICE_NOTIFICATION_ID = 41001
        private const val ACTION_START = "com.example.action.START_LISTENER"
        private const val ACTION_STOP = "com.example.action.STOP_LISTENER"
        private const val RECENT_CATCHUP_WINDOW_MS = 120_000L
        private const val CALL_FRESHNESS_WINDOW_MS = 90_000L

        fun ensureBackgroundChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channel = NotificationChannel(
                    BACKGROUND_CHANNEL_ID,
                    "Background message sync",
                    NotificationManager.IMPORTANCE_MIN,
                ).apply {
                    description = "Quietly keeps message alerts and direct reply active outside the app"
                    setShowBadge(false)
                    enableVibration(false)
                    setSound(null, null)
                }
                nm.createNotificationChannel(channel)
            }
        }

        fun start(context: Context) {
            val appContext = context.applicationContext
            if (Firebase.auth.currentUser == null) return
            // When the Cloudflare FCM Worker is configured, FCM delivers pushes directly
            // with zero persistent foreground service or duplicate Firestore listeners.
            if (NotificationApiClient.isConfigured()) {
                stop(appContext)
                return
            }
            ensureBackgroundChannel(appContext)
            val intent = Intent(appContext, MessageListenerService::class.java).apply {
                action = ACTION_START
            }
            try {
                ContextCompat.startForegroundService(appContext, intent)
            } catch (e: Exception) {
                Log.w(TAG, "Deferred start of MessageListenerService: ${e.message}")
            }
        }

        fun stop(context: Context) {
            val appContext = context.applicationContext
            val intent = Intent(appContext, MessageListenerService::class.java).apply {
                action = ACTION_STOP
            }
            try {
                appContext.stopService(intent)
                val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.cancel(SERVICE_NOTIFICATION_ID)
            } catch (e: Exception) {
                Log.w(TAG, "Error stopping MessageListenerService: ${e.message}")
            }
        }
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }
        val appContext = context.applicationContext
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseApp.initializeApp(appContext)
        }
        if (Firebase.auth.currentUser == null) return
        if (NotificationApiClient.isConfigured()) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val enabled = PreferencesManager(appContext).backgroundNotificationsEnabled.first()
                if (enabled) {
                    MessageListenerService.start(appContext)
                }
            } catch (e: Exception) {
                Log.w("BootCompletedReceiver", "Unable to restart message listener", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
