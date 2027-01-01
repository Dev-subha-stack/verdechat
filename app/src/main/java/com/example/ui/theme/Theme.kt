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
    val navIndicatorBg: Color = Color(0xFFD8FDD2),
    val navIndicatorIcon: Color = Color(0xFF0E4B2E),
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
    chipSelectedBg = if (palette == AccentThemePalette.EMERALD) Color(0xFFD8FDD2) else palette.chipBgLight,
    chipSelectedText = if (palette == AccentThemePalette.EMERALD) Color(0xFF0E4B2E) else palette.deepPrimary,
    chipUnselectedBg = LightSurfaceVariant,         // #F0F2F5
    quotedBar = palette.primary,
    quotedBg = Color(0x14000000),
    datePillBg = Color(0xFFFFFFFF),
    topBarContainer = LightBackground,              // #FFFFFF (modern WhatsApp)
    topBarContent = LightTextPrimary,               // #111B21
    topBarSecondaryContent = LightTextSecondary,    // #667781
    navBarContainer = LightBackground,              // #FFFFFF
    navIndicatorBg = if (palette == AccentThemePalette.EMERALD) Color(0xFFD8FDD2) else palette.lightOutgoingBubble,
    navIndicatorIcon = if (palette == AccentThemePalette.EMERALD) Color(0xFF103529) else palette.deepPrimary,
)

private fun buildDarkVerdeColors(palette: AccentThemePalette) = VerdeChatColors(
    isDark = true,
    accent = if (palette == AccentThemePalette.EMERALD) BrandGreen else palette.primary,
    brandGreen = BrandGreen,
    linkBlue = LinkBlue,
    chatBackground = DarkChatWallpaperBg,           // #0B1014
    outgoingBubble = palette.darkOutgoingBubble,    // #144D37 (Emerald)
    incomingBubble = DarkIncomingBubble,            // #1F272A
    textPrimary = DarkTextPrimary,                  // #F7F8FA
    textSecondary = DarkTextSecondary,              // #8D9599
    divider = DarkDivider,                          // #1C2327
    inputBarContainer = DarkBackground,             // #0B1014 seamless behind floating pill
    composerBackground = DarkInputBarBg,            // #20272B
    chipSelectedBg = if (palette == AccentThemePalette.EMERALD) Color(0xFF103629) else palette.darkOutgoingBubble,
    chipSelectedText = if (palette == AccentThemePalette.EMERALD) Color(0xFFD9FDD3) else Color.White,
    chipUnselectedBg = Color.Transparent,           // Bordered pill on #0B1014 matching WhatsApp
    quotedBar = if (palette == AccentThemePalette.EMERALD) BrandGreen else palette.primary,
    quotedBg = Color(0x28000000),
    datePillBg = Color(0xFF181F23),
    topBarContainer = DarkBackground,               // #0B1014
    topBarContent = DarkTextPrimary,                // #F7F8FA
    topBarSecondaryContent = DarkTextSecondary,     // #8D9599
    navBarContainer = DarkBackground,               // #0B1014
    navIndicatorBg = if (palette == AccentThemePalette.EMERALD) Color(0xFF103629) else palette.darkOutgoingBubble,
    navIndicatorIcon = if (palette == AccentThemePalette.EMERALD) Color(0xFFD9FDD3) else Color.White,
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
    primary = if (palette == AccentThemePalette.EMERALD) BrandGreen else palette.primary,
    onPrimary = Color(0xFF0B1014),
    primaryContainer = palette.darkOutgoingBubble,
    onPrimaryContainer = DarkTextPrimary,
    secondary = BrandGreen,
    onSecondary = Color(0xFF0B1014),
    secondaryContainer = palette.darkOutgoingBubble,
    onSecondaryContainer = DarkTextPrimary,
    background = DarkBackground,                    // #0B1014
    onBackground = DarkTextPrimary,                 // #F7F8FA
    surface = DarkBackground,                       // #0B1014
    onSurface = DarkTextPrimary,                    // #F7F8FA
    surfaceVariant = DarkSurfaceVariant,            // #20272B
    onSurfaceVariant = DarkTextSecondary,           // #8D9599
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

enum class AppLayoutStyle(
    val id: String,
    val label: String,
    val description: String,
) {
    CLASSIC(
        id = "classic",
        label = "Classic",
        description = "Clean divider rows & rounded bubbles",
    ),
    MODERN_CARD(
        id = "modern_card",
        label = "Card Studio",
        description = "Floating pill nav, card chats & soft bubbles",
    ),
    COMPACT_PRO(
        id = "compact_pro",
        label = "Compact Pro",
        description = "Denser chat list & crisp geometric bubbles",
    );

    companion object {
        fun fromId(id: String?): AppLayoutStyle =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: CLASSIC
    }
}

val LocalAppLayoutStyle = staticCompositionLocalOf { AppLayoutStyle.CLASSIC }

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
    layoutStyleId: String = AppLayoutStyle.CLASSIC.id,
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
        navIndicatorBg = animateColor(rawVerdeColors.navIndicatorBg, "v_navIndBg"),
        navIndicatorIcon = animateColor(rawVerdeColors.navIndicatorIcon, "v_navIndIcon"),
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
            // Light mode uses clean white headers -> dark status bar icons; dark mode -> light icons
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    val layoutStyle = AppLayoutStyle.fromId(layoutStyleId)

    CompositionLocalProvider(
        LocalVerdeColors provides verdeColors,
        LocalAppLayoutStyle provides layoutStyle,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}
