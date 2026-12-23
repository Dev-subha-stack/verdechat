package com.example.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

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
        primary = EmeraldPrimary,          // #00A884 Action Teal
        darkPrimary = EmeraldDark,         // #008069
        deepPrimary = EmeraldDeep,         // #075E54 Light Top Header
        lightOutgoingBubble = LightOutgoingBubble, // #DCF8C6
        darkOutgoingBubble = DarkOutgoingBubble,   // #005C4B
        chipBgLight = EmeraldPrimary,      // #00A884
        chipBgDark = EmeraldPrimary,       // #00A884
        chipTextLight = Color.White,
        chipTextDark = Color.White,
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
    val brandGreen: Color = BrandGreen,
    val linkBlue: Color = LinkBlue,
    val chatBackground: Color,
    val outgoingBubble: Color,
    val incomingBubble: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val divider: Color,
    val inputBarContainer: Color,
    val composerBackground: Color,
    val chipSelectedBg: Color,
    val chipSelectedText: Color,
    val chipUnselectedBg: Color,
    val quotedBar: Color,
    val quotedBg: Color,
    val datePillBg: Color,
    val topBarContainer: Color,
    val topBarContent: Color,
    val topBarSecondaryContent: Color,
    val navBarContainer: Color,
)

private fun buildLightVerdeColors(palette: AccentThemePalette) = VerdeChatColors(
    isDark = false,
    accent = palette.primary,
    brandGreen = BrandGreen,
    linkBlue = LinkBlue,
    chatBackground = LightChatWallpaperBg,          // #ECE5DD
    outgoingBubble = palette.lightOutgoingBubble,   // #DCF8C6 (Emerald)
    incomingBubble = LightIncomingBubble,           // #FFFFFF
    textPrimary = LightTextPrimary,                 // #111B21
    textSecondary = LightTextSecondary,             // #667781
    divider = LightDivider,                         // #E9EDEF
    inputBarContainer = LightInputBarBg,            // #F0F2F5
    composerBackground = LightInputPillBg,          // #FFFFFF
    chipSelectedBg = palette.chipBgLight,           // #00A884 (Emerald)
    chipSelectedText = palette.chipTextLight,       // #FFFFFF (Emerald)
    chipUnselectedBg = LightSurfaceVariant,         // #F0F2F5
    quotedBar = palette.primary,
    quotedBg = Color(0x14000000),
    datePillBg = Color(0xFFFFFFFF),
    topBarContainer = palette.deepPrimary,          // #075E54 (Emerald)
    topBarContent = Color.White,                    // #FFFFFF
    topBarSecondaryContent = Color.White.copy(alpha = 0.82f),
    navBarContainer = LightBackground,              // #FFFFFF
)

private fun buildDarkVerdeColors(palette: AccentThemePalette) = VerdeChatColors(
    isDark = true,
    accent = palette.primary,
    brandGreen = BrandGreen,
    linkBlue = LinkBlue,
    chatBackground = DarkChatWallpaperBg,           // #0B141A
    outgoingBubble = palette.darkOutgoingBubble,    // #005C4B (Emerald)
    incomingBubble = DarkIncomingBubble,            // #202C33
    textPrimary = DarkTextPrimary,                  // #E9EDEF
    textSecondary = DarkTextSecondary,              // #8696A0
    divider = DarkDivider,                          // #222D34
    inputBarContainer = DarkSurfaceVariant,         // #202C33
    composerBackground = DarkInputBarBg,            // #2A3942
    chipSelectedBg = palette.chipBgDark,            // #00A884 (Emerald)
    chipSelectedText = palette.chipTextDark,        // #FFFFFF (Emerald)
    chipUnselectedBg = DarkSurfaceVariant,          // #202C33
    quotedBar = palette.primary,
    quotedBg = Color(0x28000000),
    datePillBg = Color(0xFF182229),
    topBarContainer = DarkSurfaceVariant,           // #202C33
    topBarContent = DarkTextPrimary,                // #E9EDEF
    topBarSecondaryContent = DarkTextSecondary,     // #8696A0
    navBarContainer = DarkSurface,                  // #111B21
)

val LocalVerdeColors = staticCompositionLocalOf { buildLightVerdeColors(AccentThemePalette.EMERALD) }

private fun buildLightColorScheme(palette: AccentThemePalette) = lightColorScheme(
    primary = palette.primary,
    onPrimary = Color.White,
    primaryContainer = palette.lightOutgoingBubble,
    onPrimaryContainer = LightTextPrimary,
    secondary = BrandGreen,
    onSecondary = Color.White,
    secondaryContainer = palette.lightOutgoingBubble,
    onSecondaryContainer = palette.deepPrimary,
    background = LightBackground,                   // #FFFFFF
    onBackground = LightTextPrimary,                // #111B21
    surface = LightSurface,                         // #FFFFFF
    onSurface = LightTextPrimary,                   // #111B21
    surfaceVariant = LightSurfaceVariant,           // #F0F2F5
    onSurfaceVariant = LightTextSecondary,          // #667781
    outline = LightDivider,
    error = MissedCallRed,
)

private fun buildDarkColorScheme(palette: AccentThemePalette) = darkColorScheme(
    primary = palette.primary,
    onPrimary = Color.White,
    primaryContainer = palette.darkOutgoingBubble,
    onPrimaryContainer = DarkTextPrimary,
    secondary = BrandGreen,
    onSecondary = Color(0xFF0B141A),
    secondaryContainer = palette.darkOutgoingBubble,
    onSecondaryContainer = DarkTextPrimary,
    background = DarkSurface,                       // #111B21
    onBackground = DarkTextPrimary,                 // #E9EDEF
    surface = DarkSurface,                          // #111B21
    onSurface = DarkTextPrimary,                    // #E9EDEF
    surfaceVariant = DarkSurfaceVariant,            // #202C33
    onSurfaceVariant = DarkTextSecondary,           // #8696A0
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

private const val THEME_ANIM_MS = 260

@Composable
private fun animateColor(target: Color, label: String): Color =
    animateColorAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = THEME_ANIM_MS),
        label = label,
    ).value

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
    val rawColorScheme = if (darkTheme) buildDarkColorScheme(palette) else buildLightColorScheme(palette)
    val rawVerdeColors = if (darkTheme) buildDarkVerdeColors(palette) else buildLightVerdeColors(palette)

    val verdeColors = rawVerdeColors.copy(
        accent = animateColor(rawVerdeColors.accent, "v_accent"),
        chatBackground = animateColor(rawVerdeColors.chatBackground, "v_chatBg"),
        outgoingBubble = animateColor(rawVerdeColors.outgoingBubble, "v_outBubble"),
        incomingBubble = animateColor(rawVerdeColors.incomingBubble, "v_inBubble"),
        textPrimary = animateColor(rawVerdeColors.textPrimary, "v_textPri"),
        textSecondary = animateColor(rawVerdeColors.textSecondary, "v_textSec"),
        divider = animateColor(rawVerdeColors.divider, "v_divider"),
        inputBarContainer = animateColor(rawVerdeColors.inputBarContainer, "v_inputBar"),
        composerBackground = animateColor(rawVerdeColors.composerBackground, "v_composer"),
        chipSelectedBg = animateColor(rawVerdeColors.chipSelectedBg, "v_chipSelBg"),
        chipSelectedText = animateColor(rawVerdeColors.chipSelectedText, "v_chipSelTxt"),
        chipUnselectedBg = animateColor(rawVerdeColors.chipUnselectedBg, "v_chipUnselBg"),
        quotedBar = animateColor(rawVerdeColors.quotedBar, "v_quotedBar"),
        datePillBg = animateColor(rawVerdeColors.datePillBg, "v_datePill"),
        topBarContainer = animateColor(rawVerdeColors.topBarContainer, "v_topBar"),
        topBarContent = animateColor(rawVerdeColors.topBarContent, "v_topBarContent"),
        topBarSecondaryContent = animateColor(rawVerdeColors.topBarSecondaryContent, "v_topBarSec"),
        navBarContainer = animateColor(rawVerdeColors.navBarContainer, "v_navBar"),
    )

    val colorScheme: ColorScheme = rawColorScheme.copy(
        primary = animateColor(rawColorScheme.primary, "m_primary"),
        primaryContainer = animateColor(rawColorScheme.primaryContainer, "m_primaryContainer"),
        background = animateColor(rawColorScheme.background, "m_background"),
        onBackground = animateColor(rawColorScheme.onBackground, "m_onBackground"),
        surface = animateColor(rawColorScheme.surface, "m_surface"),
        onSurface = animateColor(rawColorScheme.onSurface, "m_onSurface"),
        surfaceVariant = animateColor(rawColorScheme.surfaceVariant, "m_surfaceVariant"),
        onSurfaceVariant = animateColor(rawColorScheme.onSurfaceVariant, "m_onSurfaceVariant"),
        outline = animateColor(rawColorScheme.outline, "m_outline"),
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            // Both Light (#075E54) and Dark (#202C33) top headers are dark surfaces -> light status bar icons
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalVerdeColors provides verdeColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}
