package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalVerdeColors
import kotlinx.coroutines.delay

/**
 * Shared rich Markdown renderer for VerdeAI (verde-1.3), @VerdeAI chat bubbles,
 * and Chat Summary sheets.
 *
 * Supports H1–H6 headings, bold/italic/bold-italic, strikethrough, inline code,
 * syntax-highlighted fenced code blocks with copy feedback, blockquotes,
 * horizontal rules, pipe tables, bullet & numbered lists, and clickable links.
 */
@Composable
fun VerdeMarkdownContent(
    text: String,
    textColor: Color = LocalVerdeColors.current.textPrimary,
    accentColor: Color = LocalVerdeColors.current.accent,
    modifier: Modifier = Modifier,
    onCopyCode: ((String) -> Unit)? = null,
    onPreviewCode: ((language: String, code: String) -> Unit)? = null,
) {
    val verde = LocalVerdeColors.current
    val clipboard = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current
    val haptic = LocalHapticFeedback.current
    val blocks = remember(text) { parseMarkdownBlocks(text) }

    val openSafeUrl: (String) -> Unit = { rawUrl ->
        val trimmed = rawUrl.trim()
        val lower = trimmed.lowercase()
        val isPlaceholderHost = lower.contains("dummyimage.com") ||
            lower.contains("via.placeholder.com") ||
            lower.contains("placehold.co") ||
            lower.contains("placeholder.com") ||
            lower.contains("loremflickr.com")
        if (!isPlaceholderHost && (lower.startsWith("https://") || lower.startsWith("http://"))) {
            runCatching { uriHandler.openUri(trimmed) }
        }
    }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        blocks.forEach { block ->
            when (block) {
                is MdNode.Heading -> {
                    val baseStyle = when (block.level) {
                        1 -> MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold)
                        2 -> MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.Bold)
                        3 -> MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold)
                        4 -> MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold)
                        5 -> MaterialTheme.typography.bodyMedium.copy(fontSize = 14.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold)
                        else -> MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold)
                    }
                    val headingColor = if (block.level >= 5) verde.textSecondary else textColor
                    Column(modifier = Modifier.padding(top = if (block.level <= 2) 4.dp else 2.dp)) {
                        RichInlineText(
                            raw = block.text,
                            baseStyle = baseStyle,
                            textColor = headingColor,
                            accentColor = accentColor,
                            onOpenUrl = openSafeUrl,
                        )
                        if (block.level == 1) {
                            Spacer(Modifier.height(3.dp))
                            HorizontalDivider(
                                color = accentColor.copy(alpha = 0.28f),
                                thickness = 1.dp,
                            )
                        }
                    }
                }

                is MdNode.Paragraph -> {
                    RichInlineText(
                        raw = block.text,
                        baseStyle = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                        textColor = textColor,
                        accentColor = accentColor,
                        onOpenUrl = openSafeUrl,
                    )
                }

                is MdNode.BulletList -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        block.items.forEach { item ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 21.sp,
                                    ),
                                    color = accentColor,
                                    modifier = Modifier.padding(start = 2.dp, end = 8.dp),
                                )
                                Box(modifier = Modifier.weight(1f)) {
                                    RichInlineText(
                                        raw = item,
                                        baseStyle = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                                        textColor = textColor,
                                        accentColor = accentColor,
                                        onOpenUrl = openSafeUrl,
                                    )
                                }
                            }
                        }
                    }
                }

                is MdNode.OrderedList -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        block.items.forEach { (num, item) ->
                            Row(
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "$num.",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = FontWeight.SemiBold,
                                        lineHeight = 21.sp,
                                    ),
                                    color = accentColor,
                                    modifier = Modifier
                                        .widthIn(min = 20.dp)
                                        .padding(end = 6.dp),
                                )
                                Box(modifier = Modifier.weight(1f)) {
                                    RichInlineText(
                                        raw = item,
                                        baseStyle = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                                        textColor = textColor,
                                        accentColor = accentColor,
                                        onOpenUrl = openSafeUrl,
                                    )
                                }
                            }
                        }
                    }
                }

                is MdNode.Blockquote -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .clip(RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                            .background(accentColor.copy(alpha = if (verde.isDark) 0.12f else 0.08f)),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.5.dp)
                                .fillMaxHeight()
                                .background(accentColor.copy(alpha = 0.85f)),
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                        ) {
                            RichInlineText(
                                raw = block.text,
                                baseStyle = MaterialTheme.typography.bodyMedium.copy(
                                    fontStyle = FontStyle.Italic,
                                    lineHeight = 20.sp,
                                ),
                                textColor = textColor.copy(alpha = 0.9f),
                                accentColor = accentColor,
                                onOpenUrl = openSafeUrl,
                            )
                        }
                    }
                }

                is MdNode.HorizontalRule -> {
                    HorizontalDivider(
                        color = verde.divider,
                        thickness = 1.dp,
                        modifier = Modifier.padding(vertical = 3.dp),
                    )
                }

                is MdNode.Table -> {
                    MarkdownTableView(
                        headers = block.headers,
                        rows = block.rows,
                        textColor = textColor,
                        accentColor = accentColor,
                        onOpenUrl = openSafeUrl,
                    )
                }

                is MdNode.CodeBlock -> {
                    SyntaxHighlightedCodeBlock(
                        language = block.language,
                        code = block.code,
                        onCopy = { code ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            clipboard.setText(AnnotatedString(code))
                            onCopyCode?.invoke(code)
                        },
                        onPreview = if (onPreviewCode != null && isPreviewableCode(block.language, block.code)) {
                            {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onPreviewCode(block.language, block.code)
                            }
                        } else null,
                    )
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
@Composable
private fun RichInlineText(
    raw: String,
    baseStyle: TextStyle,
    textColor: Color,
    accentColor: Color,
    onOpenUrl: (String) -> Unit,
) {
    val annotated = remember(raw, textColor, accentColor) {
        parseInlineMarkdown(raw, textColor, accentColor)
    }
    val hasLinks = remember(annotated) {
        annotated.getStringAnnotations(URL_TAG, 0, annotated.length).isNotEmpty()
    }
    SelectionContainer {
        if (hasLinks) {
            ClickableText(
                text = annotated,
                style = baseStyle.copy(color = textColor),
                onClick = { offset ->
                    annotated.getStringAnnotations(URL_TAG, offset, offset)
                        .firstOrNull()
                        ?.item
                        ?.let(onOpenUrl)
                },
            )
        } else {
            Text(
                text = annotated,
                style = baseStyle,
                color = textColor,
            )
        }
    }
}

@Composable
private fun MarkdownTableView(
    headers: List<String>,
    rows: List<List<String>>,
    textColor: Color,
    accentColor: Color,
    onOpenUrl: (String) -> Unit,
) {
    val verde = LocalVerdeColors.current
    val columnCount = maxOf(headers.size, rows.maxOfOrNull { it.size } ?: 0).coerceAtLeast(1)

    Surface(
        color = if (verde.isDark) Color.White.copy(alpha = 0.03f) else Color.Black.copy(alpha = 0.02f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(0.8.dp, verde.divider),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.horizontalScroll(rememberScrollState())) {
            // Header row
            Row(
                modifier = Modifier
                    .background(accentColor.copy(alpha = if (verde.isDark) 0.16f else 0.10f))
                    .border(0.dp, Color.Transparent),
            ) {
                for (c in 0 until columnCount) {
                    Box(
                        modifier = Modifier
                            .widthIn(min = 84.dp, max = 180.dp)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        RichInlineText(
                            raw = headers.getOrNull(c).orEmpty(),
                            baseStyle = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                lineHeight = 17.sp,
                            ),
                            textColor = textColor,
                            accentColor = accentColor,
                            onOpenUrl = onOpenUrl,
                        )
                    }
                }
            }
            HorizontalDivider(color = verde.divider, thickness = 0.8.dp)
            rows.forEachIndexed { rIdx, row ->
                Row(
                    modifier = Modifier.background(
                        if (rIdx % 2 == 1) {
                            if (verde.isDark) Color.White.copy(alpha = 0.03f) else Color.Black.copy(alpha = 0.025f)
                        } else Color.Transparent
                    ),
                ) {
                    for (c in 0 until columnCount) {
                        Box(
                            modifier = Modifier
                                .widthIn(min = 84.dp, max = 180.dp)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            RichInlineText(
                                raw = row.getOrNull(c).orEmpty(),
                                baseStyle = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                                textColor = textColor,
                                accentColor = accentColor,
                                onOpenUrl = onOpenUrl,
                            )
                        }
                    }
                }
                if (rIdx < rows.lastIndex) {
                    HorizontalDivider(color = verde.divider.copy(alpha = 0.6f), thickness = 0.5.dp)
                }
            }
        }
    }
}

@Composable
private fun SyntaxHighlightedCodeBlock(
    language: String,
    code: String,
    onCopy: (String) -> Unit,
    onPreview: (() -> Unit)? = null,
) {
    val verde = LocalVerdeColors.current
    var copied by remember(code) { mutableStateOf(false) }
    val highlighted = remember(code, language) { highlightCode(code, language) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800L)
            copied = false
        }
    }

    Surface(
        color = if (verde.isDark) Color(0xFF0B1014) else Color(0xFF1A252C),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.08f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White.copy(alpha = 0.04f))
                    .padding(start = 12.dp, end = 2.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Code,
                    contentDescription = null,
                    tint = Color(0xFF69F0AE),
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = language.ifBlank { "code" }.lowercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF9EB0BA),
                    modifier = Modifier.weight(1f),
                )
                if (onPreview != null) {
                    Surface(
                        color = Color(0xFF69F0AE).copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(0.6.dp, Color(0xFF69F0AE).copy(alpha = 0.45f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onPreview)
                            .testTag("code_block_preview_button"),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Visibility,
                                contentDescription = "Preview code",
                                tint = Color(0xFF69F0AE),
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "Preview",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF69F0AE),
                            )
                        }
                    }
                }
                IconButton(
                    onClick = {
                        copied = true
                        onCopy(code)
                    },
                    modifier = Modifier.testTag("code_block_copy_button"),
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                        contentDescription = if (copied) "Copied" else "Copy code",
                        tint = if (copied) Color(0xFF69F0AE) else Color(0xFFE9EDEF),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                SelectionContainer {
                    Text(
                        text = highlighted,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.5.sp,
                        lineHeight = 18.5.sp,
                    )
                }
            }
        }
    }
}

private const val URL_TAG = "md_url"

private sealed interface MdNode {
    data class Heading(val level: Int, val text: String) : MdNode
    data class Paragraph(val text: String) : MdNode
    data class BulletList(val items: List<String>) : MdNode
    data class OrderedList(val items: List<Pair<String, String>>) : MdNode
    data class Blockquote(val text: String) : MdNode
    data object HorizontalRule : MdNode
    data class Table(val headers: List<String>, val rows: List<List<String>>) : MdNode
    data class CodeBlock(val language: String, val code: String) : MdNode
}

private val headingRegex = Regex("""^(#{1,6})\s+(.*)$""")
private val hrRegex = Regex("""^(?:[-*_]\s*){3,}$""")
private val bulletRegex = Regex("""^[-*•]\s+(.*)$""")
private val orderedRegex = Regex("""^(\d+)[.)]\s+(.*)$""")
private val tableSepRegex = Regex("""^\|?\s*:?-{2,}:?\s*(\|\s*:?-{2,}:?\s*)+\|?$""")

private fun parseMarkdownBlocks(raw: String): List<MdNode> {
    val lines = raw.replace("\r\n", "\n").lines()
    val nodes = mutableListOf<MdNode>()
    var i = 0

    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()

        if (trimmed.isEmpty()) {
            i++
            continue
        }

        // Fenced code block (supports unclosed fences during streaming)
        if (trimmed.startsWith("```")) {
            val lang = trimmed.removePrefix("```").trim()
            val codeLines = mutableListOf<String>()
            i++
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                codeLines.add(lines[i])
                i++
            }
            if (i < lines.size) i++ // consume closing fence
            nodes.add(MdNode.CodeBlock(lang, codeLines.joinToString("\n")))
            continue
        }

        // Headings H1–H6
        headingRegex.matchEntire(trimmed)?.let { m ->
            val level = m.groupValues[1].length.coerceIn(1, 6)
            val content = m.groupValues[2].trim().trimEnd('#').trim()
            nodes.add(MdNode.Heading(level, content))
            i++
            continue
        }

        // Horizontal rule
        if (hrRegex.matches(trimmed)) {
            nodes.add(MdNode.HorizontalRule)
            i++
            continue
        }

        // Pipe table (header + separator + rows)
        if ('|' in trimmed && i + 1 < lines.size && tableSepRegex.matches(lines[i + 1].trim())) {
            val headers = splitTableRow(trimmed)
            i += 2
            val rows = mutableListOf<List<String>>()
            while (i < lines.size && '|' in lines[i] && lines[i].isNotBlank()) {
                rows.add(splitTableRow(lines[i].trim()))
                i++
            }
            nodes.add(MdNode.Table(headers, rows))
            continue
        }

        // Blockquote
        if (trimmed.startsWith(">")) {
            val quoteLines = mutableListOf<String>()
            while (i < lines.size && lines[i].trim().startsWith(">")) {
                quoteLines.add(lines[i].trim().removePrefix(">").trimStart())
                i++
            }
            nodes.add(MdNode.Blockquote(quoteLines.joinToString("\n")))
            continue
        }

        // Bullet list
        if (bulletRegex.matches(trimmed)) {
            val items = mutableListOf<String>()
            while (i < lines.size) {
                val m = bulletRegex.matchEntire(lines[i].trim()) ?: break
                items.add(m.groupValues[1])
                i++
            }
            nodes.add(MdNode.BulletList(items))
            continue
        }

        // Ordered list
        if (orderedRegex.matches(trimmed)) {
            val items = mutableListOf<Pair<String, String>>()
            while (i < lines.size) {
                val m = orderedRegex.matchEntire(lines[i].trim()) ?: break
                items.add(m.groupValues[1] to m.groupValues[2])
                i++
            }
            nodes.add(MdNode.OrderedList(items))
            continue
        }

        // Regular paragraph (merge consecutive plain lines)
        val paraLines = mutableListOf<String>()
        while (i < lines.size) {
            val cur = lines[i].trim()
            if (cur.isEmpty() ||
                cur.startsWith("```") ||
                cur.startsWith(">") ||
                headingRegex.matches(cur) ||
                hrRegex.matches(cur) ||
                bulletRegex.matches(cur) ||
                orderedRegex.matches(cur) ||
                ('|' in cur && i + 1 < lines.size && tableSepRegex.matches(lines[i + 1].trim()))
            ) break
            paraLines.add(lines[i].trimEnd())
            i++
        }
        if (paraLines.isNotEmpty()) {
            nodes.add(MdNode.Paragraph(paraLines.joinToString("\n")))
        } else {
            // Safety progress guard
            nodes.add(MdNode.Paragraph(line))
            i++
        }
    }

    return nodes.ifEmpty { listOf(MdNode.Paragraph(raw)) }
}

private fun splitTableRow(line: String): List<String> =
    line.trim()
        .removePrefix("|")
        .removeSuffix("|")
        .split("|")
        .map { it.trim() }

private val placeholderHostRegex = Regex(
    """(?:dummyimage\.com|via\.placeholder\.com|placehold\.co|placeholder\.com|loremflickr\.com)""",
    RegexOption.IGNORE_CASE,
)

private val inlineTokenRegex = Regex(
    """(`[^`\n]+`|!\[[^\]]*\]\((https?://[^\s)]+)\)|\[[^\]]+\]\((https?://[^\s)]+)\)|\*\*\*[^*\n]+\*\*\*|___[^_\n]+___|\*\*[^*\n]+\*\*|__[^_\n]+__|~~[^~\n]+~~|\*[^*\s][^*\n]*\*|\*[^*\s]\*|(?<![A-Za-z0-9])_[^_\s][^_\n]*_(?![A-Za-z0-9]))"""
)

private fun parseInlineMarkdown(
    input: String,
    textColor: Color,
    accentColor: Color,
): AnnotatedString = buildAnnotatedString {
    var cursor = 0
    for (match in inlineTokenRegex.findAll(input)) {
        if (match.range.first > cursor) {
            append(input.substring(cursor, match.range.first))
        }
        val token = match.value
        when {
            token.startsWith("`") && token.endsWith("`") && token.length >= 2 -> {
                pushStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 13.sp,
                        background = accentColor.copy(alpha = 0.14f),
                        color = textColor,
                    )
                )
                append(" ${token.substring(1, token.length - 1)} ")
                pop()
            }

            // Never turn Markdown images ![alt](url) into external Chrome links
            token.startsWith("![") && match.groupValues.getOrNull(2)?.isNotBlank() == true -> {
                val closeBracket = token.indexOf("](")
                val alt = if (closeBracket > 2) token.substring(2, closeBracket).trim() else ""
                if (alt.isNotEmpty() && !placeholderHostRegex.containsMatchIn(alt)) {
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic, color = textColor.copy(alpha = 0.72f)))
                    append(alt)
                    pop()
                }
            }

            token.startsWith("[") && match.groupValues.getOrNull(3)?.isNotBlank() == true -> {
                val closeBracket = token.indexOf("](")
                val label = if (closeBracket > 1) token.substring(1, closeBracket) else token
                val url = match.groupValues[3]
                if (placeholderHostRegex.containsMatchIn(url)) {
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic, color = textColor.copy(alpha = 0.72f)))
                    append(label)
                    pop()
                } else {
                    pushStringAnnotation(tag = URL_TAG, annotation = url)
                    pushStyle(
                        SpanStyle(
                            color = accentColor,
                            textDecoration = TextDecoration.Underline,
                            fontWeight = FontWeight.Medium,
                        )
                    )
                    append(label)
                    pop()
                    pop()
                }
            }

            (token.startsWith("***") && token.endsWith("***") && token.length > 6) ||
                (token.startsWith("___") && token.endsWith("___") && token.length > 6) -> {
                pushStyle(SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic, color = textColor))
                append(parseInlineMarkdown(token.substring(3, token.length - 3), textColor, accentColor))
                pop()
            }

            (token.startsWith("**") && token.endsWith("**") && token.length > 4) ||
                (token.startsWith("__") && token.endsWith("__") && token.length > 4) -> {
                pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = textColor))
                append(parseInlineMarkdown(token.substring(2, token.length - 2), textColor, accentColor))
                pop()
            }

            token.startsWith("~~") && token.endsWith("~~") && token.length > 4 -> {
                pushStyle(SpanStyle(textDecoration = TextDecoration.LineThrough, color = textColor.copy(alpha = 0.72f)))
                append(parseInlineMarkdown(token.substring(2, token.length - 2), textColor, accentColor))
                pop()
            }

            (token.startsWith("*") && token.endsWith("*") && token.length > 2) ||
                (token.startsWith("_") && token.endsWith("_") && token.length > 2) -> {
                pushStyle(SpanStyle(fontStyle = FontStyle.Italic, color = textColor))
                append(parseInlineMarkdown(token.substring(1, token.length - 1), textColor, accentColor))
                pop()
            }

            else -> append(token)
        }
        cursor = match.range.last + 1
    }
    if (cursor < input.length) {
        append(input.substring(cursor))
    }
}

private val codeKeywords = setOf(
    "fun", "val", "var", "class", "object", "interface", "data", "sealed", "enum", "override",
    "private", "public", "internal", "protected", "suspend", "inline", "reified", "return",
    "if", "else", "when", "for", "while", "do", "break", "continue", "try", "catch", "finally",
    "throw", "import", "package", "as", "is", "in", "null", "true", "false", "this", "super",
    "def", "lambda", "from", "with", "yield", "async", "await", "pass", "None", "True", "False",
    "function", "const", "let", "export", "default", "new", "typeof", "undefined", "void",
    "int", "long", "float", "double", "boolean", "string", "char", "SELECT", "FROM", "WHERE",
    "INSERT", "UPDATE", "DELETE", "JOIN", "CREATE", "TABLE", "AND", "OR", "NOT", "LIMIT",
)

private val codeTokenRegex = Regex(
    """(//[^\n]*|/\*[\s\S]*?\*/|#[^\n]*|"(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*'|@[A-Za-z_][A-Za-z0-9_]*|\b\d+(?:\.\d+)?[fFLl]?\b|\b[A-Za-z_][A-Za-z0-9_]*\b)"""
)

internal fun highlightCode(code: String, language: String): AnnotatedString = buildAnnotatedString {
    val baseColor = Color(0xFFE9EDEF)
    val commentColor = Color(0xFF7D939E)
    val stringColor = Color(0xFFA5D6A7)
    val keywordColor = Color(0xFF40C4FF)
    val numberColor = Color(0xFFFFCA28)
    val annotationColor = Color(0xFF69F0AE)
    val typeColor = Color(0xFF80CBC4)
    val hashCommentsAllowed = language.lowercase() in setOf("py", "python", "sh", "bash", "yaml", "yml", "rb", "ruby", "r", "toml")

    var cursor = 0
    for (match in codeTokenRegex.findAll(code)) {
        if (match.range.first > cursor) {
            pushStyle(SpanStyle(color = baseColor))
            append(code.substring(cursor, match.range.first))
            pop()
        }
        val tok = match.value
        val color = when {
            tok.startsWith("//") || tok.startsWith("/*") -> commentColor
            tok.startsWith("#") -> if (hashCommentsAllowed) commentColor else annotationColor
            tok.startsWith("\"") || tok.startsWith("'") -> stringColor
            tok.startsWith("@") -> annotationColor
            tok[0].isDigit() -> numberColor
            tok in codeKeywords -> keywordColor
            tok[0].isUpperCase() && tok.length > 1 && tok.any { it.isLowerCase() } -> typeColor
            else -> baseColor
        }
        pushStyle(SpanStyle(color = color))
        append(tok)
        pop()
        cursor = match.range.last + 1
    }
    if (cursor < code.length) {
        pushStyle(SpanStyle(color = baseColor))
        append(code.substring(cursor))
        pop()
    }
}
