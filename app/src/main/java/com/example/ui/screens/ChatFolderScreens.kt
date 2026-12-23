package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.ChatThread
import com.example.data.UserPublic
import com.example.ui.theme.LocalVerdeColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArchivedChatsScreen(
    archivedChats: List<ChatThread>,
    currentUserId: String,
    selfPhotoUrl: String? = null,
    publicUsers: List<UserPublic>,
    selectedChatId: String? = null,
    isChatUnread: (ChatThread) -> Boolean = { it.isUnreadFor(currentUserId) },
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit,
    onToggleChatFlag: (ChatThread, String) -> Unit,
    onToggleLockChat: (ChatThread, Boolean) -> Unit,
) {
    BackHandler(onBack = onBack)
    val verde = LocalVerdeColors.current
    val haptic = LocalHapticFeedback.current
    var contextChat by remember { mutableStateOf<ChatThread?>(null) }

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
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("archived_screen_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Column {
                        Text("Archived", fontWeight = FontWeight.SemiBold)
                        if (archivedChats.isNotEmpty()) {
                            Text(
                                text = "${archivedChats.size} ${if (archivedChats.size == 1) "chat" else "chats"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = verde.topBarSecondaryContent,
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            item(key = "archived_info_banner") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "These chats stay archived when new messages are received. Swipe left on a chat to unarchive.",
                        style = MaterialTheme.typography.bodySmall,
                        color = verde.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 14.dp),
                    )
                    HorizontalDivider(color = verde.divider, thickness = 0.5.dp)
                }
            }

            if (archivedChats.isEmpty()) {
                item(key = "archived_empty_state") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp, vertical = 64.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Archive,
                            contentDescription = null,
                            tint = verde.accent.copy(alpha = 0.6f),
                            modifier = Modifier.size(56.dp),
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "No archived chats",
                            style = MaterialTheme.typography.titleMedium,
                            color = verde.textPrimary,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Swipe left or long-press any chat in your inbox to archive it here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = verde.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                items(archivedChats, key = { "arch_page_${it.id}" }) { chat ->
                    Box(modifier = Modifier.animateItem()) {
                        SwipeableChatItem(
                            chat = chat,
                            currentUserId = currentUserId,
                            selfPhotoUrl = selfPhotoUrl,
                            publicUsers = publicUsers,
                            isSelected = selectedChatId == chat.id,
                            isArchived = true,
                            isUnread = isChatUnread(chat),
                            onOpenChat = { onOpenChat(chat.id) },
                            onLongClick = { contextChat = chat },
                            onSwipeToggleArchive = { onToggleChatFlag(chat, "archivedBy") },
                        )
                    }
                }
            }
        }
    }

    contextChat?.let { chat ->
        val isPinned = currentUserId in chat.pinnedBy
        val isMuted = currentUserId in chat.mutedBy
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
                    headlineContent = { Text("Unarchive chat") },
                    leadingContent = { Icon(Icons.Filled.Unarchive, contentDescription = null, tint = verde.accent) },
                    modifier = Modifier.clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleChatFlag(chat, "archivedBy")
                        contextChat = null
                    },
                )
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
                    headlineContent = { Text("Lock chat") },
                    leadingContent = { Icon(Icons.Filled.Lock, contentDescription = null, tint = verde.accent) },
                    modifier = Modifier.clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onToggleLockChat(chat, true)
                        contextChat = null
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LockedChatsScreen(
    lockedChats: List<ChatThread>,
    currentUserId: String,
    selfPhotoUrl: String? = null,
    publicUsers: List<UserPublic>,
    selectedChatId: String? = null,
    hideLockedChats: Boolean,
    hasSecretCode: Boolean,
    isChatUnread: (ChatThread) -> Boolean = { it.isUnreadFor(currentUserId) },
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit,
    onToggleChatFlag: (ChatThread, String) -> Unit,
    onUnlockChat: (ChatThread) -> Unit,
    onSetHideLockedChats: (Boolean) -> Unit,
    onSetSecretCode: (code: String, hideNow: Boolean) -> Unit,
    onClearSecretCode: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val verde = LocalVerdeColors.current
    val haptic = LocalHapticFeedback.current
    var contextChat by remember { mutableStateOf<ChatThread?>(null) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showSecretCodeDialog by remember { mutableStateOf(false) }
    var enableHideAfterSecretSetup by remember { mutableStateOf(false) }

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
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("locked_chats_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Column {
                        Text("Locked chats", fontWeight = FontWeight.SemiBold)
                        Text(
                            text = if (hideLockedChats) "Hidden • Open via secret code" else "${lockedChats.size} locked",
                            style = MaterialTheme.typography.labelSmall,
                            color = verde.topBarSecondaryContent,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showSettingsDialog = true
                        },
                        modifier = Modifier.testTag("locked_chats_settings_button"),
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = "Chat lock settings")
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            item(key = "locked_privacy_banner") {
                Surface(
                    color = verde.accent.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .clickable { showSettingsDialog = true }
                        .testTag("locked_chats_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = if (hideLockedChats) Icons.Filled.VisibilityOff else Icons.Filled.Lock,
                            contentDescription = null,
                            tint = verde.accent,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (hideLockedChats) {
                                    "Locked chats folder is hidden"
                                } else {
                                    "Hide locked chats with a secret code"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = verde.textPrimary,
                            )
                            Text(
                                text = if (hideLockedChats) {
                                    "Type your secret code in the Chats search bar to open this folder."
                                } else {
                                    "Tap here or the settings icon to hide this folder from your chat list."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = verde.textSecondary,
                            )
                        }
                    }
                }
            }

            if (lockedChats.isEmpty()) {
                item(key = "locked_empty_state") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp, vertical = 56.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = verde.accent.copy(alpha = 0.6f),
                            modifier = Modifier.size(56.dp),
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = "No locked chats",
                            style = MaterialTheme.typography.titleMedium,
                            color = verde.textPrimary,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Long-press any chat or open its contact info to lock it here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = verde.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                items(lockedChats, key = { "locked_page_${it.id}" }) { chat ->
                    Box(modifier = Modifier.animateItem()) {
                        SwipeableChatItem(
                            chat = chat,
                            currentUserId = currentUserId,
                            selfPhotoUrl = selfPhotoUrl,
                            publicUsers = publicUsers,
                            isSelected = selectedChatId == chat.id,
                            isArchived = currentUserId in chat.archivedBy,
                            isUnread = isChatUnread(chat),
                            onOpenChat = { onOpenChat(chat.id) },
                            onLongClick = { contextChat = chat },
                            onSwipeToggleArchive = { onToggleChatFlag(chat, "archivedBy") },
                        )
                    }
                }
            }
        }
    }

    contextChat?.let { chat ->
        val isPinned = currentUserId in chat.pinnedBy
        val isMuted = currentUserId in chat.mutedBy
        ModalBottomSheet(onDismissRequest = { contextChat = null }) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                Text(
                    text = chat.resolveDisplayName(currentUserId),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                )
                HorizontalDivider()
                ListItem(
                    headlineContent = { Text("Unlock chat") },
                    supportingContent = {
                        Text(
                            "Move back to your main chat list",
                            style = MaterialTheme.typography.labelSmall,
                            color = verde.textSecondary,
                        )
                    },
                    leadingContent = {
                        Icon(Icons.Filled.LockOpen, contentDescription = null, tint = verde.accent)
                    },
                    modifier = Modifier.clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onUnlockChat(chat)
                        contextChat = null
                    },
                )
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
            }
        }
    }

    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            title = { Text("Chat lock settings", fontWeight = FontWeight.SemiBold) },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Hide locked chats",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = "Remove the Locked chats row from your inbox. Open it by typing your secret code in Search.",
                                style = MaterialTheme.typography.labelSmall,
                                color = verde.textSecondary,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(
                            checked = hideLockedChats,
                            onCheckedChange = { enable ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (enable && !hasSecretCode) {
                                    enableHideAfterSecretSetup = true
                                    showSettingsDialog = false
                                    showSecretCodeDialog = true
                                } else {
                                    onSetHideLockedChats(enable)
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = verde.brandGreen,
                            ),
                            modifier = Modifier.testTag("hide_locked_chats_switch"),
                        )
                    }

                    HorizontalDivider(color = verde.divider)

                    ListItem(
                        headlineContent = {
                            Text(if (hasSecretCode) "Change secret code" else "Create secret code")
                        },
                        supportingContent = {
                            Text(
                                if (hasSecretCode) "Update the word, PIN, or emoji code used in Search"
                                else "Set a secret code to find hidden locked chats"
                            )
                        },
                        leadingContent = {
                            Icon(Icons.Filled.Key, contentDescription = null, tint = verde.accent)
                        },
                        modifier = Modifier
                            .clickable {
                                enableHideAfterSecretSetup = !hasSecretCode
                                showSettingsDialog = false
                                showSecretCodeDialog = true
                            }
                            .testTag("secret_code_setup_row"),
                    )

                    if (hasSecretCode) {
                        ListItem(
                            headlineContent = {
                                Text("Remove secret code", color = MaterialTheme.colorScheme.error)
                            },
                            supportingContent = {
                                Text("Also makes the Locked chats row visible again")
                            },
                            leadingContent = {
                                Icon(
                                    Icons.Filled.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            },
                            modifier = Modifier
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onClearSecretCode()
                                    showSettingsDialog = false
                                }
                                .testTag("secret_code_remove_row"),
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSettingsDialog = false }) { Text("Done") }
            },
        )
    }

    if (showSecretCodeDialog) {
        SecretCodeSetupDialog(
            isChanging = hasSecretCode,
            onDismiss = { showSecretCodeDialog = false },
            onSave = { code ->
                showSecretCodeDialog = false
                onSetSecretCode(code, enableHideAfterSecretSetup || hideLockedChats)
            },
        )
    }
}

@Composable
private fun SecretCodeSetupDialog(
    isChanging: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val verde = LocalVerdeColors.current
    val haptic = LocalHapticFeedback.current
    var code by remember { mutableStateOf("") }
    var confirmCode by remember { mutableStateOf("") }
    var showText by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isChanging) "Change secret code" else "Create secret code",
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Enter a word, number, or emoji. Type this exact code in the Chats search bar to open your hidden Locked chats.",
                    style = MaterialTheme.typography.bodySmall,
                    color = verde.textSecondary,
                )
                OutlinedTextField(
                    value = code,
                    onValueChange = {
                        code = it.take(32)
                        errorText = null
                    },
                    label = { Text("Secret code") },
                    singleLine = true,
                    visualTransformation = if (showText) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showText = !showText }) {
                            Icon(
                                imageVector = if (showText) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (showText) "Hide code" else "Show code",
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("secret_code_input"),
                )
                OutlinedTextField(
                    value = confirmCode,
                    onValueChange = {
                        confirmCode = it.take(32)
                        errorText = null
                    },
                    label = { Text("Confirm secret code") },
                    singleLine = true,
                    visualTransformation = if (showText) VisualTransformation.None else PasswordVisualTransformation(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("secret_code_confirm_input"),
                )
                errorText?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = code.trim()
                    when {
                        trimmed.isEmpty() -> errorText = "Enter a secret code."
                        trimmed != confirmCode.trim() -> errorText = "Codes do not match."
                        else -> {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSave(trimmed)
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = verde.accent),
                modifier = Modifier.testTag("secret_code_save_button"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
