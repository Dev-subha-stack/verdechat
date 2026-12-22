package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class WallpaperCategory(val label: String) {
    PATTERNS("Patterns"),
    SOLID("Solid Colors"),
    GRADIENTS("Gradients"),
    PHOTO("Photo"),
}

data class WallpaperPresetOption(
    val id: String,
    val label: String,
    val category: WallpaperCategory,
)

data class SolidWallpaperOption(
    val hex: String,
    val label: String,
    val color: Color,
    val isLight: Boolean,
) {
    val solidId: String get() = "solid:$hex"
    val doodleId: String get() = "color:$hex"
}

object WallpaperCatalog {
    val patternPresets = listOf(
        WallpaperPresetOption("doodle", "Classic Doodle", WallpaperCategory.PATTERNS),
        WallpaperPresetOption("pattern:grid", "Soft Grid", WallpaperCategory.PATTERNS),
        WallpaperPresetOption("pattern:dots", "Polka Dots", WallpaperCategory.PATTERNS),
        WallpaperPresetOption("pattern:diamonds", "Diamonds", WallpaperCategory.PATTERNS),
        WallpaperPresetOption("pattern:waves", "Ocean Waves", WallpaperCategory.PATTERNS),
        WallpaperPresetOption("pattern:stripes", "Diagonal", WallpaperCategory.PATTERNS),
        WallpaperPresetOption("pattern:hex", "Honeycomb", WallpaperCategory.PATTERNS),
        WallpaperPresetOption("pattern:stars", "Starry Rings", WallpaperCategory.PATTERNS),
    )

    val gradientPresets = listOf(
        WallpaperPresetOption("mint", "Emerald Mint", WallpaperCategory.GRADIENTS),
        WallpaperPresetOption("ocean", "Ocean Slate", WallpaperCategory.GRADIENTS),
        WallpaperPresetOption("sunset", "Warm Sunset", WallpaperCategory.GRADIENTS),
        WallpaperPresetOption("aurora", "Aurora Teal", WallpaperCategory.GRADIENTS),
        WallpaperPresetOption("lavender", "Lavender Mist", WallpaperCategory.GRADIENTS),
        WallpaperPresetOption("sand", "Desert Sand", WallpaperCategory.GRADIENTS),
        WallpaperPresetOption("midnight", "Midnight OLED", WallpaperCategory.GRADIENTS),
    )

    val solidColors = listOf(
        SolidWallpaperOption("FF11392D", "Deep Emerald", Color(0xFF11392D), isLight = false),
        SolidWallpaperOption("FF0F2942", "Navy Slate", Color(0xFF0F2942), isLight = false),
        SolidWallpaperOption("FF2D1B46", "Royal Plum", Color(0xFF2D1B46), isLight = false),
        SolidWallpaperOption("FF421927", "Burgundy", Color(0xFF421927), isLight = false),
        SolidWallpaperOption("FF3A2A14", "Espresso", Color(0xFF3A2A14), isLight = false),
        SolidWallpaperOption("FF1B242B", "Charcoal", Color(0xFF1B242B), isLight = false),
        SolidWallpaperOption("FF0D0F12", "True Dark", Color(0xFF0D0F12), isLight = false),
        SolidWallpaperOption("FFE8F5E9", "Soft Sage", Color(0xFFE8F5E9), isLight = true),
        SolidWallpaperOption("FFE3F2FD", "Sky Tint", Color(0xFFE3F2FD), isLight = true),
        SolidWallpaperOption("FFF3E5F5", "Soft Lilac", Color(0xFFF3E5F5), isLight = true),
        SolidWallpaperOption("FFFFF3E0", "Warm Cream", Color(0xFFFFF3E0), isLight = true),
        SolidWallpaperOption("FFFFEBEE", "Blush Rose", Color(0xFFFFEBEE), isLight = true),
        SolidWallpaperOption("FFECEFF1", "Cool Mist", Color(0xFFECEFF1), isLight = true),
        SolidWallpaperOption("FFF5F0E6", "Paper Linen", Color(0xFFF5F0E6), isLight = true),
    )

    fun parseHexColor(wallpaperId: String): Color? {
        val raw = when {
            wallpaperId.startsWith("solid:") -> wallpaperId.removePrefix("solid:")
            wallpaperId.startsWith("color:") -> wallpaperId.removePrefix("color:")
            else -> return null
        }
        return raw.toLongOrNull(16)?.let { Color(it) }
    }

    fun isSolidOrTintedColor(wallpaperId: String): Boolean =
        wallpaperId.startsWith("solid:") || wallpaperId.startsWith("color:")

    fun extractHex(wallpaperId: String): String? = when {
        wallpaperId.startsWith("solid:") -> wallpaperId.removePrefix("solid:")
        wallpaperId.startsWith("color:") -> wallpaperId.removePrefix("color:")
        else -> null
    }

    fun categoryFor(wallpaperId: String): WallpaperCategory = when {
        wallpaperId == "custom_photo" -> WallpaperCategory.PHOTO
        isSolidOrTintedColor(wallpaperId) -> WallpaperCategory.SOLID
        gradientPresets.any { it.id == wallpaperId } -> WallpaperCategory.GRADIENTS
        else -> WallpaperCategory.PATTERNS
    }

    fun displayLabel(wallpaperId: String): String {
        if (wallpaperId == "custom_photo") return "Custom Photo"
        patternPresets.firstOrNull { it.id == wallpaperId }?.let { return it.label }
        gradientPresets.firstOrNull { it.id == wallpaperId }?.let { return it.label }
        val hex = extractHex(wallpaperId)
        if (hex != null) {
            val match = solidColors.firstOrNull { it.hex.equals(hex, ignoreCase = true) }
            val isPatterned = wallpaperId.startsWith("color:")
            return when {
                match != null && isPatterned -> "${match.label} (Pattern)"
                match != null -> "Solid ${match.label}"
                isPatterned -> "Tinted Pattern"
                else -> "Solid Color"
            }
        }
        return wallpaperId.replaceFirstChar { it.uppercase() }
    }
}

@Composable
fun WallpaperPatternCanvas(
    patternId: String,
    isDark: Boolean,
    modifier: Modifier = Modifier,
) {
    val (bgColor, strokeColor) = when (patternId) {
        "pattern:grid" -> if (isDark) {
            Color(0xFF0C1816) to Color(0xFF2B524A).copy(alpha = 0.42f)
        } else {
            Color(0xFFEAF3EF) to Color(0xFF6B9E8E).copy(alpha = 0.28f)
        }
        "pattern:dots" -> if (isDark) {
            Color(0xFF0E1620) to Color(0xFF4F7EA8).copy(alpha = 0.34f)
        } else {
            Color(0xFFEDF4FA) to Color(0xFF4A7FB0).copy(alpha = 0.22f)
        }
        "pattern:diamonds" -> if (isDark) {
            Color(0xFF141122) to Color(0xFF7B66B8).copy(alpha = 0.34f)
        } else {
            Color(0xFFF3EEFA) to Color(0xFF7C63BA).copy(alpha = 0.20f)
        }
        "pattern:waves" -> if (isDark) {
            Color(0xFF091B24) to Color(0xFF398C9B).copy(alpha = 0.34f)
        } else {
            Color(0xFFE6F4F6) to Color(0xFF2E8594).copy(alpha = 0.20f)
        }
        "pattern:stripes" -> if (isDark) {
            Color(0xFF161311) to Color(0xFF9C8464).copy(alpha = 0.25f)
        } else {
            Color(0xFFF6F1E7) to Color(0xFF9C825F).copy(alpha = 0.18f)
        }
        "pattern:hex" -> if (isDark) {
            Color(0xFF091916) to Color(0xFF2F856B).copy(alpha = 0.34f)
        } else {
            Color(0xFFE8F5EE) to Color(0xFF2E7D63).copy(alpha = 0.20f)
        }
        "pattern:stars" -> if (isDark) {
            Color(0xFF0D1120) to Color(0xFF7E97C9).copy(alpha = 0.36f)
        } else {
            Color(0xFFF1F3FA) to Color(0xFF5D76A8).copy(alpha = 0.22f)
        }
        else -> if (isDark) {
            Color(0xFF0B141A) to Color.White.copy(alpha = 0.08f)
        } else {
            Color(0xFFEFEAE2) to Color(0xFF8C7E6A).copy(alpha = 0.16f)
        }
    }

    Canvas(
        modifier = modifier.background(bgColor),
    ) {
        when (patternId) {
            "pattern:grid" -> drawGridPattern(strokeColor)
            "pattern:dots" -> drawDotPattern(strokeColor)
            "pattern:diamonds" -> drawDiamondPattern(strokeColor)
            "pattern:waves" -> drawWavePattern(strokeColor)
            "pattern:stripes" -> drawStripePattern(strokeColor)
            "pattern:hex" -> drawHexPattern(strokeColor)
            "pattern:stars" -> drawStarRingPattern(strokeColor)
            else -> drawGridPattern(strokeColor)
        }
    }
}

private fun DrawScope.drawGridPattern(color: Color) {
    val step = 28.dp.toPx()
    val stroke = 1.dp.toPx()
    var x = 0f
    while (x <= size.width) {
        drawLine(color = color, start = Offset(x, 0f), end = Offset(x, size.height), strokeWidth = stroke)
        x += step
    }
    var y = 0f
    while (y <= size.height) {
        drawLine(color = color, start = Offset(0f, y), end = Offset(size.width, y), strokeWidth = stroke)
        y += step
    }
    // Subtle intersection dots for architectural polish
    val dotRadius = 1.6.dp.toPx()
    var gy = 0f
    while (gy <= size.height) {
        var gx = 0f
        while (gx <= size.width) {
            drawCircle(color = color, radius = dotRadius, center = Offset(gx, gy))
            gx += step
        }
        gy += step
    }
}

private fun DrawScope.drawDotPattern(color: Color) {
    val stepX = 24.dp.toPx()
    val stepY = 22.dp.toPx()
    val largeRadius = 2.6.dp.toPx()
    val smallRadius = 1.4.dp.toPx()
    var row = 0
    var y = stepY * 0.5f
    while (y <= size.height + stepY) {
        val offsetX = if (row % 2 == 0) 0f else stepX * 0.5f
        var x = offsetX
        var col = 0
        while (x <= size.width + stepX) {
            drawCircle(
                color = color,
                radius = if ((row + col) % 2 == 0) largeRadius else smallRadius,
                center = Offset(x, y),
            )
            x += stepX
            col++
        }
        y += stepY
        row++
    }
}

private fun DrawScope.drawDiamondPattern(color: Color) {
    val cell = 30.dp.toPx()
    val half = cell * 0.5f
    val stroke = Stroke(width = 1.1.dp.toPx())
    val path = Path()
    var y = -cell
    while (y <= size.height + cell) {
        var x = -cell
        while (x <= size.width + cell) {
            path.reset()
            path.moveTo(x + half, y)
            path.lineTo(x + cell, y + half)
            path.lineTo(x + half, y + cell)
            path.lineTo(x, y + half)
            path.close()
            drawPath(path = path, color = color, style = stroke)
            x += cell
        }
        y += cell
    }
}

private fun DrawScope.drawWavePattern(color: Color) {
    val rowStep = 26.dp.toPx()
    val amplitude = 5.dp.toPx()
    val waveLength = 52.dp.toPx()
    val stroke = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
    val path = Path()
    var y = 0f
    var row = 0
    while (y <= size.height + rowStep) {
        path.reset()
        val phaseShift = if (row % 2 == 0) 0f else waveLength * 0.5f
        var x = -waveLength
        var first = true
        while (x <= size.width + waveLength) {
            val wy = y + sin(((x + phaseShift) / waveLength) * 2f * PI.toFloat()) * amplitude
            if (first) {
                path.moveTo(x, wy)
                first = false
            } else {
                path.lineTo(x, wy)
            }
            x += 6.dp.toPx()
        }
        drawPath(path = path, color = color, style = stroke)
        y += rowStep
        row++
    }
}

private fun DrawScope.drawStripePattern(color: Color) {
    val step = 18.dp.toPx()
    val stroke = 1.6.dp.toPx()
    var startX = -size.height
    while (startX <= size.width + size.height) {
        drawLine(
            color = color,
            start = Offset(startX, 0f),
            end = Offset(startX + size.height, size.height),
            strokeWidth = stroke,
        )
        startX += step
    }
}

private fun DrawScope.drawHexPattern(color: Color) {
    val radius = 16.dp.toPx()
    val dx = radius * 1.5f
    val dy = radius * kotlin.math.sqrt(3f)
    val stroke = Stroke(width = 1.1.dp.toPx())
    val path = Path()
    var col = 0
    var x = -radius
    while (x <= size.width + radius * 2) {
        val offsetY = if (col % 2 == 0) 0f else dy * 0.5f
        var y = -radius + offsetY
        while (y <= size.height + dy) {
            path.reset()
            for (i in 0 until 6) {
                val angle = (PI / 3.0) * i
                val px = x + radius * cos(angle).toFloat()
                val py = y + radius * sin(angle).toFloat()
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
            drawPath(path = path, color = color, style = stroke)
            y += dy
        }
        x += dx
        col++
    }
}

private fun DrawScope.drawStarRingPattern(color: Color) {
    val step = 42.dp.toPx()
    val ringStroke = Stroke(width = 1.dp.toPx())
    val crossArm = 3.5.dp.toPx()
    val strokeWidth = 1.2.dp.toPx()
    var row = 0
    var y = step * 0.45f
    while (y <= size.height + step) {
        val xOffset = if (row % 2 == 0) 0f else step * 0.5f
        var x = xOffset + step * 0.3f
        var col = 0
        while (x <= size.width + step) {
            if ((row + col) % 2 == 0) {
                // Crisp 4-point sparkle
                drawLine(color, Offset(x - crossArm, y), Offset(x + crossArm, y), strokeWidth, StrokeCap.Round)
                drawLine(color, Offset(x, y - crossArm), Offset(x, y + crossArm), strokeWidth, StrokeCap.Round)
                drawCircle(color = color, radius = 1.5.dp.toPx(), center = Offset(x, y))
            } else {
                // Minimal ring
                drawCircle(color = color, radius = 4.2.dp.toPx(), center = Offset(x, y), style = ringStroke)
            }
            x += step
            col++
        }
        y += step
        row++
    }
}
