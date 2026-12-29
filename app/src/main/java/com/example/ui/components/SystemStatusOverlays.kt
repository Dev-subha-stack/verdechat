package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AnnouncementSeverity
import com.example.data.SystemStatusConfig
import com.example.ui.theme.LocalVerdeColors

@Composable
fun SystemAnnouncementBanner(
    config: SystemStatusConfig,
    dismissedId: String?,
    onDismiss: (String) -> Unit,
    modifier: Modifier = Modifier,
    forceVisibleForPreview: Boolean = false,
) {
    val shouldShow = forceVisibleForPreview || (
        config.announcementEnabled &&
            (config.announcementTitle.isNotBlank() || config.announcementBody.isNotBlank()) &&
            (config.announcementId.isBlank() || config.announcementId != dismissedId)
        )

    AnimatedVisibility(
        visible = shouldShow,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier,
    ) {
        val verde = LocalVerdeColors.current
        val severity = AnnouncementSeverity.fromRaw(config.announcementSeverity)
        val accent = when (severity) {
            AnnouncementSeverity.UPDATE -> verde.brandGreen
            AnnouncementSeverity.WARNING -> Color(0xFFF59E0B)
            AnnouncementSeverity.INFO -> Color(0xFF53BDEB)
        }
        val icon = when (severity) {
            AnnouncementSeverity.UPDATE -> Icons.Filled.NewReleases
            AnnouncementSeverity.WARNING -> Icons.Filled.Warning
            AnnouncementSeverity.INFO -> Icons.Filled.Info
        }

        Surface(
            color = accent.copy(alpha = if (verde.isDark) 0.14f else 0.10f),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.40f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .testTag("global_announcement_banner"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 2.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .background(accent.copy(alpha = 0.18f), CircleShape),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = severity.label,
                        tint = accent,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    if (config.announcementTitle.isNotBlank()) {
                        Text(
                            text = config.announcementTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = verde.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (config.announcementBody.isNotBlank()) {
                        Text(
                            text = config.announcementBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = verde.textSecondary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (!forceVisibleForPreview) {
                    IconButton(
                        onClick = { onDismiss(config.announcementId) },
                        modifier = Modifier.testTag("dismiss_announcement_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Dismiss announcement",
                            tint = verde.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                } else {
                    Spacer(Modifier.width(10.dp))
                }
            }
        }
    }
}

@Composable
fun MaintenanceBypassBanner(
    onOpenAdminCenter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val amber = Color(0xFFF59E0B)
    Surface(
        color = amber.copy(alpha = 0.18f),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenAdminCenter)
            .testTag("admin_maintenance_bypass_banner"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Campaign,
                contentDescription = null,
                tint = amber,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "Maintenance mode is ON — Admin bypass active (tap to manage)",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = amber,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun MaintenanceModeScreen(
    config: SystemStatusConfig,
    onRetry: () -> Unit,
) {
    val verde = LocalVerdeColors.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(28.dp)
            .testTag("maintenance_mode_screen"),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.widthIn(max = 420.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(84.dp)
                    .background(verde.brandGreen.copy(alpha = 0.14f), CircleShape),
            ) {
                Icon(
                    imageVector = Icons.Filled.Build,
                    contentDescription = "Maintenance",
                    tint = verde.brandGreen,
                    modifier = Modifier.size(40.dp),
                )
            }
            Spacer(Modifier.height(22.dp))
            Text(
                text = config.maintenanceTitle.ifBlank { "Under maintenance" },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = verde.textPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = config.maintenanceMessage.ifBlank {
                    "We are improving VerdeChat right now. Please check back in a few minutes."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = verde.textSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(28.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(
                    containerColor = verde.brandGreen,
                    contentColor = Color(0xFF0B1014),
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("maintenance_retry_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text("Check again", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun FeaturePausedState(
    featureName: String,
    subtitle: String = "This feature is temporarily paused for updates. Please check back shortly.",
    modifier: Modifier = Modifier,
) {
    val verde = LocalVerdeColors.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp)
            .testTag("feature_paused_${featureName.lowercase().replace(" ", "_")}"),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.widthIn(max = 360.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(64.dp)
                    .background(verde.textSecondary.copy(alpha = 0.12f), CircleShape),
            ) {
                Icon(
                    imageVector = Icons.Filled.PauseCircle,
                    contentDescription = "Feature paused",
                    tint = verde.textSecondary,
                    modifier = Modifier.size(32.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "$featureName is paused",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = verde.textPrimary,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = verde.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}
