package com.example.ui.components

import android.net.Uri
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.ChatMessage
import com.example.data.MediaHelper
import com.example.data.MessageType
import com.example.ui.theme.LocalVerdeColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(UnstableApi::class)
@Composable
fun NativeMediaPlayerDialog(
    message: ChatMessage,
    onDismiss: () -> Unit,
    onNotice: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val verde = LocalVerdeColors.current
    val msgType = MessageType.fromRaw(message.messageType)

    var showHud by remember { mutableStateOf(true) }
    var isSavingToDevice by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            if (msgType == MessageType.IMAGE) {
                var zoomScale by remember(message.id) { mutableFloatStateOf(1f) }
                var panOffset by remember(message.id) { mutableStateOf(Offset.Zero) }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(message.id) {
                            detectTapGestures(
                                onTap = { showHud = !showHud },
                                onDoubleTap = {
                                    if (zoomScale > 1.1f) {
                                        zoomScale = 1f
                                        panOffset = Offset.Zero
                                    } else {
                                        zoomScale = 2.4f
                                    }
                                },
                            )
                        }
                        .pointerInput(message.id) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (zoomScale * zoom).coerceIn(1f, 4f)
                                zoomScale = nextScale
                                panOffset = if (nextScale > 1.05f) panOffset + pan else Offset.Zero
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    LocalOrBase64Image(
                        message = message,
                        contentDescription = "Full screen image",
                        contentScale = ContentScale.Fit,
                        maxDimPx = 2048,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = zoomScale
                                scaleY = zoomScale
                                translationX = panOffset.x
                                translationY = panOffset.y
                            },
                    )
                }
            } else {
                // Native Jetpack Media3 ExoPlayer for Video & Audio
                val localFile = remember(message.id, message.mediaData, message.mediaFileName, message.mediaMimeType) {
                    MediaHelper.findLocalMediaFile(context, message)
                        ?: MediaHelper.getOrCreateTempFileFromData(
                            context = context,
                            messageId = message.id,
                            type = msgType,
                            dataUrl = message.mediaData,
                            fileName = message.mediaFileName,
                            mimeType = message.mediaMimeType,
                        )
                }
                val exoPlayer = remember(localFile?.absolutePath) {
                    ExoPlayer.Builder(context).build().apply {
                        if (localFile != null) {
                            setMediaItem(MediaItem.fromUri(Uri.fromFile(localFile)))
                            prepare()
                            playWhenReady = true
                        }
                    }
                }

                var isPlaying by remember { mutableStateOf(true) }
                var playbackState by remember { mutableIntStateOf(Player.STATE_BUFFERING) }
                var currentPositionMs by remember { mutableLongStateOf(0L) }
                var durationMs by remember { mutableLongStateOf((message.mediaDurationSec ?: 1L) * 1000L) }
                var speed by remember { mutableFloatStateOf(1.0f) }
                var isMuted by remember { mutableStateOf(false) }
                var isScrubbing by remember { mutableStateOf(false) }

                val lifecycleOwner = LocalLifecycleOwner.current
                DisposableEffect(exoPlayer, lifecycleOwner) {
                    val listener = object : Player.Listener {
                        override fun onIsPlayingChanged(playing: Boolean) {
                            isPlaying = playing
                        }

                        override fun onPlaybackStateChanged(state: Int) {
                            playbackState = state
                            val dur = exoPlayer.duration
                            if (dur > 0L) durationMs = dur
                            if (state == Player.STATE_ENDED) {
                                isPlaying = false
                                showHud = true
                            }
                        }
                    }
                    exoPlayer.addListener(listener)
                    val lifecycleObs = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                            exoPlayer.pause()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(lifecycleObs)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(lifecycleObs)
                        exoPlayer.removeListener(listener)
                        exoPlayer.release()
                    }
                }

                LaunchedEffect(exoPlayer, isPlaying, playbackState, isScrubbing) {
                    while (true) {
                        if (!isScrubbing) {
                            currentPositionMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                            val dur = exoPlayer.duration
                            if (dur > 0L) durationMs = dur
                        }
                        delay(150L)
                    }
                }

                if (localFile == null) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Media file unavailable", color = Color.White)
                    }
                } else if (msgType == MessageType.VIDEO) {
                    AndroidView(
                        factory = { ctx ->
                            PlayerView(ctx).apply {
                                player = exoPlayer
                                useController = false
                                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                )
                            }
                        },
                        update = { view -> view.player = exoPlayer },
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(Unit) {
                                detectTapGestures(onTap = { showHud = !showHud })
                            }
                            .testTag("native_video_player_surface"),
                    )
                } else {
                    // Sleek Audio Visualizer Center Stage
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF0A141A), Color(0xFF10242B), Color(0xFF0A141A)),
                                ),
                            )
                            .clickable { showHud = !showHud },
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            Surface(
                                color = verde.accent.copy(alpha = 0.2f),
                                shape = CircleShape,
                                modifier = Modifier.size(120.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.GraphicEq,
                                        contentDescription = "Audio track",
                                        tint = verde.accent,
                                        modifier = Modifier.size(56.dp),
                                    )
                                }
                            }
                            Text(
                                text = message.text.ifBlank { "Voice Note" },
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "From ${message.senderName}",
                                color = Color.White.copy(alpha = 0.7f),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }

                if (playbackState == Player.STATE_BUFFERING && localFile != null) {
                    CircularProgressIndicator(
                        color = verde.accent,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                // Bottom Native Transport HUD for Video & Audio
                AnimatedVisibility(
                    visible = showHud && localFile != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.BottomCenter),
                ) {
                    Surface(
                        color = Color(0xCC0D171E),
                        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (message.text.isNotBlank() && msgType == MessageType.VIDEO) {
                                Text(
                                    text = message.text,
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            val safeDur = durationMs.coerceAtLeast(1L)
                            val sliderValue = (currentPositionMs.toFloat() / safeDur.toFloat()).coerceIn(0f, 1f)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = formatMillis(currentPositionMs),
                                    color = Color.White.copy(alpha = 0.85f),
                                    style = MaterialTheme.typography.labelSmall,
                                )
                                Slider(
                                    value = sliderValue,
                                    onValueChange = { frac ->
                                        isScrubbing = true
                                        currentPositionMs = (frac * safeDur).toLong()
                                    },
                                    onValueChangeFinished = {
                                        exoPlayer.seekTo(currentPositionMs)
                                        isScrubbing = false
                                    },
                                    colors = SliderDefaults.colors(
                                        thumbColor = verde.accent,
                                        activeTrackColor = verde.accent,
                                        inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 8.dp),
                                )
                                Text(
                                    text = formatMillis(safeDur),
                                    color = Color.White.copy(alpha = 0.85f),
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                // Speed Toggle Pill
                                Surface(
                                    color = Color.White.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            speed = when (speed) {
                                                1.0f -> 1.5f
                                                1.5f -> 2.0f
                                                else -> 1.0f
                                            }
                                            exoPlayer.playbackParameters = PlaybackParameters(speed)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        text = "${speed}x",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    IconButton(
                                        onClick = {
                                            val target = (exoPlayer.currentPosition - 10_000L).coerceAtLeast(0L)
                                            exoPlayer.seekTo(target)
                                        },
                                    ) {
                                        Icon(Icons.Filled.Replay10, contentDescription = "Rewind 10 seconds", tint = Color.White)
                                    }

                                    Surface(
                                        color = verde.accent,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .size(54.dp)
                                            .pressScale()
                                            .clip(CircleShape)
                                            .clickable {
                                                if (playbackState == Player.STATE_ENDED) {
                                                    exoPlayer.seekTo(0L)
                                                    exoPlayer.play()
                                                } else if (exoPlayer.isPlaying) {
                                                    exoPlayer.pause()
                                                } else {
                                                    exoPlayer.play()
                                                }
                                            }
                                            .testTag("native_player_play_pause"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                contentDescription = if (isPlaying) "Pause" else "Play",
                                                tint = Color.White,
                                                modifier = Modifier.size(30.dp),
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            val target = (exoPlayer.currentPosition + 10_000L).coerceAtMost(safeDur)
                                            exoPlayer.seekTo(target)
                                        },
                                    ) {
                                        Icon(Icons.Filled.Forward10, contentDescription = "Forward 10 seconds", tint = Color.White)
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        isMuted = !isMuted
                                        exoPlayer.volume = if (isMuted) 0f else 1f
                                    },
                                ) {
                                    Icon(
                                        imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = if (isMuted) "Unmute" else "Mute",
                                        tint = Color.White,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Shared Top Action Bar (Sender + Close + Save to Gallery/Device)
            AnimatedVisibility(
                visible = showHud,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Filled.Close, contentDescription = "Close player", tint = Color.White)
                        }
                        Spacer(Modifier.width(4.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = message.senderName.ifBlank { "Media" },
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = TimestampFormatter.formatMessageTime(message.createdAt),
                                color = Color.White.copy(alpha = 0.7f),
                                style = MaterialTheme.typography.labelSmall,
                            )
                        }
                        IconButton(
                            enabled = !isSavingToDevice,
                            onClick = {
                                scope.launch {
                                    isSavingToDevice = true
                                    val result = MediaHelper.saveMediaToDeviceGallery(context, message)
                                    isSavingToDevice = false
                                    result.onSuccess { onNotice(it) }
                                        .onFailure { onNotice(it.localizedMessage ?: "Failed to save media") }
                                }
                            },
                            modifier = Modifier.testTag("native_player_save_button"),
                        ) {
                            if (isSavingToDevice) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp),
                                )
                            } else {
                                Icon(Icons.Filled.SaveAlt, contentDescription = "Save to device", tint = Color.White)
                            }
                        }
                    }
                }
            }

            if (msgType == MessageType.IMAGE && message.text.isNotBlank() && showHud) {
                Surface(
                    color = Color.Black.copy(alpha = 0.6f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                ) {
                    Text(
                        text = message.text,
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                    )
                }
            }
        }
    }
}

private fun formatMillis(ms: Long): String {
    val totalSecs = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSecs / 60L
    val secs = totalSecs % 60L
    return "$mins:${secs.toString().padStart(2, '0')}"
}
