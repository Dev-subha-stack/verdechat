package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallMissed
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.AddIcCall
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CallDirection
import com.example.data.CallLog
import com.example.data.CallType
import com.example.data.UiState
import com.example.data.UserPublic
import com.example.ui.components.TimestampFormatter
import com.example.ui.components.UserAvatar
import com.example.ui.components.pressScale
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalVerdeColors
import com.example.ui.theme.MissedCallRed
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
                    AnimatedContent(
                        targetState = searchOpen,
                        transitionSpec = {
                            (fadeIn(tween(180)) + slideInHorizontally { it / 6 }) togetherWith
                                (fadeOut(tween(120)) + slideOutHorizontally { -it / 6 })
                        },
                        label = "callsSearchTitleMorph",
                    ) { isSearching ->
                        if (isSearching) {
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
                contentColor = if (verde.isDark) Color(0xFF0B1014) else Color.White,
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
                        items(calls, key = { it.id }, contentType = { "call_log_row" }) { log ->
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
                                    .animateItem()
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
                                        val durText = formatCallDurationBrief(log.durationSeconds)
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
                                    IconButton(
                                        onClick = {
                                            onStartCall(
                                                ActiveCallSession(
                                                    peerUid = log.peerUid,
                                                    peerName = log.peerName,
                                                    peerPhotoUrl = resolvedPeerPhoto,
                                                    callType = callType,
                                                )
                                            )
                                        },
                                        modifier = Modifier.pressScale(),
                                    ) {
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
            color = if (verde.isDark) Color(0xFF1D2429) else Color(0xFFF0F2F5),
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

private fun formatCallDurationBrief(seconds: Long): String {
    if (seconds <= 0L) return ""
    val h = seconds / 3600L
    val m = (seconds % 3600L) / 60L
    val s = seconds % 60L
    return when {
        h > 0L -> " • ${h}h ${m}m"
        m > 0L -> " • ${m}m ${s}s"
        else -> " • ${s}s"
    }
}
