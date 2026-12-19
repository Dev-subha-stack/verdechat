package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class AccentThemePalette(
    val id: String,
    val label: String,
    val primary: Color,
    val darkPrimary: Color,
    val deepPrimary: Color,
    val lightOutgoingBubble: Color,
    val darkOutgoingBubble: Color,
    val chipBgLight: Color,
    val chipBgDark: Color,
    val chipTextLight: Color,
    val chipTextDark: Color,
) {
    EMERALD(
        id = "emerald",
        label = "Emerald",
        primary = Color(0xFF00A884),
        darkPrimary = Color(0xFF008069),
        deepPrimary = Color(0xFF075E54),
        lightOutgoingBubble = Color(0xFFD9FDD3),
        darkOutgoingBubble = Color(0xFF005C4B),
        chipBgLight = Color(0xFFD8FDD2),
        chipBgDark = Color(0xFF0A332C),
        chipTextLight = Color(0xFF008069),
        chipTextDark = Color(0xFF25D366),
    ),
    OCEAN(
        id = "ocean",
        label = "Ocean Blue",
        primary = Color(0xFF0284C7),
        darkPrimary = Color(0xFF0369A1),
        deepPrimary = Color(0xFF0C4A6E),
        lightOutgoingBubble = Color(0xFFD6F0FF),
        darkOutgoingBubble = Color(0xFF0D3B5E),
        chipBgLight = Color(0xFFD6F0FF),
        chipBgDark = Color(0xFF0D2D46),
        chipTextLight = Color(0xFF0369A1),
        chipTextDark = Color(0xFF38BDF8),
    ),
    VIOLET(
        id = "violet",
        label = "Violet Dusk",
        primary = Color(0xFF7C3AED),
        darkPrimary = Color(0xFF6D28D9),
        deepPrimary = Color(0xFF4C1D95),
        lightOutgoingBubble = Color(0xFFEDE5FF),
        darkOutgoingBubble = Color(0xFF3B1E6D),
        chipBgLight = Color(0xFFEDE5FF),
        chipBgDark = Color(0xFF2B1650),
        chipTextLight = Color(0xFF6D28D9),
        chipTextDark = Color(0xFFA78BFA),
    ),
    ROSE(
        id = "rose",
        label = "Rose Coral",
        primary = Color(0xFFE11D48),
        darkPrimary = Color(0xFFBE123C),
        deepPrimary = Color(0xFF881337),
        lightOutgoingBubble = Color(0xFFFFE1EA),
        darkOutgoingBubble = Color(0xFF5C142B),
        chipBgLight = Color(0xFFFFE1EA),
        chipBgDark = Color(0xFF451020),
        chipTextLight = Color(0xFFBE123C),
        chipTextDark = Color(0xFFFB7185),
    ),
    AMBER(
        id = "amber",
        label = "Amber Gold",
        primary = Color(0xFFD97706),
        darkPrimary = Color(0xFFB45309),
        deepPrimary = Color(0xFF78350F),
        lightOutgoingBubble = Color(0xFFFEF1D0),
        darkOutgoingBubble = Color(0xFF57370A),
        chipBgLight = Color(0xFFFEF1D0),
        chipBgDark = Color(0xFF3E2708),
        chipTextLight = Color(0xFFB45309),
        chipTextDark = Color(0xFFFBBF24),
    ),
    SLATE(
        id = "slate",
        label = "Nordic Slate",
        primary = Color(0xFF475569),
        darkPrimary = Color(0xFF334155),
        deepPrimary = Color(0xFF1E293B),
        lightOutgoingBubble = Color(0xFFE2E8F0),
        darkOutgoingBubble = Color(0xFF273446),
        chipBgLight = Color(0xFFE2E8F0),
        chipBgDark = Color(0xFF1E293B),
        chipTextLight = Color(0xFF334155),
        chipTextDark = Color(0xFF94A3B8),
    );

    companion object {
        fun fromId(id: String?): AccentThemePalette =
            entries.firstOrNull { it.id == id } ?: EMERALD
    }
}

data class VerdeChatColors(
    val isDark: Boolean,
    val accent: Color,
    val chatBackground: Color,
    val outgoingBubble: Color,
    val incomingBubble: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val divider: Color,
    val composerBackground: Color,
    val chipSelectedBg: Color,
    val chipSelectedText: Color,
    val chipUnselectedBg: Color,
    val quotedBar: Color,
    val quotedBg: Color,
    val datePillBg: Color,
    val topBarContainer: Color,
    val navBarContainer: Color,
)

private fun buildLightVerdeColors(palette: AccentThemePalette) = VerdeChatColors(
    isDark = false,
    accent = palette.primary,
    chatBackground = LightChatWallpaperBg,
    outgoingBubble = palette.lightOutgoingBubble,
    incomingBubble = LightIncomingBubble,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    divider = LightDivider,
    composerBackground = LightSurface,
    chipSelectedBg = palette.chipBgLight,
    chipSelectedText = palette.chipTextLight,
    chipUnselectedBg = Color(0xFFF0F2F5),
    quotedBar = palette.primary,
    quotedBg = Color(0x14000000),
    datePillBg = Color(0xFFF7F8FA),
    topBarContainer = LightBackground,
    navBarContainer = LightBackground,
)

private fun buildDarkVerdeColors(palette: AccentThemePalette) = VerdeChatColors(
    isDark = true,
    accent = palette.primary,
    chatBackground = DarkChatWallpaperBg,
    outgoingBubble = palette.darkOutgoingBubble,
    incomingBubble = DarkIncomingBubble,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    divider = DarkDivider,
    composerBackground = DarkSurfaceVariant,
    chipSelectedBg = palette.chipBgDark,
    chipSelectedText = palette.chipTextDark,
    chipUnselectedBg = DarkSurfaceVariant,
    quotedBar = palette.primary,
    quotedBg = Color(0x28000000),
    datePillBg = Color(0xFF182229),
    topBarContainer = DarkSurface,
    navBarContainer = DarkSurface,
)

val LocalVerdeColors = staticCompositionLocalOf { buildLightVerdeColors(AccentThemePalette.EMERALD) }

private fun buildLightColorScheme(palette: AccentThemePalette) = lightColorScheme(
    primary = palette.primary,
    onPrimary = Color.White,
    primaryContainer = palette.chipBgLight,
    onPrimaryContainer = palette.deepPrimary,
    secondary = palette.darkPrimary,
    onSecondary = Color.White,
    secondaryContainer = palette.lightOutgoingBubble,
    onSecondaryContainer = palette.deepPrimary,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightDivider,
    error = MissedCallRed,
)

private fun buildDarkColorScheme(palette: AccentThemePalette) = darkColorScheme(
    primary = palette.primary,
    onPrimary = Color.White,
    primaryContainer = palette.darkOutgoingBubble,
    onPrimaryContainer = palette.lightOutgoingBubble,
    secondary = palette.primary,
    onSecondary = Color.White,
    secondaryContainer = palette.chipBgDark,
    onSecondaryContainer = palette.lightOutgoingBubble,
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkDivider,
    error = MissedCallRed,
)

enum class ThemePreference {
    SYSTEM, LIGHT, DARK;

    companion object {
        fun fromRaw(raw: String?): ThemePreference =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

@Composable
fun VerdeChatTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    accentColorId: String = "emerald",
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }
    val palette = AccentThemePalette.fromId(accentColorId)
    val colorScheme = if (darkTheme) buildDarkColorScheme(palette) else buildLightColorScheme(palette)
    val verdeColors = if (darkTheme) buildDarkVerdeColors(palette) else buildLightVerdeColors(palette)

    CompositionLocalProvider(LocalVerdeColors provides verdeColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}
