package com.example.ui.components

import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.widget.ImageView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.GifBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.MediaHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.ByteBuffer
import java.security.MessageDigest

/**
 * Renders animated GIFs natively from either https:// URLs (with local disk caching)
 * or base64 data URLs using ImageDecoder + AnimatedImageDrawable on API 28+.
 */
@Composable
fun AnimatedGifImage(
    source: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    isSticker: Boolean = false,
) {
    val context = LocalContext.current
    var drawable by remember(source) { mutableStateOf<Drawable?>(null) }
    var failed by remember(source) { mutableStateOf(false) }

    LaunchedEffect(source) {
        drawable = null
        failed = false
        if (source.isNullOrBlank()) {
            failed = true
            return@LaunchedEffect
        }
        val loaded = withContext(Dispatchers.IO) {
            try {
                val bytes = if (source.startsWith("https://") || source.startsWith("http://")) {
                    fetchOrReadCachedBytes(context.cacheDir, source)
                } else {
                    MediaHelper.decodeBase64Bytes(source)
                } ?: return@withContext null

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val imgSource = ImageDecoder.createSource(ByteBuffer.wrap(bytes))
                    ImageDecoder.decodeDrawable(imgSource) { decoder, _, _ ->
                        decoder.isMutableRequired = false
                    }
                } else {
                    val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@withContext null
                    android.graphics.drawable.BitmapDrawable(context.resources, bmp)
                }
            } catch (_: Exception) {
                null
            }
        }
        if (loaded != null) {
            drawable = loaded
        } else {
            failed = true
        }
    }

    val scaleType = remember(contentScale) {
        when (contentScale) {
            ContentScale.Fit -> ImageView.ScaleType.FIT_CENTER
            ContentScale.Inside -> ImageView.ScaleType.CENTER_INSIDE
            else -> ImageView.ScaleType.CENTER_CROP
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        val current = drawable
        when {
            current != null -> {
                AndroidView(
                    factory = { ctx ->
                        ImageView(ctx).apply {
                            this.scaleType = scaleType
                            this.contentDescription = contentDescription
                            this.adjustViewBounds = true
                        }
                    },
                    update = { view ->
                        view.scaleType = scaleType
                        view.contentDescription = contentDescription
                        if (view.drawable !== current) {
                            view.setImageDrawable(current)
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && current is AnimatedImageDrawable) {
                            current.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                            if (!current.isRunning) {
                                current.start()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            failed -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(if (isSticker) Color.Transparent else MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isSticker) Icons.Rounded.BrokenImage else Icons.Rounded.GifBox,
                        contentDescription = if (isSticker) "Sticker unavailable" else "GIF unavailable",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(32.dp),
                    )
                }
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(if (isSticker) Color.Transparent else Color.Black.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

private fun looksLikeSupportedImage(bytes: ByteArray): Boolean {
    if (bytes.size < 12) return false
    // GIF87a / GIF89a
    if (bytes[0] == 'G'.code.toByte() && bytes[1] == 'I'.code.toByte() && bytes[2] == 'F'.code.toByte()) return true
    // WebP (RIFF....WEBP)
    if (bytes[0] == 'R'.code.toByte() && bytes[1] == 'I'.code.toByte() &&
        bytes[2] == 'F'.code.toByte() && bytes[3] == 'F'.code.toByte() &&
        bytes[8] == 'W'.code.toByte() && bytes[9] == 'E'.code.toByte() &&
        bytes[10] == 'B'.code.toByte() && bytes[11] == 'P'.code.toByte()
    ) return true
    // PNG
    if (bytes[0] == 0x89.toByte() && bytes[1] == 'P'.code.toByte() &&
        bytes[2] == 'N'.code.toByte() && bytes[3] == 'G'.code.toByte()
    ) return true
    // JPEG
    if (bytes[0] == 0xFF.toByte() && bytes[1] == 0xD8.toByte()) return true
    return false
}

private fun fetchOrReadCachedBytes(cacheDir: File, urlString: String): ByteArray? {
    val gifCacheDir = File(cacheDir, "gifs").apply { mkdirs() }
    val hash = MessageDigest.getInstance("SHA-256")
        .digest(urlString.toByteArray())
        .joinToString("") { "%02x".format(it) }
        .take(28)
    val cachedFile = File(gifCacheDir, "$hash.gif")
    if (cachedFile.exists() && cachedFile.length() > 12L) {
        val cachedBytes = cachedFile.readBytes()
        if (looksLikeSupportedImage(cachedBytes)) {
            return cachedBytes
        }
        cachedFile.delete()
    }
    val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
        connectTimeout = 8_000
        readTimeout = 10_000
        instanceFollowRedirects = true
        setRequestProperty("User-Agent", "Mozilla/5.0 (Android) VerdeChat")
        setRequestProperty("Accept", "image/gif,image/webp,image/*")
    }
    return try {
        if (conn.responseCode !in 200..299) return null
        val bytes = conn.inputStream.use { it.readBytes() }
        if (bytes.isEmpty() || bytes.size > 6_000_000 || !looksLikeSupportedImage(bytes)) return null
        try {
            FileOutputStream(cachedFile).use { it.write(bytes) }
        } catch (_: Exception) {
        }
        bytes
    } finally {
        conn.disconnect()
    }
}
