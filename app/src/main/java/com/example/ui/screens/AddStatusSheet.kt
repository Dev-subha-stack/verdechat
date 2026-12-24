package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GifBox
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.MediaHelper
import com.example.ui.components.pressScale
import com.example.ui.theme.LocalVerdeColors

/**
 * WhatsApp-inspired "Add status" bottom sheet:
 * - Centered header with close button
 * - Row of circular status action shortcuts (Text, GIF, Gallery, Camera)
 * - Inline 3-column zero-permission recent photos grid with Camera tile & floating Photo Picker button
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddStatusSheet(
    onDismiss: () -> Unit,
    onOpenTextStatus: () -> Unit,
    onOpenGifStatus: () -> Unit,
    onPickFromGallery: () -> Unit,
    onOpenCamera: () -> Unit,
    onSelectRecentPhoto: (Uri) -> Unit,
) {
    val context = LocalContext.current
    val verde = LocalVerdeColors.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val sheetBg = if (verde.isDark) Color(0xFF121B22) else Color.White
    val actionBg = if (verde.isDark) Color(0xFF202C33) else Color(0xFFF0F2F5)
    val tileBg = if (verde.isDark) Color(0xFF1C262C) else Color(0xFFF0F2F5)
    val borderCol = if (verde.isDark) Color(0xFF2A3942) else Color(0xFFE2E8F0)

    var recentPhotos by remember { mutableStateOf<List<MediaHelper.LocalRecentMediaItem>>(emptyList()) }
    LaunchedEffect(Unit) {
        recentPhotos = MediaHelper.listAppRecentMedia(context, filter = "PHOTOS", maxItems = 30)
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
                    .padding(top = 10.dp, bottom = 2.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(verde.textSecondary.copy(alpha = 0.38f)),
            )
        },
        modifier = Modifier.testTag("add_status_sheet"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
            ) {
                // Header: X close | Add status
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.align(Alignment.CenterStart),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close",
                            tint = verde.textPrimary,
                        )
                    }
                    Text(
                        text = "Add status",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp,
                        color = verde.textPrimary,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Quick action circular buttons (Text, GIF, Gallery, Camera)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    StatusSheetActionCircle(
                        icon = Icons.Filled.Edit,
                        label = "Text",
                        circleBg = actionBg,
                        iconTint = verde.textPrimary,
                        testTag = "add_status_text_action",
                        onClick = {
                            onDismiss()
                            onOpenTextStatus()
                        },
                    )
                    StatusSheetActionCircle(
                        icon = Icons.Filled.GifBox,
                        label = "GIF",
                        circleBg = actionBg,
                        iconTint = verde.textPrimary,
                        testTag = "add_status_gif_action",
                        onClick = {
                            onDismiss()
                            onOpenGifStatus()
                        },
                    )
                    StatusSheetActionCircle(
                        icon = Icons.Filled.PhotoLibrary,
                        label = "Gallery",
                        circleBg = actionBg,
                        iconTint = verde.textPrimary,
                        testTag = "add_status_gallery_action",
                        onClick = {
                            onDismiss()
                            onPickFromGallery()
                        },
                    )
                    StatusSheetActionCircle(
                        icon = Icons.Filled.CameraAlt,
                        label = "Camera",
                        circleBg = actionBg,
                        iconTint = verde.textPrimary,
                        testTag = "add_status_camera_action",
                        onClick = {
                            onDismiss()
                            onOpenCamera()
                        },
                    )
                }

                Spacer(Modifier.height(18.dp))

                // "Recents ▾" header row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            onDismiss()
                            onPickFromGallery()
                        }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "Recents",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = verde.textPrimary,
                    )
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = "Choose from gallery",
                        tint = verde.textPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }

                Spacer(Modifier.height(6.dp))

                // 3-column grid: Camera tile + recent app-owned photos + All media shortcut tile
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    contentPadding = PaddingValues(start = 6.dp, end = 6.dp, bottom = 76.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 240.dp, max = 380.dp),
                ) {
                    item(key = "camera_tile") {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .aspectRatio(0.86f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(tileBg)
                                .clickable {
                                    onDismiss()
                                    onOpenCamera()
                                }
                                .testTag("add_status_camera_tile"),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CameraAlt,
                                    contentDescription = "Take photo",
                                    tint = verde.brandGreen,
                                    modifier = Modifier.size(30.dp),
                                )
                                Text(
                                    text = "Camera",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = verde.textPrimary,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }

                    items(recentPhotos, key = { it.file.absolutePath }) { item ->
                        Box(
                            modifier = Modifier
                                .aspectRatio(0.86f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(tileBg)
                                .clickable {
                                    onDismiss()
                                    onSelectRecentPhoto(item.uri)
                                },
                        ) {
                            AsyncImage(
                                model = item.uri,
                                contentDescription = "Recent photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }

                    if (recentPhotos.size < 5) {
                        item(key = "gallery_tile") {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .aspectRatio(0.86f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(tileBg)
                                    .border(0.5.dp, borderCol, RoundedCornerShape(6.dp))
                                    .clickable {
                                        onDismiss()
                                        onPickFromGallery()
                                    }
                                    .testTag("add_status_all_media_tile"),
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PhotoLibrary,
                                        contentDescription = "Browse all photos",
                                        tint = verde.accent,
                                        modifier = Modifier.size(28.dp),
                                    )
                                    Text(
                                        text = "All photos",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = verde.textPrimary,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Floating stacked-gallery button at bottom-right matching WhatsApp
            Surface(
                color = if (verde.isDark) Color(0xFF202C33) else Color.White,
                shape = RoundedCornerShape(16.dp),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 18.dp, bottom = 18.dp)
                    .size(52.dp)
                    .border(0.5.dp, borderCol, RoundedCornerShape(16.dp))
                    .clip(RoundedCornerShape(16.dp))
                    .pressScale(0.92f)
                    .clickable {
                        onDismiss()
                        onPickFromGallery()
                    }
                    .testTag("add_status_browse_gallery_fab"),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.PhotoLibrary,
                        contentDescription = "Open photo gallery",
                        tint = verde.textPrimary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusSheetActionCircle(
    icon: ImageVector,
    label: String,
    circleBg: Color,
    iconTint: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    val verde = LocalVerdeColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(72.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag(testTag),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(circleBg),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = verde.textPrimary,
            fontWeight = FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
