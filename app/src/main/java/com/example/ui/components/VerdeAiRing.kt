package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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
 * Signature rotating sweep-gradient ring representing VerdeAI (Meta AI-inspired).
 */
@Composable
fun VerdeAiRing(
    size: Dp = 28.dp,
    strokeWidth: Dp = 4.dp,
    isThinking: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "verdeAiRing")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isThinking) 1200 else 5500,
                easing = LinearEasing,
            ),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ringAngle",
    )
    val glowPulse by infiniteTransition.animateFloat(
        initialValue = if (isThinking) 0.25f else 0.12f,
        targetValue = if (isThinking) 0.55f else 0.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isThinking) 700 else 2200),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ringGlow",
    )

    Canvas(modifier = modifier.size(size)) {
        val strokePx = strokeWidth.toPx()
        val radius = (this.size.minDimension - strokePx) / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)

        // Subtle ambient inner glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF00E676).copy(alpha = glowPulse),
                    Color(0xFF00B8D4).copy(alpha = glowPulse * 0.4f),
                    Color.Transparent,
                ),
                center = center,
                radius = radius + strokePx,
            ),
            radius = radius + strokePx * 0.8f,
            center = center,
        )

        rotate(degrees = angle, pivot = center) {
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = VerdeRingColors,
                    center = center,
                ),
                radius = radius,
                center = center,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
        }
    }
}
