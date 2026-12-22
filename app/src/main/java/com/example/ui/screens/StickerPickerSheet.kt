package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.GifBox
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MediaHelper
import com.example.data.OnlineGifItem
import com.example.data.OnlineMediaClient
import com.example.ui.components.AnimatedGifImage
import com.example.ui.components.pressScale
import com.example.ui.theme.LocalVerdeColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val stickerCategoryChips = listOf(
    "Trending",
    "Love",
    "Funny",
    "Hi",
    "Thanks",
    "Celebrate",
    "Sad",
    "Cute",
)

private enum class StickerDrawerTab {
    STICKERS,
    EMOJI,
}

/**
 * WhatsApp-style inline drawer opened by the composer's Stickers button.
 * Defaults directly to live KLIPY stickers with search, category chips, and device upload,
 * while keeping quick access to Emoji and GIFs in the top switcher bar.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StickerDrawerPanel(
    emojiGrid: List<String>,
    onSelectSticker: (stickerSource: String, label: String) -> Unit,
    onAppendEmoji: (String) -> Unit,
    onOpenGifPicker: () -> Unit,
    onNotice: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val verde = LocalVerdeColors.current

    val klipyReady = remember { OnlineMediaClient.isKlipyConfigured() }
    var activeTab by remember { mutableStateOf(StickerDrawerTab.STICKERS) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedChip by remember { mutableStateOf("Trending") }
    var stickers by remember { mutableStateOf<List<OnlineGifItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isEncodingLocal by remember { mutableStateOf(false) }

    val deviceStickerPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isEncodingLocal = true
                val encoded = MediaHelper.encodeRichKeyboardMedia(context, uri)
                isEncodingLocal = false
                if (encoded != null) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSelectSticker(encoded.dataUrl, "Sticker")
                } else {
                    onNotice("Sticker is too large (max ~640 KB). Pick a smaller image or sticker.")
                }
            }
        }
    }

    LaunchedEffect(activeTab, searchQuery, selectedChip, klipyReady) {
        if (activeTab != StickerDrawerTab.STICKERS || !klipyReady) return@LaunchedEffect
        val effectiveQuery = searchQuery.trim().ifBlank {
            if (selectedChip == "Trending") "" else selectedChip
        }
        isLoading = true
        errorMsg = null
        if (searchQuery.isNotBlank()) delay(300L)
        val result = if (effectiveQuery.isBlank()) {
            OnlineMediaClient.fetchTrendingStickers(28)
        } else {
            OnlineMediaClient.searchStickers(effectiveQuery, 28)
        }
        isLoading = false
        result
            .onSuccess { stickers = it }
            .onFailure {
                stickers = emptyList()
                errorMsg = "Could not load KLIPY stickers right now."
            }
    }

    Surface(
        color = verde.composerBackground,
        modifier = Modifier
            .fillMaxWidth()
            .height(320.dp)
            .testTag("sticker_drawer_panel"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Switcher Bar: Stickers | Emoji | GIFs + Upload Sticker from Device
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DrawerModePill(
                    icon = Icons.Filled.StickyNote2,
                    label = "Stickers",
                    selected = activeTab == StickerDrawerTab.STICKERS,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        activeTab = StickerDrawerTab.STICKERS
                    },
                    modifier = Modifier.testTag("drawer_tab_stickers"),
                )
                DrawerModePill(
                    icon = Icons.Filled.EmojiEmotions,
                    label = "Emoji",
                    selected = activeTab == StickerDrawerTab.EMOJI,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        activeTab = StickerDrawerTab.EMOJI
                    },
                    modifier = Modifier.testTag("drawer_tab_emoji"),
                )
                DrawerModePill(
                    icon = Icons.Filled.GifBox,
                    label = "GIFs",
                    selected = false,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenGifPicker()
                    },
                    modifier = Modifier.testTag("emoji_drawer_gif_button"),
                )
                Spacer(Modifier.weight(1f))
                if (activeTab == StickerDrawerTab.STICKERS) {
                    IconButton(
                        onClick = {
                            deviceStickerPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isEncodingLocal,
                        modifier = Modifier.testTag("sticker_pick_device_button"),
                    ) {
                        if (isEncodingLocal) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        } else {
                            Icon(
                                imageVector = Icons.Filled.AddPhotoAlternate,
                                contentDescription = "Pick sticker from device",
                                tint = verde.accent,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = verde.divider, thickness = 0.5.dp)

            if (activeTab == StickerDrawerTab.EMOJI) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    maxItemsInEachRow = 8,
                ) {
                    emojiGrid.forEach { emoji ->
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onAppendEmoji(emoji)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(emoji, fontSize = 24.sp)
                        }
                    }
                }
            } else if (klipyReady) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // Compact Search Input
                    Surface(
                        color = verde.chipUnselectedBg,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Search,
                                contentDescription = null,
                                tint = verde.textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Search KLIPY stickers...",
                                        color = verde.textSecondary,
                                        fontSize = 14.sp,
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it.take(80) },
                                    singleLine = true,
                                    textStyle = TextStyle(color = verde.textPrimary, fontSize = 14.sp),
                                    cursorBrush = SolidColor(verde.accent),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("sticker_search_input"),
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Clear search",
                                        tint = verde.textSecondary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Quick Category Chips
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(vertical = 0.dp),
                    ) {
                        items(stickerCategoryChips) { chip ->
                            val selected = selectedChip == chip && searchQuery.isBlank()
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    searchQuery = ""
                                    selectedChip = chip
                                },
                                label = { Text(chip, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = verde.accent.copy(alpha = 0.2f),
                                    selectedLabelColor = verde.accent,
                                ),
                            )
                        }
                    }

                    // Sticker Grid
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            isLoading -> {
                                CircularProgressIndicator(color = verde.accent, modifier = Modifier.size(28.dp))
                            }
                            errorMsg != null -> {
                                Text(
                                    text = errorMsg ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = verde.textSecondary,
                                    textAlign = TextAlign.Center,
                                )
                            }
                            stickers.isEmpty() -> {
                                Text(
                                    text = "No stickers found for that search.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = verde.textSecondary,
                                    textAlign = TextAlign.Center,
                                )
                            }
                            else -> {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(4),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(vertical = 4.dp),
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    items(stickers, key = { it.id }) { sticker ->
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .pressScale(0.9f)
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onSelectSticker(sticker.fullUrl, sticker.title)
                                                }
                                                .testTag("sticker_item_${sticker.id}"),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            AnimatedGifImage(
                                                source = sticker.previewUrl,
                                                contentDescription = sticker.title,
                                                contentScale = ContentScale.Fit,
                                                isSticker = true,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(2.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = "Powered by KLIPY",
                        style = MaterialTheme.typography.labelSmall,
                        color = verde.textSecondary.copy(alpha = 0.7f),
                        textAlign = TextAlign.End,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            } else {
                // KLIPY not configured yet — offer direct device sticker upload + clear setup guidance
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = Icons.Filled.StickyNote2,
                        contentDescription = null,
                        tint = verde.accent,
                        modifier = Modifier.size(36.dp),
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Connect KLIPY for live stickers",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        color = verde.textPrimary,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Add your KLIPY_API_KEY in the AI Studio Secrets panel to browse and search trending stickers. You can also send stickers right from your device now.",
                        style = MaterialTheme.typography.bodySmall,
                        color = verde.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(14.dp))
                    OutlinedButton(
                        onClick = {
                            deviceStickerPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isEncodingLocal,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("sticker_empty_pick_device_button"),
                    ) {
                        if (isEncodingLocal) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Loading sticker...")
                        } else {
                            Icon(
                                imageVector = Icons.Filled.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Choose sticker from device")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerModePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val verde = LocalVerdeColors.current
    Surface(
        color = if (selected) verde.accent.copy(alpha = 0.16f) else verde.chipUnselectedBg,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) verde.accent else verde.textSecondary,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) verde.accent else verde.textSecondary,
            )
        }
    }
}
