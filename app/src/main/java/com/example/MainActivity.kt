package com.example

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import coil.Coil
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.data.AppUpdateManager
import com.example.data.NotificationHelper
import com.example.ui.VerdeChatRoot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.firestoreSettings

class MainActivity : FragmentActivity() {
    private var launchChatId by mutableStateOf<String?>(null)
    private var launchCallSessionId by mutableStateOf<String?>(null)
    private var launchAutoAnswerCall by mutableStateOf(false)
    private var launchOpenUpdateDialog by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureOfflineCaches()
        AppUpdateManager.scheduleDailyCheck(this)
        handleLaunchIntent(intent)
        enableEdgeToEdge()
        setContent {
            VerdeChatRoot(
                launchChatId = launchChatId,
                onConsumeLaunchChatId = { launchChatId = null },
                launchCallSessionId = launchCallSessionId,
                launchAutoAnswerCall = launchAutoAnswerCall,
                onConsumeLaunchCall = {
                    launchCallSessionId = null
                    launchAutoAnswerCall = false
                    clearLockScreenFlags()
                },
                launchOpenUpdateDialog = launchOpenUpdateDialog,
                onConsumeLaunchUpdateDialog = { launchOpenUpdateDialog = false },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        launchChatId = intent?.getStringExtra(NotificationHelper.EXTRA_CHAT_ID)
        if (intent?.getBooleanExtra(AppUpdateManager.EXTRA_OPEN_UPDATE_DIALOG, false) == true) {
            launchOpenUpdateDialog = true
        }
        val incomingCallId = intent?.getStringExtra(NotificationHelper.EXTRA_INCOMING_CALL_SESSION_ID)
        if (!incomingCallId.isNullOrBlank()) {
            launchCallSessionId = incomingCallId
            launchAutoAnswerCall = intent.getBooleanExtra(NotificationHelper.EXTRA_AUTO_ANSWER_CALL, false)
            enableLockScreenForIncomingCall()
        }
    }

    private fun enableLockScreenForIncomingCall() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
    }

    private fun clearLockScreenFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(false)
            setTurnScreenOn(false)
        } else {
            @Suppress("DEPRECATION")
            window.clearFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
    }

    private fun configureOfflineCaches() {
        if (cachesConfigured) return
        cachesConfigured = true
        val appCtx = applicationContext

        runCatching {
            val imageLoader = ImageLoader.Builder(appCtx)
                .memoryCache {
                    MemoryCache.Builder(appCtx)
                        .maxSizePercent(0.25)
                        .build()
                }
                .diskCache {
                    DiskCache.Builder()
                        .directory(appCtx.cacheDir.resolve("coil_image_cache"))
                        .maxSizeBytes(128L * 1024L * 1024L)
                        .build()
                }
                .crossfade(180)
                .respectCacheHeaders(false)
                .build()
            Coil.setImageLoader(imageLoader)
        }

        runCatching {
            val dbId = appCtx.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            val settings = firestoreSettings {
                setLocalCacheSettings(
                    PersistentCacheSettings.newBuilder()
                        .setSizeBytes(100L * 1024L * 1024L)
                        .build()
                )
            }
            db.firestoreSettings = settings
        }
    }

    companion object {
        @Volatile
        private var cachesConfigured = false
    }
}
