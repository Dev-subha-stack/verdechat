package com.example.data

import android.util.Base64
import com.example.BuildConfig
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Client for VerdeAI image generation and image analysis.
 *
 * Image generation order:
 * 1. Primary (default): External third-party provider via `IMAGE_GEN_API_URL` + `IMAGE_GEN_API_KEY`
 *    (plus optional `IMAGE_GEN_MODEL`). Supports OpenAI-compatible `/images/generations` JSON APIs,
 *    Hugging Face Inference APIs, and endpoints returning raw image bytes, base64, or HTTPS URLs.
 * 2. Fallback (current): Cloudflare Workers AI (`WORKERS_AI_PROXY_URL` proxy recommended for production,
 *    or direct `CLOUDFLARE_ACCOUNT_ID` + `CLOUDFLARE_WORKERS_AI_API_KEY` for prototypes).
 *
 * Automatically falls back to Cloudflare Workers AI (with a 15-minute cooldown) whenever the
 * primary provider hits quota/rate limits, auth/billing errors, or server errors.
 * Never logs keys, tokens, or Authorization headers.
 */
object WorkersAiClient {
    private const val IMAGE_MODEL = "@cf/black-forest-labs/flux-1-schnell"
    private const val VISION_MODEL = "@cf/meta/llama-3.2-11b-vision-instruct"
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 60_000
    const val DEFAULT_IMAGE_STEPS = 2
    const val MAX_IMAGE_STEPS = 4
    const val MAX_IMAGE_PROMPT_CHARS = 400
    const val MAX_VISION_PROMPT_CHARS = 800
    const val MAX_VISION_TOKENS = 320
    private const val MAX_CACHE_ENTRIES = 8

    // In-memory LRU cache prevents re-billing Neurons on repeated identical prompts
    private val imageCache = object : LinkedHashMap<String, ByteArray>(MAX_CACHE_ENTRIES, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ByteArray>?): Boolean =
            size > MAX_CACHE_ENTRIES
    }

    private const val QUOTA_COOLDOWN_MS = 15 * 60 * 1000L

    @Volatile
    private var primaryImageCooldownUntilMs: Long = 0L

    private data class ExternalImageProvider(
        val apiUrl: String,
        val apiKey: String,
        val model: String,
    )

    private fun readBuildConfigField(name: String): String = try {
        val field = BuildConfig::class.java.getField(name)
        (field.get(null) as? String).orEmpty().trim()
    } catch (_: Exception) {
        ""
    }

    private fun isValidValue(value: String): Boolean =
        value.isNotBlank() &&
            !value.startsWith("YOUR_", ignoreCase = true) &&
            !value.startsWith("MY_", ignoreCase = true)

    fun proxyUrl(): String =
        readBuildConfigField("WORKERS_AI_PROXY_URL").trimEnd('/')

    private fun externalImageProvider(): ExternalImageProvider? {
        val url = readBuildConfigField("IMAGE_GEN_API_URL")
        val key = readBuildConfigField("IMAGE_GEN_API_KEY")
        if (!isValidValue(url) || !url.startsWith("https://", ignoreCase = true) || !isValidValue(key)) {
            return null
        }
        val model = readBuildConfigField("IMAGE_GEN_MODEL").takeIf { isValidValue(it) }.orEmpty()
        return ExternalImageProvider(apiUrl = url, apiKey = key, model = model)
    }

    private fun accountId(): String =
        readBuildConfigField("CLOUDFLARE_ACCOUNT_ID")

    private fun apiKey(): String =
        readBuildConfigField("CLOUDFLARE_WORKERS_AI_API_KEY")

    private fun isWorkersAiDirectConfigured(): Boolean =
        isValidValue(accountId()) && isValidValue(apiKey())

    private fun isWorkersAiConfigured(): Boolean =
        isUsingProxyMode() || isWorkersAiDirectConfigured()

    private fun isQuotaOrFallbackError(code: Int, errBody: String): Boolean {
        if (code == 401 || code == 402 || code == 403 || code == 429 || code in 500..504) return true
        val lower = errBody.lowercase()
        return lower.contains("quota") ||
            lower.contains("neuron") ||
            lower.contains("rate limit") ||
            lower.contains("limit exceeded") ||
            lower.contains("insufficient") ||
            lower.contains("billing") ||
            lower.contains("credit") ||
            lower.contains("capacity") ||
            lower.contains("allocation")
    }

    fun isUsingProxyMode(): Boolean {
        val url = proxyUrl()
        return isValidValue(url) && url.startsWith("https://", ignoreCase = true)
    }

    fun isDirectConfigured(): Boolean = externalImageProvider() != null || isWorkersAiDirectConfigured()

    fun isConfigured(): Boolean = externalImageProvider() != null || isWorkersAiConfigured()

    /**
     * Generates an image from [prompt] using the primary external provider first (when configured),
     * automatically falling back to Cloudflare Workers AI if quota/credits run out.
     * Returns raw image bytes ready to be stamped with [VerdeAiWatermark.applyBottomRightWatermark].
     */
    suspend fun generateImageBytes(
        prompt: String,
        steps: Int = DEFAULT_IMAGE_STEPS,
    ): Result<ByteArray> = withContext(Dispatchers.IO) {
        val cleanPrompt = prompt.trim().replace(Regex("\\s+"), " ").take(MAX_IMAGE_PROMPT_CHARS)
        if (cleanPrompt.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Please describe the image you want to create."))
        }
        val clampedSteps = steps.coerceIn(1, MAX_IMAGE_STEPS)
        val cacheKey = "${cleanPrompt.lowercase()}|$clampedSteps"
        synchronized(imageCache) {
            imageCache[cacheKey]?.let { return@withContext Result.success(it) }
        }
        if (!isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException("Image generation is temporarily unavailable right now.")
            )
        }

        val primary = externalImageProvider()
        val hasWorkersFallback = isWorkersAiConfigured()
        val now = System.currentTimeMillis()
        var lastError: String? = null

        // 1. Try external third-party image generation provider FIRST (default)
        if (primary != null && (now >= primaryImageCooldownUntilMs || !hasWorkersFallback)) {
            val primaryAttempt = executeExternalImageGeneration(primary, cleanPrompt, clampedSteps)
            if (primaryAttempt.isSuccess) {
                return@withContext primaryAttempt.onSuccess { bytes ->
                    if (bytes.isNotEmpty()) {
                        synchronized(imageCache) { imageCache[cacheKey] = bytes }
                    }
                }
            }
            val details = attemptErrorDetails.get()
            attemptErrorDetails.remove()
            val code = details?.first ?: 0
            val errBody = details?.second.orEmpty()
            val msg = details?.third ?: "Could not generate the image right now. Please try again."
            val shouldFallback = code == 0 || isQuotaOrFallbackError(code, errBody)
            if (shouldFallback) {
                primaryImageCooldownUntilMs = System.currentTimeMillis() + QUOTA_COOLDOWN_MS
            }
            lastError = msg
            if (!hasWorkersFallback || !shouldFallback) {
                return@withContext Result.failure(IllegalStateException(msg))
            }
        }

        // 2. Fallback to current Cloudflare Workers AI (proxy preferred, else direct)
        val fallbackResult = when {
            isUsingProxyMode() -> generateViaProxy(cleanPrompt, clampedSteps)
            isWorkersAiDirectConfigured() -> executeDirectWorkersAiImageGeneration(accountId(), apiKey(), cleanPrompt, clampedSteps)
            else -> Result.failure(
                IllegalStateException(lastError ?: "Image generation is temporarily unavailable right now.")
            )
        }
        fallbackResult.onSuccess { bytes ->
            if (bytes.isNotEmpty()) {
                synchronized(imageCache) {
                    imageCache[cacheKey] = bytes
                }
            }
        }
    }

    /**
     * Analyzes an image (`data:image/...;base64,...`) using Cloudflare Workers AI vision model.
     */
    suspend fun analyzeImage(
        imageDataUrl: String,
        prompt: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!isWorkersAiConfigured()) {
            return@withContext Result.failure(IllegalStateException("Image analysis is unavailable."))
        }
        val cleanPrompt = prompt.trim().ifBlank { "Describe this image concisely." }.take(MAX_VISION_PROMPT_CHARS)
        if (isUsingProxyMode()) {
            analyzeViaProxy(imageDataUrl, cleanPrompt)
        } else {
            analyzeViaDirectApi(imageDataUrl, cleanPrompt)
        }
    }

    private suspend fun fetchFirebaseIdToken(): String {
        val user = FirebaseAuth.getInstance().currentUser
            ?: throw IllegalStateException("Please sign in to use VerdeAI image tools.")
        val result = user.getIdToken(false).await()
        return result.token?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Could not verify your session. Please try again.")
    }

    private suspend fun generateViaProxy(prompt: String, steps: Int): Result<ByteArray> {
        var conn: HttpURLConnection? = null
        return try {
            val idToken = fetchFirebaseIdToken()
            val payload = JSONObject().apply {
                put("prompt", prompt)
                put("steps", steps.coerceIn(1, MAX_IMAGE_STEPS))
            }.toString()
            conn = (URL("${proxyUrl()}/generate-image").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doOutput = true
                setRequestProperty("Authorization", "Bearer $idToken")
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
            }
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            if (code !in 200..299) {
                return Result.failure(IllegalStateException(mapHttpError(code, isImageGen = true)))
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val b64 = JSONObject(body).optString("imageBase64", "")
            if (b64.isBlank()) {
                Result.failure(IllegalStateException("Image generation returned an empty image."))
            } else {
                Result.success(Base64.decode(b64, Base64.DEFAULT))
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Could not generate the image right now. Please try again."))
        } finally {
            conn?.disconnect()
        }
    }

    private val attemptErrorDetails = ThreadLocal<Triple<Int, String, String>?>()
    private const val MAX_DOWNLOAD_BYTES = 12 * 1024 * 1024

    private fun executeExternalImageGeneration(
        provider: ExternalImageProvider,
        prompt: String,
        steps: Int,
    ): Result<ByteArray> {
        var conn: HttpURLConnection? = null
        return try {
            val isHuggingFace = provider.apiUrl.contains("huggingface.co", ignoreCase = true)
            val payload = if (isHuggingFace) {
                JSONObject().apply {
                    put("inputs", prompt)
                    put(
                        "parameters",
                        JSONObject().apply { put("num_inference_steps", steps) }
                    )
                }.toString()
            } else {
                JSONObject().apply {
                    put("prompt", prompt)
                    if (provider.model.isNotBlank()) put("model", provider.model)
                    put("n", 1)
                    put("size", "1024x1024")
                    put("response_format", "b64_json")
                }.toString()
            }

            conn = (URL(provider.apiUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doOutput = true
                setRequestProperty("Authorization", "Bearer ${provider.apiKey}")
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "image/jpeg, image/png, image/webp, application/json")
            }
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }

            val code = conn.responseCode
            if (code !in 200..299) {
                val errBody = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                val msg = mapHttpError(code, isImageGen = true)
                attemptErrorDetails.set(Triple(code, errBody, msg))
                return Result.failure(IllegalStateException(msg))
            }

            val contentType = conn.contentType.orEmpty().lowercase()
            if (contentType.startsWith("image/")) {
                val bytes = readBoundedBytes(conn.inputStream)
                return if (bytes.isEmpty()) {
                    val msg = "Image generation returned an empty image."
                    attemptErrorDetails.set(Triple(0, "", msg))
                    Result.failure(IllegalStateException(msg))
                } else {
                    Result.success(bytes)
                }
            }

            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val extracted = extractImageBytesFromJson(body)
            if (extracted != null && extracted.isNotEmpty()) {
                Result.success(extracted)
            } else {
                val msg = "Image generation returned an empty image."
                attemptErrorDetails.set(Triple(0, "", msg))
                Result.failure(IllegalStateException(msg))
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            val msg = "Could not generate the image right now. Please try again."
            attemptErrorDetails.set(Triple(0, "", msg))
            Result.failure(IllegalStateException(msg))
        } finally {
            conn?.disconnect()
        }
    }

    /**
     * Parses common image generation JSON response shapes:
     * - OpenAI/Together/etc.: `data[0].b64_json` or `data[0].url`
     * - Fal/SD-style: `images[0].b64_json`, `images[0].url`, or `images[0]`
     * - Stability v1: `artifacts[0].base64`
     * - Generic: `result.image`, `image`, or `output[0]` (base64 or HTTPS URL)
     */
    private fun extractImageBytesFromJson(body: String): ByteArray? = runCatching {
        val root = JSONObject(body)
        val firstData = root.optJSONArray("data")?.optJSONObject(0)
        val firstImageObj = root.optJSONArray("images")?.optJSONObject(0)
        val firstImageStr = root.optJSONArray("images")?.optString(0).orEmpty()
        val firstArtifact = root.optJSONArray("artifacts")?.optJSONObject(0)
        val firstOutput = root.optJSONArray("output")?.optString(0).orEmpty()

        val b64Candidate = sequenceOf(
            firstData?.optString("b64_json").orEmpty(),
            firstImageObj?.optString("b64_json").orEmpty(),
            firstArtifact?.optString("base64").orEmpty(),
            root.optJSONObject("result")?.optString("image").orEmpty(),
            root.optString("image").orEmpty(),
        ).firstOrNull { it.isNotBlank() && !it.startsWith("https://", ignoreCase = true) }

        if (!b64Candidate.isNullOrBlank()) {
            val clean = b64Candidate.substringAfter("base64,", b64Candidate)
            return@runCatching Base64.decode(clean, Base64.DEFAULT)
        }

        val urlCandidate = sequenceOf(
            firstData?.optString("url").orEmpty(),
            firstImageObj?.optString("url").orEmpty(),
            firstImageStr,
            firstOutput,
            root.optString("url").orEmpty(),
        ).firstOrNull { it.startsWith("https://", ignoreCase = true) }

        if (!urlCandidate.isNullOrBlank()) {
            return@runCatching downloadHttpsImage(urlCandidate)
        }
        null
    }.getOrNull()

    private fun downloadHttpsImage(imageUrl: String): ByteArray? {
        if (!imageUrl.startsWith("https://", ignoreCase = true)) return null
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(imageUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "image/*")
            }
            if (conn.responseCode !in 200..299) return null
            val bytes = readBoundedBytes(conn.inputStream)
            bytes.takeIf { it.isNotEmpty() }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun readBoundedBytes(input: java.io.InputStream): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val read = input.read(buf)
            if (read <= 0) break
            total += read
            if (total > MAX_DOWNLOAD_BYTES) {
                throw IllegalStateException("Generated image exceeded size limit.")
            }
            out.write(buf, 0, read)
        }
        return out.toByteArray()
    }

    private fun executeDirectWorkersAiImageGeneration(
        cfAccountId: String,
        cfApiKey: String,
        prompt: String,
        steps: Int,
    ): Result<ByteArray> {
        var conn: HttpURLConnection? = null
        return try {
            val endpoint = "https://api.cloudflare.com/client/v4/accounts/$cfAccountId/ai/run/$IMAGE_MODEL"
            val payload = JSONObject().apply {
                put("prompt", prompt)
                put("steps", steps.coerceIn(1, MAX_IMAGE_STEPS))
            }.toString()
            conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doOutput = true
                setRequestProperty("Authorization", "Bearer $cfApiKey")
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json, image/jpeg, image/png")
            }
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            if (code !in 200..299) {
                return Result.failure(IllegalStateException(mapHttpError(code, isImageGen = true)))
            }
            val contentType = conn.contentType.orEmpty().lowercase()
            if (contentType.startsWith("image/")) {
                Result.success(readBoundedBytes(conn.inputStream))
            } else {
                val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val root = JSONObject(body)
                val b64 = root.optJSONObject("result")?.optString("image", "").orEmpty()
                    .ifBlank { root.optString("image", "") }
                if (b64.isBlank()) {
                    Result.failure(IllegalStateException("Image generation returned an empty image."))
                } else {
                    Result.success(Base64.decode(b64, Base64.DEFAULT))
                }
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            Result.failure(IllegalStateException("Could not generate the image right now. Please try again."))
        } finally {
            conn?.disconnect()
        }
    }

    private suspend fun analyzeViaProxy(imageDataUrl: String, prompt: String): Result<String> {
        var conn: HttpURLConnection? = null
        return try {
            val idToken = fetchFirebaseIdToken()
            val payload = JSONObject().apply {
                put("prompt", prompt)
                put("imageDataUrl", imageDataUrl)
            }.toString()
            conn = (URL("${proxyUrl()}/analyze-image").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doOutput = true
                setRequestProperty("Authorization", "Bearer $idToken")
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
            }
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            if (code !in 200..299) {
                return Result.failure(IllegalStateException(mapHttpError(code, isImageGen = false)))
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val text = JSONObject(body).optString("analysis", "").trim()
            if (text.isEmpty()) {
                Result.failure(IllegalStateException("Could not analyze this image."))
            } else {
                Result.success(text.take(12_000))
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            Result.failure(IllegalStateException("Could not analyze this image right now. Please try again."))
        } finally {
            conn?.disconnect()
        }
    }

    private fun analyzeViaDirectApi(imageDataUrl: String, prompt: String): Result<String> {
        var conn: HttpURLConnection? = null
        return try {
            val rawBase64 = imageDataUrl.substringAfter("base64,", imageDataUrl)
            val bytes = Base64.decode(rawBase64, Base64.DEFAULT)
            val byteArrayJson = JSONArray()
            for (b in bytes) {
                byteArrayJson.put(b.toInt() and 0xFF)
            }
            val endpoint = "https://api.cloudflare.com/client/v4/accounts/${accountId()}/ai/run/$VISION_MODEL"
            val payload = JSONObject().apply {
                put(
                    "messages",
                    JSONArray().apply {
                        put(JSONObject().apply {
                            put("role", "system")
                            put(
                                "content",
                                "VerdeAI (verde-1.3, by VerdeChat / sub_terra). Describe clearly and concisely."
                            )
                        })
                        put(JSONObject().apply {
                            put("role", "user")
                            put("content", prompt)
                        })
                    }
                )
                put("image", byteArrayJson)
                put("max_tokens", MAX_VISION_TOKENS)
            }.toString()
            conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doOutput = true
                setRequestProperty("Authorization", "Bearer ${apiKey()}")
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
            }
            conn.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            if (code !in 200..299) {
                return Result.failure(IllegalStateException(mapHttpError(code, isImageGen = false)))
            }
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val root = JSONObject(body)
            val text = root.optJSONObject("result")?.optString("response", "").orEmpty()
                .ifBlank { root.optString("response", "") }
                .trim()
            if (text.isEmpty()) {
                Result.failure(IllegalStateException("Could not analyze this image."))
            } else {
                Result.success(text.take(12_000))
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (_: Exception) {
            Result.failure(IllegalStateException("Could not analyze this image right now. Please try again."))
        } finally {
            conn?.disconnect()
        }
    }

    private fun mapHttpError(code: Int, isImageGen: Boolean): String = when (code) {
        401, 403 -> if (isImageGen) "Image generation is temporarily unavailable." else "Image analysis is temporarily unavailable."
        429 -> if (isImageGen) "Daily limit reached (3 images per day). Resets at midnight UTC." else "VerdeAI is busy right now. Please try again in a few seconds."
        else -> if (isImageGen) "Could not generate the image right now. Please try again." else "Could not analyze the image right now. Please try again."
    }
}
