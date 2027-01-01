package com.example.ui.screens

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.VerdeAiClient
import com.example.data.VerdeAiMessage
import com.example.data.VerdeAiMode
import com.example.data.VerdeAiModel
import com.example.ui.components.SavedCodeSnippetsDialog
import com.example.ui.components.VerdeAiRing
import com.example.ui.components.VerdeCodePreviewDialog
import com.example.ui.components.VerdeMarkdownContent
import com.example.ui.components.pressScale
import com.example.ui.theme.LocalVerdeColors

private data class AiPromptSuggestion(
    val title: String,
    val prompt: String,
    val emoji: String,
)

private val VERDE_AI_SUGGESTIONS = listOf(
    AiPromptSuggestion("Draft a reply", "Help me write a warm, concise reply saying I'll catch up tonight.", "💬"),
    AiPromptSuggestion("Explain simply", "Explain how quantum computing works with clear headings and a quick comparison table.", "✨"),
    AiPromptSuggestion("Help with code", "Write a clean Kotlin coroutine helper that retries a network call 3 times.", "💻"),
    AiPromptSuggestion("Translate", "Translate 'Looking forward to meeting you tomorrow!' into Spanish, French, and Japanese.", "🌍"),
    AiPromptSuggestion("Plan my day", "Create a focused 3-hour evening routine for learning, fitness, and rest.", "🗓️"),
    AiPromptSuggestion("Quick quiz", "Give me 3 fun general-knowledge trivia questions with answers.", "🧠"),
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun VerdeAiScreen(
    activeMode: VerdeAiMode,
    messages: List<VerdeAiMessage>,
    streamingReply: String?,
    isGenerating: Boolean,
    followUpSuggestions: List<String>,
    errorMessage: String?,
    personalMemories: List<String> = emptyList(),
    initialPrompt: String? = null,
    onConsumeInitialPrompt: () -> Unit = {},
    onSelectMode: (VerdeAiMode) -> Unit,
    onSendPrompt: (String, Uri?) -> Unit,
    onAddMemory: (String) -> Unit = {},
    onRemoveMemory: (Int) -> Unit = {},
    onClearMemories: () -> Unit = {},
    onStopGenerating: () -> Unit,
    onRetryLast: () -> Unit,
    onRegenerateLast: () -> Unit,
    onClearConversation: () -> Unit,
    onDismissError: () -> Unit,
    onNotice: (String) -> Unit,
    onBack: () -> Unit,
    isAdmin: Boolean = false,
    dailyImagesUsed: Int = 0,
    isLastReplyTruncated: Boolean = false,
    onContinueGenerating: () -> Unit = {},
    onGenerateImage: (String) -> Unit = {},
    onSaveGeneratedImage: (String) -> Unit = {},
) {
    val verde = LocalVerdeColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    val isConfigured = remember { VerdeAiClient.isConfigured() }

    var inputText by remember { mutableStateOf("") }
    var attachedImageUri by remember { mutableStateOf<Uri?>(null) }
    var imageGenMode by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showMemoryDialog by remember { mutableStateOf(false) }
    var showSavedSnippetsDialog by remember { mutableStateOf(false) }
    var fullscreenImage by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var previewCodePayload by remember { mutableStateOf<Pair<String, String>?>(null) }
    var previewCodeTitle by remember { mutableStateOf<String?>(null) }
    var previewCodeSaved by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val dailyLimit = com.example.data.VerdeAiWatermark.DAILY_IMAGE_LIMIT
    val remainingImages = (dailyLimit - dailyImagesUsed).coerceAtLeast(0)
    val isQuotaExhausted = !isAdmin && remainingImages <= 0

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            com.example.data.MediaHelper.recordPickedGalleryUri(context, uri)
            attachedImageUri = uri
        }
    }

    BackHandler {
        onBack()
    }

    var lastConsumedInitialPrompt by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(initialPrompt) {
        val seed = initialPrompt?.trim().orEmpty()
        if (seed.isNotEmpty() && seed != lastConsumedInitialPrompt) {
            lastConsumedInitialPrompt = seed
            onConsumeInitialPrompt()
            onSendPrompt(seed, null)
        }
    }

    LaunchedEffect(messages.size, streamingReply, followUpSuggestions.size) {
        val extra = (if (streamingReply != null) 1 else 0) +
            (if (!isGenerating && followUpSuggestions.isNotEmpty()) 1 else 0)
        val count = messages.size + extra
        if (count > 0) {
            listState.animateScrollToItem(count - 1)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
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
                            modifier = Modifier.testTag("verde_ai_back_button"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 4.dp),
                        ) {
                            VerdeAiRing(size = 28.dp, strokeWidth = 3.2.dp, isThinking = isGenerating)
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "VerdeAI",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = verde.topBarContent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = "Official assistant",
                                        tint = verde.accent,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                                Text(
                                    text = "${VerdeAiModel.LABEL} • ${activeMode.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = verde.topBarSecondaryContent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.testTag("verde_ai_version_label"),
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showSavedSnippetsDialog = true },
                            modifier = Modifier.testTag("verde_ai_saved_snippets_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bookmarks,
                                contentDescription = "Saved snippets",
                                tint = verde.topBarContent,
                            )
                        }
                        IconButton(
                            onClick = { showMemoryDialog = true },
                            modifier = Modifier.testTag("verde_ai_memory_button"),
                        ) {
                            Box {
                                Icon(
                                    imageVector = Icons.Outlined.Psychology,
                                    contentDescription = "Personal memory",
                                    tint = if (personalMemories.isNotEmpty()) verde.brandGreen else verde.topBarContent,
                                )
                                if (personalMemories.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(verde.brandGreen),
                                    )
                                }
                            }
                        }
                        if (messages.isNotEmpty() || isGenerating) {
                            IconButton(
                                onClick = { showClearConfirm = true },
                                modifier = Modifier.testTag("verde_ai_clear_button"),
                            ) {
                                Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear chat")
                            }
                        }
                    },
                )
                    // Mode Preset Chip Strip
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(verde.topBarContainer)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("verde_ai_mode_strip"),
                    ) {
                        VerdeAiMode.entries.forEach { mode ->
                            val selected = !imageGenMode && mode == activeMode
                            Surface(
                                color = if (selected) verde.accent.copy(alpha = if (verde.isDark) 0.28f else 0.16f)
                                else verde.composerBackground,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(
                                    width = if (selected) 1.dp else 0.5.dp,
                                    color = if (selected) verde.accent else verde.divider,
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        imageGenMode = false
                                        onSelectMode(mode)
                                    }
                                    .testTag("verde_ai_mode_${mode.id.lowercase()}"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Text(text = mode.emoji, fontSize = 13.sp)
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) verde.accent else verde.textPrimary,
                                    )
                                }
                            }
                        }
                        Surface(
                            color = if (imageGenMode) verde.brandGreen.copy(alpha = if (verde.isDark) 0.28f else 0.16f)
                            else verde.composerBackground,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(
                                width = if (imageGenMode) 1.dp else 0.5.dp,
                                color = if (imageGenMode) verde.brandGreen else verde.divider,
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    attachedImageUri = null
                                    imageGenMode = !imageGenMode
                                }
                                .testTag("verde_ai_mode_create_image"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Text(text = "🎨", fontSize = 13.sp)
                                Text(
                                    text = if (isAdmin) "Create image • ∞" else "Create image • $remainingImages/$dailyLimit",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (imageGenMode) FontWeight.Bold else FontWeight.Medium,
                                    color = if (imageGenMode) verde.brandGreen else verde.textPrimary,
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = verde.divider, thickness = 0.5.dp)
                }
            },
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
            ) {
                if (!isConfigured) {
                    Surface(
                        color = verde.accent.copy(alpha = 0.12f),
                        border = BorderStroke(0.5.dp, verde.accent.copy(alpha = 0.35f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                            .testTag("verde_ai_config_banner"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Key,
                                contentDescription = null,
                                tint = verde.accent,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "VerdeAI is temporarily unavailable right now. Please check back soon.",
                                style = MaterialTheme.typography.bodySmall,
                                color = verde.textPrimary,
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = !errorMessage.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .testTag("verde_ai_error_banner"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                        ) {
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = {
                                    onDismissError()
                                    onRetryLast()
                                },
                                modifier = Modifier.testTag("verde_ai_retry_button"),
                            ) {
                                Text("Retry")
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.background,
                                    verde.accent.copy(alpha = if (verde.isDark) 0.05f else 0.03f),
                                    MaterialTheme.colorScheme.background,
                                )
                            )
                        ),
                ) {
                    if (messages.isEmpty() && streamingReply == null) {
                        VerdeAiWelcomeView(
                            activeMode = activeMode,
                            enabled = !isGenerating,
                            onPickSuggestion = { suggestion ->
                                if (!isGenerating) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSendPrompt(suggestion.prompt, null)
                                }
                            },
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            itemsIndexed(
                                items = messages,
                                key = { idx, msg -> msg.id.ifBlank { "msg_$idx" } },
                            ) { idx, msg ->
                                val isLatestAssistant = !msg.isUser && idx == messages.lastIndex && !isGenerating
                                VerdeAiMessageBubble(
                                    messageId = msg.id,
                                    content = msg.content,
                                    isUser = msg.isUser,
                                    isStreaming = false,
                                    showRegenerate = isLatestAssistant,
                                    showContinue = isLatestAssistant && isLastReplyTruncated && msg.imageDataUrl.isNullOrBlank(),
                                    imageDataUrl = msg.imageDataUrl,
                                    onCopy = {
                                        clipboard.setText(AnnotatedString(msg.content))
                                        onNotice("Copied to clipboard")
                                    },
                                    onCopyCode = {
                                        onNotice("Code copied")
                                    },
                                    onPreviewCode = { lang, code ->
                                        previewCodeTitle = null
                                        previewCodeSaved = false
                                        previewCodePayload = lang to code
                                    },
                                    onShare = {
                                        if (!msg.isUser && !msg.imageDataUrl.isNullOrBlank()) {
                                            com.example.data.VerdeAiWatermark.shareImage(
                                                context = context,
                                                imageId = msg.id,
                                                imageDataUrl = msg.imageDataUrl,
                                                caption = msg.content,
                                            )
                                        } else {
                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_TEXT, msg.content)
                                            }
                                            context.startActivity(Intent.createChooser(shareIntent, "Share VerdeAI reply"))
                                        }
                                    },
                                    onRegenerate = onRegenerateLast,
                                    onContinue = onContinueGenerating,
                                    onSaveImage = if (!msg.isUser && !msg.imageDataUrl.isNullOrBlank()) {
                                        { onSaveGeneratedImage(msg.imageDataUrl) }
                                    } else null,
                                    onOpenImage = if (!msg.imageDataUrl.isNullOrBlank()) {
                                        { fullscreenImage = Triple(msg.id, msg.imageDataUrl, msg.content) }
                                    } else null,
                                )
                            }

                            if (streamingReply != null) {
                                item(key = "streaming_assistant_bubble") {
                                    VerdeAiMessageBubble(
                                        messageId = "streaming",
                                        content = streamingReply,
                                        isUser = false,
                                        isStreaming = true,
                                        showRegenerate = false,
                                        showContinue = false,
                                        imageDataUrl = null,
                                        onCopy = {},
                                        onCopyCode = { onNotice("Code copied") },
                                        onPreviewCode = { lang, code ->
                                            previewCodePayload = lang to code
                                        },
                                        onShare = {},
                                        onRegenerate = {},
                                        onContinue = {},
                                    )
                                }
                            }

                            if (!isGenerating && followUpSuggestions.isNotEmpty()) {
                                item(key = "follow_up_suggestions") {
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = true,
                                        enter = fadeIn(tween(200)) + expandVertically(),
                                        exit = fadeOut(tween(120)) + shrinkVertically(),
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 32.dp, top = 2.dp, bottom = 6.dp)
                                                .testTag("verde_ai_follow_ups"),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                text = "Follow up",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = verde.textSecondary,
                                                fontWeight = FontWeight.Medium,
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                followUpSuggestions.forEachIndexed { idx, prompt ->
                                                    Surface(
                                                        color = verde.composerBackground,
                                                        shape = RoundedCornerShape(16.dp),
                                                        border = BorderStroke(0.9.dp, verde.accent.copy(alpha = 0.42f)),
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .clip(RoundedCornerShape(16.dp))
                                                            .clickable(enabled = !isGenerating) {
                                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                onSendPrompt(prompt, null)
                                                            }
                                                            .testTag("verde_ai_follow_up_$idx"),
                                                    ) {
                                                        Text(
                                                            text = prompt,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = verde.textPrimary,
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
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

                // Attached photo preview strip above composer
                AnimatedVisibility(visible = attachedImageUri != null) {
                    val uri = attachedImageUri
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(verde.inputBarContainer)
                            .padding(start = 14.dp, end = 14.dp, top = 8.dp),
                    ) {
                        Box(modifier = Modifier.size(62.dp)) {
                            if (uri != null) {
                                AsyncImage(
                                    model = uri,
                                    contentDescription = "Attached photo preview",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(12.dp)),
                                )
                            }
                            Surface(
                                color = Color.Black.copy(alpha = 0.72f),
                                shape = CircleShape,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(2.dp)
                                    .minimumInteractiveComponentSize()
                                    .size(22.dp)
                                    .clickable { attachedImageUri = null }
                                    .testTag("verde_ai_remove_photo_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Remove photo",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Photo attached",
                                style = MaterialTheme.typography.labelLarge,
                                color = verde.textPrimary,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = "Ask about this photo or screenshot",
                                style = MaterialTheme.typography.bodySmall,
                                color = verde.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = imageGenMode) {
                    Surface(
                        color = if (isQuotaExhausted) MaterialTheme.colorScheme.errorContainer
                        else verde.brandGreen.copy(alpha = if (verde.isDark) 0.14f else 0.10f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("verde_ai_image_quota_banner"),
                    ) {
                        Text(
                            text = when {
                                isAdmin -> "Create Image • Admin unlimited • Watermarked with VerdeAI"
                                isQuotaExhausted -> "Daily limit reached (3/3 images used today). Resets at midnight UTC."
                                else -> "Create Image • $remainingImages of $dailyLimit left today • Watermarked with VerdeAI"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isQuotaExhausted) MaterialTheme.colorScheme.onErrorContainer else verde.brandGreen,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                }

                // Bottom Composer Pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(verde.inputBarContainer)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Surface(
                        color = verde.composerBackground,
                        shape = RoundedCornerShape(28.dp),
                        border = BorderStroke(
                            0.5.dp,
                            if (verde.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f),
                        ),
                        shadowElevation = if (verde.isDark) 1.dp else 2.dp,
                        modifier = Modifier.weight(1f),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        ) {
                            VerdeAiRing(size = 22.dp, strokeWidth = 2.6.dp, isThinking = isGenerating)
                            Spacer(Modifier.width(10.dp))
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(vertical = 8.dp),
                            ) {
                                if (inputText.isEmpty()) {
                                    Text(
                                        text = when {
                                            imageGenMode -> "Describe the image to create..."
                                            attachedImageUri != null -> "Ask about this photo..."
                                            else -> "Ask VerdeAI (${activeMode.label.lowercase()})..."
                                        },
                                        color = verde.textSecondary,
                                        fontSize = 15.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                BasicTextField(
                                    value = inputText,
                                    onValueChange = { inputText = it.take(4000) },
                                    textStyle = TextStyle(color = verde.textPrimary, fontSize = 15.5.sp),
                                    cursorBrush = SolidColor(verde.accent),
                                    maxLines = 5,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("verde_ai_input"),
                                )
                            }
                            IconButton(
                                enabled = !isGenerating,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier.testTag("verde_ai_attach_photo_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AddPhotoAlternate,
                                    contentDescription = "Attach photo or screenshot",
                                    tint = if (attachedImageUri != null) verde.brandGreen else verde.textSecondary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    if (isGenerating) {
                        Surface(
                            color = MaterialTheme.colorScheme.error,
                            shape = CircleShape,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onStopGenerating()
                                }
                                .testTag("verde_ai_stop_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Stop,
                                    contentDescription = "Stop generating",
                                    tint = Color.White,
                                )
                            }
                        }
                    } else {
                        val canSend = if (imageGenMode) {
                            inputText.isNotBlank() && !isQuotaExhausted
                        } else {
                            inputText.isNotBlank() || attachedImageUri != null
                        }
                        Surface(
                            color = if (canSend) verde.brandGreen else verde.brandGreen.copy(alpha = 0.35f),
                            shape = CircleShape,
                            modifier = Modifier
                                .size(48.dp)
                                .pressScale()
                                .clip(CircleShape)
                                .clickable(enabled = canSend) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val prompt = inputText
                                    val uri = attachedImageUri
                                    inputText = ""
                                    attachedImageUri = null
                                    val extractedImagePrompt = if (uri == null) {
                                        VerdeAiClient.extractImageGenPrompt(prompt)
                                    } else null
                                    if (imageGenMode || extractedImagePrompt != null || prompt.trimStart().startsWith("/imagine ", ignoreCase = true)) {
                                        val clean = extractedImagePrompt
                                            ?: prompt.trimStart().removePrefix("/imagine ").removePrefix("/IMAGINE ").trim()
                                        onGenerateImage(clean.ifBlank { prompt })
                                    } else {
                                        onSendPrompt(prompt, uri)
                                    }
                                }
                                .testTag("verde_ai_send_button"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send to VerdeAI",
                                    tint = if (verde.isDark) Color(0xFF0B1014) else Color.White,
                                )
                            }
                        }
                    }
                }
            }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear conversation?") },
            text = { Text("This clears your VerdeAI messages from your account.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearConfirm = false
                        onClearConversation()
                    },
                    modifier = Modifier.testTag("verde_ai_confirm_clear_button"),
                ) {
                    Text("Clear", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel")
                }
            },
        )
    }

    if (showMemoryDialog) {
        VerdeAiPersonalMemoryDialog(
            memories = personalMemories,
            onDismiss = { showMemoryDialog = false },
            onAdd = { fact ->
                onAddMemory(fact)
                onNotice("Saved to VerdeAI memory")
            },
            onRemove = { idx -> onRemoveMemory(idx) },
            onClearAll = {
                onClearMemories()
                onNotice("Personal memory cleared")
            },
        )
    }

    fullscreenImage?.let { (imgId, dataUrl, caption) ->
        val bmp = remember(imgId, dataUrl) {
            com.example.data.VerdeAiWatermark.loadDisplayBitmap(context, imgId, dataUrl)?.asImageBitmap()
        }
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { fullscreenImage = null },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .testTag("verde_ai_fullscreen_image_dialog"),
            ) {
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = caption.ifBlank { "Generated VerdeAI image" },
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 76.dp),
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 12.dp, vertical = 16.dp),
                ) {
                    IconButton(
                        onClick = { fullscreenImage = null },
                        modifier = Modifier.testTag("verde_ai_fullscreen_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close preview",
                            tint = Color.White,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = {
                                onSaveGeneratedImage(dataUrl)
                            },
                            modifier = Modifier.testTag("verde_ai_fullscreen_save_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = "Save image",
                                tint = verde.brandGreen,
                            )
                        }
                        IconButton(
                            onClick = {
                                com.example.data.VerdeAiWatermark.shareImage(
                                    context = context,
                                    imageId = imgId,
                                    imageDataUrl = dataUrl,
                                    caption = caption,
                                )
                            },
                            modifier = Modifier.testTag("verde_ai_fullscreen_share_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = "Share image",
                                tint = Color.White,
                            )
                        }
                    }
                }
                if (caption.isNotBlank()) {
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                    )
                }
            }
        }
    }

    if (showSavedSnippetsDialog) {
        SavedCodeSnippetsDialog(
            onDismiss = { showSavedSnippetsDialog = false },
            onPreview = { snippet ->
                showSavedSnippetsDialog = false
                previewCodeTitle = snippet.title
                previewCodeSaved = true
                previewCodePayload = snippet.language to snippet.code
            },
            onNotice = onNotice,
        )
    }

    previewCodePayload?.let { (lang, code) ->
        VerdeCodePreviewDialog(
            language = lang,
            code = code,
            initialTitle = previewCodeTitle,
            initiallySaved = previewCodeSaved,
            onDismiss = {
                previewCodePayload = null
                previewCodeTitle = null
                previewCodeSaved = false
            },
            onNotice = onNotice,
        )
    }
}

@Composable
private fun VerdeAiPersonalMemoryDialog(
    memories: List<String>,
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit,
    onRemove: (Int) -> Unit,
    onClearAll: () -> Unit,
) {
    val verde = LocalVerdeColors.current
    var draft by remember { mutableStateOf("") }
    val maxItem = VerdeAiClient.MAX_MEMORY_ITEM_CHARS
    val maxTotal = VerdeAiClient.MAX_PERSONAL_MEMORIES

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = if (verde.isDark) Color(0xFF13191D) else MaterialTheme.colorScheme.surface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Psychology,
                    contentDescription = null,
                    tint = verde.brandGreen,
                )
                Text("Personal memory", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Text(
                    text = "Facts saved here help VerdeAI personalize replies for you on this device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = verde.textSecondary,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it.take(maxItem) },
                        placeholder = { Text("e.g. Reply briefly in Hinglish") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("verde_ai_memory_input"),
                    )
                    IconButton(
                        enabled = draft.isNotBlank() && memories.size < maxTotal,
                        onClick = {
                            onAdd(draft.trim())
                            draft = ""
                        },
                        modifier = Modifier.testTag("verde_ai_memory_add_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Save memory",
                            tint = if (draft.isNotBlank() && memories.size < maxTotal) verde.brandGreen else verde.textSecondary,
                        )
                    }
                }
                Text(
                    text = "${memories.size} / $maxTotal saved",
                    style = MaterialTheme.typography.labelSmall,
                    color = verde.textSecondary,
                )
                if (memories.isEmpty()) {
                    Surface(
                        color = verde.composerBackground,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "No memories yet. Add your preferences, language, goals, or role.",
                            style = MaterialTheme.typography.bodySmall,
                            color = verde.textSecondary,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                } else {
                    memories.forEachIndexed { idx, fact ->
                        Surface(
                            color = verde.composerBackground,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(0.5.dp, verde.divider),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(start = 12.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                            ) {
                                Text(
                                    text = fact,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = verde.textPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { onRemove(idx) },
                                    modifier = Modifier.testTag("verde_ai_memory_delete_$idx"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete memory",
                                        tint = verde.textSecondary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = verde.brandGreen),
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    text = "Done",
                    color = if (verde.isDark) Color(0xFF0B1014) else Color.White,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = if (memories.isNotEmpty()) {
            {
                TextButton(
                    onClick = onClearAll,
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Clear all", color = MaterialTheme.colorScheme.error)
                }
            }
        } else null,
    )
}

@Composable
private fun VerdeAiWelcomeView(
    activeMode: VerdeAiMode,
    enabled: Boolean,
    onPickSuggestion: (AiPromptSuggestion) -> Unit,
) {
    val verde = LocalVerdeColors.current
    val greeting = remember {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(0.55f))
        Text(
            text = greeting,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Medium,
            fontSize = 28.sp,
            letterSpacing = (-0.4).sp,
            color = verde.textPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "${activeMode.emoji} ${activeMode.label} • ${activeMode.tagline}",
            style = MaterialTheme.typography.bodySmall,
            color = verde.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 300.dp),
        )
        Spacer(Modifier.weight(1f))
        // Stacked clean prompt rows matching WhatsApp Meta AI layout (video 00:10)
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(bottom = 4.dp),
        ) {
            VERDE_AI_SUGGESTIONS.take(3).forEach { item ->
                Surface(
                    color = if (verde.isDark) Color(0xFF161C20) else verde.composerBackground,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        width = 0.75.dp,
                        color = if (verde.isDark) Color(0xFF262F34) else verde.divider,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = enabled) { onPickSuggestion(item) }
                        .testTag("verde_ai_suggestion_${item.title.lowercase().replace(' ', '_')}"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Article,
                            contentDescription = null,
                            tint = verde.textSecondary,
                            modifier = Modifier.size(19.dp),
                        )
                        Text(
                            text = item.prompt,
                            style = MaterialTheme.typography.bodyMedium,
                            color = verde.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VerdeAiMessageBubble(
    messageId: String = "",
    content: String,
    isUser: Boolean,
    isStreaming: Boolean,
    showRegenerate: Boolean,
    showContinue: Boolean = false,
    imageDataUrl: String? = null,
    onCopy: () -> Unit,
    onCopyCode: (String) -> Unit,
    onPreviewCode: ((String, String) -> Unit)? = null,
    onShare: () -> Unit,
    onRegenerate: () -> Unit,
    onContinue: () -> Unit = {},
    onSaveImage: (() -> Unit)? = null,
    onOpenImage: (() -> Unit)? = null,
) {
    val verde = LocalVerdeColors.current
    val context = LocalContext.current
    val decodedImage = remember(messageId, imageDataUrl) {
        com.example.data.VerdeAiWatermark.loadDisplayBitmap(context, messageId, imageDataUrl)?.asImageBitmap()
    }
    val userBubbleColor = if (verde.isDark) Color(0xFF144D37) else verde.outgoingBubble
    val userBubbleTextColor = if (verde.isDark) Color(0xFFF7F8FA) else verde.textPrimary
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top,
    ) {
        if (!isUser) {
            VerdeAiRing(
                size = 24.dp,
                strokeWidth = 2.8.dp,
                isThinking = isStreaming,
                modifier = Modifier.padding(top = 6.dp, end = 8.dp),
            )
        }
        Column(
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start,
            modifier = if (isUser) {
                Modifier.widthIn(max = 316.dp)
            } else {
                Modifier
                    .weight(1f, fill = false)
                    .widthIn(max = 580.dp)
            },
        ) {
            Surface(
                color = if (isUser) userBubbleColor else if (verde.isDark) Color(0xFF1F272A) else verde.composerBackground,
                shape = RoundedCornerShape(
                    topStart = if (isUser) 18.dp else 6.dp,
                    topEnd = if (isUser) 6.dp else 18.dp,
                    bottomStart = 18.dp,
                    bottomEnd = 18.dp,
                ),
                border = if (isUser) null else BorderStroke(0.5.dp, verde.divider),
                tonalElevation = if (isUser) 0.dp else 1.dp,
            ) {
                Column(
                    modifier = Modifier.padding(
                        start = if (decodedImage != null) 6.dp else 14.dp,
                        end = if (decodedImage != null) 6.dp else 14.dp,
                        top = if (decodedImage != null) 6.dp else 10.dp,
                        bottom = 10.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(if (decodedImage != null) 6.dp else 0.dp),
                ) {
                    if (decodedImage != null) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (!isUser) Color(0xFF0B1014) else Color.Transparent)
                                .then(
                                    if (onOpenImage != null) Modifier.clickable(onClick = onOpenImage) else Modifier
                                )
                                .testTag(if (!isUser) "verde_ai_generated_image" else "verde_ai_attached_image"),
                        ) {
                            Image(
                                bitmap = decodedImage,
                                contentDescription = if (!isUser) "Generated VerdeAI image (tap to expand)" else "Attached photo",
                                // Fit for generated images so the bottom-right VerdeAI watermark is never cropped
                                contentScale = if (!isUser) ContentScale.Fit else ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = if (!isUser) 320.dp else 220.dp),
                            )
                        }
                    }
                    Box(modifier = Modifier.padding(horizontal = if (decodedImage != null) 8.dp else 0.dp)) {
                        if (isStreaming && content.isBlank()) {
                            ThinkingDots(color = verde.accent)
                        } else if (isUser) {
                            SelectionContainer {
                                Text(
                                    text = content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = userBubbleTextColor,
                                )
                            }
                        } else {
                            VerdeMarkdownContent(
                                text = content,
                                textColor = verde.textPrimary,
                                accentColor = verde.accent,
                                onCopyCode = onCopyCode,
                                onPreviewCode = onPreviewCode,
                            )
                        }
                    }
                }
            }

            if (!isUser && !isStreaming && content.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.padding(start = 2.dp, top = 2.dp),
                ) {
                    IconButton(onClick = onCopy) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copy reply",
                            tint = verde.textSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    if (onSaveImage != null) {
                        IconButton(
                            onClick = onSaveImage,
                            modifier = Modifier.testTag("verde_ai_save_image_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = "Save generated image",
                                tint = verde.brandGreen,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    IconButton(onClick = onShare) {
                        Icon(
                            imageVector = Icons.Filled.Share,
                            contentDescription = "Share reply",
                            tint = verde.textSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    if (showRegenerate) {
                        IconButton(
                            onClick = onRegenerate,
                            modifier = Modifier.testTag("verde_ai_regenerate_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Regenerate reply",
                                tint = verde.textSecondary,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                    }
                    if (showContinue) {
                        Spacer(Modifier.width(4.dp))
                        Surface(
                            color = verde.brandGreen.copy(alpha = if (verde.isDark) 0.18f else 0.12f),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(0.9.dp, verde.brandGreen.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(onClick = onContinue)
                                .testTag("verde_ai_continue_button"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PlayArrow,
                                    contentDescription = "Continue generating",
                                    tint = verde.brandGreen,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "Continue generating",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = verde.brandGreen,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThinkingDots(color: Color) {
    val transition = rememberInfiniteTransition(label = "thinkingDots")
    Row(
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 4.dp, horizontal = 2.dp),
    ) {
        repeat(3) { idx ->
            val alpha by transition.animateFloat(
                initialValue = 0.25f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 520, delayMillis = idx * 140),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "dot_$idx",
            )
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .alpha(alpha)
                    .clip(CircleShape)
                    .background(color),
            )
        }
    }
}
