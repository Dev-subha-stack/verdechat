package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.FeedbackCategory
import com.example.data.FeedbackReport
import com.example.data.FeedbackStatus
import com.example.data.VERDE_ADMIN_EMAIL
import com.example.ui.components.TimestampFormatter
import com.example.ui.theme.LocalVerdeColors

private fun categoryIcon(cat: FeedbackCategory): ImageVector = when (cat) {
    FeedbackCategory.BUG -> Icons.Filled.BugReport
    FeedbackCategory.FEATURE -> Icons.Filled.Lightbulb
    FeedbackCategory.FEEDBACK -> Icons.Filled.Feedback
    FeedbackCategory.OTHER -> Icons.Filled.QuestionAnswer
}

private fun categoryTint(cat: FeedbackCategory, accent: Color): Color = when (cat) {
    FeedbackCategory.BUG -> Color(0xFFE53935)
    FeedbackCategory.FEATURE -> Color(0xFF0288D1)
    FeedbackCategory.FEEDBACK -> accent
    FeedbackCategory.OTHER -> Color(0xFF607D8B)
}

private fun statusTint(status: FeedbackStatus, accent: Color): Color = when (status) {
    FeedbackStatus.OPEN -> Color(0xFFE53935)
    FeedbackStatus.IN_REVIEW -> Color(0xFFF59E0B)
    FeedbackStatus.RESOLVED -> accent
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedbackBottomSheet(
    myReports: List<FeedbackReport>,
    onDismiss: () -> Unit,
    onSubmit: (
        category: FeedbackCategory,
        subject: String,
        message: String,
        appVersion: String,
        deviceInfo: String,
        onFinished: (Boolean, String?) -> Unit,
    ) -> Unit,
) {
    val verde = LocalVerdeColors.current
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf(FeedbackCategory.BUG) }
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }

    val deviceInfo = remember {
        "${Build.MANUFACTURER} ${Build.MODEL} • Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})"
            .take(120)
    }
    val appVersion = remember { "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})".take(40) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Feedback,
                    contentDescription = null,
                    tint = verde.accent,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Feedback & Bug Reports",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Sent directly to our admin team",
                        style = MaterialTheme.typography.bodySmall,
                        color = verde.textSecondary,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close")
                }
            }

            Spacer(Modifier.height(10.dp))

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = verde.accent,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                        color = verde.accent,
                    )
                },
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("New report", fontWeight = FontWeight.Medium) },
                    modifier = Modifier.testTag("feedback_tab_new"),
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            if (myReports.isEmpty()) "My reports" else "My reports (${myReports.size})",
                            fontWeight = FontWeight.Medium,
                        )
                    },
                    modifier = Modifier.testTag("feedback_tab_mine"),
                )
            }

            if (selectedTab == 0) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Category",
                        style = MaterialTheme.typography.labelLarge,
                        color = verde.textSecondary,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FeedbackCategory.entries.forEach { cat ->
                            val selected = selectedCategory == cat
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedCategory = cat
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = categoryIcon(cat),
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                },
                                label = { Text(cat.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = verde.accent.copy(alpha = 0.16f),
                                    selectedLabelColor = verde.accent,
                                    selectedLeadingIconColor = verde.accent,
                                ),
                                modifier = Modifier.testTag("feedback_category_${cat.name.lowercase()}"),
                            )
                        }
                    }

                    OutlinedTextField(
                        value = subject,
                        onValueChange = {
                            if (it.length <= 120) {
                                subject = it
                                errorMsg = null
                            }
                        },
                        label = { Text("Subject") },
                        placeholder = {
                            Text(
                                when (selectedCategory) {
                                    FeedbackCategory.BUG -> "e.g., Video upload fails on large file"
                                    FeedbackCategory.FEATURE -> "e.g., Add chat folder colors"
                                    FeedbackCategory.FEEDBACK -> "e.g., Loving the new dark theme"
                                    FeedbackCategory.OTHER -> "Short summary"
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("feedback_subject_input"),
                    )

                    OutlinedTextField(
                        value = message,
                        onValueChange = {
                            if (it.length <= 2000) {
                                message = it
                                errorMsg = null
                            }
                        },
                        label = { Text("Details") },
                        placeholder = { Text("Tell us what happened, steps to reproduce, or your suggestion...") },
                        minLines = 4,
                        maxLines = 7,
                        supportingText = {
                            Text("${message.length}/2000")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("feedback_message_input"),
                    )

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "Diagnostic info attached: $appVersion • $deviceInfo",
                            style = MaterialTheme.typography.labelSmall,
                            color = verde.textSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }

                    if (!errorMsg.isNullOrBlank()) {
                        Text(
                            text = errorMsg!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    Button(
                        onClick = {
                            val cleanSub = subject.trim()
                            val cleanMsg = message.trim()
                            if (cleanSub.isEmpty()) {
                                errorMsg = "Please enter a brief subject."
                                return@Button
                            }
                            if (cleanMsg.isEmpty()) {
                                errorMsg = "Please describe your feedback or issue."
                                return@Button
                            }
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            isSubmitting = true
                            errorMsg = null
                            onSubmit(selectedCategory, cleanSub, cleanMsg, appVersion, deviceInfo) { ok, err ->
                                isSubmitting = false
                                if (ok) {
                                    subject = ""
                                    message = ""
                                    selectedTab = 1
                                } else {
                                    errorMsg = err ?: "Could not submit report. Please try again."
                                }
                            }
                        },
                        enabled = !isSubmitting,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = verde.accent,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("feedback_submit_button"),
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                color = Color.White,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Sending...")
                        } else {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Submit report", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            } else {
                if (myReports.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = verde.textSecondary.copy(alpha = 0.5f),
                                modifier = Modifier.size(40.dp),
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "No reports submitted yet",
                                style = MaterialTheme.typography.titleSmall,
                                color = verde.textSecondary,
                            )
                            Text(
                                text = "Your bug reports and suggestions will appear here with status updates.",
                                style = MaterialTheme.typography.bodySmall,
                                color = verde.textSecondary,
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(myReports, key = { it.id }) { report ->
                            val cat = FeedbackCategory.fromRaw(report.category)
                            val st = FeedbackStatus.fromRaw(report.status)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        CategoryBadge(cat = cat, accent = verde.accent)
                                        Spacer(Modifier.weight(1f))
                                        StatusBadge(status = st, accent = verde.accent)
                                    }
                                    Text(
                                        text = report.subject,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = report.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = verde.textSecondary,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (!report.adminNote.isNullOrBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = verde.accent.copy(alpha = 0.12f),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text(
                                                    text = "Admin reply",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = verde.accent,
                                                )
                                                Text(
                                                    text = report.adminNote,
                                                    style = MaterialTheme.typography.bodySmall,
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = TimestampFormatter.formatChatListTime(report.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = verde.textSecondary,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminFeedbackPanelScreen(
    reports: List<FeedbackReport>,
    onBack: () -> Unit,
    onUpdateStatus: (reportId: String, status: FeedbackStatus, adminNote: String?) -> Unit,
    onDeleteReport: (reportId: String) -> Unit,
) {
    BackHandler(onBack = onBack)
    val verde = LocalVerdeColors.current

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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_panel_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.AdminPanelSettings,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Admin Feedback Panel", fontWeight = FontWeight.SemiBold)
                        }
                        Text(
                            text = VERDE_ADMIN_EMAIL,
                            style = MaterialTheme.typography.labelSmall,
                            color = verde.topBarContent.copy(alpha = 0.78f),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        AdminReportsContent(
            reports = reports,
            onUpdateStatus = onUpdateStatus,
            onDeleteReport = onDeleteReport,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        )
    }
}

@Composable
fun AdminReportsContent(
    reports: List<FeedbackReport>,
    onUpdateStatus: (reportId: String, status: FeedbackStatus, adminNote: String?) -> Unit,
    onDeleteReport: (reportId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val verde = LocalVerdeColors.current
    val haptic = LocalHapticFeedback.current

    var statusFilter by remember { mutableStateOf<FeedbackStatus?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var activeReport by remember { mutableStateOf<FeedbackReport?>(null) }
    var deleteCandidate by remember { mutableStateOf<FeedbackReport?>(null) }

    val openCount = remember(reports) { reports.count { FeedbackStatus.fromRaw(it.status) == FeedbackStatus.OPEN } }
    val reviewCount = remember(reports) { reports.count { FeedbackStatus.fromRaw(it.status) == FeedbackStatus.IN_REVIEW } }
    val resolvedCount = remember(reports) { reports.count { FeedbackStatus.fromRaw(it.status) == FeedbackStatus.RESOLVED } }

    val filteredReports = remember(reports, statusFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        reports.filter { report ->
            val matchesStatus = statusFilter == null || FeedbackStatus.fromRaw(report.status) == statusFilter
            val matchesQuery = q.isEmpty() ||
                report.subject.lowercase().contains(q) ||
                report.message.lowercase().contains(q) ||
                report.userName.lowercase().contains(q) ||
                report.userEmail.lowercase().contains(q) ||
                report.category.lowercase().contains(q)
            matchesStatus && matchesQuery
        }
    }

    Column(modifier = modifier) {
        // Search & filter controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search feedback, bugs, user, email...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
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
                        .testTag("admin_feedback_search_input"),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { statusFilter = null },
                        label = { Text("All (${reports.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = verde.accent.copy(alpha = 0.16f),
                            selectedLabelColor = verde.accent,
                        ),
                        modifier = Modifier.testTag("admin_filter_all"),
                    )
                    FilterChip(
                        selected = statusFilter == FeedbackStatus.OPEN,
                        onClick = { statusFilter = FeedbackStatus.OPEN },
                        label = { Text("Open ($openCount)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFE53935).copy(alpha = 0.14f),
                            selectedLabelColor = Color(0xFFE53935),
                        ),
                        modifier = Modifier.testTag("admin_filter_open"),
                    )
                    FilterChip(
                        selected = statusFilter == FeedbackStatus.IN_REVIEW,
                        onClick = { statusFilter = FeedbackStatus.IN_REVIEW },
                        label = { Text("In Review ($reviewCount)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFF59E0B).copy(alpha = 0.16f),
                            selectedLabelColor = Color(0xFFD97706),
                        ),
                        modifier = Modifier.testTag("admin_filter_in_review"),
                    )
                    FilterChip(
                        selected = statusFilter == FeedbackStatus.RESOLVED,
                        onClick = { statusFilter = FeedbackStatus.RESOLVED },
                        label = { Text("Resolved ($resolvedCount)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = verde.accent.copy(alpha = 0.16f),
                            selectedLabelColor = verde.accent,
                        ),
                        modifier = Modifier.testTag("admin_filter_resolved"),
                    )
                }
            }

            HorizontalDivider(color = verde.divider, thickness = 0.5.dp)

            if (filteredReports.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.Feedback,
                            contentDescription = null,
                            tint = verde.textSecondary.copy(alpha = 0.45f),
                            modifier = Modifier.size(48.dp),
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = if (reports.isEmpty()) "No feedback received yet" else "No reports match this filter",
                            style = MaterialTheme.typography.titleMedium,
                            color = verde.textSecondary,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "User feedback, bug reports, and feature ideas appear here in real time.",
                            style = MaterialTheme.typography.bodySmall,
                            color = verde.textSecondary,
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(filteredReports, key = { it.id }) { report ->
                        val cat = FeedbackCategory.fromRaw(report.category)
                        val st = FeedbackStatus.fromRaw(report.status)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            tonalElevation = 1.dp,
                            shadowElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    activeReport = report
                                }
                                .testTag("admin_report_card_${report.id}"),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    CategoryBadge(cat = cat, accent = verde.accent)
                                    Spacer(Modifier.weight(1f))
                                    StatusBadge(status = st, accent = verde.accent)
                                }

                                Text(
                                    text = report.subject,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = report.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = verde.textPrimary.copy(alpha = 0.88f),
                                )

                                if (!report.adminNote.isNullOrBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = verde.accent.copy(alpha = 0.12f),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = "Reply: ${report.adminNote}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = verde.textPrimary,
                                            modifier = Modifier.padding(10.dp),
                                        )
                                    }
                                }

                                HorizontalDivider(color = verde.divider, thickness = 0.5.dp)

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = buildString {
                                                append(report.userName.ifBlank { "User" })
                                                if (report.userEmail.isNotBlank()) {
                                                    append(" • ${report.userEmail}")
                                                }
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = listOfNotNull(
                                                TimestampFormatter.formatChatListTime(report.createdAt).takeIf { it.isNotBlank() },
                                                report.appVersion.takeIf { it.isNotBlank() },
                                                report.deviceInfo.takeIf { it.isNotBlank() },
                                            ).joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = verde.textSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(
                                        onClick = { deleteCandidate = report },
                                        modifier = Modifier.testTag("admin_delete_report_${report.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Delete,
                                            contentDescription = "Delete report",
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = { activeReport = report },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text("Update / Reply")
                                    }
                                    if (st != FeedbackStatus.RESOLVED) {
                                        Button(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onUpdateStatus(report.id, FeedbackStatus.RESOLVED, report.adminNote)
                                            },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = verde.accent,
                                                contentColor = Color.White,
                                            ),
                                        ) {
                                            Text("Resolve")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

    activeReport?.let { target ->
        var selectedStatus by remember(target.id) { mutableStateOf(FeedbackStatus.fromRaw(target.status)) }
        var noteText by remember(target.id) { mutableStateOf(target.adminNote.orEmpty()) }
        AlertDialog(
            onDismissRequest = { activeReport = null },
            title = { Text("Manage report") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = target.subject,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Status",
                        style = MaterialTheme.typography.labelMedium,
                        color = verde.textSecondary,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FeedbackStatus.entries.forEach { st ->
                            FilterChip(
                                selected = selectedStatus == st,
                                onClick = { selectedStatus = st },
                                label = { Text(st.label) },
                            )
                        }
                    }
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { if (it.length <= 1000) noteText = it },
                        label = { Text("Admin reply (visible to user)") },
                        placeholder = { Text("Add a response or fix update...") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_reply_note_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateStatus(target.id, selectedStatus, noteText.trim().ifBlank { null })
                        activeReport = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = verde.accent,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier.testTag("admin_save_report_button"),
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { activeReport = null }) {
                    Text("Cancel")
                }
            },
        )
    }

    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete report?") },
            text = { Text("Permanently remove \"${target.subject}\" from the admin inbox?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteReport(target.id)
                        deleteCandidate = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = Color.White,
                    ),
                    modifier = Modifier.testTag("admin_confirm_delete_button"),
                ) {
                    Text("Delete")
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
private fun CategoryBadge(cat: FeedbackCategory, accent: Color) {
    val tint = categoryTint(cat, accent)
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = tint.copy(alpha = 0.14f),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Icon(
                imageVector = categoryIcon(cat),
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = cat.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = tint,
            )
        }
    }
}

@Composable
private fun StatusBadge(status: FeedbackStatus, accent: Color) {
    val tint = statusTint(status, accent)
    Surface(
        shape = CircleShape,
        color = tint.copy(alpha = 0.14f),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(tint),
            )
            Text(
                text = status.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = tint,
            )
        }
    }
}
