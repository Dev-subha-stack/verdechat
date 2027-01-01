package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.foundation.Canvas
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Wallpaper
import com.example.ui.components.VerdeLegalDocs
import com.example.ui.components.VerdeLegalDocumentDialog
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.ChatMessage
import com.example.data.FeedbackCategory
import com.example.data.FeedbackReport
import com.example.data.FeedbackStatus
import com.example.data.MediaHelper
import com.example.data.NotificationHelper
import com.example.data.UserPrivate
import com.example.data.UserPublic
import com.example.data.VERDE_ADMIN_EMAIL
import com.example.ui.components.TimestampFormatter
import com.example.ui.components.UserAvatar
import com.example.ui.components.rememberCameraCaptureLauncher
import com.example.ui.theme.AccentThemePalette
import com.example.ui.theme.AppLayoutStyle
import com.example.ui.theme.LocalVerdeColors
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    userPrivate: UserPrivate?,
    themePreference: ThemePreference,
    accentColorId: String,
    layoutStyleId: String = AppLayoutStyle.CLASSIC.id,
    onApplyLayoutStyle: (String) -> Unit = {},
    wallpaperId: String,
    customWallpaperPath: String?,
    wallpaperDimAlpha: Float,
    readReceipts: Boolean,
    appLockEnabled: Boolean = false,
    appLockPinHash: String? = null,
    appLockUseBiometric: Boolean = false,
    backgroundNotificationsEnabled: Boolean = true,
    publicUsers: List<UserPublic> = emptyList(),
    lockedChatsCount: Int = 0,
    onBack: () -> Unit,
    onUpdateProfile: (String, String) -> Unit,
    onUpdateCustomAvatar: (String?, Boolean) -> Unit,
    onApplyThemeAndWallpaper: (
        theme: ThemePreference,
        accentId: String,
        wallpaperId: String,
        customPhotoPath: String?,
        dimAlpha: Float,
    ) -> Unit,
    onReadReceiptsChanged: (Boolean) -> Unit,
    onUpdatePrivacyVisibility: (lastSeen: String, online: String) -> Unit = { _, _ -> },
    onToggleBlockUser: (targetUid: String, displayName: String, block: Boolean) -> Unit = { _, _, _ -> },
    onOpenStarredMessages: () -> Unit = {},
    onSetAppLockPin: (String) -> Unit = {},
    onDisableAppLock: () -> Unit = {},
    onAppLockBiometricChanged: (Boolean) -> Unit = {},
    onBackgroundNotificationsChanged: (Boolean) -> Unit = {},
    onTestNotification: () -> Unit = {},
    isAdmin: Boolean = false,
    myFeedbackReports: List<FeedbackReport> = emptyList(),
    adminOpenReportCount: Int = 0,
    onSubmitFeedback: (
        category: FeedbackCategory,
        subject: String,
        message: String,
        appVersion: String,
        deviceInfo: String,
        onFinished: (Boolean, String?) -> Unit,
    ) -> Unit = { _, _, _, _, _, done -> done(false, "Unavailable") },
    onOpenAdminPanel: () -> Unit = {},
    isCheckingUpdates: Boolean = false,
    onCheckForUpdates: () -> Unit = {},
    onOpenPublishUpdate: () -> Unit = {},
    onOpenAiKnowledge: () -> Unit = {},
    onSignOut: () -> Unit,
    onDeleteAccount: (onError: (String) -> Unit, onFinished: () -> Unit) -> Unit = { onErr, onDone ->
        onErr("Account deletion is unavailable right now.")
        onDone()
    },
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val verde = LocalVerdeColors.current

    var showProfileDialog by remember { mutableStateOf(false) }
    var showAvatarSheet by remember { mutableStateOf(false) }
    var pendingAvatarUri by remember { mutableStateOf<Uri?>(null) }
    var avatarError by remember { mutableStateOf<String?>(null) }
    var showThemeStudio by remember { mutableStateOf(false) }
    var themeStudioFocusWallpaper by remember { mutableStateOf(false) }
    var showPinSetupDialog by remember { mutableStateOf(false) }
    var showDisablePinVerifyDialog by remember { mutableStateOf(false) }
    var showChangePinVerifyDialog by remember { mutableStateOf(false) }
    var showLastSeenDialog by remember { mutableStateOf(false) }
    var showBlockedContactsDialog by remember { mutableStateOf(false) }
    var showFeedbackSheet by remember { mutableStateOf(false) }
    var showQrHandleDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }
    var deleteConfirmText by remember { mutableStateOf("") }
    var isDeletingAccount by remember { mutableStateOf(false) }
    var deleteAccountError by remember { mutableStateOf<String?>(null) }
    val biometricSupported = remember(context) { isBiometricAvailable(context) }
    val clipboard = LocalClipboardManager.current
    val userHandle = remember(userPrivate?.email, userPrivate?.displayName) {
        val emailPrefix = userPrivate?.email?.substringBefore('@')
            ?.lowercase()
            ?.replace(Regex("[^a-z0-9._]"), "")
            ?.take(24)
        val fallback = userPrivate?.displayName
            ?.lowercase()
            ?.replace(Regex("[^a-z0-9]"), "")
            ?.take(20)
        "@" + (emailPrefix?.takeIf { it.isNotBlank() } ?: fallback?.takeIf { it.isNotBlank() } ?: "verdeuser")
    }

    val avatarGalleryPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingAvatarUri = uri
        }
    }

    val launchAvatarCamera = rememberCameraCaptureLauncher(
        onPhotoCaptured = { uri -> pendingAvatarUri = uri },
        onError = { msg -> avatarError = msg },
    )

    var hasNotifPermission by remember(context) {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted || NotificationHelper.hasNotificationPermission(context)
        if (granted) onTestNotification()
    }

    val currentAccentLabel = AccentThemePalette.fromId(accentColorId).label
    val currentWallpaperLabel = remember(wallpaperId) {
        com.example.ui.components.WallpaperCatalog.displayLabel(wallpaperId)
    }

    val settingsBg = if (verde.isDark) Color(0xFF0B1014) else Color(0xFFF2F4F7)
    val cardBg = if (verde.isDark) Color(0xFF0B1014) else Color.White

    Scaffold(
        containerColor = settingsBg,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = verde.topBarContainer,
                        titleContentColor = verde.topBarContent,
                        navigationIconContentColor = verde.topBarContent,
                        actionIconContentColor = verde.topBarContent,
                    ),
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    title = { Text("Settings", fontWeight = FontWeight.SemiBold) },
                )
                HorizontalDivider(color = verde.divider, thickness = 0.5.dp)
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                horizontal = if (verde.isDark) 0.dp else 14.dp,
                vertical = if (verde.isDark) 6.dp else 14.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(if (verde.isDark) 4.dp else 10.dp),
        ) {
            item(key = "profile_header") {
                Surface(
                    color = cardBg,
                    shape = RoundedCornerShape(if (verde.isDark) 0.dp else 18.dp),
                    tonalElevation = 0.dp,
                    shadowElevation = if (verde.isDark) 0.dp else 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showProfileDialog = true }
                            .padding(horizontal = 16.dp, vertical = 16.dp)
                            .testTag("settings_profile_row"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .clickable { showAvatarSheet = true }
                                .testTag("settings_avatar_picker_button"),
                        ) {
                            UserAvatar(
                                name = userPrivate?.displayName ?: "You",
                                photoUrl = userPrivate?.photoUrl,
                                size = 64.dp,
                            )
                            Surface(
                                color = verde.accent,
                                shape = CircleShape,
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(24.dp)
                                    .border(2.dp, cardBg, CircleShape),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.CameraAlt,
                                        contentDescription = "Change profile photo",
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = userPrivate?.displayName ?: "VerdeChat User",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = verde.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = userPrivate?.about ?: "Hey there! I am using VerdeChat.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = verde.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = userHandle,
                                style = MaterialTheme.typography.labelSmall,
                                color = verde.brandGreen,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("settings_profile_handle"),
                            )
                        }
                        Spacer(Modifier.width(2.dp))
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showQrHandleDialog = true
                            },
                            modifier = Modifier.testTag("settings_qr_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.QrCode2,
                                contentDescription = "My QR code and handle",
                                tint = verde.brandGreen,
                                modifier = Modifier.size(25.dp),
                            )
                        }
                        IconButton(
                            onClick = { showProfileDialog = true },
                            modifier = Modifier.testTag("edit_profile_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Edit profile",
                                tint = verde.textSecondary,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                }
                if (verde.isDark) {
                    HorizontalDivider(color = verde.divider, thickness = 0.5.dp)
                }
            }

            item(key = "privacy") {
                val lastSeenLabel = when (userPrivate?.lastSeenVisibility) {
                    "CONTACTS" -> "My contacts"
                    "NOBODY" -> "Nobody"
                    else -> "Everyone"
                }
                val onlineLabel = when (userPrivate?.onlineVisibility) {
                    "SAME_AS_LAST_SEEN" -> "Same as last seen"
                    else -> "Everyone"
                }
                val blockedCount = userPrivate?.blockedUids?.size ?: 0
                val lockNote = if (lockedChatsCount > 0) " • $lockedChatsCount locked hidden" else ""

                Column {
                    SettingsSectionHeader("Privacy & Security")
                    SettingsGroupCard(cardBg = cardBg) {
                        SettingsToggleRow(
                            icon = Icons.Filled.Lock,
                            iconTint = verde.accent,
                            title = "Read receipts",
                            subtitle = "Show blue ticks when messages are read",
                            checked = readReceipts,
                            onCheckedChange = onReadReceiptsChanged,
                            switchTestTag = "read_receipts_switch",
                        )
                        SettingsRowDivider()
                        SettingsToggleRow(
                            icon = Icons.Filled.Pin,
                            iconTint = if (appLockEnabled) verde.accent else verde.textSecondary,
                            title = "App lock",
                            subtitle = if (appLockEnabled) {
                                "4-digit PIN${if (appLockUseBiometric && biometricSupported) " & biometrics" else ""}"
                            } else {
                                "Lock VerdeChat with a PIN or fingerprint"
                            },
                            checked = appLockEnabled,
                            onCheckedChange = { enable ->
                                if (enable) showPinSetupDialog = true
                                else showDisablePinVerifyDialog = true
                            },
                            switchTestTag = "app_lock_switch",
                        )
                        if (appLockEnabled && biometricSupported) {
                            SettingsRowDivider()
                            SettingsToggleRow(
                                icon = Icons.Filled.Fingerprint,
                                iconTint = verde.accent,
                                title = "Unlock with biometrics",
                                subtitle = "Fingerprint or face unlock fallback",
                                checked = appLockUseBiometric,
                                onCheckedChange = onAppLockBiometricChanged,
                                switchTestTag = "app_lock_biometric_switch",
                            )
                        }
                        if (appLockEnabled) {
                            SettingsRowDivider()
                            SettingsNavRow(
                                icon = Icons.Filled.Lock,
                                iconTint = verde.textSecondary,
                                title = "Change PIN",
                                subtitle = "Update your 4-digit passcode",
                                onClick = { showChangePinVerifyDialog = true },
                                testTag = "app_lock_change_pin_item",
                            )
                        }
                        SettingsRowDivider()
                        SettingsNavRow(
                            icon = Icons.Filled.Visibility,
                            iconTint = verde.textSecondary,
                            title = "Last seen & online",
                            subtitle = "$lastSeenLabel • Online: $onlineLabel",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showLastSeenDialog = true
                            },
                            testTag = "settings_last_seen_online_item",
                        )
                        SettingsRowDivider()
                        SettingsNavRow(
                            icon = Icons.Filled.Block,
                            iconTint = Color(0xFFE53935),
                            title = "Blocked contacts",
                            subtitle = if (blockedCount == 0) "None" else "$blockedCount blocked",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showBlockedContactsDialog = true
                            },
                            testTag = "settings_blocked_contacts_item",
                        )
                        SettingsRowDivider()
                        SettingsNavRow(
                            icon = Icons.Filled.Star,
                            iconTint = Color(0xFFF59E0B),
                            title = "Starred messages",
                            subtitle = "Saved messages across chats$lockNote",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenStarredMessages()
                            },
                            testTag = "settings_starred_messages_item",
                        )
                    }
                }
            }

            item(key = "chats_appearance") {
                Column {
                    SettingsSectionHeader("Chats")
                    SettingsGroupCard(cardBg = cardBg) {
                        SettingsNavRow(
                            icon = Icons.Filled.Palette,
                            iconTint = verde.accent,
                            title = "Theme & accent",
                            subtitle = "${themePreference.name.lowercase().replaceFirstChar { it.uppercase() }} • $currentAccentLabel",
                            onClick = {
                                themeStudioFocusWallpaper = false
                                showThemeStudio = true
                            },
                            testTag = "settings_theme_studio_item",
                        )
                        SettingsRowDivider()
                        SettingsNavRow(
                            icon = Icons.Filled.Wallpaper,
                            iconTint = Color(0xFF0288D1),
                            title = "Chat wallpaper",
                            subtitle = "$currentWallpaperLabel • Patterns & photo",
                            onClick = {
                                themeStudioFocusWallpaper = true
                                showThemeStudio = true
                            },
                            testTag = "settings_wallpaper_studio_item",
                        )
                    }
                }
            }

            item(key = "notifications") {
                Column {
                    SettingsSectionHeader("Notifications")
                    SettingsGroupCard(cardBg = cardBg) {
                        SettingsNavRow(
                            icon = Icons.Filled.Notifications,
                            iconTint = if (hasNotifPermission) verde.brandGreen else Color(0xFFF59E0B),
                            title = "Notification permission",
                            subtitle = if (hasNotifPermission) {
                                "Allowed • Manage sounds & alerts in system settings"
                            } else {
                                "Tap to allow message & call alerts"
                            },
                            trailingBadgeText = if (hasNotifPermission) "Allowed" else "Allow",
                            trailingBadgeTint = if (hasNotifPermission) verde.brandGreen else Color(0xFFF59E0B),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                    }
                                    runCatching { context.startActivity(intent) }
                                }
                            },
                            testTag = "settings_notification_permission_item",
                        )
                        SettingsRowDivider()
                        SettingsToggleRow(
                            icon = Icons.Filled.NotificationsActive,
                            iconTint = if (backgroundNotificationsEnabled) verde.accent else verde.textSecondary,
                            title = "Background message alerts",
                            subtitle = "Receive messages & reply even when the app is closed",
                            checked = backgroundNotificationsEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled &&
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    !NotificationHelper.hasNotificationPermission(context)
                                ) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                onBackgroundNotificationsChanged(enabled)
                            },
                            switchTestTag = "settings_background_notifications_switch",
                        )
                        SettingsRowDivider()
                        SettingsNavRow(
                            icon = Icons.Filled.NotificationsActive,
                            iconTint = verde.textSecondary,
                            title = "Send test notification",
                            subtitle = "Preview direct reply in the shade",
                            onClick = {
                                if (NotificationHelper.hasNotificationPermission(context)) {
                                    hasNotifPermission = true
                                    onTestNotification()
                                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            testTag = "test_notification_button",
                        )
                    }
                }
            }

            item(key = "storage_cache_section") {
                var cacheStats by remember { mutableStateOf<com.example.data.LocalMediaCacheStats?>(null) }
                var clearedMessage by remember { mutableStateOf<String?>(null) }
                androidx.compose.runtime.LaunchedEffect(Unit) {
                    cacheStats = MediaHelper.getLocalCacheStats(context)
                }
                val stats = cacheStats
                Column {
                    SettingsSectionHeader("Storage & Data")
                    SettingsGroupCard(cardBg = cardBg) {
                        SettingsNavRow(
                            icon = Icons.Filled.Storage,
                            iconTint = verde.accent,
                            title = "Saved media on device",
                            subtitle = if (stats == null) "Calculating..."
                            else "${MediaHelper.formatByteSize(stats.downloadedBytes)} • ${stats.downloadedFileCount} file(s)",
                            showChevron = false,
                            onClick = {},
                            testTag = "settings_storage_stats_item",
                        )
                        SettingsRowDivider()
                        SettingsNavRow(
                            icon = Icons.Filled.CleaningServices,
                            iconTint = verde.textSecondary,
                            title = "Clear temporary cache",
                            subtitle = clearedMessage ?: if (stats == null) {
                                "Keeps your saved chat media"
                            } else {
                                "${MediaHelper.formatByteSize(stats.tempBytes)} temp • keeps saved media"
                            },
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                scope.launch {
                                    val freed = MediaHelper.clearTempMediaCache(context)
                                    cacheStats = MediaHelper.getLocalCacheStats(context)
                                    clearedMessage = "Cleared ${MediaHelper.formatByteSize(freed)}"
                                }
                            },
                            testTag = "settings_clear_temp_cache_item",
                        )
                    }
                }
            }

            item(key = "feedback_help_section") {
                Column {
                    SettingsSectionHeader("Help & Feedback")
                    SettingsGroupCard(cardBg = cardBg) {
                        SettingsNavRow(
                            icon = Icons.Filled.Feedback,
                            iconTint = verde.accent,
                            title = "Feedback & bug reports",
                            subtitle = if (myFeedbackReports.isEmpty()) "Report an issue or suggest a feature"
                            else "${myFeedbackReports.size} submitted report(s)",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showFeedbackSheet = true
                            },
                            testTag = "settings_feedback_item",
                        )
                        if (isAdmin) {
                            SettingsRowDivider()
                            SettingsNavRow(
                                icon = Icons.Filled.AdminPanelSettings,
                                iconTint = verde.brandGreen,
                                title = "Admin Center",
                                subtitle = if (adminOpenReportCount > 0) "$adminOpenReportCount open • Controls, stats & AI"
                                else "Controls, stats, reports, channels & AI",
                                trailingBadgeText = if (adminOpenReportCount > 0) adminOpenReportCount.toString() else null,
                                trailingBadgeTint = verde.brandGreen,
                                solidBadge = true,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onOpenAdminPanel()
                                },
                                testTag = "settings_admin_panel_item",
                            )
                        }
                    }
                }
            }

            item(key = "about_legal_section") {
                var showAboutUs by remember { mutableStateOf(false) }
                var showPrivacyPolicy by remember { mutableStateOf(false) }
                var showTerms by remember { mutableStateOf(false) }
                var showTrademarkNotice by remember { mutableStateOf(false) }
                var showOpenSourceNotices by remember { mutableStateOf(false) }

                Column {
                    SettingsSectionHeader("About")
                    SettingsGroupCard(cardBg = cardBg) {
                        SettingsNavRow(
                            icon = Icons.Filled.SystemUpdate,
                            iconTint = verde.accent,
                            title = "Check for updates",
                            subtitle = if (isCheckingUpdates) "Checking..." else "Version ${BuildConfig.VERSION_NAME} • Daily check at 3:00 AM",
                            onClick = {
                                if (!isCheckingUpdates) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onCheckForUpdates()
                                }
                            },
                            testTag = "settings_check_updates_item",
                        )
                        SettingsRowDivider()
                        SettingsNavRow(
                            icon = Icons.Filled.Info,
                            iconTint = verde.accent,
                            title = "About VerdeChat",
                            subtitle = "Version ${BuildConfig.VERSION_NAME} • By Subhajit Roy",
                            onClick = { showAboutUs = true },
                            testTag = "settings_about_us_item",
                        )
                        SettingsRowDivider()
                        SettingsNavRow(
                            icon = Icons.Filled.PrivacyTip,
                            iconTint = verde.textSecondary,
                            title = "Privacy Policy",
                            subtitle = "Data protection & security",
                            onClick = { showPrivacyPolicy = true },
                            testTag = "settings_privacy_policy_item",
                        )
                        SettingsRowDivider()
                        SettingsNavRow(
                            icon = Icons.Filled.Gavel,
                            iconTint = verde.textSecondary,
                            title = "Terms & Conditions",
                            subtitle = "Usage & community guidelines",
                            onClick = { showTerms = true },
                            testTag = "settings_terms_item",
                        )
                        SettingsRowDivider()
                        SettingsNavRow(
                            icon = Icons.Filled.VerifiedUser,
                            iconTint = verde.textSecondary,
                            title = "Legal & Trademark Notice",
                            subtitle = "Independent app disclaimer & IP notices",
                            onClick = { showTrademarkNotice = true },
                            testTag = "settings_trademark_notice_item",
                        )
                        SettingsRowDivider()
                        SettingsNavRow(
                            icon = Icons.Filled.Code,
                            iconTint = verde.textSecondary,
                            title = "Open-Source Notices",
                            subtitle = "Third-party libraries & service credits",
                            onClick = { showOpenSourceNotices = true },
                            testTag = "settings_oss_notices_item",
                        )
                    }
                    Text(
                        text = VerdeLegalDocs.INDEPENDENT_DISCLAIMER_SHORT,
                        style = MaterialTheme.typography.labelSmall,
                        color = verde.textSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }

                if (showAboutUs) {
                    AlertDialog(
                        onDismissRequest = { showAboutUs = false },
                        icon = {
                            Surface(
                                color = verde.accent.copy(alpha = 0.14f),
                                shape = CircleShape,
                                modifier = Modifier.size(52.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Info,
                                        contentDescription = null,
                                        tint = verde.accent,
                                        modifier = Modifier.size(28.dp),
                                    )
                                }
                            }
                        },
                        title = {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("VerdeChat", fontWeight = FontWeight.Bold)
                                Text(
                                    text = "Version ${BuildConfig.VERSION_NAME}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = verde.textSecondary,
                                )
                            }
                        },
                        text = {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.verticalScroll(rememberScrollState()),
                            ) {
                                Surface(
                                    color = verde.accent.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                        modifier = Modifier.padding(12.dp),
                                    ) {
                                        Text(
                                            text = "Designed and developed by Subhajit Roy",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = verde.accent,
                                        )
                                        Text(
                                            text = "AI trained by sub_terra",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = verde.textPrimary.copy(alpha = 0.85f),
                                        )
                                    }
                                }
                                Text(
                                    text = "VerdeChat is a modern messaging, voice, video calling, and community app crafted for fast, expressive, and reliable conversations.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = verde.textPrimary,
                                )
                                Text(
                                    text = "Share voice notes with live waveforms, rich media, animated GIFs and keyboard stickers, music-powered statuses, polls, communities, and crystal-clear calls in one cohesive experience.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = verde.textSecondary,
                                )
                                Text(
                                    text = VerdeLegalDocs.INDEPENDENT_DISCLAIMER_SHORT,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = verde.textSecondary,
                                )
                            }
                        },
                        confirmButton = {
                            TextButton(
                                onClick = { showAboutUs = false },
                                modifier = Modifier.testTag("about_us_close_button"),
                            ) { Text("Close") }
                        },
                    )
                }

                if (showPrivacyPolicy) {
                    VerdeLegalDocumentDialog(
                        title = "Privacy Policy",
                        subtitle = "Last updated: ${VerdeLegalDocs.EFFECTIVE_DATE}",
                        sections = VerdeLegalDocs.privacyPolicySections,
                        onDismiss = { showPrivacyPolicy = false },
                    )
                }

                if (showTerms) {
                    VerdeLegalDocumentDialog(
                        title = "Terms & Conditions",
                        subtitle = "Effective: ${VerdeLegalDocs.EFFECTIVE_DATE}",
                        sections = VerdeLegalDocs.termsSections,
                        onDismiss = { showTerms = false },
                    )
                }

                if (showTrademarkNotice) {
                    VerdeLegalDocumentDialog(
                        title = "Legal & Trademark Notice",
                        subtitle = "Updated: ${VerdeLegalDocs.EFFECTIVE_DATE}",
                        sections = VerdeLegalDocs.trademarkDisclaimerSections,
                        onDismiss = { showTrademarkNotice = false },
                    )
                }

                if (showOpenSourceNotices) {
                    VerdeLegalDocumentDialog(
                        title = "Open-Source Notices",
                        subtitle = "Third-party libraries & services",
                        sections = VerdeLegalDocs.openSourceNoticesSections,
                        onDismiss = { showOpenSourceNotices = false },
                    )
                }
            }

            item(key = "sign_out") {
                Spacer(Modifier.height(4.dp))
                Surface(
                    color = cardBg,
                    shape = RoundedCornerShape(16.dp),
                    tonalElevation = 0.dp,
                    shadowElevation = if (verde.isDark) 0.dp else 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSignOut() }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("sign_out_button"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Text(
                            text = "Sign out",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = cardBg,
                    shape = RoundedCornerShape(16.dp),
                    tonalElevation = 0.dp,
                    shadowElevation = if (verde.isDark) 0.dp else 1.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                deleteConfirmText = ""
                                deleteAccountError = null
                                showDeleteAccountDialog = true
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("delete_account_button"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteForever,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Delete account",
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Permanently remove your profile & saved data",
                                color = verde.textSecondary,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "VerdeChat v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelSmall,
                    color = verde.textSecondary.copy(alpha = 0.7f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
        }
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = {
                if (!isDeletingAccount) showDeleteAccountDialog = false
            },
            title = {
                Text(
                    text = "Delete account?",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "This permanently deletes your VerdeChat profile, call logs, scheduled messages, VerdeAI threads, saved snippets, and login account. This cannot be undone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = verde.textSecondary,
                    )
                    Text(
                        text = "Type DELETE below to confirm:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = verde.textPrimary,
                    )
                    OutlinedTextField(
                        value = deleteConfirmText,
                        onValueChange = { deleteConfirmText = it },
                        placeholder = { Text("DELETE") },
                        singleLine = true,
                        enabled = !isDeletingAccount,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_account_confirm_input"),
                    )
                    if (!deleteAccountError.isNullOrBlank()) {
                        Text(
                            text = deleteAccountError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        if (deleteAccountError.orEmpty().contains("sign out and sign back in", ignoreCase = true)) {
                            TextButton(
                                onClick = {
                                    showDeleteAccountDialog = false
                                    onSignOut()
                                },
                                modifier = Modifier.testTag("delete_account_reauth_signout_button"),
                            ) {
                                Text("Sign out now", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        isDeletingAccount = true
                        deleteAccountError = null
                        onDeleteAccount(
                            { err -> deleteAccountError = err },
                            { isDeletingAccount = false },
                        )
                    },
                    enabled = !isDeletingAccount && deleteConfirmText.trim().equals("DELETE", ignoreCase = true),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    modifier = Modifier.testTag("delete_account_confirm_button"),
                ) {
                    if (isDeletingAccount) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onError,
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Delete forever")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteAccountDialog = false },
                    enabled = !isDeletingAccount,
                ) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showAvatarSheet) {
        ModalBottomSheet(onDismissRequest = { showAvatarSheet = false }) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                Text(
                    text = "Profile photo",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                )
                ListItem(
                    headlineContent = { Text("Choose from Gallery") },
                    leadingContent = { Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = verde.accent) },
                    modifier = Modifier.clickable {
                        showAvatarSheet = false
                        avatarGalleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                )
                ListItem(
                    headlineContent = { Text("Take a Photo") },
                    leadingContent = { Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = verde.accent) },
                    modifier = Modifier.clickable {
                        showAvatarSheet = false
                        launchAvatarCamera()
                    },
                )
                ListItem(
                    headlineContent = { Text("Reset to default photo") },
                    leadingContent = { Icon(Icons.Filled.RestartAlt, contentDescription = null, tint = verde.textSecondary) },
                    modifier = Modifier.clickable {
                        showAvatarSheet = false
                        onUpdateCustomAvatar(null, true)
                    },
                )
            }
        }
    }

    pendingAvatarUri?.let { uri ->
        CircularAvatarCropDialog(
            uri = uri,
            onCancel = { pendingAvatarUri = null },
            onCropped = { dataUrl ->
                pendingAvatarUri = null
                onUpdateCustomAvatar(dataUrl, false)
            },
            onError = { msg ->
                pendingAvatarUri = null
                avatarError = msg
            },
        )
    }

    avatarError?.let { msg ->
        AlertDialog(
            onDismissRequest = { avatarError = null },
            title = { Text("Profile photo") },
            text = { Text(msg) },
            confirmButton = { TextButton(onClick = { avatarError = null }) { Text("OK") } },
        )
    }

    if (showProfileDialog) {
        var name by remember { mutableStateOf(userPrivate?.displayName ?: "") }
        var about by remember { mutableStateOf(userPrivate?.about ?: "") }
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text("Edit profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        UserAvatar(
                            name = name.ifBlank { "You" },
                            photoUrl = userPrivate?.photoUrl,
                            size = 54.dp,
                        )
                        OutlinedButton(
                            onClick = {
                                showProfileDialog = false
                                showAvatarSheet = true
                            },
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Change Photo")
                        }
                    }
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

    if (showFeedbackSheet) {
        FeedbackBottomSheet(
            myReports = myFeedbackReports,
            onDismiss = { showFeedbackSheet = false },
            onSubmit = onSubmitFeedback,
        )
    }

    if (showThemeStudio) {
        ThemeAndWallpaperDialog(
            chatTitle = null,
            initialTheme = themePreference,
            initialAccentId = accentColorId,
            initialWallpaperId = wallpaperId,
            initialHasChatOverride = false,
            initialCustomPhotoPath = customWallpaperPath,
            initialDimAlpha = wallpaperDimAlpha,
            initialLayoutStyleId = layoutStyleId,
            focusWallpaperOnly = themeStudioFocusWallpaper,
            onDismiss = { showThemeStudio = false },
            onApply = { theme, accent, wp, customPath, dim, _ ->
                onApplyThemeAndWallpaper(theme, accent, wp, customPath, dim)
            },
            onApplyLayoutStyle = onApplyLayoutStyle,
        )
    }

    if (showPinSetupDialog) {
        PinSetupDialog(
            title = if (appLockEnabled) "Set new 4-digit PIN" else "Set 4-digit PIN",
            onDismiss = { showPinSetupDialog = false },
            onPinConfirmed = { newPin ->
                showPinSetupDialog = false
                onSetAppLockPin(newPin)
            },
        )
    }

    if (showDisablePinVerifyDialog) {
        PinVerifyDialog(
            title = "Disable app lock",
            storedPinHash = appLockPinHash,
            onDismiss = { showDisablePinVerifyDialog = false },
            onVerified = {
                showDisablePinVerifyDialog = false
                onDisableAppLock()
            },
        )
    }

    if (showChangePinVerifyDialog) {
        PinVerifyDialog(
            title = "Enter current PIN",
            storedPinHash = appLockPinHash,
            onDismiss = { showChangePinVerifyDialog = false },
            onVerified = {
                showChangePinVerifyDialog = false
                showPinSetupDialog = true
            },
        )
    }

    if (showLastSeenDialog) {
        LastSeenPrivacyDialog(
            initialLastSeen = userPrivate?.lastSeenVisibility ?: "EVERYONE",
            initialOnline = userPrivate?.onlineVisibility ?: "EVERYONE",
            onDismiss = { showLastSeenDialog = false },
            onSave = { lastSeen, online ->
                showLastSeenDialog = false
                onUpdatePrivacyVisibility(lastSeen, online)
            },
        )
    }

    if (showBlockedContactsDialog) {
        BlockedContactsDialog(
            currentUserId = userPrivate?.userId.orEmpty(),
            blockedUids = userPrivate?.blockedUids ?: emptyList(),
            publicUsers = publicUsers,
            onDismiss = { showBlockedContactsDialog = false },
            onToggleBlock = onToggleBlockUser,
        )
    }

    if (showQrHandleDialog) {
        ProfileQrHandleDialog(
            displayName = userPrivate?.displayName?.ifBlank { "VerdeChat User" } ?: "VerdeChat User",
            handle = userHandle,
            photoUrl = userPrivate?.photoUrl,
            userId = userPrivate?.userId.orEmpty(),
            onCopyHandle = {
                clipboard.setText(AnnotatedString(userHandle))
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            },
            onShare = {
                val shareText = "Find me on VerdeChat as $userHandle (${userPrivate?.displayName ?: "VerdeChat User"})"
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareText)
                }
                context.startActivity(Intent.createChooser(intent, "Share VerdeChat profile"))
            },
            onDismiss = { showQrHandleDialog = false },
        )
    }
}

@Composable
private fun ProfileQrHandleDialog(
    displayName: String,
    handle: String,
    photoUrl: String?,
    userId: String,
    onCopyHandle: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit,
) {
    val verde = LocalVerdeColors.current
    var copied by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (verde.isDark) Color(0xFF13191D) else MaterialTheme.colorScheme.surface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.QrCode2,
                    contentDescription = null,
                    tint = verde.brandGreen,
                )
                Text("My VerdeChat card", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Surface(
                    color = if (verde.isDark) Color(0xFF1A2226) else Color(0xFFF6F8FA),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                    ) {
                        UserAvatar(
                            name = displayName,
                            photoUrl = photoUrl,
                            size = 54.dp,
                        )
                        Text(
                            text = displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = verde.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = handle,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = verde.brandGreen,
                        )
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .size(168.dp),
                        ) {
                            DeterministicQrCard(
                                seed = "$userId|$handle",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(14.dp),
                            )
                        }
                        Text(
                            text = "Share your handle or card so friends can find you on VerdeChat",
                            style = MaterialTheme.typography.labelSmall,
                            color = verde.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedButton(
                        onClick = {
                            onCopyHandle()
                            copied = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("qr_copy_handle_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (copied) "Copied" else "Copy")
                    }
                    Button(
                        onClick = onShare,
                        colors = ButtonDefaults.buttonColors(containerColor = verde.brandGreen),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("qr_share_profile_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = null,
                            tint = if (verde.isDark) Color(0xFF0B1014) else Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Share",
                            color = if (verde.isDark) Color(0xFF0B1014) else Color.White,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("qr_dialog_close_button"),
            ) {
                Text("Done", color = verde.brandGreen)
            }
        },
    )
}

@Composable
private fun DeterministicQrCard(
    seed: String,
    modifier: Modifier = Modifier,
) {
    val gridSize = 21
    val matrix = remember(seed) {
        val hash = seed.hashCode().toLong()
        Array(gridSize) { r ->
            BooleanArray(gridSize) { c ->
                val inTopLeft = r < 7 && c < 7
                val inTopRight = r < 7 && c >= gridSize - 7
                val inBottomLeft = r >= gridSize - 7 && c < 7
                when {
                    inTopLeft || inTopRight || inBottomLeft -> {
                        val lr = if (inBottomLeft) r - (gridSize - 7) else r
                        val lc = if (inTopRight) c - (gridSize - 7) else c
                        lr == 0 || lr == 6 || lc == 0 || lc == 6 || (lr in 2..4 && lc in 2..4)
                    }
                    r in 8..12 && c in 8..12 -> false // Center mark cutout
                    else -> {
                        val mixed = ((r * 73856093L) xor (c * 19349663L) xor (hash * 83492791L))
                        (mixed and 3L) != 0L && ((mixed shr 3) and 1L) == 1L
                    }
                }
            }
        }
    }

    Canvas(modifier = modifier) {
        val cell = size.width / gridSize
        val darkColor = Color(0xFF0B1014)
        for (r in 0 until gridSize) {
            for (c in 0 until gridSize) {
                if (matrix[r][c]) {
                    drawRoundRect(
                        color = darkColor,
                        topLeft = Offset(c * cell, r * cell),
                        size = Size(cell * 0.92f, cell * 0.92f),
                        cornerRadius = CornerRadius(cell * 0.18f, cell * 0.18f),
                    )
                }
            }
        }
        // Center VerdeChat brand emblem dot
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(
            color = Color(0xFF21C063),
            radius = cell * 1.9f,
            center = center,
        )
        drawCircle(
            color = Color.White,
            radius = cell * 0.85f,
            center = center,
        )
    }
}

@Composable
private fun LastSeenPrivacyDialog(
    initialLastSeen: String,
    initialOnline: String,
    onDismiss: () -> Unit,
    onSave: (lastSeen: String, online: String) -> Unit,
) {
    val verde = LocalVerdeColors.current
    val haptic = LocalHapticFeedback.current
    var selectedLastSeen by remember { mutableStateOf(initialLastSeen) }
    var selectedOnline by remember { mutableStateOf(initialOnline) }

    val lastSeenChoices = listOf(
        "EVERYONE" to "Everyone",
        "CONTACTS" to "My contacts",
        "NOBODY" to "Nobody",
    )
    val onlineChoices = listOf(
        "EVERYONE" to "Everyone",
        "SAME_AS_LAST_SEEN" to "Same as last seen",
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Last seen & online", fontWeight = FontWeight.SemiBold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Who can see my last seen",
                    style = MaterialTheme.typography.labelLarge,
                    color = verde.accent,
                    fontWeight = FontWeight.SemiBold,
                )
                lastSeenChoices.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedLastSeen = value
                            }
                            .padding(vertical = 4.dp)
                            .testTag("last_seen_option_${value.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = selectedLastSeen == value,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedLastSeen = value
                            },
                            colors = RadioButtonDefaults.colors(selectedColor = verde.accent),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
                HorizontalDivider(color = verde.divider, modifier = Modifier.padding(vertical = 6.dp))
                Text(
                    text = "Who can see when I'm online",
                    style = MaterialTheme.typography.labelLarge,
                    color = verde.accent,
                    fontWeight = FontWeight.SemiBold,
                )
                onlineChoices.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedOnline = value
                            }
                            .padding(vertical = 4.dp)
                            .testTag("online_option_${value.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = selectedOnline == value,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedOnline = value
                            },
                            colors = RadioButtonDefaults.colors(selectedColor = verde.accent),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSave(selectedLastSeen, selectedOnline)
                },
                colors = ButtonDefaults.buttonColors(containerColor = verde.accent),
                modifier = Modifier.testTag("last_seen_save_button"),
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
private fun BlockedContactsDialog(
    currentUserId: String,
    blockedUids: List<String>,
    publicUsers: List<UserPublic>,
    onDismiss: () -> Unit,
    onToggleBlock: (targetUid: String, displayName: String, block: Boolean) -> Unit,
) {
    val verde = LocalVerdeColors.current
    val haptic = LocalHapticFeedback.current
    var showAddPicker by remember { mutableStateOf(false) }

    val blockedUsers = remember(blockedUids, publicUsers) {
        blockedUids.map { uid ->
            publicUsers.firstOrNull { it.userId == uid } ?: UserPublic(userId = uid, displayName = "Contact")
        }
    }
    val availableToBlock = remember(blockedUids, publicUsers, currentUserId) {
        publicUsers.filter { it.userId != currentUserId && it.userId !in blockedUids }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (showAddPicker) "Block a contact" else "Blocked contacts",
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (showAddPicker) {
                    if (availableToBlock.isEmpty()) {
                        Text(
                            text = "No other contacts available to block.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = verde.textSecondary,
                        )
                    } else {
                        LazyColumn(modifier = Modifier.height(260.dp)) {
                            items(availableToBlock, key = { it.userId }) { user ->
                                ListItem(
                                    headlineContent = { Text(user.displayName, fontWeight = FontWeight.Medium) },
                                    leadingContent = {
                                        UserAvatar(name = user.displayName, photoUrl = user.photoUrl, size = 40.dp)
                                    },
                                    trailingContent = {
                                        TextButton(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onToggleBlock(user.userId, user.displayName, true)
                                                showAddPicker = false
                                            },
                                            modifier = Modifier.testTag("block_contact_${user.userId}"),
                                        ) {
                                            Text("Block", color = MaterialTheme.colorScheme.error)
                                        }
                                    },
                                )
                            }
                        }
                    }
                } else {
                    if (blockedUsers.isEmpty()) {
                        Text(
                            text = "Blocked contacts cannot send you direct messages or call you.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = verde.textSecondary,
                        )
                    } else {
                        LazyColumn(modifier = Modifier.height(260.dp)) {
                            items(blockedUsers, key = { it.userId }) { user ->
                                ListItem(
                                    headlineContent = { Text(user.displayName, fontWeight = FontWeight.Medium) },
                                    leadingContent = {
                                        UserAvatar(name = user.displayName, photoUrl = user.photoUrl, size = 40.dp)
                                    },
                                    trailingContent = {
                                        TextButton(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                onToggleBlock(user.userId, user.displayName, false)
                                            },
                                            modifier = Modifier.testTag("unblock_contact_${user.userId}"),
                                        ) {
                                            Text("Unblock", color = verde.accent)
                                        }
                                    },
                                )
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { showAddPicker = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("blocked_contacts_add_button"),
                    ) {
                        Icon(Icons.Filled.Block, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add contact to block list")
                    }
                }
            }
        },
        confirmButton = {
            if (showAddPicker) {
                TextButton(onClick = { showAddPicker = false }) { Text("Back") }
            } else {
                TextButton(onClick = onDismiss) { Text("Done") }
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StarredMessagesScreen(
    starredMessages: List<ChatMessage>,
    chats: List<com.example.data.ChatThread> = emptyList(),
    currentUserId: String = "",
    onBack: () -> Unit,
    onOpenChat: (String) -> Unit,
    onOpenChatAtMessage: (chatId: String, messageId: String) -> Unit = { cid, _ -> onOpenChat(cid) },
    onUnstarMessage: (String, ChatMessage) -> Unit = { _, _ -> },
) {
    BackHandler(onBack = onBack)
    val verde = LocalVerdeColors.current
    val haptic = LocalHapticFeedback.current
    var filterQuery by remember { mutableStateOf("") }
    var searchOpen by remember { mutableStateOf(false) }
    val chatNameById = remember(chats, currentUserId) {
        chats.associate { it.id to it.resolveDisplayName(currentUserId) }
    }
    val visibleStarred = remember(starredMessages, filterQuery, chatNameById) {
        val q = filterQuery.trim().lowercase()
        if (q.isEmpty()) starredMessages
        else starredMessages.filter { msg ->
            val chatTitle = chatNameById[msg.chatId].orEmpty()
            msg.text.lowercase().contains(q) ||
                msg.senderName.lowercase().contains(q) ||
                chatTitle.lowercase().contains(q) ||
                msg.pollQuestion?.lowercase()?.contains(q) == true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = verde.topBarContainer,
                    titleContentColor = verde.topBarContent,
                    navigationIconContentColor = verde.topBarContent,
                    actionIconContentColor = verde.topBarContent,
                ),
                navigationIcon = {
                    IconButton(onClick = {
                        if (searchOpen) {
                            searchOpen = false
                            filterQuery = ""
                        } else {
                            onBack()
                        }
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    if (searchOpen) {
                        OutlinedTextField(
                            value = filterQuery,
                            onValueChange = { filterQuery = it },
                            placeholder = { Text("Search starred messages") },
                            singleLine = true,
                            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = verde.composerBackground,
                                unfocusedContainerColor = verde.composerBackground,
                                focusedTextColor = verde.textPrimary,
                                unfocusedTextColor = verde.textPrimary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("starred_search_input"),
                        )
                    } else {
                        Column {
                            Text("Starred messages", fontWeight = FontWeight.SemiBold)
                            if (starredMessages.isNotEmpty()) {
                                Text(
                                    text = "${starredMessages.size} saved",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = verde.topBarSecondaryContent,
                                )
                            }
                        }
                    }
                },
                actions = {
                    if (searchOpen) {
                        if (filterQuery.isNotEmpty()) {
                            IconButton(onClick = { filterQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    } else if (starredMessages.isNotEmpty()) {
                        IconButton(
                            onClick = { searchOpen = true },
                            modifier = Modifier.testTag("starred_search_button"),
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = "Search starred messages")
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        if (visibleStarred.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = if (filterQuery.isNotBlank()) Icons.Filled.Search else Icons.Filled.Star,
                    contentDescription = null,
                    tint = verde.accent.copy(alpha = 0.6f),
                    modifier = Modifier.size(44.dp),
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (filterQuery.isNotBlank()) "No matching starred messages" else "No starred messages",
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (filterQuery.isNotBlank()) {
                        "Try a different keyword, sender name, or chat name."
                    } else {
                        "Long-press any message in a chat and tap the star icon to save it here."
                    },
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
                items(visibleStarred, key = { "${it.chatId}_${it.id}" }) { msg ->
                    val chatTitle = chatNameById[msg.chatId] ?: "Chat"
                    val previewText = when (com.example.data.MessageType.fromRaw(msg.messageType)) {
                        com.example.data.MessageType.IMAGE -> if (msg.text.isBlank()) "Photo" else "Photo: ${msg.text}"
                        com.example.data.MessageType.VIDEO -> if (msg.text.isBlank()) "Video" else "Video: ${msg.text}"
                        com.example.data.MessageType.AUDIO -> "Voice message (${msg.mediaDurationSec ?: 0}s)"
                        com.example.data.MessageType.DOCUMENT -> "Document: ${msg.text}"
                        com.example.data.MessageType.POLL -> "Poll: ${msg.pollQuestion.orEmpty()}"
                        com.example.data.MessageType.LOCATION -> "Location: ${msg.locationName.orEmpty()}"
                        else -> msg.text.ifBlank { msg.messageType }
                    }
                    ListItem(
                        headlineContent = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(msg.senderName, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                Text(
                                    text = "• $chatTitle",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = verde.accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        },
                        supportingContent = {
                            Text(
                                text = previewText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                color = verde.textSecondary,
                            )
                        },
                        trailingContent = {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = TimestampFormatter.formatChatListTime(msg.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = verde.textSecondary,
                                )
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onUnstarMessage(msg.chatId, msg)
                                    },
                                    modifier = Modifier.testTag("unstar_msg_${msg.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = "Remove star",
                                        tint = verde.accent,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        },
                        modifier = Modifier
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenChatAtMessage(msg.chatId, msg.id)
                            }
                            .testTag("starred_item_${msg.id}"),
                    )
                    HorizontalDivider(color = verde.divider, thickness = 0.5.dp)
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    val verde = LocalVerdeColors.current
    Text(
        text = if (verde.isDark) title else title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Medium,
        color = if (verde.isDark) verde.textSecondary else verde.accent,
        modifier = Modifier.padding(start = 16.dp, top = 14.dp, bottom = 6.dp),
    )
}

@Composable
private fun SettingsGroupCard(
    cardBg: Color,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val verde = LocalVerdeColors.current
    Surface(
        color = cardBg,
        shape = RoundedCornerShape(if (verde.isDark) 0.dp else 16.dp),
        tonalElevation = 0.dp,
        shadowElevation = if (verde.isDark) 0.dp else 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
private fun SettingsRowDivider() {
    val verde = LocalVerdeColors.current
    HorizontalDivider(
        color = verde.divider.copy(alpha = if (verde.isDark) 0.55f else 0.65f),
        thickness = 0.5.dp,
        modifier = Modifier.padding(start = 60.dp, end = 16.dp),
    )
}

@Composable
private fun SettingsNavRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    showChevron: Boolean = true,
    trailingBadgeText: String? = null,
    trailingBadgeTint: Color = iconTint,
    solidBadge: Boolean = false,
    onClick: () -> Unit,
    testTag: String,
) {
    val verde = LocalVerdeColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = showChevron || trailingBadgeText != null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (verde.isDark) {
            Box(
                modifier = Modifier.size(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color(0xFF8D9599),
                    modifier = Modifier.size(23.dp),
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(Modifier.width(if (verde.isDark) 16.dp else 14.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (verde.isDark) FontWeight.Normal else FontWeight.Medium,
                fontSize = 16.sp,
                color = verde.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = verde.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (trailingBadgeText != null) {
            Spacer(Modifier.width(8.dp))
            Surface(
                color = if (solidBadge) trailingBadgeTint else trailingBadgeTint.copy(alpha = 0.15f),
                shape = CircleShape,
            ) {
                Text(
                    text = trailingBadgeText,
                    color = if (solidBadge) Color.White else trailingBadgeTint,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                )
            }
        }
        if (showChevron && !verde.isDark) {
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = verde.textSecondary.copy(alpha = 0.55f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchTestTag: String,
) {
    val verde = LocalVerdeColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (verde.isDark) {
            Box(
                modifier = Modifier.size(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color(0xFF8D9599),
                    modifier = Modifier.size(23.dp),
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Spacer(Modifier.width(if (verde.isDark) 16.dp else 14.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (verde.isDark) FontWeight.Normal else FontWeight.Medium,
                fontSize = 16.sp,
                color = verde.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = verde.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = androidx.compose.material3.SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF0B1014),
                checkedTrackColor = verde.brandGreen,
            ),
            modifier = Modifier.testTag(switchTestTag),
        )
    }
}
