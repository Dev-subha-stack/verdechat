package com.example.data

import androidx.annotation.Keep
import com.example.BuildConfig
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

enum class VerdeAiModel(
    val id: String,
    val displayName: String,
) {
    GPT_OSS_120B(
        id = "openai/gpt-oss-120b",
        displayName = "verde-1.2",
    );

    companion object {
        const val LABEL = "verde-1.2"
        val DEFAULT: VerdeAiModel = GPT_OSS_120B
    }
}

@Keep
@IgnoreExtraProperties
data class VerdeAiMessage(
    @DocumentId val id: String = "",
    val role: String = "user",
    val content: String = "",
    val model: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    val isUser: Boolean get() = role == "user"
}

object VerdeAiClient {
    private const val ENDPOINT = "https://api.groq.com/openai/v1/chat/completions"
    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 45_000
    private const val MAX_CONTEXT_MESSAGES = 20

    private const val SYSTEM_PROMPT = """You are VerdeAI (verde-1.2), a fast, helpful, and friendly AI assistant built right into VerdeChat.
If asked which model or version you are, answer that you are verde-1.2.
Keep answers clear, concise, and well-formatted with clean Markdown (bold headings, bullet points, or fenced code blocks when helpful).
When the user asks you to draft a chat reply, translate text, summarize, brainstorm, or write code, give an immediately usable response."""

    fun isConfigured(): Boolean {
        val key = apiKey()
        return key.isNotBlank() &&
            !key.startsWith("YOUR_", ignoreCase = true) &&
            !key.startsWith("MY_", ignoreCase = true)
    }

    private fun apiKey(): String = try {
        BuildConfig.GROQ_API_KEY.trim()
    } catch (_: Exception) {
        ""
    }

    /**
     * Streams a chat completion from Groq's OpenAI-compatible SSE endpoint.
     * Calls [onDelta] on the IO dispatcher for each streamed text chunk, then returns
     * the full accumulated assistant reply (or a readable failure).
     */
    suspend fun streamChatCompletion(
        history: List<VerdeAiMessage>,
        model: VerdeAiModel = VerdeAiModel.DEFAULT,
        onDelta: suspend (String) -> Unit,
    ): Result<String> = withContext(Dispatchers.IO) {
        val key = apiKey()
        if (!isConfigured()) {
            return@withContext Result.failure(
                IllegalStateException("GROQ_API_KEY is not configured yet. Add it in the AI Studio Secrets panel.")
            )
        }

        val payload = buildRequestBody(history, model)
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doOutput = true
                setRequestProperty("Authorization", "Bearer $key")
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "text/event-stream, application/json")
            }

            conn.outputStream.use { out ->
                out.write(payload.toByteArray(Charsets.UTF_8))
                out.flush()
            }

            val code = conn.responseCode
            if (code !in 200..299) {
                val errBody = conn.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                return@withContext Result.failure(IllegalStateException(parseErrorMessage(code, errBody)))
            }

            val contentType = conn.contentType.orEmpty().lowercase()
            val accumulated = StringBuilder()

            if (contentType.contains("text/event-stream")) {
                BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { reader ->
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        currentCoroutineContext().ensureActive()
                        val raw = line?.trim().orEmpty()
                        if (!raw.startsWith("data:")) continue
                        val data = raw.removePrefix("data:").trim()
                        if (data == "[DONE]") break
                        if (data.isEmpty()) continue

                        val chunkText = runCatching {
                            val obj = JSONObject(data)
                            val choices = obj.optJSONArray("choices") ?: return@runCatching ""
                            val delta = choices.optJSONObject(0)?.optJSONObject("delta") ?: return@runCatching ""
                            delta.optString("content", "")
                        }.getOrDefault("")

                        if (chunkText.isNotEmpty()) {
                            accumulated.append(chunkText)
                            onDelta(accumulated.toString())
                        }
                    }
                }
            } else {
                // Non-streaming JSON fallback
                val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val text = runCatching {
                    val obj = JSONObject(body)
                    obj.optJSONArray("choices")
                        ?.optJSONObject(0)
                        ?.optJSONObject("message")
                        ?.optString("content", "")
                        .orEmpty()
                }.getOrDefault("")
                if (text.isNotEmpty()) {
                    accumulated.append(text)
                    onDelta(accumulated.toString())
                }
            }

            val finalReply = accumulated.toString().trim()
            if (finalReply.isEmpty()) {
                Result.failure(IllegalStateException("VerdeAI returned an empty response. Please try again."))
            } else {
                Result.success(finalReply.take(16_000))
            }
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Could not reach Groq. Check your internet connection and try again."
                )
            )
        } finally {
            conn?.disconnect()
        }
    }

    private fun buildRequestBody(
        history: List<VerdeAiMessage>,
        model: VerdeAiModel,
    ): String {
        val messagesJson = JSONArray().apply {
            put(
                JSONObject().apply {
                    put("role", "system")
                    put("content", SYSTEM_PROMPT)
                }
            )
            history
                .filter { it.content.isNotBlank() && (it.role == "user" || it.role == "assistant") }
                .takeLast(MAX_CONTEXT_MESSAGES)
                .forEach { msg ->
                    put(
                        JSONObject().apply {
                            put("role", msg.role)
                            put("content", msg.content.take(8_000))
                        }
                    )
                }
        }

        return JSONObject().apply {
            put("model", model.id)
            put("messages", messagesJson)
            put("stream", true)
            put("temperature", 0.7)
            put("max_tokens", 1024)
        }.toString()
    }

    private fun parseErrorMessage(code: Int, body: String): String {
        val apiMsg = runCatching {
            JSONObject(body).optJSONObject("error")?.optString("message")?.trim()
        }.getOrNull().orEmpty()

        return when (code) {
            401 -> "Invalid Groq API key. Update GROQ_API_KEY in the AI Studio Secrets panel."
            403 -> "Access denied by Groq API. Check your key permissions."
            404 -> "verde-1.2 is temporarily unavailable. Please try again later."
            429 -> "Groq rate limit reached. Wait a few seconds and try again."
            else -> if (apiMsg.isNotBlank()) "Groq error ($code): $apiMsg" else "Groq request failed (HTTP $code)."
        }
    }
}
