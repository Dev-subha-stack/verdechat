package com.example.ui.screens

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Hd
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.MediaHelper
import com.example.data.MediaPreviewDraft
import com.example.ui.components.pressScale
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.EmeraldPrimary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * WhatsApp-style full-screen multi-media preview screen:
 * - Swipeable HorizontalPager for multiple photos and videos
 * - Bottom thumbnail strip with active highlight, remove button, and "+" add-more picker
 * - Standard (default) vs HD quality toggle pill in the top bar
 * - Per-item caption input pill and instant Send button (uploads run in background in chat)
 */
@Composable
fun MultiMediaPreviewDialog(
    initialUris: List<Uri>,
    recipientName: String,
    initialCaption: String = "",
    initialIsHd: Boolean = false,
    onDismiss: () -> Unit,
    onSend: (items: List<MediaPreviewDraft>, isHd: Boolean) -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val drafts = remember(initialUris) {
        mutableStateListOf<MediaPreviewDraft>().apply {
            initialUris.forEachIndexed { idx, uri ->
                add(
                    MediaPreviewDraft(
                        id = "${UUID.randomUUID().toString().take(8)}_$idx",
                        uri = uri,
                        isVideo = MediaHelper.isVideoUri(context, uri),
                        caption = if (idx == 0) initialCaption else "",
                    )
                )
            }
        }
    }

    var isHd by remember(initialIsHd) { mutableStateOf(initialIsHd) }
    var qualityHint by remember { mutableStateOf<String?>(null) }

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { drafts.size.coerceAtLeast(1) })

    val addMoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(20)
    ) { picked ->
        if (picked.isNotEmpty()) {
            val existing = drafts.map { it.uri }.toSet()
            val newItems = picked
                .filterNot { it in existing }
                .take((20 - drafts.size).coerceAtLeast(0))
                .mapIndexed { idx, uri ->
                    MediaPreviewDraft(
                        id = "${UUID.randomUUID().toString().take(8)}_a$idx",
                        uri = uri,
                        isVideo = MediaHelper.isVideoUri(context, uri),
                        caption = "",
                    )
                }
            if (newItems.isNotEmpty()) {
                val firstNewIdx = drafts.size
                drafts.addAll(newItems)
                scope.launch { pagerState.animateScrollToPage(firstNewIdx) }
            }
        }
    }

    LaunchedEffect(qualityHint) {
        if (qualityHint != null) {
            delay(2000L)
            qualityHint = null
        }
    }

    val currentIndex = pagerState.currentPage.coerceIn(0, (drafts.size - 1).coerceAtLeast(0))
    val currentDraft = drafts.getOrNull(currentIndex)

    var metaLabel by remember(currentDraft?.uri, currentDraft?.isVideo, isHd) { mutableStateOf<String?>(null) }
    LaunchedEffect(currentDraft?.uri, currentDraft?.isVideo, isHd) {
        val item = currentDraft ?: return@LaunchedEffect
        val sizeBytes = MediaHelper.getFileSizeBytes(context, item.uri)
        val sizeStr = if (sizeBytes > 0L) MediaHelper.formatByteSize(sizeBytes) else null
        val dimOrDur = if (item.isVideo) {
            MediaHelper.getVideoMetadataLabel(context, item.uri).first
        } else {
            MediaHelper.getImageDimensionsLabel(context, item.uri)
        }
        val parts = buildList {
            if (!dimOrDur.isNullOrBlank()) add(dimOrDur)
            if (sizeStr != null) add(sizeStr)
        }
        metaLabel = parts.joinToString(" • ").ifBlank { null }
    }

    if (drafts.isEmpty()) {
        onDismiss()
        return
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .testTag("multi_media_preview_dialog"),
        ) {
            // Swipeable full-screen media stage
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val item = drafts.getOrNull(page) ?: return@HorizontalPager
                if (item.isVideo) {
                    var videoThumb by remember(item.uri) { mutableStateOf<Bitmap?>(null) }
                    LaunchedEffect(item.uri) {
                        videoThumb = MediaHelper.extractVideoThumbnailFromUri(context, item.uri)
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 60.dp, bottom = 186.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (videoThumb != null) {
                            Image(
                                bitmap = videoThumb!!.asImageBitmap(),
                                contentDescription = "Selected video",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color(0xFF0E1A22)),
                            )
                        }
                        Surface(
                            color = Color.Black.copy(alpha = 0.56f),
                            shape = CircleShape,
                            modifier = Modifier.size(72.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.PlayCircleFilled,
                                    contentDescription = "Video ready to send",
                                    tint = Color.White.copy(alpha = 0.92f),
                                    modifier = Modifier.size(58.dp),
                                )
                            }
                        }
                    }
                } else {
                    AsyncImage(
                        model = item.uri,
                        contentDescription = "Selected photo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 60.dp, bottom = 186.dp),
                    )
                }
            }

            // Subtle top scrim
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                        )
                    ),
            )

            // Subtle bottom scrim
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                        )
                    ),
            )

            // Top bar: Close | HD toggle | Remove
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.5f),
                    shape = CircleShape,
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("media_preview_cancel_icon"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close preview",
                            tint = Color.White,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val hdBg by animateColorAsState(
                        targetValue = if (isHd) EmeraldPrimary else Color.Black.copy(alpha = 0.55f),
                        animationSpec = tween(180),
                        label = "hdPillBg",
                    )
                    Surface(
                        color = hdBg,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isHd) BrandGreen else Color.White.copy(alpha = 0.4f),
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .pressScale(0.94f)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isHd = !isHd
                                qualityHint = if (isHd) {
                                    "HD quality • sharper photo detail"
                                } else {
                                    "Standard quality • faster upload"
                                }
                            }
                            .testTag("media_preview_hd_toggle"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Hd,
                                contentDescription = if (isHd) "HD quality enabled" else "Standard quality enabled",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = if (isHd) "HD" else "Standard",
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }

                    if (drafts.size > 1) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.5f),
                            shape = CircleShape,
                        ) {
                            IconButton(
                                onClick = {
                                    val removeIdx = currentIndex
                                    drafts.removeAt(removeIdx)
                                    val nextPage = removeIdx.coerceAtMost(drafts.lastIndex.coerceAtLeast(0))
                                    scope.launch { pagerState.scrollToPage(nextPage) }
                                },
                                modifier = Modifier.testTag("media_preview_remove_item"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Remove selected item",
                                    tint = Color.White,
                                )
                            }
                        }
                    }
                }
            }

            // Quality toggle hint or file metadata pill
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 66.dp),
            ) {
                AnimatedVisibility(
                    visible = qualityHint != null,
                    enter = fadeIn(tween(140)),
                    exit = fadeOut(tween(220)),
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(
                            text = qualityHint.orEmpty(),
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
                if (qualityHint == null && !metaLabel.isNullOrBlank()) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Text(
                            text = if (drafts.size > 1) "${currentIndex + 1}/${drafts.size} • $metaLabel" else metaLabel.orEmpty(),
                            color = Color.White.copy(alpha = 0.9f),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            // Bottom WhatsApp-style controls: thumbnail strip + caption pill + send button + recipient chip
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Thumbnail strip + Add more
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    itemsIndexed(drafts, key = { _, d -> d.id }) { idx, draft ->
                        val selected = idx == currentIndex
                        var thumbBmp by remember(draft.uri, draft.isVideo) { mutableStateOf<Bitmap?>(null) }
                        if (draft.isVideo) {
                            LaunchedEffect(draft.uri) {
                                thumbBmp = MediaHelper.extractVideoThumbnailFromUri(context, draft.uri)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) BrandGreen else Color.White.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .clickable {
                                    scope.launch { pagerState.animateScrollToPage(idx) }
                                }
                                .testTag("media_preview_thumb_$idx"),
                        ) {
                            if (draft.isVideo) {
                                if (thumbBmp != null) {
                                    Image(
                                        bitmap = thumbBmp!!.asImageBitmap(),
                                        contentDescription = "Video thumbnail",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color(0xFF1A2A33)),
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Filled.Videocam,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(3.dp)
                                        .size(14.dp),
                                )
                            } else {
                                AsyncImage(
                                    model = draft.uri,
                                    contentDescription = "Photo thumbnail",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }

                    if (drafts.size < 20) {
                        item(key = "add_more_media") {
                            Surface(
                                color = Color(0xFF1F2C34).copy(alpha = 0.9f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        addMoreLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                        )
                                    }
                                    .testTag("media_preview_add_more"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.AddPhotoAlternate,
                                        contentDescription = "Add more media",
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Caption pill + instant Send button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        color = Color(0xFF1F2C34).copy(alpha = 0.94f),
                        shape = RoundedCornerShape(26.dp),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 13.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            val captionText = currentDraft?.caption.orEmpty()
                            if (captionText.isEmpty()) {
                                Text(
                                    text = "Add a caption...",
                                    color = Color.White.copy(alpha = 0.62f),
                                    fontSize = 16.sp,
                                )
                            }
                            BasicTextField(
                                value = captionText,
                                onValueChange = { updated ->
                                    if (currentIndex in drafts.indices) {
                                        drafts[currentIndex] = drafts[currentIndex].copy(
                                            caption = updated.take(1000)
                                        )
                                    }
                                },
                                textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                                cursorBrush = SolidColor(BrandGreen),
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("media_preview_caption_input"),
                            )
                        }
                    }

                    Box(modifier = Modifier.size(54.dp)) {
                        Surface(
                            color = EmeraldPrimary,
                            shape = CircleShape,
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .size(52.dp)
                                .align(Alignment.Center)
                                .clip(CircleShape)
                                .pressScale(0.9f)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSend(drafts.toList(), isHd)
                                }
                                .testTag("media_preview_send_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = if (drafts.size > 1) "Send ${drafts.size} items" else "Send",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        if (drafts.size > 1) {
                            Surface(
                                color = BrandGreen,
                                shape = CircleShape,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .border(1.5.dp, Color.Black, CircleShape),
                            ) {
                                Text(
                                    text = drafts.size.toString(),
                                    color = Color(0xFF0B141A),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                }

                // Recipient pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Surface(
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(
                            text = recipientName,
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                    if (isHd) {
                        Text(
                            text = "HD enabled",
                            color = BrandGreen,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}
