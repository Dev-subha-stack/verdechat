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
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Visibility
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
    val xOffsetDp: Float,
    val swayDp: Float,
    val maxTilt: Float,
)

@Composable
private fun SegmentedStatusRing(
    segmentCount: Int,
    unseenFlags: List<Boolean>,
    hasAnyUnseen: Boolean,
    modifier: Modifier = Modifier,
) {
    val infinite = rememberInfiniteTransition(label = "ringPulse")
    val pulse by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (hasAnyUnseen) 1.035f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "statusRingScale",
    )
    Canvas(modifier = modifier.scale(pulse)) {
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
    onReactToStatus: (StatusUpdate, String) -> Unit = { _, _ -> },
    onReplyToStatus: (StatusUpdate, String) -> Unit = { _, _ -> },
    onDeleteStatus: (StatusUpdate) -> Unit = {},
    onCreateChannel: (String, String) -> Unit,
    onToggleFollowChannel: (Channel) -> Unit,
    onOpenChannelPosts: @Composable (String) -> UiState<List<ChannelPost>>,
    onPostToChannel: (String, String) -> Unit,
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
    var statusAudienceMode by remember { mutableStateOf("ALL") }
    var statusAudienceUids by remember { mutableStateOf<List<String>>(emptyList()) }

    val photoStatusPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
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
    val statuses = remember(rawStatuses, currentUserId, nowMs) {
        rawStatuses.filter { st ->
            !st.isExpiredAt(nowMs) && (
                st.authorId == currentUserId ||
                    st.visibility == "PUBLIC" ||
                    currentUserId in st.allowedUids
                )
        }
    }
    val channels = (channelsState as? UiState.Success)?.data ?: emptyList()
    val myStatuses = statuses.filter { it.authorId == currentUserId }
    val groupedPeerStatuses = statuses
        .filter { it.authorId != currentUserId }
        .groupBy { it.authorId }
        .values
        .toList()

    val privacyLabel = when (statusAudienceMode) {
        "ONLY" -> "Only (${statusAudienceUids.size})"
        "EXCEPT" -> "Except (${statusAudienceUids.size})"
        else -> "Everyone"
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
                    Text(
                        text = "Updates",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 21.sp,
                    )
                },
                actions = {
                    Surface(
                        color = if (statusAudienceMode == "ALL") Color.White.copy(alpha = if (verde.isDark) 0.12f else 0.18f) else verde.accent,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .minimumInteractiveComponentSize()
                            .pressScale(0.95f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showPrivacyDialog = true
                            }
                            .testTag("status_privacy_button"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        ) {
                            Icon(
                                imageVector = if (statusAudienceMode == "ALL") Icons.Filled.People else Icons.Filled.Lock,
                                contentDescription = "Status privacy",
                                tint = verde.topBarContent,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = privacyLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = verde.topBarContent,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SmallFloatingActionButton(
                    onClick = { showTextStatusComposer = true },
                    containerColor = verde.composerBackground,
                    contentColor = verde.textPrimary,
                    modifier = Modifier
                        .pressScale()
                        .testTag("text_status_fab"),
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = "Text status")
                }
                FloatingActionButton(
                    onClick = { showPhotoSourceSheet = true },
                    containerColor = verde.brandGreen,
                    contentColor = if (verde.isDark) Color(0xFF0B141A) else Color.White,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .pressScale()
                        .testTag("photo_status_fab"),
                ) {
                    Icon(Icons.Filled.PhotoCamera, contentDescription = "Photo status")
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 110.dp),
        ) {
            item(key = "status_header") {
                Text(
                    text = "Status",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }

            item(key = "status_tray") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // My status card
                    item(key = "my_status") {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(74.dp)
                                .clickable {
                                    if (myStatuses.isNotEmpty()) {
                                        activeStatusAuthorId = currentUserId
                                    } else {
                                        showTextStatusComposer = true
                                    }
                                }
                                .testTag("my_status_card"),
                        ) {
                            Box(contentAlignment = Alignment.BottomEnd) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(66.dp),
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
                                        size = 56.dp,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(verde.accent)
                                        .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Add status",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                                if (myStatuses.any { !it.songData.isNullOrBlank() || !it.songTitle.isNullOrBlank() }) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF1E88E5))
                                            .border(1.5.dp, MaterialTheme.colorScheme.background, CircleShape),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.MusicNote,
                                            contentDescription = "Contains song",
                                            tint = Color.White,
                                            modifier = Modifier.size(11.dp),
                                        )
                                    }
                                }
                                if (myStatuses.any { it.visibility != "PUBLIC" || it.audienceMode != "ALL" }) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(verde.accent)
                                            .border(1.5.dp, MaterialTheme.colorScheme.background, CircleShape),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Lock,
                                            contentDescription = "Custom audience privacy",
                                            tint = Color.White,
                                            modifier = Modifier.size(11.dp),
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "My status",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (myStatuses.isNotEmpty()) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (myStatuses.isEmpty() && groupedPeerStatuses.isEmpty()) {
                        item(key = "empty_status_hint") {
                            Box(
                                contentAlignment = Alignment.CenterStart,
                                modifier = Modifier
                                    .height(78.dp)
                                    .padding(start = 4.dp, end = 16.dp),
                            ) {
                                Text(
                                    text = "No statuses yet.\nTap My status or the camera button to post one.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = verde.textSecondary,
                                )
                            }
                        }
                    }

                    items(groupedPeerStatuses, key = { it.first().authorId }) { group ->
                        val head = group.first()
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
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(76.dp)
                                .animateItem()
                                .pressScale(0.93f)
                                .clickable { activeStatusAuthorId = head.authorId }
                                .testTag("peer_status_${head.authorId}"),
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(66.dp),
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
                                        size = 56.dp,
                                    )
                                }
                                if (group.any { !it.songData.isNullOrBlank() || !it.songTitle.isNullOrBlank() }) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF1E88E5))
                                            .border(1.5.dp, MaterialTheme.colorScheme.background, CircleShape),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.MusicNote,
                                            contentDescription = "Contains song",
                                            tint = Color.White,
                                            modifier = Modifier.size(11.dp),
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = liveName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (hasUnseen) FontWeight.SemiBold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            item(key = "channels_divider") {
                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = verde.divider, thickness = 0.5.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Channels",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = { showCreateChannelDialog = true },
                        modifier = Modifier.testTag("create_channel_button"),
                    ) {
                        Text("+ Create", color = verde.accent)
                    }
                }
            }

            if (channels.isEmpty()) {
                item(key = "empty_channels") {
                    Text(
                        text = "Create a public channel to broadcast updates and announcements to followers.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = verde.textSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            } else {
                items(channels, key = { it.id }) { channel ->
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
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(verde.accent.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.Campaign, contentDescription = null, tint = verde.accent)
                            }
                        },
                        trailingContent = {
                            if (isFollowing) {
                                OutlinedButton(onClick = { onToggleFollowChannel(channel) }) {
                                    Text("Following")
                                }
                            } else {
                                Button(
                                    onClick = { onToggleFollowChannel(channel) },
                                    colors = ButtonDefaults.buttonColors(containerColor = verde.accent),
                                ) {
                                    Text("Follow")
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
        ModalBottomSheet(onDismissRequest = { showPhotoSourceSheet = false }) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                Text(
                    text = "Share status",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                )
                ListItem(
                    headlineContent = { Text("Take photo") },
                    leadingContent = {
                        Icon(Icons.Filled.PhotoCamera, contentDescription = null, tint = verde.accent)
                    },
                    modifier = Modifier.clickable {
                        showPhotoSourceSheet = false
                        launchCameraForStatus()
                    },
                )
                ListItem(
                    headlineContent = { Text("Choose from gallery") },
                    leadingContent = {
                        Icon(Icons.Filled.Image, contentDescription = null, tint = verde.accent)
                    },
                    modifier = Modifier.clickable {
                        showPhotoSourceSheet = false
                        photoStatusPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                )
                ListItem(
                    headlineContent = { Text("Share GIF status") },
                    leadingContent = {
                        Icon(Icons.Filled.GifBox, contentDescription = null, tint = verde.accent)
                    },
                    modifier = Modifier
                        .clickable {
                            showPhotoSourceSheet = false
                            showGifStatusPicker = true
                        }
                        .testTag("share_gif_status_option"),
                )
            }
        }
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
                    0xFF0B141AL,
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
                            0xFF0B141AL,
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
            currentSelectedUids = statusAudienceUids,
            availableUsers = publicUsers.filter { it.userId != currentUserId },
            onDismiss = { showPrivacyDialog = false },
            onSave = { mode, uids ->
                statusAudienceMode = mode
                statusAudienceUids = uids
                showPrivacyDialog = false
                onNotice(
                    when (mode) {
                        "ONLY" -> "Next status will be shared with ${uids.size} selected contact(s)"
                        "EXCEPT" -> "Next status will be hidden from ${uids.size} contact(s)"
                        else -> "Next status will be visible to everyone"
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
private fun TextStatusComposerDialog(
    onDismiss: () -> Unit,
    onPost: (String, Long, MediaHelper.AudioTrackInfo?) -> Unit,
    onNotice: (String) -> Unit,
) {
    val verde = LocalVerdeColors.current
    val haptic = LocalHapticFeedback.current
    var text by remember { mutableStateOf("") }
    var colorIdx by remember { mutableIntStateOf(0) }
    var attachedSong by remember { mutableStateOf<MediaHelper.AudioTrackInfo?>(null) }
    var showMusicSheet by remember { mutableStateOf(false) }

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
                            .background(Color.Black.copy(alpha = 0.24f)),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                    }

                    val chipColor by animateColorAsState(
                        targetValue = if (attachedSong != null) verde.accent.copy(alpha = 0.9f) else Color.Black.copy(alpha = 0.26f),
                        animationSpec = tween(220),
                        label = "textSongChipColor",
                    )
                    Surface(
                        color = chipColor,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(24.dp))
                            .clip(RoundedCornerShape(24.dp))
                            .pressScale(0.95f)
                            .clickable { showMusicSheet = true }
                            .testTag("status_text_add_music_button"),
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

                    // Keep layout balanced cleanly
                    Spacer(Modifier.size(48.dp))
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
                        text = "Type a status...",
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                    )
                }
                BasicTextField(
                    value = text,
                    onValueChange = { text = it.take(400) },
                    textStyle = TextStyle(
                        color = Color.White,
                        fontSize = 28.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.25f),
                            offset = Offset(0f, 3f),
                            blurRadius = 8f,
                        ),
                    ),
                    cursorBrush = SolidColor(Color.White),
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
        if (!current.songData.isNullOrBlank()) {
            val started = songPlayer.play(
                dataUrl = current.songData,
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
    }

    LaunchedEffect(isPaused, isMuted, current.id) {
        songPlayer.setMuted(isMuted)
        if (hasPlayableSong) {
            if (isPaused) songPlayer.pause() else songPlayer.resume()
        }
    }

    val floatingReactions = remember { mutableStateListOf<FloatingStatusReaction>() }
    val myReaction = current.reactions[currentUserId]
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
    val viewerUids = remember(current.viewedBy, current.authorId, current.viewerTimestamps, current.reactions) {
        (current.viewedBy + current.reactions.keys)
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
                .pointerInput(statuses.size, safeIndex, isReplyFocused, replyText, isCreator, myReaction, current.id) {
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
                            if (!isCreator) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (myReaction != "❤️") {
                                    onReact(current, "❤️")
                                }
                                doubleTapHeartTrigger += 1
                                val baseId = System.nanoTime()
                                floatingReactions.add(FloatingStatusReaction(baseId, "❤️", 0f, 16f, 14f))
                                floatingReactions.add(FloatingStatusReaction(baseId + 1, "❤️", -34f, -18f, -18f))
                                floatingReactions.add(FloatingStatusReaction(baseId + 2, "❤️", 34f, 20f, 18f))
                            }
                        },
                        onTap = { offset ->
                            if (isReplyFocused || replyText.isNotBlank()) {
                                focusManager.clearFocus()
                                return@detectTapGestures
                            }
                            if (offset.x < size.width * 0.30f) {
                                if (safeIndex > 0) {
                                    slideDirection = -1
                                    index = safeIndex - 1
                                } else {
                                    progress = 0f
                                }
                            } else {
                                if (safeIndex < statuses.lastIndex) {
                                    slideDirection = 1
                                    index = safeIndex + 1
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
                    val (topC, botC) = statusGradientColors(slide.backgroundColorHex)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.linearGradient(colors = listOf(topC, botC)))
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

            // Floating swirling emoji burst overlay when viewers react
            floatingReactions.forEach { burst ->
                androidx.compose.runtime.key(burst.id) {
                    val anim = remember { Animatable(0f) }
                    LaunchedEffect(burst.id) {
                        anim.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
                        )
                        floatingReactions.remove(burst)
                    }
                    val p = anim.value
                    val sway = sin(p * Math.PI * 2.0).toFloat() * burst.swayDp
                    val tilt = sin(p * Math.PI * 2.5).toFloat() * burst.maxTilt
                    val popScale = when {
                        p < 0.18f -> 0.5f + (p / 0.18f) * 0.85f
                        p < 0.45f -> 1.35f - ((p - 0.18f) / 0.27f) * 0.25f
                        else -> 1.1f - ((p - 0.45f) / 0.55f) * 0.2f
                    }
                    Text(
                        text = burst.emoji,
                        fontSize = 36.sp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(bottom = if (isCreator) 90.dp else 156.dp)
                            .offset {
                                IntOffset(
                                    x = ((burst.xOffsetDp + sway) * density).roundToInt(),
                                    y = (-p * 290f * density).roundToInt(),
                                )
                            }
                            .rotate(tilt)
                            .scale(popScale)
                            .alpha((1f - p * 0.95f).coerceIn(0f, 1f)),
                    )
                }
            }

            // Double-tap center heart pop overlay
            if (centerHeartAlpha.value > 0.01f) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = null,
                    tint = Color(0xFFFF3B5C),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(104.dp)
                        .scale(centerHeartScale.value)
                        .alpha(centerHeartAlpha.value),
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

                    if (reactionCounts.isNotEmpty()) {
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
                                reactionCounts.take(5).forEach { (emoji, count) ->
                                    val isHeart = emoji == "❤️"
                                    Surface(
                                        color = if (isHeart) Color(0xFFFF3B5C).copy(alpha = 0.25f) else Color.Transparent,
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Text(
                                            text = "$emoji $count",
                                            color = if (isHeart) Color(0xFFFFB4C2) else Color.White,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(
                                                horizontal = if (isHeart) 8.dp else 2.dp,
                                                vertical = if (isHeart) 2.dp else 0.dp,
                                            ),
                                        )
                                    }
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

                    Surface(
                        color = Color.Black.copy(alpha = 0.54f),
                        shape = RoundedCornerShape(30.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(0.5.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(30.dp))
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
                                    targetValue = if (selected) 1.24f else 1f,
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
                                        .background(if (selected) verde.accent.copy(alpha = 0.85f) else Color.Transparent)
                                        .pressScale(0.86f)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onReact(current, emoji)
                                            if (!selected) {
                                                val baseId = System.nanoTime()
                                                val xBase = (emojiIdx - 2.5f) * 32f
                                                floatingReactions.add(FloatingStatusReaction(baseId, emoji, xBase, 14f, 16f))
                                                floatingReactions.add(FloatingStatusReaction(baseId + 1, emoji, xBase - 28f, -18f, -20f))
                                                floatingReactions.add(FloatingStatusReaction(baseId + 2, emoji, xBase + 26f, 20f, 18f))
                                                floatingReactions.add(FloatingStatusReaction(baseId + 3, emoji, xBase - 8f, 10f, -12f))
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

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.6f),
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
                                if (replyText.isEmpty()) {
                                    Text(
                                        text = "Reply to $authorFirstName...",
                                        color = Color.White.copy(alpha = 0.72f),
                                        style = MaterialTheme.typography.bodyLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                BasicTextField(
                                    value = replyText,
                                    onValueChange = { replyText = it.take(500) },
                                    textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                                    cursorBrush = SolidColor(verde.accent),
                                    maxLines = 3,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .onFocusChanged { state -> isReplyFocused = state.isFocused }
                                        .testTag("status_reply_input"),
                                )
                            }
                        }

                        val isLiked = myReaction == "❤️"
                        val likeScale by animateFloatAsState(
                            targetValue = if (isLiked) 1.12f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium,
                            ),
                            label = "statusLikeScale",
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .scale(likeScale)
                                .clip(CircleShape)
                                .background(
                                    if (isLiked) Color(0xFFFF3B5C).copy(alpha = 0.28f)
                                    else Color.Black.copy(alpha = 0.45f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isLiked) Color(0xFFFF3B5C).copy(alpha = 0.7f) else Color.White.copy(alpha = 0.22f),
                                    shape = CircleShape,
                                )
                                .pressScale(0.86f)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onReact(current, "❤️")
                                    if (!isLiked) {
                                        val baseId = System.nanoTime()
                                        floatingReactions.add(FloatingStatusReaction(baseId, "❤️", 80f, 14f, 16f))
                                        floatingReactions.add(FloatingStatusReaction(baseId + 1, "❤️", 56f, -16f, -18f))
                                        floatingReactions.add(FloatingStatusReaction(baseId + 2, "❤️", 98f, 18f, 14f))
                                    }
                                }
                                .testTag("status_like_button"),
                        ) {
                            Icon(
                                imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = if (isLiked) "Unlike status" else "Like status",
                                tint = if (isLiked) Color(0xFFFF3B5C) else Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        val canSend = replyText.isNotBlank()
                        val sendScale by animateFloatAsState(
                            targetValue = if (canSend) 1.06f else 0.96f,
                            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                            label = "replySendMorph",
                        )
                        val sendBg by animateColorAsState(
                            targetValue = if (canSend) verde.accent else Color.Black.copy(alpha = 0.45f),
                            animationSpec = tween(200),
                            label = "replySendBg",
                        )
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .scale(sendScale)
                                .clip(CircleShape)
                                .background(sendBg)
                                .border(
                                    width = if (canSend) 0.dp else 1.dp,
                                    color = if (canSend) Color.Transparent else Color.White.copy(alpha = 0.22f),
                                    shape = CircleShape,
                                )
                                .pressScale(0.9f)
                                .clickable(enabled = canSend) {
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
                                tint = if (canSend) Color.White else Color.White.copy(alpha = 0.55f),
                                modifier = Modifier.size(20.dp),
                            )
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
                    if (reactionCounts.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                                trailingContent = reactionEmoji?.let { emoji ->
                                    {
                                        Surface(
                                            color = verde.accent.copy(alpha = 0.14f),
                                            shape = CircleShape,
                                        ) {
                                            Text(
                                                text = emoji,
                                                fontSize = 18.sp,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                            )
                                        }
                                    }
                                },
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
        Triple("ALL", "Everyone", "All VerdeChat contacts can view your status"),
        Triple("ONLY", "Only share with...", "Only selected people can view your status"),
        Triple("EXCEPT", "Hide from...", "Everyone except selected people can view"),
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
