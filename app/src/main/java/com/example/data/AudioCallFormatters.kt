package com.example.data

/**
 * Pure formatting and waveform resampling utilities for voice notes and call timers.
 * Kept free of Android framework dependencies so core behavior is directly unit-testable.
 */
object AudioCallFormatters {

    /**
     * Formats call duration in seconds as `MM:SS` (or `H:MM:SS` when >= 1 hour).
     */
    fun formatCallTimer(seconds: Long): String {
        val safe = seconds.coerceAtLeast(0L)
        val hours = safe / 3600L
        val minutes = (safe % 3600L) / 60L
        val secs = safe % 60L
        return if (hours > 0L) {
            "%d:%02d:%02d".format(hours, minutes, secs)
        } else {
            "%02d:%02d".format(minutes, secs)
        }
    }

    /**
     * Formats voice note seconds as `M:SS`.
     */
    fun formatAudioSeconds(seconds: Long): String {
        val safe = seconds.coerceAtLeast(0L)
        return "${safe / 60L}:${(safe % 60L).toString().padStart(2, '0')}"
    }

    /**
     * Returns the display label for a voice note playback speed multiplier.
     */
    fun formatPlaybackSpeed(speed: Float): String = when {
        speed >= 1.95f -> "2x"
        speed >= 1.45f -> "1.5x"
        else -> "1x"
    }

    /**
     * Resamples an arbitrary raw amplitude list into exactly [targetCount] clamped bars (14..100).
     */
    fun resampleWaveformBars(
        rawBars: List<Long>?,
        targetCount: Int = 28,
        minBar: Long = 14L,
        maxBar: Long = 100L,
    ): List<Long> {
        val safeTarget = targetCount.coerceAtLeast(1)
        val source = if (rawBars.isNullOrEmpty()) DEFAULT_WAVEFORM else rawBars
        return List(safeTarget) { idx ->
            val srcIdx = ((idx.toFloat() / safeTarget) * source.size)
                .toInt()
                .coerceIn(0, source.lastIndex)
            source[srcIdx].coerceIn(minBar, maxBar)
        }
    }

    private val DEFAULT_WAVEFORM = listOf(
        22L, 48L, 76L, 35L, 84L, 60L, 40L, 72L,
        52L, 30L, 66L, 44L, 58L, 82L, 36L, 64L,
    )
}
