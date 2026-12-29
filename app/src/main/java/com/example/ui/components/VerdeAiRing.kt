package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val VerdeRingColors = listOf(
    Color(0xFF00E676),
    Color(0xFF00BFA5),
    Color(0xFF00B8D4),
    Color(0xFF40C4FF),
    Color(0xFF69F0AE),
    Color(0xFF00A884),
    Color(0xFF00E676),
)

/**
 * Signature sweep-gradient ring representing VerdeAI.
 * Draws statically with cached brushes when idle to avoid constant GPU/CPU wakeups on low-end devices,
 * and animates smoothly via GPU rotation only when [isThinking] is true.
 */
@Composable
fun VerdeAiRing(
    size: Dp = 28.dp,
    strokeWidth: Dp = 4.dp,
    isThinking: Boolean = false,
    modifier: Modifier = Modifier,
) {
    if (!isThinking) {
        Spacer(
            modifier = modifier
                .size(size)
                .drawWithCache {
                    val strokePx = strokeWidth.toPx()
                    val radius = (this.size.minDimension - strokePx) / 2f
                    val center = Offset(this.size.width / 2f, this.size.height / 2f)
                    val glowBrush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF00E676).copy(alpha = 0.16f),
                            Color(0xFF00B8D4).copy(alpha = 0.06f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = radius + strokePx,
                    )
                    val ringBrush = Brush.sweepGradient(
                        colors = VerdeRingColors,
                        center = center,
                    )
                    val strokeStyle = Stroke(width = strokePx, cap = StrokeCap.Round)
                    onDrawBehind {
                        drawCircle(
                            brush = glowBrush,
                            radius = radius + strokePx * 0.8f,
                            center = center,
                        )
                        drawCircle(
                            brush = ringBrush,
                            radius = radius,
                            center = center,
                            style = strokeStyle,
                        )
                    }
                },
        )
        return
    }

    val infiniteTransition = rememberInfiniteTransition(label = "verdeAiRing")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ringAngle",
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ringGlow",
    )

    Spacer(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val strokePx = strokeWidth.toPx()
                val radius = (this.size.minDimension - strokePx) / 2f
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val ringBrush = Brush.sweepGradient(
                    colors = VerdeRingColors,
                    center = center,
                )
                val glowBrush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF00E676),
                        Color(0xFF00B8D4).copy(alpha = 0.4f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = radius + strokePx,
                )
                val strokeStyle = Stroke(width = strokePx, cap = StrokeCap.Round)
                onDrawBehind {
                    drawCircle(
                        brush = glowBrush,
                        radius = radius + strokePx * 0.8f,
                        center = center,
                        alpha = glowPulse,
                    )
                    rotate(degrees = angle, pivot = center) {
                        drawCircle(
                            brush = ringBrush,
                            radius = radius,
                            center = center,
                            style = strokeStyle,
                        )
                    }
                }
            },
    )
}
