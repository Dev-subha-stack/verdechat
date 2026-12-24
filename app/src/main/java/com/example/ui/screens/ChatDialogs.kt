package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GifBox
import androidx.compose.material.icons.filled.Hd
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ScheduleSend
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoCameraBack
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.ChatMessage
import com.example.data.ChatThread
import com.example.data.ChatType
import com.example.data.MediaHelper
import com.example.data.MessageType
import com.example.data.UserPublic
import com.example.data.parsePollVoteIndices
import com.example.ui.components.Base64Image
import com.example.ui.components.TimestampFormatter
import com.example.ui.components.UserAvatar
import com.example.ui.components.pressScale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AttachAudioColor
import com.example.ui.theme.AttachCameraColor
import com.example.ui.theme.AttachDocumentColor
import com.example.ui.theme.AttachGalleryColor
import com.example.ui.theme.AttachLocationColor
import com.example.ui.theme.AttachPollColor
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalVerdeColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttachmentPickerSheet(
    onDismiss: () -> Unit,
    onPickGallery: () -> Unit,
    onPickVideo: () -> Unit = {},
    onOpenCamera: () -> Unit,
    onRecordVideo: () -> Unit = {},
    onQuickVoiceNote: () -> Unit,
    onPickAudioFile: () -> Unit = {},
    onOpenGif: () -> Unit = {},
    onOpenPoll: () -> Unit,
    onOpenLocation: () -> Unit,
    onOpenDocument: () -> Unit,
    onOpenSplitBill: () -> Unit = {},
    onOpenSchedule: () -> Unit = {},
    burnActive: Boolean = false,
    onToggleBurn: () -> Unit = {},
    hasEffect: Boolean = false,
    onOpenEffects: () -> Unit = {},
) {
    val verde = LocalVerdeColors.current
    val sheetBg = if (verde.isDark) Color(0xFF141E24) else Color(0xFFF3F5F7)
    val cardBg = if (verde.isDark) Color(0xFF1D2930) else Color.White
    val cardBorder = if (verde.isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.05f)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = sheetBg,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        tonalElevation = 0.dp,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(verde.textSecondary.copy(alpha = 0.35f)),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp)
                .padding(top = 4.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header row with quick Voice Note action pill (eliminates lonely orphan row)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "Share",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = verde.textPrimary,
                    )
                    Text(
                        text = "Media, files & chat tools",
                        style = MaterialTheme.typography.labelSmall,
                        color = verde.textSecondary,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = verde.accent.copy(alpha = if (verde.isDark) 0.18f else 0.12f),
                    border = BorderStroke(1.dp, verde.accent.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .pressScale(0.95f)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable {
                            onDismiss()
                            onQuickVoiceNote()
                        }
                        .testTag("attach_voice_note_pill"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Mic,
                            contentDescription = "Record voice note",
                            tint = verde.accent,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Voice note",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = verde.accent,
                        )
                    }
                }
            }

            // Primary Media & Files Card (Symmetrical 4 x 2 Grid)
            Surface(
                color = cardBg,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(0.5.dp, cardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        AttachmentTile(
                            label = "Gallery",
                            icon = Icons.Filled.Image,
                            color = AttachGalleryColor,
                            modifier = Modifier.weight(1f),
                        ) {
                            onDismiss()
                            onPickGallery()
                        }
                        AttachmentTile(
                            label = "Camera",
                            icon = Icons.Filled.CameraAlt,
                            color = AttachCameraColor,
                            modifier = Modifier.weight(1f),
                        ) {
                            onDismiss()
                            onOpenCamera()
                        }
                        AttachmentTile(
                            label = "Record",
                            icon = Icons.Filled.VideoCameraBack,
                            color = Color(0xFFF43F5E),
                            modifier = Modifier.weight(1f),
                        ) {
                            onDismiss()
                            onRecordVideo()
                        }
                        AttachmentTile(
                            label = "Document",
                            icon = Icons.Filled.Description,
                            color = AttachDocumentColor,
                            modifier = Modifier.weight(1f),
                        ) {
                            onDismiss()
                            onOpenDocument()
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        AttachmentTile(
                            label = "Audio",
                            icon = Icons.Filled.AudioFile,
                            color = AttachAudioColor,
                            modifier = Modifier.weight(1f),
                        ) {
                            onDismiss()
                            onPickAudioFile()
                        }
                        AttachmentTile(
                            label = "Location",
                            icon = Icons.Filled.LocationOn,
                            color = AttachLocationColor,
                            modifier = Modifier.weight(1f),
                        ) {
                            onDismiss()
                            onOpenLocation()
                        }
                        AttachmentTile(
                            label = "Poll",
                            icon = Icons.Filled.Poll,
                            color = AttachPollColor,
                            modifier = Modifier.weight(1f),
                        ) {
                            onDismiss()
                            onOpenPoll()
                        }
                        AttachmentTile(
                            label = "GIF",
                            icon = Icons.Filled.GifBox,
                            color = Color(0xFF0EA5E9),
                            modifier = Modifier.weight(1f),
                        ) {
                            onDismiss()
                            onOpenGif()
                        }
                    }
                }
            }

            // Smart Tools Card (Symmetrical 4 x 1 Row)
            Text(
                text = "SMART TOOLS",
                style = MaterialTheme.typography.labelSmall,
                color = verde.textSecondary,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp,
                modifier = Modifier.padding(start = 6.dp, top = 2.dp),
            )
            Surface(
                color = cardBg,
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(0.5.dp, cardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 14.dp),
                ) {
                    AttachmentTile(
                        label = "Split Bill",
                        icon = Icons.Filled.ReceiptLong,
                        color = EmeraldPrimary,
                        modifier = Modifier.weight(1f),
                    ) {
                        onDismiss()
                        onOpenSplitBill()
                    }
                    AttachmentTile(
                        label = "Schedule",
                        icon = Icons.Filled.ScheduleSend,
                        color = Color(0xFF14B8A6),
                        modifier = Modifier.weight(1f),
                    ) {
                        onDismiss()
                        onOpenSchedule()
                    }
                    AttachmentTile(
                        label = "Secret 10s",
                        icon = Icons.Filled.LocalFireDepartment,
                        color = Color(0xFFF97316),
                        isActive = burnActive,
                        modifier = Modifier.weight(1f),
                    ) {
                        onDismiss()
                        onToggleBurn()
                    }
                    AttachmentTile(
                        label = "Effects",
                        icon = Icons.Filled.AutoAwesome,
                        color = Color(0xFFA855F7),
                        isActive = hasEffect,
                        modifier = Modifier.weight(1f),
                    ) {
                        onDismiss()
                        onOpenEffects()
                    }
                }
            }
        }
    }
}

@Composable
private fun AttachmentTile(
    label: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    onClick: () -> Unit,
) {
    val verde = LocalVerdeColors.current
    val wellBrush = remember(color, isActive, verde.isDark) {
        if (isActive) {
            Brush.linearGradient(listOf(color, color.copy(alpha = 0.8f)))
        } else {
            val topAlpha = if (verde.isDark) 0.22f else 0.14f
            val bottomAlpha = if (verde.isDark) 0.12f else 0.08f
            Brush.verticalGradient(listOf(color.copy(alpha = topAlpha), color.copy(alpha = bottomAlpha)))
        }
    }
    val borderColor = if (isActive) {
        color
    } else {
        color.copy(alpha = if (verde.isDark) 0.30f else 0.18f)
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .pressScale(0.92f)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(wellBrush)
                    .border(
                        width = if (isActive) 1.5.dp else 1.dp,
                        color = borderColor,
                        shape = RoundedCornerShape(16.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (isActive) Color.White else color,
                    modifier = Modifier.size(24.dp),
                )
            }
            if (isActive) {
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp, end = 2.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (verde.isDark) Color(0xFF0B141A) else Color.White)
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = "ON",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = color,
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
            color = if (isActive) color else verde.textPrimary.copy(alpha = 0.9f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun EncryptionInfoDialog(
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Surface(
                color = EmeraldPrimary.copy(alpha = 0.14f),
                shape = CircleShape,
                modifier = Modifier.size(54.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "End-to-end encryption",
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        },
        title = { Text("Your chats and calls are private") },
        text = {
            Text(
                text = "End-to-end encryption ensures only you and the person you're communicating with can read or listen to what is sent, and nobody in between—not even VerdeChat.\n\nThis protects your text messages, voice notes, photos, documents, polls, and calls.",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("OK", fontWeight = FontWeight.SemiBold)
            }
        },
    )
}

@Composable
fun ScheduleMessageDialog(
    initialText: String,
    onDismiss: () -> Unit,
    onSchedule: (String, Long) -> Unit,
) {
    var text by remember { mutableStateOf(initialText) }
    var selectedDelaySec by remember { mutableLongStateOf(10L) }
    val delays = listOf(
        10L to "10 seconds (Quick Demo)",
        60L to "1 minute",
        300L to "5 minutes",
        900L to "15 minutes",
        3600L to "1 hour",
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Schedule message") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Message") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("schedule_message_input"),
                )
                delays.forEach { (secs, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedDelaySec = secs }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = selectedDelaySec == secs,
                            onClick = { selectedDelaySec = secs },
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSchedule(text.trim(), selectedDelaySec) },
                enabled = text.isNotBlank(),
                modifier = Modifier.testTag("schedule_confirm_button"),
            ) {
                Text("Schedule")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun MessageEffectPickerDialog(
    currentEffect: String?,
    onDismiss: () -> Unit,
    onSelectEffect: (String?) -> Unit,
) {
    val options = listOf(
        null to "No effect (Standard)",
        "CONFETTI" to "🎉 Confetti burst",
        "HEARTS" to "❤️ Floating hearts",
        "SPARKLES" to "✨ Golden sparkles",
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = EmeraldPrimary) },
        title = { Text("Message celebration effect") },
        text = {
            Column {
                options.forEach { (id, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelectEffect(id)
                                onDismiss()
                            }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(
                            selected = currentEffect == id,
                            onClick = {
                                onSelectEffect(id)
                                onDismiss()
                            },
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(label)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
fun SplitBillDialog(
    memberCount: Int,
    onDismiss: () -> Unit,
    onSendSplitBill: (String, Double) -> Unit,
) {
    var title by remember { mutableStateOf("Dinner & Drinks") }
    var amountText by remember { mutableStateOf("60.00") }
    val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
    val safeCount = memberCount.coerceAtLeast(1)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Split bill") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Expense description") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("split_bill_title_input"),
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Total amount ($)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("split_bill_amount_input"),
                )
                if (parsedAmount > 0.0) {
                    Text(
                        text = "Split across $safeCount member(s): $${"%.2f".format(parsedAmount / safeCount)} each",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldPrimary,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSendSplitBill(title.trim(), parsedAmount) },
                enabled = title.isNotBlank() && parsedAmount > 0.0,
                modifier = Modifier.testTag("split_bill_send_button"),
            ) {
                Text("Send")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun CreatePollDialog(
    onDismiss: () -> Unit,
    onCreatePoll: (question: String, options: List<String>, allowMultiple: Boolean) -> Unit,
) {
    val verde = LocalVerdeColors.current
    var question by remember { mutableStateOf("") }
    val options = remember { mutableStateListOf("", "") }
    var allowMultiple by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Poll,
                    contentDescription = null,
                    tint = verde.accent,
                )
                Text("Create poll", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                OutlinedTextField(
                    value = question,
                    onValueChange = { if (it.length <= 300) question = it },
                    label = { Text("Ask question") },
                    placeholder = { Text("e.g. Where should we meet?") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("poll_question_input"),
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Options",
                    style = MaterialTheme.typography.labelLarge,
                    color = verde.accent,
                    fontWeight = FontWeight.SemiBold,
                )
                options.forEachIndexed { idx, value ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedTextField(
                            value = value,
                            onValueChange = { if (it.length <= 80) options[idx] = it },
                            label = { Text("Option ${idx + 1}") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("poll_option_input_$idx"),
                        )
                        if (options.size > 2) {
                            IconButton(
                                onClick = { options.removeAt(idx) },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Remove option",
                                    tint = verde.textSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
                if (options.size < 10) {
                    TextButton(
                        onClick = { options.add("") },
                        modifier = Modifier.testTag("poll_add_option_button"),
                    ) {
                        Text("+ Add option", color = verde.accent, fontWeight = FontWeight.SemiBold)
                    }
                }
                HorizontalDivider(color = verde.divider, thickness = 0.5.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { allowMultiple = !allowMultiple }
                        .padding(vertical = 4.dp)
                        .testTag("poll_allow_multiple_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Allow multiple answers",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = verde.textPrimary,
                        )
                        Text(
                            text = if (allowMultiple) "Members can pick more than one option" else "Members pick one option",
                            style = MaterialTheme.typography.labelSmall,
                            color = verde.textSecondary,
                        )
                    }
                    Switch(
                        checked = allowMultiple,
                        onCheckedChange = { allowMultiple = it },
                        modifier = Modifier.testTag("poll_allow_multiple_switch"),
                    )
                }
            }
        },
        confirmButton = {
            val validOptions = options.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            Button(
                onClick = { onCreatePoll(question.trim(), validOptions, allowMultiple) },
                enabled = question.isNotBlank() && validOptions.size >= 2,
                colors = ButtonDefaults.buttonColors(containerColor = verde.accent),
                modifier = Modifier.testTag("poll_send_button"),
            ) {
                Text("Send poll")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun ShareLocationDialog(
    onDismiss: () -> Unit,
    onShareLocation: (String, Double, Double) -> Unit,
) {
    var label by remember { mutableStateOf("Central Park Coffee") }
    var latText by remember { mutableStateOf("37.7749") }
    var lngText by remember { mutableStateOf("-122.4194") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Share location") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Location name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = latText,
                        onValueChange = { latText = it },
                        label = { Text("Latitude") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = lngText,
                        onValueChange = { lngText = it },
                        label = { Text("Longitude") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onShareLocation(
                        label.ifBlank { "Shared location" },
                        latText.toDoubleOrNull() ?: 37.7749,
                        lngText.toDoubleOrNull() ?: -122.4194,
                    )
                },
            ) {
                Text("Send")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun ShareDocumentDialog(
    onDismiss: () -> Unit,
    onShareDocument: (String) -> Unit,
) {
    var docName by remember { mutableStateOf("Project_Plan.pdf") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Send document") },
        text = {
            OutlinedTextField(
                value = docName,
                onValueChange = { docName = it },
                label = { Text("Document filename") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onShareDocument(docName.ifBlank { "Document.pdf" }) },
            ) {
                Text("Send")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

@Composable
fun DeleteMessageDialog(
    canDeleteForEveryone: Boolean,
    onDismiss: () -> Unit,
    onDeleteForMe: () -> Unit,
    onDeleteForEveryone: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete message?") },
        text = {
            Text(
                if (canDeleteForEveryone) {
                    "Delete for everyone removes this message and its media for all participants in the chat. Delete for me only hides it on your device."
                } else {
                    "This removes the message only from your view. Other participants can still see it."
                }
            )
        },
        confirmButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (canDeleteForEveryone) {
                    Button(
                        onClick = onDeleteForEveryone,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("delete_for_everyone_button"),
                    ) {
                        Text("Delete for everyone")
                    }
                }
                OutlinedButton(
                    onClick = onDeleteForMe,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("delete_for_me_button"),
                ) {
                    Text("Delete for me")
                }
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text("Cancel")
                }
            }
        },
    )
}

@Composable
fun DisappearingTimerDialog(
    currentSeconds: Long,
    onDismiss: () -> Unit,
    onSelect: (Long) -> Unit,
) {
    val options = listOf(
        0L to "Off",
        86400L to "24 hours",
        604800L to "7 days",
        7776000L to "90 days",
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Disappearing messages") },
        text = {
            Column {
                options.forEach { (secs, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(secs) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = currentSeconds == secs, onClick = { onSelect(secs) })
                        Spacer(Modifier.width(8.dp))
                        Text(label)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForwardMessageSheet(
    currentUserId: String,
    chats: List<ChatThread>,
    messages: List<ChatMessage>,
    publicUsers: List<UserPublic> = emptyList(),
    selfPhotoUrl: String? = null,
    onDismiss: () -> Unit,
    onForwardToTargets: (List<ChatThread>) -> Unit,
) {
    val verde = LocalVerdeColors.current
    var searchQuery by remember { mutableStateOf("") }
    val selectedChatIds = remember { mutableStateListOf<String>() }

    val filteredChats = remember(chats, searchQuery, currentUserId) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) chats
        else chats.filter {
            it.resolveDisplayName(currentUserId).lowercase().contains(q)
        }
    }
    val groups = remember(filteredChats) {
        filteredChats.filter { ChatType.fromRaw(it.chatType) != ChatType.DIRECT }
    }
    val directChats = remember(filteredChats) {
        filteredChats.filter { ChatType.fromRaw(it.chatType) == ChatType.DIRECT }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
                .imePadding(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 4.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Forward to...",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = verde.textPrimary,
                    )
                    Text(
                        text = if (messages.size == 1) "1 message selected" else "${messages.size} messages selected",
                        style = MaterialTheme.typography.labelSmall,
                        color = verde.textSecondary,
                    )
                }
                if (selectedChatIds.isNotEmpty()) {
                    Surface(
                        color = verde.accent.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(
                            text = "${selectedChatIds.size} chosen",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = verde.accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search chats, contacts or groups") },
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
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = verde.chipUnselectedBg,
                    unfocusedContainerColor = verde.chipUnselectedBg,
                    focusedBorderColor = verde.accent,
                    unfocusedBorderColor = Color.Transparent,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("forward_search_input"),
            )

            Spacer(Modifier.height(8.dp))

            if (filteredChats.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No matching chats found",
                        style = MaterialTheme.typography.bodyMedium,
                        color = verde.textSecondary,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                ) {
                    if (directChats.isNotEmpty()) {
                        item(key = "header_chats") {
                            Text(
                                text = "Recent chats & contacts",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = verde.accent,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                            )
                        }
                        items(directChats, key = { "fwd_d_${it.id}" }) { target ->
                            val isChecked = target.id in selectedChatIds
                            val title = target.resolveDisplayName(currentUserId)
                            ForwardTargetRow(
                                title = title,
                                subtitle = if (target.isSelfChat(currentUserId)) "Message yourself" else "Direct chat",
                                photoUrl = target.resolveAvatarUrl(currentUserId, publicUsers, selfPhotoUrl),
                                isGroup = false,
                                checked = isChecked,
                                onToggle = {
                                    if (isChecked) selectedChatIds.remove(target.id)
                                    else selectedChatIds.add(target.id)
                                },
                                modifier = Modifier.testTag("forward_target_${target.id}"),
                            )
                        }
                    }

                    if (groups.isNotEmpty()) {
                        item(key = "header_groups") {
                            Text(
                                text = "Groups",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = verde.accent,
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                            )
                        }
                        items(groups, key = { "fwd_g_${it.id}" }) { target ->
                            val isChecked = target.id in selectedChatIds
                            val title = target.resolveDisplayName(currentUserId)
                            ForwardTargetRow(
                                title = title,
                                subtitle = "${target.memberUids.size} members",
                                photoUrl = target.resolveAvatarUrl(currentUserId, publicUsers, selfPhotoUrl),
                                isGroup = true,
                                checked = isChecked,
                                onToggle = {
                                    if (isChecked) selectedChatIds.remove(target.id)
                                    else selectedChatIds.add(target.id)
                                },
                                modifier = Modifier.testTag("forward_target_${target.id}"),
                            )
                        }
                    }
                }
            }

            if (selectedChatIds.isNotEmpty()) {
                val chosenChats = chats.filter { it.id in selectedChatIds }
                HorizontalDivider(color = verde.divider, thickness = 0.5.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = chosenChats.joinToString(", ") { it.resolveDisplayName(currentUserId) },
                        style = MaterialTheme.typography.bodyMedium,
                        color = verde.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(12.dp))
                    Surface(
                        color = verde.accent,
                        shape = CircleShape,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .clickable {
                                onForwardToTargets(chosenChats)
                                onDismiss()
                            }
                            .testTag("forward_confirm_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Forward selected messages",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ForwardTargetRow(
    title: String,
    subtitle: String,
    photoUrl: String?,
    isGroup: Boolean,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val verde = LocalVerdeColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(if (checked) verde.accent.copy(alpha = 0.08f) else Color.Transparent)
            .clickable(onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            UserAvatar(
                name = title,
                photoUrl = photoUrl,
                isGroup = isGroup,
                size = 44.dp,
            )
            if (checked) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(20.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(verde.accent)
                        .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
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
        Checkbox(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(
                checkedColor = verde.accent,
                checkmarkColor = Color.White,
            ),
        )
    }
}

@Composable
fun ChatInfoDialog(
    chat: ChatThread,
    currentUserId: String,
    publicUsers: List<UserPublic> = emptyList(),
    selfPhotoUrl: String? = null,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                UserAvatar(
                    name = chat.resolveDisplayName(currentUserId),
                    photoUrl = chat.resolveAvatarUrl(currentUserId, publicUsers, selfPhotoUrl),
                    isGroup = ChatType.fromRaw(chat.chatType) != ChatType.DIRECT,
                    size = 44.dp,
                )
                Spacer(Modifier.width(12.dp))
                Text(chat.resolveDisplayName(currentUserId))
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!chat.description.isNullOrBlank()) {
                    Text(chat.description, style = MaterialTheme.typography.bodyMedium)
                }
                Text(
                    text = "${chat.memberUids.size} participant(s)",
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldPrimary,
                )
                chat.memberNames.forEach { (_, name) ->
                    Text("• $name", style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        },
    )
}

@Composable
fun ImageLightboxDialog(
    dataUrl: String,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            Base64Image(
                dataUrl = dataUrl,
                contentDescription = "Full screen image",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
            Surface(
                color = Color.Black.copy(alpha = 0.5f),
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(20.dp),
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close preview", tint = Color.White)
                }
            }
        }
    }
}

@Composable
fun MediaPreviewDialog(
    uri: Uri,
    isVideo: Boolean = false,
    initialCaption: String = "",
    sendButtonLabel: String = "Send",
    isSending: Boolean = false,
    onCancel: () -> Unit,
    onSend: (String) -> Unit,
) {
    val context = LocalContext.current
    var caption by remember(uri) { mutableStateOf(initialCaption) }
    var dimensionsLabel by remember(uri, isVideo) { mutableStateOf<String?>(null) }
    var videoThumb by remember(uri, isVideo) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(uri, isVideo) {
        if (isVideo) {
            val (label, _) = MediaHelper.getVideoMetadataLabel(context, uri)
            dimensionsLabel = label
            videoThumb = MediaHelper.extractVideoThumbnailFromUri(context, uri)
        } else {
            dimensionsLabel = MediaHelper.getImageDimensionsLabel(context, uri)
        }
    }

    Dialog(
        onDismissRequest = { if (!isSending) onCancel() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding(),
        ) {
            if (isVideo) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 140.dp, top = 56.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (videoThumb != null) {
                        Image(
                            bitmap = videoThumb!!.asImageBitmap(),
                            contentDescription = "Selected video preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xFF0E1A22)),
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.PlayCircleFilled,
                        contentDescription = "Video ready to send",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(72.dp),
                    )
                }
            } else {
                AsyncImage(
                    model = uri,
                    contentDescription = "Selected media preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 140.dp, top = 56.dp),
                )
            }

            // Top bar with Close & HD Quality pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = CircleShape,
                ) {
                    IconButton(
                        onClick = { if (!isSending) onCancel() },
                        modifier = Modifier.testTag("media_preview_cancel_icon"),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Cancel", tint = Color.White)
                    }
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Hd,
                            contentDescription = "HD quality",
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = dimensionsLabel ?: "High Quality",
                            color = Color.White,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            // Bottom Caption Input + Cancel / Send Actions
            Surface(
                color = Color(0xFF101D25).copy(alpha = 0.94f),
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = caption,
                        onValueChange = { caption = it },
                        placeholder = { Text("Add a caption...", color = Color.White.copy(alpha = 0.65f)) },
                        enabled = !isSending,
                        maxLines = 3,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.25f),
                            cursorColor = EmeraldPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("media_preview_caption_input"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = onCancel,
                            enabled = !isSending,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .pressScale()
                                .testTag("media_preview_cancel_button"),
                        ) {
                            Text("Cancel", color = Color.White, fontWeight = FontWeight.Medium)
                        }

                        Button(
                            onClick = { onSend(caption.trim()) },
                            enabled = !isSending,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldPrimary,
                                contentColor = Color.White,
                            ),
                            modifier = Modifier
                                .weight(1.4f)
                                .height(48.dp)
                                .pressScale()
                                .testTag("media_preview_send_button"),
                        ) {
                            if (isSending) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Uploading...")
                            } else {
                                Text(sendButtonLabel, fontWeight = FontWeight.SemiBold)
                                Spacer(Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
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
fun MessageInfoSheet(
    message: ChatMessage,
    chat: ChatThread,
    currentUserId: String,
    publicUsers: List<UserPublic>,
    selfPhotoUrl: String? = null,
    onDismiss: () -> Unit,
) {
    val verde = LocalVerdeColors.current
    val otherMemberUids = remember(chat.memberUids, currentUserId, message.senderId) {
        chat.memberUids.distinct().filter { it != message.senderId }
    }
    val readMembers = remember(otherMemberUids, message.readBy, publicUsers, chat.memberNames, currentUserId, selfPhotoUrl) {
        otherMemberUids.filter { it in message.readBy }.map { uid ->
            val profile = publicUsers.firstOrNull { it.userId == uid }
            Triple(
                uid,
                profile?.displayName?.takeIf { it.isNotBlank() }
                    ?: chat.memberNames[uid]?.takeIf { it.isNotBlank() }
                    ?: if (uid == currentUserId) "You" else "Member",
                if (uid == currentUserId) profile?.photoUrl ?: selfPhotoUrl else profile?.photoUrl,
            )
        }
    }
    val deliveredMembers = remember(otherMemberUids, message.readBy, publicUsers, chat.memberNames, currentUserId, selfPhotoUrl) {
        otherMemberUids.filter { it !in message.readBy }.map { uid ->
            val profile = publicUsers.firstOrNull { it.userId == uid }
            Triple(
                uid,
                profile?.displayName?.takeIf { it.isNotBlank() }
                    ?: chat.memberNames[uid]?.takeIf { it.isNotBlank() }
                    ?: if (uid == currentUserId) "You" else "Member",
                if (uid == currentUserId) profile?.photoUrl ?: selfPhotoUrl else profile?.photoUrl,
            )
        }
    }
    val typeLabel = remember(message.messageType) {
        when (MessageType.fromRaw(message.messageType)) {
            MessageType.IMAGE -> "Photo"
            MessageType.VIDEO -> "Video"
            MessageType.AUDIO -> "Voice note"
            MessageType.GIF -> "GIF"
            MessageType.STICKER -> "Sticker"
            MessageType.POLL -> "Poll"
            MessageType.LOCATION -> "Location"
            MessageType.DOCUMENT -> "Document"
            MessageType.SPLIT_BILL -> "Split bill"
            MessageType.SYSTEM -> "System message"
            MessageType.CALL -> "Call"
            MessageType.TEXT -> "Text message"
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("message_info_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Message info",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = verde.textPrimary,
            )

            // Preview card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = verde.outgoingBubble,
                tonalElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (message.forwarded) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Forward,
                                contentDescription = null,
                                tint = verde.textSecondary,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "Forwarded",
                                style = MaterialTheme.typography.labelSmall,
                                color = verde.textSecondary,
                            )
                        }
                    }
                    Text(
                        text = when {
                            message.deletedForEveryone -> "This message was deleted"
                            message.text.isNotBlank() -> message.text
                            else -> typeLabel
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = verde.textPrimary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Sent ${TimestampFormatter.formatMessageTime(message.createdAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = verde.textSecondary,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (message.edited) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Edit,
                                        contentDescription = "Edited",
                                        tint = verde.textSecondary,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    Text("Edited", style = MaterialTheme.typography.labelSmall, color = verde.textSecondary)
                                }
                            }
                            if (message.starredBy.isNotEmpty()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = "Starred",
                                        tint = verde.accent,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    Text(
                                        "${message.starredBy.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = verde.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (message.reactions.isNotEmpty()) {
                val grouped = remember(message.reactions) {
                    message.reactions.values.groupingBy { it }.eachCount()
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Reactions",
                        style = MaterialTheme.typography.labelMedium,
                        color = verde.textSecondary,
                    )
                    grouped.forEach { (emoji, count) ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = verde.chipUnselectedBg,
                        ) {
                            Text(
                                text = "$emoji $count",
                                style = MaterialTheme.typography.labelMedium,
                                color = verde.textPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = verde.divider, thickness = 0.5.dp)

            // Read by section
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.DoneAll,
                    contentDescription = "Read",
                    tint = Color(0xFF34B7F1),
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Read by (${readMembers.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = verde.textPrimary,
                )
            }
            if (readMembers.isEmpty()) {
                Text(
                    text = "No one has read this message yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = verde.textSecondary,
                    modifier = Modifier.padding(start = 26.dp),
                )
            } else {
                readMembers.forEach { (_, name, photo) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        UserAvatar(name = name, photoUrl = photo, size = 38.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = verde.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = Icons.Filled.DoneAll,
                            contentDescription = "Read",
                            tint = Color(0xFF34B7F1),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            HorizontalDivider(color = verde.divider, thickness = 0.5.dp)

            // Delivered to section
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Done,
                    contentDescription = "Delivered",
                    tint = verde.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Delivered to (${deliveredMembers.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = verde.textPrimary,
                )
            }
            if (deliveredMembers.isEmpty()) {
                Text(
                    text = if (otherMemberUids.isEmpty()) "Only you are in this chat." else "Everyone has read this message.",
                    style = MaterialTheme.typography.bodySmall,
                    color = verde.textSecondary,
                    modifier = Modifier.padding(start = 26.dp),
                )
            } else {
                deliveredMembers.forEach { (_, name, photo) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        UserAvatar(name = name, photoUrl = photo, size = 38.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = name,
                            style = MaterialTheme.typography.bodyMedium,
                            color = verde.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = Icons.Filled.Done,
                            contentDescription = "Delivered",
                            tint = verde.textSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PollVotesSheet(
    message: ChatMessage,
    chat: ChatThread,
    currentUserId: String,
    publicUsers: List<UserPublic>,
    selfPhotoUrl: String? = null,
    onDismiss: () -> Unit,
) {
    val verde = LocalVerdeColors.current
    val options = message.pollOptions.orEmpty()
    val votes = message.pollVotes.orEmpty()
    val parsedVotes = remember(votes) {
        votes.mapValues { parsePollVoteIndices(it.value) }
    }
    val totalVoters = parsedVotes.count { it.value.isNotEmpty() }
    val totalBallots = options.indices.sumOf { idx -> parsedVotes.values.count { idx in it } }.coerceAtLeast(1)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("poll_votes_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Poll,
                    contentDescription = null,
                    tint = verde.accent,
                )
                Text(
                    text = "Poll details",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = verde.textPrimary,
                )
            }
            Text(
                text = message.pollQuestion ?: message.text,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = verde.textPrimary,
            )
            Text(
                text = buildString {
                    append(if (totalVoters == 1) "1 voter" else "$totalVoters voters")
                    append(" • ")
                    append(if (message.pollAllowMultiple) "Multiple answers allowed" else "Single choice")
                },
                style = MaterialTheme.typography.labelMedium,
                color = verde.textSecondary,
            )

            HorizontalDivider(color = verde.divider, thickness = 0.5.dp)

            options.forEachIndexed { idx, opt ->
                val voterUids = parsedVotes.filterValues { idx in it }.keys.toList()
                val frac = if (totalVoters == 0) 0f else {
                    if (message.pollAllowMultiple) voterUids.size.toFloat() / totalVoters.toFloat()
                    else voterUids.size.toFloat() / totalBallots.toFloat()
                }.coerceIn(0f, 1f)
                val pct = (frac * 100f).toInt()

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = verde.chipUnselectedBg,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = opt,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = verde.textPrimary,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${voterUids.size} ($pct%)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = verde.accent,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(verde.textSecondary.copy(alpha = 0.16f)),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(frac)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(verde.accent),
                            )
                        }
                        if (voterUids.isEmpty()) {
                            Text(
                                text = "No votes yet",
                                style = MaterialTheme.typography.bodySmall,
                                color = verde.textSecondary,
                            )
                        } else {
                            voterUids.forEach { vUid ->
                                val profile = publicUsers.firstOrNull { it.userId == vUid }
                                val name = profile?.displayName?.takeIf { it.isNotBlank() }
                                    ?: chat.memberNames[vUid]?.takeIf { it.isNotBlank() }
                                    ?: if (vUid == currentUserId) "You" else "Member"
                                val photo = if (vUid == currentUserId) profile?.photoUrl ?: selfPhotoUrl else profile?.photoUrl
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    UserAvatar(name = name, photoUrl = photo, size = 32.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = if (vUid == currentUserId) "$name (You)" else name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = verde.textPrimary,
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
