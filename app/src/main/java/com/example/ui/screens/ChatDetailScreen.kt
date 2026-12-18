package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.ScheduleSend
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.CallType
import com.example.data.ChatMessage
import com.example.data.ChatThread
import com.example.data.ChatType
import com.example.data.MediaHelper
import com.example.data.MessageType
import com.example.data.ScheduledMessageItem
import com.example.data.UiState
import com.example.data.UserPublic
import com.example.data.VoiceNotePlayer
import com.example.data.VoiceNoteRecorder
import com.example.ui.components.ChatWallpaperBackground
import com.example.ui.components.EffectParticlesOverlay
import com.example.ui.components.TimestampFormatter
import com.example.ui.components.UserAvatar
import com.example.ui.components.WhatsAppMessageBubble
import com.example.ui.components.pressScale
import com.example.ui.components.rememberCameraCaptureLauncher
import com.example.ui.theme.AttachAudioColor
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalVerdeColors
import com.example.ui.theme.MissedCallRed
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val quickReactions = listOf("👍", "❤️", "😂", "😮", "😢", "🙏")
private val emojiGrid = listOf(
    "😀", "😂", "🥰", "😎", "🤩", "🥳", "🤔", "😴",
    "❤️", "🔥", "✨", "🎉", "👏", "🙏", "👍", "💯",
    "☕", "🍕", "🚀", "📸", "🎵", "🌟", "💬", "✅",
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ChatDetailScreen(
    chat: ChatThread,
    allChats: List<ChatThread>,
    currentUserId: String,
    messagesState: UiState<List<ChatMessage>>,
    publicUsers: List<UserPublic>,
    selfPhotoUrl: String? = null,
    scheduledMessages: List<ScheduledMessageItem>,
    wallpaperId: String,
    readReceiptsEnabled: Boolean,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onSendText: (String, ChatMessage?, Boolean, String?) -> Unit,
    onScheduleMessage: (String, Long, Boolean, String?) -> Unit,
    onSendScheduledNow: (ScheduledMessageItem) -> Unit,
    onCancelScheduled: (String) -> Unit,
    onSendImage: (String, String, ChatMessage?) -> Unit,
    onSendVoiceNote: (String?, Long, List<Long>, ChatMessage?) -> Unit,
    onSendPoll: (String, List<String>) -> Unit,
    onSendLocation: (String, Double, Double) -> Unit,
    onSendDocument: (String) -> Unit,
    onSendSplitBill: (String, Double) -> Unit,
    onToggleSplitPaid: (ChatMessage) -> Unit,
    onPinMessage: (ChatMessage?) -> Unit,
    onForwardMessage: (ChatThread, ChatMessage) -> Unit,
    onToggleReaction: (ChatMessage, String) -> Unit,
    onToggleStar: (ChatMessage) -> Unit,
    onVotePoll: (ChatMessage, Int) -> Unit,
    onMarkRead: (ChatMessage) -> Unit,
    onEditMessage: (String, String) -> Unit,
    onDeleteForEveryone: (String) -> Unit,
    onDeleteForMe: (ChatMessage) -> Unit,
    onSetDisappearingTimer: (Long) -> Unit,
    onTypingChanged: (Boolean) -> Unit,
    onStartCall: (CallType) -> Unit,
    onOpenWallpaperSettings: () -> Unit,
    onPreviewNotification: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val verde = LocalVerdeColors.current

    var inputText by remember(chat.id) { mutableStateOf("") }
    var replyTarget by remember(chat.id) { mutableStateOf<ChatMessage?>(null) }
    var editingTarget by remember(chat.id) { mutableStateOf<ChatMessage?>(null) }
    var selectedMessage by remember(chat.id) { mutableStateOf<ChatMessage?>(null) }
    var showEmojiDrawer by remember(chat.id) { mutableStateOf(false) }
    var showAttachSheet by remember { mutableStateOf(false) }
    var showPollDialog by remember { mutableStateOf(false) }
    var showLocationDialog by remember { mutableStateOf(false) }
    var showDocumentDialog by remember { mutableStateOf(false) }
    var showSplitBillDialog by remember { mutableStateOf(false) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var showEffectPicker by remember { mutableStateOf(false) }
    var showEncryptionDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf<ChatMessage?>(null) }
    var showForwardSheet by remember { mutableStateOf<ChatMessage?>(null) }
    var showTimerDialog by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var lightboxImage by remember { mutableStateOf<String?>(null) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var inChatSearchOpen by remember { mutableStateOf(false) }
    var inChatQuery by remember { mutableStateOf("") }
    var micNotice by remember { mutableStateOf<String?>(null) }
    var pendingMediaUri by remember(chat.id) { mutableStateOf<Uri?>(null) }
    var isUploadingMedia by remember(chat.id) { mutableStateOf(false) }

    // Beyond-WhatsApp composer modes
    var burnAfterReadMode by remember(chat.id) { mutableStateOf(false) }
    var selectedEffect by remember(chat.id) { mutableStateOf<String?>(null) }
    var activeOverlayEffect by remember { mutableStateOf<String?>(null) }
    var overlayTriggerKey by remember { mutableIntStateOf(0) }
    var lastEffectMessageId by remember(chat.id) { mutableStateOf<String?>(null) }

    // Audio playback state
    val audioPlayer = remember(context) { VoiceNotePlayer(context) }
    var playingMsgId by remember { mutableStateOf<String?>(null) }
    var audioSpeed by remember { mutableFloatStateOf(1.0f) }
    var audioProgress by remember { mutableFloatStateOf(0f) }

    // Voice note recording state (supports hold-to-record, slide-left cancel, slide-up lock)
    val recorder = remember(context) { VoiceNoteRecorder(context) }
    var isRecording by remember { mutableStateOf(false) }
    var isRecordingLocked by remember { mutableStateOf(false) }
    var holdDragX by remember { mutableFloatStateOf(0f) }
    var holdDragY by remember { mutableFloatStateOf(0f) }
    var recordSeconds by remember { mutableLongStateOf(0L) }
    val recordWave = remember { mutableStateListOf<Long>() }

    var typingEventSeq by remember(chat.id) { mutableIntStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current

    // Live ticker for scheduled countdowns
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(scheduledMessages.size) {
        while (scheduledMessages.isNotEmpty()) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    LaunchedEffect(chat.id, typingEventSeq) {
        if (typingEventSeq == 0) {
            if (currentUserId in chat.typingUids) {
                onTypingChanged(false)
            }
            return@LaunchedEffect
        }
        delay(2500L)
        onTypingChanged(false)
    }

    DisposableEffect(chat.id, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                onTypingChanged(false)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            audioPlayer.stop()
            recorder.cancel()
            onTypingChanged(false)
        }
    }

    LaunchedEffect(playingMsgId) {
        while (playingMsgId != null) {
            audioProgress = audioPlayer.currentPositionProgress()
            delay(120L)
        }
        audioProgress = 0f
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordSeconds = 0L
            recordWave.clear()
            while (isRecording) {
                recordWave.add(recorder.pollAmplitude())
                delay(250L)
                if (recordWave.size % 4 == 0) {
                    recordSeconds += 1L
                }
            }
        }
    }

    val startRecording: (Boolean) -> Unit = { locked ->
        onTypingChanged(false)
        micNotice = null
        holdDragX = 0f
        holdDragY = 0f
        if (recorder.start()) {
            isRecordingLocked = locked
            isRecording = true
        } else {
            micNotice = "Unable to start microphone on this device"
        }
    }

    val finishAndSendVoiceNote: () -> Unit = {
        val (encodedAudio, dur) = recorder.stopAndEncode()
        val wave = recordWave.takeLast(24).ifEmpty { listOf(30L, 60L, 45L, 70L) }
        isRecording = false
        isRecordingLocked = false
        holdDragX = 0f
        holdDragY = 0f
        onSendVoiceNote(encodedAudio, dur, wave, replyTarget)
        replyTarget = null
    }

    val cancelRecording: () -> Unit = {
        recorder.cancel()
        isRecording = false
        isRecordingLocked = false
        holdDragX = 0f
        holdDragY = 0f
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startRecording(true)
        } else {
            micNotice = "Microphone permission is needed to record voice notes."
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingMediaUri = uri
        }
    }

    val launchCamera = rememberCameraCaptureLauncher(
        onPhotoCaptured = { uri -> pendingMediaUri = uri },
        onError = { msg -> micNotice = msg },
    )

    val messages = (messagesState as? UiState.Success)?.data ?: emptyList()
    val filteredMessages = remember(messages, inChatQuery) {
        val q = inChatQuery.trim().lowercase()
        if (q.isEmpty()) messages else messages.filter { it.text.lowercase().contains(q) }
    }
    val listState = rememberLazyListState()

    LaunchedEffect(filteredMessages.size) {
        if (filteredMessages.isNotEmpty()) {
            listState.animateScrollToItem(filteredMessages.size)
        }
        if (readReceiptsEnabled) {
            messages
                .filter { it.senderId != currentUserId && currentUserId !in it.readBy }
                .forEach { onMarkRead(it) }
        }
        val latest = messages.lastOrNull()
        if (latest != null && !latest.effect.isNullOrBlank() && latest.id != lastEffectMessageId && !latest.deletedForEveryone) {
            lastEffectMessageId = latest.id
            activeOverlayEffect = latest.effect
            overlayTriggerKey += 1
        }
    }

    val chatTitle = chat.resolveDisplayName(currentUserId)
    val isGroup = ChatType.fromRaw(chat.chatType) != ChatType.DIRECT
    val peerUid = chat.memberUids.firstOrNull { it != currentUserId }
    val peerOnline = peerUid != null && publicUsers.any { it.userId == peerUid && it.online }
    val someoneTyping = chat.typingUids.any { it != currentUserId }

    val subtitle = when {
        someoneTyping -> "typing..."
        chat.isSelfChat(currentUserId) -> "Message yourself"
        isGroup -> "${chat.memberUids.size} members"
        peerOnline -> "online"
        else -> "tap here for contact info"
    }

    val chatScheduled = remember(scheduledMessages, chat.id) {
        scheduledMessages.filter { it.chatId == chat.id }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (selectedMessage != null) {
                val msg = selectedMessage!!
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = EmeraldPrimary,
                        titleContentColor = Color.White,
                        navigationIconContentColor = Color.White,
                        actionIconContentColor = Color.White,
                    ),
                    navigationIcon = {
                        IconButton(onClick = { selectedMessage = null }) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear selection")
                        }
                    },
                    title = { Text("1 selected", fontWeight = FontWeight.SemiBold) },
                    actions = {
                        IconButton(onClick = {
                            replyTarget = msg
                            selectedMessage = null
                        }) {
                            Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = "Reply")
                        }
                        IconButton(onClick = {
                            onPinMessage(msg)
                            selectedMessage = null
                        }) {
                            Icon(Icons.Filled.PushPin, contentDescription = "Pin message")
                        }
                        IconButton(onClick = {
                            onToggleStar(msg)
                            selectedMessage = null
                        }) {
                            Icon(Icons.Filled.Star, contentDescription = "Star")
                        }
                        IconButton(onClick = {
                            clipboard.setText(AnnotatedString(msg.text))
                            selectedMessage = null
                        }) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy")
                        }
                        IconButton(onClick = {
                            showForwardSheet = msg
                            selectedMessage = null
                        }) {
                            Icon(Icons.AutoMirrored.Filled.Forward, contentDescription = "Forward")
                        }
                        if (msg.senderId == currentUserId &&
                            MessageType.fromRaw(msg.messageType) == MessageType.TEXT &&
                            !msg.deletedForEveryone
                        ) {
                            IconButton(onClick = {
                                editingTarget = msg
                                inputText = msg.text
                                selectedMessage = null
                            }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit")
                            }
                        }
                        IconButton(onClick = {
                            showDeleteDialog = msg
                            selectedMessage = null
                        }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete")
                        }
                    },
                )
            } else {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = verde.topBarContainer,
                    ),
                    navigationIcon = {
                        if (showBackButton) {
                            IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                            }
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showInfoDialog = true },
                        ) {
                            UserAvatar(
                                name = chatTitle,
                                photoUrl = chat.resolveAvatarUrl(currentUserId, publicUsers, selfPhotoUrl),
                                isGroup = isGroup,
                                isOnline = peerOnline,
                                size = 38.dp,
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = chatTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (someoneTyping) EmeraldPrimary else verde.textSecondary,
                                    maxLines = 1,
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = { onStartCall(CallType.VIDEO) }) {
                            Icon(Icons.Filled.Videocam, contentDescription = "Video call")
                        }
                        IconButton(onClick = { onStartCall(CallType.VOICE) }) {
                            Icon(Icons.Filled.Call, contentDescription = "Voice call")
                        }
                        Box {
                            IconButton(onClick = { showMoreMenu = true }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "Chat options")
                            }
                            DropdownMenu(
                                expanded = showMoreMenu,
                                onDismissRequest = { showMoreMenu = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text(if (isGroup) "Group info" else "View contact") },
                                    onClick = {
                                        showMoreMenu = false
                                        showInfoDialog = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Search") },
                                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                                    onClick = {
                                        showMoreMenu = false
                                        inChatSearchOpen = !inChatSearchOpen
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Schedule message") },
                                    leadingIcon = { Icon(Icons.Filled.ScheduleSend, contentDescription = null) },
                                    onClick = {
                                        showMoreMenu = false
                                        showScheduleDialog = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Disappearing messages") },
                                    leadingIcon = { Icon(Icons.Filled.Timer, contentDescription = null) },
                                    onClick = {
                                        showMoreMenu = false
                                        showTimerDialog = true
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Preview reply notification") },
                                    leadingIcon = { Icon(Icons.Filled.NotificationsActive, contentDescription = null) },
                                    onClick = {
                                        showMoreMenu = false
                                        onPreviewNotification()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Wallpaper") },
                                    onClick = {
                                        showMoreMenu = false
                                        onOpenWallpaperSettings()
                                    },
                                )
                            }
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .navigationBarsPadding(),
        ) {
            ChatWallpaperBackground(
                wallpaperId = wallpaperId,
                modifier = Modifier.fillMaxSize(),
            )

            Column(modifier = Modifier.fillMaxSize()) {
                AnimatedVisibility(visible = inChatSearchOpen) {
                    Surface(color = verde.topBarContainer, tonalElevation = 2.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = inChatQuery,
                                onValueChange = { inChatQuery = it },
                                placeholder = { Text("Search in conversation") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = {
                                inChatQuery = ""
                                inChatSearchOpen = false
                            }) {
                                Icon(Icons.Filled.Close, contentDescription = "Close in-chat search")
                            }
                        }
                    }
                }

                // Pinned Message Banner
                if (!chat.pinnedMessageId.isNullOrBlank()) {
                    Surface(
                        color = verde.topBarContainer,
                        tonalElevation = 1.5.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                val targetIdx = filteredMessages.indexOfFirst { it.id == chat.pinnedMessageId }
                                if (targetIdx >= 0) {
                                    scope.launch { listState.animateScrollToItem(targetIdx + 1) }
                                }
                            },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PushPin,
                                contentDescription = "Pinned message",
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pinned message",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldPrimary,
                                )
                                Text(
                                    text = chat.pinnedMessagePreview ?: "Tap to view",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = verde.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(onClick = { onPinMessage(null) }) {
                                Icon(Icons.Filled.Close, contentDescription = "Unpin message")
                            }
                        }
                    }
                }

                // Quick Reaction Bar when a message is selected
                AnimatedVisibility(visible = selectedMessage != null && !selectedMessage!!.deletedForEveryone) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(28.dp),
                            shadowElevation = 4.dp,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                quickReactions.forEach { emoji ->
                                    Text(
                                        text = emoji,
                                        fontSize = 24.sp,
                                        modifier = Modifier.clickable {
                                            selectedMessage?.let { onToggleReaction(it, emoji) }
                                            selectedMessage = null
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                // Messages List
                Box(modifier = Modifier.weight(1f)) {
                    when (messagesState) {
                        is UiState.Loading -> {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = EmeraldPrimary)
                            }
                        }
                        is UiState.Error -> {
                            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                                Text(messagesState.message, color = MaterialTheme.colorScheme.error)
                            }
                        }
                        is UiState.Success -> {
                            val e2eeBg = if (verde.isDark) Color(0xFF182229) else Color(0xFFFFF5C4)
                            val e2eeFg = if (verde.isDark) Color(0xFFFFD279) else Color(0xFF6B5900)

                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                // WhatsApp-style End-to-End Encryption Notice
                                item(key = "e2ee_notice") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 24.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Surface(
                                            color = e2eeBg,
                                            shape = RoundedCornerShape(10.dp),
                                            shadowElevation = 0.5.dp,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { showEncryptionDialog = true }
                                                .testTag("e2ee_notice_banner"),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.Top,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Lock,
                                                    contentDescription = "Encrypted",
                                                    tint = e2eeFg,
                                                    modifier = Modifier
                                                        .padding(top = 2.dp)
                                                        .size(13.dp),
                                                )
                                                Text(
                                                    text = stringResource(R.string.e2ee_banner_text),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = e2eeFg,
                                                    textAlign = TextAlign.Center,
                                                    lineHeight = 15.sp,
                                                )
                                            }
                                        }
                                    }
                                }

                                if (chat.disappearingSeconds > 0L) {
                                    item(key = "disappearing_notice") {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 6.dp, horizontal = 24.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Surface(
                                                color = verde.datePillBg,
                                                shape = RoundedCornerShape(10.dp),
                                            ) {
                                                Text(
                                                    text = "Disappearing messages are on. New messages disappear after ${chat.disappearingSeconds / 86400L} day(s).",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = verde.textSecondary,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                )
                                            }
                                        }
                                    }
                                }

                                itemsIndexed(filteredMessages, key = { _, m -> m.id }) { idx, msg ->
                                    val prevDay = if (idx > 0) TimestampFormatter.formatDayHeader(filteredMessages[idx - 1].createdAt) else null
                                    val currDay = TimestampFormatter.formatDayHeader(msg.createdAt)
                                    if (prevDay != currDay) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 8.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Surface(
                                                color = verde.datePillBg,
                                                shape = RoundedCornerShape(10.dp),
                                                shadowElevation = 0.5.dp,
                                            ) {
                                                Text(
                                                    text = currDay,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = verde.textSecondary,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                                )
                                            }
                                        }
                                    }

                                    WhatsAppMessageBubble(
                                        message = msg,
                                        currentUserId = currentUserId,
                                        isGroup = isGroup,
                                        isSelected = selectedMessage?.id == msg.id,
                                        isPlayingAudio = playingMsgId == msg.id,
                                        audioSpeed = audioSpeed,
                                        audioProgress = if (playingMsgId == msg.id) audioProgress else 0f,
                                        onTapMessage = {
                                            if (selectedMessage != null) {
                                                selectedMessage = if (selectedMessage?.id == msg.id) null else msg
                                            }
                                        },
                                        onLongPressMessage = { selectedMessage = msg },
                                        onSwipeReply = {
                                            editingTarget = null
                                            replyTarget = msg
                                        },
                                        onTapQuote = { quotedId ->
                                            val targetIdx = filteredMessages.indexOfFirst { it.id == quotedId }
                                            if (targetIdx >= 0) {
                                                scope.launch { listState.animateScrollToItem(targetIdx + 1) }
                                            }
                                        },
                                        onTapImage = { dataUrl -> lightboxImage = dataUrl },
                                        onToggleAudioPlay = {
                                            if (playingMsgId == msg.id) {
                                                audioPlayer.stop()
                                                playingMsgId = null
                                            } else {
                                                val started = audioPlayer.play(msg.mediaData, audioSpeed) {
                                                    playingMsgId = null
                                                }
                                                playingMsgId = if (started) msg.id else null
                                            }
                                        },
                                        onCycleAudioSpeed = {
                                            audioSpeed = when (audioSpeed) {
                                                1.0f -> 1.5f
                                                1.5f -> 2.0f
                                                else -> 1.0f
                                            }
                                            if (playingMsgId == msg.id) {
                                                audioPlayer.play(msg.mediaData, audioSpeed) {
                                                    playingMsgId = null
                                                }
                                            }
                                        },
                                        onVotePoll = { optIdx -> onVotePoll(msg, optIdx) },
                                        onTapReactionPill = { emoji -> onToggleReaction(msg, emoji) },
                                        onToggleSplitPaid = { onToggleSplitPaid(msg) },
                                        onTriggerBurnDelete = { onDeleteForEveryone(msg.id) },
                                        onReplayEffect = { effectName ->
                                            activeOverlayEffect = effectName
                                            overlayTriggerKey += 1
                                        },
                                    )
                                }
                            }
                        }
                    }
                }

                // Scheduled Messages Queue Banner
                AnimatedVisibility(visible = chatScheduled.isNotEmpty()) {
                    Surface(
                        color = verde.composerBackground,
                        shape = RoundedCornerShape(12.dp),
                        tonalElevation = 1.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                            chatScheduled.forEach { sched ->
                                val remaining = ((sched.sendAtMillis - nowMillis) / 1000L).coerceAtLeast(0L)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ScheduleSend,
                                        contentDescription = null,
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Scheduled (${remaining}s): ${sched.text}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = verde.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    TextButton(onClick = { onSendScheduledNow(sched) }) {
                                        Text("Send now")
                                    }
                                    IconButton(onClick = { onCancelScheduled(sched.id) }) {
                                        Icon(Icons.Filled.Close, contentDescription = "Cancel scheduled")
                                    }
                                }
                            }
                        }
                    }
                }

                // Active Composer Mode Chips (Burn-After-Read / Effect)
                AnimatedVisibility(visible = burnAfterReadMode || selectedEffect != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (burnAfterReadMode) {
                            Surface(
                                color = AttachAudioColor.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.clickable { burnAfterReadMode = false },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = AttachAudioColor,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "Secret 10s burn ON",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = AttachAudioColor,
                                    )
                                }
                            }
                        }
                        if (selectedEffect != null) {
                            Surface(
                                color = EmeraldPrimary.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.clickable { selectedEffect = null },
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "Effect: ${selectedEffect?.lowercase()?.replaceFirstChar { it.uppercase() }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = EmeraldPrimary,
                                    )
                                }
                            }
                        }
                    }
                }

                // Mic/Media Notice
                AnimatedVisibility(visible = micNotice != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = micNotice ?: "",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { micNotice = null }) {
                                Icon(Icons.Filled.Close, contentDescription = "Dismiss")
                            }
                        }
                    }
                }

                // Reply or Edit Banner
                val bannerTarget = editingTarget ?: replyTarget
                AnimatedVisibility(visible = bannerTarget != null) {
                    bannerTarget?.let { target ->
                        Surface(
                            color = verde.composerBackground,
                            shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(4.dp)
                                        .height(38.dp)
                                        .background(EmeraldPrimary),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (editingTarget != null) "Editing message" else target.senderName,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldPrimary,
                                    )
                                    Text(
                                        text = target.text.ifBlank { target.pollQuestion ?: target.messageType },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = verde.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(onClick = {
                                    if (editingTarget != null) inputText = ""
                                    replyTarget = null
                                    editingTarget = null
                                }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Cancel reply or edit")
                                }
                            }
                        }
                    }
                }

                // Composer Bar (Hold-to-Record + Locked Recording + Standard Text Bar)
                if (isRecording && isRecordingLocked) {
                    // Hands-free Locked Voice Note Recorder Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = verde.composerBackground,
                            shape = RoundedCornerShape(26.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(MissedCallRed),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "0:${recordSeconds.toString().padStart(2, '0')}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = verde.textPrimary,
                                )
                                Spacer(Modifier.width(10.dp))
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "Locked",
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Row(
                                    modifier = Modifier.weight(1f).height(22.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    recordWave.takeLast(18).forEach { amp ->
                                        Box(
                                            modifier = Modifier
                                                .width(3.dp)
                                                .height((amp * 0.2f).dp)
                                                .background(EmeraldPrimary, RoundedCornerShape(2.dp)),
                                        )
                                    }
                                }
                                IconButton(onClick = cancelRecording) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Cancel recording", tint = MissedCallRed)
                                }
                            }
                        }
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            color = EmeraldPrimary,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(48.dp)
                                .pressScale()
                                .clip(CircleShape)
                                .clickable { finishAndSendVoiceNote() }
                                .testTag("send_locked_voice_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send voice note", tint = Color.White)
                            }
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Slide-up-to-lock indicator above mic button while holding
                        AnimatedVisibility(
                            visible = isRecording && !isRecordingLocked,
                            modifier = Modifier.align(Alignment.End).padding(end = 12.dp, bottom = 4.dp),
                        ) {
                            Surface(
                                color = verde.composerBackground,
                                shape = RoundedCornerShape(20.dp),
                                shadowElevation = 3.dp,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = "Slide up to lock",
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "↑ Lock",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = verde.textSecondary,
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            if (isRecording && !isRecordingLocked) {
                                // Active hold-to-record pill with Slide-to-cancel
                                Surface(
                                    color = verde.composerBackground,
                                    shape = RoundedCornerShape(26.dp),
                                    tonalElevation = 1.dp,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(MissedCallRed),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "0:${recordSeconds.toString().padStart(2, '0')}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = verde.textPrimary,
                                        )
                                        Spacer(Modifier.weight(1f))
                                        Text(
                                            text = "‹ Slide to cancel",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (holdDragX < -100f) MissedCallRed else verde.textSecondary,
                                            modifier = Modifier.offset {
                                                IntOffset((holdDragX * 0.25f).roundToInt(), 0)
                                            },
                                        )
                                    }
                                }
                            } else {
                                // Standard Text Composer Pill
                                Surface(
                                    color = verde.composerBackground,
                                    shape = RoundedCornerShape(26.dp),
                                    tonalElevation = 1.dp,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 4.dp),
                                    ) {
                                        IconButton(onClick = { showEmojiDrawer = !showEmojiDrawer }) {
                                            Icon(
                                                imageVector = if (showEmojiDrawer) Icons.Filled.Keyboard else Icons.Filled.EmojiEmotions,
                                                contentDescription = "Emoji",
                                                tint = verde.textSecondary,
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(vertical = 10.dp),
                                        ) {
                                            if (inputText.isEmpty()) {
                                                Text(
                                                    text = stringResource(id = R.string.message_input_hint),
                                                    color = verde.textSecondary,
                                                    fontSize = 16.sp,
                                                )
                                            }
                                            BasicTextField(
                                                value = inputText,
                                                onValueChange = { next ->
                                                    val changed = next != inputText
                                                    inputText = next
                                                    if (next.isBlank()) {
                                                        onTypingChanged(false)
                                                    } else if (changed) {
                                                        typingEventSeq += 1
                                                        onTypingChanged(true)
                                                    }
                                                },
                                                textStyle = TextStyle(
                                                    color = verde.textPrimary,
                                                    fontSize = 16.sp,
                                                ),
                                                cursorBrush = SolidColor(EmeraldPrimary),
                                                maxLines = 5,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("message_input"),
                                            )
                                        }
                                        IconButton(
                                            onClick = { burnAfterReadMode = !burnAfterReadMode },
                                            modifier = Modifier.testTag("burn_toggle_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.LocalFireDepartment,
                                                contentDescription = "Toggle burn after reading",
                                                tint = if (burnAfterReadMode) AttachAudioColor else verde.textSecondary,
                                            )
                                        }
                                        IconButton(
                                            onClick = { showEffectPicker = true },
                                            modifier = Modifier.testTag("effect_picker_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.AutoAwesome,
                                                contentDescription = "Message celebration effect",
                                                tint = if (selectedEffect != null) EmeraldPrimary else verde.textSecondary,
                                            )
                                        }
                                        IconButton(
                                            onClick = { showAttachSheet = true },
                                            modifier = Modifier.testTag("attach_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.AttachFile,
                                                contentDescription = "Attach",
                                                tint = verde.textSecondary,
                                            )
                                        }
                                        if (inputText.isBlank()) {
                                            IconButton(
                                                onClick = launchCamera,
                                                modifier = Modifier.testTag("composer_camera_button"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.CameraAlt,
                                                    contentDescription = "Open camera",
                                                    tint = verde.textSecondary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.width(6.dp))

                            AnimatedContent(
                                targetState = inputText.isNotBlank() && !isRecording,
                                transitionSpec = {
                                    (scaleIn(
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMedium,
                                        )
                                    ) + fadeIn()) togetherWith (scaleOut() + fadeOut())
                                },
                                label = "sendMicMorph",
                            ) { showSend ->
                                if (showSend) {
                                    Surface(
                                        color = EmeraldPrimary,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .pressScale()
                                            .clip(CircleShape)
                                            .clickable {
                                                val editMsg = editingTarget
                                                if (editMsg != null) {
                                                    onEditMessage(editMsg.id, inputText)
                                                    editingTarget = null
                                                } else {
                                                    val effectToPlay = selectedEffect
                                                    onSendText(inputText, replyTarget, burnAfterReadMode, effectToPlay)
                                                    if (!effectToPlay.isNullOrBlank()) {
                                                        activeOverlayEffect = effectToPlay
                                                        overlayTriggerKey += 1
                                                    }
                                                    replyTarget = null
                                                    burnAfterReadMode = false
                                                    selectedEffect = null
                                                }
                                                inputText = ""
                                                onTypingChanged(false)
                                            }
                                            .testTag("send_or_mic_button"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Send,
                                                contentDescription = "Send message",
                                                tint = Color.White,
                                            )
                                        }
                                    }
                                } else {
                                    // Hold-to-Record Mic Button (slide left to cancel, slide up to lock, release to send)
                                    Surface(
                                        color = if (isRecording) Color(0xFF00C853) else EmeraldPrimary,
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .offset {
                                                IntOffset(
                                                    holdDragX.coerceIn(-160f, 0f).roundToInt(),
                                                    holdDragY.coerceIn(-140f, 0f).roundToInt(),
                                                )
                                            }
                                            .size(if (isRecording) 56.dp else 48.dp)
                                            .clip(CircleShape)
                                            .pointerInput(chat.id) {
                                                awaitEachGesture {
                                                    val down = awaitFirstDown(requireUnconsumed = false)
                                                    val granted = ContextCompat.checkSelfPermission(
                                                        context,
                                                        Manifest.permission.RECORD_AUDIO,
                                                    ) == PackageManager.PERMISSION_GRANTED
                                                    if (!granted) {
                                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                        return@awaitEachGesture
                                                    }

                                                    startRecording(false)
                                                    while (true) {
                                                        val event = awaitPointerEvent()
                                                        val change = event.changes.firstOrNull { it.id == down.id }
                                                            ?: event.changes.firstOrNull()
                                                        if (change == null || !change.pressed) {
                                                            if (isRecording && !isRecordingLocked) {
                                                                finishAndSendVoiceNote()
                                                            }
                                                            break
                                                        }
                                                        holdDragX = (change.position.x - down.position.x).coerceAtMost(0f)
                                                        holdDragY = (change.position.y - down.position.y).coerceAtMost(0f)
                                                        if (holdDragX < -180f) {
                                                            cancelRecording()
                                                            break
                                                        }
                                                        if (holdDragY < -140f) {
                                                            isRecordingLocked = true
                                                            holdDragX = 0f
                                                            holdDragY = 0f
                                                            break
                                                        }
                                                    }
                                                }
                                            }
                                            .testTag("send_or_mic_button"),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Filled.Mic,
                                                contentDescription = "Hold to record voice note",
                                                tint = Color.White,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Emoji Drawer
                AnimatedVisibility(visible = showEmojiDrawer) {
                    Surface(color = verde.composerBackground, modifier = Modifier.fillMaxWidth()) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            maxItemsInEachRow = 8,
                        ) {
                            emojiGrid.forEach { emoji ->
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .clickable {
                                            inputText += emoji
                                            typingEventSeq += 1
                                            onTypingChanged(true)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(emoji, fontSize = 24.sp)
                                }
                            }
                        }
                    }
                }
            }

            // Full-Screen Celebration Particle Overlay
            EffectParticlesOverlay(
                effectType = activeOverlayEffect,
                triggerKey = overlayTriggerKey,
                onFinished = { activeOverlayEffect = null },
            )
        }
    }

    if (showAttachSheet) {
        AttachmentPickerSheet(
            onDismiss = { showAttachSheet = false },
            onPickGallery = {
                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onOpenCamera = launchCamera,
            onQuickVoiceNote = {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO,
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) startRecording(true)
                else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            onOpenPoll = { showPollDialog = true },
            onOpenLocation = { showLocationDialog = true },
            onOpenDocument = { showDocumentDialog = true },
            onOpenSplitBill = { showSplitBillDialog = true },
            onOpenSchedule = { showScheduleDialog = true },
        )
    }

    pendingMediaUri?.let { uri ->
        MediaPreviewDialog(
            uri = uri,
            initialCaption = inputText,
            sendButtonLabel = "Send",
            isSending = isUploadingMedia,
            onCancel = {
                if (!isUploadingMedia) pendingMediaUri = null
            },
            onSend = { caption ->
                scope.launch {
                    isUploadingMedia = true
                    val encoded = MediaHelper.encodeUriToDataUrl(context, uri)
                    isUploadingMedia = false
                    if (encoded != null) {
                        onSendImage(caption, encoded, replyTarget)
                        inputText = ""
                        replyTarget = null
                        onTypingChanged(false)
                        pendingMediaUri = null
                    } else {
                        pendingMediaUri = null
                        micNotice = "Could not compress selected image."
                    }
                }
            },
        )
    }

    if (showEncryptionDialog) {
        EncryptionInfoDialog(onDismiss = { showEncryptionDialog = false })
    }

    if (showScheduleDialog) {
        ScheduleMessageDialog(
            initialText = inputText,
            onDismiss = { showScheduleDialog = false },
            onSchedule = { msgText, delaySec ->
                showScheduleDialog = false
                onScheduleMessage(msgText, delaySec, burnAfterReadMode, selectedEffect)
                inputText = ""
                burnAfterReadMode = false
                selectedEffect = null
                onTypingChanged(false)
            },
        )
    }

    if (showEffectPicker) {
        MessageEffectPickerDialog(
            currentEffect = selectedEffect,
            onDismiss = { showEffectPicker = false },
            onSelectEffect = { selectedEffect = it },
        )
    }

    if (showSplitBillDialog) {
        SplitBillDialog(
            memberCount = chat.memberUids.size,
            onDismiss = { showSplitBillDialog = false },
            onSendSplitBill = { title, total ->
                showSplitBillDialog = false
                onSendSplitBill(title, total)
            },
        )
    }

    if (showPollDialog) {
        CreatePollDialog(
            onDismiss = { showPollDialog = false },
            onCreatePoll = { q, opts ->
                showPollDialog = false
                onSendPoll(q, opts)
            },
        )
    }

    if (showLocationDialog) {
        ShareLocationDialog(
            onDismiss = { showLocationDialog = false },
            onShareLocation = { name, lat, lng ->
                showLocationDialog = false
                onSendLocation(name, lat, lng)
            },
        )
    }

    if (showDocumentDialog) {
        ShareDocumentDialog(
            onDismiss = { showDocumentDialog = false },
            onShareDocument = { docName ->
                showDocumentDialog = false
                onSendDocument(docName)
            },
        )
    }

    showDeleteDialog?.let { target ->
        DeleteMessageDialog(
            canDeleteForEveryone = target.senderId == currentUserId && !target.deletedForEveryone,
            onDismiss = { showDeleteDialog = null },
            onDeleteForMe = {
                onDeleteForMe(target)
                showDeleteDialog = null
            },
            onDeleteForEveryone = {
                onDeleteForEveryone(target.id)
                showDeleteDialog = null
            },
        )
    }

    showForwardSheet?.let { msg ->
        ForwardMessageSheet(
            currentUserId = currentUserId,
            chats = allChats,
            message = msg,
            publicUsers = publicUsers,
            selfPhotoUrl = selfPhotoUrl,
            onDismiss = { showForwardSheet = null },
            onForwardTo = { targetChat -> onForwardMessage(targetChat, msg) },
        )
    }

    if (showTimerDialog) {
        DisappearingTimerDialog(
            currentSeconds = chat.disappearingSeconds,
            onDismiss = { showTimerDialog = false },
            onSelect = { secs ->
                showTimerDialog = false
                onSetDisappearingTimer(secs)
            },
        )
    }

    if (showInfoDialog) {
        ChatInfoDialog(
            chat = chat,
            currentUserId = currentUserId,
            publicUsers = publicUsers,
            selfPhotoUrl = selfPhotoUrl,
            onDismiss = { showInfoDialog = false },
        )
    }

    lightboxImage?.let { dataUrl ->
        ImageLightboxDialog(dataUrl = dataUrl, onDismiss = { lightboxImage = null })
    }
}
