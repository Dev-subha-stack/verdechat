package com.example.data

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class OnlineSongTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val previewUrl: String,
    val artworkUrl: String?,
    val durationSec: Long,
) {
    fun toAudioTrackInfo(): MediaHelper.AudioTrackInfo = MediaHelper.AudioTrackInfo(
        dataUrl = previewUrl,
        title = title.take(100),
        artist = artist.take(80),
        durationSec = durationSec.coerceIn(1L, 600L),
    )
}

data class OnlineGifItem(
    val id: String,
    val title: String,
    val previewUrl: String,
    val fullUrl: String,
)

object OnlineMediaClient {
    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 10_000

    fun isKlipyConfigured(): Boolean {
        val key = klipyApiKey()
        return key.isNotBlank() &&
            !key.startsWith("YOUR_", ignoreCase = true) &&
            !key.startsWith("MY_", ignoreCase = true)
    }

    private fun klipyApiKey(): String = try {
        BuildConfig.KLIPY_API_KEY.trim()
    } catch (_: Exception) {
        ""
    }

    /**
     * Searches Apple's public, keyless iTunes Search API for songs with real 30-second previews.
     */
    suspend fun searchSongs(query: String, limit: Int = 25): Result<List<OnlineSongTrack>> =
        withContext(Dispatchers.IO) {
            val cleanQuery = query.trim().ifBlank { "top hits" }
            try {
                val encoded = URLEncoder.encode(cleanQuery, "UTF-8")
                val url = "https://itunes.apple.com/search?term=$encoded&media=music&entity=song&limit=$limit"
                val body = httpGet(url)
                val root = JSONObject(body)
                val arr = root.optJSONArray("results") ?: return@withContext Result.success(emptyList())
                val items = buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val preview = obj.optString("previewUrl").trim()
                        val title = obj.optString("trackName").trim()
                        val artist = obj.optString("artistName").trim()
                        if (preview.isBlank() || !preview.startsWith("https://") || title.isBlank()) continue
                        val trackId = obj.optLong("trackId", i.toLong()).toString()
                        val artwork = obj.optString("artworkUrl100").trim().takeIf { it.startsWith("https://") }
                        val durationMs = obj.optLong("trackTimeMillis", 30_000L)
                        // iTunes previews are 30s clips even when full track duration is longer
                        val previewDur = (durationMs / 1000L).coerceIn(15L, 30L)
                        add(
                            OnlineSongTrack(
                                id = trackId,
                                title = title,
                                artist = artist.ifBlank { "Unknown artist" },
                                album = obj.optString("collectionName").trim(),
                                previewUrl = preview,
                                artworkUrl = artwork,
                                durationSec = previewDur,
                            )
                        )
                    }
                }
                Result.success(items)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Fetches trending GIFs from KLIPY using BuildConfig.KLIPY_API_KEY.
     */
    suspend fun fetchTrendingGifs(limit: Int = 24): Result<List<OnlineGifItem>> =
        withContext(Dispatchers.IO) {
            if (!isKlipyConfigured()) {
                return@withContext Result.failure(IllegalStateException("KLIPY_API_KEY is not configured."))
            }
            try {
                val key = encodePathSegment(klipyApiKey())
                val url = "https://api.klipy.com/api/v1/$key/gifs/trending?page=1&per_page=$limit&content_filter=medium"
                Result.success(parseKlipyResponse(httpGet(url)))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Searches GIFs from KLIPY using BuildConfig.KLIPY_API_KEY.
     */
    suspend fun searchGifs(query: String, limit: Int = 24): Result<List<OnlineGifItem>> =
        withContext(Dispatchers.IO) {
            val clean = query.trim()
            if (clean.isEmpty()) return@withContext fetchTrendingGifs(limit)
            if (!isKlipyConfigured()) {
                return@withContext Result.failure(IllegalStateException("KLIPY_API_KEY is not configured."))
            }
            try {
                val key = encodePathSegment(klipyApiKey())
                val q = URLEncoder.encode(clean, "UTF-8")
                val url = "https://api.klipy.com/api/v1/$key/gifs/search?page=1&per_page=$limit&q=$q&content_filter=medium"
                Result.success(parseKlipyResponse(httpGet(url)))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun parseKlipyResponse(body: String): List<OnlineGifItem> {
        val root = JSONObject(body)
        val dataObj = root.optJSONObject("data")
        val items = dataObj?.optJSONArray("data")
            ?: root.optJSONArray("data")
            ?: return emptyList()
        return buildList {
            for (i in 0 until items.length()) {
                val obj = items.optJSONObject(i) ?: continue
                val rawId = obj.optString("id").trim()
                    .ifBlank { obj.optLong("id", -1L).takeIf { it >= 0L }?.toString().orEmpty() }
                    .ifBlank { obj.optString("slug").trim() }
                if (rawId.isBlank()) continue
                val fileObj = obj.optJSONObject("file") ?: continue
                val smUrl = fileObj.optJSONObject("sm")?.optJSONObject("gif")?.optString("url")
                    ?.trim()?.takeIf { it.startsWith("https://") }
                val xsUrl = fileObj.optJSONObject("xs")?.optJSONObject("gif")?.optString("url")
                    ?.trim()?.takeIf { it.startsWith("https://") }
                val mdUrl = fileObj.optJSONObject("md")?.optJSONObject("gif")?.optString("url")
                    ?.trim()?.takeIf { it.startsWith("https://") }
                val hdUrl = fileObj.optJSONObject("hd")?.optJSONObject("gif")?.optString("url")
                    ?.trim()?.takeIf { it.startsWith("https://") }

                val preview = smUrl ?: xsUrl ?: mdUrl ?: hdUrl ?: continue
                val full = mdUrl ?: hdUrl ?: smUrl ?: preview
                val title = obj.optString("title").trim()
                    .ifBlank { obj.optString("slug").replace('-', ' ').trim() }
                    .ifBlank { "GIF" }
                add(
                    OnlineGifItem(
                        id = rawId,
                        title = title,
                        previewUrl = preview,
                        fullUrl = full,
                    )
                )
            }
        }
    }

    private fun encodePathSegment(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")

    private fun httpGet(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            setRequestProperty("Accept", "application/json")
        }
        return try {
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            text
        } finally {
            conn.disconnect()
        }
    }
}
