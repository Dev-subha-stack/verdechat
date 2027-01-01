package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallMade
import androidx.compose.material.icons.filled.CallMissed
import androidx.compose.material.icons.filled.CallReceived
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatMessage
import com.example.data.MediaHelper
import com.example.data.MessageType
import com.example.data.AudioCallFormatters
import com.example.ui.theme.AttachAudioColor
import com.example.data.UserPublic
import com.example.data.VerdeAiClient
import com.example.data.VerdeAiModel
import com.example.data.parsePollVoteIndices
import com.example.ui.theme.AppLayoutStyle
import com.example.ui.theme.AttachLocationColor
import com.example.ui.theme.LocalAppLayoutStyle
import com.example.ui.theme.LocalVerdeColors
import com.example.ui.theme.MissedCallRed
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WhatsAppMessageBubble(
    message: ChatMessage,
    currentUserId: String,
    isGroup: Boolean,
    isSelected: Boolean,
    isPlayingAudio: Boolean,
    audioSpeed: Float,
    audioProgress: Float,
    isMediaDownloaded: Boolean = true,
    downloadProgress: Float? = null,
    onTapMessage: () -> Unit,
    onLongPressMessage: () -> Unit,
    onSwipeReply: () -> Unit,
    onTapQuote: (String) -> Unit,
    onTapImage: (String) -> Unit = {},
    onOpenMediaPlayer: () -> Unit = {},
    onDownloadMedia: () -> Unit = {},
    onToggleAudioPlay: () -> Unit,
    onSeekAudio: (Float) -> Unit = {},
    onCycleAudioSpeed: () -> Unit,
    onVotePoll: (Int) -> Unit,
    onViewPollVotes: () -> Unit = {},
    pollMemberNames: Map<String, String> = emptyMap(),
    pollPublicUsers: List<UserPublic> = emptyList(),
    selfPhotoUrl: String? = null,
    onTapReactionPill: (String) -> Unit,
    onToggleSplitPaid: () -> Unit = {},
    onTriggerBurnDelete: () -> Unit = {},
    onReplayEffect: (String) -> Unit = {},
    quickReactionEmojis: List<String> = listOf("👍", "❤️", "😂", "😮", "😢", "🙏"),
    showReactionBar: Boolean = isSelected,
    onQuickReact: (String) -> Unit = onTapReactionPill,
    onOpenMoreReactions: () -> Unit = {},
    isSearchMatch: Boolean = false,
    isActiveSearchMatch: Boolean = false,
    currentUserDisplayName: String = "",
    onForwardClick: () -> Unit = {},
    onCallBack: (com.example.data.CallType) -> Unit = {},
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val uriHandler = LocalUriHandler.current
    val verde = LocalVerdeColors.current
    val accent = verde.accent
    val isMine = message.senderId == currentUserId
    val msgType = MessageType.fromRaw(message.messageType)

    if (msgType == MessageType.SYSTEM) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                color = verde.datePillBg,
                shape = RoundedCornerShape(10.dp),
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.labelMedium,
                    color = verde.textSecondary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
        return
    }

    val swipeThresholdPx = with(density) { 56.dp.toPx() }
    val swipeMaxPx = with(density) { 88.dp.toPx() }
    var dragOffsetX by remember(message.id) { mutableFloatStateOf(0f) }
    var swipeThresholdReached by remember(message.id) { mutableStateOf(false) }
    val animatedOffset by animateFloatAsState(
        targetValue = dragOffsetX,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "swipeReply",
    )
    val enterAnim = remember(message.id) { Animatable(0f) }
    LaunchedEffect(message.id) {
        enterAnim.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.72f,
                stiffness = Spring.StiffnessMedium,
            ),
        )
    }

    var burnRevealed by remember(message.id) { mutableStateOf(false) }
    var burnSecondsLeft by remember(message.id) { mutableIntStateOf(10) }

    LaunchedEffect(burnRevealed, message.id, message.deletedForEveryone) {
        if (burnRevealed && message.burnAfterRead && !message.deletedForEveryone) {
            burnSecondsLeft = 10
            while (burnSecondsLeft > 0) {
                delay(1000L)
                burnSecondsLeft -= 1
            }
            onTriggerBurnDelete()
        }
    }

    val layoutStyle = LocalAppLayoutStyle.current
    val bubbleShape = when (layoutStyle) {
        AppLayoutStyle.MODERN_CARD -> RoundedCornerShape(20.dp)
        AppLayoutStyle.COMPACT_PRO -> if (isMine) {
            RoundedCornerShape(topStart = 10.dp, topEnd = 4.dp, bottomStart = 10.dp, bottomEnd = 10.dp)
        } else {
            RoundedCornerShape(topStart = 4.dp, topEnd = 10.dp, bottomStart = 10.dp, bottomEnd = 10.dp)
        }
        AppLayoutStyle.CLASSIC -> if (isMine) {
            RoundedCornerShape(topStart = 14.dp, topEnd = 4.dp, bottomStart = 14.dp, bottomEnd = 14.dp)
        } else {
            RoundedCornerShape(topStart = 4.dp, topEnd = 14.dp, bottomStart = 14.dp, bottomEnd = 14.dp)
        }
    }

    val isStickerMessage = !message.deletedForEveryone && (
        msgType == MessageType.STICKER ||
            (msgType == MessageType.GIF && (
                message.mediaData?.startsWith("data:image/webp") == true ||
                    message.mediaData?.startsWith("data:image/png") == true
                ))
        )
    val isFramelessSticker = isStickerMessage &&
        message.text.isBlank() &&
        message.replyToMessageId.isNullOrBlank() &&
        !message.forwarded &&
        !(isGroup && !isMine)
    val isVerdeAiMessage = message.effect == VerdeAiClient.VERDE_AI_EFFECT && !message.deletedForEveryone
    val bubbleColor = if (isMine) verde.outgoingBubble else verde.incomingBubble
    val containerBubbleColor = if (isFramelessSticker) Color.Transparent else bubbleColor
    val firstUrl = remember(message.text, msgType) {
        if (msgType == MessageType.TEXT && !message.deletedForEveryone) extractFirstUrl(message.text) else null
    }
    val mentionsMe = remember(message.text, currentUserDisplayName, isGroup, isMine) {
        if (!isGroup || isMine || message.deletedForEveryone) false
        else {
            val firstToken = currentUserDisplayName.trim().substringBefore(' ')
            (currentUserDisplayName.isNotBlank() && message.text.contains("@$currentUserDisplayName", ignoreCase = true)) ||
                (firstToken.length >= 2 && message.text.contains("@$firstToken", ignoreCase = true))
        }
    }
    val bubbleBorder = if (isFramelessSticker) {
        null
    } else if (isVerdeAiMessage) {
        BorderStroke(1.dp, accent.copy(alpha = if (verde.isDark) 0.55f else 0.42f))
    } else if (mentionsMe) {
        BorderStroke(1.2.dp, accent.copy(alpha = 0.65f))
    } else if (verde.isDark) {
        BorderStroke(0.5.dp, Color.White.copy(alpha = if (isMine) 0.08f else 0.06f))
    } else {
        BorderStroke(0.5.dp, Color.Black.copy(alpha = 0.04f))
    }
    var heartPopSeq by remember(message.id) { mutableIntStateOf(0) }
    val heartPopScale = remember(message.id) { Animatable(0f) }
    LaunchedEffect(heartPopSeq) {
        if (heartPopSeq > 0) {
            heartPopScale.snapTo(0.2f)
            heartPopScale.animateTo(
                targetValue = 1.2f,
                animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium),
            )
            delay(260L)
            heartPopScale.animateTo(0f, animationSpec = tween(180))
        }
    }
    val isReadByOthers = message.readBy.any { it != currentUserId } || message.memberUids.size <= 1
    val requiresDownload = !isMine &&
        !isMediaDownloaded &&
        (msgType == MessageType.IMAGE ||
            msgType == MessageType.VIDEO ||
            msgType == MessageType.AUDIO ||
            msgType == MessageType.DOCUMENT)
    val showInlineForwardButton = !message.deletedForEveryone &&
        !message.burnAfterRead &&
        msgType != MessageType.SYSTEM &&
        msgType != MessageType.CALL &&
        (msgType == MessageType.IMAGE ||
            msgType == MessageType.VIDEO ||
            msgType == MessageType.GIF ||
            msgType == MessageType.STICKER ||
            msgType == MessageType.AUDIO ||
            msgType == MessageType.DOCUMENT ||
            msgType == MessageType.LOCATION ||
            firstUrl != null ||
            message.forwarded)
    val useInlineTextFooter = msgType == MessageType.TEXT &&
        firstUrl == null &&
        !message.deletedForEveryone &&
        !message.burnAfterRead &&
        !isVerdeAiMessage &&
        message.replyToMessageId.isNullOrBlank() &&
        !message.forwarded &&
        !(isGroup && !isMine) &&
        message.text.length <= 26 &&
        '\n' !in message.text &&
        message.effect.isNullOrBlank()

    val searchHighlightBg by animateColorAsState(
        targetValue = when {
            isActiveSearchMatch -> accent.copy(alpha = if (verde.isDark) 0.28f else 0.22f)
            isSearchMatch -> accent.copy(alpha = if (verde.isDark) 0.12f else 0.09f)
            else -> Color.Transparent
        },
        animationSpec = tween(220),
        label = "searchMatchHighlight",
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(searchHighlightBg)
            .pointerInput(message.id, message.deletedForEveryone, swipeThresholdPx, swipeMaxPx) {
                if (message.deletedForEveryone) return@pointerInput
                detectHorizontalDragGestures(
                    onDragStart = { swipeThresholdReached = false },
                    onDragEnd = {
                        if (dragOffsetX >= swipeThresholdPx) {
                            onSwipeReply()
                        }
                        dragOffsetX = 0f
                        swipeThresholdReached = false
                    },
                    onDragCancel = {
                        dragOffsetX = 0f
                        swipeThresholdReached = false
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        val nextRaw = dragOffsetX + dragAmount
                        if (nextRaw > 0f || dragOffsetX > 0f) {
                            change.consume()
                            val damped = if (nextRaw > swipeThresholdPx) {
                                swipeThresholdPx + (nextRaw - swipeThresholdPx) * 0.35f
                            } else {
                                nextRaw
                            }
                            val clamped = damped.coerceIn(0f, swipeMaxPx)
                            if (clamped >= swipeThresholdPx && !swipeThresholdReached) {
                                swipeThresholdReached = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            } else if (clamped < swipeThresholdPx && swipeThresholdReached) {
                                swipeThresholdReached = false
                            }
                            dragOffsetX = clamped
                        }
                    },
                )
            }
            .padding(vertical = 2.dp),
        contentAlignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        if (animatedOffset > 6f) {
            val replyProgress = (animatedOffset / swipeThresholdPx).coerceIn(0f, 1f)
            val armed = animatedOffset >= swipeThresholdPx
            val badgeScale by animateFloatAsState(
                targetValue = if (armed) 1.18f else 0.6f + 0.4f * replyProgress,
                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                label = "replyBadgeScale",
            )
            val badgeBg by animateColorAsState(
                targetValue = if (armed) accent else accent.copy(alpha = 0.2f),
                animationSpec = tween(140),
                label = "replyBadgeBg",
            )
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 6.dp)
                    .size(36.dp)
                    .graphicsLayer {
                        scaleX = badgeScale
                        scaleY = badgeScale
                        rotationZ = -24f * (1f - replyProgress)
                        alpha = replyProgress
                    }
                    .clip(CircleShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Reply,
                    contentDescription = "Swipe to reply",
                    tint = if (armed) Color.White else accent,
                    modifier = Modifier.size(19.dp),
                )
            }
        }

        Column(
            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
            modifier = Modifier
                .offset { IntOffset(animatedOffset.roundToInt(), 0) }
                .graphicsLayer {
                    val progress = enterAnim.value
                    val scale = 0.94f + 0.06f * progress
                    scaleX = scale
                    scaleY = scale
                    alpha = 0.35f + 0.65f * progress
                },
        ) {
            // WhatsApp-style floating quick-reaction bar right above the long-pressed message
            AnimatedVisibility(
                visible = showReactionBar && !message.deletedForEveryone,
                enter = scaleIn(
                    initialScale = 0.72f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                ) + fadeIn(tween(140)),
                exit = scaleOut(targetScale = 0.78f, animationSpec = tween(110)) + fadeOut(tween(110)),
                modifier = Modifier.padding(horizontal = 10.dp),
            ) {
                val myEmoji = message.reactions[currentUserId]
                val pillColor = if (verde.isDark) Color(0xFF1D2429) else MaterialTheme.colorScheme.surface
                val pillBorder = if (verde.isDark) {
                    BorderStroke(0.5.dp, Color.White.copy(alpha = 0.12f))
                } else {
                    BorderStroke(0.5.dp, Color.Black.copy(alpha = 0.08f))
                }
                Surface(
                    color = pillColor,
                    shape = RoundedCornerShape(30.dp),
                    shadowElevation = 10.dp,
                    border = pillBorder,
                    modifier = Modifier
                        .padding(bottom = 6.dp)
                        .testTag("message_reaction_bar_${message.id}"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    ) {
                        quickReactionEmojis.forEach { emoji ->
                            val picked = myEmoji == emoji
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(if (picked) accent.copy(alpha = 0.22f) else Color.Transparent)
                                    .then(
                                        if (picked) Modifier.border(1.dp, accent.copy(alpha = 0.55f), CircleShape)
                                        else Modifier
                                    )
                                    .pressScale(0.82f)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onQuickReact(emoji)
                                    }
                                    .testTag("message_quick_react_${message.id}_$emoji"),
                            ) {
                                Text(text = emoji, fontSize = 22.sp)
                            }
                        }
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (verde.isDark) Color.White.copy(alpha = 0.10f)
                                    else verde.chipUnselectedBg
                                )
                                .pressScale(0.86f)
                                .clickable { onOpenMoreReactions() }
                                .testTag("message_reaction_more_${message.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "More reactions",
                                tint = verde.textSecondary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isSelected) accent.copy(alpha = 0.15f) else Color.Transparent)
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                if (isMine && showInlineForwardButton) {
                    InlineForwardButton(
                        messageId = message.id,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onForwardClick()
                        },
                    )
                }
                if (!isMine && !isFramelessSticker && layoutStyle == AppLayoutStyle.CLASSIC) {
                    Canvas(modifier = Modifier.size(width = 7.dp, height = 10.dp)) {
                        val path = Path().apply {
                            moveTo(size.width, 0f)
                            lineTo(0f, 0f)
                            quadraticTo(size.width * 0.65f, size.height * 0.35f, size.width, size.height)
                            close()
                        }
                        drawPath(path, color = bubbleColor)
                    }
                }
                Surface(
                    color = containerBubbleColor,
                    shape = bubbleShape,
                    border = bubbleBorder,
                    tonalElevation = 0.dp,
                    shadowElevation = if (isFramelessSticker) 0.dp else if (verde.isDark) 1.dp else 1.5.dp,
                    modifier = Modifier
                        .widthIn(min = 68.dp, max = 304.dp)
                        .clip(bubbleShape)
                        .combinedClickable(
                            onClick = onTapMessage,
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onLongPressMessage()
                            },
                            onDoubleClick = {
                                if (!message.deletedForEveryone && !message.burnAfterRead) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    heartPopSeq += 1
                                    onQuickReact("❤️")
                                }
                            },
                        ),
                ) {
                    Box {
                    Column(
                        modifier = Modifier
                            .animateContentSize(
                                animationSpec = spring(
                                    dampingRatio = 0.78f,
                                    stiffness = Spring.StiffnessMediumLow,
                                )
                            )
                            .padding(
                                start = 10.dp,
                                end = 9.dp,
                                top = 6.dp,
                                bottom = 6.dp,
                            ),
                    ) {
                    if (isVerdeAiMessage) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(bottom = 4.dp),
                        ) {
                            VerdeAiRing(size = 16.dp, strokeWidth = 2.dp, isThinking = false)
                            Text(
                                text = "VerdeAI",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                            )
                            Surface(
                                color = accent.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = VerdeAiModel.LABEL,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                )
                            }
                        }
                    } else if (isGroup && !isMine && !message.deletedForEveryone) {
                        Text(
                            text = message.senderName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = accent,
                        )
                        Spacer(Modifier.height(2.dp))
                    }

                    if (message.forwarded && !message.deletedForEveryone) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Forward,
                                contentDescription = null,
                                tint = verde.textSecondary,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Forwarded",
                                style = MaterialTheme.typography.labelSmall,
                                fontStyle = FontStyle.Italic,
                                color = verde.textSecondary,
                            )
                        }
                        Spacer(Modifier.height(3.dp))
                    }

                    if (!message.replyToMessageId.isNullOrBlank() && !message.deletedForEveryone) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(verde.quotedBg)
                                .clickable { onTapQuote(message.replyToMessageId) }
                                .padding(end = 8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(44.dp)
                                    .background(verde.quotedBar),
                            )
                            Column(
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Text(
                                    text = message.replyToSenderName ?: "Reply",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = accent,
                                    maxLines = 1,
                                )
                                Text(
                                    text = message.replyToPreview ?: "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = verde.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Spacer(Modifier.height(5.dp))
                    }

                    if (message.deletedForEveryone) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Block,
                                contentDescription = null,
                                tint = verde.textSecondary,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "This message was deleted",
                                style = MaterialTheme.typography.bodyMedium,
                                fontStyle = FontStyle.Italic,
                                color = verde.textSecondary,
                            )
                        }
                    } else if (message.burnAfterRead && !burnRevealed) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(AttachAudioColor.copy(alpha = 0.14f))
                                .clickable { burnRevealed = true }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocalFireDepartment,
                                contentDescription = "Burn after reading",
                                tint = AttachAudioColor,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Secret message • Tap to reveal",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = verde.textPrimary,
                                )
                                Text(
                                    text = "Auto-deletes 10s after opening",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = verde.textSecondary,
                                )
                            }
                            Icon(
                                imageVector = Icons.Filled.Visibility,
                                contentDescription = "Reveal",
                                tint = AttachAudioColor,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        if (message.burnAfterRead && burnRevealed) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MissedCallRed.copy(alpha = 0.14f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = MissedCallRed,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "Burns in ${burnSecondsLeft}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MissedCallRed,
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                        }

                        if (requiresDownload) {
                            WhatsAppDownloadGateCard(
                                message = message,
                                msgType = msgType,
                                downloadProgress = downloadProgress,
                                accent = accent,
                                onDownloadClick = onDownloadMedia,
                            )
                            if (message.text.isNotBlank() && (msgType == MessageType.IMAGE || msgType == MessageType.VIDEO)) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = message.text,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = verde.textPrimary,
                                )
                            }
                        } else {
                            when (msgType) {
                                MessageType.IMAGE -> {
                                    val hasLocalOrInline = remember(message.id, message.mediaData, message.mediaPurged, isMediaDownloaded) {
                                        !message.mediaData.isNullOrBlank() || MediaHelper.findLocalMediaFile(context, message) != null
                                    }
                                    if (hasLocalOrInline) {
                                        LocalOrBase64Image(
                                            message = message,
                                            contentDescription = "Shared photo",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(200.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    onOpenMediaPlayer()
                                                    onTapImage(message.mediaData.orEmpty())
                                                }
                                                .testTag("downloaded_image_${message.id}"),
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(120.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(verde.quotedBg),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                text = if (message.mediaPurged) "Delivered & cleared from cloud" else "Photo unavailable",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = verde.textSecondary,
                                            )
                                        }
                                    }
                                    if (message.text.isNotBlank()) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = message.text,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = verde.textPrimary,
                                        )
                                    }
                                }

                                MessageType.STICKER, MessageType.GIF -> {
                                    val isSticker = msgType == MessageType.STICKER ||
                                        message.mediaData?.startsWith("data:image/webp") == true ||
                                        message.mediaData?.startsWith("data:image/png") == true
                                    Box(
                                        modifier = Modifier
                                            .then(
                                                if (isSticker) Modifier.size(168.dp)
                                                else Modifier
                                                    .fillMaxWidth()
                                                    .height(190.dp)
                                            )
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (isSticker) Color.Transparent
                                                else if (verde.isDark) Color(0xFF0E181F)
                                                else Color(0xFFE9EDEF)
                                            )
                                            .testTag(if (isSticker) "sticker_bubble_${message.id}" else "gif_bubble_${message.id}"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        AnimatedGifImage(
                                            source = message.mediaData,
                                            contentDescription = if (isSticker) "Shared sticker" else "Shared GIF",
                                            contentScale = if (isSticker) ContentScale.Fit else ContentScale.Crop,
                                            isSticker = isSticker,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                    if (message.text.isNotBlank()) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = message.text,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = verde.textPrimary,
                                        )
                                    }
                                }

                                MessageType.VIDEO -> {
                                    var videoThumb by remember(message.id, message.mediaData) {
                                        mutableStateOf<Bitmap?>(null)
                                    }
                                    LaunchedEffect(message.id, message.mediaData, message.mediaPurged, isMediaDownloaded) {
                                        videoThumb = MediaHelper.extractVideoThumbnailFromDataUrl(
                                            context = context,
                                            messageId = message.id,
                                            dataUrl = message.mediaData,
                                            fileName = message.mediaFileName,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(190.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF0E181F))
                                            .clickable { onOpenMediaPlayer() }
                                            .testTag("video_bubble_${message.id}"),
                                    ) {
                                        if (videoThumb != null) {
                                            Image(
                                                bitmap = videoThumb!!.asImageBitmap(),
                                                contentDescription = "Video thumbnail",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.28f)),
                                        )
                                        Surface(
                                            color = Color.Black.copy(alpha = 0.62f),
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .size(54.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.PlayArrow,
                                                    contentDescription = "Play video",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(34.dp),
                                                )
                                            }
                                        }
                                        Surface(
                                            color = Color.Black.copy(alpha = 0.6f),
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
                                                Icon(
                                                    imageVector = Icons.Filled.Videocam,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(13.dp),
                                                )
                                                Text(
                                                    text = "0:${(message.mediaDurationSec ?: 0L).toString().padStart(2, '0')}",
                                                    color = Color.White,
                                                    style = MaterialTheme.typography.labelSmall,
                                                )
                                            }
                                        }
                                    }
                                    if (message.text.isNotBlank()) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = message.text,
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = verde.textPrimary,
                                        )
                                    }
                                }

                                MessageType.AUDIO -> {
                                    val bars = remember(message.waveform) {
                                        AudioCallFormatters.resampleWaveformBars(message.waveform, targetCount = 28)
                                    }
                                    val totalSecs = (message.mediaDurationSec ?: 0L).coerceAtLeast(0L)
                                    var isScrubbing by remember(message.id) { mutableStateOf(false) }
                                    var scrubFraction by remember(message.id) { mutableFloatStateOf(0f) }
                                    val displayProgress = when {
                                        isScrubbing -> scrubFraction
                                        isPlayingAudio -> audioProgress.coerceIn(0f, 1f)
                                        else -> 0f
                                    }
                                    val elapsedSecs = (totalSecs * displayProgress).toLong().coerceIn(0L, totalSecs)
                                    val timeText = if ((isPlayingAudio || isScrubbing) && totalSecs > 0L) {
                                        "${AudioCallFormatters.formatAudioSeconds(elapsedSecs)} / ${AudioCallFormatters.formatAudioSeconds(totalSecs)}"
                                    } else {
                                        AudioCallFormatters.formatAudioSeconds(totalSecs)
                                    }
                                    val speedLabel = AudioCallFormatters.formatPlaybackSpeed(audioSpeed)

                                    val isUploadedAudioFile = !message.mediaFileName.isNullOrBlank() &&
                                        !message.text.equals("Voice message", ignoreCase = true)
                                    val audioBadgeColor = if (isUploadedAudioFile) Color(0xFFF97316) else accent
                                    val speedBgColor by animateColorAsState(
                                        targetValue = if (isPlayingAudio || audioSpeed != 1.0f) {
                                            audioBadgeColor
                                        } else {
                                            audioBadgeColor.copy(alpha = 0.14f)
                                        },
                                        animationSpec = tween(180),
                                        label = "audioSpeedBg",
                                    )
                                    val speedTextColor by animateColorAsState(
                                        targetValue = if (isPlayingAudio || audioSpeed != 1.0f) Color.White else audioBadgeColor,
                                        animationSpec = tween(180),
                                        label = "audioSpeedTxt",
                                    )
                                    val thumbSize by animateDpAsState(
                                        targetValue = if (isScrubbing) 13.dp else 9.dp,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium,
                                        ),
                                        label = "audioThumbSize",
                                    )

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 2.dp),
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onToggleAudioPlay()
                                                },
                                                modifier = Modifier
                                                    .pressScale()
                                                    .testTag("audio_play_toggle_${message.id}"),
                                            ) {
                                                Surface(
                                                    color = if (isUploadedAudioFile) audioBadgeColor else audioBadgeColor.copy(alpha = if (isPlayingAudio) 0.22f else 0.14f),
                                                    shape = CircleShape,
                                                    modifier = Modifier.size(42.dp),
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        AnimatedContent(
                                                            targetState = isPlayingAudio,
                                                            transitionSpec = {
                                                                (scaleIn(
                                                                    spring(
                                                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                                                        stiffness = Spring.StiffnessMedium,
                                                                    )
                                                                ) + fadeIn(tween(110))) togetherWith (scaleOut(tween(90)) + fadeOut(tween(90)))
                                                            },
                                                            label = "audioPlayPauseMorph",
                                                        ) { playing ->
                                                            Icon(
                                                                imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                                                contentDescription = if (playing) "Pause audio" else "Play audio",
                                                                tint = if (isUploadedAudioFile) Color.White else audioBadgeColor,
                                                                modifier = Modifier.size(24.dp),
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            if (isUploadedAudioFile) {
                                                Text(
                                                    text = AudioCallFormatters.formatAudioSeconds(if (isPlayingAudio || isScrubbing) elapsedSecs else totalSecs),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = verde.textSecondary,
                                                    fontSize = 10.sp,
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            AnimatedVisibility(
                                                visible = isScrubbing && totalSecs > 0L,
                                                enter = fadeIn(tween(100)) + scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)),
                                                exit = fadeOut(tween(90)),
                                            ) {
                                                Surface(
                                                    color = audioBadgeColor,
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier.padding(bottom = 2.dp),
                                                ) {
                                                    Text(
                                                        text = AudioCallFormatters.formatAudioSeconds(elapsedSecs),
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                                    )
                                                }
                                            }
                                            BoxWithConstraints(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(34.dp)
                                                    .pointerInput(message.id, isPlayingAudio) {
                                                        detectTapGestures { offset ->
                                                            if (size.width > 0) {
                                                                val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                onSeekAudio(frac)
                                                            }
                                                        }
                                                    }
                                                    .pointerInput(message.id, isPlayingAudio) {
                                                        detectHorizontalDragGestures(
                                                            onDragStart = { offset ->
                                                                if (size.width > 0) {
                                                                    isScrubbing = true
                                                                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                                                    scrubFraction = frac
                                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                }
                                                            },
                                                            onHorizontalDrag = { change, _ ->
                                                                change.consume()
                                                                if (size.width > 0) {
                                                                    scrubFraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                                                }
                                                            },
                                                            onDragEnd = {
                                                                onSeekAudio(scrubFraction)
                                                                isScrubbing = false
                                                            },
                                                            onDragCancel = {
                                                                isScrubbing = false
                                                            },
                                                        )
                                                    }
                                                    .testTag("audio_waveform_${message.id}"),
                                                contentAlignment = Alignment.CenterStart,
                                            ) {
                                                val trackWidth = maxWidth
                                                val headIndex = (displayProgress * bars.size).toInt()
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                ) {
                                                    bars.forEachIndexed { idx, amp ->
                                                        val fraction = idx.toFloat() / bars.size.coerceAtLeast(1)
                                                        val active = (isPlayingAudio || isScrubbing) && fraction <= displayProgress
                                                        val nearHead = isPlayingAudio && kotlin.math.abs(idx - headIndex) <= 1
                                                        val targetHeight = (4f + (amp / 100f) * 20f + if (nearHead) 3.5f else 0f).dp
                                                        val barHeight by animateDpAsState(
                                                            targetValue = targetHeight,
                                                            animationSpec = tween(durationMillis = 120),
                                                            label = "audioBarH$idx",
                                                        )
                                                        val barColor by animateColorAsState(
                                                            targetValue = if (active) audioBadgeColor else verde.textSecondary.copy(alpha = 0.38f),
                                                            animationSpec = tween(durationMillis = 110),
                                                            label = "audioBarC$idx",
                                                        )
                                                        Box(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .height(barHeight)
                                                                .clip(RoundedCornerShape(3.dp))
                                                                .background(barColor),
                                                        )
                                                    }
                                                }
                                                if (isPlayingAudio || isScrubbing || !isUploadedAudioFile) {
                                                    val thumbOffsetX = ((trackWidth - thumbSize) * displayProgress).coerceAtLeast(0.dp)
                                                    if (isScrubbing) {
                                                        Box(
                                                            modifier = Modifier
                                                                .offset(x = (thumbOffsetX - 5.dp).coerceAtLeast(0.dp))
                                                                .size(thumbSize + 10.dp)
                                                                .clip(CircleShape)
                                                                .background(audioBadgeColor.copy(alpha = 0.24f)),
                                                        )
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .offset(x = thumbOffsetX)
                                                            .size(thumbSize)
                                                            .clip(CircleShape)
                                                            .background(audioBadgeColor)
                                                            .border(1.5.dp, Color.White, CircleShape),
                                                    )
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = if (isUploadedAudioFile) message.mediaFileName.orEmpty() else timeText,
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                                    color = if ((isPlayingAudio || isScrubbing) && !isUploadedAudioFile) audioBadgeColor else verde.textSecondary,
                                                    fontWeight = if ((isPlayingAudio || isScrubbing) && !isUploadedAudioFile) FontWeight.SemiBold else FontWeight.Normal,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false).padding(end = 6.dp),
                                                )
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .pressScale()
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            onCycleAudioSpeed()
                                                        }
                                                        .testTag("audio_speed_toggle_${message.id}"),
                                                ) {
                                                    Text(
                                                        text = speedLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = speedTextColor,
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(speedBgColor)
                                                            .padding(horizontal = 7.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                        }
                                        IconButton(
                                            onClick = onOpenMediaPlayer,
                                            modifier = Modifier.testTag("audio_expand_player_${message.id}"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.OpenInFull,
                                                contentDescription = "Open full audio player",
                                                tint = accent,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }

                                MessageType.POLL -> {
                                    val options = message.pollOptions.orEmpty()
                                    val votes = message.pollVotes.orEmpty()
                                    val allowMultiple = message.pollAllowMultiple
                                    val parsedVotes = remember(votes) {
                                        votes.mapValues { parsePollVoteIndices(it.value) }
                                    }
                                    val myVotes = parsedVotes[currentUserId].orEmpty()
                                    val totalVoterCount = parsedVotes.count { it.value.isNotEmpty() }
                                    val countsByOption = remember(options, parsedVotes) {
                                        options.indices.map { idx ->
                                            parsedVotes.values.count { idx in it }
                                        }
                                    }
                                    val totalBallots = countsByOption.sum().coerceAtLeast(1)
                                    val maxCount = countsByOption.maxOrNull() ?: 0

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .widthIn(min = 230.dp)
                                            .animateContentSize(),
                                    ) {
                                        // Header badge
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = accent.copy(alpha = 0.16f),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Poll,
                                                        contentDescription = "Poll",
                                                        tint = accent,
                                                        modifier = Modifier.size(13.dp),
                                                    )
                                                    Text(
                                                        text = "POLL",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = accent,
                                                        fontSize = 10.sp,
                                                    )
                                                }
                                            }
                                            Text(
                                                text = if (allowMultiple) "Select one or more" else "Select one",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = verde.textSecondary,
                                            )
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(
                                            text = message.pollQuestion ?: message.text,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = verde.textPrimary,
                                        )
                                        Spacer(Modifier.height(10.dp))

                                        options.forEachIndexed { idx, opt ->
                                            val voterUids = parsedVotes.filterValues { idx in it }.keys.toList()
                                            val count = voterUids.size
                                            val selectedOption = idx in myVotes
                                            val isLeader = maxCount > 0 && count == maxCount
                                            val targetFrac = if (totalVoterCount == 0) 0f else {
                                                if (allowMultiple) count.toFloat() / totalVoterCount.toFloat()
                                                else count.toFloat() / totalBallots.toFloat()
                                            }.coerceIn(0f, 1f)
                                            val animFrac by animateFloatAsState(
                                                targetValue = targetFrac,
                                                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                                                label = "pollBar_$idx",
                                            )
                                            val pct = (targetFrac * 100f).roundToInt()

                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = when {
                                                    selectedOption -> accent.copy(alpha = 0.12f)
                                                    isLeader -> accent.copy(alpha = 0.06f)
                                                    else -> verde.quotedBg.copy(alpha = 0.55f)
                                                },
                                                border = if (selectedOption) {
                                                    BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                                                } else null,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 3.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { onVotePoll(idx) }
                                                    .testTag("poll_option_${message.id}_$idx"),
                                            ) {
                                                Column(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier.fillMaxWidth(),
                                                    ) {
                                                        val checkIcon = when {
                                                            allowMultiple && selectedOption -> Icons.Filled.CheckBox
                                                            allowMultiple -> Icons.Filled.CheckBoxOutlineBlank
                                                            selectedOption -> Icons.Filled.CheckCircle
                                                            else -> Icons.Filled.RadioButtonUnchecked
                                                        }
                                                        Icon(
                                                            imageVector = checkIcon,
                                                            contentDescription = if (selectedOption) "Selected" else "Vote option",
                                                            tint = if (selectedOption) accent else verde.textSecondary,
                                                            modifier = Modifier.size(20.dp),
                                                        )
                                                        Spacer(Modifier.width(8.dp))
                                                        Text(
                                                            text = opt,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = if (selectedOption || isLeader) FontWeight.SemiBold else FontWeight.Normal,
                                                            color = verde.textPrimary,
                                                            modifier = Modifier.weight(1f),
                                                        )
                                                        if (voterUids.isNotEmpty()) {
                                                            Spacer(Modifier.width(6.dp))
                                                            Row(
                                                                horizontalArrangement = Arrangement.spacedBy((-6).dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                            ) {
                                                                voterUids.take(3).forEach { vUid ->
                                                                    val vProfile = pollPublicUsers.firstOrNull { it.userId == vUid }
                                                                    val vName = vProfile?.displayName?.takeIf { it.isNotBlank() }
                                                                        ?: pollMemberNames[vUid]?.takeIf { it.isNotBlank() }
                                                                        ?: if (vUid == currentUserId) "You" else "M"
                                                                    val vPhoto = if (vUid == currentUserId) vProfile?.photoUrl ?: selfPhotoUrl else vProfile?.photoUrl
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .size(18.dp)
                                                                            .border(1.dp, MaterialTheme.colorScheme.surface, CircleShape)
                                                                            .clip(CircleShape),
                                                                    ) {
                                                                        UserAvatar(name = vName, photoUrl = vPhoto, size = 18.dp)
                                                                    }
                                                                }
                                                            }
                                                            Spacer(Modifier.width(6.dp))
                                                        }
                                                        Text(
                                                            text = if (totalVoterCount > 0) "$count ($pct%)" else "0",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = if (selectedOption) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (selectedOption) accent else verde.textSecondary,
                                                        )
                                                    }
                                                    Spacer(Modifier.height(6.dp))
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .height(6.dp)
                                                            .clip(RoundedCornerShape(3.dp))
                                                            .background(verde.textSecondary.copy(alpha = 0.16f)),
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth(animFrac)
                                                                .height(6.dp)
                                                                .clip(RoundedCornerShape(3.dp))
                                                                .background(
                                                                    if (selectedOption || isLeader) accent
                                                                    else accent.copy(alpha = 0.55f)
                                                                ),
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Spacer(Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = when (totalVoterCount) {
                                                    0 -> "No votes yet"
                                                    1 -> "1 voter"
                                                    else -> "$totalVoterCount voters"
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = verde.textSecondary,
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = accent.copy(alpha = 0.12f),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { onViewPollVotes() }
                                                    .testTag("poll_view_votes_${message.id}"),
                                            ) {
                                                Text(
                                                    text = "View votes",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = accent,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                )
                                            }
                                        }
                                    }
                                }

                                MessageType.LOCATION -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(verde.quotedBg)
                                            .padding(10.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(CircleShape)
                                                .background(AttachLocationColor),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.LocationOn,
                                                contentDescription = "Location pin",
                                                tint = Color.White,
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = message.locationName ?: "Shared location",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = verde.textPrimary,
                                            )
                                            if (message.latitude != null && message.longitude != null) {
                                                Text(
                                                    text = "%.4f, %.4f".format(message.latitude, message.longitude),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = verde.textSecondary,
                                                )
                                            }
                                        }
                                    }
                                }

                                MessageType.DOCUMENT -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(verde.quotedBg)
                                            .padding(10.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Description,
                                            contentDescription = "Document",
                                            tint = accent,
                                            modifier = Modifier.size(30.dp),
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = message.mediaFileName?.takeIf { it.isNotBlank() } ?: message.text.ifBlank { "Document" },
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Medium,
                                                color = verde.textPrimary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = buildString {
                                                    append(MediaHelper.estimateMediaSizeLabel(message))
                                                    append(if (message.mediaPurged) " • Saved on device" else " • Ready")
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = verde.textSecondary,
                                            )
                                        }
                                    }
                                }

                                MessageType.CALL -> {
                                    val cType = com.example.data.CallType.fromRaw(message.mediaMimeType)
                                    val cDir = com.example.data.CallDirection.fromRaw(message.mediaFileName)
                                    val isMissed = cDir == com.example.data.CallDirection.MISSED
                                    val isVideo = cType == com.example.data.CallType.VIDEO
                                    val callBadgeTint = if (isMissed) Color(0xFFE53935) else accent
                                    val titleText = when {
                                        isMissed && isVideo -> "Missed video call"
                                        isMissed -> "Missed voice call"
                                        isVideo -> "Video call"
                                        else -> "Voice call"
                                    }
                                    val durSec = message.mediaDurationSec ?: 0L
                                    val subtitleText = when {
                                        isMissed -> "Tap to call back"
                                        durSec > 0L -> {
                                            val mins = durSec / 60L
                                            val secs = durSec % 60L
                                            when {
                                                mins >= 2L && secs == 0L -> "$mins mins"
                                                mins == 1L && secs == 0L -> "1 min"
                                                mins > 0L -> "$mins min $secs sec"
                                                else -> "$secs sec"
                                            }
                                        }
                                        cDir == com.example.data.CallDirection.OUTGOING -> "No answer"
                                        else -> "Tap to call back"
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .widthIn(min = 210.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(verde.quotedBg.copy(alpha = 0.65f))
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onCallBack(cType)
                                            }
                                            .padding(horizontal = 10.dp, vertical = 9.dp)
                                            .testTag("call_bubble_${message.id}"),
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = callBadgeTint.copy(alpha = 0.16f),
                                            modifier = Modifier.size(40.dp),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = when {
                                                        isMissed -> Icons.Filled.CallMissed
                                                        isVideo -> Icons.Filled.Videocam
                                                        isMine -> Icons.Filled.CallMade
                                                        else -> Icons.Filled.CallReceived
                                                    },
                                                    contentDescription = titleText,
                                                    tint = callBadgeTint,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = titleText,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isMissed) Color(0xFFE53935) else verde.textPrimary,
                                            )
                                            Text(
                                                text = subtitleText,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = verde.textSecondary,
                                            )
                                        }
                                    }
                                }

                                MessageType.SPLIT_BILL -> {
                                    val total = message.splitTotal ?: 0.0
                                    val count = message.memberUids.size.coerceAtLeast(1)
                                    val perPerson = total / count
                                    val paidCount = message.splitPaidUids.size
                                    val iPaid = currentUserId in message.splitPaidUids
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(verde.quotedBg)
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Filled.ReceiptLong,
                                                contentDescription = "Split bill",
                                                tint = accent,
                                                modifier = Modifier.size(22.dp),
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = message.text.ifBlank { "Split Bill" },
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = verde.textPrimary,
                                                )
                                                Text(
                                                    text = "Total $${"%.2f".format(total)} • $${"%.2f".format(perPerson)} each",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = accent,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                            }
                                        }
                                        LinearProgressIndicator(
                                            progress = { (paidCount.toFloat() / count.toFloat()).coerceIn(0f, 1f) },
                                            color = accent,
                                            trackColor = verde.textSecondary.copy(alpha = 0.2f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp)),
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "$paidCount of $count settled",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = verde.textSecondary,
                                            )
                                            OutlinedButton(
                                                onClick = onToggleSplitPaid,
                                                colors = ButtonDefaults.outlinedButtonColors(
                                                    containerColor = if (iPaid) accent.copy(alpha = 0.14f) else Color.Transparent,
                                                    contentColor = accent,
                                                ),
                                            ) {
                                                Text(
                                                    text = if (iPaid) "Paid ✓" else "Mark Paid",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            }
                                        }
                                    }
                                }

                                else -> {
                                    val styledMessageText = remember(message.text, accent, verde.linkBlue, currentUserDisplayName) {
                                        buildHighlightedMessageText(
                                            text = message.text,
                                            accent = accent,
                                            linkColor = verde.linkBlue,
                                            selfName = currentUserDisplayName,
                                        )
                                    }
                                    if (useInlineTextFooter) {
                                        Row(
                                            verticalAlignment = Alignment.Bottom,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            Text(
                                                text = styledMessageText,
                                                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 20.sp),
                                                color = verde.textPrimary,
                                                modifier = Modifier.padding(bottom = 1.dp),
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            ) {
                                                if (currentUserId in message.starredBy) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Star,
                                                        contentDescription = "Starred",
                                                        tint = verde.textSecondary,
                                                        modifier = Modifier.size(11.dp),
                                                    )
                                                }
                                                if (message.edited) {
                                                    Text(
                                                        text = "Edited",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontSize = 10.sp,
                                                        color = verde.textSecondary,
                                                    )
                                                }
                                                Text(
                                                    text = TimestampFormatter.formatMessageTime(message.createdAt),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontSize = 11.sp,
                                                    color = verde.textSecondary.copy(alpha = 0.85f),
                                                )
                                                MessageStatusTicks(
                                                    isSentByMe = isMine,
                                                    isReadByPeer = isReadByOthers,
                                                )
                                            }
                                        }
                                    } else {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            if (mentionsMe) {
                                                Text(
                                                    text = "@ Mentioned you",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = accent,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(accent.copy(alpha = 0.14f))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                                )
                                            }
                                            if (isVerdeAiMessage) {
                                                var previewPayload by remember(message.id) {
                                                    mutableStateOf<Pair<String, String>?>(null)
                                                }
                                                VerdeMarkdownContent(
                                                    text = message.text,
                                                    textColor = verde.textPrimary,
                                                    accentColor = accent,
                                                    onPreviewCode = { lang, code ->
                                                        previewPayload = lang to code
                                                    },
                                                )
                                                previewPayload?.let { (lang, code) ->
                                                    VerdeCodePreviewDialog(
                                                        language = lang,
                                                        code = code,
                                                        onDismiss = { previewPayload = null },
                                                    )
                                                }
                                            } else {
                                                Text(
                                                    text = styledMessageText,
                                                    style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 21.sp),
                                                    color = verde.textPrimary,
                                                    modifier = if (firstUrl != null) {
                                                        Modifier.clickable {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            runCatching { uriHandler.openUri(firstUrl) }
                                                        }
                                                    } else {
                                                        Modifier
                                                    },
                                                )
                                            }
                                            if (firstUrl != null) {
                                                LinkPreviewCard(
                                                    url = firstUrl,
                                                    accent = accent,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (!useInlineTextFooter) {
                        Spacer(Modifier.height(3.dp))

                        // Footer: Effect Badge + Star + Edited + Time + Ticks
                        Row(
                            modifier = Modifier
                                .align(Alignment.End)
                                .then(
                                    if (isFramelessSticker) {
                                        Modifier
                                            .padding(top = 2.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                if (verde.isDark) Color.Black.copy(alpha = 0.52f)
                                                else Color.White.copy(alpha = 0.84f)
                                            )
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    } else {
                                        Modifier
                                    }
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (!message.effect.isNullOrBlank() && !isVerdeAiMessage && !message.deletedForEveryone) {
                                val label = when (message.effect) {
                                    "CONFETTI" -> "🎉"
                                    "HEARTS" -> "❤️"
                                    "SPARKLES" -> "✨"
                                    else -> "✨"
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(accent.copy(alpha = 0.14f))
                                        .clickable { onReplayEffect(message.effect) }
                                        .padding(horizontal = 5.dp, vertical = 1.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = "Replay message effect",
                                        tint = accent,
                                        modifier = Modifier.size(11.dp),
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    Text(text = label, fontSize = 11.sp)
                                }
                            }
                            if (currentUserId in message.starredBy) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = "Starred",
                                    tint = verde.textSecondary,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                            if (message.edited && !message.deletedForEveryone) {
                                Text(
                                    text = "Edited",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = verde.textSecondary,
                                )
                            }
                            Text(
                                text = TimestampFormatter.formatMessageTime(message.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 11.sp,
                                color = verde.textSecondary.copy(alpha = 0.85f),
                            )
                            MessageStatusTicks(
                                isSentByMe = isMine && !message.deletedForEveryone,
                                isReadByPeer = isReadByOthers,
                            )
                        }
                    }
                    }
                    if (heartPopScale.value > 0.02f) {
                        Text(
                            text = "❤️",
                            fontSize = 36.sp,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .graphicsLayer {
                                    scaleX = heartPopScale.value
                                    scaleY = heartPopScale.value
                                    alpha = heartPopScale.value.coerceIn(0f, 1f)
                                },
                        )
                    }
                    }
                }
                if (isMine && !isFramelessSticker) {
                    Canvas(modifier = Modifier.size(width = 7.dp, height = 10.dp)) {
                        val path = Path().apply {
                            moveTo(0f, 0f)
                            lineTo(size.width, 0f)
                            quadraticTo(size.width * 0.35f, size.height * 0.35f, 0f, size.height)
                            close()
                        }
                        drawPath(path, color = bubbleColor)
                    }
                }
                if (!isMine && showInlineForwardButton) {
                    InlineForwardButton(
                        messageId = message.id,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onForwardClick()
                        },
                    )
                }
            }

            // Overlapping Reactions Pill
            if (message.reactions.isNotEmpty() && !message.deletedForEveryone) {
                val grouped = message.reactions.values.groupingBy { it }.eachCount()
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    shadowElevation = 1.5.dp,
                    modifier = Modifier
                        .offset(y = (-6).dp)
                        .border(0.5.dp, verde.divider, RoundedCornerShape(14.dp)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        grouped.forEach { (emoji, count) ->
                            Text(
                                text = if (count > 1) "$emoji $count" else emoji,
                                fontSize = 13.sp,
                                modifier = Modifier.clickable { onTapReactionPill(emoji) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InlineForwardButton(
    messageId: String,
    onClick: () -> Unit,
) {
    val verde = LocalVerdeColors.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("inline_forward_button_$messageId"),
    ) {
        Surface(
            color = if (verde.isDark) Color(0xFF1D2429).copy(alpha = 0.94f) else Color.Black.copy(alpha = 0.36f),
            shape = CircleShape,
            modifier = Modifier.size(32.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Forward,
                    contentDescription = "Forward message",
                    tint = Color.White,
                    modifier = Modifier.size(17.dp),
                )
            }
        }
    }
}

@Composable
private fun WhatsAppDownloadGateCard(
    message: ChatMessage,
    msgType: MessageType,
    downloadProgress: Float?,
    accent: Color,
    onDownloadClick: () -> Unit,
) {
    val verde = LocalVerdeColors.current
    val isPurgedUnavailable = message.mediaPurged &&
        message.mediaData.isNullOrBlank() &&
        message.isChunkedMedia()
    val cloudCleared = message.mediaPurged && message.mediaData.isNullOrBlank()
    val sizeLabel = remember(message.id, message.mediaSizeBytes, message.mediaData, message.text) {
        MediaHelper.estimateMediaSizeLabel(message)
    }
    val typeLabel = when (msgType) {
        MessageType.IMAGE -> "Photo"
        MessageType.VIDEO -> "Video • 0:${(message.mediaDurationSec ?: 0L).toString().padStart(2, '0')}"
        MessageType.AUDIO -> "Audio • 0:${(message.mediaDurationSec ?: 0L).toString().padStart(2, '0')}"
        MessageType.DOCUMENT -> message.mediaFileName?.takeIf { it.isNotBlank() } ?: message.text.ifBlank { "Document" }
        else -> "Media"
    }
    val typeIcon = when (msgType) {
        MessageType.IMAGE -> Icons.Filled.Image
        MessageType.VIDEO -> Icons.Filled.Videocam
        MessageType.AUDIO -> Icons.Filled.AudioFile
        else -> Icons.Filled.Description
    }

    val isVisual = msgType == MessageType.IMAGE || msgType == MessageType.VIDEO
    if (isVisual) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.linearGradient(
                        if (verde.isDark) listOf(Color(0xFF1A2832), Color(0xFF101C24))
                        else listOf(Color(0xFFD5E2E8), Color(0xFFC3D5DE)),
                    ),
                )
                .clickable(enabled = downloadProgress == null && !cloudCleared) { onDownloadClick() }
                .testTag("download_gate_${message.id}"),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = typeIcon,
                    contentDescription = typeLabel,
                    tint = if (verde.isDark) Color.White.copy(alpha = 0.5f) else Color(0xFF475569),
                    modifier = Modifier.size(34.dp),
                )
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(24.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        when {
                            downloadProgress != null -> {
                                CircularProgressIndicator(
                                    progress = { downloadProgress },
                                    color = accent,
                                    trackColor = Color.White.copy(alpha = 0.25f),
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = "Downloading ${(downloadProgress * 100).roundToInt()}%",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            cloudCleared && !isPurgedUnavailable -> {
                                Text(
                                    text = "Cleared from cloud",
                                    color = Color.White.copy(alpha = 0.85f),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                            cloudCleared -> {
                                Text(
                                    text = "Delivered & cleared from cloud",
                                    color = Color.White.copy(alpha = 0.85f),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                            else -> {
                                Icon(
                                    imageVector = Icons.Filled.Download,
                                    contentDescription = "Download media",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "$typeLabel • $sizeLabel",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(verde.quotedBg)
                .clickable(enabled = downloadProgress == null && !cloudCleared) { onDownloadClick() }
                .padding(horizontal = 10.dp, vertical = 10.dp)
                .testTag("download_gate_${message.id}"),
        ) {
            Surface(
                color = accent.copy(alpha = 0.16f),
                shape = CircleShape,
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (downloadProgress != null) {
                        CircularProgressIndicator(
                            progress = { downloadProgress },
                            color = accent,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(24.dp),
                        )
                    } else {
                        Icon(
                            imageVector = if (cloudCleared) typeIcon else Icons.Filled.Download,
                            contentDescription = if (cloudCleared) typeLabel else "Download $typeLabel",
                            tint = if (cloudCleared) verde.textSecondary else accent,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = typeLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = verde.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = when {
                        downloadProgress != null -> "Downloading ${(downloadProgress * 100).roundToInt()}%..."
                        cloudCleared -> "$sizeLabel • Cleared from cloud"
                        else -> "$sizeLabel • Tap to download"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = verde.textSecondary,
                )
            }
        }
    }
}

@Composable
fun TypingIndicatorBubble(
    modifier: Modifier = Modifier,
) {
    val verde = LocalVerdeColors.current
    val transition = rememberInfiniteTransition(label = "typingIndicator")
    val bubbleShape = RoundedCornerShape(
        topStart = 2.dp,
        topEnd = 14.dp,
        bottomStart = 14.dp,
        bottomEnd = 14.dp,
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag("typing_indicator_bubble"),
        contentAlignment = Alignment.CenterStart,
    ) {
        Surface(
            color = verde.incomingBubble,
            shape = bubbleShape,
            tonalElevation = 1.dp,
            shadowElevation = 0.8.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(3) { index ->
                    val progress by transition.animateFloat(
                        initialValue = 0f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(
                                durationMillis = 520,
                                easing = FastOutSlowInEasing,
                            ),
                            repeatMode = RepeatMode.Reverse,
                            initialStartOffset = androidx.compose.animation.core.StartOffset(index * 150),
                        ),
                        label = "typingDot_$index",
                    )
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .graphicsLayer {
                                translationY = -progress * 6f
                                alpha = 0.42f + 0.58f * progress
                                val s = 0.88f + 0.16f * progress
                                scaleX = s
                                scaleY = s
                            }
                            .clip(CircleShape)
                            .background(verde.accent.copy(alpha = 0.85f)),
                    )
                }
            }
        }
    }
}

private val messageUrlRegex = Regex("""https?://[^\s<>"')\]]+""")
private val messageMentionRegex = Regex("""(?<!\w)@[A-Za-z0-9_]+(?:\s[A-Za-z0-9_]+)?""")

private fun buildHighlightedMessageText(
    text: String,
    accent: Color,
    linkColor: Color,
    selfName: String,
): AnnotatedString {
    val trimmedSelf = selfName.trim()
    val selfFirstToken = trimmedSelf.substringBefore(' ')
    return buildAnnotatedString {
        append(text)
        messageUrlRegex.findAll(text).forEach { match ->
            addStyle(
                style = SpanStyle(
                    color = linkColor,
                    textDecoration = TextDecoration.Underline,
                    fontWeight = FontWeight.Medium,
                ),
                start = match.range.first,
                end = match.range.last + 1,
            )
            addStringAnnotation(
                tag = "URL",
                annotation = match.value,
                start = match.range.first,
                end = match.range.last + 1,
            )
        }
        val selfMatches = if (trimmedSelf.length >= 2) {
            Regex("""(?<!\w)@${Regex.escape(trimmedSelf)}(?!\w)""", RegexOption.IGNORE_CASE)
                .findAll(text)
                .map { it.range }
                .toList()
        } else {
            emptyList()
        }
        selfMatches.forEach { range ->
            addStyle(
                style = SpanStyle(
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    background = accent.copy(alpha = 0.16f),
                ),
                start = range.first,
                end = range.last + 1,
            )
        }
        messageMentionRegex.findAll(text).forEach { match ->
            val overlapsSelf = selfMatches.any { sr ->
                match.range.first <= sr.last && match.range.last >= sr.first
            }
            if (!overlapsSelf) {
                val tokenText = match.value.removePrefix("@")
                val firstWord = tokenText.substringBefore(' ')
                val isSelfToken = selfFirstToken.length >= 2 &&
                    firstWord.equals(selfFirstToken, ignoreCase = true)
                val endIdx = if (tokenText.contains(' ') && !isSelfToken) {
                    match.range.first + 1 + firstWord.length
                } else if (isSelfToken) {
                    match.range.first + 1 + firstWord.length
                } else {
                    match.range.last + 1
                }
                addStyle(
                    style = SpanStyle(
                        color = accent,
                        fontWeight = FontWeight.SemiBold,
                        background = if (isSelfToken) accent.copy(alpha = 0.16f) else Color.Transparent,
                    ),
                    start = match.range.first,
                    end = endIdx,
                )
            }
        }
    }
}

