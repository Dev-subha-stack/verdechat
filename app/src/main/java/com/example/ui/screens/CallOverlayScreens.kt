package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Outline
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.AudioCallFormatters
import com.example.data.CallAudioCuePlayer
import com.example.data.CallDirection
import com.example.data.CallSession
import com.example.data.CallStatus
import com.example.data.CallType
import com.example.data.WebRtcCallManager
import com.example.ui.MessagingViewModel
import com.example.ui.components.UserAvatar
import com.example.ui.components.pressScale
import com.example.ui.theme.EmeraldPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.launch
import org.webrtc.IceCandidate
import org.webrtc.PeerConnection
import org.webrtc.SurfaceViewRenderer
import kotlin.math.roundToInt

private val WaCallBgTop = Color(0xFF0B1014)
private val WaCallBgMid = Color(0xFF0E1418)
private val WaCallBgBottom = Color(0xFF080C0F)
private val WaDockSurface = Color(0xFF1D2429)
private val WaControlIdle = Color(0xFF293238)
private val WaAccentGreen = Color(0xFF21C063)
private val WaAnswerGreen = Color(0xFF21C063)
private val WaEndRed = Color(0xFFEA0038)
private val WaMutedText = Color(0xB8FFFFFF)
private val WaSubtleText = Color(0x8FFFFFFF)

private fun formatCallTimer(seconds: Long): String = AudioCallFormatters.formatCallTimer(seconds)

/**
 * Subtle WhatsApp-inspired dark doodle backdrop drawn with Canvas so voice calls
 * and connecting video calls have depth without flat solid gray/black emptiness.
 */
@Composable
private fun WhatsAppCallBackdrop(modifier: Modifier = Modifier) {
    Spacer(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val bgBrush = Brush.verticalGradient(
                    colors = listOf(WaCallBgTop, WaCallBgMid, WaCallBgBottom)
                )
                val glowCenter = Offset(size.width * 0.5f, size.height * 0.42f)
                val glowRadius = size.minDimension * 0.72f
                val glowBrush = Brush.radialGradient(
                    colors = listOf(
                        WaAccentGreen.copy(alpha = 0.11f),
                        Color.Transparent,
                    ),
                    center = glowCenter,
                    radius = glowRadius,
                )
                val step = 88.dp.toPx()
                val strokeColor = Color.White.copy(alpha = 0.032f)
                val strokeWidth = 1.4.dp.toPx()
                val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                val cols = (size.width / step).toInt() + 2
                val rows = (size.height / step).toInt() + 2
                val bubbleW = 22.dp.toPx()
                val bubbleH = 15.dp.toPx()
                val bubbleR = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                val halfBubbleW = 11.dp.toPx()
                val halfBubbleH = 8.dp.toPx()
                val dotR = 7.dp.toPx()
                val barH = 12.dp.toPx()
                val barOffset = 6.dp.toPx()
                val arm = 4.5.dp.toPx()
                val barStroke = 1.5.dp.toPx()
                val boxSize = Size(bubbleW, bubbleH)
                onDrawBehind {
                    drawRect(brush = bgBrush)
                    drawCircle(brush = glowBrush, center = glowCenter, radius = glowRadius)
                    for (r in 0..rows) {
                        val offsetX = if (r % 2 == 0) 0f else step * 0.5f
                        for (c in 0..cols) {
                            val cx = c * step + offsetX - step * 0.25f
                            val cy = r * step - step * 0.25f
                            when ((r * 3 + c) % 4) {
                                0 -> drawRoundRect(
                                    color = strokeColor,
                                    topLeft = Offset(cx - halfBubbleW, cy - halfBubbleH),
                                    size = boxSize,
                                    cornerRadius = bubbleR,
                                    style = stroke,
                                )
                                1 -> drawCircle(
                                    color = strokeColor,
                                    radius = dotR,
                                    center = Offset(cx, cy),
                                    style = stroke,
                                )
                                2 -> {
                                    drawLine(strokeColor, Offset(cx - barOffset, cy - barH * 0.35f), Offset(cx - barOffset, cy + barH * 0.35f), barStroke, StrokeCap.Round)
                                    drawLine(strokeColor, Offset(cx, cy - barH * 0.6f), Offset(cx, cy + barH * 0.6f), barStroke, StrokeCap.Round)
                                    drawLine(strokeColor, Offset(cx + barOffset, cy - barH * 0.3f), Offset(cx + barOffset, cy + barH * 0.3f), barStroke, StrokeCap.Round)
                                }
                                else -> {
                                    drawLine(strokeColor, Offset(cx - arm, cy), Offset(cx + arm, cy), strokeWidth, StrokeCap.Round)
                                    drawLine(strokeColor, Offset(cx, cy - arm), Offset(cx, cy + arm), strokeWidth, StrokeCap.Round)
                                }
                            }
                        }
                    }
                }
            },
    )
}

@Composable
private fun WhatsAppCallHeader(
    title: String,
    subtitle: String,
    isConnected: Boolean,
    showEncryptionRow: Boolean = true,
    centered: Boolean = true,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        modifier = modifier,
    ) {
        if (showEncryptionRow) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = WaSubtleText,
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = "End-to-end encrypted",
                    color = WaSubtleText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.1.sp,
                )
            }
            Spacer(Modifier.height(10.dp))
        }
        Text(
            text = title,
            color = Color.White,
            fontSize = if (centered) 26.sp else 20.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = (-0.3).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        )
        Spacer(Modifier.height(4.dp))
        AnimatedContent(
            targetState = subtitle,
            transitionSpec = {
                val isTimerTick = isConnected && targetState.contains(':') && initialState.contains(':')
                if (isTimerTick) {
                    fadeIn(tween(120)) togetherWith fadeOut(tween(90))
                } else {
                    (fadeIn(tween(220)) + slideInVertically { it / 3 }) togetherWith
                        (fadeOut(tween(160)) + slideOutVertically { -it / 3 })
                }
            },
            label = "callStatusSubtitle",
        ) { currentText ->
            Text(
                text = currentText,
                color = if (isConnected) Color(0xF0FFFFFF) else WaMutedText,
                fontSize = if (centered) 15.sp else 13.sp,
                fontWeight = if (isConnected) FontWeight.Medium else FontWeight.Normal,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFeatureSettings = "tnum",
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LiveVoiceEqualizer(
    active: Boolean,
    muted: Boolean,
    modifier: Modifier = Modifier,
) {
    val barCount = 5
    val barTargets = if (active && !muted) {
        val infinite = rememberInfiniteTransition(label = "voiceCallEq")
        listOf(
            infinite.animateFloat(
                initialValue = 0.28f,
                targetValue = 0.92f,
                animationSpec = infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "eq0",
            ).value,
            infinite.animateFloat(
                initialValue = 0.55f,
                targetValue = 1.0f,
                animationSpec = infiniteRepeatable(tween(540, delayMillis = 80, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "eq1",
            ).value,
            infinite.animateFloat(
                initialValue = 0.36f,
                targetValue = 0.88f,
                animationSpec = infiniteRepeatable(tween(380, delayMillis = 160, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "eq2",
            ).value,
            infinite.animateFloat(
                initialValue = 0.62f,
                targetValue = 0.96f,
                animationSpec = infiniteRepeatable(tween(510, delayMillis = 40, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "eq3",
            ).value,
            infinite.animateFloat(
                initialValue = 0.24f,
                targetValue = 0.78f,
                animationSpec = infiniteRepeatable(tween(460, delayMillis = 120, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "eq4",
            ).value,
        )
    } else {
        List(barCount) { 0.18f }
    }
    val barColor by animateColorAsState(
        targetValue = if (muted) Color.White.copy(alpha = 0.32f) else WaAccentGreen,
        animationSpec = tween(220),
        label = "eqColor",
    )
    Row(
        modifier = modifier.height(22.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        barTargets.forEachIndexed { idx, level ->
            val h by animateDpAsState(
                targetValue = (4f + level * 18f).dp,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
                label = "eqBar$idx",
            )
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(h)
                    .clip(RoundedCornerShape(2.dp))
                    .background(barColor),
            )
        }
    }
}

@Composable
private fun WhatsAppPulsingAvatar(
    name: String,
    photoUrl: String?,
    animateRings: Boolean,
    avatarSize: androidx.compose.ui.unit.Dp = 176.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(avatarSize + 108.dp),
    ) {
        if (animateRings) {
            val infinite = rememberInfiniteTransition(label = "waCallRipples")
            val wave1 by infinite.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(2400, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "wave1",
            )
            val wave2 by infinite.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(2400, delayMillis = 800, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "wave2",
            )
            val wave3 by infinite.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(2400, delayMillis = 1600, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
                label = "wave3",
            )
            listOf(wave1, wave2, wave3).forEach { progress ->
                val ringScale = 1f + progress * 0.62f
                val ringAlpha = (1f - progress) * 0.28f
                Box(
                    modifier = Modifier
                        .size(avatarSize)
                        .graphicsLayer {
                            scaleX = ringScale
                            scaleY = ringScale
                            alpha = ringAlpha
                        }
                        .clip(CircleShape)
                        .border(1.5.dp, WaAccentGreen.copy(alpha = 0.85f), CircleShape)
                        .background(WaAccentGreen.copy(alpha = 0.22f)),
                )
            }
        } else {
            // Soft calm emerald halo during active connected voice call
            Box(
                modifier = Modifier
                    .size(avatarSize + 36.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(WaAccentGreen.copy(alpha = 0.16f), Color.Transparent),
                        )
                    ),
            )
            Box(
                modifier = Modifier
                    .size(avatarSize + 18.dp)
                    .clip(CircleShape)
                    .border(1.dp, WaAccentGreen.copy(alpha = 0.28f), CircleShape),
            )
        }
        Box(
            modifier = Modifier
                .size(avatarSize)
                .clip(CircleShape)
                .border(2.dp, if (animateRings) Color.White.copy(alpha = 0.22f) else WaAccentGreen.copy(alpha = 0.45f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            UserAvatar(
                name = name,
                photoUrl = photoUrl,
                size = avatarSize,
            )
        }
    }
}

@Composable
private fun WhatsAppCallActionButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    enabled: Boolean = true,
    label: String? = null,
    isEndCall: Boolean = false,
    onClick: () -> Unit,
    testTag: String? = null,
) {
    val bgColor by animateColorAsState(
        targetValue = when {
            isEndCall -> WaEndRed
            !enabled -> Color.White.copy(alpha = 0.06f)
            active -> Color.White
            else -> WaControlIdle
        },
        animationSpec = tween(160),
        label = "waCallBtnBg",
    )
    val tintColor by animateColorAsState(
        targetValue = when {
            isEndCall -> Color.White
            !enabled -> Color.White.copy(alpha = 0.35f)
            active -> Color(0xFF0B1014)
            else -> Color.White
        },
        animationSpec = tween(160),
        label = "waCallBtnTint",
    )
    val btnSize = if (isEndCall) 58.dp else 54.dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 2.dp),
    ) {
        Surface(
            color = bgColor,
            shape = CircleShape,
            modifier = Modifier
                .size(btnSize)
                .pressScale()
                .clip(CircleShape)
                .clickable(enabled = enabled, onClick = onClick)
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = tintColor,
                    modifier = Modifier.size(if (isEndCall) 27.dp else 24.dp),
                )
            }
        }
        if (label != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                color = if (enabled) Color.White.copy(alpha = 0.82f) else Color.White.copy(alpha = 0.4f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun IncomingCallDialog(
    session: CallSession,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val isVideo = CallType.fromRaw(session.callType) == CallType.VIDEO

    DisposableEffect(session.id) {
        CallAudioCuePlayer.startIncomingRingtone(context, session.id)
        onDispose {
            CallAudioCuePlayer.stopForSession(session.id)
        }
    }

    val motion = rememberInfiniteTransition(label = "incomingBounce")
    val answerBouncePx by motion.animateFloat(
        initialValue = 0f,
        targetValue = -10f,
        animationSpec = infiniteRepeatable(
            animation = tween(680, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "answerBounce",
    )
    val chevronAlpha by motion.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "chevronAlpha",
    )

    var dragOffsetY by remember(session.id) { mutableFloatStateOf(0f) }
    val acceptThresholdPx = with(density) { 86.dp.toPx() }

    Dialog(
        onDismissRequest = onDecline,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            WhatsAppCallBackdrop()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Spacer(Modifier.height(22.dp))

                WhatsAppCallHeader(
                    title = session.callerName,
                    subtitle = if (isVideo) "VerdeChat video call" else "VerdeChat voice call",
                    isConnected = false,
                    showEncryptionRow = true,
                    centered = true,
                )

                Spacer(Modifier.weight(1f))

                WhatsAppPulsingAvatar(
                    name = session.callerName,
                    photoUrl = session.callerPhotoUrl,
                    animateRings = true,
                    avatarSize = 180.dp,
                )

                Spacer(Modifier.weight(1.15f))

                // Bottom WhatsApp Answer / Decline Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 360.dp)
                        .padding(bottom = 36.dp, start = 12.dp, end = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    // Decline
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(bottom = 2.dp),
                    ) {
                        Surface(
                            color = WaEndRed,
                            shape = CircleShape,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .size(68.dp)
                                .pressScale()
                                .clip(CircleShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    CallAudioCuePlayer.stopForSession(session.id)
                                    onDecline()
                                }
                                .testTag("decline_incoming_call"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.CallEnd,
                                    contentDescription = "Decline call",
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Decline",
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }

                    // Answer (supports both tap and swipe-up with spring return feedback)
                    val animatedDragY by animateFloatAsState(
                        targetValue = dragOffsetY,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                        label = "answerDragSpring",
                    )
                    val swipeProgress = (-animatedDragY / acceptThresholdPx).coerceIn(0f, 1f)
                    val readyToAnswer = dragOffsetY <= -acceptThresholdPx
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.pointerInput(session.id) {
                            detectVerticalDragGestures(
                                onDragEnd = {
                                    if (dragOffsetY <= -acceptThresholdPx) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        CallAudioCuePlayer.stopForSession(session.id)
                                        onAccept()
                                    }
                                    dragOffsetY = 0f
                                },
                                onDragCancel = { dragOffsetY = 0f },
                                onVerticalDrag = { _, dragAmount ->
                                    dragOffsetY = (dragOffsetY + dragAmount).coerceIn(-acceptThresholdPx * 1.4f, 0f)
                                },
                            )
                        },
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .alpha(if (readyToAnswer) 1f else chevronAlpha)
                                .offset { IntOffset(0, (answerBouncePx * 0.45f).roundToInt()) },
                        ) {
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowUp,
                                contentDescription = null,
                                tint = if (readyToAnswer) WaAccentGreen else Color.White.copy(alpha = 0.72f),
                                modifier = Modifier.size(22.dp),
                            )
                            AnimatedContent(
                                targetState = readyToAnswer,
                                transitionSpec = { fadeIn(tween(120)) togetherWith fadeOut(tween(100)) },
                                label = "swipeHintLabel",
                            ) { armed ->
                                Text(
                                    text = if (armed) "Release to answer" else "Swipe up or tap",
                                    color = if (armed) WaAccentGreen else Color.White.copy(alpha = 0.56f),
                                    fontSize = 11.sp,
                                    fontWeight = if (armed) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Box(contentAlignment = Alignment.Center) {
                            Box(
                                modifier = Modifier
                                    .offset {
                                        val y = if (dragOffsetY < 0f) animatedDragY else answerBouncePx
                                        IntOffset(0, y.roundToInt())
                                    }
                                    .size(68.dp)
                                    .graphicsLayer {
                                        val s = 1f + swipeProgress * 0.42f
                                        scaleX = s
                                        scaleY = s
                                        alpha = swipeProgress * 0.45f
                                    }
                                    .clip(CircleShape)
                                    .background(WaAnswerGreen),
                            )
                            Surface(
                                color = WaAnswerGreen,
                                shape = CircleShape,
                                shadowElevation = (8f + swipeProgress * 8f).dp,
                                modifier = Modifier
                                    .offset {
                                        val y = if (dragOffsetY < 0f) animatedDragY else answerBouncePx
                                        IntOffset(0, y.roundToInt())
                                    }
                                    .size(68.dp)
                                    .scale(1f + swipeProgress * 0.08f)
                                    .pressScale()
                                    .clip(CircleShape)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        CallAudioCuePlayer.stopForSession(session.id)
                                        onAccept()
                                    }
                                    .testTag("accept_incoming_call"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isVideo) Icons.Filled.Videocam else Icons.Filled.Call,
                                        contentDescription = "Answer call",
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Answer",
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CallOverlayDialog(
    session: ActiveCallSession,
    currentUserId: String,
    vm: MessagingViewModel,
    onEndCall: (CallDirection, Long) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val isVideoCall = session.callType == CallType.VIDEO
    val requiredPermissions = remember(isVideoCall) {
        if (isVideoCall) {
            arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
        } else {
            arrayOf(Manifest.permission.RECORD_AUDIO)
        }
    }

    var permissionsGranted by remember(session.sessionId) {
        mutableStateOf(
            requiredPermissions.all {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }
        )
    }

    var elapsedSeconds by remember(session.sessionId) { mutableLongStateOf(0L) }
    var muted by remember(session.sessionId) { mutableStateOf(false) }
    var speaker by remember(session.sessionId) { mutableStateOf(isVideoCall) }
    var videoEnabled by remember(session.sessionId) { mutableStateOf(isVideoCall) }
    var remoteVideoAvailable by remember(session.sessionId) { mutableStateOf(false) }
    var controlsVisible by remember(session.sessionId) { mutableStateOf(true) }
    var callStatusLabel by remember(session.sessionId) {
        mutableStateOf(if (session.isCaller) "Calling" else "Connecting…")
    }
    var callConnected by remember(session.sessionId) { mutableStateOf(false) }
    var signalingConnected by remember(session.sessionId) { mutableStateOf(false) }
    var sessionReady by remember(session.sessionId) { mutableStateOf(!session.isCaller) }
    var callError by remember(session.sessionId) { mutableStateOf<String?>(null) }
    var cameraWarning by remember(session.sessionId) { mutableStateOf<String?>(null) }
    var finished by remember(session.sessionId) { mutableStateOf(false) }
    val pendingLocalCandidates = remember(session.sessionId) { mutableListOf<IceCandidate>() }
    val latestSessionReady by rememberUpdatedState(sessionReady)
    val latestFinished by rememberUpdatedState(finished)
    val latestOnEndCall by rememberUpdatedState(onEndCall)

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val allGranted = requiredPermissions.all { result[it] == true }
        permissionsGranted = allGranted
        if (!allGranted) {
            callError = if (isVideoCall) {
                "Microphone and camera permissions are required for video calls."
            } else {
                "Microphone permission is required for voice calls."
            }
        }
    }

    LaunchedEffect(session.sessionId) {
        if (!permissionsGranted) {
            permissionLauncher.launch(requiredPermissions)
        }
    }

    val rtcManager = remember(session.sessionId, permissionsGranted) {
        if (!permissionsGranted) {
            null
        } else {
            WebRtcCallManager(
                context = context,
                isVideoCall = isVideoCall,
                onLocalIceCandidate = { cand ->
                    if (latestFinished) return@WebRtcCallManager
                    if (latestSessionReady) {
                        scope.launch {
                            vm.sendIceCandidate(
                                sessionId = session.sessionId,
                                memberUids = listOf(currentUserId, session.peerUid),
                                sdpMid = cand.sdpMid ?: "0",
                                sdpMLineIndex = cand.sdpMLineIndex,
                                candidate = cand.sdp,
                            )
                        }
                    } else {
                        synchronized(pendingLocalCandidates) {
                            pendingLocalCandidates.add(cand)
                        }
                    }
                },
                onIceStateChanged = { iceState ->
                    when (iceState) {
                        PeerConnection.IceConnectionState.CONNECTED,
                        PeerConnection.IceConnectionState.COMPLETED -> {
                            callConnected = true
                            callStatusLabel = "Connected"
                        }
                        PeerConnection.IceConnectionState.DISCONNECTED,
                        PeerConnection.IceConnectionState.FAILED -> {
                            if (callConnected) callStatusLabel = "Reconnecting…"
                        }
                        else -> {}
                    }
                },
                onRemoteVideoChanged = { hasVideo ->
                    remoteVideoAvailable = hasVideo
                },
                onCallError = { msg ->
                    callError = msg
                },
                onCameraWarning = { msg ->
                    cameraWarning = msg
                },
            )
        }
    }

    val terminateCall: (CallStatus, CallDirection) -> Unit = { targetStatus, dir ->
        if (!finished) {
            finished = true
            val finalDuration = elapsedSeconds
            if (sessionReady) {
                scope.launch {
                    vm.updateCallSessionStatus(session.sessionId, targetStatus)
                }
            }
            rtcManager?.release()
            latestOnEndCall(dir, finalDuration)
        }
    }

    DisposableEffect(session.sessionId, rtcManager) {
        onDispose {
            CallAudioCuePlayer.stopForSession(session.sessionId)
            rtcManager?.release()
        }
    }

    LaunchedEffect(
        session.sessionId,
        session.isCaller,
        permissionsGranted,
        signalingConnected,
        callConnected,
        callError,
        finished,
    ) {
        val shouldPlayRingback = session.isCaller &&
            permissionsGranted &&
            !signalingConnected &&
            !callConnected &&
            callError == null &&
            !finished
        if (shouldPlayRingback) {
            CallAudioCuePlayer.startOutgoingRingback(session.sessionId)
        } else {
            CallAudioCuePlayer.stopForSession(session.sessionId)
        }
    }

    LaunchedEffect(rtcManager, callConnected) {
        val rtc = rtcManager ?: return@LaunchedEffect
        if (callConnected) {
            rtc.ensureAudioActive(speaker)
        } else {
            rtc.setSpeakerphone(speaker)
            rtc.setMuted(muted)
        }
    }

    // Signaling setup (offer / answer + flush buffered candidates)
    LaunchedEffect(session.sessionId, rtcManager) {
        val rtc = rtcManager ?: return@LaunchedEffect
        if (session.isCaller) {
            val offerRes = rtc.createOfferSdp()
            if (offerRes.isFailure) {
                callError = offerRes.exceptionOrNull()?.localizedMessage ?: "Failed to initiate call"
                return@LaunchedEffect
            }
            val offerSdp = offerRes.getOrThrow()
            callStatusLabel = "Calling"
            val createRes = vm.createCallSession(
                sessionId = session.sessionId,
                calleeUid = session.peerUid,
                calleeName = session.peerName,
                calleePhotoUrl = session.peerPhotoUrl,
                callType = session.callType,
                offerSdp = offerSdp,
            )
            if (createRes.isFailure) {
                callError = createRes.exceptionOrNull()?.localizedMessage ?: "Unable to reach recipient"
                return@LaunchedEffect
            }
            sessionReady = true
            callStatusLabel = "Ringing"
            val buffered = synchronized(pendingLocalCandidates) {
                pendingLocalCandidates.toList().also { pendingLocalCandidates.clear() }
            }
            buffered.forEach { cand ->
                launch {
                    vm.sendIceCandidate(
                        sessionId = session.sessionId,
                        memberUids = listOf(currentUserId, session.peerUid),
                        sdpMid = cand.sdpMid ?: "0",
                        sdpMLineIndex = cand.sdpMLineIndex,
                        candidate = cand.sdp,
                    )
                }
            }
        } else {
            val offerSdp = session.offerSdp?.takeIf { it.isNotBlank() }
                ?: run {
                    callStatusLabel = "Connecting…"
                    vm.observeCallSession(session.sessionId)
                        .retryWhen { cause, attempt ->
                            if (latestFinished || attempt >= 4) false
                            else {
                                Log.w("CallOverlay", "Retrying offer fetch after error: ${cause.message}")
                                delay(400L * (attempt + 1))
                                true
                            }
                        }
                        .catch { emit(null) }
                        .firstOrNull { !it?.offerSdp.isNullOrBlank() }
                        ?.offerSdp
                }
            if (offerSdp.isNullOrBlank()) {
                callError = "Call offer unavailable"
                return@LaunchedEffect
            }
            val ansRes = rtc.acceptOfferAndCreateAnswer(offerSdp)
            if (ansRes.isFailure) {
                callError = ansRes.exceptionOrNull()?.localizedMessage ?: "Could not answer call"
                return@LaunchedEffect
            }
            val answerSdp = ansRes.getOrThrow()
            vm.answerCallSession(session.sessionId, answerSdp)
                .onSuccess {
                    signalingConnected = true
                    if (!callConnected) callStatusLabel = "Connecting…"
                }
                .onFailure {
                    callError = it.localizedMessage ?: "Failed to connect call"
                }
        }
    }

    // Observe Firestore call_session status & answer SDP
    LaunchedEffect(session.sessionId, rtcManager, sessionReady) {
        val rtc = rtcManager ?: return@LaunchedEffect
        if (!sessionReady) return@LaunchedEffect
        var appliedAnswer = false
        vm.observeCallSession(session.sessionId)
            .retryWhen { cause, attempt ->
                if (latestFinished || attempt >= 5) false
                else {
                    Log.w("CallOverlay", "Retrying call session listener (attempt ${attempt + 1}): ${cause.message}")
                    delay(500L * (attempt + 1))
                    true
                }
            }
            .catch { cause ->
                Log.w("CallOverlay", "Call session listener failed", cause)
                if (!latestFinished && callError == null) {
                    callError = cause.localizedMessage ?: "Unable to sync call status"
                }
            }
            .collect { doc ->
                val remote = doc ?: return@collect
                if (!appliedAnswer && session.isCaller && !remote.answerSdp.isNullOrBlank()) {
                    appliedAnswer = true
                    signalingConnected = true
                    if (!callConnected) callStatusLabel = "Connecting…"
                    val answerRes = rtc.applyRemoteAnswer(remote.answerSdp)
                    if (answerRes.isFailure) {
                        callError = answerRes.exceptionOrNull()?.localizedMessage ?: "Audio handshake failed"
                    }
                }
                when (CallStatus.fromRaw(remote.status)) {
                    CallStatus.CONNECTED -> {
                        signalingConnected = true
                        if (!callConnected) callStatusLabel = "Connecting…"
                    }
                    CallStatus.DECLINED -> {
                        callStatusLabel = "Call declined"
                        delay(900L)
                        terminateCall(
                            CallStatus.DECLINED,
                            if (session.isCaller) CallDirection.OUTGOING else CallDirection.MISSED,
                        )
                    }
                    CallStatus.MISSED -> {
                        callStatusLabel = "No answer"
                        delay(900L)
                        terminateCall(
                            CallStatus.MISSED,
                            if (session.isCaller) CallDirection.OUTGOING else CallDirection.MISSED,
                        )
                    }
                    CallStatus.ENDED -> {
                        callStatusLabel = "Call ended"
                        delay(600L)
                        terminateCall(
                            CallStatus.ENDED,
                            if (session.isCaller) CallDirection.OUTGOING else CallDirection.INCOMING,
                        )
                    }
                    CallStatus.RINGING -> Unit
                }
            }
    }

    // Observe peer ICE candidates
    LaunchedEffect(session.sessionId, rtcManager, sessionReady) {
        val rtc = rtcManager ?: return@LaunchedEffect
        if (!sessionReady) return@LaunchedEffect
        val seenCandidateIds = mutableSetOf<String>()
        vm.observeCallCandidates(session.sessionId)
            .retryWhen { cause, attempt ->
                if (latestFinished || attempt >= 5) false
                else {
                    Log.w("CallOverlay", "Retrying ICE candidates listener (attempt ${attempt + 1}): ${cause.message}")
                    delay(500L * (attempt + 1))
                    true
                }
            }
            .catch { cause ->
                Log.w("CallOverlay", "ICE candidate listener failed", cause)
            }
            .collect { records ->
                records.forEach { rec ->
                    if (rec.senderId != currentUserId && seenCandidateIds.add(rec.id)) {
                        rtc.addRemoteIceCandidate(
                            IceCandidate(rec.sdpMid, rec.sdpMLineIndex, rec.candidate)
                        )
                    }
                }
            }
    }

    // Unanswered ring timeout (45s)
    LaunchedEffect(session.sessionId, callConnected, signalingConnected, permissionsGranted) {
        if (session.isCaller && permissionsGranted && !callConnected && !signalingConnected) {
            delay(45_000L)
            if (!callConnected && !signalingConnected && !finished) {
                callStatusLabel = "No answer"
                terminateCall(CallStatus.MISSED, CallDirection.OUTGOING)
            }
        }
    }

    // Media handshake timeout after accept (ICE restart once)
    LaunchedEffect(session.sessionId, signalingConnected, callConnected, rtcManager) {
        val rtc = rtcManager ?: return@LaunchedEffect
        if (signalingConnected && !callConnected) {
            delay(10_000L)
            if (!callConnected && !finished && session.isCaller) {
                rtc.tryRestartIceOnce()
                callStatusLabel = "Still connecting…"
            }
            delay(15_000L)
            if (!callConnected && !finished && callError == null) {
                callStatusLabel = "Connecting (network relay needed)"
            }
        }
    }

    // Call duration timer
    LaunchedEffect(session.sessionId, callConnected) {
        if (callConnected) {
            while (!finished) {
                delay(1000L)
                elapsedSeconds += 1L
            }
        }
    }

    // Reset controls visibility if remote video stops
    LaunchedEffect(remoteVideoAvailable) {
        if (!remoteVideoAvailable) controlsVisible = true
    }

    // Draggable PiP corner state (snaps to 4 corners like WhatsApp)
    var pipOnLeft by remember(session.sessionId) { mutableStateOf(false) }
    var pipOnBottom by remember(session.sessionId) { mutableStateOf(false) }
    var pipDragX by remember(session.sessionId) { mutableFloatStateOf(0f) }
    var pipDragY by remember(session.sessionId) { mutableFloatStateOf(0f) }
    var pipDragging by remember(session.sessionId) { mutableStateOf(false) }

    Dialog(
        onDismissRequest = {
            val endDir = when {
                !callConnected && session.isCaller -> CallDirection.OUTGOING
                !callConnected -> CallDirection.MISSED
                session.isCaller -> CallDirection.OUTGOING
                else -> CallDirection.INCOMING
            }
            val endStatus = if (callConnected) CallStatus.ENDED else CallStatus.MISSED
            terminateCall(endStatus, endDir)
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        val isGroupCall = session.groupParticipants.size > 1
        val showRemoteVideo = isVideoCall && !isGroupCall && remoteVideoAvailable
        val activeSpeakerIndex = ((elapsedSeconds / 3L) % session.groupParticipants.size.coerceAtLeast(1)).toInt()
        val subtitleText = if (callConnected) formatCallTimer(elapsedSeconds) else callStatusLabel

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val density = LocalDensity.current
            val screenW = maxWidth
            val screenH = maxHeight

            // Layer 1: Full-bleed remote video surface (mounted immediately on 1:1 video calls)
            if (isVideoCall && !isGroupCall && rtcManager != null) {
                AndroidView(
                    factory = { ctx ->
                        SurfaceViewRenderer(ctx).apply {
                            id = R.id.webrtc_remote_video
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT,
                            )
                            rtcManager.initRemoteRenderer(this)
                        }
                    },
                    onRelease = { renderer ->
                        rtcManager.releaseRemoteRenderer(renderer)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Layer 2: WhatsApp dark doodle backdrop until remote video renders (or for voice/group)
            if (!showRemoteVideo) {
                WhatsAppCallBackdrop()
            } else {
                // Tap video background to toggle overlay controls like WhatsApp
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            controlsVisible = !controlsVisible
                        },
                )
                // Top and bottom scrim gradients for sharp legibility over bright video
                AnimatedVisibility(
                    visible = controlsVisible,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(180)),
                    modifier = Modifier.align(Alignment.TopCenter),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Black.copy(alpha = 0.62f), Color.Transparent)
                                )
                            ),
                    )
                }
                AnimatedVisibility(
                    visible = controlsVisible,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(180)),
                    modifier = Modifier.align(Alignment.BottomCenter),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(168.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f))
                                )
                            ),
                    )
                }
            }

            // Layer 3: Group Call Layout / Voice & Connecting Video Layout / Active Video Header
            if (isGroupCall) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(top = 18.dp, bottom = 120.dp, start = 16.dp, end = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    WhatsAppCallHeader(
                        title = session.peerName,
                        subtitle = "$subtitleText • ${session.groupParticipants.size} participants",
                        isConnected = callConnected,
                        showEncryptionRow = true,
                        centered = true,
                    )
                    Spacer(Modifier.height(18.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        itemsIndexed(session.groupParticipants, key = { _, p -> p.userId }) { idx, participant ->
                            val isSpeaking = callConnected && idx == activeSpeakerIndex
                            val speakerBorderColor by animateColorAsState(
                                targetValue = if (isSpeaking) WaAnswerGreen else Color.White.copy(alpha = 0.08f),
                                animationSpec = tween(220),
                                label = "groupSpeakerBorder",
                            )
                            val speakerCardBg by animateColorAsState(
                                targetValue = if (isSpeaking) Color(0xFF192B24) else WaDockSurface.copy(alpha = 0.92f),
                                animationSpec = tween(220),
                                label = "groupSpeakerBg",
                            )
                            Surface(
                                color = speakerCardBg,
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(
                                    width = if (isSpeaking) 2.dp else 0.75.dp,
                                    color = speakerBorderColor,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(172.dp),
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        UserAvatar(
                                            name = participant.displayName,
                                            photoUrl = participant.photoUrl,
                                            size = 76.dp,
                                        )
                                        Spacer(Modifier.height(12.dp))
                                        Text(
                                            text = participant.displayName,
                                            color = Color.White,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSpeaking) FontWeight.SemiBold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = isSpeaking,
                                        enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(tween(140)),
                                        exit = scaleOut(tween(120)) + fadeOut(tween(120)),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(10.dp),
                                    ) {
                                        Surface(
                                            color = WaAnswerGreen,
                                            shape = CircleShape,
                                            modifier = Modifier.size(22.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.Mic,
                                                    contentDescription = "Speaking",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(13.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (!showRemoteVideo) {
                // Classic modern WhatsApp Voice Call (and connecting video call) layout:
                // E2EE + Name + Status/Timer at TOP, large circular avatar in CENTER, floating pill at BOTTOM.
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(Modifier.height(18.dp))

                    WhatsAppCallHeader(
                        title = session.peerName,
                        subtitle = subtitleText,
                        isConnected = callConnected,
                        showEncryptionRow = true,
                        centered = true,
                    )

                    Spacer(Modifier.weight(1f))

                    WhatsAppPulsingAvatar(
                        name = session.peerName,
                        photoUrl = session.peerPhotoUrl,
                        animateRings = !callConnected && permissionsGranted && callError == null,
                        avatarSize = if (isVideoCall) 156.dp else 188.dp,
                    )

                    AnimatedVisibility(
                        visible = callConnected && !isVideoCall,
                        enter = fadeIn(tween(240)) + scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)),
                        exit = fadeOut(tween(150)),
                    ) {
                        LiveVoiceEqualizer(
                            active = callConnected,
                            muted = muted,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }

                    AnimatedVisibility(
                        visible = muted,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(150)),
                    ) {
                        Surface(
                            color = Color.White.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.padding(top = 6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MicOff,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "You're muted",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }

                    if (!videoEnabled && isVideoCall) {
                        Surface(
                            color = Color.White.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.padding(top = 8.dp),
                        ) {
                            Text(
                                text = "Your camera is off",
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                    }

                    Spacer(Modifier.weight(1.2f))
                    Spacer(Modifier.height(104.dp))
                }
            } else {
                // Active 1:1 Video Call top header overlay (fades with tap)
                AnimatedVisibility(
                    visible = controlsVisible,
                    enter = fadeIn(tween(180)) + slideInVertically { -it / 2 },
                    exit = fadeOut(tween(160)) + slideOutVertically { -it / 2 },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(top = 12.dp, start = 20.dp, end = 20.dp),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        WhatsAppCallHeader(
                            title = session.peerName,
                            subtitle = subtitleText,
                            isConnected = true,
                            showEncryptionRow = true,
                            centered = true,
                        )
                        if (muted) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                color = Color.Black.copy(alpha = 0.45f),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MicOff,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text("Muted", color = Color.White, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }

            // Layer 4: Draggable 4-corner-snapping Local PiP Preview (WhatsApp signature!)
            if (isVideoCall && videoEnabled && rtcManager != null && permissionsGranted && cameraWarning == null) {
                val pipW = 104.dp
                val pipH = 148.dp
                val hPad = 14.dp
                val topAnchor = 98.dp
                val bottomAnchor = (screenH - pipH - (if (controlsVisible) 136.dp else 44.dp)).coerceAtLeast(topAnchor)
                val targetX by animateDpAsState(
                    targetValue = if (pipOnLeft) hPad else (screenW - pipW - hPad).coerceAtLeast(hPad),
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "pipX",
                )
                val targetY by animateDpAsState(
                    targetValue = if (pipOnBottom) bottomAnchor else topAnchor,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "pipY",
                )

                val midXPx = with(density) { (screenW / 2f).toPx() }
                val midYPx = with(density) { (screenH / 2f).toPx() }

                Box(
                    modifier = Modifier
                        .offset {
                            val baseX = targetX.roundToPx()
                            val baseY = targetY.roundToPx()
                            IntOffset(
                                x = baseX + (if (pipDragging) pipDragX.roundToInt() else 0),
                                y = baseY + (if (pipDragging) pipDragY.roundToInt() else 0),
                            )
                        }
                        .size(width = pipW, height = pipH)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.5.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .background(Color(0xFF101D25))
                        .pointerInput(screenW, screenH) {
                            detectDragGestures(
                                onDragStart = {
                                    pipDragging = true
                                    pipDragX = 0f
                                    pipDragY = 0f
                                },
                                onDragEnd = {
                                    val finalX = with(density) { targetX.toPx() } + pipDragX + with(density) { (pipW / 2f).toPx() }
                                    val finalY = with(density) { targetY.toPx() } + pipDragY + with(density) { (pipH / 2f).toPx() }
                                    pipOnLeft = finalX < midXPx
                                    pipOnBottom = finalY > midYPx
                                    pipDragging = false
                                    pipDragX = 0f
                                    pipDragY = 0f
                                },
                                onDragCancel = {
                                    pipDragging = false
                                    pipDragX = 0f
                                    pipDragY = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    pipDragX += dragAmount.x
                                    pipDragY += dragAmount.y
                                },
                            )
                        }
                        .testTag("local_video_pip"),
                ) {
                    val pipRadiusPx = with(density) { 16.dp.toPx() }
                    AndroidView(
                        factory = { ctx ->
                            SurfaceViewRenderer(ctx).apply {
                                id = R.id.webrtc_local_video
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                )
                                outlineProvider = object : ViewOutlineProvider() {
                                    override fun getOutline(view: View, outline: Outline) {
                                        outline.setRoundRect(0, 0, view.width, view.height, pipRadiusPx)
                                    }
                                }
                                clipToOutline = true
                                rtcManager.initLocalRenderer(this)
                            }
                        },
                        onRelease = { renderer ->
                            rtcManager.releaseLocalRenderer(renderer)
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            // Camera fallback notice
            cameraWarning?.let { warning ->
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(top = 104.dp, start = 20.dp, end = 20.dp),
                ) {
                    Text(
                        text = warning,
                        color = Color.White.copy(alpha = 0.92f),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            // Permission / Error overlay
            if (!permissionsGranted || callError != null) {
                Surface(
                    color = WaDockSurface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.1f)),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(
                            text = callError ?: "Microphone permission is needed to place this call.",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (!permissionsGranted) {
                                Button(
                                    onClick = { permissionLauncher.launch(requiredPermissions) },
                                    colors = ButtonDefaults.buttonColors(containerColor = WaAccentGreen),
                                ) {
                                    Text("Allow", color = Color.White)
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    terminateCall(
                                        CallStatus.ENDED,
                                        if (session.isCaller) CallDirection.OUTGOING else CallDirection.MISSED,
                                    )
                                },
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                            ) {
                                Text("Close", color = Color.White)
                            }
                        }
                    }
                }
            }

            // Layer 5: WhatsApp Floating Rounded Control Dock
            AnimatedVisibility(
                visible = !showRemoteVideo || controlsVisible,
                enter = fadeIn(tween(180)) + slideInVertically { it / 2 },
                exit = fadeOut(tween(160)) + slideOutVertically { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 20.dp),
            ) {
                Surface(
                    color = WaDockSurface.copy(alpha = if (showRemoteVideo) 0.86f else 0.94f),
                    shape = RoundedCornerShape(36.dp),
                    border = BorderStroke(
                        width = 0.85.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.05f)),
                        ),
                    ),
                    shadowElevation = 18.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = if (isVideoCall) 420.dp else 330.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (isVideoCall) {
                            WhatsAppCallActionButton(
                                icon = Icons.Filled.Cameraswitch,
                                contentDescription = "Switch camera",
                                active = false,
                                enabled = videoEnabled && cameraWarning == null,
                                label = "Flip",
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    rtcManager?.switchCamera()
                                },
                                testTag = "call_switch_camera_button",
                            )
                            WhatsAppCallActionButton(
                                icon = if (videoEnabled) Icons.Filled.Videocam else Icons.Filled.VideocamOff,
                                contentDescription = if (videoEnabled) "Turn off camera" else "Turn on camera",
                                active = !videoEnabled,
                                label = "Video",
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    videoEnabled = !videoEnabled
                                    rtcManager?.setVideoEnabled(videoEnabled)
                                },
                                testTag = "call_video_toggle_button",
                            )
                        }
                        WhatsAppCallActionButton(
                            icon = if (speaker) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = if (speaker) "Turn off speaker" else "Turn on speaker",
                            active = speaker,
                            label = "Speaker",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                speaker = !speaker
                                rtcManager?.setSpeakerphone(speaker)
                            },
                            testTag = "call_speaker_button",
                        )
                        WhatsAppCallActionButton(
                            icon = if (muted) Icons.Filled.MicOff else Icons.Filled.Mic,
                            contentDescription = if (muted) "Unmute microphone" else "Mute microphone",
                            active = muted,
                            label = "Mute",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                muted = !muted
                                rtcManager?.setMuted(muted)
                            },
                            testTag = "call_mute_button",
                        )
                        WhatsAppCallActionButton(
                            icon = Icons.Filled.CallEnd,
                            contentDescription = "End call",
                            active = false,
                            isEndCall = true,
                            label = "End",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                val endDir = when {
                                    callConnected && session.isCaller -> CallDirection.OUTGOING
                                    callConnected -> CallDirection.INCOMING
                                    session.isCaller -> CallDirection.OUTGOING
                                    else -> CallDirection.MISSED
                                }
                                val endStatus = if (callConnected || signalingConnected) CallStatus.ENDED else CallStatus.MISSED
                                terminateCall(endStatus, endDir)
                            },
                            testTag = "end_call_button",
                        )
                    }
                }
            }
        }
    }
}
