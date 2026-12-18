package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

data class VerdeChatColors(
    val isDark: Boolean,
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

private val LightVerdeColors = VerdeChatColors(
    isDark = false,
    chatBackground = LightChatWallpaperBg,
    outgoingBubble = LightOutgoingBubble,
    incomingBubble = LightIncomingBubble,
    textPrimary = LightTextPrimary,
    textSecondary = LightTextSecondary,
    divider = LightDivider,
    composerBackground = LightSurface,
    chipSelectedBg = Color(0xFFD8FDD2),
    chipSelectedText = Color(0xFF008069),
    chipUnselectedBg = Color(0xFFF0F2F5),
    quotedBar = EmeraldPrimary,
    quotedBg = Color(0x14000000),
    datePillBg = Color(0xFFF7F8FA),
    topBarContainer = LightBackground,
    navBarContainer = LightBackground,
)

private val DarkVerdeColors = VerdeChatColors(
    isDark = true,
    chatBackground = DarkChatWallpaperBg,
    outgoingBubble = DarkOutgoingBubble,
    incomingBubble = DarkIncomingBubble,
    textPrimary = DarkTextPrimary,
    textSecondary = DarkTextSecondary,
    divider = DarkDivider,
    composerBackground = DarkSurfaceVariant,
    chipSelectedBg = Color(0xFF0A332C),
    chipSelectedText = Color(0xFF25D366),
    chipUnselectedBg = DarkSurfaceVariant,
    quotedBar = EmeraldPrimary,
    quotedBg = Color(0x28000000),
    datePillBg = Color(0xFF182229),
    topBarContainer = DarkSurface,
    navBarContainer = DarkSurface,
)

val LocalVerdeColors = staticCompositionLocalOf { LightVerdeColors }

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = MintContainer,
    onPrimaryContainer = EmeraldDeep,
    secondary = EmeraldDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE7FCE3),
    onSecondaryContainer = EmeraldDeep,
    background = LightBackground,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightDivider,
    error = MissedCallRed,
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = MintDark,
    onPrimaryContainer = Color(0xFFD9FDD3),
    secondary = EmeraldPrimary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF0A332C),
    onSecondaryContainer = Color(0xFFD9FDD3),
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
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val verdeColors = if (darkTheme) DarkVerdeColors else LightVerdeColors

    CompositionLocalProvider(LocalVerdeColors provides verdeColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}
