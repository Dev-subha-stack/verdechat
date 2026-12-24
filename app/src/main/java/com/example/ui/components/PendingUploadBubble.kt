package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Hd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.MediaHelper
import com.example.data.MediaUploadStatus
import com.example.data.MessageType
import com.example.data.PendingMediaUpload
import com.example.ui.theme.LocalVerdeColors
import com.example.ui.theme.MissedCallRed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Outgoing optimistic chat bubble displayed immediately when media starts uploading
 * in the background. Features a WhatsApp-style circular progress ring with Cancel / Retry.
 */
@Composable
fun PendingUploadMessageBubble(
    upload: PendingMediaUpload,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val verde = LocalVerdeColors.current
    val isFailed = upload.status == MediaUploadStatus.FAILED
    val animatedProgress by animateFloatAsState(
        targetValue = upload.progress.coerceIn(0.04f, 1f),
        animationSpec = tween(durationMillis = 180),
        label = "uploadRingProgress",
    )
    val timeLabel = remember(upload.createdAtMs) {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(upload.createdAtMs))
    }
    val sizeLabel = remember(upload.sizeBytes) {
        if (upload.sizeBytes > 0L) MediaHelper.formatByteSize(upload.sizeBytes) else null
    }
    val bubbleShape = RoundedCornerShape(topStart = 14.dp, topEnd = 4.dp, bottomStart = 14.dp, bottomEnd = 14.dp)
    val bubbleBorder = if (verde.isDark) {
        BorderStroke(0.5.dp, Color.White.copy(alpha = 0.08f))
    } else {
        BorderStroke(0.5.dp, Color.Black.copy(alpha = 0.05f))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 2.dp),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Surface(
            color = verde.outgoingBubble,
            shape = bubbleShape,
            border = bubbleBorder,
            shadowElevation = 0.8.dp,
            modifier = Modifier
                .widthIn(min = 190.dp, max = 282.dp)
                .testTag("pending_upload_bubble_${upload.id}"),
        ) {
            Column(modifier = Modifier.padding(5.dp)) {
                when (upload.messageType) {
                    MessageType.IMAGE, MessageType.VIDEO -> {
                        val isVideo = upload.messageType == MessageType.VIDEO
                        var videoThumb by remember(upload.uri, isVideo) { mutableStateOf<Bitmap?>(null) }
                        if (isVideo) {
                            LaunchedEffect(upload.uri) {
                                videoThumb = MediaHelper.extractVideoThumbnailFromUri(context, upload.uri)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (verde.isDark) Color(0xFF0E181F) else Color(0xFFDDE3E7)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isVideo) {
                                if (videoThumb != null) {
                                    Image(
                                        bitmap = videoThumb!!.asImageBitmap(),
                                        contentDescription = "Uploading video",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                }
                            } else {
                                AsyncImage(
                                    model = upload.uri,
                                    contentDescription = "Uploading photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            // Dim scrim so the progress ring is crisp and readable
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = if (isFailed) 0.52f else 0.34f)),
                            )

                            // Centered WhatsApp-style circular progress ring with Cancel / Retry
                            if (isFailed) {
                                Surface(
                                    color = Color.Black.copy(alpha = 0.72f),
                                    shape = RoundedCornerShape(26.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(26.dp))
                                        .clickable(onClick = onRetry)
                                        .testTag("upload_retry_${upload.id}"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Refresh,
                                            contentDescription = "Retry upload",
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Text(
                                            text = "Retry",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.58f))
                                        .clickable(onClick = onCancel)
                                        .testTag("upload_cancel_${upload.id}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(
                                        progress = { animatedProgress },
                                        color = Color.White,
                                        trackColor = Color.White.copy(alpha = 0.28f),
                                        strokeWidth = 3.dp,
                                        strokeCap = StrokeCap.Round,
                                        modifier = Modifier.size(46.dp),
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Cancel upload",
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }

                            // Bottom-left info pill (HD badge / video icon / progress %)
                            Surface(
                                color = Color.Black.copy(alpha = 0.62f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    if (isVideo) {
                                        Icon(
                                            imageVector = Icons.Filled.Videocam,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp),
                                        )
                                    }
                                    if (upload.isHd) {
                                        Icon(
                                            imageVector = Icons.Filled.Hd,
                                            contentDescription = "HD",
                                            tint = Color.White,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                    val statusText = when {
                                        isFailed -> "Failed"
                                        sizeLabel != null -> "${(animatedProgress * 100).toInt()}% • $sizeLabel"
                                        else -> "${(animatedProgress * 100).toInt()}%"
                                    }
                                    Text(
                                        text = statusText,
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }

                            // Top-right discard button when failed
                            if (isFailed) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(48.dp)
                                        .clickable(onClick = onCancel),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.6f),
                                        shape = CircleShape,
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.Close,
                                                contentDescription = "Discard failed upload",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    MessageType.AUDIO, MessageType.DOCUMENT -> {
                        val isAudio = upload.messageType == MessageType.AUDIO
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(verde.quotedBg)
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(verde.accent.copy(alpha = 0.16f))
                                    .clickable(onClick = if (isFailed) onRetry else onCancel)
                                    .testTag(if (isFailed) "upload_retry_${upload.id}" else "upload_cancel_${upload.id}"),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isFailed) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = "Retry upload",
                                        tint = MissedCallRed,
                                        modifier = Modifier.size(22.dp),
                                    )
                                } else {
                                    CircularProgressIndicator(
                                        progress = { animatedProgress },
                                        color = verde.accent,
                                        trackColor = verde.accent.copy(alpha = 0.25f),
                                        strokeWidth = 2.5.dp,
                                        strokeCap = StrokeCap.Round,
                                        modifier = Modifier.size(38.dp),
                                    )
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Cancel upload",
                                        tint = verde.accent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = if (isAudio) Icons.Filled.AudioFile else Icons.Filled.Description,
                                        contentDescription = null,
                                        tint = verde.accent,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = upload.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = verde.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                val sub = when {
                                    isFailed -> "Upload failed • Tap to retry"
                                    sizeLabel != null -> "Uploading ${(animatedProgress * 100).toInt()}% • $sizeLabel"
                                    else -> "Uploading ${(animatedProgress * 100).toInt()}%..."
                                }
                                Text(
                                    text = sub,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isFailed) MissedCallRed else verde.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    else -> Unit
                }

                if (upload.caption.isNotBlank()) {
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = upload.caption,
                        style = MaterialTheme.typography.bodyLarge,
                        color = verde.textPrimary,
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }

                Spacer(Modifier.height(3.dp))
                Row(
                    modifier = Modifier
                        .align(Alignment.End)
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = verde.textSecondary,
                    )
                    Icon(
                        imageVector = if (isFailed) Icons.Filled.ErrorOutline else Icons.Filled.Schedule,
                        contentDescription = if (isFailed) "Failed" else "Sending",
                        tint = if (isFailed) MissedCallRed else verde.textSecondary,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}
