package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.Channel
import com.example.data.ChannelPost
import com.example.data.MediaHelper
import com.example.data.StatusType
import com.example.data.StatusUpdate
import com.example.data.UiState
import com.example.data.UserPrivate
import com.example.ui.components.Base64Image
import com.example.ui.components.TimestampFormatter
import com.example.ui.components.UserAvatar
import com.example.ui.components.pressScale
import com.example.ui.components.rememberCameraCaptureLauncher
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalVerdeColors
import com.example.ui.theme.StatusRingSeen
import com.example.ui.theme.StatusRingUnseen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val statusBgPalette = listOf(
    0xFF00A884L,
    0xFF1E88E5L,
    0xFF8E24AAL,
    0xFFD81B60L,
    0xFFF4511EL,
    0xFF263238L,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpdatesTab(
    currentUserId: String,
    userPrivate: UserPrivate?,
    statusesState: UiState<List<StatusUpdate>>,
    channelsState: UiState<List<Channel>>,
    onPostStatus: (StatusType, String, Long, String?) -> Unit,
    onMarkStatusViewed: (StatusUpdate) -> Unit,
    onCreateChannel: (String, String) -> Unit,
    onToggleFollowChannel: (Channel) -> Unit,
    onOpenChannelPosts: @Composable (String) -> UiState<List<ChannelPost>>,
    onPostToChannel: (String, String) -> Unit,
    onNotice: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val verde = LocalVerdeColors.current

    var showTextStatusComposer by remember { mutableStateOf(false) }
    var showPhotoSourceSheet by remember { mutableStateOf(false) }
    var pendingStatusPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var isUploadingStatusPhoto by remember { mutableStateOf(false) }
    var activeStatusGroup by remember { mutableStateOf<List<StatusUpdate>?>(null) }
    var showCreateChannelDialog by remember { mutableStateOf(false) }
    var activeChannel by remember { mutableStateOf<Channel?>(null) }

    val photoStatusPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingStatusPhotoUri = uri
        }
    }

    val launchCameraForStatus = rememberCameraCaptureLauncher(
        onPhotoCaptured = { uri -> pendingStatusPhotoUri = uri },
        onError = onNotice,
    )

    val statuses = (statusesState as? UiState.Success)?.data ?: emptyList()
    val channels = (channelsState as? UiState.Success)?.data ?: emptyList()
    val myStatuses = statuses.filter { it.authorId == currentUserId }
    val groupedPeerStatuses = statuses
        .filter { it.authorId != currentUserId }
        .groupBy { it.authorId }
        .values
        .toList()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = verde.topBarContainer),
                title = {
                    Text(
                        text = "Updates",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 21.sp,
                    )
                },
            )
        },
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                SmallFloatingActionButton(
                    onClick = { showTextStatusComposer = true },
                    containerColor = verde.composerBackground,
                    contentColor = verde.textPrimary,
                    modifier = Modifier
                        .pressScale()
                        .testTag("text_status_fab"),
                ) {
                    Icon(Icons.Filled.Edit, contentDescription = "Text status")
                }
                FloatingActionButton(
                    onClick = { showPhotoSourceSheet = true },
                    containerColor = EmeraldPrimary,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .pressScale()
                        .testTag("photo_status_fab"),
                ) {
                    Icon(Icons.Filled.PhotoCamera, contentDescription = "Photo status")
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 110.dp),
        ) {
            item(key = "status_header") {
                Text(
                    text = "Status",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }

            item(key = "status_tray") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // My status card
                    item(key = "my_status") {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(74.dp)
                                .clickable {
                                    if (myStatuses.isNotEmpty()) {
                                        activeStatusGroup = myStatuses
                                    } else {
                                        showTextStatusComposer = true
                                    }
                                },
                        ) {
                            Box(contentAlignment = Alignment.BottomEnd) {
                                val ringColor = if (myStatuses.isNotEmpty()) StatusRingUnseen else Color.Transparent
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .border(2.5.dp, ringColor, CircleShape)
                                        .padding(4.dp),
                                ) {
                                    UserAvatar(
                                        name = userPrivate?.displayName ?: "You",
                                        photoUrl = userPrivate?.photoUrl,
                                        size = 56.dp,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(EmeraldPrimary)
                                        .border(2.dp, MaterialTheme.colorScheme.background, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Add status",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "My status",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (myStatuses.isEmpty() && groupedPeerStatuses.isEmpty()) {
                        item(key = "empty_status_hint") {
                            Box(
                                contentAlignment = Alignment.CenterStart,
                                modifier = Modifier
                                    .height(78.dp)
                                    .padding(start = 4.dp, end = 16.dp),
                            ) {
                                Text(
                                    text = "No statuses yet.\nTap My status or the camera button to post one.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = verde.textSecondary,
                                )
                            }
                        }
                    }

                    items(groupedPeerStatuses, key = { it.first().authorId }) { group ->
                        val head = group.first()
                        val hasUnseen = group.any { currentUserId !in it.viewedBy }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(74.dp)
                                .clickable { activeStatusGroup = group },
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .border(
                                        2.5.dp,
                                        if (hasUnseen) StatusRingUnseen else StatusRingSeen,
                                        CircleShape,
                                    )
                                    .padding(4.dp),
                            ) {
                                UserAvatar(
                                    name = head.authorName,
                                    photoUrl = head.authorPhotoUrl,
                                    size = 56.dp,
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = head.authorName,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            item(key = "channels_divider") {
                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = verde.divider, thickness = 0.5.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Channels",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = { showCreateChannelDialog = true },
                        modifier = Modifier.testTag("create_channel_button"),
                    ) {
                        Text("+ Create")
                    }
                }
            }

            if (channels.isEmpty()) {
                item(key = "empty_channels") {
                    Text(
                        text = "Create a public channel to broadcast updates and announcements to followers.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = verde.textSecondary,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }
            } else {
                items(channels, key = { it.id }) { channel ->
                    val isFollowing = currentUserId in channel.followerUids
                    ListItem(
                        headlineContent = {
                            Text(channel.name, fontWeight = FontWeight.SemiBold)
                        },
                        supportingContent = {
                            Text(
                                text = "${channel.followerCount} followers • ${channel.lastPostText}",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        leadingContent = {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(EmeraldPrimary.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Filled.Campaign, contentDescription = null, tint = EmeraldPrimary)
                            }
                        },
                        trailingContent = {
                            if (isFollowing) {
                                OutlinedButton(onClick = { onToggleFollowChannel(channel) }) {
                                    Text("Following")
                                }
                            } else {
                                Button(
                                    onClick = { onToggleFollowChannel(channel) },
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                ) {
                                    Text("Follow")
                                }
                            }
                        },
                        modifier = Modifier.clickable { activeChannel = channel },
                    )
                }
            }
        }
    }

    if (showPhotoSourceSheet) {
        ModalBottomSheet(onDismissRequest = { showPhotoSourceSheet = false }) {
            Column(modifier = Modifier.padding(bottom = 24.dp)) {
                Text(
                    text = "Share photo status",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                )
                ListItem(
                    headlineContent = { Text("Take photo") },
                    leadingContent = {
                        Icon(Icons.Filled.PhotoCamera, contentDescription = null, tint = EmeraldPrimary)
                    },
                    modifier = Modifier.clickable {
                        showPhotoSourceSheet = false
                        launchCameraForStatus()
                    },
                )
                ListItem(
                    headlineContent = { Text("Choose from gallery") },
                    leadingContent = {
                        Icon(Icons.Filled.Image, contentDescription = null, tint = EmeraldPrimary)
                    },
                    modifier = Modifier.clickable {
                        showPhotoSourceSheet = false
                        photoStatusPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                )
            }
        }
    }

    pendingStatusPhotoUri?.let { uri ->
        MediaPreviewDialog(
            uri = uri,
            sendButtonLabel = "Share status",
            isSending = isUploadingStatusPhoto,
            onCancel = {
                if (!isUploadingStatusPhoto) pendingStatusPhotoUri = null
            },
            onSend = { caption ->
                scope.launch {
                    isUploadingStatusPhoto = true
                    val encoded = MediaHelper.encodeUriToDataUrl(context, uri)
                    isUploadingStatusPhoto = false
                    if (encoded != null) {
                        onPostStatus(
                            StatusType.IMAGE,
                            caption.ifBlank { "Photo update" },
                            0xFF0B141AL,
                            encoded,
                        )
                        pendingStatusPhotoUri = null
                    } else {
                        pendingStatusPhotoUri = null
                        onNotice("Could not process selected photo.")
                    }
                }
            },
        )
    }

    if (showTextStatusComposer) {
        TextStatusComposerDialog(
            onDismiss = { showTextStatusComposer = false },
            onPost = { text, bgHex ->
                showTextStatusComposer = false
                onPostStatus(StatusType.TEXT, text, bgHex, null)
            },
        )
    }

    activeStatusGroup?.let { group ->
        StatusViewerDialog(
            statuses = group,
            onViewed = onMarkStatusViewed,
            onDismiss = { activeStatusGroup = null },
        )
    }

    if (showCreateChannelDialog) {
        CreateChannelDialog(
            onDismiss = { showCreateChannelDialog = false },
            onCreate = { name, desc ->
                showCreateChannelDialog = false
                onCreateChannel(name, desc)
            },
        )
    }

    activeChannel?.let { channel ->
        val postsState = onOpenChannelPosts(channel.id)
        ChannelPostsSheet(
            channel = channel,
            isOwner = channel.ownerId == currentUserId,
            postsState = postsState,
            onDismiss = { activeChannel = null },
            onPublishPost = { text -> onPostToChannel(channel.id, text) },
        )
    }
}

@Composable
private fun TextStatusComposerDialog(
    onDismiss: () -> Unit,
    onPost: (String, Long) -> Unit,
) {
    var text by remember { mutableStateOf("") }
    var colorIdx by remember { mutableIntStateOf(0) }
    val bgColor = Color(statusBgPalette[colorIdx])

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgColor)
                .padding(20.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = Color.White)
                }
                TextButton(
                    onClick = { colorIdx = (colorIdx + 1) % statusBgPalette.size },
                ) {
                    Text("Change color", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }

            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("Type a status", color = Color.White.copy(alpha = 0.7f)) },
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center)
                    .testTag("status_text_input"),
            )

            FloatingActionButton(
                onClick = {
                    if (text.isNotBlank()) onPost(text, statusBgPalette[colorIdx])
                },
                containerColor = EmeraldPrimary,
                contentColor = Color.White,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 16.dp),
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Post status")
            }
        }
    }
}

@Composable
private fun StatusViewerDialog(
    statuses: List<StatusUpdate>,
    onViewed: (StatusUpdate) -> Unit,
    onDismiss: () -> Unit,
) {
    var index by remember { mutableIntStateOf(0) }
    var progress by remember(index) { mutableFloatStateOf(0f) }
    val current = statuses.getOrNull(index) ?: return

    LaunchedEffect(current.id) {
        onViewed(current)
        progress = 0f
        while (progress < 1f) {
            delay(50L)
            progress += 0.01f
        }
        if (index < statuses.lastIndex) {
            index += 1
        } else {
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(current.backgroundColorHex))
                .clickable {
                    if (index < statuses.lastIndex) index += 1 else onDismiss()
                },
        ) {
            if (StatusType.fromRaw(current.statusType) == StatusType.IMAGE && !current.mediaData.isNullOrBlank()) {
                Base64Image(
                    dataUrl = current.mediaData,
                    contentDescription = "Status photo",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
                if (current.text.isNotBlank() && current.text != "Photo update") {
                    Surface(
                        color = Color.Black.copy(alpha = 0.55f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 72.dp),
                    ) {
                        Text(
                            text = current.text,
                            color = Color.White,
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                        )
                    }
                }
            } else {
                Text(
                    text = current.text,
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(32.dp),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 12.dp, vertical = 18.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    statuses.forEachIndexed { idx, _ ->
                        LinearProgressIndicator(
                            progress = {
                                when {
                                    idx < index -> 1f
                                    idx == index -> progress
                                    else -> 0f
                                }
                            },
                            color = Color.White,
                            trackColor = Color.White.copy(alpha = 0.3f),
                            modifier = Modifier
                                .weight(1f)
                                .height(3.dp),
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    UserAvatar(name = current.authorName, photoUrl = current.authorPhotoUrl, size = 38.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(current.authorName, color = Color.White, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = TimestampFormatter.formatMessageTime(current.createdAt),
                            color = Color.White.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close status", tint = Color.White)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 28.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Visibility, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${current.viewedBy.size} view(s)",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
private fun CreateChannelDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create channel") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Channel name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onCreate(name, desc) },
                enabled = name.isNotBlank(),
            ) { Text("Create") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChannelPostsSheet(
    channel: Channel,
    isOwner: Boolean,
    postsState: UiState<List<ChannelPost>>,
    onDismiss: () -> Unit,
    onPublishPost: (String) -> Unit,
) {
    var postText by remember { mutableStateOf("") }
    val posts = (postsState as? UiState.Success)?.data ?: emptyList()

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text(channel.name, style = MaterialTheme.typography.titleLarge)
            Text(
                text = channel.description,
                style = MaterialTheme.typography.bodySmall,
                color = LocalVerdeColors.current.textSecondary,
            )
            Spacer(Modifier.height(12.dp))
            if (isOwner) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = postText,
                        onValueChange = { postText = it },
                        placeholder = { Text("Broadcast an update...") },
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (postText.isNotBlank()) {
                                onPublishPost(postText)
                                postText = ""
                            }
                        },
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Publish", tint = EmeraldPrimary)
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
            LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                items(posts, key = { it.id }) { post ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(post.text, style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = TimestampFormatter.formatMessageTime(post.createdAt),
                                style = MaterialTheme.typography.labelSmall,
                                color = LocalVerdeColors.current.textSecondary,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
