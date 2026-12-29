package com.example.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

object VerdeAiWatermark {
    const val DAILY_IMAGE_LIMIT = 3
    private const val CACHE_DIR_NAME = "verde_ai_images"

    /**
     * Decodes [imageBytes] and burns a crisp VerdeAI badge watermark directly into the
     * bottom-right corner of the bitmap pixels so saved/shared copies always retain it.
     */
    fun applyBottomRightWatermark(imageBytes: ByteArray): Bitmap? {
        if (imageBytes.isEmpty()) return null
        val decoded = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size) ?: return null
        val mutable = decoded.copy(Bitmap.Config.ARGB_8888, true) ?: return null
        if (mutable !== decoded) {
            decoded.recycle()
        }

        val canvas = Canvas(mutable)
        val w = mutable.width.toFloat()
        val h = mutable.height.toFloat()
        val base = minOf(w, h)
        val scale = (base / 768f).coerceIn(0.6f, 2.2f)

        val margin = (18f * scale).coerceAtLeast(10f)
        val padH = 12f * scale
        val padV = 7f * scale
        val ringDiameter = 20f * scale
        val gap = 8f * scale

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 19f * scale
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            letterSpacing = 0.01f
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 165, 224, 193)
            textSize = 11.5f * scale
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        val titleText = "VerdeAI"
        val subText = "verde-1.3"
        val titleWidth = titlePaint.measureText(titleText)
        val subWidth = subPaint.measureText(subText)
        val textBlockWidth = maxOf(titleWidth, subWidth)

        val titleMetrics = titlePaint.fontMetrics
        val subMetrics = subPaint.fontMetrics
        val titleH = titleMetrics.descent - titleMetrics.ascent
        val subH = subMetrics.descent - subMetrics.ascent
        val textBlockHeight = titleH + subH * 0.9f

        val pillWidth = padH + ringDiameter + gap + textBlockWidth + padH
        val pillHeight = maxOf(ringDiameter + padV * 2f, textBlockHeight + padV * 1.4f)
        val cornerRadius = pillHeight / 2f

        val pillRect = RectF(
            (w - margin - pillWidth).coerceAtLeast(margin * 0.5f),
            (h - margin - pillHeight).coerceAtLeast(margin * 0.5f),
            (w - margin).coerceAtLeast(margin * 0.5f + pillWidth),
            (h - margin).coerceAtLeast(margin * 0.5f + pillHeight),
        )

        // Subtle dark drop shadow behind pill for legibility on bright backgrounds
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(75, 0, 0, 0)
        }
        val shadowRect = RectF(pillRect).apply { offset(0f, 2f * scale) }
        canvas.drawRoundRect(shadowRect, cornerRadius, cornerRadius, shadowPaint)

        // Translucent dark VerdeChat pill background
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(185, 11, 16, 20)
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(pillRect, cornerRadius, cornerRadius, bgPaint)

        // Emerald accent outline
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(180, 33, 192, 99)
            style = Paint.Style.STROKE
            strokeWidth = (1.5f * scale).coerceAtLeast(1f)
        }
        canvas.drawRoundRect(pillRect, cornerRadius, cornerRadius, borderPaint)

        // Stylized VerdeAI ring logo
        val ringCx = pillRect.left + padH + ringDiameter / 2f
        val ringCy = pillRect.centerY()
        val ringStroke = (3.4f * scale).coerceAtLeast(2f)
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = ringStroke
            shader = LinearGradient(
                ringCx - ringDiameter / 2f,
                ringCy - ringDiameter / 2f,
                ringCx + ringDiameter / 2f,
                ringCy + ringDiameter / 2f,
                intArrayOf(
                    Color.rgb(33, 192, 99),
                    Color.rgb(0, 168, 132),
                    Color.rgb(83, 189, 235),
                ),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawCircle(ringCx, ringCy, (ringDiameter - ringStroke) / 2f, ringPaint)

        // Text stack ("VerdeAI" / "verde-1.3")
        val textX = pillRect.left + padH + ringDiameter + gap
        val topOfText = pillRect.centerY() - textBlockHeight / 2f
        val titleBaseline = topOfText - titleMetrics.ascent
        val subBaseline = titleBaseline + titleMetrics.descent + subH * 0.65f
        canvas.drawText(titleText, textX, titleBaseline, titlePaint)
        canvas.drawText(subText, textX, subBaseline, subPaint)

        return mutable
    }

    /**
     * Compresses [bitmap] to a `data:image/jpeg;base64,...` string guaranteed to stay
     * under Firestore's 250KB `ai_messages.imageDataUrl` rule limit.
     */
    fun encodeDataUrlUnderLimit(
        bitmap: Bitmap,
        maxDataUrlChars: Int = 225_000,
    ): String {
        val qualities = listOf(84, 72, 60, 48, 38)
        val maxDims = listOf(768, 640, 512, 400)
        for (dim in maxDims) {
            val scaled = scaleDownIfNeeded(bitmap, dim)
            for (q in qualities) {
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, q, out)
                val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                val dataUrl = "data:image/jpeg;base64,$b64"
                if (dataUrl.length <= maxDataUrlChars) {
                    if (scaled !== bitmap) scaled.recycle()
                    return dataUrl
                }
            }
            if (scaled !== bitmap) scaled.recycle()
        }
        val tiny = scaleDownIfNeeded(bitmap, 320)
        val out = ByteArrayOutputStream()
        tiny.compress(Bitmap.CompressFormat.JPEG, 35, out)
        if (tiny !== bitmap) tiny.recycle()
        return "data:image/jpeg;base64,${Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)}"
    }

    fun cacheFullResImage(context: Context, imageId: String, bitmap: Bitmap): File? = runCatching {
        val dir = File(context.applicationContext.cacheDir, CACHE_DIR_NAME).apply { mkdirs() }
        val file = File(dir, "${safeImageFileName(imageId)}.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
            out.flush()
        }
        file
    }.getOrNull()

    fun getCachedImageFile(context: Context, imageId: String): File? {
        if (imageId.isBlank()) return null
        val file = File(File(context.applicationContext.cacheDir, CACHE_DIR_NAME), "${safeImageFileName(imageId)}.jpg")
        return file.takeIf { it.exists() && it.length() > 0L }
    }

    fun loadDisplayBitmap(context: Context, imageId: String, imageDataUrl: String?): Bitmap? {
        getCachedImageFile(context, imageId)?.let { cached ->
            BitmapFactory.decodeFile(cached.absolutePath)?.let { return it }
        }
        if (imageDataUrl.isNullOrBlank()) return null
        return runCatching {
            val base64 = imageDataUrl.substringAfter("base64,", "")
            if (base64.isEmpty()) null
            else {
                val bytes = Base64.decode(base64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        }.getOrNull()
    }

    fun shareImage(context: Context, imageId: String, imageDataUrl: String, caption: String) {
        val file = getCachedImageFile(context, imageId) ?: run {
            val bmp = loadDisplayBitmap(context, imageId, imageDataUrl) ?: return
            try {
                cacheFullResImage(context, imageId.ifBlank { "shared_${System.currentTimeMillis()}" }, bmp)
            } finally {
                bmp.recycle()
            }
        } ?: return

        val uri = androidx.core.content.FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(android.content.Intent.EXTRA_STREAM, uri)
            if (caption.isNotBlank()) putExtra(android.content.Intent.EXTRA_TEXT, caption)
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(android.content.Intent.createChooser(intent, "Share VerdeAI image"))
    }

    private fun safeImageFileName(imageId: String): String =
        imageId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")

    suspend fun saveBitmapToGallery(
        context: Context,
        bitmap: Bitmap,
        displayName: String = "VerdeAI_${System.currentTimeMillis()}.jpg",
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.applicationContext.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/VerdeAI",
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
            } else {
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }
            val uri = resolver.insert(collection, values)
                ?: throw IllegalStateException("Could not create gallery entry.")
            resolver.openOutputStream(uri)?.use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 94, out)) {
                    throw IllegalStateException("Could not encode watermarked image.")
                }
                out.flush()
            } ?: throw IllegalStateException("Could not open gallery output stream.")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri
        }
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = maxOf(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val newW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val newH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
