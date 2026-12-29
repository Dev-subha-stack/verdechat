package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.data.AppReleaseInfo
import com.example.data.AppUpdateManager
import com.example.ui.theme.LocalVerdeColors

@Composable
fun UpdateAvailableDialog(
    release: AppReleaseInfo,
    onUpdateNow: () -> Unit,
    onLater: () -> Unit,
) {
    val verde = LocalVerdeColors.current
    AlertDialog(
        onDismissRequest = { if (!release.forceUpdate) onLater() },
        properties = DialogProperties(
            dismissOnBackPress = !release.forceUpdate,
            dismissOnClickOutside = !release.forceUpdate,
        ),
        icon = {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(verde.accent.copy(alpha = 0.14f)),
            ) {
                Icon(
                    imageVector = Icons.Filled.SystemUpdate,
                    contentDescription = "Update available",
                    tint = verde.accent,
                    modifier = Modifier.size(28.dp),
                )
            }
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Update available",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = verde.textPrimary,
                )
                Spacer(Modifier.height(4.dp))
                Surface(
                    color = verde.accent.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}  →  v${release.latestVersionName}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = verde.accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (release.forceUpdate) {
                        "A required version of VerdeChat is live. Please update to continue using the app."
                    } else {
                        "A newer version of VerdeChat is ready on your publishing site."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = verde.textSecondary,
                )
                if (release.changelog.isNotBlank()) {
                    Surface(
                        color = verde.composerBackground,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(0.5.dp, verde.divider),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(12.dp)
                                .heightIn(max = 180.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "What's new",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = verde.textPrimary,
                            )
                            Text(
                                text = release.changelog,
                                style = MaterialTheme.typography.bodySmall,
                                color = verde.textSecondary,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onUpdateNow,
                colors = ButtonDefaults.buttonColors(containerColor = verde.accent),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("update_now_button"),
            ) {
                Text("Update now", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        },
        dismissButton = {
            if (!release.forceUpdate) {
                TextButton(
                    onClick = onLater,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("update_later_button"),
                ) {
                    Text("Later", color = verde.textSecondary)
                }
            }
        },
    )
}

@Composable
fun PublishUpdateDialog(
    initialRelease: AppReleaseInfo?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onPublish: (AppReleaseInfo) -> Unit,
) {
    val verde = LocalVerdeColors.current
    var versionCodeText by remember(initialRelease) {
        mutableStateOf(
            ((initialRelease?.latestVersionCode ?: BuildConfig.VERSION_CODE).coerceAtLeast(BuildConfig.VERSION_CODE)).toString()
        )
    }
    var versionNameText by remember(initialRelease) {
        mutableStateOf(initialRelease?.latestVersionName?.ifBlank { BuildConfig.VERSION_NAME } ?: BuildConfig.VERSION_NAME)
    }
    var urlText by remember(initialRelease) {
        mutableStateOf(initialRelease?.updateUrl?.ifBlank { AppUpdateManager.DEFAULT_UPDATE_URL } ?: AppUpdateManager.DEFAULT_UPDATE_URL)
    }
    var changelogText by remember(initialRelease) {
        mutableStateOf(initialRelease?.changelog.orEmpty())
    }
    var forceUpdate by remember(initialRelease) {
        mutableStateOf(initialRelease?.forceUpdate ?: false)
    }

    val parsedCode = versionCodeText.trim().toIntOrNull()
    val validUrl = urlText.trim().startsWith("https://")
    val canSave = !isSaving && parsedCode != null && parsedCode >= 1 && versionNameText.isNotBlank() && validUrl

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        icon = {
            Icon(
                imageVector = Icons.Filled.NewReleases,
                contentDescription = "Publish release",
                tint = verde.accent,
            )
        },
        title = { Text("Publish app update", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = "Installed build: v${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE}). Bump version code above users' installed code to trigger the 3 AM update popup.",
                    style = MaterialTheme.typography.bodySmall,
                    color = verde.textSecondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = versionCodeText,
                        onValueChange = { versionCodeText = it.filter(Char::isDigit).take(7) },
                        label = { Text("Code") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("publish_update_code_input"),
                    )
                    OutlinedTextField(
                        value = versionNameText,
                        onValueChange = { versionNameText = it.take(30) },
                        label = { Text("Version") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("publish_update_name_input"),
                    )
                }
                OutlinedTextField(
                    value = urlText,
                    onValueChange = { urlText = it.take(500) },
                    label = { Text("Publishing site URL") },
                    singleLine = true,
                    isError = urlText.isNotBlank() && !validUrl,
                    supportingText = if (urlText.isNotBlank() && !validUrl) {
                        { Text("Must start with https://") }
                    } else null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("publish_update_url_input"),
                )
                OutlinedTextField(
                    value = changelogText,
                    onValueChange = { changelogText = it.take(1000) },
                    label = { Text("What's new (optional)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("publish_update_changelog_input"),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Force update",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = verde.textPrimary,
                        )
                        Text(
                            text = "Hide the Later button",
                            style = MaterialTheme.typography.labelSmall,
                            color = verde.textSecondary,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = forceUpdate,
                        onCheckedChange = { forceUpdate = it },
                        modifier = Modifier.testTag("publish_update_force_switch"),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = canSave,
                onClick = {
                    if (parsedCode != null) {
                        onPublish(
                            AppReleaseInfo(
                                latestVersionCode = parsedCode,
                                latestVersionName = versionNameText.trim(),
                                updateUrl = urlText.trim(),
                                changelog = changelogText.trim(),
                                forceUpdate = forceUpdate,
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = verde.accent),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("publish_update_save_button"),
            ) {
                Text(if (isSaving) "Saving..." else "Publish", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isSaving,
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("Cancel")
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VerdeAiKnowledgeDialog(
    initialKnowledge: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    val verde = LocalVerdeColors.current
    var draft by remember(initialKnowledge) { mutableStateOf(initialKnowledge) }
    val maxChars = com.example.data.VerdeAiClient.MAX_KNOWLEDGE_CHARS
    val bulletCount = remember(draft) {
        draft.lines().count { line ->
            val t = line.trim()
            t.startsWith("- ") || t.startsWith("• ")
        }
    }
    val templates = remember {
        listOf(
            "Release" to "\n## Latest Release\n- Version: \n- Highlights: ",
            "FAQ" to "\n## FAQ\n- Q: \n- A: ",
            "Rules" to "\n## Guidelines\n- Always mention: ",
            "Contact" to "\n## Support\n- Reach out at: ",
        )
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = if (verde.isDark) Color(0xFF13191D) else MaterialTheme.colorScheme.surface,
        icon = {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = "VerdeAI knowledge",
                tint = verde.brandGreen,
            )
        },
        title = { Text("Train VerdeAI knowledge", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = "Publish structured facts live—no new app release needed. Founder Subhajit Roy and core app facts are built in.",
                    style = MaterialTheme.typography.bodySmall,
                    color = verde.textSecondary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    templates.forEach { (label, snippet) ->
                        Surface(
                            color = verde.composerBackground,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(0.75.dp, verde.divider),
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(enabled = !isSaving) {
                                    val next = (draft.trimEnd() + if (draft.isBlank()) snippet.trimStart() else "\n" + snippet.trimStart())
                                    draft = next.take(maxChars)
                                }
                                .testTag("ai_knowledge_template_${label.lowercase()}"),
                        ) {
                            Text(
                                text = "+ $label",
                                style = MaterialTheme.typography.labelMedium,
                                color = verde.brandGreen,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                    if (draft.isNotBlank()) {
                        Surface(
                            color = verde.composerBackground,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(enabled = !isSaving) { draft = "" }
                                .testTag("ai_knowledge_clear_button"),
                        ) {
                            Text(
                                text = "Clear",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(maxChars) },
                    label = { Text("Structured knowledge & facts") },
                    placeholder = {
                        Text("## Latest Release\n- v1.1 adds ...\n\n## Support\n- Email: ...")
                    },
                    minLines = 6,
                    maxLines = 12,
                    supportingText = {
                        Text("${draft.length} / $maxChars chars • $bulletCount bullet facts")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_knowledge_input"),
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                onClick = { onSave(draft.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = verde.brandGreen),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("ai_knowledge_save_button"),
            ) {
                Text(
                    text = if (isSaving) "Saving..." else "Save & sync",
                    color = if (verde.isDark) Color(0xFF0B1014) else Color.White,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isSaving,
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text("Cancel")
            }
        },
    )
}
