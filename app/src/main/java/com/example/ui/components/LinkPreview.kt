package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalVerdeColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URI
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

data class LinkPreviewData(
    val url: String,
    val domain: String,
    val title: String,
    val description: String = "",
    val imageUrl: String? = null,
)

private val URL_REGEX = Regex(
    """https?://[^\s<>"{}|\\^`\[\]]+""",
    RegexOption.IGNORE_CASE,
)

fun extractAllUrls(text: String): List<String> =
    URL_REGEX.findAll(text)
        .map { it.value.trimEnd('.', ',', ')', ';', '!', '?') }
        .filter { it.startsWith("https://") || it.startsWith("http://") }
        .distinct()
        .toList()

fun extractFirstUrl(text: String): String? = extractAllUrls(text).firstOrNull()

fun extractDomain(url: String): String = runCatching {
    URI(url).host?.removePrefix("www.").orEmpty()
}.getOrDefault("").ifBlank { url.take(40) }

object LinkPreviewFetcher {
    private val metadataCache = ConcurrentHashMap<String, LinkPreviewData>()
    private val failedUrls = ConcurrentHashMap<String, Boolean>()
    private val thumbCache = ConcurrentHashMap<String, Bitmap>()

    private fun isSafePublicHttpUrl(rawUrl: String): Boolean = runCatching {
        val uri = URI(rawUrl)
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme != "http" && scheme != "https") return false
        val host = uri.host?.lowercase() ?: return false
        if (host == "localhost" || host.endsWith(".local")) return false
        val addr = InetAddress.getByName(host)
        !(addr.isLoopbackAddress || addr.isSiteLocalAddress || addr.isLinkLocalAddress || addr.isAnyLocalAddress)
    }.getOrDefault(false)

    suspend fun fetchMetadata(url: String): LinkPreviewData? {
        metadataCache[url]?.let { return it }
        if (failedUrls.containsKey(url)) return null
        return withContext(Dispatchers.IO) {
            try {
                if (!isSafePublicHttpUrl(url)) {
                    failedUrls[url] = true
                    return@withContext null
                }
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 5_000
                    readTimeout = 6_000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "Mozilla/5.0 (compatible; VerdeChat/1.0)")
                    setRequestProperty("Accept", "text/html,application/xhtml+xml")
                }
                val html = try {
                    if (conn.responseCode !in 200..299) {
                        failedUrls[url] = true
                        return@withContext null
                    }
                    val contentType = conn.contentType.orEmpty().lowercase()
                    if (!contentType.contains("text/html") && !contentType.contains("xhtml")) {
                        failedUrls[url] = true
                        return@withContext null
                    }
                    conn.inputStream.bufferedReader().use { reader ->
                        val buf = CharArray(64_000)
                        val read = reader.read(buf)
                        if (read > 0) String(buf, 0, read) else ""
                    }
                } finally {
                    conn.disconnect()
                }
                val domain = extractDomain(url)
                val ogTitle = extractMetaContent(html, "og:title")
                    ?: extractMetaContent(html, "twitter:title")
                    ?: extractHtmlTitle(html)
                    ?: domain
                val ogDesc = extractMetaContent(html, "og:description")
                    ?: extractMetaContent(html, "description")
                    ?: ""
                val rawImg = extractMetaContent(html, "og:image")
                    ?: extractMetaContent(html, "twitter:image")
                val resolvedImg = rawImg?.let { img ->
                    runCatching { URI(url).resolve(img).toString() }.getOrNull()
                }?.takeIf { it.startsWith("https://") || it.startsWith("http://") }

                val preview = LinkPreviewData(
                    url = url,
                    domain = domain,
                    title = decodeBasicHtmlEntities(ogTitle).trim().take(120),
                    description = decodeBasicHtmlEntities(ogDesc).trim().take(200),
                    imageUrl = resolvedImg,
                )
                metadataCache[url] = preview
                preview
            } catch (_: Exception) {
                failedUrls[url] = true
                null
            }
        }
    }

    suspend fun fetchThumbnail(imageUrl: String): Bitmap? {
        thumbCache[imageUrl]?.let { return it }
        return withContext(Dispatchers.IO) {
            try {
                if (!isSafePublicHttpUrl(imageUrl)) return@withContext null
                val conn = (URL(imageUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5_000
                    readTimeout = 6_000
                    instanceFollowRedirects = true
                }
                val bytes = try {
                    if (conn.responseCode !in 200..299) return@withContext null
                    conn.inputStream.use { input ->
                        val out = java.io.ByteArrayOutputStream()
                        val buf = ByteArray(8192)
                        var total = 0
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            total += n
                            if (total > 2_000_000) return@withContext null
                            out.write(buf, 0, n)
                        }
                        out.toByteArray()
                    }
                } finally {
                    conn.disconnect()
                }
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return@withContext null
                thumbCache[imageUrl] = bmp
                bmp
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun extractMetaContent(html: String, key: String): String? {
        val escaped = Regex.escape(key)
        val p1 = Regex(
            """<meta[^>]+(?:property|name)\s*=\s*["']$escaped["'][^>]+content\s*=\s*["']([^"']+)["']""",
            RegexOption.IGNORE_CASE,
        )
        p1.find(html)?.groupValues?.getOrNull(1)?.let { if (it.isNotBlank()) return it }
        val p2 = Regex(
            """<meta[^>]+content\s*=\s*["']([^"']+)["'][^>]+(?:property|name)\s*=\s*["']$escaped["']""",
            RegexOption.IGNORE_CASE,
        )
        return p2.find(html)?.groupValues?.getOrNull(1)?.takeIf { it.isNotBlank() }
    }

    private fun extractHtmlTitle(html: String): String? =
        Regex("""<title[^>]*>([^<]+)</title>""", RegexOption.IGNORE_CASE)
            .find(html)
            ?.groupValues
            ?.getOrNull(1)
            ?.trim()
            ?.takeIf { it.isNotBlank() }

    private fun decodeBasicHtmlEntities(value: String): String = value
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&#x27;", "'")
        .replace("&nbsp;", " ")
}

/**
 * Compact WhatsApp-style link preview card embedded inside a chat message bubble.
 */
@Composable
fun LinkPreviewCard(
    url: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val verde = LocalVerdeColors.current
    val haptic = LocalHapticFeedback.current
    val uriHandler = LocalUriHandler.current
    var preview by remember(url) {
        mutableStateOf<LinkPreviewData?>(null)
    }
    var thumb by remember(url) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(url) {
        val meta = LinkPreviewFetcher.fetchMetadata(url)
        preview = meta
        val img = meta?.imageUrl
        if (!img.isNullOrBlank()) {
            thumb = LinkPreviewFetcher.fetchThumbnail(img)
        }
    }

    val data = preview
    AnimatedVisibility(
        visible = data != null,
        enter = fadeIn(),
    ) {
        if (data != null) {
            Surface(
                color = if (verde.isDark) Color.Black.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.055f),
                shape = RoundedCornerShape(10.dp),
                modifier = modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        runCatching { uriHandler.openUri(data.url) }
                    }
                    .testTag("link_preview_card"),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(if (thumb != null) 78.dp else 64.dp)
                            .background(accent),
                    )
                    if (thumb != null) {
                        Image(
                            bitmap = thumb!!.asImageBitmap(),
                            contentDescription = data.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(78.dp)
                                .background(verde.chipUnselectedBg),
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = data.title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = verde.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (data.description.isNotBlank()) {
                            Text(
                                text = data.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = verde.textSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Link,
                                contentDescription = null,
                                tint = verde.linkBlue,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = data.domain,
                                style = MaterialTheme.typography.labelSmall,
                                color = verde.linkBlue,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
