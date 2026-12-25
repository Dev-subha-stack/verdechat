package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import androidx.compose.foundation.Image
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.ui.graphics.asImageBitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.material3.minimumInteractiveComponentSize
import com.example.data.CountryRegion
import com.example.data.MediaHelper
import com.example.data.OnlineMediaClient
import com.example.data.OnlineSongTrack
import com.example.data.PreferencesManager
import com.example.data.SongSource
import com.example.data.VoiceNotePlayer
import com.example.ui.components.AnimatedGifImage
import com.example.ui.components.pressScale
import com.example.ui.theme.LocalVerdeColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun StatusMusicStickerPill(
    title: String,
    artist: String,
    isPlaying: Boolean,
    isMuted: Boolean = false,
    onToggleMute: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val verde = LocalVerdeColors.current
    val activeAudio = isPlaying && !isMuted
    val infinite = rememberInfiniteTransition(label = "statusMusicAnim")
    val discAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "musicDiscRotation",
    )
    val pulseGlow by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "musicPulseGlow",
    )
    val eq1 by infinite.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "eqBar1",
    )
    val eq2 by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 0.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 430, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "eqBar2",
    )
    val eq3 by infinite.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.96f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 310, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "eqBar3",
    )

    val borderColor by animateColorAsState(
        targetValue = if (activeAudio) verde.accent.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.24f),
        animationSpec = tween(250),
        label = "musicPillBorder",
    )
    val shape = RoundedCornerShape(26.dp)
    Surface(
        color = Color.Black.copy(alpha = 0.56f),
        shape = shape,
        modifier = modifier
            .widthIn(max = 296.dp)
            .border(1.dp, borderColor, shape)
            .clip(shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(
                start = 7.dp,
                end = if (onToggleMute != null || onRemove != null) 2.dp else 14.dp,
                top = 4.dp,
                bottom = 4.dp,
            ),
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (activeAudio) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .scale(pulseGlow)
                            .clip(CircleShape)
                            .background(verde.accent.copy(alpha = 0.34f)),
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(verde.accent, Color(0xFF1E88E5))
                            )
                        )
                        .rotate(if (activeAudio) discAngle else 0f),
                ) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
            Spacer(Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f, fill = false)) {
                Text(
                    text = title.ifBlank { "Status Song" },
                    color = Color.White,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = artist.ifBlank { "Music" },
                        color = Color.White.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (activeAudio) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.Bottom,
                            modifier = Modifier.height(10.dp),
                        ) {
                            listOf(eq1, eq2, eq3).forEach { level ->
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .height((level * 10f).dp.coerceAtLeast(2.5.dp))
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(verde.accent),
                                )
                            }
                        }
                    }
                }
            }
            if (onToggleMute != null) {
                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier.testTag("status_music_mute_button"),
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = if (isMuted) "Unmute song" else "Mute song",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
            } else if (onRemove != null) {
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.testTag("status_music_remove_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Remove song",
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatusMusicPickerSheet(
    currentTrack: MediaHelper.AudioTrackInfo?,
    onDismiss: () -> Unit,
    onAttachTrack: (MediaHelper.AudioTrackInfo) -> Unit,
    onRemoveTrack: () -> Unit,
    onNotice: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val verde = LocalVerdeColors.current
    val prefs = remember(context) { PreferencesManager(context) }

    val savedCountryOverride by prefs.musicCountryCode.collectAsState(initial = null)
    val detectedCountryCode = remember(context) { OnlineMediaClient.detectUserCountryCode(context) }
    val effectiveCountryCode = savedCountryOverride ?: detectedCountryCode
    val activeRegion = remember(effectiveCountryCode) {
        OnlineMediaClient.regionForCode(effectiveCountryCode)
    }

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Search songs online, 1 = On device
    var songQuery by remember { mutableStateOf("") }
    var selectedMood by remember { mutableStateOf("Trending") }
    var selectedSource by remember { mutableStateOf(SongSource.ALL) }
    var showCountryPicker by remember { mutableStateOf(false) }
    var onlineTracks by remember { mutableStateOf<List<OnlineSongTrack>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var searchError by remember { mutableStateOf<String?>(null) }

    var draftTrack by remember(currentTrack) { mutableStateOf(currentTrack) }
    var localMeta by remember { mutableStateOf<MediaHelper.LocalAudioMetadata?>(null) }
    var trimStartSec by remember { mutableLongStateOf(0L) }
    var trimDurationSec by remember { mutableLongStateOf(15L) }
    var title by remember(currentTrack) { mutableStateOf(currentTrack?.title.orEmpty()) }
    var artist by remember(currentTrack) { mutableStateOf(currentTrack?.artist.orEmpty()) }
    var isProcessing by remember { mutableStateOf(false) }
    var previewingKey by remember { mutableStateOf<String?>(null) }

    val localArtworkBitmap = remember(localMeta?.artworkBytes) {
        val bytes = localMeta?.artworkBytes ?: return@remember null
        runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }.getOrNull()
    }

    val previewPlayer = remember { VoiceNotePlayer(context) }
    DisposableEffect(Unit) {
        onDispose { previewPlayer.stop() }
    }

    // Auto-stop local clip preview when the trimmed window ends
    LaunchedEffect(previewingKey, trimDurationSec) {
        if (previewingKey == "local_trim") {
            delay(trimDurationSec.coerceIn(3L, 30L) * 1000L)
            if (previewingKey == "local_trim") {
                previewPlayer.stop()
                previewingKey = null
            }
        }
    }

    // Reset mood chip if the selected country doesn't list it
    LaunchedEffect(activeRegion.code) {
        if (selectedMood !in activeRegion.moodChips) {
            selectedMood = activeRegion.moodChips.firstOrNull() ?: "Trending"
        }
    }

    LaunchedEffect(activeTab, songQuery, selectedMood, activeRegion.code, selectedSource) {
        if (activeTab != 0) return@LaunchedEffect
        isSearching = true
        searchError = null
        val trimmed = songQuery.trim()
        if (trimmed.isNotEmpty()) {
            delay(300L)
        }
        val result = OnlineMediaClient.fetchSongsBySource(
            source = selectedSource,
            query = trimmed,
            mood = selectedMood,
            countryCode = activeRegion.code,
            limit = 30,
        )
        result
            .onSuccess { list ->
                isSearching = false
                onlineTracks = list
            }
            .onFailure {
                isSearching = false
                onlineTracks = emptyList()
                searchError = "Could not load songs from ${selectedSource.label}. Check connection, switch source, or pick a song from your device."
            }
    }

    val audioPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            previewPlayer.stop()
            previewingKey = null
            scope.launch {
                isProcessing = true
                val meta = MediaHelper.inspectLocalAudio(context, uri)
                isProcessing = false
                if (meta != null) {
                    localMeta = meta
                    draftTrack = null
                    title = meta.title
                    artist = meta.artist
                    trimStartSec = 0L
                    trimDurationSec = meta.durationSec.coerceIn(3L, 15L)
                } else {
                    onNotice("Could not read that audio file. Please pick an MP3, M4A, AAC, WAV, or OGG file.")
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            previewPlayer.stop()
            onDismiss()
        },
        modifier = Modifier.testTag("status_music_picker_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(verde.accent.copy(alpha = 0.16f)),
                ) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = verde.accent,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Add song to status",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = if (activeTab == 0) {
                            "iTunes, Deezer & Audius • ${activeRegion.flag} ${activeRegion.name}"
                        } else {
                            "Trim any song from your phone (no permission needed)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = verde.textSecondary,
                    )
                }
                if (currentTrack != null) {
                    TextButton(
                        onClick = {
                            previewPlayer.stop()
                            onRemoveTrack()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("status_music_sheet_remove_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Remove", color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            TabRow(
                selectedTabIndex = activeTab,
                containerColor = Color.Transparent,
                contentColor = verde.accent,
                indicator = { tabPositions ->
                    if (activeTab < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[activeTab]),
                            color = verde.accent,
                        )
                    }
                },
            ) {
                Tab(
                    selected = activeTab == 0,
                    onClick = {
                        previewPlayer.stop()
                        previewingKey = null
                        activeTab = 0
                    },
                    text = { Text("Search music") },
                    modifier = Modifier.testTag("status_music_tab_online"),
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = {
                        previewPlayer.stop()
                        previewingKey = null
                        activeTab = 1
                    },
                    text = { Text("On device") },
                    modifier = Modifier.testTag("status_music_tab_device"),
                )
            }

            if (activeTab == 0) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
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
                                if (songQuery.isEmpty()) {
                                    Text(
                                        text = "Search songs or artists...",
                                        color = verde.textSecondary,
                                        fontSize = 15.sp,
                                    )
                                }
                                BasicTextField(
                                    value = songQuery,
                                    onValueChange = { songQuery = it.take(80) },
                                    singleLine = true,
                                    textStyle = TextStyle(color = verde.textPrimary, fontSize = 15.sp),
                                    cursorBrush = SolidColor(verde.accent),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("status_song_search_input"),
                                )
                            }
                            if (songQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = { songQuery = "" },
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
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        items(SongSource.entries) { src ->
                            val isSelected = selectedSource == src
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    previewPlayer.stop()
                                    previewingKey = null
                                    selectedSource = src
                                },
                                leadingIcon = if (src == SongSource.AUDIUS) {
                                    {
                                        Icon(
                                            imageVector = Icons.Filled.GraphicEq,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                } else null,
                                label = {
                                    Text(
                                        when (src) {
                                            SongSource.ALL -> "All sources"
                                            SongSource.ITUNES -> "iTunes"
                                            SongSource.DEEZER -> "Deezer"
                                            SongSource.AUDIUS -> "Audius Full"
                                        }
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = verde.accent,
                                    selectedLabelColor = Color.White,
                                    selectedLeadingIconColor = Color.White,
                                ),
                                modifier = Modifier.testTag("status_song_source_${src.name.lowercase()}"),
                            )
                        }
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        item(key = "country_selector_chip") {
                            FilterChip(
                                selected = savedCountryOverride != null,
                                onClick = { showCountryPicker = true },
                                leadingIcon = {
                                    Text(
                                        text = activeRegion.flag,
                                        fontSize = 14.sp,
                                    )
                                },
                                label = { Text(activeRegion.code) },
                                trailingIcon = {
                                    Icon(
                                        imageVector = Icons.Filled.ArrowDropDown,
                                        contentDescription = "Change country",
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = verde.accent.copy(alpha = 0.2f),
                                    selectedLabelColor = verde.accent,
                                ),
                                modifier = Modifier.testTag("status_song_country_chip"),
                            )
                        }
                        items(activeRegion.moodChips) { mood ->
                            val selected = selectedMood == mood && songQuery.isBlank()
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    songQuery = ""
                                    selectedMood = mood
                                },
                                label = {
                                    Text(
                                        if (mood == "Trending") "Top in ${activeRegion.name}" else mood
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = verde.accent.copy(alpha = 0.2f),
                                    selectedLabelColor = verde.accent,
                                ),
                                modifier = Modifier.testTag("status_song_mood_${mood.lowercase()}"),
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
                            isSearching -> CircularProgressIndicator(color = verde.accent)
                            searchError != null -> Text(
                                text = searchError ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = verde.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(20.dp),
                            )
                            onlineTracks.isEmpty() -> Text(
                                text = "No matching songs found.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = verde.textSecondary,
                            )
                            else -> LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                items(onlineTracks, key = { it.id }) { track ->
                                    val isThisPlaying = previewingKey == track.id
                                    val isCurrent = currentTrack?.dataUrl == track.playbackRef ||
                                        currentTrack?.dataUrl == track.previewUrl
                                    Surface(
                                        color = if (isCurrent) verde.accent.copy(alpha = 0.1f) else Color.Transparent,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                previewPlayer.stop()
                                                previewingKey = null
                                                onAttachTrack(track.toAudioTrackInfo())
                                                onDismiss()
                                            }
                                            .testTag("online_song_item_${track.id}"),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(verde.accent.copy(alpha = 0.16f)),
                                            ) {
                                                if (!track.artworkUrl.isNullOrBlank()) {
                                                    AsyncImage(
                                                        model = track.artworkUrl,
                                                        contentDescription = track.title,
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.fillMaxSize(),
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Filled.MusicNote,
                                                        contentDescription = null,
                                                        tint = verde.accent,
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = track.title,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    Text(
                                                        text = "${track.artist} • ${formatSongDuration(track.durationSec)}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = verde.textSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f, fill = false),
                                                    )
                                                    Surface(
                                                        color = if (track.isFullTrack) {
                                                            verde.accent.copy(alpha = 0.16f)
                                                        } else {
                                                            verde.chipUnselectedBg
                                                        },
                                                        shape = RoundedCornerShape(6.dp),
                                                    ) {
                                                        Text(
                                                            text = if (track.isFullTrack) "${track.source.badge} • Full" else track.source.badge,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Medium,
                                                            color = if (track.isFullTrack) verde.accent else verde.textSecondary,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                        )
                                                    }
                                                }
                                            }
                                            IconButton(
                                                onClick = {
                                                    if (isThisPlaying) {
                                                        previewPlayer.stop()
                                                        previewingKey = null
                                                    } else {
                                                        val started = previewPlayer.play(
                                                            dataUrl = track.previewUrl,
                                                            looping = false,
                                                            muted = false,
                                                            onCompletion = { previewingKey = null },
                                                        )
                                                        previewingKey = if (started) track.id else null
                                                        if (!started) {
                                                            onNotice("Could not stream preview.")
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.testTag("online_song_preview_${track.id}"),
                                            ) {
                                                Icon(
                                                    imageVector = if (isThisPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                                    contentDescription = if (isThisPlaying) "Stop preview" else "Preview song",
                                                    tint = if (isThisPlaying) verde.accent else verde.textPrimary,
                                                )
                                            }
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(verde.accent.copy(alpha = if (isCurrent) 1f else 0.14f)),
                                            ) {
                                                Icon(
                                                    imageVector = if (isCurrent) Icons.Filled.Check else Icons.Filled.MusicNote,
                                                    contentDescription = "Select song",
                                                    tint = if (isCurrent) Color.White else verde.accent,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 460.dp)
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "pick_local_audio") {
                        OutlinedButton(
                            onClick = { audioPicker.launch("audio/*") },
                            enabled = !isProcessing,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("status_choose_audio_button"),
                        ) {
                            if (isProcessing) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Text("Preparing clip...")
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.AudioFile,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (localMeta == null && draftTrack == null) "Choose any song from device"
                                    else "Choose a different song"
                                )
                            }
                        }
                    }

                    val selectedLocal = localMeta
                    if (selectedLocal != null) {
                        item(key = "local_trimmer") {
                            val totalSec = selectedLocal.durationSec.coerceAtLeast(1L)
                            val maxClipSec = totalSec.coerceAtMost(30L)
                            val durationOptions = remember(totalSec) {
                                listOf(10L, 15L, 20L, 25L, 30L)
                                    .filter { it <= totalSec }
                                    .ifEmpty { listOf(totalSec) }
                            }
                            val effectiveClipSec = trimDurationSec.coerceIn(1L, maxClipSec)
                            val maxStartSec = (totalSec - effectiveClipSec).coerceAtLeast(0L)
                            val effectiveStartSec = trimStartSec.coerceIn(0L, maxStartSec)
                            val isTrimPreviewing = previewingKey == "local_trim"

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    ) {
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(52.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(verde.accent.copy(alpha = 0.16f)),
                                        ) {
                                            if (localArtworkBitmap != null) {
                                                Image(
                                                    bitmap = localArtworkBitmap,
                                                    contentDescription = title.ifBlank { selectedLocal.title },
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize(),
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Filled.MusicNote,
                                                    contentDescription = null,
                                                    tint = verde.accent,
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = title.ifBlank { selectedLocal.title },
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "${artist.ifBlank { selectedLocal.artist }} • ${formatSongDuration(totalSec)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = verde.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                if (isTrimPreviewing) {
                                                    previewPlayer.stop()
                                                    previewingKey = null
                                                } else {
                                                    val started = previewPlayer.playUri(
                                                        uri = selectedLocal.uri,
                                                        startPositionMs = (effectiveStartSec * 1000L).toInt(),
                                                        looping = false,
                                                        muted = false,
                                                        onCompletion = { previewingKey = null },
                                                    )
                                                    previewingKey = if (started) "local_trim" else null
                                                    if (!started) {
                                                        onNotice("Could not preview this audio file.")
                                                    }
                                                }
                                            },
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(verde.accent)
                                                .testTag("status_music_preview_button"),
                                        ) {
                                            Icon(
                                                imageVector = if (isTrimPreviewing) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                                contentDescription = if (isTrimPreviewing) "Stop preview" else "Preview clip",
                                                tint = Color.White,
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    color = verde.chipUnselectedBg.copy(alpha = 0.7f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.ContentCut,
                                                contentDescription = null,
                                                tint = verde.accent,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "Trim highlight",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                text = "${formatSongDuration(effectiveStartSec)} – ${formatSongDuration(effectiveStartSec + effectiveClipSec)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = verde.accent,
                                            )
                                        }

                                        if (maxStartSec > 0L) {
                                            Slider(
                                                value = effectiveStartSec.toFloat(),
                                                onValueChange = { newVal ->
                                                    trimStartSec = newVal.toLong().coerceIn(0L, maxStartSec)
                                                },
                                                onValueChangeFinished = {
                                                    if (isTrimPreviewing) {
                                                        previewPlayer.playUri(
                                                            uri = selectedLocal.uri,
                                                            startPositionMs = (trimStartSec * 1000L).toInt(),
                                                            looping = false,
                                                            muted = false,
                                                            onCompletion = { previewingKey = null },
                                                        )
                                                    }
                                                },
                                                valueRange = 0f..maxStartSec.toFloat(),
                                                colors = SliderDefaults.colors(
                                                    thumbColor = verde.accent,
                                                    activeTrackColor = verde.accent,
                                                ),
                                                modifier = Modifier.testTag("status_trim_start_slider"),
                                            )
                                        }

                                        LazyRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            items(durationOptions) { opt ->
                                                val selected = effectiveClipSec == opt
                                                FilterChip(
                                                    selected = selected,
                                                    onClick = {
                                                        trimDurationSec = opt
                                                        val newMaxStart = (totalSec - opt).coerceAtLeast(0L)
                                                        if (trimStartSec > newMaxStart) trimStartSec = newMaxStart
                                                    },
                                                    label = { Text("${opt}s") },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = verde.accent,
                                                        selectedLabelColor = Color.White,
                                                    ),
                                                    modifier = Modifier.testTag("status_trim_duration_$opt"),
                                                )
                                            }
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = title,
                                    onValueChange = { title = it.take(100) },
                                    label = { Text("Song title") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("status_song_title_input"),
                                )

                                OutlinedTextField(
                                    value = artist,
                                    onValueChange = { artist = it.take(80) },
                                    label = { Text("Artist") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("status_song_artist_input"),
                                )

                                Button(
                                    onClick = {
                                        previewPlayer.stop()
                                        previewingKey = null
                                        scope.launch {
                                            isProcessing = true
                                            val encoded = MediaHelper.trimAndEncodeAudioClip(
                                                context = context,
                                                uri = selectedLocal.uri,
                                                startMs = effectiveStartSec * 1000L,
                                                clipDurationMs = effectiveClipSec * 1000L,
                                                title = title,
                                                artist = artist,
                                            )
                                            isProcessing = false
                                            if (encoded != null) {
                                                onAttachTrack(encoded)
                                                onDismiss()
                                            } else {
                                                onNotice("Could not compress this clip. Try a shorter duration (10s–15s) or another file.")
                                            }
                                        }
                                    },
                                    enabled = !isProcessing,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = verde.accent,
                                        contentColor = Color.White,
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .testTag("status_attach_music_confirm"),
                                ) {
                                    if (isProcessing) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("Trimming & optimizing...", fontWeight = FontWeight.SemiBold)
                                    } else {
                                        Icon(
                                            imageVector = Icons.Filled.ContentCut,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("Trim & attach ${effectiveClipSec}s clip", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    } else if (draftTrack != null) {
                        item(key = "existing_draft") {
                            val track = draftTrack ?: return@item
                            val localPreviewing = previewingKey == "local_draft"
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    ) {
                                        IconButton(
                                            onClick = {
                                                if (localPreviewing) {
                                                    previewPlayer.stop()
                                                    previewingKey = null
                                                } else {
                                                    scope.launch {
                                                        val resolved = OnlineMediaClient.resolvePlayableSongUrl(track.dataUrl)
                                                        if (resolved != null) {
                                                            val started = previewPlayer.play(
                                                                dataUrl = resolved,
                                                                looping = false,
                                                                muted = false,
                                                                onCompletion = { previewingKey = null },
                                                            )
                                                            previewingKey = if (started) "local_draft" else null
                                                            if (!started) onNotice("Could not preview this audio file.")
                                                        } else {
                                                            onNotice("Could not resolve preview URL.")
                                                        }
                                                    }
                                                }
                                            },
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(verde.accent)
                                                .testTag("status_music_preview_button"),
                                        ) {
                                            Icon(
                                                imageVector = if (localPreviewing) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                                contentDescription = if (localPreviewing) "Stop preview" else "Preview song",
                                                tint = Color.White,
                                            )
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = title.ifBlank { track.title },
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = "${artist.ifBlank { track.artist }} • ${formatSongDuration(track.durationSec)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = verde.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = title,
                                    onValueChange = { title = it.take(100) },
                                    label = { Text("Song title") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("status_song_title_input"),
                                )

                                OutlinedTextField(
                                    value = artist,
                                    onValueChange = { artist = it.take(80) },
                                    label = { Text("Artist") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("status_song_artist_input"),
                                )

                                Button(
                                    onClick = {
                                        previewPlayer.stop()
                                        onAttachTrack(
                                            track.copy(
                                                title = title.trim().ifBlank { "Status Song" }.take(100),
                                                artist = artist.trim().ifBlank { "Music" }.take(80),
                                            )
                                        )
                                        onDismiss()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = verde.accent,
                                        contentColor = Color.White,
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 50.dp)
                                        .testTag("status_attach_music_confirm"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MusicNote,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Attach song", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    } else {
                        item(key = "local_hint") {
                            Surface(
                                color = verde.chipUnselectedBg.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "Supports MP3, M4A, AAC, WAV, OGG & FLAC of any size. VerdeChat trims your favorite 10–30 second highlight right on your device using zero storage permissions.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = verde.textSecondary,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCountryPicker) {
        val detectedRegion = remember(detectedCountryCode) {
            OnlineMediaClient.regionForCode(detectedCountryCode)
        }
        CountryPickerDialog(
            detectedRegion = detectedRegion,
            selectedOverrideCode = savedCountryOverride,
            onSelectCountry = { code ->
                showCountryPicker = false
                previewPlayer.stop()
                previewingKey = null
                songQuery = ""
                selectedMood = "Trending"
                scope.launch { prefs.setMusicCountryCode(code) }
            },
            onDismiss = { showCountryPicker = false },
        )
    }
}

@Composable
private fun CountryPickerDialog(
    detectedRegion: CountryRegion,
    selectedOverrideCode: String?,
    onSelectCountry: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val verde = LocalVerdeColors.current
    var filterQuery by remember { mutableStateOf("") }
    val filteredCountries = remember(filterQuery) {
        val q = filterQuery.trim().lowercase()
        if (q.isEmpty()) {
            OnlineMediaClient.SUPPORTED_COUNTRIES
        } else {
            OnlineMediaClient.SUPPORTED_COUNTRIES.filter {
                it.name.lowercase().contains(q) || it.code.lowercase().contains(q)
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Public,
                    contentDescription = null,
                    tint = verde.accent,
                )
                Text("Song region", fontWeight = FontWeight.SemiBold)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = filterQuery,
                    onValueChange = { filterQuery = it.take(40) },
                    placeholder = { Text("Search country...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("song_country_search_input"),
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                ) {
                    if (filterQuery.isBlank()) {
                        item(key = "country_auto_detect") {
                            val isAuto = selectedOverrideCode == null
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isAuto) verde.accent.copy(alpha = 0.12f) else Color.Transparent)
                                    .clickable { onSelectCountry(null) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                                    .testTag("song_country_option_auto"),
                            ) {
                                Text(detectedRegion.flag, fontSize = 18.sp)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Auto-detect (${detectedRegion.name})",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isAuto) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                    Text(
                                        text = "Uses your SIM or device region",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = verde.textSecondary,
                                    )
                                }
                                if (isAuto) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Selected",
                                        tint = verde.accent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                    items(filteredCountries, key = { it.code }) { region ->
                        val isSelected = selectedOverrideCode == region.code
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) verde.accent.copy(alpha = 0.12f) else Color.Transparent)
                                .clickable { onSelectCountry(region.code) }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("song_country_option_${region.code.lowercase()}"),
                        ) {
                            Text(region.flag, fontSize = 18.sp)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = region.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = region.code,
                                style = MaterialTheme.typography.labelSmall,
                                color = verde.textSecondary,
                            )
                            if (isSelected) {
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Selected",
                                    tint = verde.accent,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}

@Composable
fun StatusGifComposerDialog(
    gifSource: String,
    isSending: Boolean,
    onCancel: () -> Unit,
    onPost: (caption: String, song: MediaHelper.AudioTrackInfo?) -> Unit,
    onNotice: (String) -> Unit,
) {
    val verde = LocalVerdeColors.current
    var caption by remember { mutableStateOf("") }
    var attachedSong by remember { mutableStateOf<MediaHelper.AudioTrackInfo?>(null) }
    var showMusicSheet by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = { if (!isSending) onCancel() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            AnimatedGifImage(
                source = gifSource,
                contentDescription = "Selected status GIF",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.62f), Color.Transparent)
                        )
                    ),
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f))
                        )
                    ),
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    IconButton(
                        onClick = { if (!isSending) onCancel() },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.42f)),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                    }

                    val chipBg by animateColorAsState(
                        targetValue = if (attachedSong != null) verde.accent.copy(alpha = 0.9f) else Color.Black.copy(alpha = 0.46f),
                        animationSpec = tween(220),
                        label = "gifSongChipBg",
                    )
                    Surface(
                        color = chipBg,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(24.dp))
                            .clip(RoundedCornerShape(24.dp))
                            .pressScale(0.95f)
                            .clickable(enabled = !isSending) { showMusicSheet = true }
                            .testTag("status_gif_add_music_button"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MusicNote,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (attachedSong != null) "Change song" else "Add song",
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = attachedSong != null,
                    enter = scaleIn(
                        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
                    ) + fadeIn(tween(180)),
                    exit = scaleOut(tween(140)) + fadeOut(tween(140)),
                ) {
                    attachedSong?.let { song ->
                        StatusMusicStickerPill(
                            title = song.title,
                            artist = song.artist,
                            isPlaying = false,
                            onRemove = { if (!isSending) attachedSong = null },
                            onClick = { if (!isSending) showMusicSheet = true },
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                    .padding(horizontal = 12.dp, vertical = 14.dp),
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.62f),
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(28.dp)),
                ) {
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 13.dp),
                    ) {
                        if (caption.isEmpty()) {
                            Text(
                                text = "Add a caption...",
                                color = Color.White.copy(alpha = 0.72f),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                        BasicTextField(
                            value = caption,
                            onValueChange = { caption = it.take(400) },
                            enabled = !isSending,
                            textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                            cursorBrush = SolidColor(verde.accent),
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("status_gif_caption_input"),
                        )
                    }
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(verde.accent)
                        .pressScale(0.9f)
                        .clickable(enabled = !isSending) {
                            onPost(caption, attachedSong)
                        }
                        .testTag("status_gif_send_button"),
                ) {
                    if (isSending) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Share GIF status",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }

    if (showMusicSheet) {
        StatusMusicPickerSheet(
            currentTrack = attachedSong,
            onDismiss = { showMusicSheet = false },
            onAttachTrack = { attachedSong = it },
            onRemoveTrack = { attachedSong = null },
            onNotice = onNotice,
        )
    }
}

@Composable
fun StatusPhotoComposerDialog(
    uri: Uri,
    isSending: Boolean,
    onCancel: () -> Unit,
    onPost: (caption: String, song: MediaHelper.AudioTrackInfo?) -> Unit,
    onNotice: (String) -> Unit,
) {
    val verde = LocalVerdeColors.current
    var caption by remember { mutableStateOf("") }
    var attachedSong by remember { mutableStateOf<MediaHelper.AudioTrackInfo?>(null) }
    var showMusicSheet by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = { if (!isSending) onCancel() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            AsyncImage(
                model = uri,
                contentDescription = "Selected status photo",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.62f), Color.Transparent)
                        )
                    ),
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f))
                        )
                    ),
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    IconButton(
                        onClick = { if (!isSending) onCancel() },
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.42f)),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                    }

                    val chipBg by animateColorAsState(
                        targetValue = if (attachedSong != null) verde.accent.copy(alpha = 0.9f) else Color.Black.copy(alpha = 0.46f),
                        animationSpec = tween(220),
                        label = "photoSongChipBg",
                    )
                    Surface(
                        color = chipBg,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(24.dp))
                            .clip(RoundedCornerShape(24.dp))
                            .pressScale(0.95f)
                            .clickable(enabled = !isSending) { showMusicSheet = true }
                            .testTag("status_photo_add_music_button"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MusicNote,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (attachedSong != null) "Change song" else "Add song",
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                AnimatedVisibility(
                    visible = attachedSong != null,
                    enter = scaleIn(
                        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
                    ) + fadeIn(tween(180)),
                    exit = scaleOut(tween(140)) + fadeOut(tween(140)),
                ) {
                    attachedSong?.let { song ->
                        StatusMusicStickerPill(
                            title = song.title,
                            artist = song.artist,
                            isPlaying = false,
                            onRemove = { if (!isSending) attachedSong = null },
                            onClick = { if (!isSending) showMusicSheet = true },
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                    .padding(horizontal = 12.dp, vertical = 14.dp),
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.62f),
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(28.dp)),
                ) {
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 13.dp),
                    ) {
                        if (caption.isEmpty()) {
                            Text(
                                text = "Add a caption...",
                                color = Color.White.copy(alpha = 0.72f),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                        BasicTextField(
                            value = caption,
                            onValueChange = { caption = it.take(400) },
                            enabled = !isSending,
                            textStyle = TextStyle(
                                color = Color.White,
                                fontSize = 16.sp,
                            ),
                            cursorBrush = SolidColor(verde.accent),
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("status_photo_caption_input"),
                        )
                    }
                }

                val sendScale by animateFloatAsState(
                    targetValue = if (isSending) 0.94f else 1f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "photoSendScale",
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(50.dp)
                        .scale(sendScale)
                        .clip(CircleShape)
                        .background(verde.accent)
                        .pressScale(0.9f)
                        .clickable(enabled = !isSending) {
                            onPost(caption, attachedSong)
                        }
                        .testTag("status_photo_send_button"),
                ) {
                    if (isSending) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Share status",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }

    if (showMusicSheet) {
        StatusMusicPickerSheet(
            currentTrack = attachedSong,
            onDismiss = { showMusicSheet = false },
            onAttachTrack = { attachedSong = it },
            onRemoveTrack = { attachedSong = null },
            onNotice = onNotice,
        )
    }
}

private fun formatSongDuration(seconds: Long): String {
    val s = seconds.coerceAtLeast(0L)
    val mins = s / 60L
    val rem = s % 60L
    return "$mins:${rem.toString().padStart(2, '0')}"
}
