package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RestartAlt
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.MediaHelper
import com.example.ui.components.ChatWallpaperBackground
import com.example.ui.components.pressScale
import com.example.ui.components.rememberCameraCaptureLauncher
import com.example.ui.theme.AccentThemePalette
import com.example.ui.theme.LocalVerdeColors
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private data class WallpaperPresetItem(
    val id: String,
    val label: String,
    val previewColors: List<Color>,
)

private val wallpaperPresets = listOf(
    WallpaperPresetItem("doodle", "Classic Doodle", listOf(Color(0xFFEFEAE2), Color(0xFFDCD3C4))),
    WallpaperPresetItem("mint", "Emerald Mint", listOf(Color(0xFFDFF6EB), Color(0xFF81C7A8))),
    WallpaperPresetItem("ocean", "Ocean Slate", listOf(Color(0xFFDEF0FA), Color(0xFF5CA3CF))),
    WallpaperPresetItem("sunset", "Warm Sunset", listOf(Color(0xFFFFEDE4), Color(0xFFE88D72))),
    WallpaperPresetItem("aurora", "Aurora Teal", listOf(Color(0xFF102A2E), Color(0xFF285E6B))),
    WallpaperPresetItem("lavender", "Lavender Mist", listOf(Color(0xFFF0E8FF), Color(0xFFA78BFA))),
    WallpaperPresetItem("sand", "Desert Sand", listOf(Color(0xFFF6EFE4), Color(0xFFD2B48C))),
    WallpaperPresetItem("midnight", "Midnight OLED", listOf(Color(0xFF060B10), Color(0xFF1B2733))),
)

private val solidColorWallpapers = listOf(
    "color:FF11392D" to Color(0xFF11392D),
    "color:FF0F2942" to Color(0xFF0F2942),
    "color:FF2D1B46" to Color(0xFF2D1B46),
    "color:FF421927" to Color(0xFF421927),
    "color:FF3A2A14" to Color(0xFF3A2A14),
    "color:FF1B242B" to Color(0xFF1B242B),
    "color:FFE8F5E9" to Color(0xFFE8F5E9),
    "color:FFE3F2FD" to Color(0xFFE3F2FD),
    "color:FFF3E5F5" to Color(0xFFF3E5F5),
    "color:FFFFF3E0" to Color(0xFFFFF3E0),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeAndWallpaperDialog(
    chatTitle: String? = null,
    initialTheme: ThemePreference,
    initialAccentId: String,
    initialWallpaperId: String,
    initialHasChatOverride: Boolean = false,
    initialCustomPhotoPath: String?,
    initialDimAlpha: Float,
    onDismiss: () -> Unit,
    onApply: (
        theme: ThemePreference,
        accentId: String,
        wallpaperId: String,
        customPhotoPath: String?,
        dimAlpha: Float,
        applyToThisChatOnly: Boolean,
    ) -> Unit,
    onResetChatOverride: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val verde = LocalVerdeColors.current

    var selectedTheme by remember { mutableStateOf(initialTheme) }
    var selectedAccent by remember { mutableStateOf(initialAccentId) }
    var selectedWallpaper by remember { mutableStateOf(initialWallpaperId) }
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
                            Icon(Icons.Filled.Close, contentDescription = "Close theme studio")
                        }
                    },
                    title = {
                        Column {
                            Text("Theme & Chat Background", fontWeight = FontWeight.SemiBold)
                            if (chatTitle != null) {
                                Text(
                                    text = "Customizing $chatTitle",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = verde.textSecondary,
                                )
                            }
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
                                onApply(
                                    selectedTheme,
                                    selectedAccent,
                                    selectedWallpaper,
                                    customPhotoPath,
                                    dimAlpha,
                                    applyPerChatOnly,
                                )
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
                            Text("Apply Theme", fontWeight = FontWeight.SemiBold)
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
                    shape = RoundedCornerShape(18.dp),
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp)
                        .border(1.dp, verde.divider, RoundedCornerShape(18.dp)),
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        ChatWallpaperBackground(
                            wallpaperId = selectedWallpaper,
                            customWallpaperPath = customPhotoPath,
                            dimAlpha = dimAlpha,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceEvenly,
                        ) {
                            Surface(
                                color = if (previewIsDark) Color(0xFF202C33) else Color.White,
                                shape = RoundedCornerShape(topStart = 2.dp, topEnd = 12.dp, bottomStart = 12.dp, bottomEnd = 12.dp),
                                shadowElevation = 1.dp,
                            ) {
                                Text(
                                    text = "Hey! Loving the new custom chat background 🎨",
                                    color = if (previewIsDark) Color(0xFFE9EDEF) else Color(0xFF111B21),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                            }
                            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                                Surface(
                                    color = if (previewIsDark) previewPalette.darkOutgoingBubble else previewPalette.lightOutgoingBubble,
                                    shape = RoundedCornerShape(topStart = 12.dp, topEnd = 2.dp, bottomStart = 12.dp, bottomEnd = 12.dp),
                                    shadowElevation = 1.dp,
                                ) {
                                    Text(
                                        text = "Looks crisp with ${previewPalette.label}!",
                                        color = if (previewIsDark) Color(0xFFE9EDEF) else Color(0xFF111B21),
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    )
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
                        Text("Apply Background To", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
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

                // 1. Dark / Light Mode
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Appearance Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ThemePreference.entries.forEach { mode ->
                            FilterChip(
                                selected = selectedTheme == mode,
                                onClick = { selectedTheme = mode },
                                label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) },
                            )
                        }
                    }
                }

                HorizontalDivider(color = verde.divider, thickness = 0.5.dp)

                // 2. Accent & Bubble Theme Color
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Palette, contentDescription = null, tint = previewPalette.primary, modifier = Modifier.size(18.dp))
                        Text("Accent & Bubble Theme", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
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
                                    .clickable { selectedAccent = palette.id }
                                    .padding(4.dp)
                                    .testTag("accent_swatch_${palette.id}"),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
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
                                        Icon(Icons.Filled.Check, contentDescription = palette.label, tint = Color.White, modifier = Modifier.size(20.dp))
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

                // 3. Preset Wallpapers
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Wallpaper Presets", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        wallpaperPresets.forEach { preset ->
                            val isSelected = selectedWallpaper == preset.id
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(78.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedWallpaper = preset.id }
                                    .padding(4.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Brush.verticalGradient(preset.previewColors))
                                        .border(
                                            width = if (isSelected) 2.5.dp else 1.dp,
                                            color = if (isSelected) previewPalette.primary else verde.divider,
                                            shape = RoundedCornerShape(14.dp),
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isSelected) {
                                        Surface(color = previewPalette.primary, shape = CircleShape) {
                                            Icon(
                                                Icons.Filled.Check,
                                                contentDescription = preset.label,
                                                tint = Color.White,
                                                modifier = Modifier.padding(3.dp).size(16.dp),
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                // 4. Solid Color Wallpapers
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Solid Color Wallpapers", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        solidColorWallpapers.forEach { (id, color) ->
                            val isSelected = selectedWallpaper == id
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (isSelected) 3.dp else 1.dp,
                                        color = if (isSelected) previewPalette.primary else verde.divider,
                                        shape = CircleShape,
                                    )
                                    .clickable { selectedWallpaper = id },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSelected) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = "Selected solid wallpaper",
                                        tint = if (color == Color(0xFFE8F5E9) || color == Color(0xFFE3F2FD) || color == Color(0xFFF3E5F5) || color == Color(0xFFFFF3E0)) Color.Black else Color.White,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Custom Photo Background
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Custom Photo Background", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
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
                            onClick = { selectedWallpaper = "custom_photo" },
                        ) {
                            Text(
                                text = if (selectedWallpaper == "custom_photo") "✓ Using custom photo background" else "Use saved custom photo",
                                color = previewPalette.primary,
                            )
                        }
                    }
                }

                // 6. Background Dimness Slider
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Wallpaper Dimming", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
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
                    )
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
