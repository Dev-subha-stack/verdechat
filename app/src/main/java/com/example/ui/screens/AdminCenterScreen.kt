package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GifBox
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdminOverviewStats
import com.example.data.AnnouncementSeverity
import com.example.data.Channel
import com.example.data.ChannelPost
import com.example.data.FeatureFlagsConfig
import com.example.data.FeedbackReport
import com.example.data.FeedbackStatus
import com.example.data.SystemStatusConfig
import com.example.data.UiState
import com.example.data.VERDE_ADMIN_EMAIL
import com.example.ui.components.SystemAnnouncementBanner
import com.example.ui.components.TimestampFormatter
import com.example.ui.theme.LocalVerdeColors
import java.util.UUID

private enum class AdminTab(val label: String) {
    OVERVIEW("Overview"),
    CONTROLS("Controls"),
    REPORTS("Reports"),
    CHANNELS("Channels"),
    APP_AI("App & AI"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminCenterScreen(
    overviewStatsState: UiState<AdminOverviewStats>,
    systemStatus: SystemStatusConfig,
    featureFlags: FeatureFlagsConfig,
    reports: List<FeedbackReport>,
    channelsState: UiState<List<Channel>>,
    onRefreshStats: () -> Unit,
    onSaveSystemStatus: (SystemStatusConfig, (Boolean) -> Unit) -> Unit,
    onSaveFeatureFlags: (FeatureFlagsConfig, (Boolean) -> Unit) -> Unit,
    onUpdateReportStatus: (String, FeedbackStatus, String?) -> Unit,
    onDeleteReport: (String) -> Unit,
    onObserveChannelPosts: @Composable (String) -> UiState<List<ChannelPost>>,
    onDeleteChannelPost: (String, String) -> Unit,
    onDeleteChannel: (String, String) -> Unit,
    onOpenPublishUpdate: () -> Unit,
    onOpenAiKnowledge: () -> Unit,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val verde = LocalVerdeColors.current
    var selectedTab by remember { mutableStateOf(AdminTab.OVERVIEW) }
    val openReportCount = remember(reports) {
        reports.count { FeedbackStatus.fromRaw(it.status) == FeedbackStatus.OPEN }
    }

    LaunchedEffect(Unit) {
        onRefreshStats()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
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
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("admin_center_back_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    title = {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = verde.brandGreen,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Admin Center", fontWeight = FontWeight.SemiBold)
                            }
                            Text(
                                text = "Privacy-first • $VERDE_ADMIN_EMAIL",
                                style = MaterialTheme.typography.labelSmall,
                                color = verde.topBarContent.copy(alpha = 0.75f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    actions = {
                        if (selectedTab == AdminTab.OVERVIEW) {
                            IconButton(
                                onClick = onRefreshStats,
                                modifier = Modifier.testTag("admin_refresh_stats_button"),
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = "Refresh stats")
                            }
                        }
                    },
                )
                ScrollableTabRow(
                    selectedTabIndex = selectedTab.ordinal,
                    containerColor = verde.topBarContainer,
                    contentColor = verde.topBarContent,
                    edgePadding = 12.dp,
                    indicator = { tabPositions ->
                        if (selectedTab.ordinal < tabPositions.size) {
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab.ordinal]),
                                color = verde.brandGreen,
                            )
                        }
                    },
                    divider = { HorizontalDivider(color = verde.divider, thickness = 0.5.dp) },
                ) {
                    AdminTab.entries.forEach { tab ->
                        val badgeSuffix = if (tab == AdminTab.REPORTS && openReportCount > 0) " ($openReportCount)" else ""
                        Tab(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            selectedContentColor = verde.brandGreen,
                            unselectedContentColor = verde.textSecondary,
                            text = {
                                Text(
                                    text = "${tab.label}$badgeSuffix",
                                    fontWeight = if (selectedTab == tab) FontWeight.SemiBold else FontWeight.Medium,
                                )
                            },
                            modifier = Modifier.testTag("admin_tab_${tab.name.lowercase()}"),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (selectedTab) {
                AdminTab.OVERVIEW -> AdminOverviewTab(
                    statsState = overviewStatsState,
                    systemStatus = systemStatus,
                    featureFlags = featureFlags,
                    onRefresh = onRefreshStats,
                    onJumpToTab = { selectedTab = it },
                )
                AdminTab.CONTROLS -> AdminControlsTab(
                    systemStatus = systemStatus,
                    featureFlags = featureFlags,
                    onSaveSystemStatus = onSaveSystemStatus,
                    onSaveFeatureFlags = onSaveFeatureFlags,
                )
                AdminTab.REPORTS -> AdminReportsContent(
                    reports = reports,
                    onUpdateStatus = onUpdateReportStatus,
                    onDeleteReport = onDeleteReport,
                    modifier = Modifier.fillMaxSize(),
                )
                AdminTab.CHANNELS -> AdminChannelsTab(
                    channelsState = channelsState,
                    onObserveChannelPosts = onObserveChannelPosts,
                    onDeleteChannelPost = onDeleteChannelPost,
                    onDeleteChannel = onDeleteChannel,
                )
                AdminTab.APP_AI -> AdminAppAndAiTab(
                    onOpenPublishUpdate = onOpenPublishUpdate,
                    onOpenAiKnowledge = onOpenAiKnowledge,
                )
            }
        }
    }
}

@Composable
private fun AdminOverviewTab(
    statsState: UiState<AdminOverviewStats>,
    systemStatus: SystemStatusConfig,
    featureFlags: FeatureFlagsConfig,
    onRefresh: () -> Unit,
    onJumpToTab: (AdminTab) -> Unit,
) {
    val verde = LocalVerdeColors.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "privacy_card") {
            PrivacyGuaranteeBanner()
        }

        item(key = "live_status") {
            AdminSectionCard(title = "Live app status") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatusPill(
                        label = if (systemStatus.maintenanceEnabled) "Maintenance ON" else "App Online",
                        tint = if (systemStatus.maintenanceEnabled) Color(0xFFF59E0B) else verde.brandGreen,
                        onClick = { onJumpToTab(AdminTab.CONTROLS) },
                    )
                    StatusPill(
                        label = if (systemStatus.announcementEnabled) "Banner Live" else "No Banner",
                        tint = if (systemStatus.announcementEnabled) Color(0xFF53BDEB) else verde.textSecondary,
                        onClick = { onJumpToTab(AdminTab.CONTROLS) },
                    )
                    StatusPill(
                        label = "Features ${featureFlags.enabledCount}/${FeatureFlagsConfig.TOTAL_FLAGS}",
                        tint = verde.brandGreen,
                        onClick = { onJumpToTab(AdminTab.CONTROLS) },
                    )
                }
            }
        }

        item(key = "aggregate_counts") {
            when (statsState) {
                is UiState.Loading -> {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(24.dp),
                        ) {
                            CircularProgressIndicator(
                                color = verde.brandGreen,
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Loading anonymous counts...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = verde.textSecondary,
                            )
                        }
                    }
                }
                is UiState.Error -> {
                    AdminSectionCard(title = "Anonymous counts") {
                        Text(
                            text = statsState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = onRefresh) {
                            Text("Retry")
                        }
                    }
                }
                is UiState.Success -> {
                    val s = statsState.data
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatTile(
                                label = "Discoverable users",
                                value = s.discoverableUserCount.toString(),
                                icon = Icons.Filled.Groups,
                                tint = verde.brandGreen,
                                modifier = Modifier.weight(1f),
                            )
                            StatTile(
                                label = "Public channels",
                                value = s.publicChannelCount.toString(),
                                icon = Icons.Filled.Forum,
                                tint = Color(0xFF53BDEB),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatTile(
                                label = "Open reports",
                                value = s.openReports.toString(),
                                icon = Icons.Filled.Feedback,
                                tint = Color(0xFFE53935),
                                modifier = Modifier.weight(1f),
                            )
                            StatTile(
                                label = "In review",
                                value = s.inReviewReports.toString(),
                                icon = Icons.Filled.Tune,
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatTile(
                                label = "Resolved reports",
                                value = s.resolvedReports.toString(),
                                icon = Icons.Filled.NewReleases,
                                tint = verde.brandGreen,
                                modifier = Modifier.weight(1f),
                            )
                            StatTile(
                                label = "Total reports",
                                value = s.totalReports.toString(),
                                icon = Icons.Filled.Campaign,
                                tint = verde.textSecondary,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (s.lastRefreshedAtMs > 0L) {
                            Text(
                                text = "Server-side aggregate counts only • Zero personal data read",
                                style = MaterialTheme.typography.labelSmall,
                                color = verde.textSecondary,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminControlsTab(
    systemStatus: SystemStatusConfig,
    featureFlags: FeatureFlagsConfig,
    onSaveSystemStatus: (SystemStatusConfig, (Boolean) -> Unit) -> Unit,
    onSaveFeatureFlags: (FeatureFlagsConfig, (Boolean) -> Unit) -> Unit,
) {
    val verde = LocalVerdeColors.current
    val haptic = LocalHapticFeedback.current

    var bannerEnabled by remember(systemStatus) { mutableStateOf(systemStatus.announcementEnabled) }
    var bannerTitle by remember(systemStatus) { mutableStateOf(systemStatus.announcementTitle) }
    var bannerBody by remember(systemStatus) { mutableStateOf(systemStatus.announcementBody) }
    var bannerSeverity by remember(systemStatus) { mutableStateOf(AnnouncementSeverity.fromRaw(systemStatus.announcementSeverity)) }

    var maintEnabled by remember(systemStatus) { mutableStateOf(systemStatus.maintenanceEnabled) }
    var maintTitle by remember(systemStatus) { mutableStateOf(systemStatus.maintenanceTitle) }
    var maintMessage by remember(systemStatus) { mutableStateOf(systemStatus.maintenanceMessage) }
    var showMaintConfirm by remember { mutableStateOf(false) }
    var isSavingStatus by remember { mutableStateOf(false) }
    var isSavingFlags by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "announcement_editor") {
            AdminSectionCard(title = "Global announcement banner") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Show banner to all users",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = verde.textPrimary,
                        )
                        Text(
                            text = "Users can dismiss it locally; publishing a new banner shows it again.",
                            style = MaterialTheme.typography.labelSmall,
                            color = verde.textSecondary,
                        )
                    }
                    Switch(
                        checked = bannerEnabled,
                        onCheckedChange = { bannerEnabled = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = verde.brandGreen),
                        modifier = Modifier.testTag("admin_banner_enabled_switch"),
                    )
                }

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AnnouncementSeverity.entries.forEach { sev ->
                        FilterChip(
                            selected = bannerSeverity == sev,
                            onClick = { bannerSeverity = sev },
                            label = { Text(sev.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = verde.brandGreen.copy(alpha = 0.18f),
                                selectedLabelColor = verde.brandGreen,
                            ),
                            modifier = Modifier.testTag("admin_banner_sev_${sev.name.lowercase()}"),
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = bannerTitle,
                    onValueChange = { if (it.length <= 80) bannerTitle = it },
                    label = { Text("Banner title (${bannerTitle.length}/80)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_banner_title_input"),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = bannerBody,
                    onValueChange = { if (it.length <= 280) bannerBody = it },
                    label = { Text("Message (${bannerBody.length}/280)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_banner_body_input"),
                )

                if (bannerTitle.isNotBlank() || bannerBody.isNotBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Preview",
                        style = MaterialTheme.typography.labelSmall,
                        color = verde.textSecondary,
                    )
                    SystemAnnouncementBanner(
                        config = SystemStatusConfig(
                            announcementEnabled = true,
                            announcementId = "preview",
                            announcementTitle = bannerTitle,
                            announcementBody = bannerBody,
                            announcementSeverity = bannerSeverity.name,
                        ),
                        dismissedId = null,
                        onDismiss = {},
                        forceVisibleForPreview = true,
                    )
                }

                Spacer(Modifier.height(12.dp))
                Button(
                    enabled = !isSavingStatus && (!bannerEnabled || bannerTitle.isNotBlank() || bannerBody.isNotBlank()),
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        isSavingStatus = true
                        val newId = if (bannerEnabled) "ann_${UUID.randomUUID().toString().take(8)}" else systemStatus.announcementId
                        onSaveSystemStatus(
                            systemStatus.copy(
                                announcementEnabled = bannerEnabled,
                                announcementId = newId,
                                announcementTitle = bannerTitle.trim(),
                                announcementBody = bannerBody.trim(),
                                announcementSeverity = bannerSeverity.name,
                                maintenanceEnabled = maintEnabled,
                                maintenanceTitle = maintTitle.trim(),
                                maintenanceMessage = maintMessage.trim(),
                            )
                        ) { isSavingStatus = false }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = verde.brandGreen,
                        contentColor = Color(0xFF0B1014),
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_publish_banner_button"),
                ) {
                    Text(
                        text = if (bannerEnabled) "Publish banner" else "Save banner off",
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        item(key = "maintenance_editor") {
            AdminSectionCard(title = "Maintenance mode") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Lock app for regular users",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = verde.textPrimary,
                        )
                        Text(
                            text = "Admin keeps access so you can turn maintenance off anytime.",
                            style = MaterialTheme.typography.labelSmall,
                            color = verde.textSecondary,
                        )
                    }
                    Switch(
                        checked = maintEnabled,
                        onCheckedChange = { wantOn ->
                            if (wantOn && !systemStatus.maintenanceEnabled) {
                                showMaintConfirm = true
                            } else {
                                maintEnabled = wantOn
                            }
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = Color(0xFFF59E0B)),
                        modifier = Modifier.testTag("admin_maintenance_switch"),
                    )
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = maintTitle,
                    onValueChange = { if (it.length <= 80) maintTitle = it },
                    label = { Text("Screen title") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_maintenance_title_input"),
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = maintMessage,
                    onValueChange = { if (it.length <= 280) maintMessage = it },
                    label = { Text("Message shown to users") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_maintenance_message_input"),
                )
                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    enabled = !isSavingStatus,
                    onClick = {
                        isSavingStatus = true
                        onSaveSystemStatus(
                            systemStatus.copy(
                                maintenanceEnabled = maintEnabled,
                                maintenanceTitle = maintTitle.trim(),
                                maintenanceMessage = maintMessage.trim(),
                            )
                        ) { isSavingStatus = false }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_save_maintenance_button"),
                ) {
                    Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Save maintenance settings")
                }
            }
        }

        item(key = "feature_flags_editor") {
            AdminSectionCard(title = "Feature switches") {
                Text(
                    text = "Pause individual features immediately for maintenance without shipping an update.",
                    style = MaterialTheme.typography.labelSmall,
                    color = verde.textSecondary,
                )
                Spacer(Modifier.height(8.dp))
                val applyFlags: (FeatureFlagsConfig) -> Unit = { updated ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    isSavingFlags = true
                    onSaveFeatureFlags(updated) { isSavingFlags = false }
                }
                FeatureFlagRow(
                    icon = Icons.Filled.AutoAwesome,
                    title = "VerdeAI Assistant",
                    checked = featureFlags.verdeAiEnabled,
                    enabled = !isSavingFlags,
                    onCheckedChange = { applyFlags(featureFlags.copy(verdeAiEnabled = it)) },
                    testTag = "admin_flag_verdeai",
                )
                FeatureFlagRow(
                    icon = Icons.Filled.Call,
                    title = "Voice & video calls",
                    checked = featureFlags.callsEnabled,
                    enabled = !isSavingFlags,
                    onCheckedChange = { applyFlags(featureFlags.copy(callsEnabled = it)) },
                    testTag = "admin_flag_calls",
                )
                FeatureFlagRow(
                    icon = Icons.Filled.DonutLarge,
                    title = "Status updates",
                    checked = featureFlags.statusesEnabled,
                    enabled = !isSavingFlags,
                    onCheckedChange = { applyFlags(featureFlags.copy(statusesEnabled = it)) },
                    testTag = "admin_flag_statuses",
                )
                FeatureFlagRow(
                    icon = Icons.Filled.Forum,
                    title = "Public channels",
                    checked = featureFlags.channelsEnabled,
                    enabled = !isSavingFlags,
                    onCheckedChange = { applyFlags(featureFlags.copy(channelsEnabled = it)) },
                    testTag = "admin_flag_channels",
                )
                FeatureFlagRow(
                    icon = Icons.Filled.GifBox,
                    title = "GIF picker & sending",
                    checked = featureFlags.gifsEnabled,
                    enabled = !isSavingFlags,
                    onCheckedChange = { applyFlags(featureFlags.copy(gifsEnabled = it)) },
                    testTag = "admin_flag_gifs",
                )
                FeatureFlagRow(
                    icon = Icons.Filled.StickyNote2,
                    title = "Stickers drawer & sending",
                    checked = featureFlags.stickersEnabled,
                    enabled = !isSavingFlags,
                    onCheckedChange = { applyFlags(featureFlags.copy(stickersEnabled = it)) },
                    testTag = "admin_flag_stickers",
                )
            }
        }
    }

    if (showMaintConfirm) {
        AlertDialog(
            onDismissRequest = { showMaintConfirm = false },
            title = { Text("Enable maintenance mode?") },
            text = {
                Text("Regular users will see the maintenance screen immediately until you turn it off. Your admin account will bypass the lock.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showMaintConfirm = false
                        maintEnabled = true
                        isSavingStatus = true
                        onSaveSystemStatus(
                            systemStatus.copy(
                                maintenanceEnabled = true,
                                maintenanceTitle = maintTitle.trim(),
                                maintenanceMessage = maintMessage.trim(),
                            )
                        ) { isSavingStatus = false }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFF59E0B),
                        contentColor = Color(0xFF0B1014),
                    ),
                    modifier = Modifier.testTag("admin_confirm_maintenance_button"),
                ) {
                    Text("Enable now", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showMaintConfirm = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminChannelsTab(
    channelsState: UiState<List<Channel>>,
    onObserveChannelPosts: @Composable (String) -> UiState<List<ChannelPost>>,
    onDeleteChannelPost: (String, String) -> Unit,
    onDeleteChannel: (String, String) -> Unit,
) {
    val verde = LocalVerdeColors.current
    var inspectingChannel by remember { mutableStateOf<Channel?>(null) }
    var deleteCandidate by remember { mutableStateOf<Channel?>(null) }

    when (channelsState) {
        is UiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = verde.brandGreen)
            }
        }
        is UiState.Error -> {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Text(channelsState.message, color = MaterialTheme.colorScheme.error)
            }
        }
        is UiState.Success -> {
            val channels = channelsState.data
            if (channels.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.Forum,
                            contentDescription = null,
                            tint = verde.textSecondary.copy(alpha = 0.5f),
                            modifier = Modifier.size(48.dp),
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "No public channels yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = verde.textSecondary,
                        )
                        Text(
                            text = "Only PUBLIC channels appear here. Private groups and DMs are never visible.",
                            style = MaterialTheme.typography.bodySmall,
                            color = verde.textSecondary,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item(key = "public_only_note") {
                        Text(
                            text = "Public channels only (${channels.size}) • Private groups and DMs are excluded.",
                            style = MaterialTheme.typography.labelSmall,
                            color = verde.textSecondary,
                        )
                    }
                    items(channels, key = { it.id }) { ch ->
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("admin_channel_card_${ch.id}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ch.name.ifBlank { "Untitled channel" },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${ch.followerCount} followers • Owner ${ch.ownerId.take(8)}…",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = verde.textSecondary,
                                        )
                                    }
                                    IconButton(
                                        onClick = { inspectingChannel = ch },
                                        modifier = Modifier.testTag("admin_inspect_channel_${ch.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Visibility,
                                            contentDescription = "Inspect public posts",
                                            tint = verde.textSecondary,
                                        )
                                    }
                                    IconButton(
                                        onClick = { deleteCandidate = ch },
                                        modifier = Modifier.testTag("admin_delete_channel_${ch.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = "Remove public channel",
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                                if (ch.description.isNotBlank()) {
                                    Text(
                                        text = ch.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = verde.textSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (ch.lastPostText.isNotBlank()) {
                                    Text(
                                        text = "Latest: ${ch.lastPostText}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = verde.textPrimary.copy(alpha = 0.8f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    inspectingChannel?.let { channel ->
        val postsState = onObserveChannelPosts(channel.id)
        ModalBottomSheet(
            onDismissRequest = { inspectingChannel = null },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
            ) {
                Text(
                    text = channel.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Public channel posts moderation",
                    style = MaterialTheme.typography.labelSmall,
                    color = verde.textSecondary,
                )
                Spacer(Modifier.height(12.dp))
                when (postsState) {
                    is UiState.Loading -> {
                        Box(
                            Modifier.fillMaxWidth().padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = verde.brandGreen)
                        }
                    }
                    is UiState.Error -> {
                        Text(postsState.message, color = MaterialTheme.colorScheme.error)
                    }
                    is UiState.Success -> {
                        if (postsState.data.isEmpty()) {
                            Text(
                                text = "No posts in this channel.",
                                color = verde.textSecondary,
                                modifier = Modifier.padding(vertical = 16.dp),
                            )
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                items(postsState.data, key = { it.id }) { post ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.background,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = post.text,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = verde.textPrimary,
                                                )
                                                Text(
                                                    text = TimestampFormatter.formatChatListTime(post.createdAt),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = verde.textSecondary,
                                                )
                                            }
                                            IconButton(
                                                onClick = { onDeleteChannelPost(channel.id, post.id) },
                                                modifier = Modifier.testTag("admin_delete_post_${post.id}"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Delete,
                                                    contentDescription = "Delete public post",
                                                    tint = MaterialTheme.colorScheme.error,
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

    deleteCandidate?.let { ch ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Remove public channel?") },
            text = { Text("Permanently remove \"${ch.name}\" and its public posts? This cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteChannel(ch.id, ch.name)
                        deleteCandidate = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier.testTag("admin_confirm_delete_channel_button"),
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun AdminAppAndAiTab(
    onOpenPublishUpdate: () -> Unit,
    onOpenAiKnowledge: () -> Unit,
) {
    val verde = LocalVerdeColors.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "app_update_tool") {
            AdminActionCard(
                icon = Icons.Filled.NewReleases,
                iconTint = verde.brandGreen,
                title = "Publish app update",
                subtitle = "Announce a new release version, download URL, and changelog for daily 3 AM checks.",
                onClick = onOpenPublishUpdate,
                testTag = "admin_hub_publish_update",
            )
        }
        item(key = "ai_knowledge_tool") {
            AdminActionCard(
                icon = Icons.Filled.AutoAwesome,
                iconTint = Color(0xFF53BDEB),
                title = "Train VerdeAI knowledge",
                subtitle = "Update live app facts and release info without publishing a new APK.",
                onClick = onOpenAiKnowledge,
                testTag = "admin_hub_ai_knowledge",
            )
        }
        item(key = "privacy_footer") {
            PrivacyGuaranteeBanner()
        }
    }
}

@Composable
private fun PrivacyGuaranteeBanner() {
    val verde = LocalVerdeColors.current
    Surface(
        color = verde.brandGreen.copy(alpha = 0.10f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(0.8.dp, verde.brandGreen.copy(alpha = 0.30f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(12.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = verde.brandGreen,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Privacy guarantee: Admin Center cannot read or access private chats, messages, statuses, calls, or personal VerdeAI conversations.",
                style = MaterialTheme.typography.bodySmall,
                color = verde.textPrimary.copy(alpha = 0.90f),
            )
        }
    }
}

@Composable
private fun AdminSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val verde = LocalVerdeColors.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = verde.brandGreen,
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    val verde = LocalVerdeColors.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = verde.textPrimary,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = verde.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StatusPill(
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Surface(
        color = tint.copy(alpha = 0.14f),
        shape = CircleShape,
        border = BorderStroke(0.8.dp, tint.copy(alpha = 0.35f)),
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(tint, CircleShape),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = tint,
            )
        }
    }
}

@Composable
private fun FeatureFlagRow(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    val verde = LocalVerdeColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) verde.brandGreen else verde.textSecondary,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = verde.textPrimary,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            enabled = enabled,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedTrackColor = verde.brandGreen),
            modifier = Modifier.testTag(testTag),
        )
    }
}

@Composable
private fun AdminActionCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String,
) {
    val verde = LocalVerdeColors.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(14.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .background(iconTint.copy(alpha = 0.14f), CircleShape),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = verde.textPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = verde.textSecondary,
                )
            }
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = verde.textSecondary,
            )
        }
    }
}
