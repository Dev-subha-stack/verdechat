package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.sin
import kotlin.random.Random

private data class ParticleSpec(
    val xFraction: Float,
    val startYOffset: Float,
    val speed: Float,
    val sizeDp: Float,
    val driftAmplitude: Float,
    val driftPhase: Float,
    val rotationSpeed: Float,
    val color: Color,
)

@Composable
fun EffectParticlesOverlay(
    effectType: String?,
    triggerKey: Int,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (effectType.isNullOrBlank() || triggerKey == 0) return

    val particles = remember(effectType, triggerKey) {
        val rng = Random(triggerKey * 31 + effectType.hashCode())
        val palette = when (effectType) {
            "HEARTS" -> listOf(
                Color(0xFFE91E63),
                Color(0xFFFF4081),
                Color(0xFFF44336),
                Color(0xFFFF80AB),
            )
            "SPARKLES" -> listOf(
                Color(0xFFFFD54F),
                Color(0xFFFFCA28),
                Color(0xFF00E5FF),
                Color(0xFFFFFFFF),
            )
            else -> listOf(
                Color(0xFF00A884),
                Color(0xFFFFC107),
                Color(0xFFE91E63),
                Color(0xFF2196F3),
                Color(0xFF9C27B0),
                Color(0xFFFF5722),
            )
        }
        List(38) {
            ParticleSpec(
                xFraction = rng.nextFloat().coerceIn(0.05f, 0.95f),
                startYOffset = rng.nextFloat() * 0.35f,
                speed = 0.85f + rng.nextFloat() * 0.7f,
                sizeDp = 7f + rng.nextFloat() * 9f,
                driftAmplitude = 18f + rng.nextFloat() * 30f,
                driftPhase = rng.nextFloat() * 6.28f,
                rotationSpeed = (rng.nextFloat() - 0.5f) * 360f,
                color = palette[it % palette.size],
            )
        }
    }

    var targetProgress by remember(triggerKey) { mutableFloatStateOf(0f) }
    val progress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 2200, easing = LinearEasing),
        label = "effectParticles",
    )

    LaunchedEffect(triggerKey) {
        targetProgress = 1f
        kotlinx.coroutines.delay(2250L)
        onFinished()
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        particles.forEach { p ->
            val t = ((progress * p.speed) - p.startYOffset * 0.4f).coerceIn(0f, 1.2f)
            if (t <= 0f || t > 1.08f) return@forEach
            val alpha = (1f - (t - 0.75f).coerceAtLeast(0f) / 0.33f).coerceIn(0f, 1f)
            val cx = (p.xFraction * w) + sin(t * 7f + p.driftPhase) * p.driftAmplitude
            val cy = if (effectType == "HEARTS") {
                h * (0.95f - t * 0.95f)
            } else {
                (-40f + t * (h + 80f))
            }
            val pxSize = p.sizeDp * density
            val c = p.color.copy(alpha = alpha)

            when (effectType) {
                "HEARTS" -> {
                    val path = Path().apply {
                        moveTo(cx, cy + pxSize * 0.35f)
                        cubicTo(
                            cx - pxSize * 0.6f, cy - pxSize * 0.25f,
                            cx - pxSize * 0.55f, cy - pxSize * 0.85f,
                            cx, cy - pxSize * 0.35f,
                        )
                        cubicTo(
                            cx + pxSize * 0.55f, cy - pxSize * 0.85f,
                            cx + pxSize * 0.6f, cy - pxSize * 0.25f,
                            cx, cy + pxSize * 0.35f,
                        )
                        close()
                    }
                    drawPath(path, color = c)
                }
                "SPARKLES" -> {
                    rotate(degrees = t * p.rotationSpeed, pivot = Offset(cx, cy)) {
                        drawLine(
                            color = c,
                            start = Offset(cx - pxSize * 0.5f, cy),
                            end = Offset(cx + pxSize * 0.5f, cy),
                            strokeWidth = 3f,
                        )
                        drawLine(
                            color = c,
                            start = Offset(cx, cy - pxSize * 0.5f),
                            end = Offset(cx, cy + pxSize * 0.5f),
                            strokeWidth = 3f,
                        )
                    }
                }
                else -> {
                    rotate(degrees = t * p.rotationSpeed, pivot = Offset(cx, cy)) {
                        drawRect(
                            color = c,
                            topLeft = Offset(cx - pxSize * 0.5f, cy - pxSize * 0.3f),
                            size = Size(pxSize, pxSize * 0.6f),
                        )
                    }
                }
            }
        }
    }
}
