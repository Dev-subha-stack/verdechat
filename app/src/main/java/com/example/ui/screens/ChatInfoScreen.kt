package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GifBox
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.CallType
import com.example.data.ChatMessage
import com.example.data.ChatThread
import com.example.data.ChatType
import com.example.data.MediaHelper
import com.example.data.MessageType
import com.example.data.UserPublic
import com.example.ui.components.AnimatedGifImage
import com.example.ui.components.Base64Image
import com.example.ui.components.LocalOrBase64Image
import com.example.ui.components.TimestampFormatter
import com.example.ui.components.UserAvatar
import com.example.ui.components.extractAllUrls
import com.example.ui.components.extractDomain
import com.example.ui.components.pressScale
import com.example.ui.theme.AttachAudioColor
import com.example.ui.theme.AttachDocumentColor
import com.example.ui.theme.LocalVerdeColors
import kotlinx.coroutines.launch

private enum class SharedTab(val label: String) {
    MEDIA("Media"),
    LINKS("Links"),
    DOCS("Docs"),
    AUDIO("Audio"),
}

internal fun formatDisappearingDuration(seconds: Long): String = when {
    seconds <= 0L -> "Off"
    seconds == 86_400L -> "24 hours"
    seconds == 604_800L -> "7 days"
    seconds == 7_776_000L -> "90 days"
    seconds % 86_400L == 0L -> "${seconds / 86_400L} days"
    seconds % 3_600L == 0L -> "${seconds / 3_600L} hours"
    seconds % 60L == 0L -> "${seconds / 60L} minutes"
    else -> "$seconds seconds"
}

private fun formatAudioDuration(seconds: Long?): String {
    val safe = (seconds ?: 0L).coerceAtLeast(0L)
    val mins = safe / 60L
    val secs = safe % 60L
    return "$mins:${secs.toString().padStart(2, '0')}"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatInfoSheet(
    chat: ChatThread,
    currentUserId: String,
    messages: List<ChatMessage>,
    publicUsers: List<UserPublic>,
    selfPhotoUrl: String? = null,
    onDismiss: () -> Unit,
    onStartCall: (CallType) -> Unit,
    onToggleMute: () -> Unit,
    onToggleArchive: () -> Unit,
    onStartSearch: () -> Unit,
    onOpenTimerDialog: () -> Unit,
    onOpenThemeStudio: () -> Unit,
    onOpenStarredMessages: () -> Unit,
    onOpenMediaMessage: (ChatMessage) -> Unit,
    onUpdateGroupPermissions: (Boolean, Boolean, Boolean, Boolean) -> Unit = { _, _, _, _ -> },
    onUpdateGroupInfo: (title: String, description: String, avatarUrl: String?, avatarChanged: Boolean) -> Unit = { _, _, _, _ -> },
    onAddGroupMembers: (List<UserPublic>) -> Unit = {},
    onRemoveGroupMember: (targetUid: String, targetName: String) -> Unit = { _, _ -> },
    onToggleGroupAdmin: (targetUid: String, targetName: String, makeAdmin: Boolean) -> Unit = { _, _, _ -> },
    onExitGroup: () -> Unit = {},
    onDeleteGroup: () -> Unit = {},
    isChatLocked: Boolean = false,
    onToggleLockChat: () -> Unit = {},
    isPeerBlocked: Boolean = false,
    onToggleBlockPeer: () -> Unit = {},
) {
    val verde = LocalVerdeColors.current
    val chatType = ChatType.fromRaw(chat.chatType)
    val isGroup = chatType != ChatType.DIRECT
    val isSelf = chat.isSelfChat(currentUserId)
    val isAdmin = currentUserId in chat.adminUids
    val canEditGroupInfo = isGroup && (isAdmin || !chat.editSettingsAdminsOnly)
    val canAddMembers = isGroup && (isAdmin || !chat.addMembersAdminsOnly)
    val title = chat.resolveDisplayName(currentUserId)
    val peerUid = chat.memberUids.firstOrNull { it != currentUserId }
    val peerProfile = remember(peerUid, publicUsers) {
        peerUid?.let { uid -> publicUsers.firstOrNull { it.userId == uid } }
    }
    val isMuted = currentUserId in chat.mutedBy
    val isArchived = currentUserId in chat.archivedBy

    val headerLabel = when {
        isSelf -> "Chat info"
        chatType == ChatType.COMMUNITY -> "Community info"
        isGroup -> "Group info"
        else -> "Contact info"
    }

    val subtitle = when {
        isSelf -> "Message yourself"
        isGroup -> "${chat.memberUids.size} members"
        peerProfile?.online == true -> "online"
        else -> "VerdeChat contact"
    }

    val activeMessages = remember(messages) {
        messages.filter { !it.deletedForEveryone }
    }
    val mediaItems = remember(activeMessages) {
        activeMessages.filter {
            val type = MessageType.fromRaw(it.messageType)
            type == MessageType.IMAGE || type == MessageType.VIDEO || type == MessageType.GIF
        }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }
    val linkItems = remember(activeMessages) {
        activeMessages
            .filter { MessageType.fromRaw(it.messageType) == MessageType.TEXT && it.text.contains("http", ignoreCase = true) }
            .flatMap { msg ->
                extractAllUrls(msg.text).map { url -> msg to url }
            }
            .sortedByDescending { (msg, _) -> msg.createdAt?.toDate()?.time ?: 0L }
    }
    val docItems = remember(activeMessages) {
        activeMessages.filter { MessageType.fromRaw(it.messageType) == MessageType.DOCUMENT }
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }
    val audioItems = remember(activeMessages) {
        activeMessages.filter { MessageType.fromRaw(it.messageType) == MessageType.AUDIO }
            .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
    }
    val starredCount = remember(activeMessages, currentUserId) {
        activeMessages.count { currentUserId in it.starredBy }
    }
    val haptic = LocalHapticFeedback.current
    val uriHandler = LocalUriHandler.current

    val mediaRows = remember(mediaItems) { mediaItems.chunked(3) }

    val members = remember(chat.memberUids, chat.memberNames, chat.adminUids, publicUsers, currentUserId, selfPhotoUrl) {
        chat.memberUids.distinct().map { uid ->
            val profile = publicUsers.firstOrNull { it.userId == uid }
            val resolvedName = profile?.displayName?.takeIf { it.isNotBlank() }
                ?: chat.memberNames[uid]?.takeIf { it.isNotBlank() }
                ?: if (uid == currentUserId) "You" else "Member"
            MemberRowModel(
                uid = uid,
                name = resolvedName,
                about = profile?.about.orEmpty(),
                photoUrl = if (uid == currentUserId) profile?.photoUrl ?: selfPhotoUrl else profile?.photoUrl,
                isOnline = profile?.online == true,
                isAdmin = uid in chat.adminUids,
                isSelf = uid == currentUserId,
            )
        }.sortedWith(
            compareByDescending<MemberRowModel> { it.isAdmin }
                .thenByDescending { it.isSelf }
                .thenBy { it.name.lowercase() }
        )
    }

    var selectedTab by remember { mutableStateOf(SharedTab.MEDIA) }
    var showEditGroupDialog by remember { mutableStateOf(false) }
    var showAddMembersDialog by remember { mutableStateOf(false) }
    var selectedMemberTarget by remember { mutableStateOf<MemberRowModel?>(null) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentWindowInsets = WindowInsets.statusBars.union(WindowInsets.navigationBars),
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = verde.topBarContainer,
                        titleContentColor = verde.topBarContent,
                        navigationIconContentColor = verde.topBarContent,
                        actionIconContentColor = verde.topBarContent,
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("chat_info_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Close info",
                            )
                        }
                    },
                    title = {
                        Text(
                            text = headerLabel,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    actions = {
                        if (canEditGroupInfo) {
                            IconButton(
                                onClick = { showEditGroupDialog = true },
                                modifier = Modifier.testTag("chat_info_edit_group_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Edit group info",
                                    tint = verde.topBarContent,
                                )
                            }
                        }
                    },
                )
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.TopCenter,
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp),
                    contentPadding = PaddingValues(bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Hero Section
                    item(key = "hero") {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable(enabled = canEditGroupInfo) { showEditGroupDialog = true }
                                        .testTag("chat_info_hero_avatar"),
                                ) {
                                    UserAvatar(
                                        name = title,
                                        photoUrl = chat.resolveAvatarUrl(currentUserId, publicUsers, selfPhotoUrl),
                                        isGroup = isGroup,
                                        isOnline = !isGroup && !isSelf && peerProfile?.online == true,
                                        size = 96.dp,
                                    )
                                    if (canEditGroupInfo) {
                                        Surface(
                                            color = verde.accent,
                                            shape = CircleShape,
                                            shadowElevation = 2.dp,
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .size(30.dp)
                                                .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.CameraAlt,
                                                    contentDescription = "Edit group icon",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = verde.textPrimary,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = verde.textSecondary,
                                    textAlign = TextAlign.Center,
                                )
                                if (!chat.description.isNullOrBlank()) {
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = chat.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = verde.textSecondary,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                                Spacer(Modifier.height(18.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                                ) {
                                    if (!isSelf) {
                                        InfoQuickAction(
                                            icon = Icons.Filled.Call,
                                            label = "Audio",
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("chat_info_audio_call"),
                                            onClick = {
                                                onDismiss()
                                                onStartCall(CallType.VOICE)
                                            },
                                        )
                                        InfoQuickAction(
                                            icon = Icons.Filled.Videocam,
                                            label = "Video",
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("chat_info_video_call"),
                                            onClick = {
                                                onDismiss()
                                                onStartCall(CallType.VIDEO)
                                            },
                                        )
                                    }
                                    InfoQuickAction(
                                        icon = if (isMuted) Icons.Filled.NotificationsOff else Icons.Filled.NotificationsActive,
                                        label = if (isMuted) "Unmute" else "Mute",
                                        active = isMuted,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("chat_info_mute_button"),
                                        onClick = onToggleMute,
                                    )
                                    InfoQuickAction(
                                        icon = Icons.Filled.Search,
                                        label = "Search",
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("chat_info_search_button"),
                                        onClick = {
                                            onDismiss()
                                            onStartSearch()
                                        },
                                    )
                                }
                            }
                        }
                    }

                    // Peer bio for direct chats
                    if (!isGroup && !isSelf && !peerProfile?.about.isNullOrBlank()) {
                        item(key = "peer_about") {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
                                    Text(
                                        text = "About",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = verde.accent,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = peerProfile.about,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = verde.textPrimary,
                                    )
                                }
                            }
                        }
                    }

                    // Shared Media, Docs & Audio section
                    item(key = "shared_header") {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(top = 14.dp, bottom = 12.dp)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Shared content",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = verde.textPrimary,
                                    )
                                    Text(
                                        text = "${mediaItems.size + linkItems.size + docItems.size + audioItems.size} items",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = verde.textSecondary,
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    SharedTab.entries.forEach { tab ->
                                        val count = when (tab) {
                                            SharedTab.MEDIA -> mediaItems.size
                                            SharedTab.LINKS -> linkItems.size
                                            SharedTab.DOCS -> docItems.size
                                            SharedTab.AUDIO -> audioItems.size
                                        }
                                        val selected = selectedTab == tab
                                        Surface(
                                            shape = RoundedCornerShape(20.dp),
                                            color = if (selected) verde.chipSelectedBg else verde.chipUnselectedBg,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(20.dp))
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    selectedTab = tab
                                                }
                                                .testTag("chat_info_tab_${tab.name.lowercase()}"),
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = if (count > 0) "${tab.label} $count" else tab.label,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                    color = if (selected) verde.chipSelectedText else verde.textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    when (selectedTab) {
                        SharedTab.MEDIA -> {
                            if (mediaRows.isEmpty()) {
                                item(key = "empty_media") {
                                    EmptySharedCard(
                                        title = "No photos, videos, or GIFs yet",
                                        subtitle = "Shared photos, videos, and GIFs from this chat will appear here.",
                                    )
                                }
                            } else {
                                items(mediaRows, key = { row -> "media_row_${row.first().id}" }) { row ->
                                    Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 3.dp),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            for (i in 0 until 3) {
                                                val msg = row.getOrNull(i)
                                                if (msg != null) {
                                                    val msgType = MessageType.fromRaw(msg.messageType)
                                                    val isVideo = msgType == MessageType.VIDEO
                                                    val isGif = msgType == MessageType.GIF
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .aspectRatio(1f)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .background(verde.chipUnselectedBg)
                                                            .clickable {
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                onDismiss()
                                                                onOpenMediaMessage(msg)
                                                            }
                                                            .testTag("chat_info_media_${msg.id}"),
                                                    ) {
                                                        when {
                                                            isGif -> {
                                                                AnimatedGifImage(
                                                                    source = msg.mediaData,
                                                                    contentDescription = "Shared GIF",
                                                                    contentScale = ContentScale.Crop,
                                                                    modifier = Modifier.fillMaxSize(),
                                                                )
                                                                Box(
                                                                    modifier = Modifier
                                                                        .align(Alignment.BottomStart)
                                                                        .padding(5.dp)
                                                                        .clip(RoundedCornerShape(6.dp))
                                                                        .background(Color.Black.copy(alpha = 0.56f))
                                                                        .padding(3.dp),
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Filled.GifBox,
                                                                        contentDescription = "GIF",
                                                                        tint = Color.White,
                                                                        modifier = Modifier.size(16.dp),
                                                                    )
                                                                }
                                                            }
                                                            !isVideo -> {
                                                                LocalOrBase64Image(
                                                                    message = msg,
                                                                    contentDescription = msg.text.ifBlank { "Shared photo" },
                                                                    contentScale = ContentScale.Crop,
                                                                    maxDimPx = 400,
                                                                    modifier = Modifier.fillMaxSize(),
                                                                )
                                                            }
                                                            else -> {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .fillMaxSize()
                                                                        .background(Color(0xFF1F2C33)),
                                                                    contentAlignment = Alignment.Center,
                                                                ) {
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .size(38.dp)
                                                                            .clip(CircleShape)
                                                                            .background(Color.Black.copy(alpha = 0.55f)),
                                                                        contentAlignment = Alignment.Center,
                                                                    ) {
                                                                        Icon(
                                                                            imageVector = Icons.Filled.PlayArrow,
                                                                            contentDescription = "Play video",
                                                                            tint = Color.White,
                                                                            modifier = Modifier.size(22.dp),
                                                                        )
                                                                    }
                                                                    Text(
                                                                        text = formatAudioDuration(msg.mediaDurationSec),
                                                                        color = Color.White,
                                                                        fontSize = 11.sp,
                                                                        fontWeight = FontWeight.Medium,
                                                                        modifier = Modifier
                                                                            .align(Alignment.BottomStart)
                                                                            .padding(6.dp)
                                                                            .clip(RoundedCornerShape(4.dp))
                                                                            .background(Color.Black.copy(alpha = 0.55f))
                                                                            .padding(horizontal = 5.dp, vertical = 2.dp),
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                } else {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        SharedTab.LINKS -> {
                            if (linkItems.isEmpty()) {
                                item(key = "empty_links") {
                                    EmptySharedCard(
                                        title = "No links shared yet",
                                        subtitle = "Web links sent in this chat will appear here for quick access.",
                                    )
                                }
                            } else {
                                items(linkItems, key = { (msg, url) -> "link_${msg.id}_${url.hashCode()}" }) { (msg, url) ->
                                    val domain = remember(url) { extractDomain(url) }
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                runCatching { uriHandler.openUri(url) }
                                            }
                                            .testTag("chat_info_link_${msg.id}"),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 20.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(verde.accent.copy(alpha = 0.14f)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Link,
                                                    contentDescription = "Shared link",
                                                    tint = verde.accent,
                                                    modifier = Modifier.size(22.dp),
                                                )
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = domain,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = verde.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = url,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = verde.accent,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = "${msg.senderName} • ${TimestampFormatter.formatChatListTime(msg.createdAt)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = verde.textSecondary,
                                                )
                                            }
                                        }
                                    }
                                    HorizontalDivider(color = verde.divider, thickness = 0.5.dp, modifier = Modifier.padding(start = 76.dp))
                                }
                            }
                        }

                        SharedTab.DOCS -> {
                            if (docItems.isEmpty()) {
                                item(key = "empty_docs") {
                                    EmptySharedCard(
                                        title = "No documents yet",
                                        subtitle = "Files and documents shared in this chat will appear here.",
                                    )
                                }
                            } else {
                                items(docItems, key = { "doc_${it.id}" }) { doc ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onDismiss()
                                                onOpenMediaMessage(doc)
                                            }
                                            .testTag("chat_info_doc_${doc.id}"),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 20.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(AttachDocumentColor.copy(alpha = 0.16f)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Description,
                                                    contentDescription = "Document",
                                                    tint = AttachDocumentColor,
                                                    modifier = Modifier.size(22.dp),
                                                )
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = doc.text.ifBlank { "Document" },
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = verde.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = "${doc.senderName} • ${TimestampFormatter.formatChatListTime(doc.createdAt)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = verde.textSecondary,
                                                )
                                            }
                                        }
                                    }
                                    HorizontalDivider(color = verde.divider, thickness = 0.5.dp, modifier = Modifier.padding(start = 76.dp))
                                }
                            }
                        }

                        SharedTab.AUDIO -> {
                            if (audioItems.isEmpty()) {
                                item(key = "empty_audio") {
                                    EmptySharedCard(
                                        title = "No voice notes yet",
                                        subtitle = "Voice messages and audio clips shared in this chat will appear here.",
                                    )
                                }
                            } else {
                                items(audioItems, key = { "audio_${it.id}" }) { audio ->
                                    val bars = remember(audio.waveform) {
                                        val src = audio.waveform.orEmpty()
                                        if (src.isEmpty()) listOf(30L, 55L, 42L, 78L, 64L, 48L, 70L, 38L, 62L, 44L)
                                        else src.take(16)
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                onDismiss()
                                                onOpenMediaMessage(audio)
                                            }
                                            .testTag("chat_info_audio_${audio.id}"),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 20.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(CircleShape)
                                                    .background(AttachAudioColor.copy(alpha = 0.16f)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Mic,
                                                    contentDescription = "Voice note",
                                                    tint = AttachAudioColor,
                                                    modifier = Modifier.size(22.dp),
                                                )
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                    modifier = Modifier.height(22.dp),
                                                ) {
                                                    bars.forEach { level ->
                                                        Box(
                                                            modifier = Modifier
                                                                .width(3.dp)
                                                                .height(((level.coerceIn(15L, 100L) / 100f) * 20f).dp)
                                                                .clip(RoundedCornerShape(2.dp))
                                                                .background(verde.accent.copy(alpha = 0.72f)),
                                                        )
                                                    }
                                                }
                                                Spacer(Modifier.height(2.dp))
                                                Text(
                                                    text = "${audio.senderName} • ${formatAudioDuration(audio.mediaDurationSec)} • ${TimestampFormatter.formatChatListTime(audio.createdAt)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = verde.textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Filled.PlayArrow,
                                                contentDescription = "Play voice note",
                                                tint = verde.accent,
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = verde.divider, thickness = 0.5.dp, modifier = Modifier.padding(start = 76.dp))
                                }
                            }
                        }
                    }

                    // Chat Settings Card
                    item(key = "settings") {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                InfoSettingsRow(
                                    icon = Icons.Filled.Star,
                                    title = "Starred messages",
                                    subtitle = if (starredCount == 0) "None in this chat" else "$starredCount saved",
                                    showChevron = true,
                                    modifier = Modifier.testTag("chat_info_starred_row"),
                                    onClick = {
                                        onDismiss()
                                        onOpenStarredMessages()
                                    },
                                )
                                HorizontalDivider(color = verde.divider, thickness = 0.5.dp, modifier = Modifier.padding(start = 60.dp))
                                InfoSettingsRow(
                                    icon = Icons.Filled.Timer,
                                    title = "Disappearing messages",
                                    subtitle = formatDisappearingDuration(chat.disappearingSeconds),
                                    showChevron = true,
                                    modifier = Modifier.testTag("chat_info_timer_row"),
                                    onClick = onOpenTimerDialog,
                                )
                                HorizontalDivider(color = verde.divider, thickness = 0.5.dp, modifier = Modifier.padding(start = 60.dp))
                                InfoSettingsRow(
                                    icon = Icons.Filled.Palette,
                                    title = "Chat theme & wallpaper",
                                    subtitle = "Customize colors and background",
                                    showChevron = true,
                                    modifier = Modifier.testTag("chat_info_theme_row"),
                                    onClick = onOpenThemeStudio,
                                )
                                HorizontalDivider(color = verde.divider, thickness = 0.5.dp, modifier = Modifier.padding(start = 60.dp))
                                InfoSettingsRow(
                                    icon = if (isChatLocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
                                    title = if (isChatLocked) "Unlock chat" else "Chat lock",
                                    subtitle = if (isChatLocked) {
                                        "Locked • Protected by PIN or biometrics"
                                    } else {
                                        "Lock and hide this chat on this device"
                                    },
                                    showChevron = true,
                                    modifier = Modifier.testTag("chat_info_lock_chat_row"),
                                    onClick = onToggleLockChat,
                                )
                                HorizontalDivider(color = verde.divider, thickness = 0.5.dp, modifier = Modifier.padding(start = 60.dp))
                                InfoSettingsRow(
                                    icon = Icons.Filled.Lock,
                                    title = "Encryption",
                                    subtitle = "Messages in this chat are protected in transit and scoped to members.",
                                    showChevron = false,
                                    onClick = {},
                                )
                            }
                        }
                    }

                    // Group Permissions Card (for Groups & Communities)
                    if (isGroup) {
                        item(key = "group_permissions") {
                            val isAdmin = currentUserId in chat.adminUids
                            var editSettingsOnly by remember(chat.id, chat.editSettingsAdminsOnly) {
                                mutableStateOf(chat.editSettingsAdminsOnly)
                            }
                            var sendMessagesOnly by remember(chat.id, chat.sendMessagesAdminsOnly) {
                                mutableStateOf(chat.sendMessagesAdminsOnly)
                            }
                            var addMembersOnly by remember(chat.id, chat.addMembersAdminsOnly) {
                                mutableStateOf(chat.addMembersAdminsOnly)
                            }
                            var approveNew by remember(chat.id, chat.approveNewMembers) {
                                mutableStateOf(chat.approveNewMembers)
                            }

                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                                    Text(
                                        text = if (isAdmin) "Group permissions" else "Group permissions (Admins only)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = verde.accent,
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                                    )
                                    GroupPermissionToggleRow(
                                        icon = Icons.Filled.Edit,
                                        title = "Edit group settings",
                                        subtitle = if (editSettingsOnly) "Only admins" else "All participants",
                                        checked = editSettingsOnly,
                                        enabled = isAdmin,
                                        onCheckedChange = {
                                            editSettingsOnly = it
                                            onUpdateGroupPermissions(it, sendMessagesOnly, addMembersOnly, approveNew)
                                        },
                                        modifier = Modifier.testTag("perm_edit_settings"),
                                    )
                                    HorizontalDivider(color = verde.divider, thickness = 0.5.dp, modifier = Modifier.padding(start = 60.dp))
                                    GroupPermissionToggleRow(
                                        icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                        title = "Send messages",
                                        subtitle = if (sendMessagesOnly) "Only admins" else "All participants",
                                        checked = sendMessagesOnly,
                                        enabled = isAdmin,
                                        onCheckedChange = {
                                            sendMessagesOnly = it
                                            onUpdateGroupPermissions(editSettingsOnly, it, addMembersOnly, approveNew)
                                        },
                                        modifier = Modifier.testTag("perm_send_messages"),
                                    )
                                    HorizontalDivider(color = verde.divider, thickness = 0.5.dp, modifier = Modifier.padding(start = 60.dp))
                                    GroupPermissionToggleRow(
                                        icon = Icons.Filled.PersonAdd,
                                        title = "Add other participants",
                                        subtitle = if (addMembersOnly) "Only admins" else "All participants",
                                        checked = addMembersOnly,
                                        enabled = isAdmin,
                                        onCheckedChange = {
                                            addMembersOnly = it
                                            onUpdateGroupPermissions(editSettingsOnly, sendMessagesOnly, it, approveNew)
                                        },
                                        modifier = Modifier.testTag("perm_add_members"),
                                    )
                                    HorizontalDivider(color = verde.divider, thickness = 0.5.dp, modifier = Modifier.padding(start = 60.dp))
                                    GroupPermissionToggleRow(
                                        icon = Icons.Filled.HowToReg,
                                        title = "Approve new participants",
                                        subtitle = if (approveNew) "On — admins must approve requests" else "Off",
                                        checked = approveNew,
                                        enabled = isAdmin,
                                        onCheckedChange = {
                                            approveNew = it
                                            onUpdateGroupPermissions(editSettingsOnly, sendMessagesOnly, addMembersOnly, it)
                                        },
                                        modifier = Modifier.testTag("perm_approve_new"),
                                    )
                                }
                            }
                        }
                    }

                    // Members section (for groups/communities, or show members card for transparency)
                    if (isGroup || members.isNotEmpty()) {
                        item(key = "members_card") {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                                    Text(
                                        text = if (isGroup) "${members.size} members" else "Participants",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = verde.accent,
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                                    )
                                    if (canAddMembers) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { showAddMembersDialog = true }
                                                .padding(horizontal = 20.dp, vertical = 10.dp)
                                                .testTag("chat_info_add_members_row"),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Surface(
                                                color = verde.accent,
                                                shape = CircleShape,
                                                modifier = Modifier.size(42.dp),
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Filled.PersonAdd,
                                                        contentDescription = "Add participants",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(20.dp),
                                                    )
                                                }
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Add participants",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = verde.textPrimary,
                                                )
                                                Text(
                                                    text = if (chat.addMembersAdminsOnly) "Admin access" else "Open to all members",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = verde.textSecondary,
                                                )
                                            }
                                        }
                                        HorizontalDivider(
                                            color = verde.divider,
                                            thickness = 0.5.dp,
                                            modifier = Modifier.padding(start = 74.dp),
                                        )
                                    }
                                    members.forEachIndexed { idx, member ->
                                        val memberClickable = isGroup && isAdmin && !member.isSelf
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable(enabled = memberClickable) {
                                                    selectedMemberTarget = member
                                                }
                                                .padding(horizontal = 20.dp, vertical = 10.dp)
                                                .testTag("chat_info_member_${member.uid}"),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            UserAvatar(
                                                name = member.name,
                                                photoUrl = member.photoUrl,
                                                isOnline = member.isOnline && !member.isSelf,
                                                size = 42.dp,
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (member.isSelf) "${member.name} (You)" else member.name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = verde.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = when {
                                                        memberClickable -> member.about.ifBlank { "Tap to manage role or remove" }
                                                        else -> member.about
                                                    },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = verde.textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            if (member.isAdmin) {
                                                Surface(
                                                    color = verde.chipSelectedBg,
                                                    shape = RoundedCornerShape(6.dp),
                                                ) {
                                                    Text(
                                                        text = "Admin",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = verde.chipSelectedText,
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                    )
                                                }
                                            }
                                        }
                                        if (idx < members.lastIndex) {
                                            HorizontalDivider(
                                                color = verde.divider,
                                                thickness = 0.5.dp,
                                                modifier = Modifier.padding(start = 74.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Archive / Unarchive action row
                    item(key = "archive_action") {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onToggleArchive() }
                                .testTag("chat_info_archive_button"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                                    .padding(horizontal = 20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (isArchived) Icons.Filled.Unarchive else Icons.Filled.Archive,
                                    contentDescription = if (isArchived) "Unarchive chat" else "Archive chat",
                                    tint = verde.accent,
                                )
                                Spacer(Modifier.width(16.dp))
                                Text(
                                    text = if (isArchived) "Unarchive chat" else "Archive chat",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = verde.textPrimary,
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }

                    // Block / Unblock action row (direct chats with another user)
                    if (!isGroup && !isSelf && peerUid != null) {
                        item(key = "block_action") {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleBlockPeer() }
                                    .testTag("chat_info_block_button"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(56.dp)
                                        .padding(horizontal = 20.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Block,
                                        contentDescription = if (isPeerBlocked) "Unblock $title" else "Block $title",
                                        tint = if (isPeerBlocked) verde.accent else MaterialTheme.colorScheme.error,
                                    )
                                    Spacer(Modifier.width(16.dp))
                                    Text(
                                        text = if (isPeerBlocked) "Unblock $title" else "Block $title",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = if (isPeerBlocked) verde.accent else MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }

                    // Group Danger Zone (Exit / Delete)
                    if (isGroup) {
                        item(key = "group_danger_zone") {
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(56.dp)
                                            .clickable { showExitConfirm = true }
                                            .padding(horizontal = 20.dp)
                                            .testTag("chat_info_exit_group_button"),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                            contentDescription = "Exit group",
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                        Spacer(Modifier.width(16.dp))
                                        Text(
                                            text = "Exit group",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.error,
                                            fontWeight = FontWeight.Medium,
                                        )
                                    }
                                    if (isAdmin) {
                                        HorizontalDivider(
                                            color = verde.divider,
                                            thickness = 0.5.dp,
                                            modifier = Modifier.padding(start = 60.dp),
                                        )
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(56.dp)
                                                .clickable { showDeleteConfirm = true }
                                                .padding(horizontal = 20.dp)
                                                .testTag("chat_info_delete_group_button"),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.DeleteForever,
                                                contentDescription = "Delete group",
                                                tint = MaterialTheme.colorScheme.error,
                                            )
                                            Spacer(Modifier.width(16.dp))
                                            Text(
                                                text = "Delete group",
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = MaterialTheme.colorScheme.error,
                                                fontWeight = FontWeight.Medium,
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
    }

    if (showEditGroupDialog) {
        EditGroupInfoDialog(
            initialTitle = chat.title,
            initialDescription = chat.description.orEmpty(),
            initialAvatarUrl = chat.avatarUrl,
            onDismiss = { showEditGroupDialog = false },
            onSave = { nextTitle, nextDesc, nextAvatar, avatarChanged ->
                showEditGroupDialog = false
                onUpdateGroupInfo(nextTitle, nextDesc, nextAvatar, avatarChanged)
            },
        )
    }

    if (showAddMembersDialog) {
        val availableUsers = remember(publicUsers, chat.memberUids, currentUserId) {
            publicUsers.filter { it.userId != currentUserId && it.userId !in chat.memberUids }
        }
        AddGroupMembersDialog(
            availableUsers = availableUsers,
            onDismiss = { showAddMembersDialog = false },
            onAdd = { selected ->
                showAddMembersDialog = false
                onAddGroupMembers(selected)
            },
        )
    }

    selectedMemberTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { selectedMemberTarget = null },
            title = { Text(target.name, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (target.isAdmin) "Group admin" else "Group participant",
                        style = MaterialTheme.typography.bodySmall,
                        color = verde.textSecondary,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = verde.chipUnselectedBg,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                selectedMemberTarget = null
                                onToggleGroupAdmin(target.uid, target.name, !target.isAdmin)
                            }
                            .testTag("member_action_toggle_admin"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AdminPanelSettings,
                                contentDescription = null,
                                tint = verde.accent,
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = if (target.isAdmin) "Dismiss as admin" else "Make group admin",
                                style = MaterialTheme.typography.bodyLarge,
                                color = verde.textPrimary,
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                selectedMemberTarget = null
                                onRemoveGroupMember(target.uid, target.name)
                            }
                            .testTag("member_action_remove"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PersonRemove,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Remove ${target.name}",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedMemberTarget = null }) {
                    Text("Close")
                }
            },
        )
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("Exit \"${chat.title}\"?") },
            text = {
                Text(
                    if (chat.memberUids.size <= 1) {
                        "You are the last member in this group. Exiting will remove the group."
                    } else if (isAdmin && chat.adminUids.size <= 1) {
                        "You are the only admin. Another member will automatically become admin when you exit."
                    } else {
                        "You will no longer receive messages from this group."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExitConfirm = false
                        onDismiss()
                        onExitGroup()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_exit_group_button"),
                ) { Text("Exit") }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirm = false }) { Text("Cancel") }
            },
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete \"${chat.title}\"?") },
            text = {
                Text("This will permanently delete the group for everyone. This action cannot be undone.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDismiss()
                        onDeleteGroup()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_group_button"),
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            },
        )
    }
}

private data class MemberRowModel(
    val uid: String,
    val name: String,
    val about: String,
    val photoUrl: String?,
    val isOnline: Boolean,
    val isAdmin: Boolean,
    val isSelf: Boolean,
)

@Composable
private fun InfoQuickAction(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    val verde = LocalVerdeColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (active) verde.chipSelectedBg else verde.chipUnselectedBg,
        modifier = modifier
            .height(64.dp)
            .pressScale()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) verde.chipSelectedText else verde.accent,
                modifier = Modifier.size(22.dp),
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) verde.chipSelectedText else verde.textPrimary,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun InfoSettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    showChevron: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val verde = LocalVerdeColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = showChevron, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = verde.textSecondary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = verde.textPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = verde.textSecondary,
            )
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = verde.textSecondary,
            )
        }
    }
}

@Composable
private fun EmptySharedCard(
    title: String,
    subtitle: String,
) {
    val verde = LocalVerdeColors.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = verde.textPrimary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = verde.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun GroupPermissionToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val verde = LocalVerdeColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = verde.textSecondary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(18.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = verde.textPrimary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (checked) verde.accent else verde.textSecondary,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = verde.brandGreen,
            ),
        )
    }
}

@Composable
private fun EditGroupInfoDialog(
    initialTitle: String,
    initialDescription: String,
    initialAvatarUrl: String?,
    onDismiss: () -> Unit,
    onSave: (title: String, description: String, avatarUrl: String?, avatarChanged: Boolean) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val verde = LocalVerdeColors.current

    var title by remember(initialTitle) { mutableStateOf(initialTitle) }
    var description by remember(initialDescription) { mutableStateOf(initialDescription) }
    var avatarUrl by remember(initialAvatarUrl) { mutableStateOf(initialAvatarUrl) }
    var avatarChanged by remember { mutableStateOf(false) }
    var iconError by remember { mutableStateOf<String?>(null) }

    val iconPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val encoded = MediaHelper.encodeAvatarToDataUrl(context, uri)
                if (encoded != null) {
                    avatarUrl = encoded
                    avatarChanged = true
                    iconError = null
                } else {
                    iconError = "Could not load selected image"
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit group info", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            iconPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        .testTag("edit_group_icon_picker"),
                ) {
                    UserAvatar(
                        name = title.ifBlank { "Group" },
                        photoUrl = avatarUrl,
                        isGroup = true,
                        size = 84.dp,
                    )
                    Surface(
                        color = verde.accent,
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(28.dp)
                            .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = "Change group icon",
                                tint = Color.White,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                }
                if (!avatarUrl.isNullOrBlank()) {
                    TextButton(
                        onClick = {
                            avatarUrl = null
                            avatarChanged = true
                        },
                    ) {
                        Text("Remove icon", color = MaterialTheme.colorScheme.error)
                    }
                }
                iconError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall)
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 100) title = it },
                    label = { Text("Group name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_group_name_input"),
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 300) description = it },
                    label = { Text("Group description") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_group_description_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title.trim(), description.trim(), avatarUrl, avatarChanged) },
                enabled = title.trim().isNotEmpty(),
                modifier = Modifier.testTag("edit_group_save_button"),
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun AddGroupMembersDialog(
    availableUsers: List<UserPublic>,
    onDismiss: () -> Unit,
    onAdd: (List<UserPublic>) -> Unit,
) {
    val verde = LocalVerdeColors.current
    var query by remember { mutableStateOf("") }
    var selectedUids by remember { mutableStateOf(emptySet<String>()) }
    val filtered = remember(availableUsers, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) availableUsers
        else availableUsers.filter {
            it.displayName.lowercase().contains(q) || it.about.lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (selectedUids.isEmpty()) "Add participants" else "Add (${selectedUids.size})",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search contacts") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_members_search_input"),
                )
                if (filtered.isEmpty()) {
                    Text(
                        text = if (availableUsers.isEmpty()) {
                            "All discoverable contacts are already in this group."
                        } else {
                            "No contacts match \"$query\"."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = verde.textSecondary,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                    ) {
                        items(filtered, key = { it.userId }) { user ->
                            val isSelected = user.userId in selectedUids
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        selectedUids = if (isSelected) selectedUids - user.userId else selectedUids + user.userId
                                    }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                UserAvatar(
                                    name = user.displayName,
                                    photoUrl = user.photoUrl,
                                    isOnline = user.online,
                                    size = 40.dp,
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = user.displayName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = verde.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (user.about.isNotBlank()) {
                                        Text(
                                            text = user.about,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = verde.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = {
                                        selectedUids = if (isSelected) selectedUids - user.userId else selectedUids + user.userId
                                    },
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val chosen = availableUsers.filter { it.userId in selectedUids }
                    onAdd(chosen)
                },
                enabled = selectedUids.isNotEmpty(),
                modifier = Modifier.testTag("add_members_confirm_button"),
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
