package com.example.ui.components

import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.ConsoleMessage
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.theme.LocalVerdeColors
import kotlinx.coroutines.delay
import java.io.ByteArrayInputStream

private val PREVIEWABLE_LANGUAGES = setOf(
    "html", "htm", "xhtml", "svg", "xml", "css", "js", "javascript", "mjs",
)

private const val SANDBOX_CSP_META =
    """<meta http-equiv="Content-Security-Policy" content="default-src 'none'; script-src 'unsafe-inline' data:; style-src 'unsafe-inline' data:; img-src data: blob:; font-src data:; media-src data: blob:; connect-src 'none'; frame-src 'none'; object-src 'none'; base-uri 'none'; form-action 'none';">"""

/**
 * Returns true when a fenced code block can be rendered directly in the sandboxed
 * in-app WebView preview (HTML, SVG, CSS, JS, or auto-detected HTML/SVG markup).
 */
fun isPreviewableCode(language: String, code: String): Boolean {
    val trimmed = code.trim()
    if (trimmed.isEmpty()) return false
    val lang = language.trim().lowercase().substringBefore(' ')
    if (lang in PREVIEWABLE_LANGUAGES) return true
    val lower = trimmed.lowercase()
    return lower.contains("<!doctype html") ||
        lower.contains("<html") ||
        lower.contains("<svg") ||
        lower.contains("<body") ||
        lower.contains("<canvas") ||
        (lower.contains("<div") && (lower.contains("<style") || lower.contains("<script")))
}

/**
 * Wraps raw HTML/SVG/CSS/JS snippets into a self-contained HTML document with a
 * strict Content-Security-Policy meta tag so external network calls are blocked.
 */
fun wrapCodeForPreview(
    language: String,
    code: String,
    desktopViewport: Boolean = false,
): String {
    val lang = language.trim().lowercase().substringBefore(' ')
    val trimmed = code.trim()
    val lower = trimmed.lowercase()
    val viewportMeta = if (desktopViewport) {
        """<meta name="viewport" content="width=1024, initial-scale=0.38">"""
    } else {
        """<meta name="viewport" content="width=device-width, initial-scale=1.0">"""
    }
    val headInject = "$SANDBOX_CSP_META\n$viewportMeta"

    // Full HTML document: inject CSP & viewport right after <head> (or prepend)
    if (lower.contains("<!doctype html") || lower.contains("<html")) {
        val headMatch = Regex("(?i)<head[^>]*>").find(trimmed)
        val htmlMatch = Regex("(?i)<html[^>]*>").find(trimmed)
        return when {
            headMatch != null ->
                trimmed.replaceRange(headMatch.range, "${headMatch.value}\n$headInject\n")
            htmlMatch != null ->
                trimmed.replaceRange(htmlMatch.range, "${htmlMatch.value}\n<head>$headInject</head>\n")
            else ->
                "<!DOCTYPE html><html><head>$headInject</head><body>$trimmed</body></html>"
        }
    }

    // Bare SVG
    if (lang == "svg" || (lang.isEmpty() && lower.startsWith("<svg")) || (lang == "xml" && lower.contains("<svg"))) {
        return """
            <!DOCTYPE html>
            <html>
            <head>
            $headInject
            <style>
              * { box-sizing: border-box; }
              body {
                margin: 0;
                min-height: 100vh;
                display: flex;
                align-items: center;
                justify-content: center;
                background: #0f1417;
                padding: 16px;
              }
              svg { max-width: 100%; max-height: 88vh; height: auto; }
            </style>
            </head>
            <body>
            $trimmed
            </body>
            </html>
        """.trimIndent()
    }

    // Bare CSS snippet: provide sample elements so styling is immediately visible
    if (lang == "css") {
        val safeCss = trimmed.replace(Regex("(?i)</style"), "<\\/style")
        return """
            <!DOCTYPE html>
            <html>
            <head>
            $headInject
            <style>$safeCss</style>
            </head>
            <body>
              <div class="container card box">
                <h1>Heading Preview</h1>
                <p>Sample paragraph showing your CSS styles in real time.</p>
                <button class="btn button primary">Primary Button</button>
              </div>
            </body>
            </html>
        """.trimIndent()
    }

    // Bare JavaScript snippet: provide a console output panel + root container
    if (lang == "js" || lang == "javascript" || lang == "mjs") {
        val safeJs = trimmed.replace(Regex("(?i)</script"), "<\\/script")
        return """
            <!DOCTYPE html>
            <html>
            <head>
            $headInject
            <style>
              body {
                font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
                margin: 0; padding: 16px;
                background: #0f1417; color: #e9edef;
              }
              #app { margin-bottom: 12px; }
              #console {
                background: #182229; border: 1px solid #2a3942; border-radius: 10px;
                padding: 12px; font-family: ui-monospace, Menlo, monospace; font-size: 13px;
                white-space: pre-wrap; line-height: 1.5;
              }
              .log-label { color: #69f0ae; font-weight: 600; font-size: 11px; margin-bottom: 6px; text-transform: uppercase; letter-spacing: 0.6px; }
              .err { color: #ff8a80; }
            </style>
            </head>
            <body>
              <div id="app"></div>
              <div id="console"><div class="log-label">Output</div><div id="logs"></div></div>
              <script>
                (function() {
                  const logs = document.getElementById('logs');
                  const write = (args, cls) => {
                    const line = document.createElement('div');
                    if (cls) line.className = cls;
                    line.textContent = Array.from(args).map(a => {
                      if (typeof a === 'object') {
                        try { return JSON.stringify(a, null, 2); } catch (_) { return String(a); }
                      }
                      return String(a);
                    }).join(' ');
                    logs.appendChild(line);
                  };
                  const origLog = console.log.bind(console);
                  const origErr = console.error.bind(console);
                  console.log = function() { write(arguments); origLog.apply(console, arguments); };
                  console.error = function() { write(arguments, 'err'); origErr.apply(console, arguments); };
                  window.addEventListener('error', (e) => write([e.message], 'err'));
                })();
              </script>
              <script>
            $safeJs
              </script>
            </body>
            </html>
        """.trimIndent()
    }

    // HTML snippet / partial XML
    return """
        <!DOCTYPE html>
        <html>
        <head>
        $headInject
        <style>
          * { box-sizing: border-box; }
          body {
            font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
            margin: 0;
            padding: 16px;
            background: #ffffff;
            color: #111b21;
          }
        </style>
        </head>
        <body>
        $trimmed
        </body>
        </html>
    """.trimIndent()
}

private enum class PreviewTab { PREVIEW, CODE }

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun VerdeCodePreviewDialog(
    language: String,
    code: String,
    onDismiss: () -> Unit,
    onNotice: (String) -> Unit = {},
) {
    val verde = LocalVerdeColors.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current

    var activeTab by remember { mutableStateOf(PreviewTab.PREVIEW) }
    var desktopMode by remember { mutableStateOf(false) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var copied by remember { mutableStateOf(false) }
    var showConsole by remember { mutableStateOf(false) }
    val consoleLogs = remember { mutableStateListOf<Pair<Boolean, String>>() }

    val displayLang = remember(language) {
        language.trim().ifBlank { "html" }.uppercase()
    }
    val wrappedHtml = remember(language, code, desktopMode, reloadNonce) {
        wrapCodeForPreview(language = language, code = code, desktopViewport = desktopMode)
    }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800L)
            copied = false
        }
    }

    val webView = remember(context) {
        WebView(context).apply {
            settings.apply {
                javaScriptEnabled = true
                // Strict offline sandbox locks for untrusted generated HTML/JS
                allowFileAccess = false
                allowContentAccess = false
                @Suppress("DEPRECATION")
                allowFileAccessFromFileURLs = false
                @Suppress("DEPRECATION")
                allowUniversalAccessFromFileURLs = false
                @Suppress("DEPRECATION")
                databaseEnabled = false
                domStorageEnabled = false
                setGeolocationEnabled(false)
                javaScriptCanOpenWindowsAutomatically = false
                setSupportMultipleWindows(false)
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                blockNetworkLoads = true
                cacheMode = WebSettings.LOAD_NO_CACHE
                builtInZoomControls = true
                displayZoomControls = false
                useWideViewPort = false
                loadWithOverviewMode = false
            }
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): Boolean {
                    val scheme = request?.url?.scheme?.lowercase().orEmpty()
                    // Never allow generated code to navigate away or launch external intents
                    return scheme != "about" && scheme != "data"
                }

                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): WebResourceResponse? {
                    val uri: Uri? = request?.url
                    val scheme = uri?.scheme?.lowercase().orEmpty()
                    if (scheme == "about" || scheme == "data" || scheme.isEmpty()) {
                        return null
                    }
                    return WebResourceResponse(
                        "text/plain",
                        "UTF-8",
                        403,
                        "Blocked by offline sandbox",
                        emptyMap(),
                        ByteArrayInputStream(ByteArray(0)),
                    )
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                    if (consoleMessage != null) {
                        val isError = consoleMessage.messageLevel() == ConsoleMessage.MessageLevel.ERROR
                        val msg = consoleMessage.message().orEmpty().take(300)
                        if (msg.isNotBlank() && consoleLogs.size < 40) {
                            consoleLogs.add(isError to msg)
                            if (isError) showConsole = true
                        }
                    }
                    return true
                }

                override fun onJsAlert(
                    view: WebView?,
                    url: String?,
                    message: String?,
                    result: JsResult?,
                ): Boolean {
                    if (!message.isNullOrBlank() && consoleLogs.size < 40) {
                        consoleLogs.add(false to "alert: ${message.take(240)}")
                        showConsole = true
                    }
                    result?.confirm()
                    return true
                }

                override fun onJsConfirm(
                    view: WebView?,
                    url: String?,
                    message: String?,
                    result: JsResult?,
                ): Boolean {
                    if (!message.isNullOrBlank() && consoleLogs.size < 40) {
                        consoleLogs.add(false to "confirm: ${message.take(240)}")
                        showConsole = true
                    }
                    result?.cancel()
                    return true
                }

                override fun onJsPrompt(
                    view: WebView?,
                    url: String?,
                    message: String?,
                    defaultValue: String?,
                    result: JsPromptResult?,
                ): Boolean {
                    if (!message.isNullOrBlank() && consoleLogs.size < 40) {
                        consoleLogs.add(false to "prompt: ${message.take(240)}")
                        showConsole = true
                    }
                    result?.cancel()
                    return true
                }
            }
        }
    }

    LaunchedEffect(wrappedHtml, desktopMode, webView) {
        consoleLogs.clear()
        webView.settings.useWideViewPort = desktopMode
        webView.settings.loadWithOverviewMode = desktopMode
        webView.loadDataWithBaseURL("about:blank", wrappedHtml, "text/html", "UTF-8", null)
    }

    DisposableEffect(webView) {
        onDispose {
            runCatching {
                webView.stopLoading()
                webView.loadUrl("about:blank")
                webView.clearHistory()
                webView.removeAllViews()
                webView.destroy()
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.navigationBars))
                .testTag("verde_code_preview_dialog"),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(verde.topBarContainer)
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("code_preview_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close code preview",
                            tint = verde.topBarContent,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "Code Preview",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = verde.topBarContent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Surface(
                                color = verde.accent.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(6.dp),
                            ) {
                                Text(
                                    text = displayLang,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = verde.accent,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = verde.textSecondary,
                                modifier = Modifier.size(11.dp),
                            )
                            Text(
                                text = "Offline sandbox • External links blocked",
                                style = MaterialTheme.typography.labelSmall,
                                color = verde.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (activeTab == PreviewTab.PREVIEW) {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                desktopMode = !desktopMode
                            },
                            modifier = Modifier.testTag("code_preview_viewport_toggle"),
                        ) {
                            Icon(
                                imageVector = if (desktopMode) Icons.Filled.PhoneAndroid else Icons.Filled.DesktopWindows,
                                contentDescription = if (desktopMode) "Switch to mobile width" else "Switch to desktop width",
                                tint = if (desktopMode) verde.accent else verde.topBarContent,
                            )
                        }
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                reloadNonce++
                            },
                            modifier = Modifier.testTag("code_preview_reload_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Reload preview",
                                tint = verde.topBarContent,
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            clipboard.setText(AnnotatedString(code))
                            copied = true
                            onNotice("Code copied")
                        },
                        modifier = Modifier.testTag("code_preview_copy_button"),
                    ) {
                        Icon(
                            imageVector = if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                            contentDescription = if (copied) "Copied" else "Copy code",
                            tint = if (copied) verde.brandGreen else verde.topBarContent,
                        )
                    }
                }

                // Segmented Preview / Code tabs
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(verde.topBarContainer)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                ) {
                    PreviewModePill(
                        label = "Preview",
                        icon = Icons.Filled.Visibility,
                        selected = activeTab == PreviewTab.PREVIEW,
                        onClick = { activeTab = PreviewTab.PREVIEW },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("code_preview_tab_preview"),
                    )
                    PreviewModePill(
                        label = "Code",
                        icon = Icons.Filled.Code,
                        selected = activeTab == PreviewTab.CODE,
                        onClick = { activeTab = PreviewTab.CODE },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("code_preview_tab_code"),
                    )
                }
                HorizontalDivider(color = verde.divider, thickness = 0.5.dp)

                // Body
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    if (activeTab == PreviewTab.PREVIEW) {
                        AndroidView(
                            factory = { webView },
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("code_preview_webview"),
                        )
                    } else {
                        val highlighted = remember(code, language) { highlightCode(code, language) }
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(if (verde.isDark) Color(0xFF0B1014) else Color(0xFF1A252C))
                                .verticalScroll(rememberScrollState())
                                .horizontalScroll(rememberScrollState())
                                .padding(14.dp),
                        ) {
                            SelectionContainer {
                                Text(
                                    text = highlighted,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp,
                                    lineHeight = 19.5.sp,
                                )
                            }
                        }
                    }
                }

                // Collapsible Console strip when JS logs or errors appear
                val errorCount = consoleLogs.count { it.first }
                AnimatedVisibility(visible = activeTab == PreviewTab.PREVIEW && consoleLogs.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (verde.isDark) Color(0xFF11171B) else Color(0xFF1E2930)),
                    ) {
                        HorizontalDivider(color = Color.White.copy(alpha = 0.1f), thickness = 0.5.dp)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showConsole = !showConsole }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("code_preview_console_toggle"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = null,
                                tint = if (errorCount > 0) Color(0xFFFF8A80) else Color(0xFF69F0AE),
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (errorCount > 0) "Console ($errorCount error${if (errorCount > 1) "s" else ""})" else "Console (${consoleLogs.size})",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFE9EDEF),
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = if (showConsole) "Hide" else "Show",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF69F0AE),
                            )
                        }
                        if (showConsole) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 120.dp)
                                    .verticalScroll(rememberScrollState())
                                    .padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
                            ) {
                                consoleLogs.forEach { (isErr, msg) ->
                                    Text(
                                        text = msg,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.5.sp,
                                        lineHeight = 16.sp,
                                        color = if (isErr) Color(0xFFFF8A80) else Color(0xFFCFD8DC),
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
private fun PreviewModePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val verde = LocalVerdeColors.current
    Surface(
        color = if (selected) verde.brandGreen.copy(alpha = if (verde.isDark) 0.24f else 0.16f)
        else verde.composerBackground,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = if (selected) 1.dp else 0.5.dp,
            color = if (selected) verde.brandGreen else verde.divider,
        ),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) verde.brandGreen else verde.textSecondary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) verde.brandGreen else verde.textPrimary,
            )
        }
    }
}
