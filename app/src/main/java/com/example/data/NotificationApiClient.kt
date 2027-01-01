package com.example.data

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

sealed class NotifyApiResult {
    data object Success : NotifyApiResult()
    data class RetryableError(val reason: String) : NotifyApiResult()
    data class PermanentError(val reason: String) : NotifyApiResult()
}

sealed class WorkerHealthStatus {
    data class Healthy(val databaseConfigured: Boolean = true) : WorkerHealthStatus()
    data class Unconfigured(val reason: String) : WorkerHealthStatus()
    data class Misconfigured(val reason: String) : WorkerHealthStatus()
    data class Unreachable(val reason: String) : WorkerHealthStatus()
}

/**
 * Lightweight HTTPS client calling the deployed `verdechat-notification-api` Cloudflare Worker.
 *
 * Security invariants:
 * - Contains ZERO service-account keys, FCM credentials, or recipient tokens.
 * - Sends only the sender's Firebase Auth ID token + minimal IDs (`conversationId`, `messageId` or `sessionId`).
 * - Verifies JSON responses so misconfigured/starter URLs (e.g., plain-text "Hello World!") never pass as Success.
 * - Never logs tokens, headers, or message content.
 */
object NotificationApiClient {
    private const val TAG = "NotifyApiClient"
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 15_000
    private const val MAX_RESPONSE_BYTES = 2048

    fun workerBaseUrl(): String {
        val raw = runCatching { BuildConfig.VERDE_NOTIFY_WORKER_URL.trim() }.getOrDefault("")
        return raw.trimEnd('/').takeIf { it.startsWith("https://", ignoreCase = true) }.orEmpty()
    }

    fun isConfigured(): Boolean = workerBaseUrl().isNotEmpty()

    suspend fun notifyMessage(
        idToken: String,
        conversationId: String,
        messageId: String,
    ): NotifyApiResult = postNotify(
        idToken = idToken,
        payload = JSONObject().apply {
            put("type", "message")
            put("conversationId", conversationId)
            put("messageId", messageId)
        },
    )

    suspend fun notifyCallEvent(
        idToken: String,
        eventType: String, // "call_start" or "call_end"
        sessionId: String,
    ): NotifyApiResult = postNotify(
        idToken = idToken,
        payload = JSONObject().apply {
            put("type", eventType)
            put("sessionId", sessionId)
        },
    )

    internal fun parseHealthResponse(
        code: Int,
        contentType: String?,
        body: String,
    ): WorkerHealthStatus {
        if (code !in 200..299) {
            return if (code == 404 || code == 405) {
                WorkerHealthStatus.Misconfigured("http_$code")
            } else {
                WorkerHealthStatus.Unreachable("http_$code")
            }
        }
        val trimmed = body.trim()
        val looksJson = contentType?.contains("json", ignoreCase = true) == true || trimmed.startsWith("{")
        if (!looksJson) {
            return WorkerHealthStatus.Misconfigured("non_json_response")
        }
        return runCatching {
            val json = JSONObject(trimmed)
            val ok = json.optBoolean("ok", false)
            val configured = json.optBoolean("configured", ok)
            when {
                ok && configured -> WorkerHealthStatus.Healthy(databaseConfigured = json.optBoolean("firestoreConfigured", true))
                ok || json.has("missing") -> WorkerHealthStatus.Unconfigured("missing_worker_secrets")
                else -> WorkerHealthStatus.Misconfigured("unexpected_health_payload")
            }
        }.getOrElse {
            WorkerHealthStatus.Misconfigured("invalid_json_response")
        }
    }

    internal fun classifyNotifyResponse(
        code: Int,
        contentType: String?,
        body: String,
    ): NotifyApiResult {
        if (code == 409) return NotifyApiResult.Success
        if (code == 401) return NotifyApiResult.RetryableError("http_401")
        if (code == 429 || code in 500..599) return NotifyApiResult.RetryableError("http_$code")
        if (code !in 200..299) return NotifyApiResult.PermanentError("http_$code")

        val trimmed = body.trim()
        val looksJson = contentType?.contains("json", ignoreCase = true) == true || trimmed.startsWith("{")
        if (!looksJson) {
            return NotifyApiResult.PermanentError("worker_misconfigured_non_json")
        }
        return runCatching {
            val json = JSONObject(trimmed)
            val hasRecognizedKey = json.has("ok") ||
                json.has("duplicate") ||
                json.has("sent") ||
                json.has("status") ||
                json.has("results")
            if (!hasRecognizedKey) {
                NotifyApiResult.PermanentError("worker_misconfigured_unexpected_json")
            } else if (json.has("ok") && !json.optBoolean("ok", true)) {
                NotifyApiResult.PermanentError(json.optString("error").ifBlank { "worker_rejected" })
            } else {
                NotifyApiResult.Success
            }
        }.getOrElse {
            NotifyApiResult.PermanentError("worker_misconfigured_invalid_json")
        }
    }

    private fun readBoundedBody(stream: InputStream?): String {
        if (stream == null) return ""
        return runCatching {
            val buffer = ByteArray(MAX_RESPONSE_BYTES)
            var total = 0
            while (total < MAX_RESPONSE_BYTES) {
                val read = stream.read(buffer, total, MAX_RESPONSE_BYTES - total)
                if (read <= 0) break
                total += read
            }
            String(buffer, 0, total, Charsets.UTF_8)
        }.getOrDefault("")
    }

    private suspend fun postNotify(
        idToken: String,
        payload: JSONObject,
    ): NotifyApiResult = withContext(Dispatchers.IO) {
        val baseUrl = workerBaseUrl()
        if (baseUrl.isEmpty()) {
            return@withContext NotifyApiResult.PermanentError("worker_not_configured")
        }
        if (idToken.isBlank()) {
            return@withContext NotifyApiResult.RetryableError("missing_id_token")
        }

        val endpoint = "$baseUrl/v1/notify"
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doOutput = true
                useCaches = false
                setRequestProperty("Authorization", "Bearer $idToken")
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
            }

            val bytes = payload.toString().toByteArray(Charsets.UTF_8)
            connection.setFixedLengthStreamingMode(bytes.size)
            connection.outputStream.use { it.write(bytes) }

            val code = connection.responseCode
            val contentType = connection.contentType
            val stream = if (code in 200..399) connection.inputStream else connection.errorStream
            val body = stream?.use { readBoundedBody(it) }.orEmpty()
            val result = classifyNotifyResponse(code, contentType, body)
            if (result is NotifyApiResult.RetryableError) {
                Log.w(TAG, "Worker returned retryable result: ${result.reason}")
            } else if (result is NotifyApiResult.PermanentError) {
                Log.w(TAG, "Worker returned permanent result: ${result.reason}")
            }
            result
        } catch (io: IOException) {
            Log.w(TAG, "Transient network error contacting notify worker")
            NotifyApiResult.RetryableError(io.javaClass.simpleName)
        } catch (e: Exception) {
            Log.w(TAG, "Unexpected notify worker error: ${e.javaClass.simpleName}")
            NotifyApiResult.PermanentError(e.javaClass.simpleName)
        } finally {
            connection?.disconnect()
        }
    }
}
