package com.example.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Base64
import android.util.LruCache
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class MediaUriMetadata(
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val durationSec: Long? = null,
)

data class LocalMediaCacheStats(
    val downloadedBytes: Long,
    val downloadedFileCount: Int,
    val tempBytes: Long,
)

object MediaHelper {
    private const val MAX_IMAGE_DIM = 1600
    private const val MAX_BASE64_LENGTH = 880_000
    private const val MAX_AVATAR_DIM = 360
    private const val MAX_AVATAR_BASE64_LENGTH = 180_000
    private const val MAX_RAW_MEDIA_BYTES = 630_000
    const val CHUNK_RAW_BYTES = 400 * 1024 // ~400 KB raw -> ~534 KB base64 (< 700 KB rule cap)
    const val MAX_CHUNKED_MEDIA_BYTES = 40L * 1024L * 1024L // 40 MB safety cap per relay file

    private val bitmapCache: LruCache<String, Bitmap> = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun getCachedBitmap(key: String): Bitmap? = bitmapCache.get(key)

    fun putCachedBitmap(key: String, bitmap: Bitmap) {
        if (!bitmap.isRecycled && bitmap.byteCount <= 8 * 1024 * 1024) {
            bitmapCache.put(key, bitmap)
        }
    }

    fun decodeSampledBitmapFromFile(file: File, maxDimPx: Int = 1280): Bitmap? {
        if (!file.exists() || file.length() <= 0L) return null
        val cacheKey = "f:${file.absolutePath}:${file.lastModified()}:$maxDimPx"
        bitmapCache.get(cacheKey)?.let { if (!it.isRecycled) return it }
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            val maxSide = max(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (maxSide / sampleSize > maxDimPx) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize.coerceAtLeast(1)
            }
            BitmapFactory.decodeFile(file.absolutePath, opts)?.also { putCachedBitmap(cacheKey, it) }
        } catch (_: Exception) {
            null
        }
    }

    fun decodeSampledBitmapFromDataUrl(dataUrl: String?, maxDimPx: Int = 1280): Bitmap? {
        if (dataUrl.isNullOrBlank()) return null
        val cacheKey = "b:${dataUrl.length}:${dataUrl.hashCode()}:$maxDimPx"
        bitmapCache.get(cacheKey)?.let { if (!it.isRecycled) return it }
        val bytes = decodeBase64Bytes(dataUrl) ?: return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val maxSide = max(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (maxSide / sampleSize > maxDimPx) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize.coerceAtLeast(1)
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.also { putCachedBitmap(cacheKey, it) }
        } catch (_: Exception) {
            null
        }
    }

    fun evictMemoryBitmapCache() {
        bitmapCache.evictAll()
    }

    fun createCameraPhotoUri(context: Context): Uri {
        val dir = File(context.cacheDir, "camera_photos").apply { mkdirs() }
        val photoFile = File(dir, "cam_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            photoFile,
        )
    }

    fun createCameraVideoUri(context: Context): Uri {
        val dir = File(context.cacheDir, "camera_videos").apply { mkdirs() }
        val videoFile = File(dir, "vid_${System.currentTimeMillis()}.mp4")
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            videoFile,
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

    suspend fun getVideoMetadataLabel(context: Context, uri: Uri): Pair<String?, Long> = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            val secs = (durMs / 1000L).coerceAtLeast(1L)
            val label = buildString {
                if (w > 0 && h > 0) append("$w × $h • ")
                append("0:${secs.toString().padStart(2, '0')}")
            }
            label to secs
        } catch (_: Exception) {
            "Video Clip" to 1L
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    suspend fun extractVideoThumbnailFromUri(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        } catch (_: Exception) {
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    suspend fun extractVideoThumbnailFromDataUrl(
        context: Context,
        messageId: String,
        dataUrl: String?,
        fileName: String? = null,
    ): Bitmap? = withContext(Dispatchers.IO) {
        val cacheKey = "vthumb:$messageId"
        bitmapCache.get(cacheKey)?.let { if (!it.isRecycled) return@withContext it }
        val localExisting = findLocalMediaFileById(context, messageId, MessageType.VIDEO, fileName)
        val file = localExisting ?: getOrCreateTempFileFromData(context, messageId, MessageType.VIDEO, dataUrl)
            ?: return@withContext null
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(file.absolutePath)
            retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.also {
                putCachedBitmap(cacheKey, it)
            }
        } catch (_: Exception) {
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    suspend fun encodeUriToDataUrl(
        context: Context,
        uri: Uri,
        maxBase64Len: Int = MAX_BASE64_LENGTH,
        maxDimPx: Int = MAX_IMAGE_DIM,
    ): String? = withContext(Dispatchers.IO) {
        encodeBitmapToDataUrl(
            context = context,
            uri = uri,
            maxDimPx = maxDimPx,
            maxBase64Len = maxBase64Len,
            squareCrop = false,
        )
    }

    suspend fun encodeAvatarToDataUrl(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        encodeBitmapToDataUrl(
            context = context,
            uri = uri,
            maxDimPx = MAX_AVATAR_DIM,
            maxBase64Len = MAX_AVATAR_BASE64_LENGTH,
            squareCrop = true,
        )
    }

    suspend fun encodeGifUriToDataUrl(
        context: Context,
        uri: Uri,
        maxRawBytes: Int = 640_000,
    ): String? = withContext(Dispatchers.IO) {
        try {
            val bytes = readBytesWithLimit(context, uri, maxRawBytes) ?: return@withContext null
            if (bytes.isEmpty() || bytes.size > maxRawBytes) return@withContext null
            val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
            if (encoded.length + 24 > 890_000) return@withContext null
            "data:image/gif;base64,$encoded"
        } catch (_: Exception) {
            null
        }
    }

    data class RichKeyboardMediaResult(
        val dataUrl: String,
        val mimeType: String,
        val isStickerOrGif: Boolean,
    )

    /**
     * Reads and encodes media inserted from Gboard / rich keyboards (GIFs, animated or static
     * WebP stickers, Emoji Kitchen PNG stickers, or pasted images) safely under Firestore's limit.
     */
    suspend fun encodeRichKeyboardMedia(
        context: Context,
        uri: Uri,
        hintMimeType: String? = null,
        maxRawBytes: Int = 640_000,
    ): RichKeyboardMediaResult? = withContext(Dispatchers.IO) {
        try {
            val resolverMime = try {
                context.contentResolver.getType(uri)
            } catch (_: Exception) {
                null
            }
            val rawBytes = readBytesWithLimit(context, uri, 2_500_000)
            val detectedMime = detectImageMimeType(rawBytes, resolverMime ?: hintMimeType)

            when {
                rawBytes != null && detectedMime == "image/gif" -> {
                    if (rawBytes.size > maxRawBytes) return@withContext null
                    val b64 = Base64.encodeToString(rawBytes, Base64.NO_WRAP)
                    if (b64.length + 24 > 890_000) return@withContext null
                    RichKeyboardMediaResult(
                        dataUrl = "data:image/gif;base64,$b64",
                        mimeType = "image/gif",
                        isStickerOrGif = true,
                    )
                }
                rawBytes != null && (detectedMime == "image/webp" || detectedMime == "image/png") -> {
                    if (rawBytes.size <= maxRawBytes) {
                        val b64 = Base64.encodeToString(rawBytes, Base64.NO_WRAP)
                        val url = "data:$detectedMime;base64,$b64"
                        if (url.length <= 890_000) {
                            return@withContext RichKeyboardMediaResult(
                                dataUrl = url,
                                mimeType = detectedMime,
                                isStickerOrGif = true,
                            )
                        }
                    }
                    // If static WebP/PNG sticker is oversized (e.g., high-res Emoji Kitchen PNG),
                    // downscale while preserving transparency.
                    if (detectedMime == "image/webp" && isAnimatedWebp(rawBytes)) {
                        return@withContext null
                    }
                    val scaledUrl = encodeTransparentStickerFromBytes(rawBytes, maxRawBytes)
                        ?: return@withContext null
                    val outMime = if (scaledUrl.startsWith("data:image/webp")) "image/webp" else "image/png"
                    RichKeyboardMediaResult(
                        dataUrl = scaledUrl,
                        mimeType = outMime,
                        isStickerOrGif = true,
                    )
                }
                else -> {
                    val jpegUrl = encodeUriToDataUrl(context, uri) ?: return@withContext null
                    RichKeyboardMediaResult(
                        dataUrl = jpegUrl,
                        mimeType = "image/jpeg",
                        isStickerOrGif = false,
                    )
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun readBytesWithLimit(context: Context, uri: Uri, maxBytes: Int): ByteArray? {
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val out = ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                    val read = input.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > maxBytes) return null
                    out.write(buf, 0, read)
                }
                out.toByteArray()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun detectImageMimeType(bytes: ByteArray?, fallbackMime: String?): String {
        if (bytes != null && bytes.size >= 12) {
            val isGif = bytes[0] == 'G'.code.toByte() &&
                bytes[1] == 'I'.code.toByte() &&
                bytes[2] == 'F'.code.toByte() &&
                bytes[3] == '8'.code.toByte()
            if (isGif) return "image/gif"

            val isWebp = bytes[0] == 'R'.code.toByte() &&
                bytes[1] == 'I'.code.toByte() &&
                bytes[2] == 'F'.code.toByte() &&
                bytes[3] == 'F'.code.toByte() &&
                bytes[8] == 'W'.code.toByte() &&
                bytes[9] == 'E'.code.toByte() &&
                bytes[10] == 'B'.code.toByte() &&
                bytes[11] == 'P'.code.toByte()
            if (isWebp) return "image/webp"

            val isPng = (bytes[0].toInt() and 0xFF) == 0x89 &&
                bytes[1] == 'P'.code.toByte() &&
                bytes[2] == 'N'.code.toByte() &&
                bytes[3] == 'G'.code.toByte()
            if (isPng) return "image/png"
        }
        val clean = fallbackMime?.lowercase(Locale.US).orEmpty()
        return when {
            clean.contains("gif") -> "image/gif"
            clean.contains("webp") -> "image/webp"
            clean.contains("png") -> "image/png"
            else -> "image/jpeg"
        }
    }

    private fun isAnimatedWebp(bytes: ByteArray): Boolean {
        val needle = byteArrayOf('A'.code.toByte(), 'N'.code.toByte(), 'I'.code.toByte(), 'M'.code.toByte())
        val limit = (bytes.size - needle.size).coerceAtMost(512)
        for (i in 12..limit) {
            if (bytes[i] == needle[0] &&
                bytes[i + 1] == needle[1] &&
                bytes[i + 2] == needle[2] &&
                bytes[i + 3] == needle[3]
            ) {
                return true
            }
        }
        return false
    }

    private fun encodeTransparentStickerFromBytes(rawBytes: ByteArray, maxRawBytes: Int): String? {
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size) ?: return null
        val dims = intArrayOf(512, 384, 288)
        return try {
            for (dim in dims) {
                val ratio = dim.toFloat() / max(decoded.width, decoded.height).coerceAtLeast(1)
                val target = if (ratio < 1f) {
                    Bitmap.createScaledBitmap(
                        decoded,
                        (decoded.width * ratio).roundToInt().coerceAtLeast(1),
                        (decoded.height * ratio).roundToInt().coerceAtLeast(1),
                        true,
                    )
                } else {
                    decoded
                }
                val out = ByteArrayOutputStream()
                val mime: String
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    target.compress(Bitmap.CompressFormat.WEBP_LOSSY, 82, out)
                    mime = "image/webp"
                } else {
                    target.compress(Bitmap.CompressFormat.PNG, 90, out)
                    mime = "image/png"
                }
                if (target !== decoded) target.recycle()
                val compressed = out.toByteArray()
                if (compressed.size <= maxRawBytes) {
                    val b64 = Base64.encodeToString(compressed, Base64.NO_WRAP)
                    val dataUrl = "data:$mime;base64,$b64"
                    if (dataUrl.length <= 890_000) return dataUrl
                }
            }
            null
        } finally {
            decoded.recycle()
        }
    }

    suspend fun decodeOrientedPreviewBitmap(
        context: Context,
        uri: Uri,
        maxDimPx: Int = 1080,
    ): Bitmap? = withContext(Dispatchers.IO) {
        try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight)
            var sampleSize = 1
            while (maxDim / sampleSize > maxDimPx * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null
            val oriented = applyExifOrientation(context, uri, decoded)
            if (oriented !== decoded) decoded.recycle()
            val ratio = maxDimPx.toFloat() / max(oriented.width, oriented.height).coerceAtLeast(1)
            if (ratio < 1f) {
                val scaled = Bitmap.createScaledBitmap(
                    oriented,
                    (oriented.width * ratio).roundToInt().coerceAtLeast(1),
                    (oriented.height * ratio).roundToInt().coerceAtLeast(1),
                    true,
                )
                if (scaled !== oriented) oriented.recycle()
                scaled
            } else {
                oriented
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Crops an avatar image to match the interactive circular pan/zoom cropper.
     * [normOffsetX] and [normOffsetY] are in [-1f, 1f], where +1 means the image
     * was dragged fully right/down (revealing its left/top edge).
     */
    suspend fun encodeCroppedAvatarToDataUrl(
        context: Context,
        uri: Uri,
        zoom: Float,
        normOffsetX: Float,
        normOffsetY: Float,
    ): String? = withContext(Dispatchers.IO) {
        try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight)
            var sampleSize = 1
            while (maxDim / sampleSize > 1600) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            val oriented = applyExifOrientation(context, uri, decoded)
            val safeZoom = zoom.coerceIn(1f, 4f)
            val minSide = min(oriented.width, oriented.height).toFloat()
            val cropSide = (minSide / safeZoom).coerceIn(1f, minSide)
            val availableX = (oriented.width - cropSide).coerceAtLeast(0f)
            val availableY = (oriented.height - cropSide).coerceAtLeast(0f)
            val cropLeft = ((availableX / 2f) * (1f - normOffsetX.coerceIn(-1f, 1f))).roundToInt()
                .coerceIn(0, (oriented.width - 1).coerceAtLeast(0))
            val cropTop = ((availableY / 2f) * (1f - normOffsetY.coerceIn(-1f, 1f))).roundToInt()
                .coerceIn(0, (oriented.height - 1).coerceAtLeast(0))
            val cropPx = cropSide.roundToInt()
                .coerceIn(1, min(oriented.width - cropLeft, oriented.height - cropTop).coerceAtLeast(1))

            val cropped = Bitmap.createBitmap(oriented, cropLeft, cropTop, cropPx, cropPx)
            val scaled = if (cropped.width != MAX_AVATAR_DIM || cropped.height != MAX_AVATAR_DIM) {
                Bitmap.createScaledBitmap(cropped, MAX_AVATAR_DIM, MAX_AVATAR_DIM, true)
            } else {
                cropped
            }

            var quality = 92
            var base64 = ""
            while (quality >= 52) {
                val baos = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                val encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                if (encoded.length + 30 <= MAX_AVATAR_BASE64_LENGTH) {
                    base64 = "data:image/jpeg;base64,$encoded"
                    break
                }
                quality -= 8
            }
            if (base64.isBlank()) {
                val fallback = Bitmap.createScaledBitmap(scaled, 260, 260, true)
                val baos = ByteArrayOutputStream()
                fallback.compress(Bitmap.CompressFormat.JPEG, 72, baos)
                val encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                if (encoded.length + 30 <= MAX_AVATAR_BASE64_LENGTH) {
                    base64 = "data:image/jpeg;base64,$encoded"
                }
                if (fallback !== scaled) fallback.recycle()
            }
            if (scaled !== cropped) scaled.recycle()
            if (cropped !== oriented) cropped.recycle()
            if (oriented !== decoded) oriented.recycle()
            decoded.recycle()
            base64.ifBlank { null }
        } catch (_: Exception) {
            null
        }
    }

    private fun encodeBitmapToDataUrl(
        context: Context,
        uri: Uri,
        maxDimPx: Int,
        maxBase64Len: Int,
        squareCrop: Boolean,
    ): String? {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight)
            var sampleSize = 1
            while (maxDim / sampleSize > maxDimPx * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return null

            val oriented = applyExifOrientation(context, uri, decoded)
            val cropped = if (squareCrop && oriented.width != oriented.height) {
                val side = min(oriented.width, oriented.height)
                val x = (oriented.width - side) / 2
                val y = (oriented.height - side) / 2
                Bitmap.createBitmap(oriented, x, y, side, side)
            } else {
                oriented
            }

            val ratio = maxDimPx.toFloat() / max(cropped.width, cropped.height).coerceAtLeast(1)
            val scaled = if (ratio < 1f) {
                Bitmap.createScaledBitmap(
                    cropped,
                    (cropped.width * ratio).roundToInt().coerceAtLeast(1),
                    (cropped.height * ratio).roundToInt().coerceAtLeast(1),
                    true,
                )
            } else {
                cropped
            }

            var quality = 92
            var base64 = ""
            while (quality >= 52) {
                val baos = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
                val encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                if (encoded.length + 30 <= maxBase64Len) {
                    base64 = "data:image/jpeg;base64,$encoded"
                    break
                }
                quality -= 8
            }
            if (base64.isBlank()) {
                val fallback = Bitmap.createScaledBitmap(
                    scaled,
                    (scaled.width * 0.72f).roundToInt().coerceAtLeast(1),
                    (scaled.height * 0.72f).roundToInt().coerceAtLeast(1),
                    true,
                )
                val baos = ByteArrayOutputStream()
                fallback.compress(Bitmap.CompressFormat.JPEG, 72, baos)
                val encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                if (encoded.length + 30 <= maxBase64Len) {
                    base64 = "data:image/jpeg;base64,$encoded"
                }
                if (fallback !== scaled) fallback.recycle()
            }
            if (scaled !== cropped) scaled.recycle()
            if (cropped !== oriented) cropped.recycle()
            if (oriented !== decoded) oriented.recycle()
            decoded.recycle()
            base64.ifBlank { null }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun saveCustomWallpaperFile(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val maxDim = max(boundsOpts.outWidth, boundsOpts.outHeight)
            var sampleSize = 1
            while (maxDim / sampleSize > 1920 * 2) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext null

            val oriented = applyExifOrientation(context, uri, decoded)
            val ratio = 1920f / max(oriented.width, oriented.height).coerceAtLeast(1)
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

            val dir = File(context.filesDir, "wallpapers").apply { mkdirs() }
            val outFile = File(dir, "custom_wp_${System.currentTimeMillis()}.jpg")
            // Clean previous custom wallpapers so disk usage stays tidy
            dir.listFiles()?.forEach { old -> if (old.name != outFile.name) old.delete() }
            FileOutputStream(outFile).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 92, fos)
            }
            if (scaled !== oriented) scaled.recycle()
            if (oriented !== decoded) oriented.recycle()
            decoded.recycle()
            outFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    suspend fun encodeVideoToDataUrl(context: Context, uri: Uri): Pair<String?, Long> = withContext(Dispatchers.IO) {
        val (_, detectedSecs) = getVideoMetadataLabel(context, uri)
        try {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext (null to detectedSecs)
            if (rawBytes.size <= MAX_RAW_MEDIA_BYTES) {
                val encoded = Base64.encodeToString(rawBytes, Base64.NO_WRAP)
                return@withContext ("data:video/mp4;base64,$encoded" to detectedSecs)
            }

            // Trim video cleanly with MediaExtractor + MediaMuxer to fit cloud message budget
            for (limitSec in listOf(8L, 5L, 3L)) {
                val trimmedFile = trimVideoToTempFile(context, uri, limitSec * 1_000_000L)
                if (trimmedFile != null && trimmedFile.exists()) {
                    val bytes = trimmedFile.readBytes()
                    trimmedFile.delete()
                    if (bytes.size in 1..MAX_RAW_MEDIA_BYTES) {
                        val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                        return@withContext ("data:video/mp4;base64,$encoded" to min(detectedSecs, limitSec))
                    }
                }
            }
            null to detectedSecs
        } catch (_: Exception) {
            null to detectedSecs
        }
    }

    private fun trimVideoToTempFile(context: Context, uri: Uri, maxDurationUs: Long): File? {
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        val outFile = File(context.cacheDir, "trim_${System.currentTimeMillis()}.mp4")
        return try {
            extractor.setDataSource(context, uri, null)
            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val trackIndexMap = mutableMapOf<Int, Int>()
            var maxBufferSize = 256 * 1024
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("video/") || mime.startsWith("audio/")) {
                    extractor.selectTrack(i)
                    val dstIdx = muxer.addTrack(format)
                    trackIndexMap[i] = dstIdx
                    if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                        maxBufferSize = max(maxBufferSize, format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE))
                    }
                }
            }
            if (trackIndexMap.isEmpty()) {
                outFile.delete()
                return null
            }
            muxer.start()
            val buffer = ByteBuffer.allocate(maxBufferSize)
            val bufferInfo = MediaCodec.BufferInfo()
            while (true) {
                bufferInfo.offset = 0
                bufferInfo.size = extractor.readSampleData(buffer, 0)
                if (bufferInfo.size < 0) break
                val sampleTime = extractor.sampleTime
                if (sampleTime > maxDurationUs) break
                bufferInfo.presentationTimeUs = sampleTime
                bufferInfo.flags = extractor.sampleFlags
                val trackIdx = extractor.sampleTrackIndex
                trackIndexMap[trackIdx]?.let { dst ->
                    muxer.writeSampleData(dst, buffer, bufferInfo)
                }
                extractor.advance()
            }
            muxer.stop()
            outFile
        } catch (_: Exception) {
            outFile.delete()
            null
        } finally {
            try {
                muxer?.release()
            } catch (_: Exception) {
            }
            try {
                extractor.release()
            } catch (_: Exception) {
            }
        }
    }

    data class AudioTrackInfo(
        val dataUrl: String,
        val title: String,
        val artist: String,
        val durationSec: Long,
    )

    data class LocalAudioMetadata(
        val uri: Uri,
        val title: String,
        val artist: String,
        val album: String,
        val durationMs: Long,
        val sizeBytes: Long,
        val artworkBytes: ByteArray?,
    ) {
        val durationSec: Long get() = (durationMs / 1000L).coerceAtLeast(1L)
    }

    suspend fun inspectLocalAudio(
        context: Context,
        uri: Uri,
    ): LocalAudioMetadata? = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        var durationMs = 0L
        var metaTitle: String? = null
        var metaArtist: String? = null
        var metaAlbum: String? = null
        var artwork: ByteArray? = null
        try {
            retriever.setDataSource(context, uri)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            metaTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.trim()?.takeIf { it.isNotBlank() }
            metaArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.trim()?.takeIf { it.isNotBlank() }
            metaAlbum = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)?.trim()?.takeIf { it.isNotBlank() }
            artwork = runCatching {
                retriever.embeddedPicture?.takeIf { it.size <= 512_000 }
            }.getOrNull()
        } catch (_: Exception) {
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }

        var displayName: String? = null
        var sizeBytes = 0L
        try {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    displayName = cursor.getString(0)?.substringBeforeLast('.')?.trim()
                    if (!cursor.isNull(1)) {
                        sizeBytes = cursor.getLong(1).coerceAtLeast(0L)
                    }
                }
            }
        } catch (_: Exception) {
        }

        if (durationMs <= 0L) {
            // Fall back to MediaExtractor duration if MediaMetadataRetriever didn't report it
            val extractor = MediaExtractor()
            try {
                extractor.setDataSource(context, uri, null)
                for (i in 0 until extractor.trackCount) {
                    val fmt = extractor.getTrackFormat(i)
                    val mime = fmt.getString(android.media.MediaFormat.KEY_MIME).orEmpty()
                    if (mime.startsWith("audio/") && fmt.containsKey(android.media.MediaFormat.KEY_DURATION)) {
                        durationMs = fmt.getLong(android.media.MediaFormat.KEY_DURATION) / 1000L
                        break
                    }
                }
            } catch (_: Exception) {
            } finally {
                try {
                    extractor.release()
                } catch (_: Exception) {
                }
            }
        }

        if (durationMs <= 0L && sizeBytes <= 0L) return@withContext null

        LocalAudioMetadata(
            uri = uri,
            title = (metaTitle ?: displayName ?: "Status Song").take(100),
            artist = (metaArtist ?: "On device").take(80),
            album = metaAlbum.orEmpty().take(80),
            durationMs = durationMs.coerceAtLeast(1_000L),
            sizeBytes = sizeBytes,
            artworkBytes = artwork,
        )
    }

    /**
     * Natively trims and encodes any device audio file (MP3, M4A, AAC, WAV, OGG, FLAC)
     * into a compact M4A/AAC clip so it fits comfortably inside Firestore status limits.
     * Uses fast lossless MediaMuxer copy when possible, falling back to MediaCodec AAC transcoding.
     */
    suspend fun trimAndEncodeAudioClip(
        context: Context,
        uri: Uri,
        startMs: Long,
        clipDurationMs: Long,
        title: String,
        artist: String,
        maxRawBytes: Int = 380_000,
    ): AudioTrackInfo? = withContext(Dispatchers.IO) {
        val safeStartMs = startMs.coerceAtLeast(0L)
        val safeClipMs = clipDurationMs.coerceIn(3_000L, 30_000L)
        val clipDurationSec = (safeClipMs / 1000L).coerceIn(1L, 60L)
        val cacheDir = context.cacheDir

        // 1. Try fast lossless trim for AAC/M4A sources when the slice fits under maxRawBytes
        val losslessOut = File(cacheDir, "clip_copy_${System.currentTimeMillis()}.m4a")
        try {
            val copied = tryLosslessTrimAudio(context, uri, losslessOut, safeStartMs * 1000L, (safeStartMs + safeClipMs) * 1000L)
            if (copied && losslessOut.exists() && losslessOut.length() in 1_024L..maxRawBytes.toLong()) {
                val bytes = losslessOut.readBytes()
                val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                return@withContext AudioTrackInfo(
                    dataUrl = "data:audio/mp4;base64,$encoded",
                    title = title.trim().ifBlank { "Status Song" }.take(100),
                    artist = artist.trim().ifBlank { "Music" }.take(80),
                    durationSec = clipDurationSec,
                )
            }
        } catch (_: Exception) {
        } finally {
            runCatching { losslessOut.delete() }
        }

        // 2. Native MediaCodec decode -> adaptive bitrate AAC-LC encode -> M4A mux
        val targetBitrate = (((maxRawBytes * 0.80) * 8.0) / clipDurationSec.toDouble())
            .toInt()
            .coerceIn(32_000, 96_000)
        val transcodedOut = File(cacheDir, "clip_aac_${System.currentTimeMillis()}.m4a")
        try {
            val ok = transcodeAudioClipToAac(
                context = context,
                uri = uri,
                outputFile = transcodedOut,
                startUs = safeStartMs * 1000L,
                endUs = (safeStartMs + safeClipMs) * 1000L,
                targetBitrate = targetBitrate,
            )
            if (ok && transcodedOut.exists() && transcodedOut.length() in 512L..maxRawBytes.toLong()) {
                val bytes = transcodedOut.readBytes()
                val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
                return@withContext AudioTrackInfo(
                    dataUrl = "data:audio/mp4;base64,$encoded",
                    title = title.trim().ifBlank { "Status Song" }.take(100),
                    artist = artist.trim().ifBlank { "Music" }.take(80),
                    durationSec = clipDurationSec,
                )
            }
        } catch (_: Exception) {
        } finally {
            runCatching { transcodedOut.delete() }
        }

        // 3. Final fallback: direct read if the original file itself is already small enough
        if (safeStartMs == 0L) {
            return@withContext encodeAudioTrackFromUri(context, uri, maxRawBytes = maxRawBytes)?.copy(
                title = title.trim().ifBlank { "Status Song" }.take(100),
                artist = artist.trim().ifBlank { "Music" }.take(80),
            )
        }
        null
    }

    private fun tryLosslessTrimAudio(
        context: Context,
        uri: Uri,
        outputFile: File,
        startUs: Long,
        endUs: Long,
    ): Boolean {
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        var started = false
        return try {
            extractor.setDataSource(context, uri, null)
            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime == MediaFormat.MIMETYPE_AUDIO_AAC) {
                    audioTrackIndex = i
                    audioFormat = fmt
                    break
                }
            }
            if (audioTrackIndex < 0 || audioFormat == null) return false

            extractor.selectTrack(audioTrackIndex)
            if (startUs > 0L) {
                extractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            }
            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val dstTrack = muxer.addTrack(audioFormat)
            muxer.start()
            started = true

            val maxBufSize = if (audioFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                audioFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE).coerceIn(16_384, 512_000)
            } else {
                128_000
            }
            val buffer = ByteBuffer.allocate(maxBufSize)
            val info = MediaCodec.BufferInfo()
            var basePts = -1L
            var sampleCount = 0

            while (true) {
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break
                val pts = extractor.sampleTime
                if (pts > endUs) break
                if (pts >= startUs - 50_000L) {
                    if (basePts < 0L) basePts = pts
                    info.offset = 0
                    info.size = sampleSize
                    info.presentationTimeUs = (pts - basePts).coerceAtLeast(0L)
                    info.flags = extractor.sampleFlags
                    muxer.writeSampleData(dstTrack, buffer, info)
                    sampleCount += 1
                }
                extractor.advance()
            }
            sampleCount > 0
        } catch (_: Exception) {
            false
        } finally {
            try {
                if (started) muxer?.stop()
            } catch (_: Exception) {
            }
            try {
                muxer?.release()
            } catch (_: Exception) {
            }
            try {
                extractor.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun transcodeAudioClipToAac(
        context: Context,
        uri: Uri,
        outputFile: File,
        startUs: Long,
        endUs: Long,
        targetBitrate: Int,
    ): Boolean {
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var muxerTrackIndex = -1
        val deadlineMs = System.currentTimeMillis() + 25_000L

        return try {
            extractor.setDataSource(context, uri, null)
            var audioTrackIndex = -1
            var inputFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    inputFormat = fmt
                    break
                }
            }
            if (audioTrackIndex < 0 || inputFormat == null) return false
            val inputMime = inputFormat.getString(MediaFormat.KEY_MIME) ?: return false

            extractor.selectTrack(audioTrackIndex)
            if (startUs > 0L) {
                extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            }

            val srcSampleRate = if (inputFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                inputFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceIn(8_000, 48_000)
            } else {
                44_100
            }
            val srcChannels = if (inputFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                inputFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 2)
            } else {
                2
            }

            // Downmix to mono for compact status clips while preserving clear vocal quality
            val encSampleRate = srcSampleRate.coerceAtMost(44_100)
            val encChannels = 1

            decoder = MediaCodec.createDecoderByType(inputMime).apply {
                configure(inputFormat, null, null, 0)
                start()
            }

            val encFormat = MediaFormat.createAudioFormat(
                MediaFormat.MIMETYPE_AUDIO_AAC,
                encSampleRate,
                encChannels,
            ).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, android.media.MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, targetBitrate)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16_384)
            }

            encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC).apply {
                configure(encFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                start()
            }

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            val decInfo = MediaCodec.BufferInfo()
            val encInfo = MediaCodec.BufferInfo()
            val pcmQueue = ArrayDeque<ByteArray>()
            var activePcm: ByteArray? = null
            var activePcmOffset = 0
            var totalOutSamples = 0L

            var extractorDone = false
            var decoderDone = false
            var encoderInputDone = false
            var encoderDone = false
            var activeSrcChannels = srcChannels

            val timeoutUs = 10_000L

            while (!encoderDone && System.currentTimeMillis() < deadlineMs) {
                // Feed extractor -> decoder
                if (!extractorDone) {
                    val inIdx = decoder.dequeueInputBuffer(timeoutUs)
                    if (inIdx >= 0) {
                        val inBuf = decoder.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val size = extractor.readSampleData(inBuf, 0)
                            val pts = extractor.sampleTime
                            if (size < 0 || pts > endUs + 250_000L) {
                                decoder.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                extractorDone = true
                            } else {
                                decoder.queueInputBuffer(inIdx, 0, size, pts, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                // Drain decoder -> PCM queue (keeping only [startUs, endUs] and downmixing to mono)
                if (!decoderDone) {
                    val outIdx = decoder.dequeueOutputBuffer(decInfo, timeoutUs)
                    when {
                        outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            val outFmt = decoder.outputFormat
                            if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                                activeSrcChannels = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 2)
                            }
                        }
                        outIdx >= 0 -> {
                            val outBuf = decoder.getOutputBuffer(outIdx)
                            if (outBuf != null && decInfo.size > 0 && decInfo.presentationTimeUs in startUs..endUs) {
                                outBuf.position(decInfo.offset)
                                outBuf.limit(decInfo.offset + decInfo.size)
                                val raw = ByteArray(decInfo.size)
                                outBuf.get(raw)
                                val mono = if (activeSrcChannels == 2) downmixStereoPcm16ToMono(raw) else raw
                                if (mono.isNotEmpty()) pcmQueue.addLast(mono)
                            }
                            decoder.releaseOutputBuffer(outIdx, false)
                            if ((decInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                decoderDone = true
                            }
                        }
                    }
                }

                // Feed PCM queue -> encoder
                if (!encoderInputDone && (pcmQueue.isNotEmpty() || activePcm != null || decoderDone)) {
                    val encInIdx = encoder.dequeueInputBuffer(timeoutUs)
                    if (encInIdx >= 0) {
                        val encInBuf = encoder.getInputBuffer(encInIdx)
                        if (encInBuf != null) {
                            encInBuf.clear()
                            if (activePcm == null && pcmQueue.isNotEmpty()) {
                                activePcm = pcmQueue.removeFirst()
                                activePcmOffset = 0
                            }
                            val chunk = activePcm
                            if (chunk != null) {
                                val available = chunk.size - activePcmOffset
                                val toCopy = minOf(available, encInBuf.remaining()).let { it - (it % 2) }
                                if (toCopy > 0) {
                                    encInBuf.put(chunk, activePcmOffset, toCopy)
                                    val ptsUs = (totalOutSamples * 1_000_000L) / encSampleRate.toLong()
                                    encoder.queueInputBuffer(encInIdx, 0, toCopy, ptsUs, 0)
                                    totalOutSamples += (toCopy / 2).toLong()
                                    activePcmOffset += toCopy
                                    if (activePcmOffset >= chunk.size) {
                                        activePcm = null
                                        activePcmOffset = 0
                                    }
                                } else {
                                    activePcm = null
                                    activePcmOffset = 0
                                    encoder.queueInputBuffer(encInIdx, 0, 0, 0L, 0)
                                }
                            } else if (decoderDone) {
                                val ptsUs = (totalOutSamples * 1_000_000L) / encSampleRate.toLong()
                                encoder.queueInputBuffer(encInIdx, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                encoderInputDone = true
                            }
                        }
                    }
                }

                // Drain encoder -> muxer
                var drainMore = true
                while (drainMore) {
                    val encOutIdx = encoder.dequeueOutputBuffer(encInfo, timeoutUs)
                    when {
                        encOutIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> drainMore = false
                        encOutIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            if (!muxerStarted) {
                                muxerTrackIndex = muxer.addTrack(encoder.outputFormat)
                                muxer.start()
                                muxerStarted = true
                            }
                        }
                        encOutIdx >= 0 -> {
                            val encOutBuf = encoder.getOutputBuffer(encOutIdx)
                            if (encOutBuf != null &&
                                encInfo.size > 0 &&
                                (encInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 &&
                                muxerStarted
                            ) {
                                encOutBuf.position(encInfo.offset)
                                encOutBuf.limit(encInfo.offset + encInfo.size)
                                muxer.writeSampleData(muxerTrackIndex, encOutBuf, encInfo)
                            }
                            encoder.releaseOutputBuffer(encOutIdx, false)
                            if ((encInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                encoderDone = true
                                drainMore = false
                            }
                        }
                        else -> drainMore = false
                    }
                }
            }

            muxerStarted && totalOutSamples > 0L
        } catch (_: Exception) {
            false
        } finally {
            runCatching { decoder?.stop() }
            runCatching { decoder?.release() }
            runCatching { encoder?.stop() }
            runCatching { encoder?.release() }
            runCatching { if (muxerStarted) muxer?.stop() }
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun downmixStereoPcm16ToMono(stereo: ByteArray): ByteArray {
        val frameCount = stereo.size / 4
        if (frameCount <= 0) return ByteArray(0)
        val mono = ByteArray(frameCount * 2)
        for (i in 0 until frameCount) {
            val sOff = i * 4
            val left = (stereo[sOff].toInt() and 0xFF) or (stereo[sOff + 1].toInt() shl 8)
            val right = (stereo[sOff + 2].toInt() and 0xFF) or (stereo[sOff + 3].toInt() shl 8)
            val avg = ((left.toShort().toInt() + right.toShort().toInt()) / 2).toShort().toInt()
            val mOff = i * 2
            mono[mOff] = (avg and 0xFF).toByte()
            mono[mOff + 1] = ((avg shr 8) and 0xFF).toByte()
        }
        return mono
    }

    suspend fun encodeAudioTrackFromUri(
        context: Context,
        uri: Uri,
        maxRawBytes: Int = 450_000,
    ): AudioTrackInfo? = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        var durationSec = 1L
        var metaTitle: String? = null
        var metaArtist: String? = null
        try {
            retriever.setDataSource(context, uri)
            val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 1000L
            durationSec = (durMs / 1000L).coerceIn(1L, 600L)
            metaTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)?.trim()?.takeIf { it.isNotBlank() }
            metaArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)?.trim()?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }

        val fallbackName = try {
            context.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        cursor.getString(0)?.substringBeforeLast('.')?.trim()
                    } else {
                        null
                    }
                }
        } catch (_: Exception) {
            null
        }

        try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext null
            if (bytes.size > maxRawBytes) {
                return@withContext null
            }
            val mime = context.contentResolver.getType(uri) ?: "audio/mp4"
            val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
            AudioTrackInfo(
                dataUrl = "data:$mime;base64,$encoded",
                title = (metaTitle ?: fallbackName ?: "Status Song").take(100),
                artist = (metaArtist ?: "Music").take(80),
                durationSec = durationSec,
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun encodeAudioUriToDataUrl(context: Context, uri: Uri): Pair<String?, Long> = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        var durationSec = 1L
        try {
            retriever.setDataSource(context, uri)
            val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 1000L
            durationSec = (durMs / 1000L).coerceAtLeast(1L)
        } catch (_: Exception) {
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }

        try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext (null to durationSec)
            if (bytes.size > MAX_RAW_MEDIA_BYTES) {
                return@withContext (null to durationSec)
            }
            val mime = context.contentResolver.getType(uri) ?: "audio/mp4"
            val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
            "data:$mime;base64,$encoded" to durationSec
        } catch (_: Exception) {
            null to durationSec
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

    fun estimateMediaSizeLabel(message: ChatMessage): String {
        if (message.mediaSizeBytes > 0L) {
            return formatByteSize(message.mediaSizeBytes)
        }
        val rawData = message.mediaData
        if (!rawData.isNullOrBlank()) {
            val commaIdx = rawData.indexOf(',')
            val b64Len = if (commaIdx >= 0) rawData.length - commaIdx - 1 else rawData.length
            val estimatedBytes = ((b64Len * 3L) / 4L).coerceAtLeast(1024L)
            return formatByteSize(estimatedBytes)
        }
        if (MessageType.fromRaw(message.messageType) == MessageType.DOCUMENT) {
            val sizeBytes = max(14_200L, message.text.length * 420L)
            return formatByteSize(sizeBytes)
        }
        return "Media"
    }

    fun formatByteSize(bytes: Long): String {
        return when {
            bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024f))
            bytes >= 1024L -> "${(bytes / 1024L).coerceAtLeast(1L)} KB"
            else -> "$bytes B"
        }
    }

    private fun resolveExtension(type: MessageType, fileName: String? = null, mimeType: String? = null): String {
        val fromName = fileName?.substringAfterLast('.', "")
            ?.lowercase(Locale.US)
            ?.filter { it.isLetterOrDigit() }
            ?.take(8)
        if (!fromName.isNullOrBlank() && fromName.length in 1..6) return fromName
        val fromMime = when (mimeType?.lowercase(Locale.US)?.substringBefore(';')?.trim()) {
            "image/jpeg", "image/jpg" -> "jpg"
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            "video/mp4" -> "mp4"
            "video/webm" -> "webm"
            "audio/mp4", "audio/m4a", "audio/x-m4a" -> "m4a"
            "audio/mpeg" -> "mp3"
            "audio/ogg" -> "ogg"
            "application/pdf" -> "pdf"
            "application/zip" -> "zip"
            "text/plain" -> "txt"
            else -> null
        }
        if (!fromMime.isNullOrBlank()) return fromMime
        return when (type) {
            MessageType.IMAGE -> "jpg"
            MessageType.VIDEO -> "mp4"
            MessageType.AUDIO -> "m4a"
            MessageType.DOCUMENT -> "bin"
            else -> "bin"
        }
    }

    fun getDownloadedMediaFile(
        context: Context,
        messageId: String,
        type: MessageType,
        fileName: String? = null,
        mimeType: String? = null,
    ): File {
        val dir = File(context.filesDir, "downloaded_media").apply { mkdirs() }
        val ext = if (fileName == null && mimeType == null) {
            when (type) {
                MessageType.IMAGE -> "jpg"
                MessageType.VIDEO -> "mp4"
                MessageType.AUDIO -> "m4a"
                MessageType.DOCUMENT -> "txt"
                else -> "bin"
            }
        } else {
            resolveExtension(type, fileName, mimeType)
        }
        return File(dir, "media_${messageId}.$ext")
    }

    fun findLocalMediaFileById(
        context: Context,
        messageId: String,
        type: MessageType,
        fileName: String? = null,
        mimeType: String? = null,
    ): File? {
        if (messageId.isBlank()) return null
        val preferred = getDownloadedMediaFile(context, messageId, type, fileName, mimeType)
        if (preferred.exists() && preferred.length() > 0L) return preferred
        val legacy = getDownloadedMediaFile(context, messageId, type)
        if (legacy.exists() && legacy.length() > 0L) return legacy
        val dir = File(context.filesDir, "downloaded_media")
        if (!dir.exists()) return null
        val prefix = "media_${messageId}."
        return dir.listFiles()?.firstOrNull { it.isFile && it.name.startsWith(prefix) && it.length() > 0L }
    }

    fun findLocalMediaFile(context: Context, message: ChatMessage): File? {
        return findLocalMediaFileById(
            context = context,
            messageId = message.id,
            type = MessageType.fromRaw(message.messageType),
            fileName = message.mediaFileName,
            mimeType = message.mediaMimeType,
        )
    }

    suspend fun readUriMetadata(
        context: Context,
        uri: Uri,
        type: MessageType,
    ): MediaUriMetadata = withContext(Dispatchers.IO) {
        val cr = context.contentResolver
        var displayName = when (type) {
            MessageType.IMAGE -> "Photo_${System.currentTimeMillis()}.jpg"
            MessageType.VIDEO -> "Video_${System.currentTimeMillis()}.mp4"
            MessageType.AUDIO -> "Audio_${System.currentTimeMillis()}.m4a"
            else -> "File_${System.currentTimeMillis()}"
        }
        var sizeBytes = 0L
        try {
            cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIdx >= 0) c.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
                    val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIdx >= 0 && !c.isNull(sizeIdx)) sizeBytes = c.getLong(sizeIdx).coerceAtLeast(0L)
                }
            }
        } catch (_: Exception) {
        }
        val mimeType = cr.getType(uri)?.takeIf { it.isNotBlank() } ?: when (type) {
            MessageType.IMAGE -> "image/jpeg"
            MessageType.VIDEO -> "video/mp4"
            MessageType.AUDIO -> "audio/mp4"
            else -> "application/octet-stream"
        }
        var durationSec: Long? = null
        if (type == MessageType.VIDEO || type == MessageType.AUDIO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                val durMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                if (durMs != null && durMs > 0L) {
                    durationSec = (durMs / 1000L).coerceIn(1L, 3600L)
                }
            } catch (_: Exception) {
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }
        }
        MediaUriMetadata(
            displayName = displayName.take(200),
            mimeType = mimeType.take(100),
            sizeBytes = sizeBytes,
            durationSec = durationSec,
        )
    }

    suspend fun copyUriToLocalCache(
        context: Context,
        uri: Uri,
        messageId: String,
        type: MessageType,
        fileName: String? = null,
        mimeType: String? = null,
    ): File? = withContext(Dispatchers.IO) {
        val outFile = getDownloadedMediaFile(context, messageId, type, fileName, mimeType)
        val tmpFile = File(outFile.parentFile, "${outFile.name}.part")
        try {
            val input = context.contentResolver.openInputStream(uri) ?: return@withContext null
            var total = 0L
            input.use { ins ->
                FileOutputStream(tmpFile).use { fos ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = ins.read(buffer)
                        if (read <= 0) break
                        total += read
                        if (total > MAX_CHUNKED_MEDIA_BYTES) {
                            throw IllegalStateException("File exceeds ${formatByteSize(MAX_CHUNKED_MEDIA_BYTES)} relay limit.")
                        }
                        fos.write(buffer, 0, read)
                    }
                    fos.flush()
                }
            }
            if (total <= 0L) {
                tmpFile.delete()
                return@withContext null
            }
            if (outFile.exists()) outFile.delete()
            if (!tmpFile.renameTo(outFile)) {
                tmpFile.copyTo(outFile, overwrite = true)
                tmpFile.delete()
            }
            outFile
        } catch (e: Exception) {
            tmpFile.delete()
            throw e
        }
    }

    fun isVideoUri(context: Context, uri: Uri): Boolean {
        val mime = try {
            context.contentResolver.getType(uri)?.lowercase(Locale.US)
        } catch (_: Exception) {
            null
        }
        if (mime != null) {
            if (mime.startsWith("video/")) return true
            if (mime.startsWith("image/")) return false
        }
        val path = uri.toString().lowercase(Locale.US)
        return path.contains("/video") ||
            path.endsWith(".mp4") ||
            path.endsWith(".mov") ||
            path.endsWith(".mkv") ||
            path.endsWith(".webm") ||
            path.endsWith(".3gp")
    }

    fun getFileSizeBytes(context: Context, uri: Uri): Long {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0 && !c.isNull(idx)) c.getLong(idx).coerceAtLeast(0L) else 0L
                } else 0L
            } ?: 0L
        } catch (_: Exception) {
            0L
        }
    }

    /**
     * Compresses photos for WhatsApp-style uploads:
     * - Standard mode (default): caps longest side at 1600px, JPEG quality 78.
     * - HD mode: caps longest side at 3840px, JPEG quality 92.
     * Preserves GIFs/animated images directly and skips recompression if already smaller.
     */
    suspend fun compressImageForUpload(
        context: Context,
        uri: Uri,
        isHd: Boolean,
        messageId: String,
        fileName: String? = null,
        mimeType: String? = null,
    ): File? = withContext(Dispatchers.IO) {
        val cleanMime = mimeType?.lowercase(Locale.US).orEmpty()
        if (cleanMime == "image/gif") {
            return@withContext copyUriToLocalCache(context, uri, messageId, MessageType.IMAGE, fileName, mimeType)
        }
        val rawFile = copyUriToLocalCache(context, uri, messageId, MessageType.IMAGE, fileName, mimeType)
            ?: return@withContext null
        val originalSize = rawFile.length()
        if (originalSize <= 0L) return@withContext null

        val maxDim = if (isHd) 3840 else 1600
        val jpegQuality = if (isHd) 92 else 78

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        try {
            BitmapFactory.decodeFile(rawFile.absolutePath, bounds)
        } catch (_: Exception) {
            return@withContext rawFile
        }
        val srcW = bounds.outWidth
        val srcH = bounds.outHeight
        if (srcW <= 0 || srcH <= 0) return@withContext rawFile

        // Skip recompression if already compact and within dimension cap
        val softByteCap = if (isHd) 3_500_000L else 420_000L
        if (max(srcW, srcH) <= maxDim && originalSize <= softByteCap) {
            return@withContext rawFile
        }

        var sampleSize = 1
        while (max(srcW / sampleSize, srcH / sampleSize) > maxDim * 2) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = try {
            BitmapFactory.decodeFile(rawFile.absolutePath, decodeOpts)
        } catch (_: Exception) {
            null
        } ?: return@withContext rawFile

        val rotated = try {
            val exif = ExifInterface(rawFile.absolutePath)
            val orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            }
            if (!matrix.isIdentity) {
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }
        } catch (_: Exception) {
            decoded
        }

        val scaled = if (max(rotated.width, rotated.height) > maxDim) {
            val scale = maxDim.toFloat() / max(rotated.width, rotated.height).toFloat()
            val targetW = (rotated.width * scale).roundToInt().coerceAtLeast(1)
            val targetH = (rotated.height * scale).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(rotated, targetW, targetH, true).also {
                if (it !== rotated) rotated.recycle()
            }
        } else {
            rotated
        }

        val jpegFile = getDownloadedMediaFile(context, messageId, MessageType.IMAGE, "photo.jpg", "image/jpeg")
        val tmpOut = File(jpegFile.parentFile, "${jpegFile.name}.cmp")
        try {
            FileOutputStream(tmpOut).use { fos ->
                scaled.compress(Bitmap.CompressFormat.JPEG, jpegQuality, fos)
                fos.flush()
            }
            scaled.recycle()
            if (tmpOut.exists() && tmpOut.length() in 1L until originalSize) {
                if (rawFile.exists() && rawFile.absolutePath != jpegFile.absolutePath) {
                    rawFile.delete()
                }
                if (jpegFile.exists()) jpegFile.delete()
                if (!tmpOut.renameTo(jpegFile)) {
                    tmpOut.copyTo(jpegFile, overwrite = true)
                    tmpOut.delete()
                }
                jpegFile
            } else {
                tmpOut.delete()
                rawFile
            }
        } catch (_: Exception) {
            tmpOut.delete()
            scaled.recycle()
            rawFile
        }
    }

    private const val PICKED_GALLERY_PREFS = "verde_picked_gallery"
    private const val KEY_PICKED_GALLERY_ITEMS = "items"
    private const val MAX_PICKED_GALLERY_ITEMS = 60

    data class LocalRecentMediaItem(
        val file: File? = null,
        val uri: Uri,
        val isVideo: Boolean,
        val modifiedAtMs: Long,
        val durationSec: Long? = null,
        val id: String = file?.absolutePath ?: uri.toString(),
    )

    /**
     * Remembers device photos & videos selected through the zero-permission Android Photo Picker
     * so they remain browsable in VerdeChat's inline Recents grids for statuses and chats.
     * Attempts takePersistableUriPermission when supported by the system picker.
     */
    fun recordPickedGalleryUris(context: Context, uris: List<Uri>) {
        if (uris.isEmpty()) return
        val appCtx = context.applicationContext
        val resolver = appCtx.contentResolver
        val prefs = appCtx.getSharedPreferences(PICKED_GALLERY_PREFS, Context.MODE_PRIVATE)
        val existingArr = runCatching {
            JSONArray(prefs.getString(KEY_PICKED_GALLERY_ITEMS, "[]") ?: "[]")
        }.getOrElse { JSONArray() }

        val entries = mutableListOf<JSONObject>()
        val seen = mutableSetOf<String>()
        val now = System.currentTimeMillis()

        uris.forEach { uri ->
            val key = uri.toString()
            if (key.isBlank() || !seen.add(key)) return@forEach
            runCatching {
                resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val mime = runCatching { resolver.getType(uri) }.getOrNull().orEmpty().lowercase(Locale.US)
            val isVid = mime.startsWith("video/")
            val durSec = if (isVid) {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(appCtx, uri)
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull()?.let { (it / 1000L).coerceAtLeast(1L) }
                } catch (_: Exception) {
                    null
                } finally {
                    try { retriever.release() } catch (_: Exception) {}
                }
            } else null
            entries.add(
                JSONObject().apply {
                    put("uri", key)
                    put("isVideo", isVid)
                    put("addedAtMs", now)
                    if (durSec != null) put("durationSec", durSec)
                }
            )
        }

        for (i in 0 until existingArr.length()) {
            val obj = existingArr.optJSONObject(i) ?: continue
            val key = obj.optString("uri")
            if (key.isNotBlank() && seen.add(key)) {
                entries.add(obj)
            }
        }

        val finalArr = JSONArray()
        entries.take(MAX_PICKED_GALLERY_ITEMS).forEach { finalArr.put(it) }
        prefs.edit().putString(KEY_PICKED_GALLERY_ITEMS, finalArr.toString()).apply()
    }

    fun recordPickedGalleryUri(context: Context, uri: Uri) {
        recordPickedGalleryUris(context, listOf(uri))
    }

    /**
     * Lists recent photos & videos from both:
     * 1. Device media previously chosen via the zero-permission Android Photo Picker (if still readable), and
     * 2. App-owned directories (captured photos/videos + saved chat media).
     * Requires ZERO broad storage permissions.
     */
    suspend fun listAppRecentMedia(
        context: Context,
        filter: String = "RECENTS",
        maxItems: Int = 40,
    ): List<LocalRecentMediaItem> = withContext(Dispatchers.IO) {
        val appCtx = context.applicationContext
        val resolver = appCtx.contentResolver
        val result = mutableListOf<LocalRecentMediaItem>()
        val seenUris = mutableSetOf<String>()

        // 1. Load persisted device Photo Picker media (pruning any revoked/deleted URIs)
        val prefs = appCtx.getSharedPreferences(PICKED_GALLERY_PREFS, Context.MODE_PRIVATE)
        val rawArr = runCatching {
            JSONArray(prefs.getString(KEY_PICKED_GALLERY_ITEMS, "[]") ?: "[]")
        }.getOrElse { JSONArray() }
        val keptArr = JSONArray()
        var pruned = false
        for (i in 0 until rawArr.length()) {
            val obj = rawArr.optJSONObject(i) ?: continue
            val uriStr = obj.optString("uri")
            if (uriStr.isBlank()) {
                pruned = true
                continue
            }
            val uri = Uri.parse(uriStr)
            val readable = runCatching {
                resolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
            }.getOrDefault(false)
            if (!readable) {
                pruned = true
                continue
            }
            keptArr.put(obj)
            val isVid = obj.optBoolean("isVideo", false)
            val matches = when (filter) {
                "PHOTOS" -> !isVid
                "VIDEOS" -> isVid
                else -> true
            }
            if (matches && seenUris.add(uriStr)) {
                val addedMs = obj.optLong("addedAtMs", 0L)
                val dur = if (obj.has("durationSec")) obj.optLong("durationSec").takeIf { it > 0L } else null
                result.add(
                    LocalRecentMediaItem(
                        file = null,
                        uri = uri,
                        isVideo = isVid,
                        modifiedAtMs = addedMs,
                        durationSec = dur,
                        id = uriStr,
                    )
                )
            }
        }
        if (pruned) {
            prefs.edit().putString(KEY_PICKED_GALLERY_ITEMS, keptArr.toString()).apply()
        }

        // 2. Load app-owned media directories
        val imageExts = setOf("jpg", "jpeg", "png", "webp")
        val videoExts = setOf("mp4", "mov", "mkv", "webm", "3gp")
        val dirs = listOf(
            File(appCtx.cacheDir, "camera_photos"),
            File(appCtx.cacheDir, "camera_videos"),
            File(appCtx.filesDir, "downloaded_media"),
        )
        val candidates = mutableListOf<File>()
        dirs.forEach { dir ->
            if (dir.exists()) {
                dir.listFiles()?.forEach { f ->
                    if (f.isFile && f.length() > 0L && !f.name.endsWith(".part") && !f.name.endsWith(".cmp")) {
                        val ext = f.extension.lowercase(Locale.US)
                        val isImg = ext in imageExts
                        val isVid = ext in videoExts
                        val matches = when (filter) {
                            "PHOTOS" -> isImg
                            "VIDEOS" -> isVid
                            else -> isImg || isVid
                        }
                        if (matches) candidates.add(f)
                    }
                }
            }
        }
        candidates
            .sortedByDescending { it.lastModified() }
            .take(maxItems)
            .forEach { file ->
                val isVid = file.extension.lowercase(Locale.US) in videoExts
                val uri = try {
                    FileProvider.getUriForFile(appCtx, "${appCtx.packageName}.fileprovider", file)
                } catch (_: Exception) {
                    Uri.fromFile(file)
                }
                if (seenUris.add(uri.toString())) {
                    val durSec = if (isVid) {
                        val retriever = MediaMetadataRetriever()
                        try {
                            retriever.setDataSource(file.absolutePath)
                            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                                ?.toLongOrNull()?.let { (it / 1000L).coerceAtLeast(1L) }
                        } catch (_: Exception) {
                            null
                        } finally {
                            try { retriever.release() } catch (_: Exception) {}
                        }
                    } else null
                    result.add(
                        LocalRecentMediaItem(
                            file = file,
                            uri = uri,
                            isVideo = isVid,
                            modifiedAtMs = file.lastModified(),
                            durationSec = durSec,
                            id = file.absolutePath,
                        )
                    )
                }
            }

        result
            .sortedByDescending { it.modifiedAtMs }
            .take(maxItems)
    }

    suspend fun getLocalCacheStats(context: Context): LocalMediaCacheStats = withContext(Dispatchers.IO) {
        val downloadedDir = File(context.filesDir, "downloaded_media")
        var dlBytes = 0L
        var dlCount = 0
        if (downloadedDir.exists()) {
            downloadedDir.listFiles()?.forEach { f ->
                if (f.isFile && !f.name.endsWith(".part")) {
                    dlBytes += f.length()
                    dlCount++
                }
            }
        }
        var tempBytes = 0L
        listOf("camera_photos", "camera_videos", "trimmed_videos").forEach { sub ->
            val d = File(context.cacheDir, sub)
            if (d.exists()) {
                d.walkTopDown().filter { it.isFile }.forEach { tempBytes += it.length() }
            }
        }
        LocalMediaCacheStats(
            downloadedBytes = dlBytes,
            downloadedFileCount = dlCount,
            tempBytes = tempBytes,
        )
    }

    suspend fun clearTempMediaCache(context: Context): Long = withContext(Dispatchers.IO) {
        var cleared = 0L
        listOf("camera_photos", "camera_videos", "trimmed_videos").forEach { sub ->
            val d = File(context.cacheDir, sub)
            if (d.exists()) {
                d.walkBottomUp().forEach { f ->
                    if (f.isFile) {
                        val len = f.length()
                        if (f.delete()) cleared += len
                    }
                }
            }
        }
        evictMemoryBitmapCache()
        cleared
    }

    fun getOrCreateTempFileFromData(
        context: Context,
        messageId: String,
        type: MessageType,
        dataUrl: String?,
        fileName: String? = null,
        mimeType: String? = null,
    ): File? {
        val cached = findLocalMediaFileById(context, messageId, type, fileName, mimeType)
        if (cached != null && cached.exists() && cached.length() > 0L) return cached
        val bytes = decodeBase64Bytes(dataUrl) ?: return null
        val target = getDownloadedMediaFile(context, messageId, type, fileName, mimeType)
        return try {
            FileOutputStream(target).use { it.write(bytes) }
            target
        } catch (_: Exception) {
            null
        }
    }

    suspend fun downloadMediaToCache(
        context: Context,
        message: ChatMessage,
        onProgress: (Float) -> Unit,
    ): File? = withContext(Dispatchers.IO) {
        val type = MessageType.fromRaw(message.messageType)
        findLocalMediaFile(context, message)?.let { existing ->
            onProgress(1f)
            return@withContext existing
        }
        val outFile = getDownloadedMediaFile(context, message.id, type, message.mediaFileName, message.mediaMimeType)
        val payloadBytes = if (type == MessageType.DOCUMENT && message.mediaData.isNullOrBlank()) {
            "VerdeChat Shared Document: ${message.text}".toByteArray()
        } else {
            decodeBase64Bytes(message.mediaData)
        } ?: return@withContext null

        try {
            val total = payloadBytes.size.coerceAtLeast(1)
            val steps = 8
            val chunkSize = (total / steps).coerceAtLeast(1)
            FileOutputStream(outFile).use { fos ->
                var offset = 0
                while (offset < total) {
                    val count = min(chunkSize, total - offset)
                    fos.write(payloadBytes, offset, count)
                    offset += count
                    onProgress((offset.toFloat() / total.toFloat()).coerceIn(0.08f, 0.96f))
                    delay(35L)
                }
            }
            onProgress(1f)
            outFile
        } catch (_: Exception) {
            outFile.delete()
            null
        }
    }

    suspend fun saveMediaToDeviceGallery(
        context: Context,
        message: ChatMessage,
    ): Result<String> = withContext(Dispatchers.IO) {
        val type = MessageType.fromRaw(message.messageType)
        val cached = findLocalMediaFile(context, message)
        val fallbackBytes = if (cached == null) {
            if (type == MessageType.DOCUMENT && message.mediaData.isNullOrBlank()) {
                "VerdeChat Shared Document: ${message.text}".toByteArray()
            } else {
                decodeBase64Bytes(message.mediaData)
            }
        } else null
        if (cached == null && fallbackBytes == null) {
            return@withContext Result.failure(IllegalStateException("Media data is unavailable on this device"))
        }

        try {
            val timestamp = System.currentTimeMillis()
            val resolvedMime = message.mediaMimeType?.takeIf { it.isNotBlank() }
            val resolvedFileName = message.mediaFileName?.takeIf { it.isNotBlank() }
            val (displayName, mimeType, collection, relPath) = when (type) {
                MessageType.IMAGE -> Quad(
                    resolvedFileName ?: "VerdeChat_$timestamp.jpg",
                    resolvedMime ?: "image/jpeg",
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY) else MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    Environment.DIRECTORY_PICTURES + "/VerdeChat",
                )
                MessageType.VIDEO -> Quad(
                    resolvedFileName ?: "VerdeChat_$timestamp.mp4",
                    resolvedMime ?: "video/mp4",
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY) else MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                    Environment.DIRECTORY_MOVIES + "/VerdeChat",
                )
                MessageType.AUDIO -> Quad(
                    resolvedFileName ?: "VerdeChat_$timestamp.m4a",
                    resolvedMime ?: "audio/mp4",
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY) else MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    Environment.DIRECTORY_MUSIC + "/VerdeChat",
                )
                else -> Quad(
                    resolvedFileName ?: message.text.ifBlank { "VerdeChat_$timestamp.bin" },
                    resolvedMime ?: "application/octet-stream",
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) MediaStore.Downloads.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY) else null,
                    Environment.DIRECTORY_DOWNLOADS + "/VerdeChat",
                )
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && collection != null) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                    put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val itemUri = context.contentResolver.insert(collection, values)
                    ?: return@withContext Result.failure(IllegalStateException("Unable to create media file"))
                context.contentResolver.openOutputStream(itemUri)?.use { out ->
                    if (cached != null) {
                        FileInputStream(cached).use { it.copyTo(out) }
                    } else if (fallbackBytes != null) {
                        out.write(fallbackBytes)
                    }
                }
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                context.contentResolver.update(itemUri, values, null, null)
                Result.success("Saved $displayName to device")
            } else {
                val appDir = File(context.getExternalFilesDir(null) ?: context.filesDir, "SavedMedia").apply { mkdirs() }
                val dest = File(appDir, displayName)
                FileOutputStream(dest).use { out ->
                    if (cached != null) {
                        FileInputStream(cached).use { it.copyTo(out) }
                    } else if (fallbackBytes != null) {
                        out.write(fallbackBytes)
                    }
                }
                Result.success("Saved to ${dest.name}")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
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
            // Perceptual sqrt curve makes normal speaking voices animate clearly
            val normalized = kotlin.math.sqrt((amp / 32767f).coerceIn(0f, 1f))
            (normalized * 100f).roundToInt().coerceIn(12, 100).toLong()
        } catch (_: Exception) {
            18L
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
    private var isPrepared: Boolean = false
    private var desiredPaused: Boolean = false
    private var desiredMuted: Boolean = false
    private var playSessionId: Long = 0L

    fun play(
        dataUrl: String?,
        speed: Float = 1.0f,
        looping: Boolean = false,
        muted: Boolean = false,
        onCompletion: () -> Unit = {},
    ): Boolean {
        stop()
        if (dataUrl.isNullOrBlank()) return false
        val sessionId = playSessionId + 1L
        playSessionId = sessionId
        desiredPaused = false
        desiredMuted = muted
        isPrepared = false

        val trimmed = dataUrl.trim()
        if (trimmed.startsWith("https://") || trimmed.startsWith("http://")) {
            return try {
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        android.media.AudioAttributes.Builder()
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                            .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                            .build()
                    )
                    setDataSource(trimmed)
                    isLooping = looping
                    setOnPreparedListener { readyMp ->
                        if (playSessionId != sessionId) {
                            try {
                                readyMp.release()
                            } catch (_: Exception) {
                            }
                            return@setOnPreparedListener
                        }
                        isPrepared = true
                        val vol = if (desiredMuted) 0f else 1f
                        readyMp.setVolume(vol, vol)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && speed != 1.0f) {
                            try {
                                readyMp.playbackParams = readyMp.playbackParams.setSpeed(speed)
                            } catch (_: Exception) {
                            }
                        }
                        if (!desiredPaused) {
                            readyMp.start()
                        }
                    }
                    setOnCompletionListener {
                        if (!looping && playSessionId == sessionId) {
                            stop()
                            onCompletion()
                        }
                    }
                    setOnErrorListener { _, _, _ ->
                        if (playSessionId == sessionId) {
                            stop()
                            onCompletion()
                        }
                        true
                    }
                    prepareAsync()
                }
                player = mp
                true
            } catch (_: Exception) {
                stop()
                false
            }
        }

        val bytes = MediaHelper.decodeBase64Bytes(trimmed) ?: return false
        return try {
            val file = File(context.cacheDir, "play_${System.currentTimeMillis()}.m4a")
            FileOutputStream(file).use { it.write(bytes) }
            tempFile = file
            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                isLooping = looping
                val vol = if (muted) 0f else 1f
                setVolume(vol, vol)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && speed != 1.0f) {
                    runCatching { playbackParams = playbackParams.setSpeed(speed.coerceIn(0.5f, 3.0f)) }
                }
                setOnCompletionListener {
                    if (!looping) {
                        stop()
                        onCompletion()
                    }
                }
                start()
            }
            isPrepared = true
            player = mp
            true
        } catch (_: Exception) {
            stop()
            false
        }
    }

    fun playFile(
        file: File,
        speed: Float = 1.0f,
        looping: Boolean = false,
        muted: Boolean = false,
        onCompletion: () -> Unit = {},
    ): Boolean {
        stop()
        if (!file.exists() || file.length() <= 0L) return false
        val sessionId = playSessionId + 1L
        playSessionId = sessionId
        desiredPaused = false
        desiredMuted = muted
        return try {
            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                isLooping = looping
                val vol = if (muted) 0f else 1f
                setVolume(vol, vol)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && speed != 1.0f) {
                    runCatching { playbackParams = playbackParams.setSpeed(speed.coerceIn(0.5f, 3.0f)) }
                }
                setOnCompletionListener {
                    if (!looping && playSessionId == sessionId) {
                        stop()
                        onCompletion()
                    }
                }
                start()
            }
            isPrepared = true
            player = mp
            true
        } catch (_: Exception) {
            stop()
            false
        }
    }

    /**
     * Previews a local audio Uri starting at [startPositionMs] without copying or encoding it first.
     */
    fun playUri(
        uri: Uri,
        startPositionMs: Int = 0,
        looping: Boolean = false,
        muted: Boolean = false,
        onCompletion: () -> Unit = {},
    ): Boolean {
        stop()
        val sessionId = playSessionId + 1L
        playSessionId = sessionId
        desiredPaused = false
        desiredMuted = muted
        isPrepared = false
        return try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    android.media.AudioAttributes.Builder()
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(context, uri)
                isLooping = looping
                setOnPreparedListener { readyMp ->
                    if (playSessionId != sessionId) {
                        runCatching { readyMp.release() }
                        return@setOnPreparedListener
                    }
                    isPrepared = true
                    val vol = if (desiredMuted) 0f else 1f
                    readyMp.setVolume(vol, vol)
                    if (startPositionMs > 0) {
                        runCatching { readyMp.seekTo(startPositionMs) }
                    }
                    if (!desiredPaused) {
                        readyMp.start()
                    }
                }
                setOnCompletionListener {
                    if (!looping && playSessionId == sessionId) {
                        stop()
                        onCompletion()
                    }
                }
                setOnErrorListener { _, _, _ ->
                    if (playSessionId == sessionId) {
                        stop()
                        onCompletion()
                    }
                    true
                }
                prepareAsync()
            }
            player = mp
            true
        } catch (_: Exception) {
            stop()
            false
        }
    }

    fun setMuted(muted: Boolean) {
        desiredMuted = muted
        if (!isPrepared) return
        try {
            val vol = if (muted) 0f else 1f
            player?.setVolume(vol, vol)
        } catch (_: Exception) {
        }
    }

    fun setSpeed(speed: Float) {
        if (!isPrepared) return
        val mp = player ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                val wasPlaying = mp.isPlaying
                mp.playbackParams = mp.playbackParams.setSpeed(speed.coerceIn(0.5f, 3.0f))
                if (!wasPlaying && mp.isPlaying) {
                    mp.pause()
                }
            } catch (_: Exception) {
            }
        }
    }

    fun pause() {
        desiredPaused = true
        if (!isPrepared) return
        try {
            if (player?.isPlaying == true) player?.pause()
        } catch (_: Exception) {
        }
    }

    fun resume() {
        desiredPaused = false
        if (!isPrepared) return
        try {
            if (player != null && player?.isPlaying == false) player?.start()
        } catch (_: Exception) {
        }
    }

    fun currentPositionProgress(): Float {
        if (!isPrepared) return 0f
        val mp = player ?: return 0f
        return try {
            val dur = mp.duration.coerceAtLeast(1)
            (mp.currentPosition.toFloat() / dur.toFloat()).coerceIn(0f, 1f)
        } catch (_: Exception) {
            0f
        }
    }

    fun seekTo(fraction: Float) {
        if (!isPrepared) return
        val mp = player ?: return
        try {
            val dur = mp.duration.coerceAtLeast(1)
            mp.seekTo((dur * fraction.coerceIn(0f, 1f)).roundToInt())
        } catch (_: Exception) {
        }
    }

    fun stop() {
        playSessionId += 1L
        isPrepared = false
        desiredPaused = false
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
