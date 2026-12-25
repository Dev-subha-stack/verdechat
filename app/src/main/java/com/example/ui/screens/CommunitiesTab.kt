package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ChatThread
import com.example.data.ChatType
import com.example.data.Community
import com.example.data.MediaHelper
import com.example.data.UiState
import com.example.ui.components.Base64Image
import com.example.ui.components.UserAvatar
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalVerdeColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunitiesTab(
    currentUserId: String = "",
    communitiesState: UiState<List<Community>>,
    chats: List<ChatThread>,
    onCreateCommunity: (String, String, List<String>) -> Unit,
    onCreateCommunityWithAvatar: ((String, String, List<String>, String?) -> Unit)? = null,
    onUpdateCommunity: (communityId: String, linkedGroupIds: List<String>?, announcementText: String?) -> Unit = { _, _, _ -> },
    onOpenGroupChat: (String) -> Unit = {},
    onOpenSettings: () -> Unit = {},
) {
    val verde = LocalVerdeColors.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var manageGroupsTarget by remember { mutableStateOf<Community?>(null) }
    var editAnnouncementTarget by remember { mutableStateOf<Community?>(null) }
    val groupChats = remember(chats) {
        chats.filter { ChatType.fromRaw(it.chatType) == ChatType.GROUP }
    }
    val hasCommunities = (communitiesState as? UiState.Success)?.data?.isNotEmpty() == true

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
                        text = "Communities",
                        fontWeight = FontWeight.Normal,
                        fontSize = 23.sp,
                        letterSpacing = (-0.2).sp,
                    )
                },
                actions = {
                    Box {
                        IconButton(
                            onClick = { showOverflowMenu = true },
                            modifier = Modifier.testTag("communities_overflow_button"),
                        ) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "More options")
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false },
                        ) {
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
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            if (hasCommunities) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showCreateDialog = true }
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("new_community_row"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier.size(50.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(verde.accent.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Filled.Groups, contentDescription = null, tint = verde.accent, modifier = Modifier.size(28.dp))
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(20.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(verde.accent)
                            .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        text = "New community",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Bring groups & announcements together",
                        style = MaterialTheme.typography.bodySmall,
                        color = verde.textSecondary,
                    )
                }
            }
                HorizontalDivider(color = verde.divider, thickness = 6.dp)
            }

            when (communitiesState) {
                is UiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = EmeraldPrimary)
                    }
                }
                is UiState.Error -> {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(communitiesState.message, color = MaterialTheme.colorScheme.error)
                    }
                }
                is UiState.Success -> {
                    val communities = communitiesState.data
                    if (communities.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(124.dp)
                                    .clip(RoundedCornerShape(32.dp))
                                    .background(verde.brandGreen.copy(alpha = 0.14f)),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Groups,
                                    contentDescription = null,
                                    tint = verde.brandGreen,
                                    modifier = Modifier.size(64.dp),
                                )
                            }
                            Spacer(Modifier.height(28.dp))
                            Text(
                                text = "Stay connected with a community",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = verde.textPrimary,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Communities bring members together in topic-based groups, and make it easy to get admin announcements.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = verde.textSecondary,
                                textAlign = TextAlign.Center,
                                lineHeight = 20.sp,
                            )
                            Spacer(Modifier.height(28.dp))
                            Surface(
                                color = verde.brandGreen,
                                shape = RoundedCornerShape(28.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(28.dp))
                                    .clickable { showCreateDialog = true }
                                    .testTag("start_community_cta"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 13.dp),
                                ) {
                                    Text(
                                        text = "Start your community",
                                        color = if (verde.isDark) Color(0xFF0B141A) else Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 15.sp,
                                    )
                                }
                            }
                            Spacer(Modifier.height(24.dp))
                            Text(
                                text = "Tip: Link existing groups from your Chats tab.",
                                style = MaterialTheme.typography.bodySmall,
                                color = verde.textSecondary,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(communities, key = { it.id }) { comm ->
                                val isOwner = currentUserId.isBlank() || comm.ownerId == currentUserId
                                val linkedChats = groupChats.filter { it.id in comm.linkedGroupIds }

                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(0.5.dp, verde.divider),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 4.dp),
                                ) {
                                    Column(modifier = Modifier.padding(vertical = 10.dp)) {
                                        // Community Header
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(46.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(verde.accent.copy(alpha = 0.16f)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                if (!comm.avatarUrl.isNullOrBlank()) {
                                                    Base64Image(
                                                        dataUrl = comm.avatarUrl,
                                                        contentDescription = comm.name,
                                                        modifier = Modifier.fillMaxSize(),
                                                    )
                                                } else {
                                                    Icon(Icons.Filled.Groups, contentDescription = null, tint = verde.accent, modifier = Modifier.size(26.dp))
                                                }
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = comm.name,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                if (comm.description.isNotBlank()) {
                                                    Text(
                                                        text = comm.description,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = verde.textSecondary,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                            if (isOwner) {
                                                IconButton(
                                                    onClick = { manageGroupsTarget = comm },
                                                    modifier = Modifier.testTag("manage_community_groups_${comm.id}"),
                                                ) {
                                                    Icon(
                                                        Icons.Filled.GroupAdd,
                                                        contentDescription = "Link groups",
                                                        tint = verde.accent,
                                                    )
                                                }
                                            }
                                        }

                                        HorizontalDivider(
                                            color = verde.divider,
                                            thickness = 0.5.dp,
                                            modifier = Modifier.padding(vertical = 8.dp),
                                        )

                                        // Announcements Channel Row
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable(enabled = isOwner) { editAnnouncementTarget = comm }
                                                .padding(horizontal = 14.dp, vertical = 6.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(verde.accent.copy(alpha = 0.14f)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    Icons.Filled.Campaign,
                                                    contentDescription = "Announcements",
                                                    tint = verde.accent,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Announcements",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                                Text(
                                                    text = comm.announcementText.ifBlank { "No announcements yet" },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = verde.textSecondary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            if (isOwner) {
                                                Icon(
                                                    Icons.Filled.Edit,
                                                    contentDescription = "Edit announcement",
                                                    tint = verde.textSecondary,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }

                                        // Linked Groups List
                                        linkedChats.forEach { grp ->
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onOpenGroupChat(grp.id) }
                                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                            ) {
                                                UserAvatar(
                                                    name = grp.title,
                                                    photoUrl = grp.avatarUrl,
                                                    isGroup = true,
                                                    size = 38.dp,
                                                )
                                                Spacer(Modifier.width(12.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = grp.title.ifBlank { "Group" },
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.Medium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    Text(
                                                        text = grp.lastMessageText.ifBlank { "${grp.memberUids.size} members" },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = verde.textSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                Icon(
                                                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                    contentDescription = "Open group",
                                                    tint = verde.textSecondary,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            }
                                        }

                                        if (linkedChats.isEmpty()) {
                                            Text(
                                                text = if (isOwner) "Tap the + group icon above to link existing groups." else "No linked groups yet.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = verde.textSecondary,
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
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

    if (showCreateDialog) {
        NewCommunityDialog(
            groupChats = groupChats,
            onDismiss = { showCreateDialog = false },
            onCreate = { name, desc, linkedIds, avatarUrl ->
                showCreateDialog = false
                if (onCreateCommunityWithAvatar != null) {
                    onCreateCommunityWithAvatar(name, desc, linkedIds, avatarUrl)
                } else {
                    onCreateCommunity(name, desc, linkedIds)
                }
            },
        )
    }

    manageGroupsTarget?.let { comm ->
        val selected = remember(comm.id) { mutableStateListOf(*comm.linkedGroupIds.toTypedArray()) }
        AlertDialog(
            onDismissRequest = { manageGroupsTarget = null },
            title = { Text("Link groups to ${comm.name}") },
            text = {
                if (groupChats.isEmpty()) {
                    Text(
                        text = "No group chats available yet. Create a group from the Chats tab first.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = verde.textSecondary,
                    )
                } else {
                    LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                        items(groupChats, key = { it.id }) { grp ->
                            val checked = grp.id in selected
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        if (checked) selected.remove(grp.id) else selected.add(grp.id)
                                    }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        if (it) selected.add(grp.id) else selected.remove(grp.id)
                                    },
                                    colors = CheckboxDefaults.colors(checkedColor = verde.accent),
                                )
                                UserAvatar(name = grp.title, photoUrl = grp.avatarUrl, isGroup = true, size = 36.dp)
                                Spacer(Modifier.width(10.dp))
                                Text(grp.title.ifBlank { "Group" }, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateCommunity(comm.id, selected.toList(), null)
                    manageGroupsTarget = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { manageGroupsTarget = null }) { Text("Cancel") }
            },
        )
    }

    editAnnouncementTarget?.let { comm ->
        var text by remember(comm.id) { mutableStateOf(comm.announcementText) }
        AlertDialog(
            onDismissRequest = { editAnnouncementTarget = null },
            title = { Text("Post announcement") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Announcement message") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("community_announcement_input"),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateCommunity(comm.id, null, text)
                        editAnnouncementTarget = null
                    },
                    enabled = text.isNotBlank(),
                ) { Text("Post") }
            },
            dismissButton = {
                TextButton(onClick = { editAnnouncementTarget = null }) { Text("Cancel") }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NewCommunityDialog(
    groupChats: List<ChatThread>,
    onDismiss: () -> Unit,
    onCreate: (String, String, List<String>, String?) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val verde = LocalVerdeColors.current

    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var avatarDataUrl by remember { mutableStateOf<String?>(null) }
    val selectedGroupIds = remember { mutableStateListOf<String>() }

    val iconPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                avatarDataUrl = MediaHelper.encodeAvatarToDataUrl(context, uri)
            }
        }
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
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    title = { Text("New community", fontWeight = FontWeight.SemiBold) },
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = {
                        if (name.trim().isNotEmpty()) {
                            onCreate(name, desc, selectedGroupIds.toList(), avatarDataUrl)
                        }
                    },
                    containerColor = if (name.trim().isNotEmpty()) verde.accent else verde.chipUnselectedBg,
                    contentColor = if (name.trim().isNotEmpty()) Color.White else verde.textSecondary,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("create_community_confirm"),
                ) {
                    Icon(Icons.Filled.Check, contentDescription = "Create community")
                }
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Community Icon Upload
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(verde.accent.copy(alpha = 0.14f))
                            .border(1.dp, verde.accent.copy(alpha = 0.4f), RoundedCornerShape(22.dp))
                            .clickable {
                                iconPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                            .testTag("community_icon_picker"),
                    ) {
                        if (!avatarDataUrl.isNullOrBlank()) {
                            Base64Image(
                                dataUrl = avatarDataUrl!!,
                                contentDescription = "Community icon",
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Filled.AddAPhoto, contentDescription = null, tint = verde.accent, modifier = Modifier.size(30.dp))
                                Spacer(Modifier.height(4.dp))
                                Text("Add icon", style = MaterialTheme.typography.labelSmall, color = verde.accent)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Community name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("community_name_input"),
                )

                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Community description") },
                    placeholder = { Text("Hi everyone! This community is for members to chat in topic-based groups.") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth().testTag("community_desc_input"),
                )

                // Link existing groups
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(0.5.dp, verde.divider),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(vertical = 10.dp)) {
                        Text(
                            text = "Link existing groups (${selectedGroupIds.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = verde.accent,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        )
                        if (groupChats.isEmpty()) {
                            Text(
                                text = "No groups yet. Your community will include an Announcements channel automatically.",
                                style = MaterialTheme.typography.bodySmall,
                                color = verde.textSecondary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                            )
                        } else {
                            groupChats.forEach { grp ->
                                val checked = grp.id in selectedGroupIds
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (checked) selectedGroupIds.remove(grp.id)
                                            else selectedGroupIds.add(grp.id)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = {
                                            if (it) selectedGroupIds.add(grp.id)
                                            else selectedGroupIds.remove(grp.id)
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = verde.accent),
                                    )
                                    UserAvatar(name = grp.title, photoUrl = grp.avatarUrl, isGroup = true, size = 38.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = grp.title.ifBlank { "Group" },
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${grp.memberUids.size} members",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = verde.textSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(64.dp))
            }
        }
    }
}
