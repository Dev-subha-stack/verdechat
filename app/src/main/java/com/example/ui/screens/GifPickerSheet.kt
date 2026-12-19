package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GifBox
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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

private val gifCategoryChips = listOf("Trending", "Love", "Funny", "Celebrate", "Hello", "Yes", "Sad")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GifPickerSheet(
    title: String = "Choose a GIF",
    onDismiss: () -> Unit,
    onSelectGif: (gifSource: String, label: String) -> Unit,
    onNotice: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val verde = LocalVerdeColors.current

    val klipyReady = remember { OnlineMediaClient.isKlipyConfigured() }
    var searchQuery by remember { mutableStateOf("") }
    var selectedChip by remember { mutableStateOf("Trending") }
    var gifs by remember { mutableStateOf<List<OnlineGifItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isEncodingLocal by remember { mutableStateOf(false) }

    val deviceGifPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isEncodingLocal = true
                val encoded = MediaHelper.encodeGifUriToDataUrl(context, uri)
                isEncodingLocal = false
                if (encoded != null) {
                    onSelectGif(encoded, "GIF")
                    onDismiss()
                } else {
                    onNotice("GIF is too large (max ~640 KB). Pick a smaller GIF.")
                }
            }
        }
    }

    LaunchedEffect(searchQuery, selectedChip, klipyReady) {
        if (!klipyReady) return@LaunchedEffect
        val effectiveQuery = searchQuery.trim().ifBlank {
            if (selectedChip == "Trending") "" else selectedChip
        }
        isLoading = true
        errorMsg = null
        if (searchQuery.isNotBlank()) delay(320L)
        val result = if (effectiveQuery.isBlank()) {
            OnlineMediaClient.fetchTrendingGifs(24)
        } else {
            OnlineMediaClient.searchGifs(effectiveQuery, 24)
        }
        isLoading = false
        result
            .onSuccess { gifs = it }
            .onFailure {
                gifs = emptyList()
                errorMsg = "Could not load GIFs right now."
            }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("gif_picker_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(verde.accent.copy(alpha = 0.16f)),
                ) {
                    Icon(
                        imageVector = Icons.Filled.GifBox,
                        contentDescription = null,
                        tint = verde.accent,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = if (klipyReady) "Powered by KLIPY • Tap to send" else "Pick from device or connect KLIPY",
                        style = MaterialTheme.typography.bodySmall,
                        color = verde.textSecondary,
                    )
                }
            }

            OutlinedButton(
                onClick = { deviceGifPicker.launch("image/gif") },
                enabled = !isEncodingLocal,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("gif_pick_device_button"),
            ) {
                if (isEncodingLocal) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("Loading GIF...")
                } else {
                    Icon(
                        imageVector = Icons.Filled.FolderOpen,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Choose GIF from device")
                }
            }

            if (klipyReady) {
                Surface(
                    color = verde.chipUnselectedBg,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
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
                                    text = "Search KLIPY GIFs...",
                                    color = verde.textSecondary,
                                    fontSize = 15.sp,
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it.take(80) },
                                singleLine = true,
                                textStyle = TextStyle(color = verde.textPrimary, fontSize = 15.sp),
                                cursorBrush = SolidColor(verde.accent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("gif_search_input"),
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(32.dp),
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

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    items(gifCategoryChips) { chip ->
                        val selected = selectedChip == chip && searchQuery.isBlank()
                        FilterChip(
                            selected = selected,
                            onClick = {
                                searchQuery = ""
                                selectedChip = chip
                            },
                            label = { Text(chip) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = verde.accent.copy(alpha = 0.2f),
                                selectedLabelColor = verde.accent,
                            ),
                        )
                    }
                }

                HorizontalDivider(color = verde.divider, thickness = 0.5.dp)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 240.dp, max = 360.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        isLoading -> {
                            CircularProgressIndicator(color = verde.accent)
                        }
                        errorMsg != null -> {
                            Text(
                                text = errorMsg ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = verde.textSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                        gifs.isEmpty() -> {
                            Text(
                                text = "No GIFs found for that search.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = verde.textSecondary,
                            )
                        }
                        else -> {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(3),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(gifs, key = { it.id }) { gif ->
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(0.5.dp, verde.divider, RoundedCornerShape(10.dp))
                                            .pressScale(0.94f)
                                            .clickable {
                                                onSelectGif(gif.fullUrl, gif.title)
                                                onDismiss()
                                            }
                                            .testTag("gif_item_${gif.id}"),
                                    ) {
                                        AnimatedGifImage(
                                            source = gif.previewUrl,
                                            contentDescription = gif.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                        Surface(
                                            color = Color.Black.copy(alpha = 0.55f),
                                            shape = RoundedCornerShape(4.dp),
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(4.dp),
                                        ) {
                                            Text(
                                                text = "GIF",
                                                color = Color.White,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "Online GIF search needs a KLIPY key",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "Add your KLIPY_API_KEY in the AI Studio Secrets panel to browse trending GIFs directly in the app. You can still pick and send GIFs from your device right now.",
                            style = MaterialTheme.typography.bodySmall,
                            color = verde.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}
