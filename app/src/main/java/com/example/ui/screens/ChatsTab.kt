package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ChatThread
import com.example.data.ChatType
import com.example.data.MessageType
import com.example.data.UiState
import com.example.data.UserPublic
import com.example.ui.components.MessageStatusTicks
import com.example.ui.components.TimestampFormatter
import com.example.ui.components.UserAvatar
import com.example.ui.components.pressScale
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalVerdeColors
import com.example.ui.theme.UnreadBadgeGreen

enum class ChatFilter(val label: String) {
    ALL("All"),
    UNREAD("Unread"),
    FAVORITES("Favorites"),
    GROUPS("Groups"),
    ARCHIVED("Archived"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ChatsTab(
    currentUserId: String,
    selfPhotoUrl: String? = null,
    chatsState: UiState<List<ChatThread>>,
    publicUsersState: UiState<List<UserPublic>>,
    selectedChatId: String?,
    onOpenChat: (String) -> Unit,
    onOpenDirectChat: (UserPublic) -> Unit,
    onCreateGroup: (String, String, List<UserPublic>) -> Unit,
    onToggleChatFlag: (ChatThread, String) -> Unit,
    onOpenStarredMessages: () -> Unit,
    onOpenSettings: () -> Unit,
    onQuickCameraClick: () -> Unit,
    isChatUnread: (ChatThread) -> Boolean = { it.isUnreadFor(currentUserId) },
) {
    val verde = LocalVerdeColors.current
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(ChatFilter.ALL) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showNewChatSheet by remember { mutableStateOf(false) }
    var showNewGroupDialog by remember { mutableStateOf(false) }
    var contextChat by remember { mutableStateOf<ChatThread?>(null) }

    val allChats = (chatsState as? UiState.Success)?.data ?: emptyList()
    val publicUsers = (publicUsersState as? UiState.Success)?.data ?: emptyList()
    val archivedCount = allChats.count { currentUserId in it.archivedBy }

    val filteredChats = remember(allChats, activeFilter, searchQuery, currentUserId, isChatUnread) {
        allChats.filter { chat ->
            val isArchived = currentUserId in chat.archivedBy
            val matchesFilter = when (activeFilter) {
                ChatFilter.ALL -> !isArchived
                ChatFilter.UNREAD -> !isArchived && isChatUnread(chat)
                ChatFilter.FAVORITES -> !isArchived && (currentUserId in chat.favoritedBy)
                ChatFilter.GROUPS -> !isArchived && ChatType.fromRaw(chat.chatType) != ChatType.DIRECT
                ChatFilter.ARCHIVED -> isArchived
            }
            val q = searchQuery.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                chat.resolveDisplayName(currentUserId).lowercase().contains(q) ||
                chat.lastMessageText.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = verde.topBarContainer,
                ),
                title = {
                    if (searchOpen) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text(stringResource(id = R.string.search_chats_hint)) },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_chats_input"),
                        )
                    } else {
                        Text(
                            text = stringResource(id = R.string.app_name),
                            color = if (verde.isDark) Color.White else EmeraldPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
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
                            onClick = onQuickCameraClick,
                            modifier = Modifier.testTag("camera_shortcut_button"),
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = "Camera")
                        }
                        IconButton(
                            onClick = { searchOpen = true },
                            modifier = Modifier.testTag("search_chats_button"),
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = "Search chats")
                        }
                        Box {
                            IconButton(
                                onClick = { showOverflowMenu = true },
                                modifier = Modifier.testTag("chats_overflow_button"),
                            ) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "More options")
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("New group") },
                                    leadingIcon = { Icon(Icons.Filled.GroupAdd, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        showNewGroupDialog = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Starred messages") },
                                    leadingIcon = { Icon(Icons.Filled.Star, contentDescription = null) },
                                    onClick = {
                                        showOverflowMenu = false
                                        onOpenStarredMessages()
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
                onClick = { showNewChatSheet = true },
                containerColor = EmeraldPrimary,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .pressScale()
                    .testTag("new_chat_fab"),
            ) {
                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "New chat")
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // WhatsApp Filter Chips Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ChatFilter.entries.forEach { filter ->
                    if (filter == ChatFilter.ARCHIVED && archivedCount == 0) return@forEach
                    val selected = activeFilter == filter
                    Surface(
                        color = if (selected) verde.chipSelectedBg else verde.chipUnselectedBg,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .pressScale(0.96f)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { activeFilter = filter }
                            .testTag("filter_chip_${filter.name.lowercase()}"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = if (filter == ChatFilter.ARCHIVED) "${filter.label} ($archivedCount)" else filter.label,
                                color = if (selected) verde.chipSelectedText else verde.textSecondary,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            when (chatsState) {
                is UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = EmeraldPrimary)
                    }
                }
                is UiState.Error -> {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = chatsState.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                is UiState.Success -> {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        if (activeFilter == ChatFilter.ALL && archivedCount > 0) {
                            item(key = "archived_banner") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { activeFilter = ChatFilter.ARCHIVED }
                                        .padding(horizontal = 20.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Archive,
                                        contentDescription = "Archived",
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(Modifier.width(20.dp))
                                    Text(
                                        text = "Archived",
                                        fontWeight = FontWeight.SemiBold,
                                        color = verde.textPrimary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = archivedCount.toString(),
                                        color = EmeraldPrimary,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                                HorizontalDivider(color = verde.divider, thickness = 0.5.dp)
                            }
                        }

                        if (filteredChats.isEmpty()) {
                            item(key = "empty_chats") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(36.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Chat,
                                        contentDescription = null,
                                        tint = EmeraldPrimary.copy(alpha = 0.6f),
                                        modifier = Modifier.size(56.dp),
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        text = if (searchQuery.isNotBlank()) "No matching chats" else "Start a conversation",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = verde.textPrimary,
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "Tap the green message button below to start a chat or create a group.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = verde.textSecondary,
                                    )
                                }
                            }
                        }

                        items(filteredChats, key = { it.id }) { chat ->
                            val isSelected = selectedChatId == chat.id
                            val isPinned = currentUserId in chat.pinnedBy
                            val isMuted = currentUserId in chat.mutedBy
                            val isUnread = isChatUnread(chat)
                            val isGroup = ChatType.fromRaw(chat.chatType) != ChatType.DIRECT
                            val displayName = chat.resolveDisplayName(currentUserId)
                            val peerUid = chat.memberUids.firstOrNull { it != currentUserId }
                            val peerOnline = peerUid != null && publicUsers.any { it.userId == peerUid && it.online }
                            val someoneTyping = chat.typingUids.any { it != currentUserId }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (isSelected) EmeraldPrimary.copy(alpha = 0.1f)
                                        else Color.Transparent
                                    )
                                    .combinedClickable(
                                        onClick = { onOpenChat(chat.id) },
                                        onLongClick = { contextChat = chat },
                                    )
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                                    .testTag("chat_item_${chat.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                UserAvatar(
                                    name = displayName,
                                    photoUrl = chat.resolveAvatarUrl(currentUserId, publicUsers, selfPhotoUrl),
                                    isGroup = isGroup,
                                    isOnline = peerOnline,
                                    size = 52.dp,
                                )

                                Spacer(Modifier.width(14.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = if (isUnread) FontWeight.Bold else FontWeight.Medium,
                                            color = verde.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = TimestampFormatter.formatChatListTime(chat.updatedAt ?: chat.createdAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (isUnread) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (isUnread) UnreadBadgeGreen else verde.textSecondary,
                                        )
                                    }

                                    Spacer(Modifier.height(4.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (someoneTyping) {
                                            Text(
                                                text = "typing...",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = EmeraldPrimary,
                                                fontWeight = FontWeight.Medium,
                                                modifier = Modifier.weight(1f),
                                            )
                                        } else {
                                            if (chat.lastMessageSenderId == currentUserId &&
                                                MessageType.fromRaw(chat.lastMessageType) != MessageType.SYSTEM
                                            ) {
                                                MessageStatusTicks(
                                                    isSentByMe = true,
                                                    isReadByPeer = true,
                                                    modifier = Modifier.padding(end = 4.dp),
                                                )
                                            }
                                            val previewIcon = when (MessageType.fromRaw(chat.lastMessageType)) {
                                                MessageType.IMAGE -> Icons.Filled.Image
                                                MessageType.AUDIO -> Icons.Filled.Mic
                                                MessageType.POLL -> Icons.Filled.Poll
                                                MessageType.LOCATION -> Icons.Filled.LocationOn
                                                else -> null
                                            }
                                            if (previewIcon != null) {
                                                Icon(
                                                    imageVector = previewIcon,
                                                    contentDescription = null,
                                                    tint = verde.textSecondary,
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .padding(end = 4.dp),
                                                )
                                            }
                                            val prefix = if (isGroup && chat.lastMessageSenderName.isNotBlank() &&
                                                MessageType.fromRaw(chat.lastMessageType) != MessageType.SYSTEM
                                            ) {
                                                val sName = if (chat.lastMessageSenderId == currentUserId) "You" else chat.lastMessageSenderName
                                                "$sName: "
                                            } else ""
                                            Text(
                                                text = "$prefix${chat.lastMessageText}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = verde.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                        }

                                        if (isMuted) {
                                            Spacer(Modifier.width(6.dp))
                                            Icon(
                                                imageVector = Icons.Filled.NotificationsOff,
                                                contentDescription = "Muted",
                                                tint = verde.textSecondary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                        if (isPinned) {
                                            Spacer(Modifier.width(6.dp))
                                            Icon(
                                                imageVector = Icons.Filled.PushPin,
                                                contentDescription = "Pinned",
                                                tint = verde.textSecondary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                        AnimatedVisibility(
                                            visible = isUnread,
                                            enter = scaleIn() + fadeIn(),
                                            exit = scaleOut() + fadeOut(),
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Spacer(Modifier.width(6.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(UnreadBadgeGreen)
                                                        .testTag("unread_dot_${chat.id}"),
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
    }

    // Long-press chat action bottom sheet
    contextChat?.let { chat ->
        val isPinned = currentUserId in chat.pinnedBy
        val isMuted = currentUserId in chat.mutedBy
        val isArchived = currentUserId in chat.archivedBy
        val isFavorite = currentUserId in chat.favoritedBy
        ModalBottomSheet(onDismissRequest = { contextChat = null }) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                Text(
                    text = chat.resolveDisplayName(currentUserId),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                )
                HorizontalDivider()
                ListItem(
                    headlineContent = { Text(if (isPinned) "Unpin chat" else "Pin chat") },
                    leadingContent = { Icon(Icons.Filled.PushPin, contentDescription = null) },
                    modifier = Modifier.clickable {
                        onToggleChatFlag(chat, "pinnedBy")
                        contextChat = null
                    },
                )
                ListItem(
                    headlineContent = { Text(if (isMuted) "Unmute notifications" else "Mute notifications") },
                    leadingContent = { Icon(Icons.Filled.NotificationsOff, contentDescription = null) },
                    modifier = Modifier.clickable {
                        onToggleChatFlag(chat, "mutedBy")
                        contextChat = null
                    },
                )
                ListItem(
                    headlineContent = { Text(if (isFavorite) "Remove from Favorites" else "Add to Favorites") },
                    leadingContent = {
                        Icon(
                            if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = null,
                        )
                    },
                    modifier = Modifier.clickable {
                        onToggleChatFlag(chat, "favoritedBy")
                        contextChat = null
                    },
                )
                ListItem(
                    headlineContent = { Text(if (isArchived) "Unarchive chat" else "Archive chat") },
                    leadingContent = {
                        Icon(
                            if (isArchived) Icons.Filled.Unarchive else Icons.Filled.Archive,
                            contentDescription = null,
                        )
                    },
                    modifier = Modifier.clickable {
                        onToggleChatFlag(chat, "archivedBy")
                        contextChat = null
                    },
                )
            }
        }
    }

    // New Chat / Select Contact sheet
    if (showNewChatSheet) {
        ModalBottomSheet(onDismissRequest = { showNewChatSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
            ) {
                Text(
                    text = "Select contact",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
                ListItem(
                    headlineContent = { Text("New group", fontWeight = FontWeight.SemiBold) },
                    leadingContent = {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(EmeraldPrimary),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Filled.GroupAdd, contentDescription = null, tint = Color.White)
                        }
                    },
                    modifier = Modifier.clickable {
                        showNewChatSheet = false
                        showNewGroupDialog = true
                    },
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text(
                    text = "Contacts on VerdeChat",
                    style = MaterialTheme.typography.labelMedium,
                    color = verde.textSecondary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp),
                )
                LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                    items(publicUsers, key = { it.userId }) { user ->
                        val isMe = user.userId == currentUserId
                        ListItem(
                            headlineContent = {
                                Text(
                                    text = if (isMe) "${user.displayName} (You)" else user.displayName,
                                    fontWeight = FontWeight.Medium,
                                )
                            },
                            supportingContent = {
                                Text(
                                    text = if (isMe) "Message yourself" else user.about,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            leadingContent = {
                                UserAvatar(
                                    name = user.displayName,
                                    photoUrl = user.photoUrl,
                                    isOnline = user.online,
                                    size = 44.dp,
                                )
                            },
                            modifier = Modifier.clickable {
                                showNewChatSheet = false
                                onOpenDirectChat(user)
                            },
                        )
                    }
                }
            }
        }
    }

    if (showNewGroupDialog) {
        NewGroupDialog(
            availableUsers = publicUsers.filter { it.userId != currentUserId },
            onDismiss = { showNewGroupDialog = false },
            onCreate = { title, desc, selected ->
                showNewGroupDialog = false
                onCreateGroup(title, desc, selected)
            },
        )
    }
}

@Composable
private fun NewGroupDialog(
    availableUsers: List<UserPublic>,
    onDismiss: () -> Unit,
    onCreate: (String, String, List<UserPublic>) -> Unit,
) {
    var groupName by remember { mutableStateOf("") }
    var groupDesc by remember { mutableStateOf("") }
    val selectedIds = remember { mutableStateListOf<String>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New group") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = groupName,
                    onValueChange = { groupName = it },
                    label = { Text("Group subject") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("group_name_input"),
                )
                OutlinedTextField(
                    value = groupDesc,
                    onValueChange = { groupDesc = it },
                    label = { Text("Description (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (availableUsers.isNotEmpty()) {
                    Text(
                        text = "Add participants",
                        style = MaterialTheme.typography.labelMedium,
                    )
                    LazyColumn(modifier = Modifier.heightIn(max = 180.dp)) {
                        items(availableUsers, key = { it.userId }) { user ->
                            val checked = user.userId in selectedIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (checked) selectedIds.remove(user.userId)
                                        else selectedIds.add(user.userId)
                                    }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        if (it) selectedIds.add(user.userId)
                                        else selectedIds.remove(user.userId)
                                    },
                                )
                                UserAvatar(name = user.displayName, photoUrl = user.photoUrl, size = 34.dp)
                                Spacer(Modifier.width(10.dp))
                                Text(user.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Create a group now — invite others when they sign in to VerdeChat.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LocalVerdeColors.current.textSecondary,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val peers = availableUsers.filter { it.userId in selectedIds }
                    onCreate(groupName, groupDesc, peers)
                },
                enabled = groupName.trim().isNotEmpty(),
                modifier = Modifier.testTag("create_group_confirm"),
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
