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
 * Client for Cloudflare Workers AI image generation and image analysis.
 *
 * Security design:
 * - Preferred production mode: set `WORKERS_AI_PROXY_URL` pointing to `cloudflare-worker/worker.js`
 *   so NO Cloudflare API key ever exists in the APK. Requests authenticate via Firebase Auth ID token.
 * - Prototype fallback mode: reads `CLOUDFLARE_ACCOUNT_ID` and `CLOUDFLARE_WORKERS_AI_API_KEY`
 *   from BuildConfig (configured in the AI Studio Secrets panel) when no proxy URL is set.
 * - Never logs keys, tokens, or Authorization headers.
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

    private data class CloudflareCredentials(
        val accountId: String,
        val apiKey: String,
        val isPrimary: Boolean,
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

    private fun primaryImageAccountId(): String =
        readBuildConfigField("IMAGE_GEN_ACCOUNT_ID").takeIf { isValidValue(it) } ?: accountId()

    private fun primaryImageApiKey(): String =
        readBuildConfigField("IMAGE_GEN_API_KEY")

    private fun accountId(): String =
        readBuildConfigField("CLOUDFLARE_ACCOUNT_ID")

    private fun apiKey(): String =
        readBuildConfigField("CLOUDFLARE_WORKERS_AI_API_KEY")

    private fun imageCredentialChain(): List<CloudflareCredentials> {
        val primary = if (isValidValue(primaryImageApiKey()) && isValidValue(primaryImageAccountId())) {
            CloudflareCredentials(primaryImageAccountId(), primaryImageApiKey(), isPrimary = true)
        } else null
        val fallback = if (isValidValue(apiKey()) && isValidValue(accountId())) {
            CloudflareCredentials(accountId(), apiKey(), isPrimary = false)
        } else null
        val now = System.currentTimeMillis()
        return buildList {
            if (primary != null && (now >= primaryImageCooldownUntilMs || fallback == null)) {
                add(primary)
            }
            if (fallback != null && (primary == null || fallback.accountId != primary.accountId || fallback.apiKey != primary.apiKey)) {
                add(fallback)
            }
        }
    }

    private fun isQuotaOrFallbackError(code: Int, errBody: String): Boolean {
        if (code == 401 || code == 402 || code == 403 || code == 429 || code in 500..504) return true
        val lower = errBody.lowercase()
        return lower.contains("quota") ||
            lower.contains("neuron") ||
            lower.contains("rate limit") ||
            lower.contains("limit exceeded") ||
            lower.contains("insufficient") ||
            lower.contains("capacity") ||
            lower.contains("allocation")
    }

    fun isUsingProxyMode(): Boolean {
        val url = proxyUrl()
        return isValidValue(url) && url.startsWith("https://", ignoreCase = true)
    }

    fun isDirectConfigured(): Boolean = imageCredentialChain().isNotEmpty()

    fun isConfigured(): Boolean = isUsingProxyMode() || isDirectConfigured()

    /**
     * Generates an image from [prompt] via Workers AI and returns raw image bytes
     * (ready to be stamped with [VerdeAiWatermark.applyBottomRightWatermark]).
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

        val result = if (isUsingProxyMode()) {
            generateViaProxy(cleanPrompt, clampedSteps)
        } else {
            generateViaDirectApi(cleanPrompt, clampedSteps)
        }
        result.onSuccess { bytes ->
            if (bytes.isNotEmpty()) {
                synchronized(imageCache) {
                    imageCache[cacheKey] = bytes
                }
            }
        }
    }

    /**
     * Analyzes an image (`data:image/...;base64,...`) using Workers AI vision model.
     */
    suspend fun analyzeImage(
        imageDataUrl: String,
        prompt: String,
    ): Result<String> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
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

    private fun generateViaDirectApi(prompt: String, steps: Int): Result<ByteArray> {
        val chain = imageCredentialChain()
        if (chain.isEmpty()) {
            return Result.failure(IllegalStateException("Image generation is temporarily unavailable right now."))
        }
        var lastError = "Could not generate the image right now. Please try again."
        for (idx in chain.indices) {
            val creds = chain[idx]
            val hasNext = idx < chain.lastIndex
            val attempt = executeDirectImageGeneration(creds, prompt, steps)
            if (attempt.isSuccess) return attempt
            val (code, errBody, msg) = attemptErrorDetails.get() ?: Triple(0, "", lastError)
            attemptErrorDetails.remove()
            val shouldFallback = code == 0 || isQuotaOrFallbackError(code, errBody)
            if (creds.isPrimary && shouldFallback) {
                primaryImageCooldownUntilMs = System.currentTimeMillis() + QUOTA_COOLDOWN_MS
            }
            lastError = msg
            if (!hasNext || !shouldFallback) {
                return Result.failure(IllegalStateException(lastError))
            }
        }
        return Result.failure(IllegalStateException(lastError))
    }

    private val attemptErrorDetails = ThreadLocal<Triple<Int, String, String>?>()

    private fun executeDirectImageGeneration(
        creds: CloudflareCredentials,
        prompt: String,
        steps: Int,
    ): Result<ByteArray> {
        var conn: HttpURLConnection? = null
        return try {
            val endpoint = "https://api.cloudflare.com/client/v4/accounts/${creds.accountId}/ai/run/$IMAGE_MODEL"
            val payload = JSONObject().apply {
                put("prompt", prompt)
                put("steps", steps.coerceIn(1, MAX_IMAGE_STEPS))
            }.toString()
            conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doOutput = true
                setRequestProperty("Authorization", "Bearer ${creds.apiKey}")
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json, image/jpeg, image/png")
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
                Result.success(conn.inputStream.use { it.readBytes() })
            } else {
                val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val root = JSONObject(body)
                val b64 = root.optJSONObject("result")?.optString("image", "").orEmpty()
                    .ifBlank { root.optString("image", "") }
                if (b64.isBlank()) {
                    val msg = "Image generation returned an empty image."
                    attemptErrorDetails.set(Triple(0, "", msg))
                    Result.failure(IllegalStateException(msg))
                } else {
                    Result.success(Base64.decode(b64, Base64.DEFAULT))
                }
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
