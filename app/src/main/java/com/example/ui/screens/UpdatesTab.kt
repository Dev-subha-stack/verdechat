package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GifBox
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.RadioButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.Channel
import com.example.data.ChannelPost
import com.example.data.MediaHelper
import com.example.data.StatusType
import com.example.data.StatusUpdate
import com.example.data.UiState
import com.example.data.UserPrivate
import com.example.data.UserPublic
import com.example.data.VoiceNotePlayer
import com.example.data.expiresAtMillis
import com.example.data.isExpiredAt
import com.example.ui.components.AnimatedGifImage
import com.example.ui.components.Base64Image
import com.example.ui.components.TimestampFormatter
import com.example.ui.components.UserAvatar
import com.example.ui.components.pressScale
import com.example.ui.components.rememberCameraCaptureLauncher
import com.example.ui.theme.LocalVerdeColors
import com.example.ui.theme.StatusRingSeen
import com.example.ui.theme.StatusRingUnseen
import com.google.firebase.Timestamp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Date
import kotlin.math.roundToInt
import kotlin.math.sin

private val statusBgPalette = listOf(
    0xFF00A884L,
    0xFF1E88E5L,
    0xFF8E24AAL,
    0xFFD81B60L,
    0xFFF4511EL,
    0xFF263238L,
)

private fun statusGradientColors(hex: Long): Pair<Color, Color> = when (hex) {
    0xFF00A884L, 0xFF00897BL -> Color(0xFF00BFA5) to Color(0xFF00695C)
    0xFF1E88E5L -> Color(0xFF42A5F5) to Color(0xFF1A237E)
    0xFF8E24AAL, 0xFF5E35B1L -> Color(0xFFAB47BC) to Color(0xFF311B92)
    0xFFD81B60L -> Color(0xFFEC407A) to Color(0xFF880E4F)
    0xFFF4511EL -> Color(0xFFFF7043) to Color(0xFFBF360C)
    0xFF263238L -> Color(0xFF455A64) to Color(0xFF102027)
    else -> {
        val base = Color(hex)
        val darker = Color(
            red = (base.red * 0.62f).coerceIn(0f, 1f),
            green = (base.green * 0.62f).coerceIn(0f, 1f),
            blue = (base.blue * 0.62f).coerceIn(0f, 1f),
            alpha = 1f,
        )
        base to darker
    }
}

private val statusQuickEmojis = listOf("❤️", "😂", "😮", "😢", "🙏", "🔥")

private data class FloatingStatusReaction(
    val id: Long,
    val emoji: String,
    val isHeartIcon: Boolean = false,
    val startDelayMs: Long = 0L,
    val xOffsetDp: Float = 0f,
    val swayDp: Float = 14f,
    val maxTilt: Float = 14f,
    val sizeDp: Float = 28f,
    val travelDp: Float = 220f,
)

@Composable
private fun SegmentedStatusRing(
    segmentCount: Int,
    unseenFlags: List<Boolean>,
    hasAnyUnseen: Boolean,
    modifier: Modifier = Modifier,
) {
    // Static segmented ring matches WhatsApp and eliminates per-row infinite animations on low-end devices
    Canvas(modifier = modifier) {
        val strokePx = 2.6.dp.toPx()
        val inset = strokePx / 2f
        val arcSize = Size(size.width - strokePx, size.height - strokePx)
        val count = segmentCount.coerceAtLeast(1)
        if (count == 1) {
            val col = if (unseenFlags.firstOrNull() == true) StatusRingUnseen else StatusRingSeen
            drawArc(
                color = col,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
        } else {
            val gapDeg = if (count <= 6) 11f else 7f
            val sweepDeg = ((360f - gapDeg * count) / count).coerceAtLeast(6f)
            for (i in 0 until count) {
                val startAngle = -90f + i * (sweepDeg + gapDeg)
                val col = if (unseenFlags.getOrNull(i) == true) StatusRingUnseen else StatusRingSeen
                drawArc(
                    color = col,
                    startAngle = startAngle,
                    sweepAngle = sweepDeg,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }
    }
}

private fun resolveStatusAvatarUrl(
    authorId: String,
    fallbackPhotoUrl: String?,
    currentUserId: String,
    userPrivate: UserPrivate?,
    publicUsers: List<UserPublic>,
): String? {
    if (authorId == currentUserId) {
        return userPrivate?.photoUrl
            ?: publicUsers.firstOrNull { it.userId == authorId }?.photoUrl
            ?: fallbackPhotoUrl
    }
    return publicUsers.firstOrNull { it.userId == authorId }?.photoUrl
        ?: fallbackPhotoUrl
}

private fun formatViewerTimestamp(millis: Long?): String {
    if (millis == null || millis <= 0L) return "Viewed"
    val now = System.currentTimeMillis()
    val diffMs = (now - millis).coerceAtLeast(0L)
    return when {
        diffMs < 60_000L -> "Just now"
        diffMs < 3_600_000L -> "${diffMs / 60_000L}m ago"
        else -> TimestampFormatter.formatMessageTime(Timestamp(Date(millis)))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdatesTab(
    currentUserId: String,
    userPrivate: UserPrivate?,
    publicUsers: List<UserPublic> = emptyList(),
    acceptedPeerUids: Set<String> = emptySet(),
    statusesState: UiState<List<StatusUpdate>>,
    channelsState: UiState<List<Channel>>,
    onPostStatus: (
        StatusType,
        String,
        Long,
        String?,
        MediaHelper.AudioTrackInfo?,
        String,
        List<String>,
    ) -> Unit,
    onMarkStatusViewed: (StatusUpdate) -> Unit,
    onLikeStatus: (StatusUpdate, Boolean) -> Unit = { _, _ -> },
    onReactToStatus: (StatusUpdate, String) -> Unit = { _, _ -> },
    onReplyToStatus: (StatusUpdate, String) -> Unit = { _, _ -> },
    onDeleteStatus: (StatusUpdate) -> Unit = {},
    onCreateChannel: (String, String) -> Unit,
    onToggleFollowChannel: (Channel) -> Unit,
    onOpenChannelPosts: @Composable (String) -> UiState<List<ChannelPost>>,
    onPostToChannel: (String, String) -> Unit,
    onOpenSettings: () -> Unit = {},
    onNotice: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val verde = LocalVerdeColors.current
    val haptic = LocalHapticFeedback.current

    var showTextStatusComposer by remember { mutableStateOf(false) }
    var showPhotoSourceSheet by remember { mutableStateOf(false) }
    var showGifStatusPicker by remember { mutableStateOf(false) }
    var pendingStatusPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var pendingStatusGifSource by remember { mutableStateOf<String?>(null) }
    var isUploadingStatusPhoto by remember { mutableStateOf(false) }
    var activeStatusAuthorId by remember { mutableStateOf<String?>(null) }
    var showCreateChannelDialog by remember { mutableStateOf(false) }
    var activeChannel by remember { mutableStateOf<Channel?>(null) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var statusAudienceMode by remember { mutableStateOf("ALL") }
    var statusAudienceUids by remember { mutableStateOf<List<String>>(emptyList()) }

    val photoStatusPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            MediaHelper.recordPickedGalleryUri(context, uri)
            pendingStatusPhotoUri = uri
        }
    }

    val launchCameraForStatus = rememberCameraCaptureLauncher(
        onPhotoCaptured = { uri -> pendingStatusPhotoUri = uri },
        onError = onNotice,
    )

    val rawStatuses = (statusesState as? UiState.Success)?.data ?: emptyList()
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(rawStatuses) {
        while (true) {
            val currentNow = System.currentTimeMillis()
            nowMs = currentNow
            val nextExpiry = rawStatuses
                .mapNotNull { it.expiresAtMillis() }
                .filter { it > currentNow }
                .minOrNull()
            val waitMs = if (nextExpiry != null) {
                (nextExpiry - currentNow + 250L).coerceIn(1_000L, 60_000L)
            } else {
                60_000L
            }
            delay(waitMs)
        }
    }
    val statuses = remember(rawStatuses, currentUserId, acceptedPeerUids, nowMs) {
        rawStatuses.filter { st ->
            !st.isExpiredAt(nowMs) && (
                st.authorId == currentUserId ||
                    (st.authorId in acceptedPeerUids && currentUserId in st.allowedUids)
                )
        }
    }
    val channels = (channelsState as? UiState.Success)?.data ?: emptyList()
    val query = searchQuery.trim().lowercase()
    val myStatuses = statuses.filter { it.authorId == currentUserId }
    val groupedPeerStatuses = remember(statuses, currentUserId, publicUsers, query) {
        statuses
            .filter { it.authorId != currentUserId }
            .groupBy { it.authorId }
            .values
            .map { group -> group.sortedBy { it.createdAt?.toDate()?.time ?: 0L } }
            .filter { group ->
                if (query.isEmpty()) true
                else {
                    val head = group.first()
                    val liveName = publicUsers.firstOrNull { it.userId == head.authorId }?.displayName
                        ?.takeIf { it.isNotBlank() } ?: head.authorName
                    liveName.lowercase().contains(query)
                }
            }
            .sortedByDescending { group -> group.lastOrNull()?.createdAt?.toDate()?.time ?: 0L }
    }
    val recentPeerGroups = remember(groupedPeerStatuses, currentUserId) {
        groupedPeerStatuses.filter { group -> group.any { currentUserId !in it.viewedBy } }
    }
    val viewedPeerGroups = remember(groupedPeerStatuses, currentUserId) {
        groupedPeerStatuses.filter { group -> group.all { currentUserId in it.viewedBy } }
    }
    val filteredChannels = remember(channels, query) {
        if (query.isEmpty()) channels
        else channels.filter { it.name.lowercase().contains(query) || it.description.lowercase().contains(query) }
    }

    // Always resolve active status group from live Firestore snapshot so viewer counts stay real-time
    val activeStatusGroup = activeStatusAuthorId?.let { authorId ->
        if (authorId == currentUserId) {
            myStatuses
        } else {
            statuses.filter { it.authorId == authorId }
        }
    }?.takeIf { it.isNotEmpty() }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = verde.topBarContainer,
                    titleContentColor = verde.topBarContent,
                    navigationIconContentColor = verde.topBarContent,
                    actionIconContentColor = verde.topBarContent,
                ),
                title = {
                    if (searchOpen) {
                        Surface(
                            color = if (verde.isDark) Color(0xFF20272B) else Color(0xFFF0F2F5),
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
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
                                            text = "Search updates...",
                                            color = verde.textSecondary,
                                            fontSize = 15.sp,
                                        )
                                    }
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        textStyle = TextStyle(color = verde.textPrimary, fontSize = 15.sp),
                                        cursorBrush = SolidColor(verde.accent),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("search_updates_input"),
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "Updates",
                            fontWeight = FontWeight.Normal,
                            fontSize = 23.sp,
                            letterSpacing = (-0.2).sp,
                        )
                    }
                },
                actions = {
                    if (searchOpen) {
                        IconButton(onClick = {
                            searchQuery = ""
                            searchOpen = false
                        }) {
                            Icon(Icons.Filled.Close, contentDescription = "Close search")
                        }
                    } else {
                        IconButton(
                            onClick = { searchOpen = true },
                            modifier = Modifier.testTag("search_updates_button"),
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = "Search updates")
                        }
                        Box {
                            IconButton(
                                onClick = { showOverflowMenu = true },
                                modifier = Modifier.testTag("updates_overflow_button"),
                            ) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "More options")
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Status privacy") },
                                    leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showPrivacyDialog = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Create channel") },
                                    leadingIcon = { Icon(Icons.Filled.Campaign, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showCreateChannelDialog = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Settings") },
                                    leadingIcon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onOpenSettings()
                                    },
                                )
                            }
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                SmallFloatingActionButton(
                    onClick = { showTextStatusComposer = true },
                    containerColor = if (verde.isDark) Color(0xFF20272B) else Color(0xFFF0F2F5),
                    contentColor = verde.textPrimary,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .size(46.dp)
                        .pressScale()
                        .testTag("text_status_fab"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Text status",
                        modifier = Modifier.size(21.dp),
                    )
                }
                FloatingActionButton(
                    onClick = { showPhotoSourceSheet = true },
                    containerColor = verde.brandGreen,
                    contentColor = if (verde.isDark) Color(0xFF0B1014) else Color.White,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .pressScale()
                        .testTag("photo_status_fab"),
                ) {
                    Icon(Icons.Filled.AddAPhoto, contentDescription = "Add status")
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 116.dp),
        ) {
            item(key = "status_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Status",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 20.sp,
                        color = verde.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    // WhatsApp-style circular lock privacy icon button
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showPrivacyDialog = true
                        },
                        modifier = Modifier.testTag("status_privacy_button"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(
                                    if (statusAudienceMode != "ALL") verde.accent.copy(alpha = 0.2f)
                                    else if (verde.isDark) Color(0xFF1D2429)
                                    else Color(0xFFF0F2F5)
                                ),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = "Status privacy",
                                tint = if (statusAudienceMode != "ALL") verde.accent else verde.textPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            // My status / Add status vertical row
            item(key = "my_status_row") {
                val latestMyStatus = myStatuses.maxByOrNull { it.createdAt?.toDate()?.time ?: 0L }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (myStatuses.isNotEmpty()) {
                                activeStatusAuthorId = currentUserId
                            } else {
                                showPhotoSourceSheet = true
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("my_status_card"),
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.size(58.dp),
                        ) {
                            if (myStatuses.isNotEmpty()) {
                                SegmentedStatusRing(
                                    segmentCount = myStatuses.size,
                                    unseenFlags = myStatuses.map { true },
                                    hasAnyUnseen = true,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                            UserAvatar(
                                name = userPrivate?.displayName ?: "You",
                                photoUrl = userPrivate?.photoUrl,
                                size = if (myStatuses.isNotEmpty()) 48.dp else 54.dp,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(verde.brandGreen)
                                .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Add status",
                                tint = if (verde.isDark) Color(0xFF0B1014) else Color.White,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (myStatuses.isNotEmpty()) "My status" else "Add status",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = verde.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (latestMyStatus != null) {
                                val countPart = if (myStatuses.size == 1) "" else " • ${myStatuses.size} updates"
                                "${TimestampFormatter.formatStatusTime(latestMyStatus.createdAt)}$countPart"
                            } else {
                                "Tap to add status update"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = verde.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (myStatuses.isNotEmpty()) {
                        IconButton(
                            onClick = { showPhotoSourceSheet = true },
                            modifier = Modifier.testTag("add_more_status_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Add another status",
                                tint = verde.textSecondary,
                            )
                        }
                    }
                }
            }

            if (recentPeerGroups.isNotEmpty()) {
                item(key = "recent_updates_header") {
                    Text(
                        text = "Recent updates",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = verde.textSecondary,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
                    )
                }
                items(recentPeerGroups, key = { "recent_${it.first().authorId}" }, contentType = { "status_row" }) { group ->
                    StatusContactListRow(
                        group = group,
                        currentUserId = currentUserId,
                        userPrivate = userPrivate,
                        publicUsers = publicUsers,
                        onClick = { activeStatusAuthorId = group.first().authorId },
                        modifier = Modifier.animateItem(),
                    )
                }
            }

            if (viewedPeerGroups.isNotEmpty()) {
                item(key = "viewed_updates_header") {
                    Text(
                        text = "Viewed updates",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = verde.textSecondary,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 4.dp),
                    )
                }
                items(viewedPeerGroups, key = { "viewed_${it.first().authorId}" }, contentType = { "status_row" }) { group ->
                    StatusContactListRow(
                        group = group,
                        currentUserId = currentUserId,
                        userPrivate = userPrivate,
                        publicUsers = publicUsers,
                        onClick = { activeStatusAuthorId = group.first().authorId },
                        modifier = Modifier.animateItem(),
                    )
                }
            }

            item(key = "channels_divider") {
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = verde.divider, thickness = 0.5.dp)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Channels",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 20.sp,
                        color = verde.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = { showCreateChannelDialog = true },
                        modifier = Modifier.testTag("create_channel_button"),
                    ) {
                        Text(
                            text = "Create",
                            color = verde.accent,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            if (filteredChannels.isEmpty()) {
                item(key = "empty_channels") {
                    Text(
                        text = if (query.isNotEmpty()) {
                            "No updates or channels match \"$searchQuery\"."
                        } else {
                            "Stay updated on topics that matter to you. The channels you follow will appear here."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = verde.textSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }
            } else {
                items(filteredChannels, key = { it.id }) { channel ->
                    val isFollowing = currentUserId in channel.followerUids
                    ListItem(
                        headlineContent = {
                            Text(channel.name, fontWeight = FontWeight.SemiBold)
                        },
                        supportingContent = {
                            Text(
                                text = "${channel.followerCount} followers • ${channel.lastPostText}",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        leadingContent = {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(verde.accent.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.Campaign, contentDescription = null, tint = verde.accent)
                            }
                        },
                        trailingContent = {
                            if (isFollowing) {
                                OutlinedButton(
                                    onClick = { onToggleFollowChannel(channel) },
                                    shape = RoundedCornerShape(20.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                ) {
                                    Text("Following", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                                }
                            } else {
                                Button(
                                    onClick = { onToggleFollowChannel(channel) },
                                    shape = RoundedCornerShape(20.dp),
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = verde.chipSelectedBg,
                                        contentColor = verde.chipSelectedText,
                                    ),
                                ) {
                                    Text("Follow", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                }
                            }
                        },
                        modifier = Modifier.clickable { activeChannel = channel },
                    )
                }
            }
        }
    }

    if (showPhotoSourceSheet) {
        AddStatusSheet(
            onDismiss = { showPhotoSourceSheet = false },
            onOpenTextStatus = { showTextStatusComposer = true },
            onOpenGifStatus = { showGifStatusPicker = true },
            onPickFromGallery = {
                photoStatusPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onOpenCamera = { launchCameraForStatus() },
            onSelectRecentPhoto = { uri -> pendingStatusPhotoUri = uri },
        )
    }

    if (showGifStatusPicker) {
        GifPickerSheet(
            title = "Choose status GIF",
            onDismiss = { showGifStatusPicker = false },
            onSelectGif = { gifSource, _ ->
                showGifStatusPicker = false
                pendingStatusGifSource = gifSource
            },
            onNotice = onNotice,
        )
    }

    pendingStatusGifSource?.let { gifSource ->
        StatusGifComposerDialog(
            gifSource = gifSource,
            isSending = false,
            onCancel = { pendingStatusGifSource = null },
            onPost = { caption, song ->
                onPostStatus(
                    StatusType.GIF,
                    caption.ifBlank { "GIF update" },
                    0xFF0B1014L,
                    gifSource,
                    song,
                    statusAudienceMode,
                    statusAudienceUids,
                )
                pendingStatusGifSource = null
            },
            onNotice = onNotice,
        )
    }

    pendingStatusPhotoUri?.let { uri ->
        StatusPhotoComposerDialog(
            uri = uri,
            isSending = isUploadingStatusPhoto,
            onCancel = {
                if (!isUploadingStatusPhoto) pendingStatusPhotoUri = null
            },
            onPost = { caption, song ->
                scope.launch {
                    isUploadingStatusPhoto = true
                    val isInlineLocalSong = song != null && !song.dataUrl.startsWith("https://")
                    val encoded = if (isInlineLocalSong) {
                        MediaHelper.encodeUriToDataUrl(
                            context = context,
                            uri = uri,
                            maxBase64Len = 220_000,
                            maxDimPx = 1080,
                        )
                    } else {
                        MediaHelper.encodeUriToDataUrl(context, uri)
                    }
                    isUploadingStatusPhoto = false
                    if (encoded != null) {
                        onPostStatus(
                            StatusType.IMAGE,
                            caption.ifBlank { "Photo update" },
                            0xFF0B1014L,
                            encoded,
                            song,
                            statusAudienceMode,
                            statusAudienceUids,
                        )
                        pendingStatusPhotoUri = null
                    } else {
                        onNotice("Could not process photo for this status size budget.")
                    }
                }
            },
            onNotice = onNotice,
        )
    }

    if (showTextStatusComposer) {
        TextStatusComposerDialog(
            onDismiss = { showTextStatusComposer = false },
            onPost = { text, bgHex, song ->
                showTextStatusComposer = false
                onPostStatus(StatusType.TEXT, text, bgHex, null, song, statusAudienceMode, statusAudienceUids)
            },
            onNotice = onNotice,
        )
    }

    if (showPrivacyDialog) {
        StatusPrivacyDialog(
            currentMode = statusAudienceMode,
            currentSelectedUids = statusAudienceUids.filter { it in acceptedPeerUids },
            availableUsers = publicUsers.filter { it.userId != currentUserId && it.userId in acceptedPeerUids },
            onDismiss = { showPrivacyDialog = false },
            onSave = { mode, uids ->
                statusAudienceMode = mode
                statusAudienceUids = uids
                showPrivacyDialog = false
                onNotice(
                    when (mode) {
                        "ONLY" -> "Next status will be shared with ${uids.size} accepted contact(s)"
                        "EXCEPT" -> "Next status will be hidden from ${uids.size} contact(s)"
                        else -> "Next status will be visible to accepted contacts"
                    }
                )
            },
        )
    }

    activeStatusGroup?.let { group ->
        StatusViewerDialog(
            statuses = group,
            currentUserId = currentUserId,
            userPrivate = userPrivate,
            publicUsers = publicUsers,
            onViewed = onMarkStatusViewed,
            onLike = onLikeStatus,
            onReact = onReactToStatus,
            onReply = onReplyToStatus,
            onDelete = { st ->
                onDeleteStatus(st)
                if (group.size <= 1) activeStatusAuthorId = null
            },
            onDismiss = { activeStatusAuthorId = null },
        )
    }

    if (showCreateChannelDialog) {
        CreateChannelDialog(
            onDismiss = { showCreateChannelDialog = false },
            onCreate = { name, desc ->
                showCreateChannelDialog = false
                onCreateChannel(name, desc)
            },
        )
    }

    activeChannel?.let { channel ->
        val postsState = onOpenChannelPosts(channel.id)
        ChannelPostsSheet(
            channel = channel,
            isOwner = channel.ownerId == currentUserId,
            postsState = postsState,
            onDismiss = { activeChannel = null },
            onPublishPost = { text -> onPostToChannel(channel.id, text) },
        )
    }
}

@Composable
private fun StatusContactListRow(
    group: List<StatusUpdate>,
    currentUserId: String,
    userPrivate: UserPrivate?,
    publicUsers: List<UserPublic>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val verde = LocalVerdeColors.current
    val head = group.first()
    val latest = group.lastOrNull() ?: head
    val unseenFlags = group.map { currentUserId !in it.viewedBy }
    val hasUnseen = unseenFlags.any { it }
    val livePhotoUrl = resolveStatusAvatarUrl(
        authorId = head.authorId,
        fallbackPhotoUrl = head.authorPhotoUrl,
        currentUserId = currentUserId,
        userPrivate = userPrivate,
        publicUsers = publicUsers,
    )
    val liveName = publicUsers.firstOrNull { it.userId == head.authorId }?.displayName
        ?.takeIf { it.isNotBlank() }
        ?: head.authorName

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("peer_status_${head.authorId}"),
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(58.dp),
            ) {
                SegmentedStatusRing(
                    segmentCount = group.size,
                    unseenFlags = unseenFlags,
                    hasAnyUnseen = hasUnseen,
                    modifier = Modifier.fillMaxSize(),
                )
                UserAvatar(
                    name = liveName,
                    photoUrl = livePhotoUrl,
                    size = 48.dp,
                )
            }
            if (group.any { !it.songData.isNullOrBlank() || !it.songTitle.isNullOrBlank() }) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1E88E5))
                        .border(1.5.dp, MaterialTheme.colorScheme.background, CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = "Contains song",
                        tint = Color.White,
                        modifier = Modifier.size(10.dp),
                    )
                }
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = liveName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (hasUnseen) FontWeight.SemiBold else FontWeight.Medium,
                color = verde.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = TimestampFormatter.formatStatusTime(latest.createdAt),
                style = MaterialTheme.typography.bodyMedium,
                color = verde.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TextStatusComposerDialog(
    onDismiss: () -> Unit,
    onPost: (String, Long, MediaHelper.AudioTrackInfo?) -> Unit,
    onNotice: (String) -> Unit,
) {
    val verde = LocalVerdeColors.current
    val haptic = LocalHapticFeedback.current
    var text by remember { mutableStateOf("") }
    var colorIdx by remember { mutableIntStateOf(0) }
    var fontIdx by remember { mutableIntStateOf(0) }
    var attachedSong by remember { mutableStateOf<MediaHelper.AudioTrackInfo?>(null) }
    var showMusicSheet by remember { mutableStateOf(false) }

    val fontFamilies = listOf(FontFamily.SansSerif, FontFamily.Serif, FontFamily.Monospace, FontFamily.Cursive)
    val fontWeights = listOf(FontWeight.SemiBold, FontWeight.Medium, FontWeight.Bold, FontWeight.SemiBold)
    val fontStyles = listOf(FontStyle.Normal, FontStyle.Italic, FontStyle.Normal, FontStyle.Normal)

    val (targetTop, targetBottom) = statusGradientColors(statusBgPalette[colorIdx])
    val animTop by animateColorAsState(targetValue = targetTop, animationSpec = tween(320), label = "statusBgTop")
    val animBottom by animateColorAsState(targetValue = targetBottom, animationSpec = tween(320), label = "statusBgBottom")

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
                .background(Brush.linearGradient(colors = listOf(animTop, animBottom)))
                .windowInsetsPadding(WindowInsets.safeDrawing.union(WindowInsets.ime))
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.28f)),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = { showMusicSheet = true },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (attachedSong != null) verde.accent.copy(alpha = 0.9f)
                                    else Color.Black.copy(alpha = 0.28f)
                                )
                                .testTag("status_text_add_music_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MusicNote,
                                contentDescription = if (attachedSong != null) "Change song" else "Add song",
                                tint = Color.White,
                            )
                        }
                        IconButton(
                            onClick = {
                                fontIdx = (fontIdx + 1) % fontFamilies.size
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.28f))
                                .testTag("status_text_font_button"),
                        ) {
                            Text(
                                text = "Aa",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                                fontFamily = fontFamilies[fontIdx],
                            )
                        }
                        IconButton(
                            onClick = {
                                colorIdx = (colorIdx + 1) % statusBgPalette.size
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            },
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.28f))
                                .testTag("status_text_palette_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Palette,
                                contentDescription = "Change background color",
                                tint = Color.White,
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
                            onRemove = { attachedSong = null },
                            onClick = { showMusicSheet = true },
                            modifier = Modifier.padding(top = 12.dp),
                        )
                    }
                }
            }

            // Borderless WhatsApp-style centered status text editor
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center)
                    .padding(horizontal = 20.dp),
            ) {
                if (text.isEmpty()) {
                    Text(
                        text = "Type a status",
                        color = Color.White.copy(alpha = 0.52f),
                        fontSize = 30.sp,
                        fontFamily = fontFamilies[fontIdx],
                        fontWeight = fontWeights[fontIdx],
                        fontStyle = fontStyles[fontIdx],
                        textAlign = TextAlign.Center,
                    )
                }
                BasicTextField(
                    value = text,
                    onValueChange = { text = it.take(400) },
                    textStyle = TextStyle(
                        color = Color.White,
                        fontSize = 30.sp,
                        lineHeight = 38.sp,
                        fontFamily = fontFamilies[fontIdx],
                        fontWeight = fontWeights[fontIdx],
                        fontStyle = fontStyles[fontIdx],
                        textAlign = TextAlign.Center,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.22f),
                            offset = Offset(0f, 3f),
                            blurRadius = 8f,
                        ),
                    ),
                    cursorBrush = SolidColor(Color(0xFF21C063)),
                    maxLines = 8,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("status_text_input"),
                )
            }

            // Bottom gradient swatch selector + bouncy Send FAB
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp),
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.28f),
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.border(0.5.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(28.dp)),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        statusBgPalette.forEachIndexed { idx, hex ->
                            val selected = idx == colorIdx
                            val swatchScale by animateFloatAsState(
                                targetValue = if (selected) 1.18f else 0.9f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                label = "swatchScale",
                            )
                            val (topC, botC) = statusGradientColors(hex)
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(40.dp)
                                    .clickable {
                                        colorIdx = idx
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    .testTag("status_color_swatch_$idx"),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .scale(swatchScale)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(topC, botC)))
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) Color.White else Color.White.copy(alpha = 0.45f),
                                            shape = CircleShape,
                                        ),
                                )
                            }
                        }
                    }
                }

                val canPost = text.isNotBlank()
                val sendScale by animateFloatAsState(
                    targetValue = if (canPost) 1f else 0.88f,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "textStatusSendScale",
                )
                FloatingActionButton(
                    onClick = {
                        if (canPost) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onPost(text, statusBgPalette[colorIdx], attachedSong)
                        }
                    },
                    containerColor = if (canPost) verde.accent else Color.Black.copy(alpha = 0.35f),
                    contentColor = if (canPost) Color.White else Color.White.copy(alpha = 0.55f),
                    shape = CircleShape,
                    modifier = Modifier
                        .size(54.dp)
                        .scale(sendScale)
                        .pressScale(0.92f)
                        .testTag("status_text_send_button"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Post status")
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StatusViewerDialog(
    statuses: List<StatusUpdate>,
    currentUserId: String,
    userPrivate: UserPrivate?,
    publicUsers: List<UserPublic>,
    onViewed: (StatusUpdate) -> Unit,
    onLike: (StatusUpdate, Boolean) -> Unit,
    onReact: (StatusUpdate, String) -> Unit,
    onReply: (StatusUpdate, String) -> Unit,
    onDelete: (StatusUpdate) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current
    val verde = LocalVerdeColors.current
    var index by remember { mutableIntStateOf(0) }
    var slideDirection by remember { mutableIntStateOf(1) }
    val safeIndex = index.coerceIn(0, (statuses.size - 1).coerceAtLeast(0))
    val current = statuses.getOrNull(safeIndex) ?: return
    val isCreator = current.authorId == currentUserId

    var showViewersSheet by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var replyText by remember(current.id) { mutableStateOf("") }
    var isReplyFocused by remember { mutableStateOf(false) }
    var isHoldingToPause by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var isSongPlaying by remember { mutableStateOf(false) }
    var progress by remember(current.id) { mutableFloatStateOf(0f) }
    var doubleTapHeartTrigger by remember { mutableIntStateOf(0) }
    val centerHeartScale = remember { Animatable(0f) }
    val centerHeartAlpha = remember { Animatable(0f) }
    LaunchedEffect(doubleTapHeartTrigger) {
        if (doubleTapHeartTrigger > 0) {
            centerHeartScale.snapTo(0.45f)
            centerHeartAlpha.snapTo(0.95f)
            launch {
                centerHeartScale.animateTo(
                    targetValue = 1.25f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                )
            }
            delay(480L)
            centerHeartAlpha.animateTo(0f, animationSpec = tween(260))
        }
    }

    val hasSong = !current.songData.isNullOrBlank() || !current.songTitle.isNullOrBlank()
    val hasPlayableSong = !current.songData.isNullOrBlank()
    val isPaused by rememberUpdatedState(
        showViewersSheet || showDeleteConfirm || isReplyFocused || replyText.isNotBlank() || isHoldingToPause
    )
    val latestStatuses by rememberUpdatedState(statuses)
    val latestIndex by rememberUpdatedState(safeIndex)

    val holdScale by animateFloatAsState(
        targetValue = if (isHoldingToPause) 0.985f else 1f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
        label = "statusHoldScale",
    )
    val chromeAlpha by animateFloatAsState(
        targetValue = if (isHoldingToPause) 0.25f else 1f,
        animationSpec = tween(180),
        label = "statusChromeAlpha",
    )

    val songPlayer = remember { VoiceNotePlayer(context) }
    DisposableEffect(Unit) {
        onDispose { songPlayer.stop() }
    }

    LaunchedEffect(current.id, current.songData) {
        val rawSong = current.songData
        if (!rawSong.isNullOrBlank()) {
            val playableUrl = com.example.data.OnlineMediaClient.resolvePlayableSongUrl(rawSong)
            if (!playableUrl.isNullOrBlank()) {
                val started = songPlayer.play(
                    dataUrl = playableUrl,
                    looping = true,
                    muted = isMuted,
                )
                isSongPlaying = started
                if (isPaused && started) {
                    songPlayer.pause()
                }
            } else {
                songPlayer.stop()
                isSongPlaying = false
            }
        } else {
            songPlayer.stop()
            isSongPlaying = false
        }
    }

    LaunchedEffect(isPaused, isMuted, current.id) {
        songPlayer.setMuted(isMuted)
        if (hasPlayableSong) {
            if (isPaused) songPlayer.pause() else songPlayer.resume()
        }
    }

    val floatingReactions = remember { mutableStateListOf<FloatingStatusReaction>() }
    val remoteLiked = currentUserId in current.likedBy
    var myLiked by remember(current.id) { mutableStateOf(remoteLiked) }
    var lastLikeClickMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(current.id, remoteLiked) {
        if (System.currentTimeMillis() - lastLikeClickMs > 800L) {
            myLiked = remoteLiked
        }
    }
    val remoteReaction = current.reactions[currentUserId]
    var myReaction by remember(current.id) { mutableStateOf(remoteReaction) }
    var lastReactClickMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(current.id, remoteReaction) {
        if (System.currentTimeMillis() - lastReactClickMs > 800L) {
            myReaction = remoteReaction
        }
    }
    val likeButtonPop = remember { Animatable(1f) }
    val viewerLikeScope = rememberCoroutineScope()
    val toggleLike: (Boolean) -> Unit = { targetLiked ->
        val now = System.currentTimeMillis()
        lastLikeClickMs = now
        myLiked = targetLiked
        onLike(current, targetLiked)
        if (targetLiked) {
            viewerLikeScope.launch {
                likeButtonPop.snapTo(0.8f)
                likeButtonPop.animateTo(
                    targetValue = 1.24f,
                    animationSpec = tween(durationMillis = 110, easing = FastOutSlowInEasing),
                )
                likeButtonPop.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                )
            }
        }
    }
    val likedUids = remember(current.likedBy, current.authorId) {
        current.likedBy.filter { it != current.authorId }.distinct()
    }
    val likedCount = likedUids.size
    val reactionCounts = remember(current.reactions) {
        current.reactions.values
            .filter { it.isNotBlank() }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
    }

    val liveAuthorName = if (isCreator) {
        userPrivate?.displayName?.takeIf { it.isNotBlank() } ?: current.authorName
    } else {
        publicUsers.firstOrNull { it.userId == current.authorId }?.displayName
            ?.takeIf { it.isNotBlank() }
            ?: current.authorName
    }
    val authorFirstName = liveAuthorName.substringBefore(' ').ifBlank { liveAuthorName }
    val liveAuthorPhoto = resolveStatusAvatarUrl(
        authorId = current.authorId,
        fallbackPhotoUrl = current.authorPhotoUrl,
        currentUserId = currentUserId,
        userPrivate = userPrivate,
        publicUsers = publicUsers,
    )

    // Exclude creator so legacy docs never count the creator as a viewer
    val viewerUids = remember(current.viewedBy, current.authorId, current.viewerTimestamps, current.reactions, current.likedBy) {
        (current.viewedBy + current.reactions.keys + current.likedBy)
            .filter { it != current.authorId }
            .distinct()
            .sortedByDescending { current.viewerTimestamps[it] ?: 0L }
    }

    LaunchedEffect(current.id) {
        if (!isCreator) {
            onViewed(current)
        }
    }

    LaunchedEffect(current.id, hasPlayableSong) {
        progress = 0f
        val step = if (hasPlayableSong) 0.005f else 0.01f
        while (progress < 1f) {
            delay(50L)
            if (!isPaused) {
                progress += step
            }
        }
        if (latestIndex < latestStatuses.lastIndex) {
            slideDirection = 1
            index = latestIndex + 1
        } else {
            onDismiss()
        }
    }

    val slideTypeNow = StatusType.fromRaw(current.statusType)
    val isMediaStatus = (slideTypeNow == StatusType.IMAGE || slideTypeNow == StatusType.GIF) && !current.mediaData.isNullOrBlank()
    val hasPhotoCaption = isMediaStatus &&
        current.text.isNotBlank() &&
        current.text != "Photo update" &&
        current.text != "GIF update"

    val latestIsCreator by rememberUpdatedState(isCreator)
    val latestMyLiked by rememberUpdatedState(myLiked)
    val latestToggleLike by rememberUpdatedState(toggleLike)
    val latestIsReplyFocused by rememberUpdatedState(isReplyFocused)
    val latestReplyText by rememberUpdatedState(replyText)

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
                .pointerInput(current.id) {
                    detectTapGestures(
                        onPress = {
                            val pressStart = System.currentTimeMillis()
                            isHoldingToPause = true
                            tryAwaitRelease()
                            isHoldingToPause = false
                            val heldMs = System.currentTimeMillis() - pressStart
                            if (heldMs > 260L) {
                                return@detectTapGestures
                            }
                        },
                        onDoubleTap = {
                            if (!latestIsCreator) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (!latestMyLiked) {
                                    latestToggleLike(true)
                                }
                                doubleTapHeartTrigger += 1
                            }
                        },
                        onTap = { offset ->
                            if (latestIsReplyFocused || latestReplyText.isNotBlank()) {
                                focusManager.clearFocus()
                                return@detectTapGestures
                            }
                            if (offset.x < size.width * 0.30f) {
                                if (latestIndex > 0) {
                                    slideDirection = -1
                                    index = latestIndex - 1
                                } else {
                                    progress = 0f
                                }
                            } else {
                                if (latestIndex < latestStatuses.lastIndex) {
                                    slideDirection = 1
                                    index = latestIndex + 1
                                } else {
                                    onDismiss()
                                }
                            }
                        },
                    )
                },
        ) {
            // Animated slide content transition between status updates
            AnimatedContent(
                targetState = current,
                transitionSpec = {
                    (slideInHorizontally(tween(260)) { fullWidth -> slideDirection * (fullWidth / 5) } +
                        fadeIn(tween(220)) +
                        scaleIn(initialScale = 0.96f, animationSpec = tween(240)))
                        .togetherWith(
                            slideOutHorizontally(tween(220)) { fullWidth -> -slideDirection * (fullWidth / 5) } +
                                fadeOut(tween(180)) +
                                scaleOut(targetScale = 0.96f, animationSpec = tween(200))
                        )
                },
                label = "statusSlideTransition",
                modifier = Modifier
                    .fillMaxSize()
                    .scale(holdScale),
            ) { slide ->
                val slideType = StatusType.fromRaw(slide.statusType)
                val slideIsPhoto = slideType == StatusType.IMAGE && !slide.mediaData.isNullOrBlank()
                val slideIsGif = slideType == StatusType.GIF && !slide.mediaData.isNullOrBlank()
                if (slideIsGif) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black),
                    ) {
                        AnimatedGifImage(
                            source = slide.mediaData!!,
                            contentDescription = "Status GIF",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                } else if (slideIsPhoto) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black),
                    ) {
                        Base64Image(
                            dataUrl = slide.mediaData,
                            contentDescription = "Status photo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                } else {
                    val bgBrush = remember(slide.backgroundColorHex) {
                        val (topC, botC) = statusGradientColors(slide.backgroundColorHex)
                        Brush.linearGradient(colors = listOf(topC, botC))
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(bgBrush)
                            .padding(horizontal = 32.dp, vertical = 140.dp),
                    ) {
                        Text(
                            text = slide.text,
                            color = Color.White,
                            fontSize = 27.sp,
                            lineHeight = 36.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            style = TextStyle(
                                shadow = Shadow(
                                    color = Color.Black.copy(alpha = 0.22f),
                                    offset = Offset(0f, 3f),
                                    blurRadius = 8f,
                                ),
                            ),
                        )
                    }
                }
            }

            // Top gradient scrim for crisp white header readability on bright photos
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(175.dp)
                    .align(Alignment.TopCenter)
                    .alpha(chromeAlpha)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent)
                        )
                    ),
            )

            // Bottom gradient scrim for crisp bottom controls
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .align(Alignment.BottomCenter)
                    .alpha(chromeAlpha)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                        )
                    ),
            )

            // Top header: razor-sharp pill progress bars + author + animated music pill
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .alpha(chromeAlpha)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    statuses.forEachIndexed { idx, _ ->
                        LinearProgressIndicator(
                            progress = {
                                when {
                                    idx < safeIndex -> 1f
                                    idx == safeIndex -> progress
                                    else -> 0f
                                }
                            },
                            color = Color.White,
                            trackColor = Color.White.copy(alpha = 0.34f),
                            gapSize = 0.dp,
                            drawStopIndicator = {},
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp)
                                .clip(CircleShape),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(name = liveAuthorName, photoUrl = liveAuthorPhoto, size = 38.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = liveAuthorName,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = TimestampFormatter.formatMessageTime(current.createdAt),
                            color = Color.White.copy(alpha = 0.84f),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                    if (isCreator) {
                        IconButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier.testTag("delete_status_button"),
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete status", tint = Color.White)
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close status", tint = Color.White)
                    }
                }

                AnimatedVisibility(
                    visible = hasSong,
                    enter = scaleIn(
                        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
                    ) + fadeIn(tween(200)),
                    exit = fadeOut(tween(150)),
                ) {
                    StatusMusicStickerPill(
                        title = current.songTitle ?: "Status Song",
                        artist = current.songArtist ?: "Music",
                        isPlaying = isSongPlaying && !isPaused,
                        isMuted = isMuted,
                        onToggleMute = if (hasPlayableSong) {
                            { isMuted = !isMuted }
                        } else {
                            null
                        },
                        modifier = Modifier
                            .padding(top = 10.dp)
                            .testTag("status_viewer_music_pill"),
                    )
                }
            }

            // Crisp staggered rising hearts/emoji overlay anchored cleanly above the bottom-right heart button
            floatingReactions.forEach { burst ->
                androidx.compose.runtime.key(burst.id) {
                    val anim = remember { Animatable(0f) }
                    LaunchedEffect(burst.id) {
                        if (burst.startDelayMs > 0L) delay(burst.startDelayMs)
                        anim.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
                        )
                        floatingReactions.remove(burst)
                    }
                    val p = anim.value
                    if (p > 0.001f) {
                        val sway = sin(p * Math.PI * 2.0).toFloat() * burst.swayDp
                        val tilt = sin(p * Math.PI * 1.8).toFloat() * burst.maxTilt
                        val popScale = when {
                            p < 0.16f -> 0.35f + (p / 0.16f) * 0.85f
                            p < 0.35f -> 1.2f - ((p - 0.16f) / 0.19f) * 0.2f
                            else -> 1f - ((p - 0.35f) / 0.65f) * 0.12f
                        }
                        val fadeAlpha = when {
                            p < 0.65f -> 1f
                            else -> (1f - (p - 0.65f) / 0.35f).coerceIn(0f, 1f)
                        }
                        val baseModifier = Modifier
                            .align(if (burst.isHeartIcon) Alignment.BottomEnd else Alignment.BottomCenter)
                            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                            .padding(
                                end = if (burst.isHeartIcon) 22.dp else 0.dp,
                                bottom = if (isCreator) 84.dp else 72.dp,
                            )
                            .offset {
                                IntOffset(
                                    x = ((burst.xOffsetDp + sway) * density).roundToInt(),
                                    y = (-p * burst.travelDp * density).roundToInt(),
                                )
                            }
                            .rotate(tilt)
                            .scale(popScale)
                            .alpha(fadeAlpha)

                        if (burst.isHeartIcon) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = null,
                                tint = Color(0xFFFF3B5C),
                                modifier = baseModifier.size(burst.sizeDp.dp),
                            )
                        } else {
                            Text(
                                text = burst.emoji,
                                fontSize = burst.sizeDp.sp,
                                modifier = baseModifier,
                            )
                        }
                    }
                }
            }

            // Double-tap center heart pop overlay (GPU-only graphicsLayer, zero layout pass)
            if (centerHeartAlpha.value > 0.01f) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = null,
                    tint = Color(0xFFFF3B5C),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(104.dp)
                        .graphicsLayer {
                            scaleX = centerHeartScale.value
                            scaleY = centerHeartScale.value
                            alpha = centerHeartAlpha.value
                        },
                )
            }

            if (isCreator) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .alpha(chromeAlpha)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 16.dp, vertical = 18.dp),
                ) {
                    if (hasPhotoCaption) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.56f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.border(0.5.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(16.dp)),
                        ) {
                            Text(
                                text = current.text,
                                color = Color.White,
                                style = MaterialTheme.typography.bodyLarge,
                                textAlign = TextAlign.Center,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                            )
                        }
                    }

                    if (likedCount > 0 || reactionCounts.isNotEmpty()) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.52f),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .border(0.5.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(20.dp))
                                .testTag("status_reaction_summary"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (likedCount > 0) {
                                    Surface(
                                        color = Color(0xFFFF3B5C).copy(alpha = 0.25f),
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Favorite,
                                                contentDescription = "Likes",
                                                tint = Color(0xFFFF4D6D),
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = "$likedCount",
                                                color = Color(0xFFFFB4C2),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                    }
                                }
                                reactionCounts.take(5).forEach { (emoji, count) ->
                                    Text(
                                        text = "$emoji $count",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 2.dp),
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        color = Color.Black.copy(alpha = 0.56f),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .border(0.5.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(24.dp))
                            .clip(RoundedCornerShape(24.dp))
                            .pressScale(0.95f)
                            .clickable { showViewersSheet = true }
                            .testTag("status_view_count_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Visibility,
                                contentDescription = "Viewers",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (viewerUids.size == 1) "1 view" else "${viewerUids.size} views",
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowUp,
                                contentDescription = "Open viewers list",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            } else {
                // Viewer caption pill + responsive 6-emoji reaction bar + rounded text reply bar
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .alpha(chromeAlpha)
                        .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                ) {
                    if (hasPhotoCaption) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.56f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.border(0.5.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(16.dp)),
                        ) {
                            Text(
                                text = current.text,
                                color = Color.White,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            )
                        }
                    }

                    val showQuickReactions = isReplyFocused || replyText.isNotBlank()
                    AnimatedVisibility(
                        visible = showQuickReactions,
                        enter = fadeIn(tween(160)) + scaleIn(initialScale = 0.94f, animationSpec = tween(180)),
                        exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.94f, animationSpec = tween(120)),
                    ) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.62f),
                            shape = RoundedCornerShape(30.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(0.5.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(30.dp))
                                .testTag("status_reaction_bar"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                statusQuickEmojis.forEachIndexed { emojiIdx, emoji ->
                                    val selected = myReaction == emoji
                                    val scaleAnim by animateFloatAsState(
                                        targetValue = if (selected) 1.2f else 1f,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium,
                                        ),
                                        label = "statusEmojiScale",
                                    )
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(CircleShape)
                                            .background(if (selected) Color.White.copy(alpha = 0.18f) else Color.Transparent)
                                            .pressScale(0.86f)
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                val wasSelected = myReaction == emoji
                                                lastReactClickMs = System.currentTimeMillis()
                                                myReaction = if (wasSelected) null else emoji
                                                onReact(current, emoji)
                                                if (!wasSelected) {
                                                    val baseId = System.nanoTime()
                                                    val xBase = (emojiIdx - 2.5f) * 28f
                                                    floatingReactions.add(
                                                        FloatingStatusReaction(
                                                            id = baseId,
                                                            emoji = emoji,
                                                            isHeartIcon = false,
                                                            startDelayMs = 0L,
                                                            xOffsetDp = xBase,
                                                            swayDp = 12f,
                                                            maxTilt = 14f,
                                                            sizeDp = 32f,
                                                            travelDp = 220f,
                                                        )
                                                    )
                                                }
                                            }
                                            .testTag("status_react_button_$emojiIdx"),
                                    ) {
                                        Text(
                                            text = emoji,
                                            fontSize = 23.sp,
                                            modifier = Modifier.scale(scaleAnim),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.56f),
                            shape = RoundedCornerShape(28.dp),
                            modifier = Modifier
                                .weight(1f)
                                .border(0.8.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(28.dp)),
                        ) {
                            Box(
                                contentAlignment = Alignment.CenterStart,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 13.dp),
                            ) {
                                if (replyText.isEmpty()) {
                                    Text(
                                        text = if (isReplyFocused) "Reply to $authorFirstName..." else "Reply",
                                        color = Color.White.copy(alpha = 0.78f),
                                        style = MaterialTheme.typography.bodyLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                BasicTextField(
                                    value = replyText,
                                    onValueChange = { replyText = it.take(500) },
                                    textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                                    cursorBrush = SolidColor(verde.brandGreen),
                                    maxLines = 3,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { state -> isReplyFocused = state.isFocused }
                                        .testTag("status_reply_input"),
                                )
                            }
                        }

                        val canSend = replyText.isNotBlank()
                        if (canSend) {
                            val sendScale by animateFloatAsState(
                                targetValue = 1f,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                                label = "replySendMorph",
                            )
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .scale(sendScale)
                                    .clip(CircleShape)
                                    .background(verde.brandGreen)
                                    .pressScale(0.9f)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val outgoing = replyText.trim()
                                        replyText = ""
                                        focusManager.clearFocus()
                                        onReply(current, outgoing)
                                    }
                                    .testTag("status_reply_send_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send status reply",
                                    tint = if (verde.isDark) Color(0xFF0B1014) else Color.White,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        } else {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color.Black.copy(alpha = 0.5f))
                                    .border(
                                        width = 0.8.dp,
                                        color = if (myLiked) Color(0xFFFF3B5C).copy(alpha = 0.65f) else Color.White.copy(alpha = 0.22f),
                                        shape = CircleShape,
                                    )
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        toggleLike(!myLiked)
                                    }
                                    .testTag("status_like_button"),
                            ) {
                                Icon(
                                    imageVector = if (myLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                    contentDescription = if (myLiked) "Unlike status" else "Like status",
                                    tint = if (myLiked) Color(0xFFFF3B5C) else Color.White,
                                    modifier = Modifier
                                        .size(23.dp)
                                        .graphicsLayer {
                                            scaleX = likeButtonPop.value
                                            scaleY = likeButtonPop.value
                                        },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showViewersSheet && isCreator) {
        ModalBottomSheet(
            onDismissRequest = { showViewersSheet = false },
            modifier = Modifier.testTag("status_viewers_sheet"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Visibility,
                        contentDescription = null,
                        tint = verde.accent,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (viewerUids.size == 1) "Viewed by 1" else "Viewed by ${viewerUids.size}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    if (likedCount > 0 || reactionCounts.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (likedCount > 0) {
                                Surface(
                                    color = Color(0xFFFF3B5C).copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Favorite,
                                            contentDescription = "Likes",
                                            tint = Color(0xFFFF3B5C),
                                            modifier = Modifier.size(12.dp),
                                        )
                                        Text(
                                            text = "$likedCount",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFFF4D6D),
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }
                            }
                            reactionCounts.take(3).forEach { (emoji, count) ->
                                Surface(
                                    color = verde.accent.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Text(
                                        text = "$emoji $count",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = verde.divider, thickness = 0.5.dp)
                if (viewerUids.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Visibility,
                            contentDescription = null,
                            tint = verde.textSecondary.copy(alpha = 0.6f),
                            modifier = Modifier.size(34.dp),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "No views yet",
                            style = MaterialTheme.typography.titleSmall,
                            color = verde.textSecondary,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "People who open your status will appear here with the time they viewed it.",
                            style = MaterialTheme.typography.bodySmall,
                            color = verde.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                        items(viewerUids, key = { it }) { viewerUid ->
                            val user = publicUsers.firstOrNull { it.userId == viewerUid }
                            val viewerName = user?.displayName?.takeIf { it.isNotBlank() } ?: "VerdeChat User"
                            val viewedAt = formatViewerTimestamp(current.viewerTimestamps[viewerUid])
                            val reactionEmoji = current.reactions[viewerUid]
                            val viewerLiked = viewerUid in current.likedBy
                            ListItem(
                                headlineContent = {
                                    Text(viewerName, fontWeight = FontWeight.Medium)
                                },
                                supportingContent = {
                                    Text(viewedAt, color = verde.textSecondary)
                                },
                                leadingContent = {
                                    UserAvatar(
                                        name = viewerName,
                                        photoUrl = user?.photoUrl,
                                        size = 44.dp,
                                    )
                                },
                                trailingContent = if (viewerLiked || reactionEmoji != null) {
                                    {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            if (viewerLiked) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(0xFFFF3B5C).copy(alpha = 0.14f)),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Favorite,
                                                        contentDescription = "Liked",
                                                        tint = Color(0xFFFF3B5C),
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                            reactionEmoji?.let { emoji ->
                                                Surface(
                                                    color = verde.chipSelectedBg,
                                                    shape = CircleShape,
                                                ) {
                                                    Text(
                                                        text = emoji,
                                                        fontSize = 18.sp,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                } else null,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && isCreator) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete status?") },
            text = { Text("This status update will be permanently removed for everyone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(current)
                    },
                    modifier = Modifier.testTag("confirm_delete_status_button"),
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun CreateChannelDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create channel") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Channel name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onCreate(name, desc) },
                enabled = name.isNotBlank(),
            ) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChannelPostsSheet(
    channel: Channel,
    isOwner: Boolean,
    postsState: UiState<List<ChannelPost>>,
    onDismiss: () -> Unit,
    onPublishPost: (String) -> Unit,
) {
    val verde = LocalVerdeColors.current
    var postText by remember { mutableStateOf("") }
    val posts = (postsState as? UiState.Success)?.data ?: emptyList()

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text(channel.name, style = MaterialTheme.typography.titleLarge)
            Text(
                text = channel.description,
                style = MaterialTheme.typography.bodySmall,
                color = verde.textSecondary,
            )
            Spacer(Modifier.height(12.dp))
            if (isOwner) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = postText,
                        onValueChange = { postText = it },
                        placeholder = { Text("Broadcast an update...") },
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (postText.isNotBlank()) {
                                onPublishPost(postText)
                                postText = ""
                            }
                        },
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Publish", tint = verde.accent)
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                items(posts, key = { it.id }) { post ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(post.text, style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = TimestampFormatter.formatMessageTime(post.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = verde.textSecondary,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun StatusPrivacyDialog(
    currentMode: String,
    currentSelectedUids: List<String>,
    availableUsers: List<UserPublic>,
    onDismiss: () -> Unit,
    onSave: (mode: String, selectedUids: List<String>) -> Unit,
) {
    val verde = LocalVerdeColors.current
    var mode by remember(currentMode) { mutableStateOf(currentMode) }
    val selected = remember(currentMode, currentSelectedUids) {
        mutableStateListOf<String>().apply { addAll(currentSelectedUids) }
    }

    val options = listOf(
        Triple("ALL", "My accepted contacts", "Only people with an accepted chat request can view"),
        Triple("ONLY", "Only share with...", "Only selected accepted contacts can view"),
        Triple("EXCEPT", "Hide from...", "Accepted contacts except selected can view"),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = verde.accent)
                Text("Status privacy", fontWeight = FontWeight.SemiBold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                options.forEach { (key, title, subtitle) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { mode = key }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = mode == key,
                            onClick = { mode = key },
                            modifier = Modifier.testTag("status_privacy_mode_${key.lowercase()}"),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = verde.textSecondary)
                        }
                    }
                }
                if (mode != "ALL") {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (mode == "ONLY") "Select allowed contacts (${selected.size})"
                        else "Select excluded contacts (${selected.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = verde.accent,
                    )
                    if (availableUsers.isEmpty()) {
                        Text(
                            text = "No contacts available yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = verde.textSecondary,
                        )
                    } else {
                        LazyColumn(modifier = Modifier.heightIn(max = 220.dp)) {
                            items(availableUsers, key = { it.userId }) { user ->
                                val isChecked = user.userId in selected
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (isChecked) selected.remove(user.userId)
                                            else selected.add(user.userId)
                                        }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = { checked ->
                                            if (checked && user.userId !in selected) selected.add(user.userId)
                                            else if (!checked) selected.remove(user.userId)
                                        },
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    UserAvatar(name = user.displayName, photoUrl = user.photoUrl, size = 32.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = user.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(mode, if (mode == "ALL") emptyList() else selected.toList()) },
                modifier = Modifier.testTag("save_status_privacy_button"),
            ) {
                Text("Done")
            }
        },
    )
}
