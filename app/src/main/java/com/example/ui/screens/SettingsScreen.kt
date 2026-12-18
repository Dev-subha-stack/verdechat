package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ChatMessage
import com.example.data.NotificationHelper
import com.example.data.UserPrivate
import com.example.ui.components.TimestampFormatter
import com.example.ui.components.UserAvatar
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalVerdeColors
import com.example.ui.theme.ThemePreference

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    userPrivate: UserPrivate?,
    themePreference: ThemePreference,
    wallpaperId: String,
    readReceipts: Boolean,
    onBack: () -> Unit,
    onUpdateProfile: (String, String) -> Unit,
    onThemeChanged: (ThemePreference) -> Unit,
    onWallpaperChanged: (String) -> Unit,
    onReadReceiptsChanged: (Boolean) -> Unit,
    onTestNotification: () -> Unit = {},
    onSignOut: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val verde = LocalVerdeColors.current
    var showProfileDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showWallpaperDialog by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onTestNotification()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = verde.topBarContainer),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = { Text("Settings", fontWeight = FontWeight.SemiBold) },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            item(key = "profile_header") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showProfileDialog = true }
                        .padding(horizontal = 16.dp, vertical = 16.dp)
                        .testTag("settings_profile_row"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    UserAvatar(
                        name = userPrivate?.displayName ?: "You",
                        photoUrl = userPrivate?.photoUrl,
                        size = 62.dp,
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = userPrivate?.displayName ?: "VerdeChat User",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = userPrivate?.about ?: "Hey there! I am using VerdeChat.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = verde.textSecondary,
                        )
                        if (!userPrivate?.email.isNullOrBlank()) {
                            Text(
                                text = userPrivate?.email ?: "",
                                style = MaterialTheme.typography.labelSmall,
                                color = verde.textSecondary,
                            )
                        }
                    }
                    Icon(Icons.Filled.Edit, contentDescription = "Edit profile", tint = EmeraldPrimary)
                }
                HorizontalDivider(color = verde.divider, thickness = 0.5.dp)
            }

            item(key = "privacy") {
                ListItem(
                    headlineContent = { Text("Read receipts") },
                    supportingContent = { Text("If turned off, you won't send blue ticks for incoming messages") },
                    leadingContent = { Icon(Icons.Filled.Lock, contentDescription = null, tint = verde.textSecondary) },
                    trailingContent = {
                        Switch(
                            checked = readReceipts,
                            onCheckedChange = onReadReceiptsChanged,
                            modifier = Modifier.testTag("read_receipts_switch"),
                        )
                    },
                )
            }

            item(key = "theme") {
                ListItem(
                    headlineContent = { Text("Theme") },
                    supportingContent = { Text(themePreference.name.lowercase().replaceFirstChar { it.uppercase() }) },
                    leadingContent = { Icon(Icons.Filled.Brightness6, contentDescription = null, tint = verde.textSecondary) },
                    modifier = Modifier.clickable { showThemeDialog = true },
                )
            }

            item(key = "wallpaper") {
                ListItem(
                    headlineContent = { Text("Chat wallpaper") },
                    supportingContent = { Text(wallpaperId.replaceFirstChar { it.uppercase() }) },
                    leadingContent = { Icon(Icons.Filled.Wallpaper, contentDescription = null, tint = verde.textSecondary) },
                    modifier = Modifier.clickable { showWallpaperDialog = true },
                )
            }

            item(key = "notifications") {
                ListItem(
                    headlineContent = { Text("Test direct-reply notification") },
                    supportingContent = { Text("Post an interactive message notification so you can reply from the shade") },
                    leadingContent = { Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = verde.textSecondary) },
                    modifier = Modifier
                        .clickable {
                            if (NotificationHelper.hasNotificationPermission(context)) {
                                onTestNotification()
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                        .testTag("test_notification_button"),
                )
            }

            item(key = "sign_out") {
                HorizontalDivider(color = verde.divider, thickness = 0.5.dp)
                ListItem(
                    headlineContent = {
                        Text("Sign out", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Medium)
                    },
                    leadingContent = {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    },
                    modifier = Modifier
                        .clickable { onSignOut() }
                        .testTag("sign_out_button"),
                )
            }
        }
    }

    if (showProfileDialog) {
        var name by remember { mutableStateOf(userPrivate?.displayName ?: "") }
        var about by remember { mutableStateOf(userPrivate?.about ?: "") }
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text("Edit profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = about,
                        onValueChange = { about = it },
                        label = { Text("About") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showProfileDialog = false
                        onUpdateProfile(name, about)
                    },
                    enabled = name.isNotBlank(),
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showProfileDialog = false }) { Text("Cancel") } },
        )
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text("Choose theme") },
            text = {
                Column {
                    ThemePreference.entries.forEach { opt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onThemeChanged(opt)
                                    showThemeDialog = false
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = themePreference == opt, onClick = {
                                onThemeChanged(opt)
                                showThemeDialog = false
                            })
                            Spacer(Modifier.width(8.dp))
                            Text(opt.name.lowercase().replaceFirstChar { it.uppercase() })
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showThemeDialog = false }) { Text("Close") } },
        )
    }

    if (showWallpaperDialog) {
        val wallpapers = listOf(
            "doodle" to "Classic Doodle",
            "mint" to "Emerald Mint",
            "ocean" to "Ocean Slate",
            "sand" to "Warm Sand",
            "midnight" to "Midnight Dark",
        )
        AlertDialog(
            onDismissRequest = { showWallpaperDialog = false },
            title = { Text("Chat wallpaper") },
            text = {
                Column {
                    wallpapers.forEach { (id, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onWallpaperChanged(id)
                                    showWallpaperDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(label, modifier = Modifier.weight(1f))
                            if (wallpaperId == id) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = EmeraldPrimary)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showWallpaperDialog = false }) { Text("Close") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StarredMessagesScreen(
    starredMessages: List<ChatMessage>,
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val verde = LocalVerdeColors.current

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = verde.topBarContainer),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = { Text("Starred messages", fontWeight = FontWeight.SemiBold) },
            )
        },
    ) { innerPadding ->
        if (starredMessages.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Filled.Star, contentDescription = null, tint = EmeraldPrimary.copy(alpha = 0.6f))
                Spacer(Modifier.height(10.dp))
                Text("No starred messages", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Long-press any message in a chat and tap the star icon to save it here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = verde.textSecondary,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                items(starredMessages, key = { it.id }) { msg ->
                    ListItem(
                        headlineContent = { Text(msg.senderName, fontWeight = FontWeight.SemiBold) },
                        supportingContent = { Text(msg.text.ifBlank { msg.messageType }) },
                        trailingContent = {
                            Text(
                                text = TimestampFormatter.formatChatListTime(msg.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = verde.textSecondary,
                            )
                        },
                        modifier = Modifier.clickable { onOpenChat(msg.chatId) },
                    )
                    HorizontalDivider(color = verde.divider, thickness = 0.5.dp)
                }
            }
        }
    }
}
