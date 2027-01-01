package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.content.MediaType
import androidx.compose.foundation.content.ReceiveContentListener
import androidx.compose.foundation.content.TransferableContent
import androidx.compose.foundation.content.consume
import androidx.compose.foundation.content.contentReceiver
import androidx.compose.foundation.content.hasMediaType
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Forward
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.GifBox
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScheduleSend
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import java.util.Calendar
import java.util.TimeZone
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.example.data.MediaPreviewDraft
import com.example.data.MessageType
import com.example.data.PendingMediaUpload
import com.example.data.SavedSticker
import com.example.data.ScheduledMessageItem
import com.example.data.UiState
import com.example.data.UserPublic
import com.example.data.VerdeAiClient
import com.example.data.VerdeAiModel
import com.example.data.VoiceNotePlayer
import com.example.data.VoiceNoteRecorder
import com.example.ui.components.ChatWallpaperBackground
import com.example.ui.components.EffectParticlesOverlay
import com.example.ui.components.NativeMediaPlayerDialog
import com.example.ui.components.PendingUploadMessageBubble
import com.example.ui.components.PhotoViewerDialog
import com.example.ui.components.TimestampFormatter
import com.example.ui.components.TypingIndicatorBubble
import com.example.ui.components.UserAvatar
import com.example.ui.components.VerdeAiRing
import com.example.ui.components.VerdeMarkdownContent
import com.example.ui.components.WhatsAppMessageBubble
import com.example.ui.components.pressScale
import com.example.ui.components.rememberCameraCaptureLauncher
import com.example.ui.components.rememberVideoCaptureLauncher
import com.example.ui.theme.AttachAudioColor
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.LocalVerdeColors
import com.example.ui.theme.MissedCallRed
import com.example.ui.theme.ThemePreference
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val quickReactions = listOf("👍", "❤️", "😂", "😮", "😢", "🙏")
private val expandedReactions = listOf(
    "👍", "❤️", "😂", "😮", "😢", "🙏",
    "🔥", "🎉", "👏", "😍", "🥰", "🤩",
    "🥳", "😎", "🤔", "🤯", "😭", "😡",
    "💯", "✨", "🙌", "🤝", "💪", "👀",
    "🤣", "😊", "😇", "😘", "😴", "🤮",
    "🫡", "🫶", "💔", "⭐", "🚀", "✅",
)
private val emojiGrid = listOf(
    "😀", "😂", "🥰", "😎", "🤩", "🥳", "🤔", "😴",
    "❤️", "🔥", "✨", "🎉", "👏", "🙏", "👍", "💯",
    "☕", "🍕", "🚀", "📸", "🎵", "🌟", "💬", "✅",
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun ChatDetailScreen(
    chat: ChatThread,
    allChats: List<ChatThread>,
    currentUserId: String,
    messagesState: UiState<List<ChatMessage>>,
    publicUsers: List<UserPublic>,
    selfPhotoUrl: String? = null,
    scheduledMessages: List<ScheduledMessageItem>,
    savedStickers: List<SavedSticker> = emptyList(),
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    accentColorId: String = "emerald",
    wallpaperId: String,
    customWallpaperPath: String? = null,
    wallpaperDimAlpha: Float = 0.12f,
    hasChatWallpaperOverride: Boolean = false,
    downloadedMediaIds: Set<String> = emptySet(),
    downloadingProgress: Map<String, Float> = emptyMap(),
    pendingUploads: List<PendingMediaUpload> = emptyList(),
    readReceiptsEnabled: Boolean,
    showBackButton: Boolean,
    consumeTopStatusBarInset: Boolean = true,
    onBack: () -> Unit,
    onSendText: (String, ChatMessage?, Boolean, String?) -> Unit,
    onScheduleMessage: (String, Long, Boolean, String?) -> Unit,
    onSendScheduledNow: (ScheduledMessageItem) -> Unit,
    onCancelScheduled: (String) -> Unit,
    onSendImage: (String, String, ChatMessage?) -> Unit,
    onSendGif: (String, String, ChatMessage?) -> Unit = { _, _, _ -> },
    onSendSticker: (String, ChatMessage?, String) -> Unit = { _, _, _ -> },
    onToggleFavoriteSticker: (String, String, Boolean) -> Unit = { _, _, _ -> },
    onSendVideo: (String, String, Long, ChatMessage?) -> Unit = { _, _, _, _ -> },
    onSendVoiceNote: (String?, Long, List<Long>, ChatMessage?) -> Unit,
    onSendMediaUri: (
        uri: Uri,
        messageType: MessageType,
        caption: String,
        durationSec: Long?,
        waveform: List<Long>?,
        replyTo: ChatMessage?,
        onProgress: (Float) -> Unit,
        onFinished: (Boolean, String?) -> Unit,
    ) -> Unit = { _, _, _, _, _, _, _, done -> done(false, "Upload unavailable") },
    onEnqueueMediaUploads: (items: List<MediaPreviewDraft>, isHd: Boolean, replyTo: ChatMessage?) -> Unit = { _, _, _ -> },
    onEnqueueSingleMediaUpload: (
        uri: Uri,
        messageType: MessageType,
        caption: String,
        durationSec: Long?,
        waveform: List<Long>?,
        replyTo: ChatMessage?,
    ) -> Unit = { _, _, _, _, _, _ -> },
    onCancelPendingUpload: (String) -> Unit = {},
    onRetryPendingUpload: (String) -> Unit = {},
    onDownloadMedia: (ChatMessage) -> Unit = {},
    onSendPoll: (String, List<String>, Boolean) -> Unit,
    onSendLocation: (String, Double, Double) -> Unit,
    onSendDocument: (String) -> Unit,
    onSendSplitBill: (String, Double) -> Unit,
    onToggleSplitPaid: (ChatMessage) -> Unit,
    onPinMessage: (ChatMessage?) -> Unit,
    onForwardMessage: (ChatThread, ChatMessage) -> Unit,
    onForwardMessages: (List<ChatThread>, List<ChatMessage>) -> Unit = { targets, msgs ->
        targets.forEach { t -> msgs.forEach { m -> onForwardMessage(t, m) } }
    },
    onToggleReaction: (ChatMessage, String) -> Unit,
    onToggleStar: (ChatMessage) -> Unit,
    onVotePoll: (ChatMessage, Int) -> Unit,
    onMarkRead: (ChatMessage) -> Unit,
    onEditMessage: (String, String) -> Unit,
    onDeleteForEveryone: (String) -> Unit,
    onDeleteForMe: (ChatMessage) -> Unit,
    onSetDisappearingTimer: (Long) -> Unit,
    onUpdateGroupPermissions: (Boolean, Boolean, Boolean, Boolean) -> Unit = { _, _, _, _ -> },
    onUpdateGroupInfo: (title: String, description: String, avatarUrl: String?, avatarChanged: Boolean) -> Unit = { _, _, _, _ -> },
    onAddGroupMembers: (List<UserPublic>) -> Unit = {},
    onRemoveGroupMember: (targetUid: String, targetName: String) -> Unit = { _, _ -> },
    onToggleGroupAdmin: (targetUid: String, targetName: String, makeAdmin: Boolean) -> Unit = { _, _, _ -> },
    onExitGroup: () -> Unit = {},
    onDeleteGroup: () -> Unit = {},
    onTypingChanged: (Boolean) -> Unit,
    onStartCall: (CallType) -> Unit,
    onOpenWallpaperSettings: () -> Unit,
    onApplyThemeAndWallpaper: (
        theme: ThemePreference,
        accentId: String,
        wallpaperId: String,
        customPhotoPath: String?,
        dimAlpha: Float,
        applyToThisChatOnly: Boolean,
    ) -> Unit = { _, _, _, _, _, _ -> },
    onResetChatWallpaper: () -> Unit = {},
    onToggleMute: () -> Unit = {},
    onToggleArchive: () -> Unit = {},
    onOpenStarredMessages: () -> Unit = {},
    onPreviewNotification: () -> Unit,
    initialFocusMessageId: String? = null,
    hideOthersPresence: Boolean = false,
    isChatLocked: Boolean = false,
    onToggleLockChat: () -> Unit = {},
    isPeerBlocked: Boolean = false,
    onToggleBlockPeer: () -> Unit = {},
    canLoadOlderMessages: Boolean = false,
    onLoadOlderMessages: () -> Unit = {},
    onAcceptRequest: () -> Unit = {},
    onDeclineRequest: () -> Unit = {},
    onBlockRequest: () -> Unit = {},
    onCleanupExpiredMessages: (List<ChatMessage>) -> Unit = {},
    smartReplies: List<String> = emptyList(),
    isLoadingSmartReplies: Boolean = false,
    onRequestSmartReplies: (List<ChatMessage>, Boolean) -> Unit = { _, _ -> },
    onDismissSmartReplies: () -> Unit = {},
    onSummarizeChat: (List<ChatMessage>, (Result<String>) -> Unit) -> Unit = { _, done ->
        done(Result.failure(IllegalStateException("Summary unavailable")))
    },
    isVerdeAiThinking: Boolean = false,
    onAskVerdeAi: (String, List<ChatMessage>) -> Unit = { _, _ -> },
    gifsEnabled: Boolean = true,
    stickersEnabled: Boolean = true,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    val verde = LocalVerdeColors.current
    val isPendingIncoming = chat.isPendingIncomingFor(currentUserId)
    val isPendingOutgoing = chat.isPendingOutgoingFor(currentUserId)
    val isDeclined = chat.isDeclinedRequest()
    val isRequestRestricted = isPendingIncoming || isPendingOutgoing || isDeclined
    val isIntroTextOnlyMode = isPendingOutgoing && !chat.requestIntroSent
    var showDeclineConfirm by remember(chat.id) { mutableStateOf(false) }
    var showBlockConfirm by remember(chat.id) { mutableStateOf(false) }

    val inputState = remember(chat.id) { TextFieldState() }
    val inputText = inputState.text.toString()
    var lastTypingText by remember(chat.id) { mutableStateOf("") }
    var replyTarget by remember(chat.id) { mutableStateOf<ChatMessage?>(null) }
    var editingTarget by remember(chat.id) { mutableStateOf<ChatMessage?>(null) }
    var selectedMessageIds by remember(chat.id) { mutableStateOf<Set<String>>(emptySet()) }
    var showEmojiDrawer by remember(chat.id) { mutableStateOf(false) }
    var showGifPicker by remember(chat.id) { mutableStateOf(false) }
    var moreReactionTarget by remember(chat.id) { mutableStateOf<ChatMessage?>(null) }
    var showSummarySheet by remember(chat.id) { mutableStateOf(false) }
    var summaryLoading by remember(chat.id) { mutableStateOf(false) }
    var summaryText by remember(chat.id) { mutableStateOf<String?>(null) }
    var summaryError by remember(chat.id) { mutableStateOf<String?>(null) }
    var showAttachSheet by remember { mutableStateOf(false) }
    var showPollDialog by remember { mutableStateOf(false) }
    var showLocationDialog by remember { mutableStateOf(false) }
    var showDocumentDialog by remember { mutableStateOf(false) }
    var showSplitBillDialog by remember { mutableStateOf(false) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var showEffectPicker by remember { mutableStateOf(false) }
    var showEncryptionDialog by remember { mutableStateOf(false) }
    var showDeleteTargets by remember { mutableStateOf<List<ChatMessage>?>(null) }
    var showForwardTargets by remember { mutableStateOf<List<ChatMessage>?>(null) }
    var showTimerDialog by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var showThemeStudio by remember { mutableStateOf(false) }
    var activePlayerMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showSelectionMoreMenu by remember { mutableStateOf(false) }
    var showMessageInfoTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var showPollVotesTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var inChatSearchOpen by remember { mutableStateOf(false) }
    var inChatQuery by remember { mutableStateOf("") }
    var activeSearchMatchPos by remember { mutableIntStateOf(0) }
    var showJumpDatePicker by remember { mutableStateOf(false) }
    var micNotice by remember { mutableStateOf<String?>(null) }
    var pendingPreviewUris by remember(chat.id) { mutableStateOf<List<Uri>>(emptyList()) }
    var pendingPreviewInitialHd by remember(chat.id) { mutableStateOf(false) }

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
    LaunchedEffect(inputText, isRequestRestricted) {
        if (isRequestRestricted) return@LaunchedEffect
        if (inputText != lastTypingText) {
            lastTypingText = inputText
            if (inputText.isBlank()) {
                onTypingChanged(false)
            } else {
                typingEventSeq += 1
                onTypingChanged(true)
            }
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current

    // Live ticker for scheduled countdowns and disappearing message expiry
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(scheduledMessages.size, chat.disappearingSeconds) {
        if (scheduledMessages.isNotEmpty()) {
            while (true) {
                nowMillis = System.currentTimeMillis()
                delay(1000L)
            }
        } else if (chat.disappearingSeconds > 0L) {
            while (true) {
                nowMillis = System.currentTimeMillis()
                delay(30_000L)
            }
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
            val startMs = System.currentTimeMillis()
            while (isRecording) {
                recordWave.add(recorder.pollAmplitude())
                recordSeconds = (System.currentTimeMillis() - startMs) / 1000L
                delay(80L)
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
        val raw = recordWave.toList()
        val targetBars = 28
        val wave = if (raw.isEmpty()) {
            listOf(28L, 52L, 40L, 76L, 62L, 38L, 84L, 58L, 44L, 70L, 32L, 64L)
        } else {
            List(targetBars) { idx ->
                val srcIdx = ((idx.toFloat() / targetBars) * raw.size)
                    .toInt()
                    .coerceIn(0, raw.lastIndex)
                raw[srcIdx].coerceIn(14L, 100L)
            }
        }
        isRecording = false
        isRecordingLocked = false
        holdDragX = 0f
        holdDragY = 0f
        if (encodedAudio != null) {
            onSendVoiceNote(encodedAudio, dur, wave, replyTarget)
            replyTarget = null
        } else {
            micNotice = "Voice note could not be encoded. Try recording a shorter clip."
        }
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

    val galleryPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(20)
    ) { uris ->
        if (uris.isNotEmpty()) {
            MediaHelper.recordPickedGalleryUris(context, uris)
            pendingPreviewInitialHd = false
            pendingPreviewUris = uris
        }
    }

    val audioFilePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onEnqueueSingleMediaUpload(
                uri,
                MessageType.AUDIO,
                "Audio",
                null,
                listOf(28L, 62L, 48L, 84L, 52L, 74L, 38L, 66L),
                replyTarget,
            )
            replyTarget = null
        }
    }

    val documentPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onEnqueueSingleMediaUpload(
                uri,
                MessageType.DOCUMENT,
                "",
                null,
                null,
                replyTarget,
            )
            replyTarget = null
        }
    }

    val launchCamera = rememberCameraCaptureLauncher(
        onPhotoCaptured = { uri ->
            pendingPreviewUris = listOf(uri)
        },
        onError = { msg -> micNotice = msg },
    )

    val launchVideoCamera = rememberVideoCaptureLauncher(
        onVideoCaptured = { uri ->
            pendingPreviewUris = listOf(uri)
        },
        onError = { msg -> micNotice = msg },
    )

    val messages = (messagesState as? UiState.Success)?.data ?: emptyList()
    val nonExpiredMessages = remember(messages, chat.disappearingSeconds, nowMillis) {
        val expiryMs = chat.disappearingSeconds * 1000L
        if (chat.disappearingSeconds <= 0L) {
            messages
        } else {
            messages.filter { msg ->
                if (MessageType.fromRaw(msg.messageType) == MessageType.SYSTEM) return@filter true
                val sentAt = msg.createdAt?.toDate()?.time ?: return@filter true
                (nowMillis - sentAt) <= expiryMs
            }
        }
    }
    val filteredMessages = nonExpiredMessages
    val searchMatchIds = remember(nonExpiredMessages, inChatQuery) {
        val q = inChatQuery.trim().lowercase()
        if (q.isEmpty()) emptyList()
        else nonExpiredMessages.filter {
            !it.deletedForEveryone &&
                (it.text.lowercase().contains(q) ||
                    it.senderName.lowercase().contains(q) ||
                    it.pollQuestion?.lowercase()?.contains(q) == true)
        }.map { it.id }
    }
    val searchMatchIdSet = remember(searchMatchIds) { searchMatchIds.toSet() }
    var focusedJumpMessageId by remember(chat.id, initialFocusMessageId) { mutableStateOf(initialFocusMessageId) }
    val activeSearchMatchId = searchMatchIds.getOrNull(activeSearchMatchPos) ?: focusedJumpMessageId
    val listState = rememberLazyListState()
    val someoneTyping = !isRequestRestricted && chat.typingUids.any { it != currentUserId }

    LaunchedEffect(searchMatchIds) {
        if (searchMatchIds.isNotEmpty()) {
            activeSearchMatchPos = searchMatchIds.lastIndex
        } else {
            activeSearchMatchPos = 0
        }
    }

    LaunchedEffect(initialFocusMessageId, filteredMessages.size) {
        val targetId = initialFocusMessageId ?: return@LaunchedEffect
        val idx = filteredMessages.indexOfFirst { it.id == targetId }
        if (idx >= 0) {
            val headerOffset = 1 + if (chat.disappearingSeconds > 0L) 1 else 0
            listState.animateScrollToItem(idx + headerOffset)
            focusedJumpMessageId = targetId
            delay(2400L)
            if (focusedJumpMessageId == targetId) {
                focusedJumpMessageId = null
            }
        }
    }

    LaunchedEffect(activeSearchMatchId, inChatSearchOpen) {
        if (inChatSearchOpen && activeSearchMatchId != null) {
            val idx = filteredMessages.indexOfFirst { it.id == activeSearchMatchId }
            if (idx >= 0) {
                val headerOffset = 1 + if (chat.disappearingSeconds > 0L) 1 else 0
                listState.animateScrollToItem(idx + headerOffset)
            }
        }
    }

    LaunchedEffect(filteredMessages.size, someoneTyping) {
        if (!inChatSearchOpen && initialFocusMessageId == null && (filteredMessages.isNotEmpty() || someoneTyping)) {
            val totalItems = listState.layoutInfo.totalItemsCount
            val targetIdx = if (totalItems > 0) totalItems - 1 else filteredMessages.size
            listState.animateScrollToItem(targetIdx)
        }
        if (readReceiptsEnabled && !isRequestRestricted) {
            messages
                .filter { it.senderId != currentUserId && currentUserId !in it.readBy }
                .forEach { onMarkRead(it) }
        }
        val latest = messages.lastOrNull()
        if (latest != null &&
            !latest.effect.isNullOrBlank() &&
            latest.effect != VerdeAiClient.VERDE_AI_EFFECT &&
            latest.id != lastEffectMessageId &&
            !latest.deletedForEveryone
        ) {
            lastEffectMessageId = latest.id
            activeOverlayEffect = latest.effect
            overlayTriggerKey += 1
        }
    }

    // Auto-cleanup expired disappearing messages on load and on each timer tick
    LaunchedEffect(chat.id, chat.disappearingSeconds, messages.size, nowMillis) {
        if (chat.disappearingSeconds > 0L && messages.isNotEmpty()) {
            onCleanupExpiredMessages(messages)
        }
    }

    // Clear stale smart replies after sending a message; generation is now on-demand
    val latestNonSystem = remember(filteredMessages) {
        filteredMessages.lastOrNull {
            !it.deletedForEveryone && MessageType.fromRaw(it.messageType) != MessageType.SYSTEM
        }
    }
    val verdeAiConfigured = remember { VerdeAiClient.isConfigured() }
    LaunchedEffect(chat.id, latestNonSystem?.id) {
        if (latestNonSystem?.senderId == currentUserId && smartReplies.isNotEmpty()) {
            onDismissSmartReplies()
        }
    }

    val chatTitle = chat.resolveDisplayName(currentUserId)
    val isGroup = ChatType.fromRaw(chat.chatType) != ChatType.DIRECT
    val peerUid = chat.memberUids.firstOrNull { it != currentUserId }
    val peerProfile = peerUid?.let { uid -> publicUsers.firstOrNull { it.userId == uid } }
    val peerOnline = !hideOthersPresence &&
        !isRequestRestricted &&
        !isPeerBlocked &&
        peerProfile != null &&
        peerProfile.showOnline &&
        peerProfile.online

    val subtitle = when {
        isPendingIncoming -> "message request"
        isPendingOutgoing -> "request sent"
        isDeclined -> "request declined"
        isPeerBlocked -> "blocked"
        someoneTyping -> "typing..."
        chat.isSelfChat(currentUserId) -> "Message yourself"
        isGroup -> "${chat.memberUids.size} members"
        peerOnline -> "online"
        else -> "tap here for contact info"
    }

    val chatScheduled = remember(scheduledMessages, chat.id) {
        scheduledMessages.filter { it.chatId == chat.id }
    }

    val selectedMessages = remember(nonExpiredMessages, selectedMessageIds) {
        if (selectedMessageIds.isEmpty()) emptyList()
        else nonExpiredMessages.filter { it.id in selectedMessageIds }
    }
    val topBarInsets = if (consumeTopStatusBarInset) TopAppBarDefaults.windowInsets else WindowInsets(0, 0, 0, 0)
    val canSendMessages = !isGroup || !chat.sendMessagesAdminsOnly || currentUserId in chat.adminUids

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            if (selectedMessages.isNotEmpty()) {
                val singleMsg = selectedMessages.singleOrNull()
                Column {
                    TopAppBar(
                        windowInsets = topBarInsets,
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = verde.topBarContainer,
                            titleContentColor = verde.topBarContent,
                            navigationIconContentColor = verde.topBarContent,
                            actionIconContentColor = verde.topBarContent,
                        ),
                        navigationIcon = {
                            IconButton(
                                onClick = { selectedMessageIds = emptySet() },
                                modifier = Modifier.testTag("clear_selection_button"),
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear selection")
                            }
                        },
                        title = {
                            Text(
                                text = "${selectedMessages.size} selected",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        actions = {
                            if (singleMsg != null && !singleMsg.deletedForEveryone) {
                                IconButton(
                                    onClick = {
                                        replyTarget = singleMsg
                                        selectedMessageIds = emptySet()
                                    },
                                    modifier = Modifier.testTag("selection_reply_button"),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Reply, contentDescription = "Reply")
                                }
                            }
                            IconButton(
                                onClick = {
                                    selectedMessages.forEach { onToggleStar(it) }
                                    selectedMessageIds = emptySet()
                                },
                                modifier = Modifier.testTag("selection_star_button"),
                            ) {
                                Icon(Icons.Filled.Star, contentDescription = "Star")
                            }
                            IconButton(
                                onClick = {
                                    val combined = selectedMessages.joinToString("\n") { it.text }.trim()
                                    if (combined.isNotEmpty()) {
                                        clipboard.setText(AnnotatedString(combined))
                                    }
                                    selectedMessageIds = emptySet()
                                },
                                modifier = Modifier.testTag("selection_copy_button"),
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy")
                            }
                            IconButton(
                                onClick = {
                                    showForwardTargets = selectedMessages.filter { !it.deletedForEveryone }
                                    selectedMessageIds = emptySet()
                                },
                                modifier = Modifier.testTag("selection_forward_button"),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Forward, contentDescription = "Forward")
                            }
                            IconButton(
                                onClick = {
                                    showDeleteTargets = selectedMessages
                                    selectedMessageIds = emptySet()
                                },
                                modifier = Modifier.testTag("selection_delete_button"),
                            ) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete")
                            }
                            if (singleMsg != null) {
                                Box {
                                    IconButton(onClick = { showSelectionMoreMenu = true }) {
                                        Icon(Icons.Filled.MoreVert, contentDescription = "More message actions")
                                    }
                                    DropdownMenu(
                                        expanded = showSelectionMoreMenu,
                                        onDismissRequest = { showSelectionMoreMenu = false },
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Info") },
                                            leadingIcon = { Icon(Icons.Filled.Info, contentDescription = null) },
                                            onClick = {
                                                showSelectionMoreMenu = false
                                                showMessageInfoTarget = singleMsg
                                                selectedMessageIds = emptySet()
                                            },
                                            modifier = Modifier.testTag("selection_info_menu_item"),
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Pin message") },
                                            leadingIcon = { Icon(Icons.Filled.PushPin, contentDescription = null) },
                                            onClick = {
                                                showSelectionMoreMenu = false
                                                onPinMessage(singleMsg)
                                                selectedMessageIds = emptySet()
                                            },
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Forward") },
                                            leadingIcon = { Icon(Icons.AutoMirrored.Filled.Forward, contentDescription = null) },
                                            onClick = {
                                                showSelectionMoreMenu = false
                                                showForwardTargets = listOf(singleMsg)
                                                selectedMessageIds = emptySet()
                                            },
                                        )
                                        if (singleMsg.senderId == currentUserId &&
                                            MessageType.fromRaw(singleMsg.messageType) == MessageType.TEXT &&
                                            !singleMsg.deletedForEveryone
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Edit") },
                                                leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                                                onClick = {
                                                    showSelectionMoreMenu = false
                                                    editingTarget = singleMsg
                                                    inputState.setTextAndPlaceCursorAtEnd(singleMsg.text)
                                                    selectedMessageIds = emptySet()
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        },
                    )
                    HorizontalDivider(color = verde.divider.copy(alpha = 0.8f), thickness = 0.5.dp)
                }
            } else {
                Column {
                    TopAppBar(
                        windowInsets = topBarInsets,
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = verde.topBarContainer,
                            titleContentColor = verde.topBarContent,
                            navigationIconContentColor = verde.topBarContent,
                            actionIconContentColor = verde.topBarContent,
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
                                    size = 40.dp,
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Text(
                                            text = chatTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        if (chat.disappearingSeconds > 0L) {
                                            val shortTimer = when {
                                                chat.disappearingSeconds < 3600L -> "${chat.disappearingSeconds / 60L}m"
                                                chat.disappearingSeconds < 86_400L -> "${chat.disappearingSeconds / 3600L}h"
                                                else -> "${chat.disappearingSeconds / 86_400L}d"
                                            }
                                            Surface(
                                                color = verde.accent.copy(alpha = 0.16f),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier
                                                    .clickable { showTimerDialog = true }
                                                    .testTag("header_disappearing_badge"),
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Timer,
                                                        contentDescription = "Disappearing messages timer",
                                                        tint = verde.accent,
                                                        modifier = Modifier.size(11.dp),
                                                    )
                                                    Text(
                                                        text = shortTimer,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = verde.accent,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    AnimatedContent(
                                        targetState = subtitle,
                                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                                        label = "chatSubtitle",
                                    ) { sub ->
                                        Text(
                                            text = sub,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (someoneTyping || peerOnline) {
                                                if (verde.isDark) verde.brandGreen else verde.accent
                                            } else {
                                                verde.topBarSecondaryContent
                                            },
                                            fontWeight = if (someoneTyping) FontWeight.SemiBold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        },
                        actions = {
                            if (!isRequestRestricted) {
                                IconButton(onClick = { onStartCall(CallType.VIDEO) }) {
                                    Icon(Icons.Filled.Videocam, contentDescription = "Video call")
                                }
                                IconButton(onClick = { onStartCall(CallType.VOICE) }) {
                                    Icon(Icons.Filled.Call, contentDescription = "Voice call")
                                }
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
                                        leadingIcon = { Icon(Icons.Filled.Info, contentDescription = null) },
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
                                    if (!isRequestRestricted) {
                                        DropdownMenuItem(
                                            text = { Text("Summarize chat (${VerdeAiModel.LABEL})") },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Filled.AutoAwesome,
                                                    contentDescription = null,
                                                    tint = verde.accent,
                                                )
                                            },
                                            onClick = {
                                                showMoreMenu = false
                                                showSummarySheet = true
                                                summaryText = null
                                                summaryError = null
                                                summaryLoading = true
                                                onSummarizeChat(filteredMessages) { res ->
                                                    summaryLoading = false
                                                    res.onSuccess { summaryText = it }
                                                        .onFailure { summaryError = it.localizedMessage ?: "Couldn't summarize this chat." }
                                                }
                                            },
                                            modifier = Modifier.testTag("menu_summarize_chat"),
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
                                    }
                                    DropdownMenuItem(
                                        text = { Text("Preview reply notification") },
                                        leadingIcon = { Icon(Icons.Filled.NotificationsActive, contentDescription = null) },
                                        onClick = {
                                            showMoreMenu = false
                                            onPreviewNotification()
                                        },
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Theme & Wallpaper") },
                                        leadingIcon = { Icon(Icons.Filled.Palette, contentDescription = null) },
                                        onClick = {
                                            showMoreMenu = false
                                            showThemeStudio = true
                                        },
                                    )
                                }
                            }
                        },
                    )
                    HorizontalDivider(color = verde.divider.copy(alpha = 0.7f), thickness = 0.5.dp)
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
        ) {
            ChatWallpaperBackground(
                wallpaperId = wallpaperId,
                customWallpaperPath = customWallpaperPath,
                dimAlpha = wallpaperDimAlpha,
                modifier = Modifier.fillMaxSize(),
            )

            Column(modifier = Modifier.fillMaxSize()) {
                AnimatedVisibility(visible = inChatSearchOpen) {
                    Surface(color = verde.topBarContainer, tonalElevation = 1.dp) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                color = verde.composerBackground,
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Search,
                                        contentDescription = null,
                                        tint = verde.textSecondary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (inChatQuery.isEmpty()) {
                                            Text(
                                                text = "Search in conversation",
                                                color = verde.textSecondary,
                                                fontSize = 15.sp,
                                            )
                                        }
                                        BasicTextField(
                                            value = inChatQuery,
                                            onValueChange = { inChatQuery = it },
                                            singleLine = true,
                                            textStyle = TextStyle(color = verde.textPrimary, fontSize = 15.sp),
                                            cursorBrush = SolidColor(verde.accent),
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }
                            if (inChatQuery.isNotBlank()) {
                                Text(
                                    text = if (searchMatchIds.isEmpty()) "0 / 0" else "${activeSearchMatchPos + 1} / ${searchMatchIds.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (searchMatchIds.isEmpty()) Color(0xFFFFB4AB) else verde.topBarSecondaryContent,
                                    modifier = Modifier
                                        .padding(horizontal = 6.dp)
                                        .testTag("in_chat_search_counter"),
                                )
                                IconButton(
                                    onClick = {
                                        if (searchMatchIds.isNotEmpty()) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            activeSearchMatchPos = if (activeSearchMatchPos > 0) activeSearchMatchPos - 1 else searchMatchIds.lastIndex
                                        }
                                    },
                                    enabled = searchMatchIds.isNotEmpty(),
                                    modifier = Modifier.testTag("in_chat_search_prev"),
                                ) {
                                    Icon(
                                        Icons.Filled.KeyboardArrowUp,
                                        contentDescription = "Previous match",
                                        tint = verde.topBarContent.copy(alpha = if (searchMatchIds.isNotEmpty()) 1f else 0.4f),
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        if (searchMatchIds.isNotEmpty()) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            activeSearchMatchPos = if (activeSearchMatchPos < searchMatchIds.lastIndex) activeSearchMatchPos + 1 else 0
                                        }
                                    },
                                    enabled = searchMatchIds.isNotEmpty(),
                                    modifier = Modifier.testTag("in_chat_search_next"),
                                ) {
                                    Icon(
                                        Icons.Filled.KeyboardArrowDown,
                                        contentDescription = "Next match",
                                        tint = verde.topBarContent.copy(alpha = if (searchMatchIds.isNotEmpty()) 1f else 0.4f),
                                    )
                                }
                            }
                            if (inChatQuery.isBlank()) {
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        showJumpDatePicker = true
                                    },
                                    modifier = Modifier.testTag("in_chat_search_date_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.CalendarMonth,
                                        contentDescription = "Jump to date",
                                        tint = verde.topBarContent,
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    inChatQuery = ""
                                    activeSearchMatchPos = 0
                                    inChatSearchOpen = false
                                },
                                modifier = Modifier.testTag("in_chat_search_close"),
                            ) {
                                Icon(
                                    Icons.Filled.Close,
                                    contentDescription = "Close in-chat search",
                                    tint = verde.topBarContent,
                                )
                            }
                        }
                    }
                }

                // Pinned Message Banner
                if (!chat.pinnedMessageId.isNullOrBlank()) {
                    Surface(
                        color = verde.navBarContainer,
                        tonalElevation = 1.dp,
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
                            val e2eeBg = if (verde.isDark) Color(0xFF162128).copy(alpha = 0.92f) else Color(0xFFFEF5C8)
                            val e2eeBorder = if (verde.isDark) Color.White.copy(alpha = 0.06f) else Color(0xFFE7D893)
                            val e2eeIconTint = if (verde.isDark) Color(0xFFE7C77A) else Color(0xFF7A6300)
                            val e2eeFg = if (verde.isDark) Color(0xFFD5CBAF) else Color(0xFF5E4E0A)

                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                // Refined WhatsApp-style End-to-End Encryption Notice
                                item(key = "e2ee_notice") {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 28.dp, vertical = 12.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Surface(
                                            color = e2eeBg,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(0.5.dp, e2eeBorder),
                                            shadowElevation = 0.5.dp,
                                            modifier = Modifier
                                                .widthIn(max = 330.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable { showEncryptionDialog = true }
                                                .testTag("e2ee_notice_banner"),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                                verticalAlignment = Alignment.Top,
                                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Lock,
                                                    contentDescription = "Encrypted",
                                                    tint = e2eeIconTint,
                                                    modifier = Modifier
                                                        .padding(top = 2.dp)
                                                        .size(12.dp),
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
                                                    text = "Disappearing messages are on. Messages disappear after ${formatDisappearingDuration(chat.disappearingSeconds)}.",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = verde.textSecondary,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                )
                                            }
                                        }
                                    }
                                }

                                if (canLoadOlderMessages) {
                                    item(key = "load_older_messages") {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            TextButton(
                                                onClick = onLoadOlderMessages,
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("load_older_messages_button"),
                                            ) {
                                                Text(
                                                    text = "Load older messages",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = verde.accent,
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

                                    val isMediaReady = msg.id in downloadedMediaIds ||
                                        MediaHelper.findLocalMediaFile(context, msg) != null ||
                                        (msg.senderId == currentUserId && !msg.mediaData.isNullOrBlank())

                                    val selfDisplayName = publicUsers
                                        .firstOrNull { it.userId == currentUserId }
                                        ?.displayName
                                        ?: chat.memberNames[currentUserId].orEmpty()

                                    WhatsAppMessageBubble(
                                        message = msg,
                                        currentUserId = currentUserId,
                                        currentUserDisplayName = selfDisplayName,
                                        isGroup = isGroup,
                                        isSelected = msg.id in selectedMessageIds,
                                        showReactionBar = selectedMessageIds.size == 1 && msg.id in selectedMessageIds,
                                        isPlayingAudio = playingMsgId == msg.id,
                                        audioSpeed = audioSpeed,
                                        audioProgress = if (playingMsgId == msg.id) audioProgress else 0f,
                                        isMediaDownloaded = isMediaReady,
                                        downloadProgress = downloadingProgress[msg.id],
                                        onTapMessage = {
                                            if (selectedMessageIds.isNotEmpty()) {
                                                selectedMessageIds = if (msg.id in selectedMessageIds) {
                                                    selectedMessageIds - msg.id
                                                } else {
                                                    selectedMessageIds + msg.id
                                                }
                                            }
                                        },
                                        onLongPressMessage = {
                                            selectedMessageIds = if (msg.id in selectedMessageIds) {
                                                selectedMessageIds - msg.id
                                            } else {
                                                selectedMessageIds + msg.id
                                            }
                                        },
                                        onSwipeReply = {
                                            editingTarget = null
                                            replyTarget = msg
                                        },
                                        onTapQuote = { quotedId ->
                                            val targetIdx = filteredMessages.indexOfFirst { it.id == quotedId }
                                            if (targetIdx >= 0) {
                                                val headerOffset = 1 + (if (chat.disappearingSeconds > 0L) 1 else 0) +
                                                    (if (canLoadOlderMessages) 1 else 0)
                                                scope.launch { listState.animateScrollToItem(targetIdx + headerOffset) }
                                            }
                                        },
                                        onTapImage = { activePlayerMessage = msg },
                                        onOpenMediaPlayer = {
                                            audioPlayer.stop()
                                            playingMsgId = null
                                            activePlayerMessage = msg
                                        },
                                        onDownloadMedia = { onDownloadMedia(msg) },
                                        onToggleAudioPlay = {
                                            if (playingMsgId == msg.id) {
                                                audioPlayer.stop()
                                                playingMsgId = null
                                            } else {
                                                val localAudio = MediaHelper.findLocalMediaFile(context, msg)
                                                val started = if (localAudio != null) {
                                                    audioPlayer.playFile(localAudio, audioSpeed) {
                                                        playingMsgId = null
                                                    }
                                                } else {
                                                    audioPlayer.play(msg.mediaData, audioSpeed) {
                                                        playingMsgId = null
                                                    }
                                                }
                                                playingMsgId = if (started) msg.id else null
                                            }
                                        },
                                        onSeekAudio = { frac ->
                                            if (playingMsgId == msg.id) {
                                                audioPlayer.seekTo(frac)
                                                audioProgress = frac
                                            } else {
                                                val localAudio = MediaHelper.findLocalMediaFile(context, msg)
                                                val started = if (localAudio != null) {
                                                    audioPlayer.playFile(localAudio, audioSpeed) {
                                                        playingMsgId = null
                                                    }
                                                } else {
                                                    audioPlayer.play(msg.mediaData, audioSpeed) {
                                                        playingMsgId = null
                                                    }
                                                }
                                                if (started) {
                                                    playingMsgId = msg.id
                                                    audioPlayer.seekTo(frac)
                                                    audioProgress = frac
                                                }
                                            }
                                        },
                                        onCycleAudioSpeed = {
                                            audioSpeed = when (audioSpeed) {
                                                1.0f -> 1.5f
                                                1.5f -> 2.0f
                                                else -> 1.0f
                                            }
                                            if (playingMsgId == msg.id) {
                                                audioPlayer.setSpeed(audioSpeed)
                                            }
                                        },
                                        onVotePoll = { optIdx ->
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onVotePoll(msg, optIdx)
                                        },
                                        onViewPollVotes = { showPollVotesTarget = msg },
                                        pollMemberNames = chat.memberNames,
                                        pollPublicUsers = publicUsers,
                                        selfPhotoUrl = selfPhotoUrl,
                                        onTapReactionPill = { emoji ->
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onToggleReaction(msg, emoji)
                                        },
                                        onToggleSplitPaid = { onToggleSplitPaid(msg) },
                                        onTriggerBurnDelete = { onDeleteForEveryone(msg.id) },
                                        onReplayEffect = { effectName ->
                                            activeOverlayEffect = effectName
                                            overlayTriggerKey += 1
                                        },
                                        quickReactionEmojis = quickReactions,
                                        onQuickReact = { emoji ->
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onToggleReaction(msg, emoji)
                                            selectedMessageIds = emptySet()
                                        },
                                        onOpenMoreReactions = {
                                            moreReactionTarget = msg
                                            selectedMessageIds = emptySet()
                                        },
                                        onForwardClick = {
                                            showForwardTargets = listOf(msg)
                                        },
                                        onCallBack = { callType ->
                                            onStartCall(callType)
                                        },
                                        isSearchMatch = msg.id in searchMatchIdSet,
                                        isActiveSearchMatch = msg.id == activeSearchMatchId,
                                    )
                                }

                                // Optimistic background media uploads with WhatsApp-style circular progress ring
                                val visiblePending = pendingUploads.filter { pending ->
                                    pending.chatId == chat.id &&
                                        (pending.committedMessageId == null ||
                                            filteredMessages.none { it.id == pending.committedMessageId })
                                }
                                itemsIndexed(visiblePending, key = { _, u -> u.id }) { _, upload ->
                                    PendingUploadMessageBubble(
                                        upload = upload,
                                        onCancel = { onCancelPendingUpload(upload.id) },
                                        onRetry = { onRetryPendingUpload(upload.id) },
                                    )
                                }

                                // WhatsApp-style animated 3-dot typing indicator bubble
                                item(key = "typing_indicator") {
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = someoneTyping,
                                        enter = fadeIn(tween(180)) +
                                            scaleIn(
                                                initialScale = 0.85f,
                                                animationSpec = spring(
                                                    dampingRatio = 0.7f,
                                                    stiffness = Spring.StiffnessMedium,
                                                ),
                                            ) +
                                            expandVertically(),
                                        exit = fadeOut(tween(140)) +
                                            scaleOut(targetScale = 0.85f) +
                                            shrinkVertically(),
                                    ) {
                                        TypingIndicatorBubble()
                                    }
                                }

                                // VerdeAI in-chat thinking indicator
                                item(key = "verde_ai_thinking") {
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = isVerdeAiThinking,
                                        enter = fadeIn(tween(180)) + expandVertically(),
                                        exit = fadeOut(tween(140)) + shrinkVertically(),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                        ) {
                                            Surface(
                                                color = verde.incomingBubble,
                                                shape = RoundedCornerShape(16.dp),
                                                border = BorderStroke(1.dp, verde.accent.copy(alpha = 0.4f)),
                                                shadowElevation = 1.dp,
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    modifier = Modifier
                                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                                        .testTag("verde_ai_thinking_pill"),
                                                ) {
                                                    VerdeAiRing(size = 18.dp, strokeWidth = 2.2.dp, isThinking = true)
                                                    Text(
                                                        text = "VerdeAI (${VerdeAiModel.LABEL}) is thinking…",
                                                        style = MaterialTheme.typography.labelMedium,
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
                                    if (editingTarget != null) inputState.clearText()
                                    replyTarget = null
                                    editingTarget = null
                                }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Cancel reply or edit")
                                }
                            }
                        }
                    }
                }

                // Composer Bar (Hold-to-Record + Tap-to-Lock + Locked Recording + Standard Text Bar)
                val formattedRecordTime = "${recordSeconds / 60L}:${(recordSeconds % 60L).toString().padStart(2, '0')}"
                val recPulseTransition = rememberInfiniteTransition(label = "recPulse")
                val recDotAlpha by recPulseTransition.animateFloat(
                    initialValue = 1f,
                    targetValue = 0.25f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 600),
                        repeatMode = RepeatMode.Reverse,
                    ),
                    label = "recDotAlpha",
                )

                if (isPendingIncoming) {
                    Surface(
                        color = verde.inputBarContainer,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(0.5.dp, verde.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("pending_request_action_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VisibilityOff,
                                    contentDescription = null,
                                    tint = verde.textSecondary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = "Accept message request from $chatTitle?",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = verde.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = "They won't know you've seen this message or your online status until you accept.",
                                style = MaterialTheme.typography.bodySmall,
                                color = verde.textSecondary,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = { showBlockConfirm = true },
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error,
                                    ),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("block_request_button"),
                                ) {
                                    Text("Block", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { showDeclineConfirm = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("decline_request_button"),
                                ) {
                                    Text("Decline", maxLines = 1)
                                }
                                Button(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onAcceptRequest()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = verde.accent,
                                        contentColor = Color.White,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("accept_request_button"),
                                ) {
                                    Text("Accept", maxLines = 1)
                                }
                            }
                        }
                    }
                } else if (isPendingOutgoing && chat.requestIntroSent) {
                    Surface(
                        color = verde.inputBarContainer,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(0.5.dp, verde.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("pending_outgoing_banner"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VisibilityOff,
                                contentDescription = null,
                                tint = verde.textSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Message request sent. Waiting for $chatTitle to accept.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = verde.textSecondary,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                } else if (isDeclined) {
                    Surface(
                        color = verde.inputBarContainer,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(0.5.dp, verde.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("declined_request_banner"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Block,
                                contentDescription = null,
                                tint = verde.textSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "This message request was declined.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = verde.textSecondary,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                } else if (isPeerBlocked && !isGroup) {
                    Surface(
                        color = verde.inputBarContainer,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(0.5.dp, verde.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleBlockPeer()
                            }
                            .testTag("blocked_contact_banner"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Block,
                                contentDescription = null,
                                tint = verde.accent,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "You blocked this contact. Tap to unblock.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = verde.accent,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                } else if (!canSendMessages) {
                    Surface(
                        color = verde.inputBarContainer,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(0.5.dp, verde.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                            .testTag("admin_only_banner"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = verde.textSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Only admins can send messages",
                                style = MaterialTheme.typography.bodyMedium,
                                color = verde.textSecondary,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                } else if (isRecording && isRecordingLocked) {
                    // Hands-free Locked Voice Note Recorder Bar with live waveform
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(verde.inputBarContainer)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("locked_recorder_bar"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = verde.composerBackground,
                            shape = RoundedCornerShape(26.dp),
                            tonalElevation = 1.dp,
                            modifier = Modifier.weight(1f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(16.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(MissedCallRed.copy(alpha = recDotAlpha * 0.30f)),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(MissedCallRed.copy(alpha = recDotAlpha)),
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = formattedRecordTime,
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.SemiBold,
                                    color = verde.textPrimary,
                                )
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "Recording locked",
                                    tint = verde.accent,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(28.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    val visibleBars = recordWave.takeLast(22)
                                    val padCount = (22 - visibleBars.size).coerceAtLeast(0)
                                    repeat(padCount) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(verde.accent.copy(alpha = 0.25f)),
                                        )
                                    }
                                    visibleBars.forEach { amp ->
                                        val h by animateDpAsState(
                                            targetValue = (4f + (amp / 100f) * 22f).dp,
                                            animationSpec = tween(durationMillis = 70),
                                            label = "waveBar",
                                        )
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(h)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(verde.accent),
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = cancelRecording,
                                    modifier = Modifier.testTag("cancel_locked_voice_button"),
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Cancel recording", tint = MissedCallRed)
                                }
                            }
                        }
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            color = verde.accent,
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
                            enter = fadeIn(tween(150)) + slideInVertically { it / 2 },
                            exit = fadeOut(tween(120)) + slideOutVertically { it / 2 },
                            modifier = Modifier.align(Alignment.End).padding(end = 12.dp, bottom = 6.dp),
                        ) {
                            val lockArmed = holdDragY < -90f
                            val lockBg by animateColorAsState(
                                targetValue = if (lockArmed) verde.accent else verde.composerBackground,
                                animationSpec = tween(150),
                                label = "lockPillBg",
                            )
                            val lockTint by animateColorAsState(
                                targetValue = if (lockArmed) Color.White else verde.accent,
                                animationSpec = tween(150),
                                label = "lockPillTint",
                            )
                            Surface(
                                color = lockBg,
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(0.75.dp, verde.accent.copy(alpha = if (lockArmed) 0.9f else 0.25f)),
                                shadowElevation = if (lockArmed) 6.dp else 3.dp,
                                modifier = Modifier.offset {
                                    IntOffset(0, (holdDragY * 0.16f).coerceIn(-18f, 0f).roundToInt())
                                },
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = "Slide up to lock",
                                        tint = lockTint,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = if (lockArmed) "Release" else "↑ Lock",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (lockArmed) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (lockArmed) Color.White else verde.textSecondary,
                                    )
                                }
                            }
                        }

                        // Smart Reply chips (on-demand VerdeAI verde-1.3) above composer
                        val canOfferSmartReplies = !isRequestRestricted &&
                            !isRecording &&
                            inputText.isBlank() &&
                            verdeAiConfigured &&
                            latestNonSystem != null &&
                            latestNonSystem.senderId != currentUserId &&
                            latestNonSystem.effect != VerdeAiClient.VERDE_AI_EFFECT
                        val showSmartReplyStrip = !isRequestRestricted &&
                            !isRecording &&
                            inputText.isBlank() &&
                            (smartReplies.isNotEmpty() || isLoadingSmartReplies)

                        AnimatedVisibility(
                            visible = canOfferSmartReplies && !showSmartReplyStrip,
                            enter = fadeIn(tween(150)) + expandVertically(),
                            exit = fadeOut(tween(100)) + shrinkVertically(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    color = verde.composerBackground,
                                    shape = RoundedCornerShape(18.dp),
                                    border = BorderStroke(0.8.dp, verde.accent.copy(alpha = 0.4f)),
                                    shadowElevation = 1.dp,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onRequestSmartReplies(filteredMessages, false)
                                        }
                                        .testTag("suggest_replies_button"),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    ) {
                                        VerdeAiRing(
                                            size = 15.dp,
                                            strokeWidth = 2.dp,
                                            isThinking = false,
                                        )
                                        Text(
                                            text = "Suggest replies",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = verde.textPrimary,
                                        )
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = showSmartReplyStrip,
                            enter = fadeIn(tween(180)) + expandVertically(),
                            exit = fadeOut(tween(120)) + shrinkVertically(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                    .testTag("smart_replies_bar"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .horizontalScroll(rememberScrollState()),
                                ) {
                                    VerdeAiRing(
                                        size = 18.dp,
                                        strokeWidth = 2.2.dp,
                                        isThinking = isLoadingSmartReplies,
                                        modifier = Modifier.padding(end = 2.dp),
                                    )
                                    if (isLoadingSmartReplies && smartReplies.isEmpty()) {
                                        Text(
                                            text = "Suggesting replies…",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = verde.textSecondary,
                                        )
                                    } else {
                                        smartReplies.forEachIndexed { idx, suggestion ->
                                            Surface(
                                                color = verde.composerBackground,
                                                shape = RoundedCornerShape(18.dp),
                                                border = BorderStroke(1.dp, verde.accent.copy(alpha = 0.4f)),
                                                shadowElevation = 1.dp,
                                                modifier = Modifier
                                                    .heightIn(min = 36.dp)
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .clickable {
                                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                        inputState.setTextAndPlaceCursorAtEnd(suggestion)
                                                        onDismissSmartReplies()
                                                    }
                                                    .testTag("smart_reply_chip_$idx"),
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                ) {
                                                    Text(
                                                        text = suggestion,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Medium,
                                                        color = verde.textPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = { onRequestSmartReplies(filteredMessages, true) },
                                    modifier = Modifier.testTag("smart_replies_refresh_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = "Refresh smart replies",
                                        tint = verde.textSecondary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                IconButton(
                                    onClick = onDismissSmartReplies,
                                    modifier = Modifier.testTag("smart_replies_dismiss_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Dismiss smart replies",
                                        tint = verde.textSecondary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }

                        // @Mention Autocomplete Card (@VerdeAI in all accepted chats + members in groups)
                        val mentionMatch = remember(inputText, isRequestRestricted) {
                            if (isRequestRestricted) null
                            else Regex("""(?:^|\s)@([^\s@]{0,24})$""").find(inputText)
                        }
                        val mentionSuggestions = remember(
                            mentionMatch?.groupValues?.getOrNull(1),
                            isGroup,
                            chat.memberUids,
                            chat.memberNames,
                            publicUsers,
                            currentUserId,
                        ) {
                            if (mentionMatch == null) emptyList()
                            else {
                                val q = mentionMatch.groupValues[1].trim().lowercase()
                                val aiEntry = if (
                                    q.isEmpty() ||
                                    "verdeai".contains(q) ||
                                    "ai".startsWith(q) ||
                                    "verde".contains(q)
                                ) {
                                    listOf(Triple("__verde_ai__", "VerdeAI", null as String?))
                                } else emptyList()
                                val memberEntries = if (isGroup) {
                                    chat.memberUids
                                        .filter { it != currentUserId }
                                        .mapNotNull { uid ->
                                            val profile = publicUsers.firstOrNull { it.userId == uid }
                                            val name = profile?.displayName?.takeIf { it.isNotBlank() }
                                                ?: chat.memberNames[uid]?.takeIf { it.isNotBlank() }
                                                ?: return@mapNotNull null
                                            Triple(uid, name, profile?.photoUrl)
                                        }
                                        .filter { (_, name, _) ->
                                            q.isEmpty() || name.lowercase().contains(q)
                                        }
                                        .take(4)
                                } else emptyList()
                                aiEntry + memberEntries
                            }
                        }
                        AnimatedVisibility(
                            visible = mentionMatch != null && mentionSuggestions.isNotEmpty() && !isRecording,
                            enter = fadeIn(tween(150)) + expandVertically(),
                            exit = fadeOut(tween(120)) + shrinkVertically(),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Surface(
                                color = verde.composerBackground,
                                shape = RoundedCornerShape(16.dp),
                                shadowElevation = 4.dp,
                                border = if (verde.isDark) BorderStroke(0.5.dp, Color.White.copy(alpha = 0.08f))
                                else BorderStroke(0.5.dp, Color.Black.copy(alpha = 0.06f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("mention_suggestions_card"),
                            ) {
                                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                    mentionSuggestions.forEach { (uid, name, photoUrl) ->
                                        val isAiSuggestion = uid == "__verde_ai__"
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clickable {
                                                    val m = mentionMatch ?: return@clickable
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    val atIndex = m.value.lastIndexOf('@')
                                                    val replaceStart = m.range.first + atIndex
                                                    val updated = inputText.substring(0, replaceStart) + "@$name "
                                                    inputState.setTextAndPlaceCursorAtEnd(updated)
                                                }
                                                .padding(horizontal = 12.dp, vertical = 6.dp)
                                                .testTag("mention_suggestion_$uid"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        ) {
                                            if (isAiSuggestion) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.size(32.dp),
                                                ) {
                                                    VerdeAiRing(size = 26.dp, strokeWidth = 2.6.dp, isThinking = false)
                                                }
                                            } else {
                                                UserAvatar(
                                                    name = name,
                                                    photoUrl = photoUrl,
                                                    isGroup = false,
                                                    size = 32.dp,
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = name,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (isAiSuggestion) FontWeight.SemiBold else FontWeight.Medium,
                                                    color = verde.textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                if (isAiSuggestion) {
                                                    Text(
                                                        text = "Ask ${VerdeAiModel.LABEL} in this chat",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = verde.textSecondary,
                                                    )
                                                }
                                            }
                                            Text(
                                                text = "@",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = verde.accent,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (isIntroTextOnlyMode) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("intro_request_notice"),
                            ) {
                                Text(
                                    text = "Send one message to start this chat request.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = verde.textSecondary,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(verde.inputBarContainer)
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            if (isRecording && !isRecordingLocked) {
                                // Active hold-to-record pill with live waveform & Slide-to-cancel
                                Surface(
                                    color = verde.composerBackground,
                                    shape = RoundedCornerShape(26.dp),
                                    tonalElevation = 1.dp,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(MissedCallRed.copy(alpha = recDotAlpha)),
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = formattedRecordTime,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = verde.textPrimary,
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(24.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        ) {
                                            val visibleBars = recordWave.takeLast(14)
                                            val padCount = (14 - visibleBars.size).coerceAtLeast(0)
                                            repeat(padCount) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(4.dp)
                                                        .clip(RoundedCornerShape(2.dp))
                                                        .background(verde.accent.copy(alpha = 0.25f)),
                                                )
                                            }
                                            visibleBars.forEach { amp ->
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height((4f + (amp / 100f) * 18f).dp)
                                                        .clip(RoundedCornerShape(2.dp))
                                                        .background(verde.accent),
                                                )
                                            }
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        val cancelColor by animateColorAsState(
                                            targetValue = if (holdDragX < -100f) MissedCallRed else verde.textSecondary,
                                            animationSpec = tween(140),
                                            label = "voiceCancelColor",
                                        )
                                        Text(
                                            text = if (holdDragX < -100f) "Release to cancel" else "‹ Cancel",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (holdDragX < -100f) FontWeight.SemiBold else FontWeight.Normal,
                                            color = cancelColor,
                                            modifier = Modifier.offset {
                                                IntOffset((holdDragX * 0.2f).roundToInt(), 0)
                                            },
                                        )
                                    }
                                }
                            } else {
                                // Standard Text Composer Pill
                                Surface(
                                    color = verde.composerBackground,
                                    shape = RoundedCornerShape(28.dp),
                                    border = if (verde.isDark) {
                                        BorderStroke(0.5.dp, Color.White.copy(alpha = 0.08f))
                                    } else {
                                        BorderStroke(0.5.dp, Color.Black.copy(alpha = 0.06f))
                                    },
                                    shadowElevation = if (verde.isDark) 1.dp else 2.dp,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 2.dp),
                                    ) {
                                        if (!isIntroTextOnlyMode) {
                                            IconButton(
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    if (!gifsEnabled) {
                                                        micNotice = "GIFs are temporarily paused"
                                                    } else {
                                                        showEmojiDrawer = false
                                                        showGifPicker = !showGifPicker
                                                    }
                                                },
                                                modifier = Modifier.testTag("composer_gif_button"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.GifBox,
                                                    contentDescription = stringResource(id = R.string.composer_gif_cd),
                                                    tint = if (!gifsEnabled) verde.textSecondary.copy(alpha = 0.4f)
                                                    else if (showGifPicker) verde.accent else verde.textSecondary,
                                                    modifier = Modifier.size(22.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    if (!stickersEnabled) {
                                                        micNotice = "Stickers are temporarily paused"
                                                    } else {
                                                        showGifPicker = false
                                                        showEmojiDrawer = !showEmojiDrawer
                                                    }
                                                },
                                                modifier = Modifier.testTag("composer_stickers_button"),
                                            ) {
                                                Icon(
                                                    imageVector = if (showEmojiDrawer) Icons.Filled.Keyboard else Icons.Filled.StickyNote2,
                                                    contentDescription = stringResource(
                                                        id = if (showEmojiDrawer) R.string.composer_keyboard_cd else R.string.composer_stickers_cd
                                                    ),
                                                    tint = if (!stickersEnabled) verde.textSecondary.copy(alpha = 0.4f)
                                                    else if (showEmojiDrawer) verde.accent else verde.textSecondary,
                                                    modifier = Modifier.size(22.dp),
                                                )
                                            }
                                        } else {
                                            Spacer(Modifier.width(12.dp))
                                        }
                                        val receiveContentListener = remember(chat.id, replyTarget, inputText) {
                                            object : ReceiveContentListener {
                                                override fun onReceive(transferableContent: TransferableContent): TransferableContent? {
                                                    if (!transferableContent.hasMediaType(MediaType.Image)) {
                                                        return transferableContent
                                                    }
                                                    val clipDesc = transferableContent.clipMetadata.clipDescription
                                                    val mimeHint = (0 until clipDesc.mimeTypeCount)
                                                        .map { clipDesc.getMimeType(it) }
                                                        .firstOrNull { it.startsWith("image/") }
                                                    var receivedUri: Uri? = null
                                                    val remaining = transferableContent.consume { item ->
                                                        val itemUri = item.uri
                                                        if (itemUri != null && receivedUri == null) {
                                                            receivedUri = itemUri
                                                            true
                                                        } else {
                                                            false
                                                        }
                                                    }
                                                    val targetUri = receivedUri
                                                    if (targetUri != null) {
                                                        val captionNow = inputState.text.toString().trim()
                                                        val replyNow = replyTarget
                                                        scope.launch {
                                                            // Hold reference so temporary IME URI read grant stays valid until read finishes
                                                            @Suppress("UNUSED_VARIABLE")
                                                            val keepGrantAlive = transferableContent
                                                            val encoded = MediaHelper.encodeRichKeyboardMedia(
                                                                context = context,
                                                                uri = targetUri,
                                                                hintMimeType = mimeHint,
                                                            )
                                                            if (encoded != null) {
                                                                if (encoded.isStickerOrGif) {
                                                                    val isStickerMime = encoded.dataUrl.startsWith("data:image/webp") ||
                                                                        encoded.dataUrl.startsWith("data:image/png")
                                                                    if (isStickerMime) {
                                                                        onSendSticker(encoded.dataUrl, replyNow, "Sticker")
                                                                    } else {
                                                                        onSendGif(captionNow, encoded.dataUrl, replyNow)
                                                                        inputState.clearText()
                                                                    }
                                                                    replyTarget = null
                                                                    onTypingChanged(false)
                                                                } else {
                                                                    pendingPreviewUris = listOf(targetUri)
                                                                }
                                                            } else {
                                                                micNotice = "That sticker or GIF is too large (max ~640 KB)."
                                                            }
                                                        }
                                                    }
                                                    return remaining
                                                }
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(vertical = 10.dp),
                                        ) {
                                            BasicTextField(
                                                state = inputState,
                                                textStyle = TextStyle(
                                                    color = verde.textPrimary,
                                                    fontSize = 16.sp,
                                                ),
                                                cursorBrush = SolidColor(verde.accent),
                                                lineLimits = TextFieldLineLimits.MultiLine(maxHeightInLines = 5),
                                                decorator = { innerTextField ->
                                                    Box(modifier = Modifier.fillMaxWidth()) {
                                                        if (inputState.text.isEmpty()) {
                                                            Text(
                                                                text = stringResource(id = R.string.message_input_hint),
                                                                color = verde.textSecondary,
                                                                fontSize = 16.sp,
                                                            )
                                                        }
                                                        innerTextField()
                                                    }
                                                },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .contentReceiver(receiveContentListener)
                                                    .testTag("message_input"),
                                            )
                                        }
                                        if (!isIntroTextOnlyMode) {
                                            IconButton(
                                                onClick = { showAttachSheet = true },
                                                modifier = Modifier.testTag("attach_button"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.AttachFile,
                                                    contentDescription = "Attach",
                                                    tint = if (burnAfterReadMode || selectedEffect != null) verde.accent else verde.textSecondary,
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
                                        } else {
                                            Spacer(Modifier.width(12.dp))
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.width(6.dp))

                            AnimatedContent(
                                targetState = isIntroTextOnlyMode || (inputText.isNotBlank() && !isRecording),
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
                                    val canSendNow = inputText.isNotBlank()
                                    Surface(
                                        color = if (canSendNow) verde.accent else verde.accent.copy(alpha = 0.4f),
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .pressScale()
                                            .clip(CircleShape)
                                            .clickable(enabled = canSendNow) {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                val editMsg = editingTarget
                                                if (editMsg != null) {
                                                    onEditMessage(editMsg.id, inputText)
                                                    editingTarget = null
                                                } else {
                                                    val sentText = inputText
                                                    val effectToPlay = if (isIntroTextOnlyMode) null else selectedEffect
                                                    val burnNow = if (isIntroTextOnlyMode) false else burnAfterReadMode
                                                    onSendText(
                                                        sentText,
                                                        if (isIntroTextOnlyMode) null else replyTarget,
                                                        burnNow,
                                                        effectToPlay,
                                                    )
                                                    if (!isRequestRestricted && !burnNow &&
                                                        Regex("""@verdeai\b""", RegexOption.IGNORE_CASE).containsMatchIn(sentText)
                                                    ) {
                                                        val prompt = sentText
                                                            .replace(Regex("""@verdeai\b""", RegexOption.IGNORE_CASE), "")
                                                            .trim()
                                                            .ifBlank { "Summarize or help with the latest messages." }
                                                        onAskVerdeAi(prompt, filteredMessages)
                                                    }
                                                    if (!effectToPlay.isNullOrBlank()) {
                                                        activeOverlayEffect = effectToPlay
                                                        overlayTriggerKey += 1
                                                    }
                                                    onDismissSmartReplies()
                                                    replyTarget = null
                                                    burnAfterReadMode = false
                                                    selectedEffect = null
                                                }
                                                inputState.clearText()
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
                                        color = if (isRecording) Color(0xFF00C853) else verde.accent,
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

                                                    val downTimeMs = System.currentTimeMillis()
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    startRecording(false)
                                                    while (true) {
                                                        val event = awaitPointerEvent()
                                                        val change = event.changes.firstOrNull { it.id == down.id }
                                                            ?: event.changes.firstOrNull()
                                                        if (change == null || !change.pressed) {
                                                            if (isRecording && !isRecordingLocked) {
                                                                val heldMs = System.currentTimeMillis() - downTimeMs
                                                                if (heldMs < 350L && holdDragX > -40f) {
                                                                    // Quick tap: lock hands-free so user can record & inspect waveform
                                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                    isRecordingLocked = true
                                                                    holdDragX = 0f
                                                                    holdDragY = 0f
                                                                } else {
                                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                    finishAndSendVoiceNote()
                                                                }
                                                            }
                                                            break
                                                        }
                                                        holdDragX = (change.position.x - down.position.x).coerceAtMost(0f)
                                                        holdDragY = (change.position.y - down.position.y).coerceAtMost(0f)
                                                        if (holdDragX < -180f) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            cancelRecording()
                                                            break
                                                        }
                                                        if (holdDragY < -140f) {
                                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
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

                // Stickers Drawer (powered by KLIPY, with cloud Recents & Saved, Emoji & GIF switcher)
                AnimatedVisibility(visible = showEmojiDrawer) {
                    StickerDrawerPanel(
                        emojiGrid = emojiGrid,
                        savedStickers = savedStickers,
                        onSelectSticker = { stickerSource, label ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSendSticker(stickerSource, replyTarget, label)
                            replyTarget = null
                            onTypingChanged(false)
                            showEmojiDrawer = false
                        },
                        onToggleFavoriteSticker = onToggleFavoriteSticker,
                        onAppendEmoji = { emoji ->
                            inputState.edit { append(emoji) }
                        },
                        onOpenGifPicker = {
                            showEmojiDrawer = false
                            showGifPicker = true
                        },
                        onNotice = { msg -> micNotice = msg },
                    )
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
        AttachmentRecentsSheet(
            onDismiss = { showAttachSheet = false },
            onPickGallery = {
                galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
            },
            onSelectRecentMedia = { uris, hd ->
                pendingPreviewInitialHd = hd
                pendingPreviewUris = uris
            },
            onOpenCamera = launchCamera,
            onRecordVideo = launchVideoCamera,
            onPickAudioFile = {
                audioFilePicker.launch("audio/*")
            },
            onOpenDocument = { documentPicker.launch(arrayOf("*/*")) },
            onOpenLocation = { showLocationDialog = true },
            onOpenPoll = { showPollDialog = true },
            onOpenGif = {
                showEmojiDrawer = false
                showGifPicker = true
            },
            onOpenSplitBill = { showSplitBillDialog = true },
            onOpenSchedule = { showScheduleDialog = true },
            burnActive = burnAfterReadMode,
            onToggleBurn = { burnAfterReadMode = !burnAfterReadMode },
            hasEffect = selectedEffect != null,
            onOpenEffects = { showEffectPicker = true },
        )
    }

    if (pendingPreviewUris.isNotEmpty()) {
        MultiMediaPreviewDialog(
            initialUris = pendingPreviewUris,
            recipientName = chatTitle,
            initialCaption = inputText,
            initialIsHd = pendingPreviewInitialHd,
            onDismiss = {
                pendingPreviewUris = emptyList()
                pendingPreviewInitialHd = false
            },
            onSend = { drafts, isHd ->
                val currentReply = replyTarget
                pendingPreviewUris = emptyList()
                pendingPreviewInitialHd = false
                inputState.clearText()
                replyTarget = null
                onTypingChanged(false)
                onEnqueueMediaUploads(drafts, isHd, currentReply)
                scope.launch {
                    val totalItems = 1 + (if (chat.disappearingSeconds > 0L) 1 else 0) +
                        filteredMessages.size + pendingUploads.count { it.chatId == chat.id } + drafts.size
                    if (totalItems > 0) {
                        listState.animateScrollToItem(totalItems)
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
                inputState.clearText()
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
            onCreatePoll = { q, opts, allowMultiple ->
                showPollDialog = false
                onSendPoll(q, opts, allowMultiple)
            },
        )
    }

    showPollVotesTarget?.let { target ->
        val latestMsg = nonExpiredMessages.firstOrNull { it.id == target.id } ?: target
        PollVotesSheet(
            message = latestMsg,
            chat = chat,
            currentUserId = currentUserId,
            publicUsers = publicUsers,
            selfPhotoUrl = selfPhotoUrl,
            onDismiss = { showPollVotesTarget = null },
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

    showDeleteTargets?.let { targets ->
        val canDeleteAllForEveryone = targets.isNotEmpty() && targets.all { it.senderId == currentUserId && !it.deletedForEveryone }
        DeleteMessageDialog(
            canDeleteForEveryone = canDeleteAllForEveryone,
            onDismiss = { showDeleteTargets = null },
            onDeleteForMe = {
                targets.forEach { onDeleteForMe(it) }
                showDeleteTargets = null
            },
            onDeleteForEveryone = {
                targets.forEach { onDeleteForEveryone(it.id) }
                showDeleteTargets = null
            },
        )
    }

    showForwardTargets?.let { msgs ->
        if (msgs.isNotEmpty()) {
            ForwardMessageSheet(
                currentUserId = currentUserId,
                chats = allChats,
                messages = msgs,
                publicUsers = publicUsers,
                selfPhotoUrl = selfPhotoUrl,
                onDismiss = { showForwardTargets = null },
                onForwardToTargets = { targetChats ->
                    onForwardMessages(targetChats, msgs)
                },
            )
        } else {
            showForwardTargets = null
        }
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

    if (showJumpDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = System.currentTimeMillis(),
        )
        val pickerBg = if (verde.isDark) Color(0xFF13191D) else MaterialTheme.colorScheme.surface
        DatePickerDialog(
            onDismissRequest = { showJumpDatePicker = false },
            colors = DatePickerDefaults.colors(containerColor = pickerBg),
            confirmButton = {
                TextButton(
                    onClick = {
                        val utcMillis = datePickerState.selectedDateMillis
                        showJumpDatePicker = false
                        if (utcMillis != null) {
                            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = utcMillis
                            }
                            val localStart = Calendar.getInstance().apply {
                                clear()
                                set(
                                    utcCal.get(Calendar.YEAR),
                                    utcCal.get(Calendar.MONTH),
                                    utcCal.get(Calendar.DAY_OF_MONTH),
                                    0, 0, 0,
                                )
                            }.timeInMillis
                            val targetIdx = filteredMessages.indexOfFirst { msg ->
                                !msg.deletedForEveryone &&
                                    (msg.createdAt?.toDate()?.time ?: 0L) >= localStart
                            }
                            if (targetIdx >= 0) {
                                val targetMsg = filteredMessages[targetIdx]
                                val headerOffset = 1 + if (chat.disappearingSeconds > 0L) 1 else 0
                                focusedJumpMessageId = targetMsg.id
                                scope.launch {
                                    listState.animateScrollToItem(targetIdx + headerOffset)
                                    delay(2400L)
                                    if (focusedJumpMessageId == targetMsg.id) {
                                        focusedJumpMessageId = null
                                    }
                                }
                            } else {
                                micNotice = "No messages found on or after that date."
                            }
                        }
                    },
                    modifier = Modifier.testTag("in_chat_date_picker_confirm"),
                ) {
                    Text(
                        text = "Jump",
                        color = verde.brandGreen,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showJumpDatePicker = false }) {
                    Text("Cancel", color = verde.textSecondary)
                }
            },
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = pickerBg,
                    selectedDayContainerColor = verde.brandGreen,
                    selectedDayContentColor = if (verde.isDark) Color(0xFF0B1014) else Color.White,
                    todayDateBorderColor = verde.brandGreen,
                    todayContentColor = verde.brandGreen,
                ),
            )
        }
    }

    if (showInfoDialog) {
        ChatInfoSheet(
            chat = chat,
            currentUserId = currentUserId,
            messages = nonExpiredMessages,
            publicUsers = publicUsers,
            selfPhotoUrl = selfPhotoUrl,
            onDismiss = { showInfoDialog = false },
            onStartCall = onStartCall,
            onToggleMute = onToggleMute,
            onToggleArchive = onToggleArchive,
            onStartSearch = { inChatSearchOpen = true },
            onOpenTimerDialog = { showTimerDialog = true },
            onOpenThemeStudio = { showThemeStudio = true },
            onOpenStarredMessages = onOpenStarredMessages,
            onOpenMediaMessage = { mediaMsg -> activePlayerMessage = mediaMsg },
            onUpdateGroupPermissions = onUpdateGroupPermissions,
            onUpdateGroupInfo = onUpdateGroupInfo,
            onAddGroupMembers = onAddGroupMembers,
            onRemoveGroupMember = onRemoveGroupMember,
            onToggleGroupAdmin = onToggleGroupAdmin,
            onExitGroup = onExitGroup,
            onDeleteGroup = onDeleteGroup,
            isChatLocked = isChatLocked,
            onToggleLockChat = onToggleLockChat,
            isPeerBlocked = isPeerBlocked,
            onToggleBlockPeer = onToggleBlockPeer,
        )
    }

    showMessageInfoTarget?.let { infoMsg ->
        MessageInfoSheet(
            message = infoMsg,
            chat = chat,
            currentUserId = currentUserId,
            publicUsers = publicUsers,
            selfPhotoUrl = selfPhotoUrl,
            onDismiss = { showMessageInfoTarget = null },
        )
    }

    activePlayerMessage?.let { mediaMsg ->
        if (MessageType.fromRaw(mediaMsg.messageType) == MessageType.IMAGE) {
            PhotoViewerDialog(
                message = mediaMsg,
                onDismiss = { activePlayerMessage = null },
                onNotice = { msg -> micNotice = msg },
            )
        } else {
            NativeMediaPlayerDialog(
                message = mediaMsg,
                onDismiss = { activePlayerMessage = null },
                onNotice = { msg -> micNotice = msg },
            )
        }
    }

    if (showThemeStudio) {
        ThemeAndWallpaperDialog(
            chatTitle = chatTitle,
            initialTheme = themePreference,
            initialAccentId = accentColorId,
            initialWallpaperId = wallpaperId,
            initialHasChatOverride = hasChatWallpaperOverride,
            initialCustomPhotoPath = customWallpaperPath,
            initialDimAlpha = wallpaperDimAlpha,
            onDismiss = { showThemeStudio = false },
            onApply = onApplyThemeAndWallpaper,
            onResetChatOverride = onResetChatWallpaper,
        )
    }

    if (showGifPicker) {
        GifPickerSheet(
            title = "Send a GIF",
            onDismiss = { showGifPicker = false },
            onSelectGif = { gifSource, _ ->
                showGifPicker = false
                onSendGif(inputText.trim(), gifSource, replyTarget)
                inputState.clearText()
                replyTarget = null
                onTypingChanged(false)
            },
            onNotice = { msg -> micNotice = msg },
        )
    }

    moreReactionTarget?.let { targetMsg ->
        ModalBottomSheet(
            onDismissRequest = { moreReactionTarget = null },
            modifier = Modifier.testTag("more_reactions_sheet"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .padding(bottom = 24.dp),
            ) {
                Text(
                    text = "React to message",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    maxItemsInEachRow = 6,
                ) {
                    expandedReactions.forEach { emoji ->
                        val isCurrent = targetMsg.reactions[currentUserId] == emoji
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isCurrent) verde.accent.copy(alpha = 0.2f) else Color.Transparent
                                )
                                .clickable {
                                    onToggleReaction(targetMsg, emoji)
                                    moreReactionTarget = null
                                },
                        ) {
                            Text(text = emoji, fontSize = 26.sp)
                        }
                    }
                }
            }
        }
    }

    if (showDeclineConfirm) {
        AlertDialog(
            onDismissRequest = { showDeclineConfirm = false },
            title = { Text("Decline request?") },
            text = { Text("This request from $chatTitle will be declined and removed from your requests folder.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeclineConfirm = false
                        onDeclineRequest()
                    },
                    modifier = Modifier.testTag("confirm_decline_request_button"),
                ) {
                    Text("Decline", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeclineConfirm = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showBlockConfirm) {
        AlertDialog(
            onDismissRequest = { showBlockConfirm = false },
            title = { Text("Block $chatTitle?") },
            text = { Text("They won't be able to message or call you, and this request will be declined.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBlockConfirm = false
                        onBlockRequest()
                    },
                    modifier = Modifier.testTag("confirm_block_request_button"),
                ) {
                    Text("Block", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBlockConfirm = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showSummarySheet) {
        ModalBottomSheet(
            onDismissRequest = { showSummarySheet = false },
            modifier = Modifier.testTag("chat_summary_sheet"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    VerdeAiRing(size = 26.dp, strokeWidth = 2.8.dp, isThinking = summaryLoading)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Chat Summary",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Powered by VerdeAI • ${VerdeAiModel.LABEL}",
                            style = MaterialTheme.typography.labelSmall,
                            color = verde.textSecondary,
                        )
                    }
                }
                HorizontalDivider(color = verde.divider)
                when {
                    summaryLoading -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 16.dp),
                        ) {
                            CircularProgressIndicator(
                                strokeWidth = 2.5.dp,
                                color = verde.accent,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = "Reading recent messages…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = verde.textSecondary,
                            )
                        }
                    }
                    summaryError != null -> {
                        Text(
                            text = summaryError.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    !summaryText.isNullOrBlank() -> {
                        Surface(
                            color = verde.accent.copy(alpha = if (verde.isDark) 0.12f else 0.08f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(0.8.dp, verde.accent.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            VerdeMarkdownContent(
                                text = summaryText.orEmpty(),
                                textColor = verde.textPrimary,
                                accentColor = verde.accent,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!summaryText.isNullOrBlank()) {
                        TextButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(summaryText.orEmpty()))
                                showSummarySheet = false
                            },
                            modifier = Modifier.testTag("copy_chat_summary_button"),
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy")
                        }
                    }
                    Button(
                        onClick = { showSummarySheet = false },
                        colors = ButtonDefaults.buttonColors(containerColor = verde.accent),
                        modifier = Modifier.testTag("dismiss_chat_summary_button"),
                    ) {
                        Text("Done", color = Color.White)
                    }
                }
            }
        }
    }
}
