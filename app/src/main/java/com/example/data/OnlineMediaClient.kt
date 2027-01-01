package com.example.data

import android.content.Context
import android.telephony.TelephonyManager
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

enum class SongSource(val label: String, val badge: String) {
    ALL("All", "All"),
    ITUNES("iTunes", "iTunes"),
    DEEZER("Deezer", "Deezer"),
    AUDIUS("Audius", "Audius"),
}

data class CountryRegion(
    val code: String,
    val name: String,
    val flag: String,
    val fallbackTrendingQuery: String,
    val moodChips: List<String>,
)

data class OnlineSongTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val previewUrl: String,
    val artworkUrl: String?,
    val durationSec: Long,
    val source: SongSource = SongSource.ITUNES,
    val isFullTrack: Boolean = false,
    val playbackRef: String = previewUrl,
) {
    fun toAudioTrackInfo(): MediaHelper.AudioTrackInfo = MediaHelper.AudioTrackInfo(
        dataUrl = playbackRef.ifBlank { previewUrl },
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

    val SUPPORTED_COUNTRIES: List<CountryRegion> = listOf(
        CountryRegion(
            code = "IN",
            name = "India",
            flag = "\uD83C\uDDEE\uD83C\uDDF3",
            fallbackTrendingQuery = "bollywood hits",
            moodChips = listOf("Trending", "Bollywood", "Punjabi", "Romantic", "Pop", "Lo-Fi", "Indie"),
        ),
        CountryRegion(
            code = "US",
            name = "United States",
            flag = "\uD83C\uDDFA\uD83C\uDDF8",
            fallbackTrendingQuery = "billboard top hits",
            moodChips = listOf("Trending", "Pop", "Hip-Hop", "R&B", "Country", "Indie", "Lo-Fi"),
        ),
        CountryRegion(
            code = "GB",
            name = "United Kingdom",
            flag = "\uD83C\uDDEC\uD83C\uDDE7",
            fallbackTrendingQuery = "uk top hits",
            moodChips = listOf("Trending", "UK Pop", "Hip-Hop", "Indie", "Electronic", "Chill", "R&B"),
        ),
        CountryRegion(
            code = "CA",
            name = "Canada",
            flag = "\uD83C\uDDE8\uD83C\uDDE6",
            fallbackTrendingQuery = "canada top hits",
            moodChips = listOf("Trending", "Pop", "Hip-Hop", "R&B", "Indie", "Chill", "Lo-Fi"),
        ),
        CountryRegion(
            code = "AU",
            name = "Australia",
            flag = "\uD83C\uDDE6\uD83C\uDDFA",
            fallbackTrendingQuery = "australia top hits",
            moodChips = listOf("Trending", "Pop", "Indie", "Electronic", "Hip-Hop", "Rock", "Chill"),
        ),
        CountryRegion(
            code = "BD",
            name = "Bangladesh",
            flag = "\uD83C\uDDE7\uD83C\uDDE9",
            fallbackTrendingQuery = "bangla hits",
            moodChips = listOf("Trending", "Bangla", "Bollywood", "Acoustic", "Pop", "Romantic", "Lo-Fi"),
        ),
        CountryRegion(
            code = "PK",
            name = "Pakistan",
            flag = "\uD83C\uDDF5\uD83C\uDDF0",
            fallbackTrendingQuery = "pakistan top hits",
            moodChips = listOf("Trending", "Coke Studio", "Urdu Pop", "Punjabi", "Qawwali", "Lo-Fi", "Indie"),
        ),
        CountryRegion(
            code = "JP",
            name = "Japan",
            flag = "\uD83C\uDDEF\uD83C\uDDF5",
            fallbackTrendingQuery = "j-pop hits",
            moodChips = listOf("Trending", "J-Pop", "Anime", "City Pop", "Rock", "Lo-Fi", "Chill"),
        ),
        CountryRegion(
            code = "KR",
            name = "South Korea",
            flag = "\uD83C\uDDF0\uD83C\uDDF7",
            fallbackTrendingQuery = "k-pop hits",
            moodChips = listOf("Trending", "K-Pop", "K-R&B", "OST", "Hip-Hop", "Indie", "Chill"),
        ),
        CountryRegion(
            code = "BR",
            name = "Brazil",
            flag = "\uD83C\uDDE7\uD83C\uDDF7",
            fallbackTrendingQuery = "brasil top hits",
            moodChips = listOf("Trending", "Sertanejo", "Funk", "MPB", "Pop", "Pagode", "Chill"),
        ),
        CountryRegion(
            code = "MX",
            name = "Mexico",
            flag = "\uD83C\uDDF2\uD83C\uDDFD",
            fallbackTrendingQuery = "mexico top hits",
            moodChips = listOf("Trending", "Reggaeton", "Latin Pop", "Corridos", "Rock", "Chill", "Cumbia"),
        ),
        CountryRegion(
            code = "ES",
            name = "Spain",
            flag = "\uD83C\uDDEA\uD83C\uDDF8",
            fallbackTrendingQuery = "spain top hits",
            moodChips = listOf("Trending", "Reggaeton", "Latin Pop", "Flamenco Pop", "Indie", "Pop", "Chill"),
        ),
        CountryRegion(
            code = "DE",
            name = "Germany",
            flag = "\uD83C\uDDE9\uD83C\uDDEA",
            fallbackTrendingQuery = "deutschland top hits",
            moodChips = listOf("Trending", "German Pop", "Hip-Hop", "Electronic", "Pop", "Indie", "Chill"),
        ),
        CountryRegion(
            code = "FR",
            name = "France",
            flag = "\uD83C\uDDEB\uD83C\uDDF7",
            fallbackTrendingQuery = "france top hits",
            moodChips = listOf("Trending", "French Pop", "Rap FR", "Electronic", "Chanson", "Indie", "Chill"),
        ),
        CountryRegion(
            code = "ID",
            name = "Indonesia",
            flag = "\uD83C\uDDEE\uD83C\uDDE9",
            fallbackTrendingQuery = "indonesia top hits",
            moodChips = listOf("Trending", "Indo Pop", "K-Pop", "Acoustic", "Dangdut", "Lo-Fi", "Chill"),
        ),
        CountryRegion(
            code = "PH",
            name = "Philippines",
            flag = "\uD83C\uDDF5\uD83C\uDDED",
            fallbackTrendingQuery = "opm hits",
            moodChips = listOf("Trending", "OPM", "K-Pop", "Pop", "R&B", "Acoustic", "Chill"),
        ),
        CountryRegion(
            code = "AE",
            name = "UAE",
            flag = "\uD83C\uDDE6\uD83C\uDDEA",
            fallbackTrendingQuery = "arabic pop hits",
            moodChips = listOf("Trending", "Arabic Pop", "Bollywood", "Pop", "Hip-Hop", "Chill", "Lo-Fi"),
        ),
        CountryRegion(
            code = "NG",
            name = "Nigeria",
            flag = "\uD83C\uDDF3\uD83C\uDDEC",
            fallbackTrendingQuery = "afrobeats hits",
            moodChips = listOf("Trending", "Afrobeats", "Amapiano", "Hip-Hop", "R&B", "Gospel", "Chill"),
        ),
        CountryRegion(
            code = "TR",
            name = "Turkey",
            flag = "\uD83C\uDDF9\uD83C\uDDF7",
            fallbackTrendingQuery = "turkce pop hits",
            moodChips = listOf("Trending", "Turkish Pop", "Rap", "Acoustic", "Rock", "Pop", "Chill"),
        ),
    )

    private val defaultMoodChips = listOf("Trending", "Pop", "Hip-Hop", "R&B", "Indie", "Lo-Fi", "Chill")

    /**
     * Detects the user's 2-letter ISO country code using zero-permission telephony/locale signals.
     */
    fun detectUserCountryCode(context: Context): String {
        val tm = runCatching {
            context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        }.getOrNull()
        val candidates = listOf(
            tm?.networkCountryIso,
            tm?.simCountryIso,
            Locale.getDefault().country,
        )
        for (raw in candidates) {
            val clean = raw?.trim()?.uppercase(Locale.ROOT).orEmpty()
            if (clean.length == 2 && clean.all { it in 'A'..'Z' }) {
                return clean
            }
        }
        return "US"
    }

    fun normalizeCountryCode(code: String?): String {
        val clean = code?.trim()?.uppercase(Locale.ROOT).orEmpty()
        return if (clean.length == 2 && clean.all { it in 'A'..'Z' }) clean else "US"
    }

    fun regionForCode(code: String): CountryRegion {
        val normalized = normalizeCountryCode(code)
        SUPPORTED_COUNTRIES.firstOrNull { it.code == normalized }?.let { return it }
        val displayName = runCatching {
            Locale("", normalized).getDisplayCountry(Locale.ENGLISH)
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: normalized
        return CountryRegion(
            code = normalized,
            name = displayName,
            flag = countryCodeToFlagEmoji(normalized),
            fallbackTrendingQuery = "$displayName top hits",
            moodChips = defaultMoodChips,
        )
    }

    private fun countryCodeToFlagEmoji(countryCode: String): String {
        val cc = countryCode.uppercase(Locale.ROOT)
        if (cc.length != 2 || cc.any { it !in 'A'..'Z' }) return "\uD83C\uDF0D"
        val first = Character.toChars(0x1F1E6 + (cc[0] - 'A'))
        val second = Character.toChars(0x1F1E6 + (cc[1] - 'A'))
        return String(first) + String(second)
    }

    fun isKlipyConfigured(): Boolean {
        val key = klipyApiKey()
        return key.isNotBlank() &&
            !key.startsWith("YOUR_", ignoreCase = true) &&
            !key.startsWith("MY_", ignoreCase = true)
    }

    private fun klipyApiKey(): String = try {
        val field = BuildConfig::class.java.getField("KLIPY_API_KEY")
        (field.get(null) as? String).orEmpty().trim()
    } catch (_: Exception) {
        ""
    }

    /**
     * Fetches the live Top Songs chart for the given 2-letter ISO country code via Apple's
     * keyless iTunes RSS feed, with lookup hydration and localized search fallback.
     */
    suspend fun fetchTopSongsForCountry(
        countryCode: String,
        limit: Int = 25,
    ): Result<List<OnlineSongTrack>> = withContext(Dispatchers.IO) {
        val cc = normalizeCountryCode(countryCode)
        val ccLower = cc.lowercase(Locale.ROOT)
        val boundedLimit = limit.coerceIn(1, 50)
        try {
            val rssUrl = "https://itunes.apple.com/$ccLower/rss/topsongs/limit=$boundedLimit/json"
            val rssBody = httpGet(rssUrl)
            val entries = JSONObject(rssBody)
                .optJSONObject("feed")
                ?.optJSONArray("entry")
                ?: JSONArray()

            val parsedDirect = mutableListOf<OnlineSongTrack>()
            val trackIds = mutableListOf<String>()

            for (i in 0 until entries.length()) {
                val entry = entries.optJSONObject(i) ?: continue
                val id = entry.optJSONObject("id")
                    ?.optJSONObject("attributes")
                    ?.optString("im:id")
                    ?.trim()
                    .orEmpty()
                if (id.isNotBlank()) trackIds.add(id)

                val title = entry.optJSONObject("im:name")?.optString("label")?.trim().orEmpty()
                val artist = entry.optJSONObject("im:artist")?.optString("label")?.trim().orEmpty()
                val album = entry.optJSONObject("im:collection")
                    ?.optJSONObject("im:name")
                    ?.optString("label")
                    ?.trim()
                    .orEmpty()
                val images = entry.optJSONArray("im:image")
                val artwork = images?.let { arr ->
                    (arr.length() - 1 downTo 0)
                        .asSequence()
                        .mapNotNull { idx -> arr.optJSONObject(idx)?.optString("label")?.trim() }
                        .firstOrNull { it.startsWith("https://") }
                }
                val links = entry.optJSONArray("link")
                val preview = links?.let { arr ->
                    (0 until arr.length())
                        .asSequence()
                        .mapNotNull { idx -> arr.optJSONObject(idx)?.optJSONObject("attributes") }
                        .firstOrNull { attrs ->
                            attrs.optString("rel") == "enclosure" &&
                                attrs.optString("href").startsWith("https://")
                        }
                        ?.optString("href")
                        ?.trim()
                }.orEmpty()
                if (title.isNotBlank() && preview.startsWith("https://")) {
                    parsedDirect.add(
                        OnlineSongTrack(
                            id = id.ifBlank { "rss_$i" },
                            title = title,
                            artist = artist.ifBlank { "Unknown artist" },
                            album = album,
                            previewUrl = preview,
                            artworkUrl = artwork,
                            durationSec = 30L,
                        )
                    )
                }
            }

            if (parsedDirect.size >= 5) {
                return@withContext Result.success(parsedDirect.take(boundedLimit))
            }

            if (trackIds.isNotEmpty()) {
                val lookupIds = trackIds.take(boundedLimit).joinToString(",")
                val lookupUrl = "https://itunes.apple.com/lookup?id=$lookupIds&entity=song&country=$ccLower"
                val lookupTracks = parseItunesResults(httpGet(lookupUrl))
                if (lookupTracks.isNotEmpty()) {
                    val orderMap = trackIds.withIndex().associate { (idx, tid) -> tid to idx }
                    val sorted = lookupTracks.sortedBy { orderMap[it.id] ?: Int.MAX_VALUE }
                    return@withContext Result.success(sorted.take(boundedLimit))
                }
            }
        } catch (_: Exception) {
            // Fall through to localized search query below
        }

        val region = regionForCode(cc)
        searchSongs(
            query = region.fallbackTrendingQuery,
            limit = boundedLimit,
            countryCode = cc,
        )
    }

    /**
     * Searches Apple's public, keyless iTunes Search API for songs with real 30-second previews,
     * scoped to the specified 2-letter ISO country code.
     */
    suspend fun searchSongs(
        query: String,
        limit: Int = 25,
        countryCode: String = "US",
    ): Result<List<OnlineSongTrack>> = withContext(Dispatchers.IO) {
        val cc = normalizeCountryCode(countryCode)
        val ccLower = cc.lowercase(Locale.ROOT)
        val region = regionForCode(cc)
        val cleanQuery = query.trim().ifBlank { region.fallbackTrendingQuery }
        try {
            val encoded = URLEncoder.encode(cleanQuery, "UTF-8")
            val url = "https://itunes.apple.com/search?term=$encoded&country=$ccLower&media=music&entity=song&limit=${limit.coerceIn(1, 50)}"
            Result.success(parseItunesResults(httpGet(url)))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Fetches songs across one or all keyless APIs (iTunes, Deezer, Audius) in parallel.
     */
    suspend fun fetchSongsBySource(
        source: SongSource,
        query: String,
        mood: String,
        countryCode: String,
        limit: Int = 25,
    ): Result<List<OnlineSongTrack>> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        val cc = normalizeCountryCode(countryCode)
        val region = regionForCode(cc)
        val effectiveQuery = when {
            trimmed.isNotEmpty() -> trimmed
            mood != "Trending" -> mood
            else -> ""
        }

        when (source) {
            SongSource.ITUNES -> {
                if (effectiveQuery.isEmpty()) fetchTopSongsForCountry(cc, limit)
                else searchSongs(effectiveQuery, limit, cc)
            }
            SongSource.DEEZER -> {
                if (effectiveQuery.isEmpty()) fetchTopDeezerSongs(limit)
                else searchDeezerSongs(effectiveQuery, limit)
            }
            SongSource.AUDIUS -> {
                if (effectiveQuery.isEmpty()) fetchTopAudiusSongs(limit)
                else searchAudiusSongs(effectiveQuery, limit)
            }
            SongSource.ALL -> coroutineScope {
                val perSource = (limit / 2).coerceIn(10, 20)
                val itunesDef = async {
                    if (effectiveQuery.isEmpty()) fetchTopSongsForCountry(cc, perSource)
                    else searchSongs(effectiveQuery, perSource, cc)
                }
                val deezerDef = async {
                    val dzQuery = effectiveQuery.ifEmpty { region.fallbackTrendingQuery }
                    if (effectiveQuery.isEmpty()) fetchTopDeezerSongs(perSource)
                    else searchDeezerSongs(dzQuery, perSource)
                }
                val audiusDef = async {
                    if (effectiveQuery.isEmpty()) fetchTopAudiusSongs(12)
                    else searchAudiusSongs(effectiveQuery, 12)
                }

                val itunesList = itunesDef.await().getOrDefault(emptyList())
                val deezerList = deezerDef.await().getOrDefault(emptyList())
                val audiusList = audiusDef.await().getOrDefault(emptyList())

                if (itunesList.isEmpty() && deezerList.isEmpty() && audiusList.isEmpty()) {
                    return@coroutineScope Result.failure(IllegalStateException("All music sources unavailable"))
                }

                val merged = mergeAndDeduplicateTracks(listOf(itunesList, deezerList, audiusList), maxTotal = 45)
                Result.success(merged)
            }
        }
    }

    private fun mergeAndDeduplicateTracks(
        buckets: List<List<OnlineSongTrack>>,
        maxTotal: Int,
    ): List<OnlineSongTrack> {
        val seen = HashSet<String>()
        val result = ArrayList<OnlineSongTrack>(maxTotal)
        val maxLen = buckets.maxOfOrNull { it.size } ?: 0
        for (idx in 0 until maxLen) {
            for (bucket in buckets) {
                val track = bucket.getOrNull(idx) ?: continue
                val key = "${track.title.lowercase(Locale.ROOT).trim()}|${track.artist.lowercase(Locale.ROOT).trim()}"
                if (seen.add(key)) {
                    result.add(track)
                    if (result.size >= maxTotal) return result
                }
            }
        }
        return result
    }

    suspend fun fetchTopDeezerSongs(limit: Int = 25): Result<List<OnlineSongTrack>> =
        withContext(Dispatchers.IO) {
            try {
                val url = "https://api.deezer.com/chart/0/tracks?limit=${limit.coerceIn(1, 50)}"
                Result.success(parseDeezerResults(httpGet(url)))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun searchDeezerSongs(
        query: String,
        limit: Int = 25,
    ): Result<List<OnlineSongTrack>> = withContext(Dispatchers.IO) {
        val clean = query.trim().ifBlank { "top hits" }
        try {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val url = "https://api.deezer.com/search/track?q=$encoded&limit=${limit.coerceIn(1, 50)}"
            Result.success(parseDeezerResults(httpGet(url)))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseDeezerResults(body: String): List<OnlineSongTrack> {
        val arr = JSONObject(body).optJSONArray("data") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val trackId = obj.optLong("id", -1L)
                val title = obj.optString("title").trim()
                val preview = obj.optString("preview").trim()
                if (trackId <= 0L || title.isBlank() || !preview.startsWith("https://")) continue
                val artistObj = obj.optJSONObject("artist")
                val albumObj = obj.optJSONObject("album")
                val artwork = albumObj?.optString("cover_medium")?.trim()?.takeIf { it.startsWith("https://") }
                    ?: albumObj?.optString("cover")?.trim()?.takeIf { it.startsWith("https://") }
                    ?: artistObj?.optString("picture_medium")?.trim()?.takeIf { it.startsWith("https://") }
                // Use stable track API ref so 24-hour statuses never expire with signed CDN preview tokens
                val stableRef = "https://api.deezer.com/track/$trackId"
                add(
                    OnlineSongTrack(
                        id = "dz_$trackId",
                        title = title,
                        artist = artistObj?.optString("name")?.trim().orEmpty().ifBlank { "Unknown artist" },
                        album = albumObj?.optString("title")?.trim().orEmpty(),
                        previewUrl = preview,
                        artworkUrl = artwork,
                        durationSec = 30L,
                        source = SongSource.DEEZER,
                        isFullTrack = false,
                        playbackRef = stableRef,
                    )
                )
            }
        }
    }

    suspend fun fetchTopAudiusSongs(limit: Int = 20): Result<List<OnlineSongTrack>> =
        withContext(Dispatchers.IO) {
            try {
                val url = "https://api.audius.co/v1/tracks/trending?app_name=VerdeChat&limit=${limit.coerceIn(1, 50)}"
                Result.success(parseAudiusResults(httpGet(url)))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun searchAudiusSongs(
        query: String,
        limit: Int = 20,
    ): Result<List<OnlineSongTrack>> = withContext(Dispatchers.IO) {
        val clean = query.trim().ifBlank { "trending" }
        try {
            val encoded = URLEncoder.encode(clean, "UTF-8")
            val url = "https://api.audius.co/v1/tracks/search?query=$encoded&app_name=VerdeChat&limit=${limit.coerceIn(1, 50)}"
            Result.success(parseAudiusResults(httpGet(url)))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseAudiusResults(body: String): List<OnlineSongTrack> {
        val arr = JSONObject(body).optJSONArray("data") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (obj.optBoolean("is_stream_gated", false)) continue
                val id = obj.optString("id").trim()
                val title = obj.optString("title").trim()
                if (id.isBlank() || title.isBlank()) continue
                val userObj = obj.optJSONObject("user")
                val artworkObj = obj.optJSONObject("artwork")
                val artwork = artworkObj?.optString("480x480")?.trim()?.takeIf { it.startsWith("https://") }
                    ?: artworkObj?.optString("150x150")?.trim()?.takeIf { it.startsWith("https://") }
                val durationSec = obj.optLong("duration", 30L).coerceIn(1L, 600L)
                val streamUrl = "https://api.audius.co/v1/tracks/${encodePathSegment(id)}/stream?app_name=VerdeChat"
                add(
                    OnlineSongTrack(
                        id = "au_$id",
                        title = title,
                        artist = userObj?.optString("name")?.trim().orEmpty().ifBlank { "Audius artist" },
                        album = "Audius",
                        previewUrl = streamUrl,
                        artworkUrl = artwork,
                        durationSec = durationSec,
                        source = SongSource.AUDIUS,
                        isFullTrack = true,
                        playbackRef = streamUrl,
                    )
                )
            }
        }
    }

    /**
     * Resolves stable API references (like Deezer track URLs whose CDN previews expire)
     * into immediately playable HTTPS audio URLs. Passes through iTunes, Audius, and data URLs.
     */
    suspend fun resolvePlayableSongUrl(rawUrl: String): String? = withContext(Dispatchers.IO) {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return@withContext null
        if (trimmed.startsWith("https://api.deezer.com/track/")) {
            return@withContext try {
                val json = JSONObject(httpGet(trimmed))
                json.optString("preview").trim().takeIf { it.startsWith("https://") }
            } catch (_: Exception) {
                null
            }
        }
        trimmed
    }

    private fun parseItunesResults(body: String): List<OnlineSongTrack> {
        val root = JSONObject(body)
        val arr = root.optJSONArray("results") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val preview = obj.optString("previewUrl").trim()
                val title = obj.optString("trackName").trim()
                val artist = obj.optString("artistName").trim()
                if (preview.isBlank() || !preview.startsWith("https://") || title.isBlank()) continue
                val trackId = obj.optLong("trackId", i.toLong()).toString()
                val artwork = obj.optString("artworkUrl100").trim().takeIf { it.startsWith("https://") }
                val durationMs = obj.optLong("trackTimeMillis", 30_000L)
                val previewDur = (durationMs / 1000L).coerceIn(15L, 30L)
                add(
                    OnlineSongTrack(
                        id = "it_$trackId",
                        title = title,
                        artist = artist.ifBlank { "Unknown artist" },
                        album = obj.optString("collectionName").trim(),
                        previewUrl = preview,
                        artworkUrl = artwork,
                        durationSec = previewDur,
                        source = SongSource.ITUNES,
                        isFullTrack = false,
                        playbackRef = preview,
                    )
                )
            }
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

    /**
     * Fetches trending stickers from KLIPY using BuildConfig.KLIPY_API_KEY.
     */
    suspend fun fetchTrendingStickers(limit: Int = 24): Result<List<OnlineGifItem>> =
        withContext(Dispatchers.IO) {
            if (!isKlipyConfigured()) {
                return@withContext Result.failure(IllegalStateException("KLIPY_API_KEY is not configured."))
            }
            try {
                val key = encodePathSegment(klipyApiKey())
                val url = "https://api.klipy.com/api/v1/$key/stickers/trending?page=1&per_page=$limit&content_filter=medium"
                val parsed = parseKlipyResponse(httpGet(url), preferStickerFormats = true)
                if (parsed.isNotEmpty()) {
                    Result.success(parsed)
                } else {
                    searchStickers("trending", limit)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    /**
     * Searches stickers from KLIPY using BuildConfig.KLIPY_API_KEY.
     */
    suspend fun searchStickers(query: String, limit: Int = 24): Result<List<OnlineGifItem>> =
        withContext(Dispatchers.IO) {
            val clean = query.trim()
            if (clean.isEmpty()) return@withContext fetchTrendingStickers(limit)
            if (!isKlipyConfigured()) {
                return@withContext Result.failure(IllegalStateException("KLIPY_API_KEY is not configured."))
            }
            try {
                val key = encodePathSegment(klipyApiKey())
                val q = URLEncoder.encode(clean, "UTF-8")
                val url = "https://api.klipy.com/api/v1/$key/stickers/search?page=1&per_page=$limit&q=$q&content_filter=medium"
                Result.success(parseKlipyResponse(httpGet(url), preferStickerFormats = true))
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun parseKlipyResponse(
        body: String,
        preferStickerFormats: Boolean = false,
    ): List<OnlineGifItem> {
        val root = JSONObject(body)
        val dataObj = root.optJSONObject("data")
        val items = dataObj?.optJSONArray("data")
            ?: root.optJSONArray("data")
            ?: return emptyList()
        val formats = if (preferStickerFormats) {
            listOf("webp", "png", "gif")
        } else {
            listOf("gif", "webp")
        }
        return buildList {
            for (i in 0 until items.length()) {
                val obj = items.optJSONObject(i) ?: continue
                val rawId = obj.optString("id").trim()
                    .ifBlank { obj.optLong("id", -1L).takeIf { it >= 0L }?.toString().orEmpty() }
                    .ifBlank { obj.optString("slug").trim() }
                if (rawId.isBlank()) continue
                val fileObj = obj.optJSONObject("file") ?: continue

                fun urlFor(size: String): String? {
                    val sizeObj = fileObj.optJSONObject(size) ?: return null
                    for (fmt in formats) {
                        val candidate = sizeObj.optJSONObject(fmt)?.optString("url")
                            ?.trim()?.takeIf { it.startsWith("https://") }
                        if (candidate != null) return candidate
                    }
                    return null
                }

                val smUrl = urlFor("sm")
                val xsUrl = urlFor("xs")
                val mdUrl = urlFor("md")
                val hdUrl = urlFor("hd")

                val preview = smUrl ?: xsUrl ?: mdUrl ?: hdUrl ?: continue
                val full = mdUrl ?: hdUrl ?: smUrl ?: preview
                val fallbackTitle = if (preferStickerFormats) "Sticker" else "GIF"
                val title = obj.optString("title").trim()
                    .ifBlank { obj.optString("slug").replace('-', ' ').trim() }
                    .ifBlank { fallbackTitle }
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
