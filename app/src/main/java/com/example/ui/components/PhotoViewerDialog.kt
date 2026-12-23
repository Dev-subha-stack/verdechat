package com.example.ui.components

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ChatMessage
import com.example.data.MediaHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Full-screen immersive photo viewer supporting pinch-to-zoom, double-tap zoom toggle,
 * panning while zoomed, swipe-down to dismiss, and zero-permission MediaStore gallery save.
 */
@Composable
fun PhotoViewerDialog(
    message: ChatMessage,
    onDismiss: () -> Unit,
    onNotice: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    var bitmap by remember(message.id, message.mediaData) { mutableStateOf<Bitmap?>(null) }
    var rawBytes by remember(message.id, message.mediaData) { mutableStateOf<ByteArray?>(null) }
    var loadFailed by remember(message.id, message.mediaData) { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var showChrome by remember { mutableStateOf(true) }

    var scale by remember(message.id) { mutableFloatStateOf(1f) }
    var offset by remember(message.id) { mutableStateOf(Offset.Zero) }
    var dismissDragY by remember(message.id) { mutableFloatStateOf(0f) }

    LaunchedEffect(message.id, message.mediaData, message.mediaPurged) {
        loadFailed = false
        bitmap = null
        rawBytes = null
        val result = withContext(Dispatchers.IO) {
            try {
                // Prefer device-local cached file so media stays viewable even after cloud purge
                val localFile = MediaHelper.findLocalMediaFile(context, message)
                if (localFile != null && localFile.exists() && localFile.length() > 0L) {
                    val bmp = MediaHelper.decodeSampledBitmapFromFile(localFile, maxDimPx = 2048)
                    val bytes = localFile.readBytes()
                    if (bmp != null) return@withContext (bmp to bytes)
                }
                val src = message.mediaData
                if (src.isNullOrBlank()) return@withContext null
                val bytes = if (src.startsWith("https://") || src.startsWith("http://")) {
                    val conn = (URL(src).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 8_000
                        readTimeout = 12_000
                        instanceFollowRedirects = true
                    }
                    try {
                        if (conn.responseCode !in 200..299) null
                        else conn.inputStream.use { it.readBytes() }
                    } finally {
                        conn.disconnect()
                    }
                } else {
                    MediaHelper.decodeBase64Bytes(src)
                } ?: return@withContext null
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@withContext null
                bmp to bytes
            } catch (_: Exception) {
                null
            }
        }
        if (result != null) {
            bitmap = result.first
            rawBytes = result.second
        } else {
            loadFailed = true
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val bgAlpha = (1f - (kotlin.math.abs(dismissDragY) / 900f)).coerceIn(0.45f, 1f)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = bgAlpha))
                .testTag("photo_viewer_dialog"),
        ) {
            val loadedBmp = bitmap
            when {
                loadedBmp != null -> {
                    Image(
                        bitmap = loadedBmp.asImageBitmap(),
                        contentDescription = message.text.ifBlank { "Full-screen photo" },
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y + dismissDragY
                            }
                            .pointerInput(message.id) {
                                detectTapGestures(
                                    onTap = { showChrome = !showChrome },
                                    onDoubleTap = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (scale > 1.2f) {
                                            scale = 1f
                                            offset = Offset.Zero
                                        } else {
                                            scale = 2.5f
                                        }
                                    },
                                )
                            }
                            .pointerInput(message.id) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val newScale = (scale * zoom).coerceIn(1f, 5f)
                                    scale = newScale
                                    if (newScale > 1.02f) {
                                        val maxPanX = (size.width * (newScale - 1f)) / 2f
                                        val maxPanY = (size.height * (newScale - 1f)) / 2f
                                        offset = Offset(
                                            x = (offset.x + pan.x).coerceIn(-maxPanX, maxPanX),
                                            y = (offset.y + pan.y).coerceIn(-maxPanY, maxPanY),
                                        )
                                    } else {
                                        offset = Offset.Zero
                                    }
                                }
                            }
                            .pointerInput(message.id, scale) {
                                if (scale <= 1.05f) {
                                    detectVerticalDragGestures(
                                        onDragEnd = {
                                            if (kotlin.math.abs(dismissDragY) > 190f) {
                                                onDismiss()
                                            } else {
                                                dismissDragY = 0f
                                            }
                                        },
                                        onDragCancel = { dismissDragY = 0f },
                                        onVerticalDrag = { _, dragAmount ->
                                            dismissDragY += dragAmount
                                        },
                                    )
                                }
                            },
                    )
                }
                loadFailed -> {
                    Text(
                        text = "Unable to load photo",
                        color = Color.White.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
                else -> {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }

            // Top Chrome Bar
            AnimatedVisibility(
                visible = showChrome,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                            )
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("photo_viewer_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Close photo viewer",
                            tint = Color.White,
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = message.senderName.ifBlank { "Photo" },
                            color = Color.White,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = TimestampFormatter.formatChatListTime(message.createdAt),
                            color = Color.White.copy(alpha = 0.76f),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (scale > 1.2f) {
                                scale = 1f
                                offset = Offset.Zero
                            } else {
                                scale = 2.5f
                            }
                        },
                        modifier = Modifier.testTag("photo_viewer_zoom_button"),
                    ) {
                        Icon(
                            imageVector = if (scale > 1.2f) Icons.Filled.ZoomOut else Icons.Filled.ZoomIn,
                            contentDescription = if (scale > 1.2f) "Reset zoom" else "Zoom in",
                            tint = Color.White,
                        )
                    }
                    IconButton(
                        onClick = {
                            val bytes = rawBytes ?: return@IconButton
                            if (isSaving) return@IconButton
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            scope.launch {
                                isSaving = true
                                val saved = saveImageToGallery(
                                    context = context,
                                    bytes = bytes,
                                    displayName = "VerdeChat_${System.currentTimeMillis()}.jpg",
                                )
                                isSaving = false
                                onNotice(if (saved) "Saved to Pictures/VerdeChat" else "Could not save photo")
                            }
                        },
                        enabled = rawBytes != null && !isSaving,
                        modifier = Modifier.testTag("photo_viewer_save_button"),
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = "Save photo to gallery",
                                tint = Color.White,
                            )
                        }
                    }
                }
            }

            // Bottom Caption Overlay
            AnimatedVisibility(
                visible = showChrome && message.text.isNotBlank(),
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.BottomCenter),
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(0.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = message.text,
                            color = Color.White,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        }
    }
}

private suspend fun saveImageToGallery(
    context: Context,
    bytes: ByteArray,
    displayName: String,
): Boolean = withContext(Dispatchers.IO) {
    try {
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/VerdeChat")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext false
            resolver.openOutputStream(uri)?.use { out ->
                out.write(bytes)
            } ?: return@withContext false
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } else {
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                "VerdeChat",
            ).apply { mkdirs() }
            val file = File(dir, displayName)
            FileOutputStream(file).use { it.write(bytes) }
            true
        }
    } catch (_: Exception) {
        false
    }
}
