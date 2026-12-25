package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.filled.AddIcCall
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import com.example.data.CallAudioCuePlayer
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.CallDirection
import com.example.data.CallLog
import com.example.data.CallSession
import com.example.data.CallStatus
import com.example.data.CallType
import com.example.data.UiState
import com.example.data.UserPublic
import com.example.data.WebRtcCallManager
import com.example.ui.MessagingViewModel
import com.example.ui.components.TimestampFormatter
import com.example.ui.components.UserAvatar
import com.example.ui.components.pressScale
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalVerdeColors
import com.example.ui.theme.MissedCallRed
import android.util.Log
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.launch
import org.webrtc.IceCandidate
import org.webrtc.PeerConnection
import org.webrtc.SurfaceViewRenderer
import java.util.UUID

data class ActiveCallSession(
    val peerUid: String,
    val peerName: String,
    val peerPhotoUrl: String?,
    val callType: CallType,
    val sessionId: String = "call_${UUID.randomUUID().toString().replace("-", "").take(18)}",
    val isCaller: Boolean = true,
    val offerSdp: String? = null,
    val groupParticipants: List<UserPublic> = emptyList(),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CallsTab(
    currentUserId: String,
    callsState: UiState<List<CallLog>>,
    publicUsers: List<UserPublic>,
    onStartCall: (ActiveCallSession) -> Unit,
    onClearCallLog: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
) {
    val verde = LocalVerdeColors.current
    var showNewCallSheet by remember { mutableStateOf(false) }
    var newCallSheetFilterType by remember { mutableStateOf<CallType?>(null) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showClearConfirmDialog by remember { mutableStateOf(false) }
    val callableUsers = remember(publicUsers, currentUserId) {
        publicUsers.filter { it.userId != currentUserId }
    }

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
                            color = if (verde.isDark) Color(0xFF202C33) else Color(0xFFF0F2F5),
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
                                            text = "Search calls...",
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
                                            .testTag("search_calls_input"),
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "Calls",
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
                            modifier = Modifier.testTag("search_calls_button"),
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = "Search calls")
                        }
                        Box {
                            IconButton(
                                onClick = { showOverflowMenu = true },
                                modifier = Modifier.testTag("calls_overflow_button"),
                            ) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "More options")
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Clear call log") },
                                    leadingIcon = { Icon(Icons.Filled.DeleteSweep, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showClearConfirmDialog = true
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
            FloatingActionButton(
                onClick = { showNewCallSheet = true },
                containerColor = verde.brandGreen,
                contentColor = if (verde.isDark) Color(0xFF0B141A) else Color.White,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .pressScale()
                    .testTag("new_call_fab"),
            ) {
                Icon(Icons.Filled.AddIcCall, contentDescription = "Start call")
            }
        },
    ) { innerPadding ->
        when (callsState) {
            is UiState.Loading -> {
                Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = EmeraldPrimary)
                }
            }
            is UiState.Error -> {
                Box(Modifier.fillMaxSize().padding(innerPadding).padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(callsState.message, color = MaterialTheme.colorScheme.error)
                }
            }
            is UiState.Success -> {
                val query = searchQuery.trim().lowercase()
                val calls = remember(callsState.data, query) {
                    if (query.isEmpty()) callsState.data
                    else callsState.data.filter { it.peerName.lowercase().contains(query) }
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (query.isEmpty()) {
                        item(key = "quick_actions_row") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                CallQuickActionButton(
                                    icon = Icons.Filled.Call,
                                    label = "Voice",
                                    onClick = {
                                        newCallSheetFilterType = CallType.VOICE
                                        showNewCallSheet = true
                                    },
                                    testTag = "quick_voice_call_button",
                                )
                                CallQuickActionButton(
                                    icon = Icons.Filled.Videocam,
                                    label = "Video",
                                    onClick = {
                                        newCallSheetFilterType = CallType.VIDEO
                                        showNewCallSheet = true
                                    },
                                    testTag = "quick_video_call_button",
                                )
                                CallQuickActionButton(
                                    icon = Icons.Filled.People,
                                    label = "Contacts",
                                    onClick = {
                                        newCallSheetFilterType = null
                                        showNewCallSheet = true
                                    },
                                    testTag = "quick_contacts_call_button",
                                )
                            }
                        }
                    }

                    item(key = "recent_header") {
                        Text(
                            text = "Recent",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = verde.textPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }

                    if (calls.isEmpty()) {
                        item(key = "empty_calls") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 32.dp, vertical = 48.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Call,
                                    contentDescription = null,
                                    tint = verde.brandGreen.copy(alpha = 0.65f),
                                    modifier = Modifier.size(56.dp),
                                )
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = if (query.isNotEmpty()) "No matching calls" else "No recent calls",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = verde.textPrimary,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = if (query.isNotEmpty()) {
                                        "No calls matched \"$searchQuery\"."
                                    } else {
                                        "Tap Voice, Video, or the call button below to start a call."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = verde.textSecondary,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    } else {
                        items(calls, key = { it.id }) { log ->
                            val isMissed = CallDirection.fromRaw(log.direction) == CallDirection.MISSED
                            val callType = CallType.fromRaw(log.callType)
                            val resolvedPeerPhoto = publicUsers.firstOrNull { it.userId == log.peerUid }?.photoUrl
                                ?: log.peerPhotoUrl
                            val dirIcon = when (CallDirection.fromRaw(log.direction)) {
                                CallDirection.INCOMING -> Icons.AutoMirrored.Filled.CallReceived
                                CallDirection.OUTGOING -> Icons.AutoMirrored.Filled.CallMade
                                CallDirection.MISSED -> Icons.AutoMirrored.Filled.CallMissed
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (log.peerUid != currentUserId) {
                                            onStartCall(
                                                ActiveCallSession(
                                                    peerUid = log.peerUid,
                                                    peerName = log.peerName,
                                                    peerPhotoUrl = resolvedPeerPhoto,
                                                    callType = callType,
                                                )
                                            )
                                        }
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                            ) {
                                UserAvatar(name = log.peerName, photoUrl = resolvedPeerPhoto, size = 48.dp)
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = log.peerName,
                                        color = if (isMissed) MissedCallRed else verde.textPrimary,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 16.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = dirIcon,
                                            contentDescription = null,
                                            tint = if (isMissed) MissedCallRed else verde.brandGreen,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        val timeLabel = TimestampFormatter.formatCallTime(log.createdAt)
                                        val durText = if (log.durationSeconds > 0L) " • ${log.durationSeconds}s" else ""
                                        Text(
                                            text = "$timeLabel$durText",
                                            color = verde.textSecondary,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (log.peerUid != currentUserId) {
                                    IconButton(onClick = {
                                        onStartCall(
                                            ActiveCallSession(
                                                peerUid = log.peerUid,
                                                peerName = log.peerName,
                                                peerPhotoUrl = resolvedPeerPhoto,
                                                callType = callType,
                                            )
                                        )
                                    }) {
                                        Icon(
                                            imageVector = if (callType == CallType.VIDEO) Icons.Filled.Videocam else Icons.Filled.Call,
                                            contentDescription = "Call again",
                                            tint = verde.textPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showClearConfirmDialog = false },
            title = { Text("Clear call log?") },
            text = { Text("This will remove all calls from your call history.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirmDialog = false
                        onClearCallLog()
                    },
                ) {
                    Text("Clear", color = MissedCallRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirmDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showNewCallSheet) {
        ModalBottomSheet(onDismissRequest = {
            showNewCallSheet = false
            newCallSheetFilterType = null
        }) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                Text(
                    text = when (newCallSheetFilterType) {
                        CallType.VOICE -> "Start voice call"
                        CallType.VIDEO -> "Start video call"
                        null -> "Start a call"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
                if (callableUsers.isEmpty()) {
                    Text(
                        text = "No other contacts are signed in to VerdeChat yet. Once another user joins, you can place voice or video calls here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = verde.textSecondary,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                        items(callableUsers, key = { it.userId }) { user ->
                            ListItem(
                                headlineContent = { Text(user.displayName, fontWeight = FontWeight.Medium) },
                                supportingContent = {
                                    Text(
                                        text = if (user.online) "Online" else user.about,
                                        color = if (user.online) EmeraldPrimary else verde.textSecondary,
                                        maxLines = 1,
                                    )
                                },
                                leadingContent = {
                                    UserAvatar(
                                        name = user.displayName,
                                        photoUrl = user.photoUrl,
                                        isOnline = user.online,
                                        size = 42.dp,
                                    )
                                },
                                trailingContent = {
                                    Row {
                                        IconButton(onClick = {
                                            showNewCallSheet = false
                                            onStartCall(
                                                ActiveCallSession(
                                                    peerUid = user.userId,
                                                    peerName = user.displayName,
                                                    peerPhotoUrl = user.photoUrl,
                                                    callType = CallType.VOICE,
                                                )
                                            )
                                        }) {
                                            Icon(Icons.Filled.Call, contentDescription = "Voice call", tint = EmeraldPrimary)
                                        }
                                        IconButton(onClick = {
                                            showNewCallSheet = false
                                            onStartCall(
                                                ActiveCallSession(
                                                    peerUid = user.userId,
                                                    peerName = user.displayName,
                                                    peerPhotoUrl = user.photoUrl,
                                                    callType = CallType.VIDEO,
                                                )
                                            )
                                        }) {
                                            Icon(Icons.Filled.Videocam, contentDescription = "Video call", tint = EmeraldPrimary)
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
}

@Composable
private fun CallQuickActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
) {
    val verde = LocalVerdeColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag(testTag),
    ) {
        Surface(
            color = if (verde.isDark) Color(0xFF1F2C34) else Color(0xFFF0F2F5),
            shape = CircleShape,
            modifier = Modifier.size(54.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = verde.textPrimary,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = verde.textPrimary,
        )
    }
}

@Composable
fun IncomingCallDialog(
    session: CallSession,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val isVideo = CallType.fromRaw(session.callType) == CallType.VIDEO

    DisposableEffect(session.id) {
        CallAudioCuePlayer.startIncomingRingtone(context, session.id)
        onDispose {
            CallAudioCuePlayer.stopForSession(session.id)
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "incomingCallPulse")
    val ringScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ringScale",
    )

    Dialog(
        onDismissRequest = onDecline,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0A1F1B),
                            Color(0xFF0B141A),
                            Color(0xFF071014),
                        )
                    )
                )
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(28.dp),
        ) {
            // Subtle E2EE header badge
            Surface(
                color = Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.12f)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = "End-to-end encrypted",
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 72.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Surface(
                    color = EmeraldPrimary.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(0.5.dp, EmeraldPrimary.copy(alpha = 0.4f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = if (isVideo) Icons.Filled.Videocam else Icons.Filled.Call,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (isVideo) "Incoming video call" else "Incoming voice call",
                            color = EmeraldPrimary,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Spacer(Modifier.height(36.dp))

                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(176.dp)
                            .scale(ringScale * 1.05f)
                            .clip(CircleShape)
                            .background(EmeraldPrimary.copy(alpha = 0.08f)),
                    )
                    Box(
                        modifier = Modifier
                            .size(144.dp)
                            .scale(ringScale)
                            .clip(CircleShape)
                            .background(EmeraldPrimary.copy(alpha = 0.18f)),
                    )
                    Box(
                        modifier = Modifier
                            .size(124.dp)
                            .clip(CircleShape)
                            .border(2.dp, EmeraldPrimary.copy(alpha = 0.55f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        UserAvatar(
                            name = session.callerName,
                            photoUrl = session.callerPhotoUrl,
                            size = 116.dp,
                        )
                    }
                }

                Spacer(Modifier.height(26.dp))

                Text(
                    text = session.callerName,
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Ringing...",
                    color = Color.White.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 36.dp, start = 24.dp, end = 24.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        color = MissedCallRed,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(66.dp)
                            .pressScale()
                            .clip(CircleShape)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                CallAudioCuePlayer.stopForSession(session.id)
                                onDecline()
                            }
                            .testTag("decline_incoming_call"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.CallEnd,
                                contentDescription = "Decline call",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Decline", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelLarge)
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        color = EmeraldPrimary,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(66.dp)
                            .pressScale()
                            .clip(CircleShape)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                CallAudioCuePlayer.stopForSession(session.id)
                                onAccept()
                            }
                            .testTag("accept_incoming_call"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isVideo) Icons.Filled.Videocam else Icons.Filled.Call,
                                contentDescription = "Accept call",
                                tint = Color.White,
                                modifier = Modifier.size(30.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Accept", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun CallOverlayDialog(
    session: ActiveCallSession,
    currentUserId: String,
    vm: MessagingViewModel,
    onEndCall: (CallDirection, Long) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isVideoCall = session.callType == CallType.VIDEO
    val requiredPermissions = remember(isVideoCall) {
        if (isVideoCall) {
            arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
        } else {
            arrayOf(Manifest.permission.RECORD_AUDIO)
        }
    }

    var permissionsGranted by remember(session.sessionId) {
        mutableStateOf(
            requiredPermissions.all {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }
        )
    }

    var elapsedSeconds by remember(session.sessionId) { mutableLongStateOf(0L) }
    var muted by remember(session.sessionId) { mutableStateOf(false) }
    var speaker by remember(session.sessionId) { mutableStateOf(isVideoCall) }
    var videoEnabled by remember(session.sessionId) { mutableStateOf(isVideoCall) }
    var remoteVideoAvailable by remember(session.sessionId) { mutableStateOf(false) }
    var callStatusLabel by remember(session.sessionId) {
        mutableStateOf(if (session.isCaller) "Calling..." else "Connecting...")
    }
    var callConnected by remember(session.sessionId) { mutableStateOf(false) }
    var signalingConnected by remember(session.sessionId) { mutableStateOf(false) }
    var sessionReady by remember(session.sessionId) { mutableStateOf(!session.isCaller) }
    var callError by remember(session.sessionId) { mutableStateOf<String?>(null) }
    var cameraWarning by remember(session.sessionId) { mutableStateOf<String?>(null) }
    var finished by remember(session.sessionId) { mutableStateOf(false) }
    val pendingLocalCandidates = remember(session.sessionId) { mutableListOf<IceCandidate>() }
    val latestSessionReady by rememberUpdatedState(sessionReady)
    val latestFinished by rememberUpdatedState(finished)

    val latestOnEndCall by rememberUpdatedState(onEndCall)

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val allGranted = requiredPermissions.all { result[it] == true }
        permissionsGranted = allGranted
        if (!allGranted) {
            callError = if (isVideoCall) {
                "Microphone and camera permissions are required for video calls."
            } else {
                "Microphone permission is required for voice calls."
            }
        }
    }

    LaunchedEffect(session.sessionId) {
        if (!permissionsGranted) {
            permissionLauncher.launch(requiredPermissions)
        }
    }

    val rtcManager = remember(session.sessionId, permissionsGranted) {
        if (!permissionsGranted) {
            null
        } else {
            WebRtcCallManager(
                context = context,
                isVideoCall = isVideoCall,
                onLocalIceCandidate = { cand ->
                    if (latestFinished) return@WebRtcCallManager
                    if (latestSessionReady) {
                        scope.launch {
                            vm.sendIceCandidate(
                                sessionId = session.sessionId,
                                memberUids = listOf(currentUserId, session.peerUid),
                                sdpMid = cand.sdpMid ?: "0",
                                sdpMLineIndex = cand.sdpMLineIndex,
                                candidate = cand.sdp,
                            )
                        }
                    } else {
                        synchronized(pendingLocalCandidates) {
                            pendingLocalCandidates.add(cand)
                        }
                    }
                },
                onIceStateChanged = { iceState ->
                    when (iceState) {
                        PeerConnection.IceConnectionState.CONNECTED,
                        PeerConnection.IceConnectionState.COMPLETED -> {
                            callConnected = true
                            callStatusLabel = "Connected"
                        }
                        PeerConnection.IceConnectionState.DISCONNECTED -> {
                            if (callConnected) callStatusLabel = "Reconnecting..."
                        }
                        PeerConnection.IceConnectionState.FAILED -> {
                            if (callConnected) callStatusLabel = "Reconnecting..."
                        }
                        else -> {}
                    }
                },
                onRemoteVideoChanged = { hasVideo ->
                    remoteVideoAvailable = hasVideo
                },
                onCallError = { msg ->
                    callError = msg
                },
                onCameraWarning = { msg ->
                    cameraWarning = msg
                },
            )
        }
    }

    val terminateCall: (CallStatus, CallDirection) -> Unit = { targetStatus, dir ->
        if (!finished) {
            finished = true
            val finalDuration = elapsedSeconds
            if (sessionReady) {
                scope.launch {
                    vm.updateCallSessionStatus(session.sessionId, targetStatus)
                }
            }
            rtcManager?.release()
            latestOnEndCall(dir, finalDuration)
        }
    }

    val haptic = LocalHapticFeedback.current

    DisposableEffect(session.sessionId, rtcManager) {
        onDispose {
            CallAudioCuePlayer.stopForSession(session.sessionId)
            rtcManager?.release()
        }
    }

    // Play a soft outgoing ringback tone while calling and waiting for peer to answer
    LaunchedEffect(
        session.sessionId,
        session.isCaller,
        permissionsGranted,
        signalingConnected,
        callConnected,
        callError,
        finished,
    ) {
        val shouldPlayRingback = session.isCaller &&
            permissionsGranted &&
            !signalingConnected &&
            !callConnected &&
            callError == null &&
            !finished
        if (shouldPlayRingback) {
            CallAudioCuePlayer.startOutgoingRingback(session.sessionId)
        } else {
            CallAudioCuePlayer.stopForSession(session.sessionId)
        }
    }

    LaunchedEffect(rtcManager, callConnected) {
        val rtc = rtcManager ?: return@LaunchedEffect
        if (callConnected) {
            rtc.ensureAudioActive(speaker)
        } else {
            rtc.setSpeakerphone(speaker)
            rtc.setMuted(muted)
        }
    }

    // Signaling setup (Create offer & flush buffered ICE candidates OR fetch/accept offer + answer)
    LaunchedEffect(session.sessionId, rtcManager) {
        val rtc = rtcManager ?: return@LaunchedEffect
        if (session.isCaller) {
            val offerRes = rtc.createOfferSdp()
            if (offerRes.isFailure) {
                callError = offerRes.exceptionOrNull()?.localizedMessage ?: "Failed to initiate call"
                return@LaunchedEffect
            }
            val offerSdp = offerRes.getOrThrow()
            callStatusLabel = "Calling..."
            val createRes = vm.createCallSession(
                sessionId = session.sessionId,
                calleeUid = session.peerUid,
                calleeName = session.peerName,
                calleePhotoUrl = session.peerPhotoUrl,
                callType = session.callType,
                offerSdp = offerSdp,
            )
            if (createRes.isFailure) {
                callError = createRes.exceptionOrNull()?.localizedMessage ?: "Unable to reach recipient"
                return@LaunchedEffect
            }
            sessionReady = true
            callStatusLabel = "Ringing..."
            // Flush any local ICE candidates gathered while creating the Firestore session doc
            val buffered = synchronized(pendingLocalCandidates) {
                pendingLocalCandidates.toList().also { pendingLocalCandidates.clear() }
            }
            buffered.forEach { cand ->
                launch {
                    vm.sendIceCandidate(
                        sessionId = session.sessionId,
                        memberUids = listOf(currentUserId, session.peerUid),
                        sdpMid = cand.sdpMid ?: "0",
                        sdpMLineIndex = cand.sdpMLineIndex,
                        candidate = cand.sdp,
                    )
                }
            }
        } else {
            val offerSdp = session.offerSdp?.takeIf { it.isNotBlank() }
                ?: run {
                    callStatusLabel = "Connecting..."
                    vm.observeCallSession(session.sessionId)
                        .retryWhen { cause, attempt ->
                            if (latestFinished || attempt >= 4) false
                            else {
                                Log.w("CallOverlay", "Retrying offer fetch after error: ${cause.message}")
                                delay(400L * (attempt + 1))
                                true
                            }
                        }
                        .catch { emit(null) }
                        .firstOrNull { !it?.offerSdp.isNullOrBlank() }
                        ?.offerSdp
                }
            if (offerSdp.isNullOrBlank()) {
                callError = "Call offer unavailable"
                return@LaunchedEffect
            }
            val ansRes = rtc.acceptOfferAndCreateAnswer(offerSdp)
            if (ansRes.isFailure) {
                callError = ansRes.exceptionOrNull()?.localizedMessage ?: "Could not answer call"
                return@LaunchedEffect
            }
            val answerSdp = ansRes.getOrThrow()
            vm.answerCallSession(session.sessionId, answerSdp)
                .onSuccess {
                    signalingConnected = true
                    if (!callConnected) callStatusLabel = "Connecting..."
                }
                .onFailure {
                    callError = it.localizedMessage ?: "Failed to connect call"
                }
        }
    }

    // Observe Firestore call_session status & answer SDP ONLY once the session doc exists
    LaunchedEffect(session.sessionId, rtcManager, sessionReady) {
        val rtc = rtcManager ?: return@LaunchedEffect
        if (!sessionReady) return@LaunchedEffect
        var appliedAnswer = false
        vm.observeCallSession(session.sessionId)
            .retryWhen { cause, attempt ->
                if (latestFinished || attempt >= 5) false
                else {
                    Log.w("CallOverlay", "Retrying call session listener (attempt ${attempt + 1}): ${cause.message}")
                    delay(500L * (attempt + 1))
                    true
                }
            }
            .catch { cause ->
                Log.w("CallOverlay", "Call session listener failed", cause)
                if (!latestFinished && callError == null) {
                    callError = cause.localizedMessage ?: "Unable to sync call status"
                }
            }
            .collect { doc ->
                val remote = doc ?: return@collect
                if (!appliedAnswer && session.isCaller && !remote.answerSdp.isNullOrBlank()) {
                    appliedAnswer = true
                    signalingConnected = true
                    if (!callConnected) callStatusLabel = "Connecting..."
                    val answerRes = rtc.applyRemoteAnswer(remote.answerSdp)
                    if (answerRes.isFailure) {
                        callError = answerRes.exceptionOrNull()?.localizedMessage ?: "Audio handshake failed"
                    }
                }
                when (CallStatus.fromRaw(remote.status)) {
                    CallStatus.CONNECTED -> {
                        signalingConnected = true
                        if (!callConnected) callStatusLabel = "Connecting..."
                    }
                    CallStatus.DECLINED -> {
                        callStatusLabel = "Call declined"
                        delay(900L)
                        terminateCall(
                            CallStatus.DECLINED,
                            if (session.isCaller) CallDirection.OUTGOING else CallDirection.MISSED,
                        )
                    }
                    CallStatus.MISSED -> {
                        callStatusLabel = "No answer"
                        delay(900L)
                        terminateCall(
                            CallStatus.MISSED,
                            if (session.isCaller) CallDirection.OUTGOING else CallDirection.MISSED,
                        )
                    }
                    CallStatus.ENDED -> {
                        callStatusLabel = "Call ended"
                        delay(600L)
                        terminateCall(
                            CallStatus.ENDED,
                            if (session.isCaller) CallDirection.OUTGOING else CallDirection.INCOMING,
                        )
                    }
                    CallStatus.RINGING -> Unit
                }
            }
    }

    // Observe peer ICE candidates ONLY once the session doc exists
    LaunchedEffect(session.sessionId, rtcManager, sessionReady) {
        val rtc = rtcManager ?: return@LaunchedEffect
        if (!sessionReady) return@LaunchedEffect
        val seenCandidateIds = mutableSetOf<String>()
        vm.observeCallCandidates(session.sessionId)
            .retryWhen { cause, attempt ->
                if (latestFinished || attempt >= 5) false
                else {
                    Log.w("CallOverlay", "Retrying ICE candidates listener (attempt ${attempt + 1}): ${cause.message}")
                    delay(500L * (attempt + 1))
                    true
                }
            }
            .catch { cause ->
                Log.w("CallOverlay", "ICE candidate listener failed", cause)
            }
            .collect { records ->
                records.forEach { rec ->
                    if (rec.senderId != currentUserId && seenCandidateIds.add(rec.id)) {
                        rtc.addRemoteIceCandidate(
                            IceCandidate(rec.sdpMid, rec.sdpMLineIndex, rec.candidate)
                        )
                    }
                }
            }
    }

    // Ring timeout for unanswered outgoing calls (45 seconds)
    LaunchedEffect(session.sessionId, callConnected, signalingConnected, permissionsGranted) {
        if (session.isCaller && permissionsGranted && !callConnected && !signalingConnected) {
            delay(45_000L)
            if (!callConnected && !signalingConnected && !finished) {
                callStatusLabel = "No answer"
                terminateCall(CallStatus.MISSED, CallDirection.OUTGOING)
            }
        }
    }

    // Media handshake timeout after peer accepts (tries ICE restart once, then shows helpful message)
    LaunchedEffect(session.sessionId, signalingConnected, callConnected, rtcManager) {
        val rtc = rtcManager ?: return@LaunchedEffect
        if (signalingConnected && !callConnected) {
            delay(10_000L)
            if (!callConnected && !finished && session.isCaller) {
                rtc.tryRestartIceOnce()
                callStatusLabel = "Still connecting..."
            }
            delay(15_000L)
            if (!callConnected && !finished && callError == null) {
                callStatusLabel = "Connecting (network relay needed)"
            }
        }
    }

    // Call duration timer (starts only once connected)
    LaunchedEffect(session.sessionId, callConnected) {
        if (callConnected) {
            while (!finished) {
                delay(1000L)
                elapsedSeconds += 1L
            }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "outgoingRingPulse")
    val ringScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseScale",
    )

    Dialog(
        onDismissRequest = {
            val endDir = when {
                !callConnected && session.isCaller -> CallDirection.OUTGOING
                !callConnected -> CallDirection.MISSED
                session.isCaller -> CallDirection.OUTGOING
                else -> CallDirection.INCOMING
            }
            val endStatus = if (callConnected) CallStatus.ENDED else CallStatus.MISSED
            terminateCall(endStatus, endDir)
        },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        val isGroupCall = session.groupParticipants.size > 1
        val activeSpeakerIndex = ((elapsedSeconds / 3L) % session.groupParticipants.size.coerceAtLeast(1)).toInt()

        val callBackdropBrush = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0A1F1B),
                Color(0xFF0B141A),
                Color(0xFF071014),
            )
        )

        val showRemoteVideo = isVideoCall && !isGroupCall && remoteVideoAvailable

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (showRemoteVideo) Modifier else Modifier.background(callBackdropBrush))
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            // Keep remote video surface mounted on 1:1 video calls so onFirstFrameRendered() can fire;
            // an opaque gradient cover hides it until the first real video frame arrives.
            if (isVideoCall && !isGroupCall && rtcManager != null) {
                AndroidView(
                    factory = { ctx ->
                        SurfaceViewRenderer(ctx).also { rtcManager.initRemoteRenderer(it) }
                    },
                    onRelease = { renderer ->
                        rtcManager.releaseRemoteRenderer(renderer)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
                if (!remoteVideoAvailable) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(callBackdropBrush),
                    )
                }
            }

            // Subtle E2EE top badge
            Surface(
                color = Color.Black.copy(alpha = 0.34f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 14.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = "End-to-end encrypted",
                        color = Color.White.copy(alpha = 0.86f),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            if (isGroupCall) {
                // Responsive Group Call Grid with active-speaker highlight
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 56.dp, bottom = 112.dp, start = 16.dp, end = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = session.peerName,
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (callConnected) {
                            "%02d:%02d • ${session.groupParticipants.size} participants".format(elapsedSeconds / 60, elapsedSeconds % 60)
                        } else {
                            "$callStatusLabel • ${session.groupParticipants.size} participants"
                        },
                        color = if (callConnected) EmeraldPrimary else Color.White.copy(alpha = 0.78f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(18.dp))
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        itemsIndexed(session.groupParticipants, key = { _, p -> p.userId }) { idx, participant ->
                            val isSpeaking = callConnected && idx == activeSpeakerIndex
                            Surface(
                                color = Color(0xFF152229),
                                shape = RoundedCornerShape(18.dp),
                                border = BorderStroke(
                                    width = if (isSpeaking) 2.5.dp else 0.75.dp,
                                    color = if (isSpeaking) EmeraldPrimary else Color.White.copy(alpha = 0.1f),
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(168.dp),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(12.dp),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    UserAvatar(
                                        name = participant.displayName,
                                        photoUrl = participant.photoUrl,
                                        size = 72.dp,
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = participant.displayName,
                                        color = Color.White,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSpeaking) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (isSpeaking) {
                                        Text(
                                            text = "Speaking",
                                            color = EmeraldPrimary,
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (!isVideoCall || !remoteVideoAvailable) {
                // Center avatar & call status (audio call or connecting video call)
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(bottom = 72.dp, start = 24.dp, end = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (!callConnected && permissionsGranted && callError == null) {
                            Box(
                                modifier = Modifier
                                    .size(180.dp)
                                    .scale(ringScale * 1.05f)
                                    .clip(CircleShape)
                                    .background(EmeraldPrimary.copy(alpha = 0.08f)),
                            )
                            Box(
                                modifier = Modifier
                                    .size(148.dp)
                                    .scale(ringScale)
                                    .clip(CircleShape)
                                    .background(EmeraldPrimary.copy(alpha = 0.18f)),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(128.dp)
                                .clip(CircleShape)
                                .border(2.dp, EmeraldPrimary.copy(alpha = 0.55f), CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            UserAvatar(
                                name = session.peerName,
                                photoUrl = session.peerPhotoUrl,
                                size = 118.dp,
                            )
                        }
                    }
                    Spacer(Modifier.height(26.dp))
                    Text(
                        text = session.peerName,
                        color = Color.White,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        color = if (callConnected) EmeraldPrimary.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text(
                            text = if (callConnected) {
                                "%02d:%02d".format(elapsedSeconds / 60, elapsedSeconds % 60)
                            } else {
                                callStatusLabel
                            },
                            color = if (callConnected) EmeraldPrimary else Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        )
                    }
                }
            } else {
                // Compact top overlay during active video call
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 20.dp, top = 54.dp),
                ) {
                    Text(
                        text = session.peerName,
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "%02d:%02d".format(elapsedSeconds / 60, elapsedSeconds % 60),
                        color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            // Local PiP Video Preview (top-right)
            if (isVideoCall && videoEnabled && rtcManager != null && permissionsGranted && cameraWarning == null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .size(width = 104.dp, height = 148.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.5.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .background(Color(0xFF101D25)),
                ) {
                    AndroidView(
                        factory = { ctx ->
                            SurfaceViewRenderer(ctx).also { rtcManager.initLocalRenderer(it) }
                        },
                        onRelease = { renderer ->
                            rtcManager.releaseLocalRenderer(renderer)
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            // Non-blocking camera fallback chip when audio continues without camera
            cameraWarning?.let { warning ->
                Surface(
                    color = Color.Black.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 52.dp, start = 20.dp, end = 20.dp),
                ) {
                    Text(
                        text = warning,
                        color = Color.White.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            // Permission or WebRTC error card
            if (!permissionsGranted || callError != null) {
                Surface(
                    color = Color(0xFF1F2C34),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = callError ?: "Microphone permission is needed to place this call.",
                            color = Color.White,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (!permissionsGranted) {
                                Button(
                                    onClick = { permissionLauncher.launch(requiredPermissions) },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                ) {
                                    Text("Allow")
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    terminateCall(
                                        CallStatus.ENDED,
                                        if (session.isCaller) CallDirection.OUTGOING else CallDirection.MISSED,
                                    )
                                },
                            ) {
                                Text("Close", color = Color.White)
                            }
                        }
                    }
                }
            }

            // Bottom Floating Pill Control Dock (responsive across compact phones and tablets)
            Surface(
                color = Color(0xFF1A252C).copy(alpha = 0.92f),
                shape = RoundedCornerShape(36.dp),
                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.12f)),
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 18.dp, vertical = 22.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp, horizontal = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = if (speaker) EmeraldPrimary.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.08f),
                        shape = CircleShape,
                        modifier = Modifier.size(48.dp).pressScale().clip(CircleShape),
                    ) {
                        IconButton(onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            speaker = !speaker
                            rtcManager?.setSpeakerphone(speaker)
                        }) {
                            Icon(
                                imageVector = Icons.Filled.VolumeUp,
                                contentDescription = if (speaker) "Turn off speaker" else "Turn on speaker",
                                tint = if (speaker) EmeraldPrimary else Color.White,
                            )
                        }
                    }
                    Surface(
                        color = if (videoEnabled) EmeraldPrimary.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.08f),
                        shape = CircleShape,
                        modifier = Modifier.size(48.dp).pressScale().clip(CircleShape),
                    ) {
                        IconButton(onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            videoEnabled = !videoEnabled
                            rtcManager?.setVideoEnabled(videoEnabled)
                        }) {
                            Icon(
                                imageVector = if (videoEnabled) Icons.Filled.Videocam else Icons.Filled.VideocamOff,
                                contentDescription = "Toggle video",
                                tint = if (videoEnabled) EmeraldPrimary else Color.White,
                            )
                        }
                    }
                    if (isVideoCall && videoEnabled) {
                        Surface(
                            color = Color.White.copy(alpha = 0.08f),
                            shape = CircleShape,
                            modifier = Modifier.size(48.dp).pressScale().clip(CircleShape),
                        ) {
                            IconButton(onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                rtcManager?.switchCamera()
                            }) {
                                Icon(
                                    imageVector = Icons.Filled.Cameraswitch,
                                    contentDescription = "Switch camera",
                                    tint = Color.White,
                                )
                            }
                        }
                    }
                    Surface(
                        color = if (muted) EmeraldPrimary.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.08f),
                        shape = CircleShape,
                        modifier = Modifier.size(48.dp).pressScale().clip(CircleShape),
                    ) {
                        IconButton(onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            muted = !muted
                            rtcManager?.setMuted(muted)
                        }) {
                            Icon(
                                imageVector = if (muted) Icons.Filled.MicOff else Icons.Filled.Mic,
                                contentDescription = if (muted) "Unmute microphone" else "Mute microphone",
                                tint = if (muted) EmeraldPrimary else Color.White,
                            )
                        }
                    }
                    Surface(
                        color = MissedCallRed,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(54.dp)
                            .pressScale()
                            .clip(CircleShape)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                val endDir = when {
                                    callConnected && session.isCaller -> CallDirection.OUTGOING
                                    callConnected -> CallDirection.INCOMING
                                    session.isCaller -> CallDirection.OUTGOING
                                    else -> CallDirection.MISSED
                                }
                                val endStatus = if (callConnected || signalingConnected) CallStatus.ENDED else CallStatus.MISSED
                                terminateCall(endStatus, endDir)
                            }
                            .testTag("end_call_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.CallEnd, contentDescription = "End call", tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}
