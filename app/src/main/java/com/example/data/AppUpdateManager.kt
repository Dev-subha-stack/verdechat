package com.example.data

import android.Manifest
import android.app.AlarmManager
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
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.MainActivity
import com.example.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Calendar

data class AppReleaseInfo(
    val latestVersionCode: Int,
    val latestVersionName: String,
    val updateUrl: String = AppUpdateManager.DEFAULT_UPDATE_URL,
    val changelog: String = "",
    val forceUpdate: Boolean = false,
)

object AppUpdateManager {
    const val DEFAULT_UPDATE_URL = "https://indexhub.base44.app/app/6b2a5bc73db2729e24560c91"
    const val ACTION_DAILY_UPDATE_CHECK = "com.aistudio.verdechat.mrxkqp.ACTION_DAILY_UPDATE_CHECK"
    const val EXTRA_OPEN_UPDATE_DIALOG = "extra_open_update_dialog"

    private const val TAG = "AppUpdateManager"
    private const val PREFS_NAME = "verde_app_updates"
    private const val CHANNEL_ID = "verde_app_updates"
    private const val NOTIFICATION_ID = 9401
    private const val ALARM_REQUEST_CODE = 9402
    private const val UPDATE_CHECK_HOUR = 3
    private const val UPDATE_CHECK_MINUTE = 0

    private const val KEY_VERSION_CODE = "pending_version_code"
    private const val KEY_VERSION_NAME = "pending_version_name"
    private const val KEY_UPDATE_URL = "pending_update_url"
    private const val KEY_CHANGELOG = "pending_changelog"
    private const val KEY_FORCE_UPDATE = "pending_force_update"
    private const val KEY_DISMISSED_CODE = "dismissed_version_code"
    private const val KEY_LAST_CHECKED_MS = "last_checked_ms"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun releaseDoc(context: Context) = FirebaseFirestore
        .getInstance(context.applicationContext.getString(R.string.firestore_database_id))
        .collection("app_config")
        .document("release")

    fun computeNext3AmMillis(nowMs: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, UPDATE_CHECK_HOUR)
            set(Calendar.MINUTE, UPDATE_CHECK_MINUTE)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= nowMs + 60_000L) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        return cal.timeInMillis
    }

    /**
     * Schedules (or refreshes) the daily ~3:00 AM local-time update check without requiring
     * exact-alarm permissions. Re-schedules itself on every trigger, boot, and app update.
     */
    fun scheduleDailyCheck(context: Context) {
        val appCtx = context.applicationContext
        val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(appCtx, AppUpdateCheckReceiver::class.java).apply {
            action = ACTION_DAILY_UPDATE_CHECK
        }
        val pi = PendingIntent.getBroadcast(
            appCtx,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val triggerAt = computeNext3AmMillis()
        runCatching {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                pi,
            )
        }.onFailure { err ->
            Log.w(TAG, "Failed scheduling daily 3 AM update check", err)
        }
    }

    fun getLastCheckedMs(context: Context): Long =
        prefs(context).getLong(KEY_LAST_CHECKED_MS, 0L)

    fun getPendingUpdate(context: Context): AppReleaseInfo? {
        val p = prefs(context)
        val code = p.getInt(KEY_VERSION_CODE, 0)
        if (code <= BuildConfig.VERSION_CODE) {
            if (code > 0) clearPendingUpdate(context)
            return null
        }
        val name = p.getString(KEY_VERSION_NAME, "").orEmpty().ifBlank { code.toString() }
        val url = p.getString(KEY_UPDATE_URL, DEFAULT_UPDATE_URL).orEmpty()
            .takeIf { it.startsWith("https://") } ?: DEFAULT_UPDATE_URL
        val changelog = p.getString(KEY_CHANGELOG, "").orEmpty()
        val force = p.getBoolean(KEY_FORCE_UPDATE, false)
        return AppReleaseInfo(
            latestVersionCode = code,
            latestVersionName = name,
            updateUrl = url,
            changelog = changelog,
            forceUpdate = force,
        )
    }

    fun shouldShowPopup(context: Context, ignoreDismiss: Boolean = false): Boolean {
        val pending = getPendingUpdate(context) ?: return false
        if (pending.forceUpdate || ignoreDismiss) return true
        val dismissedCode = prefs(context).getInt(KEY_DISMISSED_CODE, 0)
        return dismissedCode != pending.latestVersionCode
    }

    fun dismissForToday(context: Context, versionCode: Int) {
        prefs(context).edit().putInt(KEY_DISMISSED_CODE, versionCode).apply()
    }

    private fun clearPendingUpdate(context: Context) {
        prefs(context).edit()
            .remove(KEY_VERSION_CODE)
            .remove(KEY_VERSION_NAME)
            .remove(KEY_UPDATE_URL)
            .remove(KEY_CHANGELOG)
            .remove(KEY_FORCE_UPDATE)
            .remove(KEY_DISMISSED_CODE)
            .apply()
    }

    private fun savePendingUpdate(context: Context, info: AppReleaseInfo) {
        prefs(context).edit()
            .putInt(KEY_VERSION_CODE, info.latestVersionCode)
            .putString(KEY_VERSION_NAME, info.latestVersionName)
            .putString(KEY_UPDATE_URL, info.updateUrl)
            .putString(KEY_CHANGELOG, info.changelog)
            .putBoolean(KEY_FORCE_UPDATE, info.forceUpdate)
            .apply()
    }

    suspend fun fetchLatestRelease(context: Context): Result<AppReleaseInfo?> {
        if (FirebaseAuth.getInstance().currentUser == null) {
            return Result.success(null)
        }
        return runCatching {
            val snap = releaseDoc(context).get().await()
            if (!snap.exists()) return@runCatching null
            val code = snap.getLong("latestVersionCode")?.toInt() ?: return@runCatching null
            val name = snap.getString("latestVersionName")?.trim().orEmpty().ifBlank { code.toString() }
            val url = snap.getString("updateUrl")?.trim().orEmpty()
                .takeIf { it.startsWith("https://") } ?: DEFAULT_UPDATE_URL
            val changelog = snap.getString("changelog")?.trim().orEmpty()
            val force = snap.getBoolean("forceUpdate") ?: false
            AppReleaseInfo(
                latestVersionCode = code,
                latestVersionName = name,
                updateUrl = url,
                changelog = changelog,
                forceUpdate = force,
            )
        }
    }

    suspend fun publishRelease(context: Context, info: AppReleaseInfo): Result<Unit> {
        val safeUrl = info.updateUrl.trim().takeIf { it.startsWith("https://") } ?: DEFAULT_UPDATE_URL
        return runCatching {
            releaseDoc(context).set(
                mapOf(
                    "latestVersionCode" to info.latestVersionCode.coerceIn(1, 1_000_000),
                    "latestVersionName" to info.latestVersionName.trim().ifBlank { info.latestVersionCode.toString() }.take(40),
                    "updateUrl" to safeUrl.take(500),
                    "changelog" to info.changelog.trim().take(1_000),
                    "forceUpdate" to info.forceUpdate,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        }.map { }
    }

    /**
     * Checks Firestore release metadata against the installed version code, updates local state,
     * and optionally posts a notification when invoked from the daily 3:00 AM background check.
     */
    suspend fun checkAndStoreUpdate(
        context: Context,
        fromScheduledAlarm: Boolean,
    ): Result<AppReleaseInfo?> {
        val appCtx = context.applicationContext
        val result = fetchLatestRelease(appCtx)
        result.onSuccess { remote ->
            val editor = prefs(appCtx).edit().putLong(KEY_LAST_CHECKED_MS, System.currentTimeMillis())
            if (fromScheduledAlarm) {
                // Re-arm daily prompt if the user dismissed it yesterday and still hasn't updated.
                editor.remove(KEY_DISMISSED_CODE)
            }
            editor.apply()

            if (remote != null && remote.latestVersionCode > BuildConfig.VERSION_CODE) {
                savePendingUpdate(appCtx, remote)
                if (fromScheduledAlarm) {
                    showUpdateNotification(appCtx, remote)
                }
            } else {
                clearPendingUpdate(appCtx)
            }
        }
        return result
    }

    fun showUpdateNotification(context: Context, info: AppReleaseInfo) {
        val appCtx = context.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appCtx,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val nm = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "App Updates",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Daily check alerts when a new VerdeChat version is published"
            }
            nm.createNotificationChannel(channel)
        }

        val tapIntent = Intent(appCtx, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_UPDATE_DIALOG, true)
        }
        val pi = PendingIntent.getActivity(
            appCtx,
            NOTIFICATION_ID,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val bodyText = info.changelog.lineSequence().firstOrNull()?.takeIf { it.isNotBlank() }
            ?: "Version ${info.latestVersionName} is ready. Tap to open the update page."

        val notification = NotificationCompat.Builder(appCtx, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("VerdeChat v${info.latestVersionName} available")
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setAutoCancel(true)
            .setContentIntent(pi)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        runCatching {
            NotificationManagerCompat.from(appCtx).notify(NOTIFICATION_ID, notification)
        }
    }

    fun openUpdatePage(context: Context, url: String) {
        val safeUrl = url.trim().takeIf { it.startsWith("https://") } ?: DEFAULT_UPDATE_URL
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            context.startActivity(intent)
        }.onFailure { err ->
            Log.w(TAG, "Failed opening update URL $safeUrl", err)
        }
    }
}

class AppUpdateCheckReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        when (action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            -> {
                // Clear stale pending update state after an install and keep daily 3 AM check armed.
                AppUpdateManager.getPendingUpdate(context)
                AppUpdateManager.scheduleDailyCheck(context)
            }
            AppUpdateManager.ACTION_DAILY_UPDATE_CHECK -> {
                val pendingResult = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        AppUpdateManager.checkAndStoreUpdate(context, fromScheduledAlarm = true)
                    } finally {
                        AppUpdateManager.scheduleDailyCheck(context)
                        pendingResult.finish()
                    }
                }
            }
        }
    }
}
