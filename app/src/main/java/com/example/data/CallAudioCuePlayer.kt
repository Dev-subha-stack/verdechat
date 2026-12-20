package com.example.data

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Plays incoming call ringtone + pulsing vibration and outgoing soft ringback tones.
 * Thread-safe singleton so notification receivers, services, and Compose call UIs never double-ring.
 */
object CallAudioCuePlayer {
    private const val TAG = "CallAudioCuePlayer"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var ringtone: Ringtone? = null

    @Volatile
    private var vibrator: Vibrator? = null

    @Volatile
    private var toneGenerator: ToneGenerator? = null

    private var ringbackJob: Job? = null
    private var ringtoneLoopJob: Job? = null
    private var activeIncomingSessionId: String? = null
    private var activeRingbackSessionId: String? = null

    @Synchronized
    fun startIncomingRingtone(context: Context, sessionId: String) {
        if (activeIncomingSessionId == sessionId) return
        stopAll()
        activeIncomingSessionId = sessionId
        val appContext = context.applicationContext

        val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val ringerMode = audioManager?.ringerMode ?: AudioManager.RINGER_MODE_NORMAL

        if (ringerMode == AudioManager.RINGER_MODE_NORMAL) {
            try {
                val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                val rt = RingtoneManager.getRingtone(appContext, uri)
                if (rt != null) {
                    rt.audioAttributes = AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        rt.isLooping = true
                    }
                    rt.play()
                    ringtone = rt
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
                        ringtoneLoopJob = scope.launch {
                            while (isActive && activeIncomingSessionId == sessionId) {
                                delay(2200L)
                                runCatching {
                                    if (ringtone?.isPlaying == false) ringtone?.play()
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Unable to play incoming ringtone", e)
            }
        }

        if (ringerMode != AudioManager.RINGER_MODE_SILENT) {
            try {
                val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
                if (vib?.hasVibrator() == true) {
                    val pattern = longArrayOf(0L, 700L, 900L, 700L, 1200L)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        vib.vibrate(VibrationEffect.createWaveform(pattern, 0))
                    } else {
                        @Suppress("DEPRECATION")
                        vib.vibrate(pattern, 0)
                    }
                    vibrator = vib
                }
            } catch (e: Exception) {
                Log.w(TAG, "Unable to start call vibration", e)
            }
        }
    }

    @Synchronized
    fun startOutgoingRingback(sessionId: String) {
        if (activeRingbackSessionId == sessionId) return
        stopAll()
        activeRingbackSessionId = sessionId

        ringbackJob = scope.launch {
            val tg = runCatching {
                ToneGenerator(AudioManager.STREAM_VOICE_CALL, 48)
            }.getOrNull() ?: return@launch
            synchronized(this@CallAudioCuePlayer) {
                if (activeRingbackSessionId != sessionId) {
                    runCatching { tg.release() }
                    return@launch
                }
                toneGenerator = tg
            }
            try {
                while (isActive && activeRingbackSessionId == sessionId) {
                    runCatching { tg.startTone(ToneGenerator.TONE_SUP_RINGTONE, 1400) }
                    delay(3400L)
                }
            } finally {
                runCatching { tg.stopTone() }
                runCatching { tg.release() }
                synchronized(this@CallAudioCuePlayer) {
                    if (toneGenerator === tg) toneGenerator = null
                }
            }
        }
    }

    @Synchronized
    fun stopForSession(sessionId: String) {
        if (activeIncomingSessionId == sessionId || activeRingbackSessionId == sessionId) {
            stopAll()
        }
    }

    @Synchronized
    fun stopAll() {
        activeIncomingSessionId = null
        activeRingbackSessionId = null

        ringtoneLoopJob?.cancel()
        ringtoneLoopJob = null

        ringbackJob?.cancel()
        ringbackJob = null

        ringtone?.let { rt ->
            runCatching { if (rt.isPlaying) rt.stop() }
        }
        ringtone = null

        vibrator?.let { vib ->
            runCatching { vib.cancel() }
        }
        vibrator = null

        toneGenerator?.let { tg ->
            runCatching { tg.stopTone() }
            runCatching { tg.release() }
        }
        toneGenerator = null
    }
}
