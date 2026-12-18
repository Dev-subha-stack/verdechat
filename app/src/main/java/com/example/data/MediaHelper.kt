package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object MediaHelper {
    private const val MAX_IMAGE_DIM = 1600
    private const val MAX_BASE64_LENGTH = 880_000

    fun createCameraPhotoUri(context: Context): Uri {
        val dir = File(context.cacheDir, "camera_photos").apply { mkdirs() }
        val photoFile = File(dir, "cam_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile,
        )
    }

    suspend fun getImageDimensionsLabel(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            if (boundsOpts.outWidth > 0 && boundsOpts.outHeight > 0) {
                "${boundsOpts.outWidth} × ${boundsOpts.outHeight} • HD"
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun encodeUriToDataUrl(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight)
            var sampleSize = 1
            while (maxDim / sampleSize > MAX_IMAGE_DIM * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            val oriented = applyExifOrientation(context, uri, decoded)
            val ratio = MAX_IMAGE_DIM.toFloat() / max(oriented.width, oriented.height).coerceAtLeast(1)
            val scaled = if (ratio < 1f) {
                Bitmap.createScaledBitmap(
                    oriented,
                    (oriented.width * ratio).roundToInt().coerceAtLeast(1),
                    (oriented.height * ratio).roundToInt().coerceAtLeast(1),
                    true,
                )
            } else {
                oriented
            }

            var quality = 92
            var base64 = ""
            while (quality >= 60) {
                val baos = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                val encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                if (encoded.length + 30 <= MAX_BASE64_LENGTH) {
                    base64 = "data:image/jpeg;base64,$encoded"
                    break
                }
                quality -= 8
            }
            if (base64.isBlank()) {
                // Fallback downscale only if source image had huge entropy even at quality 60
                val fallback = Bitmap.createScaledBitmap(
                    scaled,
                    (scaled.width * 0.75f).roundToInt().coerceAtLeast(1),
                    (scaled.height * 0.75f).roundToInt().coerceAtLeast(1),
                    true,
                )
                val baos = ByteArrayOutputStream()
                fallback.compress(Bitmap.CompressFormat.JPEG, 78, baos)
                val encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                if (encoded.length + 30 <= MAX_BASE64_LENGTH) {
                    base64 = "data:image/jpeg;base64,$encoded"
                }
                if (fallback !== scaled) fallback.recycle()
            }
            if (scaled !== oriented) scaled.recycle()
            if (oriented !== decoded) oriented.recycle()
            decoded.recycle()
            base64.ifBlank { null }
        } catch (_: Exception) {
            null
        }
    }

    private fun applyExifOrientation(context: Context, uri: Uri, bitmap: Bitmap): Bitmap {
        val orientation = try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            else -> return bitmap
        }
        return try {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (_: Exception) {
            bitmap
        }
    }

    fun decodeBase64Bytes(dataUrl: String?): ByteArray? {
        if (dataUrl.isNullOrBlank()) return null
        val commaIdx = dataUrl.indexOf(',')
        val raw = if (commaIdx >= 0) dataUrl.substring(commaIdx + 1) else dataUrl
        return try {
            Base64.decode(raw, Base64.DEFAULT)
        } catch (_: Exception) {
            null
        }
    }
}

class VoiceNoteRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startTimeMs: Long = 0L

    fun start(): Boolean {
        return try {
            val file = File(context.cacheDir, "vn_${System.currentTimeMillis()}.m4a")
            outputFile = file
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            rec.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44100)
                setAudioEncodingBitRate(96000)
                setOutputFile(file.absolutePath)
                prepare()
                start()
            }
            recorder = rec
            startTimeMs = System.currentTimeMillis()
            true
        } catch (_: Exception) {
            cancel()
            false
        }
    }

    fun pollAmplitude(): Long {
        return try {
            val amp = recorder?.maxAmplitude ?: 0
            ((amp / 32767f) * 100f).roundToInt().coerceIn(10, 100).toLong()
        } catch (_: Exception) {
            20L
        }
    }

    fun stopAndEncode(): Pair<String?, Long> {
        val durationSec = ((System.currentTimeMillis() - startTimeMs) / 1000L).coerceAtLeast(1L)
        return try {
            recorder?.stop()
            recorder?.release()
            recorder = null
            val file = outputFile
            outputFile = null
            if (file == null || !file.exists()) return null to durationSec
            val bytes = file.readBytes()
            file.delete()
            if (bytes.size > 650_000) {
                return null to durationSec
            }
            val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
            "data:audio/mp4;base64,$encoded" to durationSec
        } catch (_: Exception) {
            cancel()
            null to durationSec
        }
    }

    fun cancel() {
        try {
            recorder?.stop()
        } catch (_: Exception) {
        }
        try {
            recorder?.release()
        } catch (_: Exception) {
        }
        recorder = null
        outputFile?.delete()
        outputFile = null
    }
}

class VoiceNotePlayer(private val context: Context) {
    private var player: MediaPlayer? = null
    private var tempFile: File? = null

    fun play(
        dataUrl: String?,
        speed: Float = 1.0f,
        onCompletion: () -> Unit,
    ): Boolean {
        stop()
        val bytes = MediaHelper.decodeBase64Bytes(dataUrl) ?: return false
        return try {
            val file = File(context.cacheDir, "play_${System.currentTimeMillis()}.m4a")
            FileOutputStream(file).use { it.write(bytes) }
            tempFile = file
            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    playbackParams = playbackParams.setSpeed(speed)
                }
                setOnCompletionListener {
                    stop()
                    onCompletion()
                }
                start()
            }
            player = mp
            true
        } catch (_: Exception) {
            stop()
            false
        }
    }

    fun currentPositionProgress(): Float {
        val mp = player ?: return 0f
        return try {
            val dur = mp.duration.coerceAtLeast(1)
            (mp.currentPosition.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
        } catch (_: Exception) {
            0f
        }
    }

    fun stop() {
        try {
            player?.stop()
        } catch (_: Exception) {
        }
        try {
            player?.release()
        } catch (_: Exception) {
        }
        player = null
        tempFile?.delete()
        tempFile = null
    }
}
