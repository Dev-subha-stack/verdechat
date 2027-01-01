package com.example.data

import android.util.Log
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

sealed class NotifyApiResult {
    data object Success : NotifyApiResult()
    data class RetryableError(val reason: String) : NotifyApiResult()
    data class PermanentError(val reason: String) : NotifyApiResult()
}

/**
 * Lightweight HTTPS client calling the deployed `verdechat-notification-api` Cloudflare Worker.
 *
 * Security invariants:
 * - Contains ZERO service-account keys, FCM credentials, or recipient tokens.
 * - Sends only the sender's Firebase Auth ID token + minimal IDs (`conversationId`, `messageId` or `sessionId`).
 * - Never logs tokens, headers, or message content.
 */
object NotificationApiClient {
    private const val TAG = "NotifyApiClient"
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 15_000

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
            when {
                code in 200..299 || code == 409 -> {
                    NotifyApiResult.Success
                }
                code == 429 || code in 500..599 -> {
                    Log.w(TAG, "Worker returned retryable HTTP $code")
                    NotifyApiResult.RetryableError("http_$code")
                }
                code == 401 -> {
                    // Token may have just rotated; allow worker to retry once with fresh token
                    Log.w(TAG, "Worker returned HTTP 401; retrying with refreshed token")
                    NotifyApiResult.RetryableError("http_401")
                }
                else -> {
                    Log.w(TAG, "Worker returned permanent HTTP $code")
                    NotifyApiResult.PermanentError("http_$code")
                }
            }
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
