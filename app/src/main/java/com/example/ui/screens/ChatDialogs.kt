package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Hd
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Poll
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ScheduleSend
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.data.UserPublic
import com.example.ui.components.Base64Image
import com.example.ui.components.UserAvatar
import com.example.ui.components.pressScale
import com.example.ui.theme.AttachAudioColor
import com.example.ui.theme.AttachCameraColor
import com.example.ui.theme.AttachDocumentColor
import com.example.ui.theme.AttachGalleryColor
import com.example.ui.theme.AttachLocationColor
import com.example.ui.theme.AttachPollColor
import com.example.ui.theme.EmeraldPrimary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AttachmentPickerSheet(
    onDismiss: () -> Unit,
    onPickGallery: () -> Unit,
    onOpenCamera: () -> Unit,
    onQuickVoiceNote: () -> Unit,
    onOpenPoll: () -> Unit,
    onOpenLocation: () -> Unit,
    onOpenDocument: () -> Unit,
    onOpenSplitBill: () -> Unit = {},
    onOpenSchedule: () -> Unit = {},
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                AttachmentTile("Document", Icons.Filled.Description, AttachDocumentColor) {
                    onDismiss()
                    onOpenDocument()
                }
                AttachmentTile("Gallery", Icons.Filled.Image, AttachGalleryColor) {
                    onDismiss()
                    onPickGallery()
                }
                AttachmentTile("Camera", Icons.Filled.CameraAlt, AttachCameraColor) {
                    onDismiss()
                    onOpenCamera()
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                AttachmentTile("Audio", Icons.Filled.Mic, AttachAudioColor) {
                    onDismiss()
                    onQuickVoiceNote()
                }
                AttachmentTile("Location", Icons.Filled.LocationOn, AttachLocationColor) {
                    onDismiss()
                    onOpenLocation()
                }
                AttachmentTile("Poll", Icons.Filled.Poll, AttachPollColor) {
                    onDismiss()
                    onOpenPoll()
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                AttachmentTile("Split Bill", Icons.Filled.ReceiptLong, EmeraldPrimary) {
                    onDismiss()
                    onOpenSplitBill()
                }
                AttachmentTile("Schedule", Icons.Filled.ScheduleSend, Color(0xFF00897B)) {
                    onDismiss()
                    onOpenSchedule()
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun AttachmentTile(
    label: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(color),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium)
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
    onCreatePoll: (String, List<String>) -> Unit,
) {
    var question by remember { mutableStateOf("") }
    val options = remember { mutableStateListOf("", "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create poll") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = { Text("Ask question") },
                    modifier = Modifier.fillMaxWidth().testTag("poll_question_input"),
                )
                options.forEachIndexed { idx, value ->
                    OutlinedTextField(
                        value = value,
                        onValueChange = { options[idx] = it },
                        label = { Text("Option ${idx + 1}") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (options.size < 5) {
                    TextButton(onClick = { options.add("") }) {
                        Text("+ Add option")
                    }
                }
            }
        },
        confirmButton = {
            val validOptions = options.map { it.trim() }.filter { it.isNotEmpty() }
            TextButton(
                onClick = { onCreatePoll(question.trim(), validOptions) },
                enabled = question.isNotBlank() && validOptions.size >= 2,
                modifier = Modifier.testTag("poll_send_button"),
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
            Text("Choose whether to remove this message only from your view or for everyone in the chat.")
        },
        confirmButton = {
            Column(horizontalAlignment = Alignment.End) {
                if (canDeleteForEveryone) {
                    TextButton(onClick = onDeleteForEveryone) {
                        Text("Delete for everyone", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDeleteForMe) {
                    Text("Delete for me")
                }
                TextButton(onClick = onDismiss) {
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
    message: ChatMessage,
    publicUsers: List<UserPublic> = emptyList(),
    selfPhotoUrl: String? = null,
    onDismiss: () -> Unit,
    onForwardTo: (ChatThread) -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.padding(bottom = 24.dp)) {
            Text(
                text = "Forward to...",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                items(chats, key = { it.id }) { target ->
                    val title = target.resolveDisplayName(currentUserId)
                    ListItem(
                        headlineContent = { Text(title, fontWeight = FontWeight.Medium) },
                        leadingContent = {
                            UserAvatar(
                                name = title,
                                photoUrl = target.resolveAvatarUrl(currentUserId, publicUsers, selfPhotoUrl),
                                isGroup = ChatType.fromRaw(target.chatType) != ChatType.DIRECT,
                                size = 42.dp,
                            )
                        },
                        modifier = Modifier.clickable {
                            onForwardTo(target)
                            onDismiss()
                        },
                    )
                }
            }
        }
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
    initialCaption: String = "",
    sendButtonLabel: String = "Send",
    isSending: Boolean = false,
    onCancel: () -> Unit,
    onSend: (String) -> Unit,
) {
    val context = LocalContext.current
    var caption by remember(uri) { mutableStateOf(initialCaption) }
    var dimensionsLabel by remember(uri) { mutableStateOf<String?>(null) }

    LaunchedEffect(uri) {
        dimensionsLabel = MediaHelper.getImageDimensionsLabel(context, uri)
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
            AsyncImage(
                model = uri,
                contentDescription = "Selected media preview",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = 140.dp, top = 56.dp),
            )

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
