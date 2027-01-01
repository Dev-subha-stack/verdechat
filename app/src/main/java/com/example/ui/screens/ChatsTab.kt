package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MarkChatUnread
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Videocam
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
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.Group
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.CustomChatList
import com.example.data.MediaHelper
import kotlinx.coroutines.launch
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.example.data.ChatThread
import com.example.data.ChatType
import com.example.data.MessageSearchHit
import com.example.data.MessageType
import com.example.data.PreferencesManager
import com.example.data.UiState
import com.example.data.UserPublic
import com.example.ui.components.Base64Image
import com.example.ui.components.MessageStatusTicks
import com.example.ui.components.TimestampFormatter
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerdeAiRing
import com.example.ui.components.pressScale
import com.example.ui.theme.AppLayoutStyle
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalAppLayoutStyle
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
    onCreateGroupDetailed: ((
        title: String,
        description: String,
        peers: List<UserPublic>,
        avatarUrl: String?,
        editSettingsAdminsOnly: Boolean,
        sendMessagesAdminsOnly: Boolean,
        addMembersAdminsOnly: Boolean,
        approveNewMembers: Boolean,
    ) -> Unit)? = null,
    onToggleChatFlag: (ChatThread, String) -> Unit,
    onOpenStarredMessages: () -> Unit,
    onOpenSettings: () -> Unit,
    onQuickCameraClick: () -> Unit,
    isChatUnread: (ChatThread) -> Boolean = { it.isUnreadFor(currentUserId) },
    customLists: List<CustomChatList> = emptyList(),
    onSaveChatList: (listId: String?, name: String, chatIds: List<String>) -> Unit = { _, _, _ -> },
    onDeleteChatList: (listId: String, name: String) -> Unit = { _, _ -> },
    lockedChatIds: Set<String> = emptySet(),
    hideLockedChats: Boolean = false,
    lockedChatsSecretCodeHash: String? = null,
    onOpenArchivedChats: () -> Unit = {},
    onOpenMessageRequests: () -> Unit = {},
    onOpenLockedChats: () -> Unit = {},
    onOpenLockedChatsViaSecretCode: () -> Unit = onOpenLockedChats,
    onToggleLockChat: (ChatThread, Boolean) -> Unit = { _, _ -> },
    onOpenCommunities: () -> Unit = {},
    messageSearchHits: List<MessageSearchHit> = emptyList(),
    onSearchQueryChanged: (String) -> Unit = {},
    onOpenChatAtMessage: (chatId: String, messageId: String) -> Unit = { cid, _ -> onOpenChat(cid) },
    onOpenVerdeAi: (initialPrompt: String?) -> Unit = {},
) {
    val verde = LocalVerdeColors.current
    val haptic = LocalHapticFeedback.current
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(ChatFilter.ALL) }
    var activeCustomListId by remember { mutableStateOf<String?>(null) }
    var showManageListDialog by remember { mutableStateOf(false) }
    var editingList by remember { mutableStateOf<CustomChatList?>(null) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showNewChatSheet by remember { mutableStateOf(false) }
    var showNewGroupDialog by remember { mutableStateOf(false) }
    var contextChat by remember { mutableStateOf<ChatThread?>(null) }

    LaunchedEffect(searchQuery) {
        onSearchQueryChanged(searchQuery)
    }

    val allChats = (chatsState as? UiState.Success)?.data ?: emptyList()
    val publicUsers = (publicUsersState as? UiState.Success)?.data ?: emptyList()
    val incomingRequests = remember(allChats, currentUserId) {
        allChats.filter { it.isPendingIncomingFor(currentUserId) && it.requestIntroSent }
            .sortedByDescending { it.updatedAt ?: it.createdAt }
    }
    val nonRequestChats = remember(allChats, currentUserId) {
        allChats.filter { chat ->
            !chat.isPendingIncomingFor(currentUserId) &&
                !(chat.isDeclinedRequest() && chat.requestedBy != currentUserId)
        }
    }
    val lockedChats = remember(nonRequestChats, lockedChatIds) {
        nonRequestChats.filter { it.id in lockedChatIds }
    }
    val unlockedChats = remember(nonRequestChats, lockedChatIds) {
        nonRequestChats.filter { it.id !in lockedChatIds }
    }
    val secretCodeMatches = remember(searchQuery, lockedChatsSecretCodeHash) {
        searchQuery.isNotBlank() &&
            !lockedChatsSecretCodeHash.isNullOrBlank() &&
            PreferencesManager.verifySecretCode(searchQuery, lockedChatsSecretCodeHash)
    }
    val activeCustomList = remember(customLists, activeCustomListId) {
        activeCustomListId?.let { id -> customLists.firstOrNull { it.id == id } }
    }
    val archivedCount = unlockedChats.count { currentUserId in it.archivedBy }

    val filteredChats = remember(unlockedChats, activeFilter, activeCustomList, searchQuery, currentUserId, isChatUnread) {
        unlockedChats.filter { chat ->
            val isArchived = currentUserId in chat.archivedBy
            val matchesFilter = if (activeCustomList != null) {
                !isArchived && chat.id in activeCustomList.chatIds
            } else {
                when (activeFilter) {
                    ChatFilter.ALL -> !isArchived
                    ChatFilter.UNREAD -> !isArchived && isChatUnread(chat)
                    ChatFilter.FAVORITES -> !isArchived && (currentUserId in chat.favoritedBy)
                    ChatFilter.GROUPS -> !isArchived && ChatType.fromRaw(chat.chatType) != ChatType.DIRECT
                    ChatFilter.ARCHIVED -> isArchived
                }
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
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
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
                        text = stringResource(id = R.string.app_name),
                        color = if (verde.isDark) verde.topBarContent else verde.accent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        letterSpacing = (-0.4).sp,
                    )
                },
                actions = {
                    IconButton(
                        onClick = onQuickCameraClick,
                        modifier = Modifier.testTag("camera_shortcut_button"),
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = "Camera")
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
                                text = { Text("New community") },
                                leadingIcon = { Icon(Icons.Filled.Group, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    onOpenCommunities()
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
                },
            )
        },
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenVerdeAi(null)
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (verde.isDark) Color(0xFF20272B) else Color.White,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .size(46.dp)
                        .pressScale()
                        .testTag("verde_ai_fab"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        VerdeAiRing(size = 25.dp, strokeWidth = 3.2.dp)
                    }
                }
                FloatingActionButton(
                    onClick = { showNewChatSheet = true },
                    containerColor = verde.brandGreen,
                    contentColor = if (verde.isDark) Color(0xFF0B1014) else Color.White,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .pressScale()
                        .testTag("new_chat_fab"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = "New chat")
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Always-visible WhatsApp-style pill search bar directly below header
            Surface(
                color = if (verde.isDark) Color(0xFF20272B) else Color(0xFFF0F2F5),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .heightIn(min = 48.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 16.dp, end = if (searchQuery.isNotEmpty()) 4.dp else 16.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = verde.textSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 12.dp),
                    ) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(id = R.string.search_chats_hint),
                                color = verde.textSecondary,
                                fontSize = 15.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = TextStyle(color = verde.textPrimary, fontSize = 15.5.sp),
                            cursorBrush = SolidColor(verde.accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("search_chats_input"),
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear search",
                                tint = verde.textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenVerdeAi(null)
                            },
                            modifier = Modifier.testTag("search_bar_verde_ai_button"),
                        ) {
                            VerdeAiRing(size = 22.dp, strokeWidth = 2.6.dp)
                        }
                    }
                }
            }

            // Sleek WhatsApp Filter Chips Row (34dp visual pill inside 48dp min touch target)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ChatFilter.entries.forEach { filter ->
                    if (filter == ChatFilter.ARCHIVED && archivedCount == 0) return@forEach
                    val selected = activeCustomList == null && activeFilter == filter
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .pressScale(0.95f)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                activeCustomListId = null
                                activeFilter = filter
                            }
                            .padding(vertical = 7.dp)
                            .testTag("filter_chip_${filter.name.lowercase()}"),
                    ) {
                        Surface(
                            color = if (selected) verde.chipSelectedBg else verde.chipUnselectedBg,
                            shape = RoundedCornerShape(18.dp),
                            border = if (!selected && verde.isDark) {
                                androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2B3439))
                            } else null,
                            modifier = Modifier.height(34.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp),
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
                customLists.forEach { list ->
                    val selected = activeCustomList?.id == list.id
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .pressScale(0.95f)
                            .clip(RoundedCornerShape(18.dp))
                            .combinedClickable(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    activeCustomListId = list.id
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    editingList = list
                                    showManageListDialog = true
                                },
                            )
                            .padding(vertical = 7.dp)
                            .testTag("custom_list_chip_${list.id}"),
                    ) {
                        Surface(
                            color = if (selected) verde.chipSelectedBg else verde.chipUnselectedBg,
                            shape = RoundedCornerShape(18.dp),
                            border = if (!selected && verde.isDark) {
                                androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2B3439))
                            } else null,
                            modifier = Modifier.height(34.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 14.dp),
                            ) {
                                Text(
                                    text = list.name,
                                    color = if (selected) verde.chipSelectedText else verde.textSecondary,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .pressScale(0.93f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            editingList = null
                            showManageListDialog = true
                        }
                        .padding(vertical = 7.dp)
                        .testTag("add_custom_list_chip"),
                ) {
                    Surface(
                        color = verde.chipUnselectedBg,
                        shape = RoundedCornerShape(18.dp),
                        border = if (verde.isDark) {
                            androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF2B3439))
                        } else null,
                        modifier = Modifier.height(34.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Create custom chat list",
                                tint = verde.textSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }

            when (chatsState) {
                is UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = verde.accent)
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
                        // Secret code match row (reveals hidden Locked chats just like WhatsApp!)
                        if (secretCodeMatches) {
                            item(key = "secret_code_locked_chats_reveal") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 58.dp)
                                        .background(verde.accent.copy(alpha = 0.09f))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            searchQuery = ""
                                            onOpenLockedChatsViaSecretCode()
                                        }
                                        .padding(horizontal = 20.dp, vertical = 12.dp)
                                        .testTag("secret_code_locked_chats_row"),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LockOpen,
                                        contentDescription = "Open locked chats",
                                        tint = verde.accent,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(Modifier.width(18.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Locked chats",
                                            fontWeight = FontWeight.SemiBold,
                                            color = verde.textPrimary,
                                        )
                                        Text(
                                            text = "Secret code matched • Tap to open",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = verde.accent,
                                        )
                                    }
                                    Surface(
                                        color = verde.accent.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Text(
                                            text = lockedChats.size.toString(),
                                            color = verde.accent,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                                HorizontalDivider(color = verde.divider, thickness = 0.5.dp)
                            }
                        }

                        if (searchQuery.trim().length >= 2) {
                            item(key = "ask_verde_ai_search_row") {
                                val prompt = searchQuery.trim()
                                Column {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 56.dp)
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                searchQuery = ""
                                                onOpenVerdeAi(prompt)
                                            }
                                            .padding(horizontal = 18.dp, vertical = 10.dp)
                                            .testTag("ask_verde_ai_search_row"),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        VerdeAiRing(size = 28.dp, strokeWidth = 3.2.dp)
                                        Spacer(Modifier.width(14.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Ask VerdeAI",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = verde.accent,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            Text(
                                                text = prompt,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = verde.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = verde.divider, thickness = 0.5.dp)
                                }
                            }
                        }

                        // Message requests folder row (visible when incoming pending requests exist)
                        if (activeFilter == ChatFilter.ALL &&
                            searchQuery.isBlank() &&
                            incomingRequests.isNotEmpty()
                        ) {
                            item(key = "message_requests_folder_header") {
                                AnimatedVisibility(
                                    visible = true,
                                    enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)),
                                    exit = fadeOut(spring(stiffness = Spring.StiffnessMediumLow)),
                                ) {
                                    Column {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 54.dp)
                                                .pressScale(0.985f)
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onOpenMessageRequests()
                                                }
                                                .padding(horizontal = 20.dp, vertical = 12.dp)
                                                .testTag("message_requests_folder_row"),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.MarkChatUnread,
                                                contentDescription = "Message requests",
                                                tint = verde.accent,
                                                modifier = Modifier.size(22.dp),
                                            )
                                            Spacer(Modifier.width(20.dp))
                                            Text(
                                                text = "Message requests",
                                                fontWeight = FontWeight.SemiBold,
                                                color = verde.textPrimary,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Surface(
                                                color = verde.accent.copy(alpha = 0.14f),
                                                shape = RoundedCornerShape(12.dp),
                                            ) {
                                                Text(
                                                    text = incomingRequests.size.toString(),
                                                    color = verde.accent,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                )
                                            }
                                        }
                                        HorizontalDivider(color = verde.divider, thickness = 0.5.dp)
                                    }
                                }
                            }
                        }

                        // Locked chats navigation row (completely hidden when hideLockedChats is ON)
                        if (activeFilter == ChatFilter.ALL &&
                            searchQuery.isBlank() &&
                            !hideLockedChats &&
                            lockedChats.isNotEmpty()
                        ) {
                            item(key = "locked_chats_folder_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 54.dp)
                                        .pressScale(0.985f)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onOpenLockedChats()
                                        }
                                        .padding(horizontal = 20.dp, vertical = 12.dp)
                                        .testTag("locked_chats_folder_row"),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = "Locked chats",
                                        tint = verde.accent,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(Modifier.width(20.dp))
                                    Text(
                                        text = "Locked chats",
                                        fontWeight = FontWeight.SemiBold,
                                        color = verde.textPrimary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Surface(
                                        color = verde.accent.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Text(
                                            text = lockedChats.size.toString(),
                                            color = verde.accent,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                                HorizontalDivider(color = verde.divider, thickness = 0.5.dp)
                            }
                        }

                        // Archived navigation row (opens dedicated Archived screen just like WhatsApp!)
                        if (activeFilter == ChatFilter.ALL && searchQuery.isBlank() && archivedCount > 0) {
                            item(key = "archived_folder_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .pressScale(0.985f)
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onOpenArchivedChats()
                                        }
                                        .padding(horizontal = 20.dp, vertical = 12.dp)
                                        .testTag("archived_folder_toggle"),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Archive,
                                        contentDescription = "Archived chats",
                                        tint = verde.accent,
                                        modifier = Modifier.size(22.dp),
                                    )
                                    Spacer(Modifier.width(20.dp))
                                    Text(
                                        text = "Archived",
                                        fontWeight = FontWeight.SemiBold,
                                        color = verde.textPrimary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Surface(
                                        color = verde.accent.copy(alpha = 0.14f),
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Text(
                                            text = archivedCount.toString(),
                                            color = verde.accent,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                                HorizontalDivider(color = verde.divider, thickness = 0.5.dp)
                            }
                        }

                        if (filteredChats.isEmpty() && messageSearchHits.isEmpty() && !secretCodeMatches) {
                            item(key = "empty_chats") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(36.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Icon(
                                        imageVector = if (activeFilter == ChatFilter.ARCHIVED) Icons.Filled.Archive else Icons.AutoMirrored.Filled.Chat,
                                        contentDescription = null,
                                        tint = verde.accent.copy(alpha = 0.6f),
                                        modifier = Modifier.size(56.dp),
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Text(
                                        text = when {
                                            searchQuery.isNotBlank() -> "No matching chats or messages"
                                            activeFilter == ChatFilter.ARCHIVED -> "No archived chats"
                                            else -> "Start a conversation"
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = verde.textPrimary,
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = if (activeFilter == ChatFilter.ARCHIVED) {
                                            "Swipe left on any chat to archive it cleanly out of your inbox."
                                        } else {
                                            "Tap the message button below to start a chat or create a group."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = verde.textSecondary,
                                    )
                                }
                            }
                        }

                        if (searchQuery.trim().isNotEmpty() && filteredChats.isNotEmpty()) {
                            item(key = "search_chats_header") {
                                Text(
                                    text = "Chats",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = verde.accent,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                                )
                            }
                        }

                        items(filteredChats, key = { it.id }, contentType = { "chat_row" }) { chat ->
                            val isArchived = currentUserId in chat.archivedBy
                            Box(modifier = Modifier.animateItem()) {
                                androidx.compose.runtime.key(chat.id, isArchived) {
                                    SwipeableChatItem(
                                        chat = chat,
                                        currentUserId = currentUserId,
                                        selfPhotoUrl = selfPhotoUrl,
                                        publicUsers = publicUsers,
                                        isSelected = selectedChatId == chat.id,
                                        isArchived = isArchived,
                                        isUnread = isChatUnread(chat),
                                        onOpenChat = { onOpenChat(chat.id) },
                                        onLongClick = { contextChat = chat },
                                        onSwipeToggleArchive = { onToggleChatFlag(chat, "archivedBy") },
                                    )
                                }
                            }
                        }

                        // Global Message Search Hits
                        if (searchQuery.trim().length >= 2 && messageSearchHits.isNotEmpty()) {
                            item(key = "search_messages_header") {
                                Column {
                                    if (filteredChats.isNotEmpty()) {
                                        HorizontalDivider(color = verde.divider, thickness = 0.5.dp)
                                    }
                                    Text(
                                        text = "Messages (${messageSearchHits.size})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = verde.accent,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                                    )
                                }
                            }
                            items(messageSearchHits, key = { "hit_${it.chatId}_${it.message.id}" }, contentType = { "search_hit_row" }) { hit ->
                                val rawText = hit.message.text.ifBlank {
                                    hit.message.pollQuestion ?: hit.message.locationName ?: hit.message.messageType
                                }
                                val queryLower = searchQuery.trim().lowercase()
                                val annotated = remember(rawText, queryLower, verde.accent) {
                                    buildAnnotatedString {
                                        val matchIdx = rawText.lowercase().indexOf(queryLower)
                                        if (matchIdx >= 0 && queryLower.isNotEmpty()) {
                                            append(rawText.substring(0, matchIdx))
                                            withStyle(
                                                SpanStyle(
                                                    color = verde.accent,
                                                    fontWeight = FontWeight.Bold,
                                                )
                                            ) {
                                                append(rawText.substring(matchIdx, matchIdx + queryLower.length))
                                            }
                                            append(rawText.substring(matchIdx + queryLower.length))
                                        } else {
                                            append(rawText)
                                        }
                                    }
                                }
                                ListItem(
                                    headlineContent = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = hit.chatTitle,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                            Text(
                                                text = TimestampFormatter.formatChatListTime(hit.message.createdAt),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = verde.textSecondary,
                                            )
                                        }
                                    },
                                    supportingContent = {
                                        Text(
                                            text = annotated,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            color = verde.textSecondary,
                                        )
                                    },
                                    leadingContent = {
                                        Icon(
                                            imageVector = Icons.Filled.Search,
                                            contentDescription = null,
                                            tint = verde.textSecondary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    },
                                    modifier = Modifier
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onOpenChatAtMessage(hit.chatId, hit.message.id)
                                        }
                                        .testTag("search_hit_${hit.message.id}"),
                                )
                                HorizontalDivider(color = verde.divider, thickness = 0.5.dp)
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
                val isChatLocked = chat.id in lockedChatIds
                ListItem(
                    headlineContent = { Text(if (isChatLocked) "Unlock chat" else "Lock chat") },
                    supportingContent = {
                        Text(
                            if (isChatLocked) "Move back to main chat list"
                            else "Hide behind PIN or biometrics",
                            style = MaterialTheme.typography.labelSmall,
                            color = verde.textSecondary,
                        )
                    },
                    leadingContent = {
                        Icon(
                            if (isChatLocked) Icons.Filled.LockOpen else Icons.Filled.Lock,
                            contentDescription = null,
                            tint = verde.accent,
                        )
                    },
                    modifier = Modifier
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onToggleLockChat(chat, !isChatLocked)
                            contextChat = null
                        }
                        .testTag("context_toggle_lock_chat"),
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
                                .background(verde.accent),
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
            onCreate = { title, desc, selected, avatarUrl, editOnly, sendOnly, addOnly, approveNew ->
                showNewGroupDialog = false
                if (onCreateGroupDetailed != null) {
                    onCreateGroupDetailed(title, desc, selected, avatarUrl, editOnly, sendOnly, addOnly, approveNew)
                } else {
                    onCreateGroup(title, desc, selected)
                }
            },
        )
    }

    if (showManageListDialog) {
        ManageChatListDialog(
            existing = editingList,
            chats = allChats,
            currentUserId = currentUserId,
            onDismiss = {
                showManageListDialog = false
                editingList = null
            },
            onSave = { listId, name, chatIds ->
                onSaveChatList(listId, name, chatIds)
                showManageListDialog = false
                editingList = null
            },
            onDelete = { list ->
                if (activeCustomListId == list.id) {
                    activeCustomListId = null
                    activeFilter = ChatFilter.ALL
                }
                onDeleteChatList(list.id, list.name)
                showManageListDialog = false
                editingList = null
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
internal fun SwipeableChatItem(
    chat: ChatThread,
    currentUserId: String,
    selfPhotoUrl: String?,
    publicUsers: List<UserPublic>,
    isSelected: Boolean,
    isArchived: Boolean,
    isUnread: Boolean,
    onOpenChat: () -> Unit,
    onLongClick: () -> Unit,
    onSwipeToggleArchive: () -> Unit,
) {
    val verde = LocalVerdeColors.current
    val isPinned = currentUserId in chat.pinnedBy
    val isMuted = currentUserId in chat.mutedBy
    val isGroup = ChatType.fromRaw(chat.chatType) != ChatType.DIRECT
    val displayName = chat.resolveDisplayName(currentUserId)
    val peerUid = chat.memberUids.firstOrNull { it != currentUserId }
    val isPendingOutgoing = chat.isPendingOutgoingFor(currentUserId)
    val isDeclined = chat.isDeclinedRequest()
    val peerOnline = !isPendingOutgoing &&
        !isDeclined &&
        peerUid != null &&
        publicUsers.any { it.userId == peerUid && it.online }
    val someoneTyping = !isPendingOutgoing && !isDeclined && chat.typingUids.any { it != currentUserId }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onSwipeToggleArchive()
                true
            } else {
                false
            }
        },
        positionalThreshold = { totalDistance -> totalDistance * 0.28f },
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            val bgColor by animateColorAsState(
                targetValue = if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart) {
                    if (isArchived) Color(0xFF0284C7) else verde.accent
                } else {
                    verde.accent.copy(alpha = 0.25f)
                },
                label = "swipeArchiveBg",
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(bgColor)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (isArchived) "Unarchive" else "Archive",
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Icon(
                        imageVector = if (isArchived) Icons.Filled.Unarchive else Icons.Filled.Archive,
                        contentDescription = if (isArchived) "Unarchive chat" else "Archive chat",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        },
    ) {
    val layoutStyle = LocalAppLayoutStyle.current
    val isModernCard = layoutStyle == AppLayoutStyle.MODERN_CARD
    val isCompactPro = layoutStyle == AppLayoutStyle.COMPACT_PRO
    val cardShape = RoundedCornerShape(16.dp)
    val rowBg = if (isSelected) {
        verde.accent.copy(alpha = 0.1f)
    } else if (isModernCard) {
        if (verde.isDark) verde.incomingBubble else MaterialTheme.colorScheme.surface
    } else {
        MaterialTheme.colorScheme.background
    }

    val rowContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = onOpenChat,
                    onLongClick = onLongClick,
                )
                .padding(
                    horizontal = if (isModernCard) 12.dp else 16.dp,
                    vertical = when {
                        isCompactPro -> 7.dp
                        isModernCard -> 10.dp
                        else -> 12.dp
                    },
                )
                .testTag("chat_item_${chat.id}"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            UserAvatar(
                name = displayName,
                photoUrl = chat.resolveAvatarUrl(currentUserId, publicUsers, selfPhotoUrl),
                isGroup = isGroup,
                isOnline = peerOnline,
                size = if (isCompactPro) 44.dp else 52.dp,
            )

            Spacer(Modifier.width(if (isCompactPro) 11.dp else 14.dp))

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
                        color = if (isUnread) {
                            if (verde.isDark) UnreadBadgeGreen else verde.accent
                        } else {
                            verde.textSecondary
                        },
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
                            color = verde.accent,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f),
                        )
                    } else {
                        if (chat.lastMessageSenderId == currentUserId &&
                            !isPendingOutgoing &&
                            !isDeclined &&
                            MessageType.fromRaw(chat.lastMessageType) != MessageType.SYSTEM
                        ) {
                            val readByPeer = chat.lastMessageReadBy.any { it != currentUserId } || chat.memberUids.size <= 1
                            MessageStatusTicks(
                                isSentByMe = true,
                                isReadByPeer = readByPeer,
                                modifier = Modifier.padding(end = 4.dp),
                            )
                        }
                        val isDeletedPreview = chat.lastMessageText == "This message was deleted"
                        val isMissedCallPreview = MessageType.fromRaw(chat.lastMessageType) == MessageType.CALL &&
                            chat.lastMessageText.startsWith("Missed", ignoreCase = true)
                        val previewIcon = when {
                            isDeletedPreview -> Icons.Filled.Block
                            MessageType.fromRaw(chat.lastMessageType) == MessageType.IMAGE -> Icons.Filled.Image
                            MessageType.fromRaw(chat.lastMessageType) == MessageType.VIDEO -> Icons.Filled.Videocam
                            MessageType.fromRaw(chat.lastMessageType) == MessageType.AUDIO -> Icons.Filled.Mic
                            MessageType.fromRaw(chat.lastMessageType) == MessageType.POLL -> Icons.Filled.Poll
                            MessageType.fromRaw(chat.lastMessageType) == MessageType.LOCATION -> Icons.Filled.LocationOn
                            MessageType.fromRaw(chat.lastMessageType) == MessageType.STICKER -> Icons.Filled.StickyNote2
                            MessageType.fromRaw(chat.lastMessageType) == MessageType.CALL -> Icons.Filled.Call
                            else -> null
                        }
                        if (previewIcon != null) {
                            Icon(
                                imageVector = previewIcon,
                                contentDescription = null,
                                tint = if (isMissedCallPreview) Color(0xFFE53935) else verde.textSecondary,
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .size(15.dp),
                            )
                        }
                        val prefix = if (isGroup && chat.lastMessageSenderName.isNotBlank() &&
                            MessageType.fromRaw(chat.lastMessageType) != MessageType.SYSTEM
                        ) {
                            val sName = if (chat.lastMessageSenderId == currentUserId) "You" else chat.lastMessageSenderName
                            "$sName: "
                        } else ""
                        val previewText = when {
                            isDeclined -> "Request declined"
                            isPendingOutgoing && chat.requestIntroSent -> "Request sent • ${chat.lastMessageText}"
                            isPendingOutgoing -> "Send a message to start a chat request"
                            else -> "$prefix${chat.lastMessageText}"
                        }
                        Text(
                            text = previewText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontStyle = if (isDeletedPreview || isDeclined) FontStyle.Italic else FontStyle.Normal,
                            color = if (isPendingOutgoing) verde.accent else verde.textSecondary,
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
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(UnreadBadgeGreen)
                                    .testTag("unread_dot_${chat.id}"),
                            ) {
                                Text(
                                    text = "1",
                                    color = if (verde.isDark) Color(0xFF0B1014) else Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (isModernCard) {
        Surface(
            color = rowBg,
            shape = cardShape,
            border = BorderStroke(
                width = 0.5.dp,
                color = if (isSelected) verde.accent.copy(alpha = 0.5f) else verde.divider.copy(alpha = 0.65f),
            ),
            tonalElevation = 0.dp,
            shadowElevation = if (verde.isDark) 0.dp else 1.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 3.dp),
        ) {
            rowContent()
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(rowBg),
        ) {
            rowContent()
        }
    }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewGroupDialog(
    availableUsers: List<UserPublic>,
    onDismiss: () -> Unit,
    onCreate: (
        title: String,
        description: String,
        peers: List<UserPublic>,
        avatarUrl: String?,
        editSettingsAdminsOnly: Boolean,
        sendMessagesAdminsOnly: Boolean,
        addMembersAdminsOnly: Boolean,
        approveNewMembers: Boolean,
    ) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val verde = LocalVerdeColors.current

    var step by remember { mutableStateOf(0) } // 0 = participants, 1 = details & permissions
    var searchQuery by remember { mutableStateOf("") }
    var groupName by remember { mutableStateOf("") }
    var groupDesc by remember { mutableStateOf("") }
    var avatarDataUrl by remember { mutableStateOf<String?>(null) }
    var showPermissions by remember { mutableStateOf(false) }
    var editSettingsOnly by remember { mutableStateOf(false) }
    var sendMessagesOnly by remember { mutableStateOf(false) }
    var addMembersOnly by remember { mutableStateOf(false) }
    var approveNew by remember { mutableStateOf(false) }
    val selectedIds = remember { mutableStateListOf<String>() }

    val iconPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                avatarDataUrl = MediaHelper.encodeAvatarToDataUrl(context, uri)
            }
        }
    }

    val filteredUsers = remember(availableUsers, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) availableUsers
        else availableUsers.filter {
            it.displayName.lowercase().contains(q) || it.about.lowercase().contains(q)
        }
    }
    val selectedUsers = remember(availableUsers, selectedIds.toList()) {
        availableUsers.filter { it.userId in selectedIds }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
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
                    navigationIcon = {
                        IconButton(onClick = { if (step == 0) onDismiss() else step = 0 }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = "New group",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = if (step == 0) {
                                    if (selectedIds.isEmpty()) "Add participants" else "${selectedIds.size} selected"
                                } else {
                                    "Add group details"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = verde.topBarSecondaryContent,
                            )
                        }
                    },
                )
            },
            floatingActionButton = {
                if (step == 0) {
                    FloatingActionButton(
                        onClick = { step = 1 },
                        containerColor = verde.accent,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("new_group_next_fab"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next step")
                    }
                } else {
                    FloatingActionButton(
                        onClick = {
                            if (groupName.trim().isNotEmpty()) {
                                onCreate(
                                    groupName,
                                    groupDesc,
                                    selectedUsers,
                                    avatarDataUrl,
                                    editSettingsOnly,
                                    sendMessagesOnly,
                                    addMembersOnly,
                                    approveNew,
                                )
                            }
                        },
                        containerColor = if (groupName.trim().isNotEmpty()) verde.accent else verde.chipUnselectedBg,
                        contentColor = if (groupName.trim().isNotEmpty()) Color.White else verde.textSecondary,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("create_group_confirm"),
                    ) {
                        Icon(Icons.Filled.Check, contentDescription = "Create group")
                    }
                }
            },
        ) { innerPadding ->
            if (step == 0) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    // Search bar
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search participants...") },
                        leadingIcon = {
                            Icon(Icons.Filled.Search, contentDescription = null, tint = verde.textSecondary)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .testTag("group_participant_search"),
                    )

                    // Horizontal selected member chips
                    AnimatedVisibility(visible = selectedUsers.isNotEmpty()) {
                        Column {
                            LazyRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(selectedUsers, key = { "chip_${it.userId}" }) { user ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .width(60.dp)
                                            .clickable { selectedIds.remove(user.userId) },
                                    ) {
                                        Box {
                                            UserAvatar(
                                                name = user.displayName,
                                                photoUrl = user.photoUrl,
                                                size = 46.dp,
                                            )
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(18.dp)
                                                    .align(Alignment.BottomEnd)
                                                    .clip(CircleShape)
                                                    .background(verde.textSecondary)
                                                    .border(1.5.dp, MaterialTheme.colorScheme.background, CircleShape),
                                            ) {
                                                Icon(
                                                    Icons.Filled.Close,
                                                    contentDescription = "Remove ${user.displayName}",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(11.dp),
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = user.displayName.substringBefore(" "),
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = verde.divider, thickness = 0.5.dp)
                        }
                    }

                    if (filteredUsers.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (availableUsers.isEmpty()) {
                                    "You can tap Next to create the group now and invite others later."
                                } else {
                                    "No matching contacts found."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = verde.textSecondary,
                            )
                        }
                    } else {
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            items(filteredUsers, key = { it.userId }) { user ->
                                val checked = user.userId in selectedIds
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (checked) verde.accent.copy(alpha = 0.08f) else Color.Transparent)
                                        .clickable {
                                            if (checked) selectedIds.remove(user.userId)
                                            else selectedIds.add(user.userId)
                                        }
                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box {
                                        UserAvatar(name = user.displayName, photoUrl = user.photoUrl, size = 46.dp)
                                        if (checked) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .align(Alignment.BottomEnd)
                                                    .clip(CircleShape)
                                                    .background(verde.accent)
                                                    .border(1.5.dp, MaterialTheme.colorScheme.background, CircleShape),
                                            ) {
                                                Icon(
                                                    Icons.Filled.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(12.dp),
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = user.displayName,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (user.about.isNotBlank()) {
                                            Text(
                                                text = user.about,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = verde.textSecondary,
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
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Icon Upload + Subject Row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(verde.accent.copy(alpha = 0.16f))
                                .border(1.dp, verde.accent.copy(alpha = 0.4f), CircleShape)
                                .clickable {
                                    iconPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                                .testTag("group_icon_picker"),
                        ) {
                            if (!avatarDataUrl.isNullOrBlank()) {
                                Base64Image(
                                    dataUrl = avatarDataUrl!!,
                                    contentDescription = "Group icon",
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.AddAPhoto,
                                    contentDescription = "Upload group icon",
                                    tint = verde.accent,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                        OutlinedTextField(
                            value = groupName,
                            onValueChange = { groupName = it },
                            label = { Text("Group name") },
                            placeholder = { Text("Type group subject here...") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("group_name_input"),
                        )
                    }

                    OutlinedTextField(
                        value = groupDesc,
                        onValueChange = { groupDesc = it },
                        label = { Text("Group description (optional)") },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("group_desc_input"),
                    )

                    // Collapsible Group Permissions Card
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(0.5.dp, verde.divider),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showPermissions = !showPermissions }
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                                    .testTag("group_permissions_toggle"),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = verde.accent,
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Group permissions",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = "Manage who can edit, send, add & join",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = verde.textSecondary,
                                    )
                                }
                                Icon(
                                    imageVector = if (showPermissions) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                    contentDescription = null,
                                    tint = verde.textSecondary,
                                )
                            }

                            AnimatedVisibility(visible = showPermissions) {
                                Column(modifier = Modifier.padding(bottom = 8.dp)) {
                                    HorizontalDivider(color = verde.divider, thickness = 0.5.dp)
                                    NewGroupPermissionRow(
                                        title = "Edit group settings",
                                        subtitle = if (editSettingsOnly) "Only admins" else "All participants",
                                        checked = editSettingsOnly,
                                        onCheckedChange = { editSettingsOnly = it },
                                    )
                                    NewGroupPermissionRow(
                                        title = "Send messages",
                                        subtitle = if (sendMessagesOnly) "Only admins" else "All participants",
                                        checked = sendMessagesOnly,
                                        onCheckedChange = { sendMessagesOnly = it },
                                    )
                                    NewGroupPermissionRow(
                                        title = "Add other participants",
                                        subtitle = if (addMembersOnly) "Only admins" else "All participants",
                                        checked = addMembersOnly,
                                        onCheckedChange = { addMembersOnly = it },
                                    )
                                    NewGroupPermissionRow(
                                        title = "Approve new participants",
                                        subtitle = if (approveNew) "On" else "Off",
                                        checked = approveNew,
                                        onCheckedChange = { approveNew = it },
                                    )
                                }
                            }
                        }
                    }

                    // Selected Members Preview
                    if (selectedUsers.isNotEmpty()) {
                        Text(
                            text = "Members: ${selectedUsers.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = verde.textSecondary,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(selectedUsers, key = { "preview_${it.userId}" }) { user ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.width(56.dp),
                                ) {
                                    UserAvatar(name = user.displayName, photoUrl = user.photoUrl, size = 44.dp)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = user.displayName.substringBefore(" "),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(64.dp))
                }
            }
        }
    }
}

@Composable
private fun NewGroupPermissionRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val verde = LocalVerdeColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (checked) verde.accent else verde.textSecondary,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = verde.accent,
            ),
        )
    }
}

@Composable
private fun ManageChatListDialog(
    existing: CustomChatList?,
    chats: List<ChatThread>,
    currentUserId: String,
    onDismiss: () -> Unit,
    onSave: (listId: String?, name: String, chatIds: List<String>) -> Unit,
    onDelete: (CustomChatList) -> Unit,
) {
    val verde = LocalVerdeColors.current
    var name by remember(existing?.id) { mutableStateOf(existing?.name.orEmpty()) }
    val selectedIds = remember(existing?.id) {
        mutableStateListOf<String>().apply {
            addAll(existing?.chatIds.orEmpty())
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) "New chat list" else "Edit chat list",
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    label = { Text("List name") },
                    placeholder = { Text("Work, Family, Friends...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chat_list_name_input"),
                )
                Text(
                    text = "Include chats (${selectedIds.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = verde.textSecondary,
                )
                if (chats.isEmpty()) {
                    Text(
                        text = "No chats available yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = verde.textSecondary,
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                        items(chats, key = { it.id }) { chat ->
                            val title = chat.resolveDisplayName(currentUserId)
                            val checked = chat.id in selectedIds
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (checked) selectedIds.remove(chat.id)
                                        else selectedIds.add(chat.id)
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        if (isChecked && chat.id !in selectedIds) selectedIds.add(chat.id)
                                        else if (!isChecked) selectedIds.remove(chat.id)
                                    },
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = title,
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
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (existing != null) {
                    TextButton(
                        onClick = { onDelete(existing) },
                        modifier = Modifier.testTag("delete_chat_list_button"),
                    ) {
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(existing?.id, name.trim(), selectedIds.toList()) },
                enabled = name.trim().isNotEmpty(),
                modifier = Modifier.testTag("save_chat_list_button"),
            ) {
                Text(if (existing == null) "Create" else "Save")
            }
        },
    )
}
