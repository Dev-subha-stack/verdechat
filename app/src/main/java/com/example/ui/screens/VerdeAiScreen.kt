package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.VerdeAiClient
import com.example.data.VerdeAiMessage
import com.example.ui.components.VerdeAiRing
import com.example.ui.components.pressScale
import com.example.ui.theme.LocalVerdeColors

private data class AiPromptSuggestion(
    val title: String,
    val prompt: String,
    val emoji: String,
)

private val VERDE_AI_SUGGESTIONS = listOf(
    AiPromptSuggestion("Draft a reply", "Help me write a warm, concise reply saying I'll catch up tonight.", "💬"),
    AiPromptSuggestion("Explain simply", "Explain how quantum computing works in 3 simple bullet points.", "✨"),
    AiPromptSuggestion("Help with code", "Write a clean Kotlin coroutine helper that retries a network call 3 times.", "💻"),
    AiPromptSuggestion("Translate", "Translate 'Looking forward to meeting you tomorrow!' into Spanish, French, and Japanese.", "🌍"),
    AiPromptSuggestion("Plan my day", "Create a focused 3-hour evening routine for learning, fitness, and rest.", "🗓️"),
    AiPromptSuggestion("Quick quiz", "Give me 3 fun general-knowledge trivia questions with answers.", "🧠"),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerdeAiScreen(
    messages: List<VerdeAiMessage>,
    streamingReply: String?,
    isGenerating: Boolean,
    errorMessage: String?,
    initialPrompt: String? = null,
    onConsumeInitialPrompt: () -> Unit = {},
    onSendPrompt: (String) -> Unit,
    onStopGenerating: () -> Unit,
    onRetryLast: () -> Unit,
    onRegenerateLast: () -> Unit,
    onClearConversation: () -> Unit,
    onDismissError: () -> Unit,
    onNotice: (String) -> Unit,
    onBack: () -> Unit,
) {
    val verde = LocalVerdeColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    val isConfigured = remember { VerdeAiClient.isConfigured() }

    var inputText by remember { mutableStateOf("") }
    var showClearConfirm by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    BackHandler(onBack = onBack)

    LaunchedEffect(initialPrompt) {
        val seed = initialPrompt?.trim().orEmpty()
        if (seed.isNotEmpty()) {
            onConsumeInitialPrompt()
            onSendPrompt(seed)
        }
    }

    LaunchedEffect(messages.size, streamingReply) {
        val count = messages.size + if (streamingReply != null) 1 else 0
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
                            modifier = Modifier.padding(vertical = 4.dp, horizontal = 2.dp),
                        ) {
                            VerdeAiRing(size = 32.dp, strokeWidth = 3.5.dp, isThinking = isGenerating)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "VerdeAI",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = verde.topBarContent,
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        imageVector = Icons.Filled.Verified,
                                        contentDescription = "Official assistant",
                                        tint = verde.accent,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Text(
                                    text = "verde-1.2",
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
                            text = "Add your Groq key as GROQ_API_KEY in the AI Studio Secrets panel to start chatting with VerdeAI.",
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
                        onPickSuggestion = { suggestion ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSendPrompt(suggestion.prompt)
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
                                content = msg.content,
                                isUser = msg.isUser,
                                isStreaming = false,
                                showRegenerate = isLatestAssistant,
                                onCopy = {
                                    clipboard.setText(AnnotatedString(msg.content))
                                    onNotice("Copied to clipboard")
                                },
                                onShare = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, msg.content)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share VerdeAI reply"))
                                },
                                onRegenerate = onRegenerateLast,
                            )
                        }

                        if (streamingReply != null) {
                            item(key = "streaming_assistant_bubble") {
                                VerdeAiMessageBubble(
                                    content = streamingReply,
                                    isUser = false,
                                    isStreaming = true,
                                    showRegenerate = false,
                                    onCopy = {},
                                    onShare = {},
                                    onRegenerate = {},
                                )
                            }
                        }
                    }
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
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        VerdeAiRing(size = 22.dp, strokeWidth = 2.6.dp, isThinking = isGenerating)
                        Spacer(Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (inputText.isEmpty()) {
                                Text(
                                    text = "Ask VerdeAI anything...",
                                    color = verde.textSecondary,
                                    fontSize = 15.5.sp,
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
                    val canSend = inputText.isNotBlank()
                    Surface(
                        color = if (canSend) verde.accent else verde.accent.copy(alpha = 0.4f),
                        shape = CircleShape,
                        modifier = Modifier
                            .size(48.dp)
                            .pressScale()
                            .clip(CircleShape)
                            .clickable(enabled = canSend) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val prompt = inputText
                                inputText = ""
                                onSendPrompt(prompt)
                            }
                            .testTag("verde_ai_send_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send to VerdeAI",
                                tint = Color.White,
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
            title = { Text("Clear VerdeAI chat?") },
            text = { Text("This deletes your saved VerdeAI conversation history from your account.") },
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
}

@Composable
private fun VerdeAiWelcomeView(
    onPickSuggestion: (AiPromptSuggestion) -> Unit,
) {
    val verde = LocalVerdeColors.current
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "welcome_hero") {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(vertical = 12.dp),
            ) {
                VerdeAiRing(size = 76.dp, strokeWidth = 7.dp, isThinking = false)
                Spacer(Modifier.height(18.dp))
                Text(
                    text = "Ask VerdeAI anything",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = verde.textPrimary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Fast answers, drafts, translations & code powered by verde-1.2.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = verde.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 320.dp),
                )
            }
        }

        item(key = "welcome_suggestions") {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
            ) {
                VERDE_AI_SUGGESTIONS.chunked(2).forEach { rowItems ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        rowItems.forEach { item ->
                            Surface(
                                color = verde.composerBackground,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(0.5.dp, verde.divider),
                                tonalElevation = 1.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 68.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onPickSuggestion(item) }
                                    .testTag("verde_ai_suggestion_${item.title.lowercase().replace(' ', '_')}"),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(text = "${item.emoji}  ${item.title}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge, color = verde.textPrimary)
                                    Text(
                                        text = item.prompt,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = verde.textSecondary,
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
}

@Composable
private fun VerdeAiMessageBubble(
    content: String,
    isUser: Boolean,
    isStreaming: Boolean,
    showRegenerate: Boolean,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onRegenerate: () -> Unit,
) {
    val verde = LocalVerdeColors.current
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
            modifier = Modifier.widthIn(max = 310.dp),
        ) {
            Surface(
                color = if (isUser) verde.accent else verde.composerBackground,
                shape = RoundedCornerShape(
                    topStart = if (isUser) 18.dp else 6.dp,
                    topEnd = if (isUser) 6.dp else 18.dp,
                    bottomStart = 18.dp,
                    bottomEnd = 18.dp,
                ),
                border = if (isUser) null else BorderStroke(0.5.dp, verde.divider),
                tonalElevation = if (isUser) 0.dp else 1.dp,
            ) {
                Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    if (isStreaming && content.isBlank()) {
                        ThinkingDots(color = verde.accent)
                    } else if (isUser) {
                        SelectionContainer {
                            Text(
                                text = content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                            )
                        }
                    } else {
                        MarkdownContent(
                            text = content,
                            textColor = verde.textPrimary,
                            accentColor = verde.accent,
                            onCopyCode = { code ->
                                // Handled via inline button below
                            },
                        )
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

@Composable
private fun MarkdownContent(
    text: String,
    textColor: Color,
    accentColor: Color,
    onCopyCode: (String) -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val blocks = remember(text) { splitMarkdownBlocks(text) }
    val verde = LocalVerdeColors.current

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.TextBlock -> {
                    val annotated = remember(block.text, textColor, accentColor) {
                        formatInlineMarkdown(block.text, textColor, accentColor)
                    }
                    SelectionContainer {
                        Text(
                            text = annotated,
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                            color = textColor,
                        )
                    }
                }
                is MdBlock.CodeBlock -> {
                    Surface(
                        color = if (verde.isDark) Color(0xFF0B141A) else Color(0xFF1F2C34),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 10.dp, end = 2.dp, top = 2.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Code,
                                    contentDescription = null,
                                    tint = Color(0xFF8696A0),
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = block.language.ifBlank { "code" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF8696A0),
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(block.code))
                                        onCopyCode(block.code)
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = "Copy code",
                                        tint = Color(0xFFE9EDEF),
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            }
                            SelectionContainer {
                                Text(
                                    text = block.code,
                                    color = Color(0xFFE9EDEF),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp,
                                    modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private sealed interface MdBlock {
    data class TextBlock(val text: String) : MdBlock
    data class CodeBlock(val language: String, val code: String) : MdBlock
}

private fun splitMarkdownBlocks(raw: String): List<MdBlock> {
    val result = mutableListOf<MdBlock>()
    val regex = Regex("```([a-zA-Z0-9_+\\-]*)\\n([\\s\\S]*?)(```|$)")
    var lastIdx = 0
    for (match in regex.findAll(raw)) {
        if (match.range.first > lastIdx) {
            val before = raw.substring(lastIdx, match.range.first).trim()
            if (before.isNotEmpty()) result.add(MdBlock.TextBlock(before))
        }
        val lang = match.groupValues[1].trim()
        val code = match.groupValues[2].trimEnd()
        if (code.isNotEmpty()) result.add(MdBlock.CodeBlock(lang, code))
        lastIdx = match.range.last + 1
    }
    if (lastIdx < raw.length) {
        val tail = raw.substring(lastIdx).trim()
        if (tail.isNotEmpty()) result.add(MdBlock.TextBlock(tail))
    }
    return result.ifEmpty { listOf(MdBlock.TextBlock(raw)) }
}

private fun formatInlineMarkdown(
    input: String,
    textColor: Color,
    accentColor: Color,
): AnnotatedString = buildAnnotatedString {
    val normalized = input
        .lines()
        .joinToString("\n") { line ->
            val trimmed = line.trimStart()
            when {
                trimmed.startsWith("- ") -> "• ${trimmed.removePrefix("- ")}"
                trimmed.startsWith("* ") -> "• ${trimmed.removePrefix("* ")}"
                trimmed.startsWith("### ") -> "**${trimmed.removePrefix("### ")}**"
                trimmed.startsWith("## ") -> "**${trimmed.removePrefix("## ")}**"
                trimmed.startsWith("# ") -> "**${trimmed.removePrefix("# ")}**"
                else -> line
            }
        }

    val tokenRegex = Regex("(\\*\\*[^*]+\\*\\*|`[^`]+`)")
    var idx = 0
    for (match in tokenRegex.findAll(normalized)) {
        if (match.range.first > idx) {
            append(normalized.substring(idx, match.range.first))
        }
        val token = match.value
        when {
            token.startsWith("**") && token.endsWith("**") -> {
                pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = textColor))
                append(token.substring(2, token.length - 2))
                pop()
            }
            token.startsWith("`") && token.endsWith("`") -> {
                pushStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        background = accentColor.copy(alpha = 0.14f),
                        color = textColor,
                    )
                )
                append(" ${token.substring(1, token.length - 1)} ")
                pop()
            }
        }
        idx = match.range.last + 1
    }
    if (idx < normalized.length) {
        append(normalized.substring(idx))
    }
}
