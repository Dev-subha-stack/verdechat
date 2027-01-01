package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Gradient
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.ViewQuilt
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.MediaHelper
import com.example.ui.components.ChatWallpaperBackground
import com.example.ui.components.WallpaperCatalog
import com.example.ui.components.WallpaperCategory
import com.example.ui.components.WallpaperPresetOption
import com.example.ui.components.pressScale
import com.example.ui.components.rememberCameraCaptureLauncher
import com.example.ui.theme.AccentThemePalette
import com.example.ui.theme.AppLayoutStyle
import com.example.ui.theme.LocalAppLayoutStyle
import com.example.ui.theme.LocalVerdeColors
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ThemeAndWallpaperDialog(
    chatTitle: String? = null,
    initialTheme: ThemePreference,
    initialAccentId: String,
    initialWallpaperId: String,
    initialHasChatOverride: Boolean = false,
    initialCustomPhotoPath: String?,
    initialDimAlpha: Float,
    focusWallpaperOnly: Boolean = false,
    initialLayoutStyleId: String = LocalAppLayoutStyle.current.id,
    onDismiss: () -> Unit,
    onApply: (
        theme: ThemePreference,
        accentId: String,
        wallpaperId: String,
        customPhotoPath: String?,
        dimAlpha: Float,
        applyToThisChatOnly: Boolean,
    ) -> Unit,
    onApplyLayoutStyle: ((layoutStyleId: String) -> Unit)? = null,
    onResetChatOverride: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val verde = LocalVerdeColors.current
    val haptics = LocalHapticFeedback.current

    var selectedTheme by remember { mutableStateOf(initialTheme) }
    var selectedAccent by remember { mutableStateOf(initialAccentId) }
    var selectedLayoutStyle by remember { mutableStateOf(AppLayoutStyle.fromId(initialLayoutStyleId)) }
    var selectedWallpaper by remember { mutableStateOf(initialWallpaperId) }
    var selectedCategory by remember { mutableStateOf(WallpaperCatalog.categoryFor(initialWallpaperId)) }
    var overlayDoodleOnSolid by remember { mutableStateOf(initialWallpaperId.startsWith("color:")) }
    var customPhotoPath by remember { mutableStateOf(initialCustomPhotoPath) }
    var dimAlpha by remember { mutableFloatStateOf(initialDimAlpha) }
    var applyPerChatOnly by remember { mutableStateOf(chatTitle != null && initialHasChatOverride) }
    var statusNotice by remember { mutableStateOf<String?>(null) }

    val handlePickedWallpaperUri: (Uri) -> Unit = { uri ->
        scope.launch {
            val savedPath = MediaHelper.saveCustomWallpaperFile(context, uri)
            if (savedPath != null) {
                customPhotoPath = savedPath
                selectedWallpaper = "custom_photo"
                selectedCategory = WallpaperCategory.PHOTO
                statusNotice = null
            } else {
                statusNotice = "Could not load selected wallpaper photo."
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) handlePickedWallpaperUri(uri)
    }

    val launchCamera = rememberCameraCaptureLauncher(
        onPhotoCaptured = handlePickedWallpaperUri,
        onError = { statusNotice = it },
    )

    val previewPalette = AccentThemePalette.fromId(selectedAccent)
    val previewIsDark = when (selectedTheme) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> verde.isDark
    }
    val currentWallpaperLabel = remember(selectedWallpaper) {
        WallpaperCatalog.displayLabel(selectedWallpaper)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                Icons.Filled.Close,
                                contentDescription = if (focusWallpaperOnly) "Close wallpaper settings" else "Close theme studio",
                            )
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = if (focusWallpaperOnly) "Chat Wallpaper" else "Theme & Chat Background",
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = when {
                                    chatTitle != null -> "Customizing $chatTitle"
                                    focusWallpaperOnly -> "Preset patterns, solid colors & photos"
                                    else -> "Current: $currentWallpaperLabel"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = verde.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    actions = {
                        if (chatTitle != null && initialHasChatOverride && onResetChatOverride != null) {
                            IconButton(
                                onClick = {
                                    onResetChatOverride()
                                    onDismiss()
                                },
                            ) {
                                Icon(Icons.Filled.RestartAlt, contentDescription = "Reset chat wallpaper")
                            }
                        } else if (focusWallpaperOnly && selectedWallpaper != "doodle") {
                            IconButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedWallpaper = "doodle"
                                    selectedCategory = WallpaperCategory.PATTERNS
                                    dimAlpha = 0.12f
                                },
                                modifier = Modifier.testTag("wallpaper_reset_default_button"),
                            ) {
                                Icon(Icons.Filled.RestartAlt, contentDescription = "Reset to classic doodle")
                            }
                        }
                    },
                )
            },
            bottomBar = {
                Surface(tonalElevation = 3.dp, color = MaterialTheme.colorScheme.surface) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        ) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onApply(
                                    selectedTheme,
                                    selectedAccent,
                                    selectedWallpaper,
                                    customPhotoPath,
                                    dimAlpha,
                                    applyPerChatOnly,
                                )
                                onApplyLayoutStyle?.invoke(selectedLayoutStyle.id)
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = previewPalette.primary),
                            modifier = Modifier
                                .weight(1.4f)
                                .height(48.dp)
                                .pressScale()
                                .testTag("theme_studio_apply_button"),
                        ) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (focusWallpaperOnly) "Apply Wallpaper" else "Apply Theme",
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // Live Mini Chat Preview Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (focusWallpaperOnly) 220.dp else 190.dp)
                        .border(1.dp, verde.divider, RoundedCornerShape(20.dp)),
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        ChatWallpaperBackground(
                            wallpaperId = selectedWallpaper,
                            customWallpaperPath = customPhotoPath,
                            dimAlpha = dimAlpha,
                            isDarkOverride = previewIsDark,
                            modifier = Modifier.fillMaxSize(),
                        )
                        // Subtle wallpaper badge at top center
                        Surface(
                            color = (if (previewIsDark) Color.Black else Color.White).copy(alpha = 0.62f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 10.dp),
                        ) {
                            Text(
                                text = currentWallpaperLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (previewIsDark) Color.White else Color(0xFF1F2933),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(start = 14.dp, end = 14.dp, top = 38.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            val previewIncomingShape = when (selectedLayoutStyle) {
                                AppLayoutStyle.CLASSIC -> RoundedCornerShape(topStart = 2.dp, topEnd = 14.dp, bottomStart = 14.dp, bottomEnd = 14.dp)
                                AppLayoutStyle.MODERN_CARD -> RoundedCornerShape(20.dp)
                                AppLayoutStyle.COMPACT_PRO -> RoundedCornerShape(topStart = 4.dp, topEnd = 10.dp, bottomStart = 10.dp, bottomEnd = 10.dp)
                            }
                            val previewOutgoingShape = when (selectedLayoutStyle) {
                                AppLayoutStyle.CLASSIC -> RoundedCornerShape(topStart = 14.dp, topEnd = 2.dp, bottomStart = 14.dp, bottomEnd = 14.dp)
                                AppLayoutStyle.MODERN_CARD -> RoundedCornerShape(20.dp)
                                AppLayoutStyle.COMPACT_PRO -> RoundedCornerShape(topStart = 10.dp, topEnd = 4.dp, bottomStart = 10.dp, bottomEnd = 10.dp)
                            }
                            Surface(
                                color = if (previewIsDark) Color(0xFF1F272A) else Color.White,
                                shape = previewIncomingShape,
                                shadowElevation = 1.dp,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "Hey! Loving this ${selectedLayoutStyle.label.lowercase()} style",
                                        color = if (previewIsDark) Color(0xFFF7F8FA) else Color(0xFF111B21),
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    Text(
                                        text = "9:41",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (previewIsDark) Color(0xFF9FB0B8) else Color(0xFF667781),
                                    )
                                }
                            }
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                                Surface(
                                    color = if (previewIsDark) {
                                        previewPalette.darkOutgoingBubble
                                    } else {
                                        previewPalette.lightOutgoingBubble
                                    },
                                    shape = previewOutgoingShape,
                                    shadowElevation = 1.dp,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.Bottom,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = "Looks super clean & easy to read!",
                                            color = if (previewIsDark) Color(0xFFF7F8FA) else Color(0xFF111B21),
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        Icon(
                                            Icons.Filled.DoneAll,
                                            contentDescription = null,
                                            tint = Color(0xFF34B7F1),
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (statusNotice != null) {
                    Text(
                        text = statusNotice ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }

                if (chatTitle != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Apply Background To",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilterChip(
                                selected = applyPerChatOnly,
                                onClick = { applyPerChatOnly = true },
                                label = { Text("This chat only") },
                            )
                            FilterChip(
                                selected = !applyPerChatOnly,
                                onClick = { applyPerChatOnly = false },
                                label = { Text("All chats (Default)") },
                            )
                        }
                    }
                }

                if (!focusWallpaperOnly) {
                    // 1. Dark / Light Mode
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Appearance Mode",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            ThemePreference.entries.forEach { mode ->
                                FilterChip(
                                    selected = selectedTheme == mode,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedTheme = mode
                                    },
                                    label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) },
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = verde.divider, thickness = 0.5.dp)

                    if (onApplyLayoutStyle != null) {
                        // Layout Style Picker (distinct app-wide layout styles)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    Icons.Filled.ViewQuilt,
                                    contentDescription = null,
                                    tint = previewPalette.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    "Layout Style",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                AppLayoutStyle.entries.forEach { style ->
                                    val isSelected = selectedLayoutStyle == style
                                    Surface(
                                        color = if (isSelected) {
                                            previewPalette.primary.copy(alpha = if (verde.isDark) 0.2f else 0.12f)
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                        },
                                        shape = RoundedCornerShape(14.dp),
                                        border = androidx.compose.foundation.BorderStroke(
                                            width = if (isSelected) 1.5.dp else 0.6.dp,
                                            color = if (isSelected) previewPalette.primary else verde.divider,
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                selectedLayoutStyle = style
                                            }
                                            .testTag("layout_style_${style.id}"),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = style.label,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                    color = if (isSelected) previewPalette.primary else MaterialTheme.colorScheme.onSurface,
                                                )
                                                Text(
                                                    text = style.description,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = verde.textSecondary,
                                                )
                                            }
                                            if (isSelected) {
                                                Icon(
                                                    Icons.Filled.Check,
                                                    contentDescription = "Selected layout",
                                                    tint = previewPalette.primary,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = verde.divider, thickness = 0.5.dp)
                    }

                    // 2. Accent & Bubble Theme Color
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                Icons.Filled.Palette,
                                contentDescription = null,
                                tint = previewPalette.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                "Accent & Bubble Theme",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            AccentThemePalette.entries.forEach { palette ->
                                val isSelected = selectedAccent == palette.id
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            selectedAccent = palette.id
                                        }
                                        .padding(4.dp)
                                        .testTag("accent_swatch_${palette.id}"),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .background(palette.primary)
                                            .border(
                                                width = if (isSelected) 3.dp else 1.dp,
                                                color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                                shape = CircleShape,
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                Icons.Filled.Check,
                                                contentDescription = palette.label,
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = palette.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = verde.divider, thickness = 0.5.dp)
                }

                // Wallpaper Categories Picker
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Filled.Wallpaper,
                            contentDescription = null,
                            tint = previewPalette.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            "Background Style",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        WallpaperCategory.entries.forEach { category ->
                            val chipIcon = when (category) {
                                WallpaperCategory.PATTERNS -> Icons.Filled.GridView
                                WallpaperCategory.SOLID -> Icons.Filled.Palette
                                WallpaperCategory.GRADIENTS -> Icons.Filled.Gradient
                                WallpaperCategory.PHOTO -> Icons.Filled.PhotoLibrary
                            }
                            FilterChip(
                                selected = selectedCategory == category,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedCategory = category
                                },
                                leadingIcon = {
                                    Icon(chipIcon, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(category.label) },
                                modifier = Modifier.testTag("wallpaper_category_${category.name.lowercase()}"),
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = selectedCategory,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                        label = "wallpaper_category_content",
                    ) { category ->
                        when (category) {
                            WallpaperCategory.PATTERNS -> {
                                WallpaperPresetGrid(
                                    presets = WallpaperCatalog.patternPresets,
                                    selectedId = selectedWallpaper,
                                    accentColor = previewPalette.primary,
                                    previewIsDark = previewIsDark,
                                    onSelect = { id ->
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedWallpaper = id
                                    },
                                )
                            }

                            WallpaperCategory.GRADIENTS -> {
                                WallpaperPresetGrid(
                                    presets = WallpaperCatalog.gradientPresets,
                                    selectedId = selectedWallpaper,
                                    accentColor = previewPalette.primary,
                                    previewIsDark = previewIsDark,
                                    onSelect = { id ->
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedWallpaper = id
                                    },
                                )
                            }

                            WallpaperCategory.SOLID -> {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    // Optional doodle texture toggle for solid colors
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Subtle doodle overlay",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                )
                                                Text(
                                                    text = if (overlayDoodleOnSolid) "Pattern over solid color" else "Pure flat solid color",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = verde.textSecondary,
                                                )
                                            }
                                            Switch(
                                                checked = overlayDoodleOnSolid,
                                                onCheckedChange = { enabled ->
                                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    overlayDoodleOnSolid = enabled
                                                    val currentHex = WallpaperCatalog.extractHex(selectedWallpaper)
                                                    if (currentHex != null) {
                                                        selectedWallpaper = if (enabled) "color:$currentHex" else "solid:$currentHex"
                                                    }
                                                },
                                                colors = SwitchDefaults.colors(checkedTrackColor = previewPalette.primary),
                                                modifier = Modifier.testTag("wallpaper_solid_doodle_switch"),
                                            )
                                        }
                                    }

                                    FlowRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        WallpaperCatalog.solidColors.forEach { swatch ->
                                            val targetId = if (overlayDoodleOnSolid) swatch.doodleId else swatch.solidId
                                            val isSelected = selectedWallpaper.equals(swatch.solidId, ignoreCase = true) ||
                                                selectedWallpaper.equals(swatch.doodleId, ignoreCase = true)
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier
                                                    .width(66.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable {
                                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        selectedWallpaper = targetId
                                                    }
                                                    .padding(vertical = 4.dp)
                                                    .semantics {
                                                        contentDescription = "${swatch.label} solid wallpaper"
                                                    }
                                                    .testTag("wallpaper_solid_${swatch.hex.lowercase()}"),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .size(50.dp)
                                                        .clip(CircleShape)
                                                        .background(swatch.color)
                                                        .border(
                                                            width = if (isSelected) 3.dp else 1.dp,
                                                            color = if (isSelected) previewPalette.primary else verde.divider,
                                                            shape = CircleShape,
                                                        ),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    if (isSelected) {
                                                        Icon(
                                                            Icons.Filled.Check,
                                                            contentDescription = null,
                                                            tint = if (swatch.isLight) Color(0xFF111B21) else Color.White,
                                                            modifier = Modifier.size(20.dp),
                                                        )
                                                    }
                                                }
                                                Spacer(Modifier.height(4.dp))
                                                Text(
                                                    text = swatch.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            WallpaperCategory.PHOTO -> {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "Pick an image from your gallery or snap a new photo for your chat background.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = verde.textSecondary,
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                photoPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("custom_wallpaper_gallery_button"),
                                        ) {
                                            Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Gallery Photo")
                                        }
                                        OutlinedButton(
                                            onClick = launchCamera,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("custom_wallpaper_camera_button"),
                                        ) {
                                            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Take Photo")
                                        }
                                    }
                                    if (!customPhotoPath.isNullOrBlank()) {
                                        TextButton(
                                            onClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                selectedWallpaper = "custom_photo"
                                            },
                                        ) {
                                            Text(
                                                text = if (selectedWallpaper == "custom_photo") {
                                                    "✓ Using custom photo background"
                                                } else {
                                                    "Use saved custom photo"
                                                },
                                                color = previewPalette.primary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = verde.divider, thickness = 0.5.dp)

                // Background Dimming Slider
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            "Wallpaper Dimming",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "${(dimAlpha * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = verde.textSecondary,
                        )
                    }
                    Slider(
                        value = dimAlpha,
                        onValueChange = { dimAlpha = it },
                        valueRange = 0f..0.75f,
                        colors = SliderDefaults.colors(
                            thumbColor = previewPalette.primary,
                            activeTrackColor = previewPalette.primary,
                        ),
                        modifier = Modifier.testTag("wallpaper_dimming_slider"),
                    )
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WallpaperPresetGrid(
    presets: List<WallpaperPresetOption>,
    selectedId: String,
    accentColor: Color,
    previewIsDark: Boolean,
    onSelect: (String) -> Unit,
) {
    val verde = LocalVerdeColors.current
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        presets.forEach { preset ->
            val isSelected = selectedId == preset.id
            val safeTag = preset.id.replace(":", "_")
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(82.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelect(preset.id) }
                    .padding(vertical = 4.dp)
                    .semantics { contentDescription = "${preset.label} wallpaper" }
                    .testTag("wallpaper_preset_$safeTag"),
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 74.dp, height = 88.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) accentColor else verde.divider,
                            shape = RoundedCornerShape(16.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    ChatWallpaperBackground(
                        wallpaperId = preset.id,
                        dimAlpha = 0f,
                        isDarkOverride = previewIsDark,
                        modifier = Modifier.fillMaxSize(),
                    )
                    // Mini bubble silhouette for instant chat readability cue
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        verticalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.7f)
                                .height(10.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(
                                    (if (previewIsDark) Color(0xFF20272B) else Color.White).copy(alpha = 0.88f),
                                ),
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.End)
                                .fillMaxWidth(0.66f)
                                .height(10.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(accentColor.copy(alpha = 0.72f)),
                        )
                    }
                    if (isSelected) {
                        Surface(
                            color = accentColor,
                            shape = CircleShape,
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(5.dp),
                        ) {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier
                                    .padding(3.dp)
                                    .size(14.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = preset.label,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                )
            }
        }
    }
}
