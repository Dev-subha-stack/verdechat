package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ChatMessage
import com.example.data.MessageType
import com.example.ui.theme.AttachAudioColor
import com.example.ui.theme.AttachLocationColor
import com.example.ui.theme.EmeraldPrimary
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
    onTapMessage: () -> Unit,
    onLongPressMessage: () -> Unit,
    onSwipeReply: () -> Unit,
    onTapQuote: (String) -> Unit,
    onTapImage: (String) -> Unit,
    onToggleAudioPlay: () -> Unit,
    onCycleAudioSpeed: () -> Unit,
    onVotePoll: (Int) -> Unit,
    onTapReactionPill: (String) -> Unit,
    onToggleSplitPaid: () -> Unit = {},
    onTriggerBurnDelete: () -> Unit = {},
    onReplayEffect: (String) -> Unit = {},
) {
    val verde = LocalVerdeColors.current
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

    var dragOffsetX by remember(message.id) { mutableFloatStateOf(0f) }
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
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow,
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

    val bubbleShape = if (isMine) {
        RoundedCornerShape(topStart = 12.dp, topEnd = 2.dp, bottomStart = 12.dp, bottomEnd = 12.dp)
    } else {
        RoundedCornerShape(topStart = 2.dp, topEnd = 12.dp, bottomStart = 12.dp, bottomEnd = 12.dp)
    }

    val bubbleColor = if (isMine) verde.outgoingBubble else verde.incomingBubble
    val isReadByOthers = message.readBy.any { it != currentUserId } || message.memberUids.size <= 1

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isSelected) EmeraldPrimary.copy(alpha = 0.22f) else Color.Transparent)
            .pointerInput(message.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragOffsetX > 72f) onSwipeReply()
                        dragOffsetX = 0f
                    },
                    onDragCancel = { dragOffsetX = 0f },
                    onHorizontalDrag = { _, dragAmount ->
                        val next = (dragOffsetX + dragAmount).coerceIn(0f, 120f)
                        dragOffsetX = next
                    },
                )
            }
            .padding(horizontal = 10.dp, vertical = 3.dp),
        contentAlignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        if (animatedOffset > 6f) {
            val replyProgress = (animatedOffset / 72f).coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 6.dp)
                    .size(30.dp)
                    .graphicsLayer {
                        scaleX = 0.6f + 0.4f * replyProgress
                        scaleY = 0.6f + 0.4f * replyProgress
                        alpha = replyProgress
                    }
                    .clip(CircleShape)
                    .background(EmeraldPrimary.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Reply,
                    contentDescription = "Swipe to reply",
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(18.dp),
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
            Surface(
                color = bubbleColor,
                shape = bubbleShape,
                tonalElevation = 1.dp,
                shadowElevation = 0.8.dp,
                modifier = Modifier
                    .widthIn(min = 96.dp, max = 308.dp)
                    .clip(bubbleShape)
                    .combinedClickable(
                        onClick = onTapMessage,
                        onLongClick = onLongPressMessage,
                    ),
            ) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                    if (isGroup && !isMine && !message.deletedForEveryone) {
                        Text(
                            text = message.senderName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = EmeraldPrimary,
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
                                    color = EmeraldPrimary,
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

                        when (msgType) {
                            MessageType.IMAGE -> {
                                if (!message.mediaData.isNullOrBlank()) {
                                    Base64Image(
                                        dataUrl = message.mediaData,
                                        contentDescription = "Shared photo",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(200.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onTapImage(message.mediaData) },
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

                            MessageType.AUDIO -> {
                                val bars = message.waveform ?: listOf(22L, 48L, 76L, 35L, 84L, 60L, 40L, 72L, 52L, 30L, 66L, 44L)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    IconButton(
                                        onClick = onToggleAudioPlay,
                                    ) {
                                        Icon(
                                            imageVector = if (isPlayingAudio) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = if (isPlayingAudio) "Pause voice note" else "Play voice note",
                                            tint = EmeraldPrimary,
                                            modifier = Modifier.size(28.dp),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(26.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            bars.take(24).forEachIndexed { idx, amp ->
                                                val fraction = idx.toFloat() / bars.take(24).size.coerceAtLeast(1)
                                                val active = isPlayingAudio && fraction <= audioProgress
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height((amp.coerceIn(15L, 100L) * 0.24f).dp)
                                                        .clip(RoundedCornerShape(2.dp))
                                                        .background(
                                                            if (active) EmeraldPrimary
                                                            else verde.textSecondary.copy(alpha = 0.45f)
                                                        ),
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            val secs = message.mediaDurationSec ?: 0L
                                            Text(
                                                text = "0:${secs.toString().padStart(2, '0')}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = verde.textSecondary,
                                            )
                                            if (isPlayingAudio) {
                                                Text(
                                                    text = "${audioSpeed}x",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = EmeraldPrimary,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .clickable { onCycleAudioSpeed() }
                                                        .padding(horizontal = 4.dp, vertical = 1.dp),
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(EmeraldPrimary.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Mic,
                                            contentDescription = null,
                                            tint = EmeraldPrimary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }

                            MessageType.POLL -> {
                                val options = message.pollOptions.orEmpty()
                                val votes = message.pollVotes.orEmpty()
                                val totalVotes = votes.size.coerceAtLeast(1)
                                val myVote = votes[currentUserId]?.toIntOrNull()
                                Text(
                                    text = message.pollQuestion ?: message.text,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = verde.textPrimary,
                                )
                                Spacer(Modifier.height(8.dp))
                                options.forEachIndexed { idx, opt ->
                                    val count = votes.values.count { it == idx.toString() }
                                    val selectedOption = myVote == idx
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onVotePoll(idx) }
                                            .padding(vertical = 5.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = if (selectedOption) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                                                contentDescription = null,
                                                tint = if (selectedOption) EmeraldPrimary else verde.textSecondary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = opt,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = verde.textPrimary,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                text = count.toString(),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = verde.textSecondary,
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        LinearProgressIndicator(
                                            progress = { if (votes.isEmpty()) 0f else count.toFloat() / totalVotes.toFloat() },
                                            color = EmeraldPrimary,
                                            trackColor = verde.textSecondary.copy(alpha = 0.2f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp)),
                                        )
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
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(30.dp),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = message.text.ifBlank { "Document.pdf" },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = verde.textPrimary,
                                        )
                                        Text(
                                            text = "Shared document",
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
                                            tint = EmeraldPrimary,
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
                                                color = EmeraldPrimary,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                    }
                                    LinearProgressIndicator(
                                        progress = { (paidCount.toFloat() / count.toFloat()).coerceIn(0f, 1f) },
                                        color = EmeraldPrimary,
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
                                                containerColor = if (iPaid) EmeraldPrimary.copy(alpha = 0.14f) else Color.Transparent,
                                                contentColor = EmeraldPrimary,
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
                                Text(
                                    text = message.text,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = verde.textPrimary,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(3.dp))

                    // Footer: Effect Badge + Star + Edited + Time + Ticks
                    Row(
                        modifier = Modifier.align(Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (!message.effect.isNullOrBlank() && !message.deletedForEveryone) {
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
                                    .background(EmeraldPrimary.copy(alpha = 0.14f))
                                    .clickable { onReplayEffect(message.effect) }
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = "Replay message effect",
                                    tint = EmeraldPrimary,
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
                            color = verde.textSecondary,
                        )
                        MessageStatusTicks(
                            isSentByMe = isMine && !message.deletedForEveryone,
                            isReadByPeer = isReadByOthers,
                        )
                    }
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
