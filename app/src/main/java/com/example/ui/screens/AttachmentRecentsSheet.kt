package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.GifBox
import androidx.compose.material.icons.filled.Hd
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ScheduleSend
import androidx.compose.material.icons.filled.VideoCameraBack
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.MediaHelper
import com.example.ui.components.pressScale
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalVerdeColors

/**
 * Modern WhatsApp-inspired combined Attachment + Recents Media bottom sheet:
 * - Top 2x4 grid of sleek squircle icon actions (Gallery, Location, Document, Audio / Poll, Camera, Split Bill, GIF)
 * - Compact tool chips underneath (Record, Schedule, Secret 10s, Effects)
 * - Inline Recents media grid with folder filter dropdown, HD toggle, Camera tile, zero-permission
 *   Photo Picker ("All media") tile, and multi-select support for app-local recent photos/videos.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttachmentRecentsSheet(
    onDismiss: () -> Unit,
    onPickGallery: () -> Unit,
    onSelectRecentMedia: (uris: List<Uri>, isHd: Boolean) -> Unit,
    onOpenCamera: () -> Unit,
    onRecordVideo: () -> Unit,
    onPickAudioFile: () -> Unit,
    onOpenDocument: () -> Unit,
    onOpenLocation: () -> Unit,
    onOpenPoll: () -> Unit,
    onOpenGif: () -> Unit,
    onOpenSplitBill: () -> Unit,
    onOpenSchedule: () -> Unit,
    burnActive: Boolean,
    onToggleBurn: () -> Unit,
    hasEffect: Boolean,
    onOpenEffects: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val verde = LocalVerdeColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)

    val sheetBg = if (verde.isDark) Color(0xFF111B21) else Color.White
    val tileSurface = if (verde.isDark) Color(0xFF1B262D) else Color(0xFFF3F5F7)
    val tileBorder = if (verde.isDark) Color(0xFF28363F) else Color(0xFFE2E8F0)

    var filter by remember { mutableStateOf("RECENTS") }
    var filterMenuOpen by remember { mutableStateOf(false) }
    var isHd by remember { mutableStateOf(false) }
    var recentItems by remember { mutableStateOf<List<MediaHelper.LocalRecentMediaItem>>(emptyList()) }
    val selectedUris = remember { mutableStateListOf<Uri>() }

    LaunchedEffect(filter) {
        recentItems = MediaHelper.listAppRecentMedia(context, filter = filter)
    }

    val filterLabel = when (filter) {
        "PHOTOS" -> "Photos"
        "VIDEOS" -> "Videos"
        else -> "Recents"
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        tonalElevation = 0.dp,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(verde.textSecondary.copy(alpha = 0.36f)),
            )
        },
        modifier = Modifier.testTag("attachment_recents_sheet"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = if (selectedUris.isNotEmpty()) 72.dp else 10.dp),
            ) {
                // Row 1: Gallery | Location | Document | Audio
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    WaSquircleActionTile(
                        label = "Gallery",
                        icon = Icons.Filled.PhotoLibrary,
                        iconTint = Color(0xFF3B9DFF),
                        containerColor = tileSurface,
                        borderColor = tileBorder,
                        modifier = Modifier.weight(1f).testTag("attach_gallery_tile"),
                    ) {
                        onDismiss()
                        onPickGallery()
                    }
                    WaSquircleActionTile(
                        label = "Location",
                        icon = Icons.Filled.LocationOn,
                        iconTint = BrandGreen,
                        containerColor = tileSurface,
                        borderColor = tileBorder,
                        modifier = Modifier.weight(1f).testTag("attach_location_tile"),
                    ) {
                        onDismiss()
                        onOpenLocation()
                    }
                    WaSquircleActionTile(
                        label = "Document",
                        icon = Icons.Filled.Description,
                        iconTint = Color(0xFF9B72FF),
                        containerColor = tileSurface,
                        borderColor = tileBorder,
                        modifier = Modifier.weight(1f).testTag("attach_document_tile"),
                    ) {
                        onDismiss()
                        onOpenDocument()
                    }
                    WaSquircleActionTile(
                        label = "Audio",
                        icon = Icons.Filled.AudioFile,
                        iconTint = Color(0xFFF97316),
                        containerColor = tileSurface,
                        borderColor = tileBorder,
                        modifier = Modifier.weight(1f).testTag("attach_audio_tile"),
                    ) {
                        onDismiss()
                        onPickAudioFile()
                    }
                }

                // Row 2: Poll | Camera | Split Bill | GIF
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    WaSquircleActionTile(
                        label = "Poll",
                        icon = Icons.Filled.Poll,
                        iconTint = Color(0xFFFACC15),
                        containerColor = tileSurface,
                        borderColor = tileBorder,
                        modifier = Modifier.weight(1f).testTag("attach_poll_tile"),
                    ) {
                        onDismiss()
                        onOpenPoll()
                    }
                    WaSquircleActionTile(
                        label = "Camera",
                        icon = Icons.Filled.CameraAlt,
                        iconTint = Color(0xFFEC4899),
                        containerColor = tileSurface,
                        borderColor = tileBorder,
                        modifier = Modifier.weight(1f).testTag("attach_camera_tile"),
                    ) {
                        onDismiss()
                        onOpenCamera()
                    }
                    WaSquircleActionTile(
                        label = "Split bill",
                        icon = Icons.Filled.ReceiptLong,
                        iconTint = EmeraldPrimary,
                        containerColor = tileSurface,
                        borderColor = tileBorder,
                        modifier = Modifier.weight(1f).testTag("attach_split_tile"),
                    ) {
                        onDismiss()
                        onOpenSplitBill()
                    }
                    WaSquircleActionTile(
                        label = "GIF",
                        icon = Icons.Filled.GifBox,
                        iconTint = Color(0xFF0EA5E9),
                        containerColor = tileSurface,
                        borderColor = tileBorder,
                        modifier = Modifier.weight(1f).testTag("attach_gif_tile"),
                    ) {
                        onDismiss()
                        onOpenGif()
                    }
                }

                // Compact secondary chat tool chips
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        QuickToolChip(
                            label = "Record",
                            icon = Icons.Filled.VideoCameraBack,
                            tint = Color(0xFFF43F5E),
                            selected = false,
                        ) {
                            onDismiss()
                            onRecordVideo()
                        }
                    }
                    item {
                        QuickToolChip(
                            label = "Schedule",
                            icon = Icons.Filled.ScheduleSend,
                            tint = Color(0xFF14B8A6),
                            selected = false,
                        ) {
                            onDismiss()
                            onOpenSchedule()
                        }
                    }
                    item {
                        QuickToolChip(
                            label = "Secret 10s",
                            icon = Icons.Filled.LocalFireDepartment,
                            tint = Color(0xFFF97316),
                            selected = burnActive,
                        ) {
                            onDismiss()
                            onToggleBurn()
                        }
                    }
                    item {
                        QuickToolChip(
                            label = "Effects",
                            icon = Icons.Filled.AutoAwesome,
                            tint = Color(0xFFA855F7),
                            selected = hasEffect,
                        ) {
                            onDismiss()
                            onOpenEffects()
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))
                HorizontalDivider(color = verde.divider, thickness = 0.6.dp)

                // Recents Header: Close | Recents ▾ | HD Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("recents_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close",
                            tint = verde.textPrimary,
                        )
                    }

                    Box {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { filterMenuOpen = true }
                                .padding(horizontal = 12.dp)
                                .testTag("recents_filter_button"),
                        ) {
                            Text(
                                text = filterLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = verde.textPrimary,
                            )
                            Spacer(Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = "Filter media",
                                tint = verde.textPrimary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        DropdownMenu(
                            expanded = filterMenuOpen,
                            onDismissRequest = { filterMenuOpen = false },
                        ) {
                            listOf("RECENTS" to "Recents", "PHOTOS" to "Photos", "VIDEOS" to "Videos")
                                .forEach { (key, label) ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = label,
                                                fontWeight = if (filter == key) FontWeight.Bold else FontWeight.Normal,
                                            )
                                        },
                                        onClick = {
                                            filterMenuOpen = false
                                            filter = key
                                        },
                                    )
                                }
                        }
                    }

                    val hdBg by animateColorAsState(
                        targetValue = if (isHd) EmeraldPrimary else Color.Transparent,
                        animationSpec = tween(160),
                        label = "recentsHdBg",
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isHd = !isHd
                            }
                            .testTag("recents_hd_toggle"),
                    ) {
                        Surface(
                            color = hdBg,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(
                                width = 1.4.dp,
                                color = if (isHd) EmeraldPrimary else verde.textPrimary.copy(alpha = 0.72f),
                            ),
                        ) {
                            Text(
                                text = "HD",
                                color = if (isHd) Color.White else verde.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                // Inline 4-column WhatsApp Recents Grid (zero storage permission required)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(4),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 190.dp, max = 380.dp)
                        .testTag("recents_media_grid"),
                ) {
                    // Slot 0: Camera shortcut tile
                    item(key = "recents_camera_tile") {
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .background(if (verde.isDark) Color(0xFF1D2930) else Color(0xFFEBEEF1))
                                .clickable {
                                    onDismiss()
                                    onOpenCamera()
                                }
                                .testTag("recents_camera_tile"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Filled.CameraAlt,
                                    contentDescription = "Open camera",
                                    tint = BrandGreen,
                                    modifier = Modifier.size(28.dp),
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Camera",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = verde.textPrimary,
                                )
                            }
                        }
                    }

                    // Slot 1: All Media (Zero-permission Android Photo Picker)
                    item(key = "recents_all_media_tile") {
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .background(if (verde.isDark) Color(0xFF16272B) else Color(0xFFE6F4F0))
                                .clickable {
                                    onDismiss()
                                    onPickGallery()
                                }
                                .testTag("recents_all_media_tile"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PhotoLibrary,
                                    contentDescription = "Browse all photos and videos",
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(26.dp),
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "All media",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = EmeraldPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    items(recentItems, key = { it.file.absolutePath }) { item ->
                        val selIndex = selectedUris.indexOf(item.uri)
                        val isSelected = selIndex >= 0
                        RecentsMediaGridCell(
                            item = item,
                            selectionNumber = if (isSelected) selIndex + 1 else null,
                            onTap = {
                                if (selectedUris.isNotEmpty()) {
                                    if (isSelected) selectedUris.remove(item.uri)
                                    else if (selectedUris.size < 20) selectedUris.add(item.uri)
                                } else {
                                    onDismiss()
                                    onSelectRecentMedia(listOf(item.uri), isHd)
                                }
                            },
                            onToggleSelect = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (isSelected) selectedUris.remove(item.uri)
                                else if (selectedUris.size < 20) selectedUris.add(item.uri)
                            },
                        )
                    }
                }
            }

            // Floating multi-select Send / Next bar when thumbnails are selected
            androidx.compose.animation.AnimatedVisibility(
                visible = selectedUris.isNotEmpty(),
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
            ) {
                Surface(
                    color = if (verde.isDark) Color(0xFF1A262D) else Color(0xFFF3F5F7),
                    tonalElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "${selectedUris.size} selected",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = verde.textPrimary,
                            )
                            if (isHd) {
                                Surface(
                                    color = EmeraldPrimary.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(6.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Hd,
                                            contentDescription = null,
                                            tint = EmeraldPrimary,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "HD",
                                            color = EmeraldPrimary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            color = EmeraldPrimary,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .pressScale(0.94f)
                                .clickable {
                                    val chosen = selectedUris.toList()
                                    onDismiss()
                                    onSelectRecentMedia(chosen, isHd)
                                }
                                .testTag("recents_next_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "Preview",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Preview selected media",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WaSquircleActionTile(
    label: String,
    icon: ImageVector,
    iconTint: Color,
    containerColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val verde = LocalVerdeColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .pressScale(0.93f)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
    ) {
        Surface(
            color = containerColor,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.size(56.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = iconTint,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = verde.textPrimary.copy(alpha = 0.88f),
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun QuickToolChip(
    label: String,
    icon: ImageVector,
    tint: Color,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val verde = LocalVerdeColors.current
    Surface(
        color = if (selected) tint.copy(alpha = 0.2f)
        else if (verde.isDark) Color(0xFF1B262D) else Color(0xFFF3F5F7),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            width = if (selected) 1.dp else 0.7.dp,
            color = if (selected) tint else verde.divider,
        ),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) tint else verde.textPrimary.copy(alpha = 0.88f),
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun RecentsMediaGridCell(
    item: MediaHelper.LocalRecentMediaItem,
    selectionNumber: Int?,
    onTap: () -> Unit,
    onToggleSelect: () -> Unit,
) {
    val context = LocalContext.current
    var videoThumb by remember(item.file.absolutePath, item.isVideo) { mutableStateOf<Bitmap?>(null) }
    if (item.isVideo) {
        LaunchedEffect(item.file.absolutePath) {
            videoThumb = MediaHelper.extractVideoThumbnailFromUri(context, item.uri)
        }
    }

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .background(Color(0xFF111B21))
            .clickable(onClick = onTap)
            .then(
                if (selectionNumber != null) {
                    Modifier.border(2.5.dp, BrandGreen)
                } else {
                    Modifier
                }
            ),
    ) {
        if (item.isVideo) {
            if (videoThumb != null) {
                Image(
                    bitmap = videoThumb!!.asImageBitmap(),
                    contentDescription = "Recent video",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            item.durationSec?.let { dur ->
                val mm = dur / 60L
                val ss = (dur % 60L).toString().padStart(2, '0')
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .background(Color.Black.copy(alpha = 0.56f), RoundedCornerShape(topEnd = 6.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Videocam,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp),
                    )
                    Text(
                        text = "$mm:$ss",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        } else {
            AsyncImage(
                model = item.file,
                contentDescription = "Recent photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Top-right selection circle for multi-select (48dp touch target)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(48.dp)
                .clickable(onClick = onToggleSelect),
            contentAlignment = Alignment.TopEnd,
        ) {
            Box(
                modifier = Modifier
                    .padding(5.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (selectionNumber != null) BrandGreen else Color.Black.copy(alpha = 0.35f))
                    .border(1.4.dp, if (selectionNumber != null) BrandGreen else Color.White.copy(alpha = 0.85f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                if (selectionNumber != null) {
                    Text(
                        text = selectionNumber.toString(),
                        color = Color(0xFF0B141A),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}
