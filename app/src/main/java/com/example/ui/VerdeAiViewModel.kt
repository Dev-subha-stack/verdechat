package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.VerdeAiClient
import com.example.data.VerdeAiMessage
import com.example.data.VerdeAiMode
import com.example.data.VerdeAiModel
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID

class VerdeAiViewModel(
    context: Context,
    private val currentUserId: String,
) : ViewModel() {
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )

    private val messagesCollection = db
        .collection("users")
        .document(currentUserId)
        .collection("ai_messages")

    private val _activeMode = MutableStateFlow(VerdeAiMode.BALANCED)
    val activeMode: StateFlow<VerdeAiMode> = _activeMode.asStateFlow()

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _followUpSuggestions = MutableStateFlow<List<String>>(emptyList())
    val followUpSuggestions: StateFlow<List<String>> = _followUpSuggestions.asStateFlow()

    private var activeJob: Job? = null
    private var lastSubmittedPrompt: String? = null
    private var lastSentKey: String? = null
    private var lastSentAtMs: Long = 0L

    val messages: StateFlow<List<VerdeAiMessage>> = messagesCollection
        .orderBy("createdAt", Query.Direction.ASCENDING)
        .limitToLast(MAX_LOADED_MESSAGES)
        .snapshots()
        .map { snap ->
            snap.documents.mapNotNull { doc ->
                runCatching { doc.toObject(VerdeAiMessage::class.java) }.getOrNull()
            }
        }
        .catch { err ->
            Log.w(TAG, "ai_messages stream error", err)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList(),
        )

    fun setMode(mode: VerdeAiMode) {
        _activeMode.value = mode
    }

    fun sendPrompt(rawPrompt: String) {
        val model = VerdeAiModel.DEFAULT
        val mode = _activeMode.value
        val clean = rawPrompt.trim().take(4_000)
        if (clean.isEmpty() || _isGenerating.value) return

        val now = System.currentTimeMillis()
        val dedupeKey = clean.lowercase()
        if (dedupeKey == lastSentKey && (now - lastSentAtMs) < SEND_DEBOUNCE_MS) return
        lastSentKey = dedupeKey
        lastSentAtMs = now

        // Guard synchronously BEFORE launching coroutine to prevent double-tap races
        _isGenerating.value = true
        _streamingReply.value = ""
        _errorMessage.value = null
        _followUpSuggestions.value = emptyList()
        lastSubmittedPrompt = clean

        val userMsgId = "u_${now}_${UUID.randomUUID().toString().take(6)}"
        val historySnapshot = messages.value.filterNot { it.id == userMsgId } + VerdeAiMessage(
            id = userMsgId,
            role = "user",
            content = clean,
            model = model.displayName,
        )

        activeJob = viewModelScope.launch {
            try {
                messagesCollection.document(userMsgId).set(
                    mapOf(
                        "role" to "user",
                        "content" to clean,
                        "model" to model.displayName,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()

                val result = VerdeAiClient.streamChatCompletion(
                    history = historySnapshot,
                    model = model,
                    mode = mode,
                    onDelta = { partial ->
                        _streamingReply.value = VerdeAiClient.stripFollowUpsFooterForDisplay(partial)
                    },
                )

                result
                    .onSuccess { rawReply ->
                        val (cleanReply, followUps) = VerdeAiClient.parseFollowUpsFooter(rawReply)
                        val bodyToSave = cleanReply.ifBlank { rawReply.trim() }
                        // Clear streaming bubble BEFORE persisting to avoid duplicate-reply flash
                        _streamingReply.value = null
                        persistAssistantMessage(bodyToSave, model)
                        if (followUps.isNotEmpty()) {
                            _followUpSuggestions.value = followUps
                        }
                    }
                    .onFailure { err ->
                        _errorMessage.value = err.localizedMessage ?: "VerdeAI could not respond."
                    }
            } catch (ce: CancellationException) {
                val partial = _streamingReply.value
                    ?.let { VerdeAiClient.stripFollowUpsFooterForDisplay(it) }
                    ?.trim()
                    .orEmpty()
                _streamingReply.value = null
                if (partial.isNotEmpty()) {
                    runCatching { persistAssistantMessage(partial, model) }
                }
                throw ce
            } catch (e: Exception) {
                _errorMessage.value = e.localizedMessage ?: "VerdeAI could not respond."
            } finally {
                _streamingReply.value = null
                _isGenerating.value = false
                activeJob = null
            }
        }
    }

    fun stopGenerating() {
        activeJob?.cancel()
    }

    fun retryLast() {
        val model = VerdeAiModel.DEFAULT
        val mode = _activeMode.value
        val prompt = lastSubmittedPrompt ?: messages.value.lastOrNull { it.isUser }?.content ?: return
        if (_isGenerating.value) return

        // Guard synchronously BEFORE launching coroutine to prevent duplicate requests
        _isGenerating.value = true
        _streamingReply.value = ""
        _errorMessage.value = null
        _followUpSuggestions.value = emptyList()
        val historySnapshot = messages.value

        activeJob = viewModelScope.launch {
            try {
                val result = VerdeAiClient.streamChatCompletion(
                    history = historySnapshot.ifEmpty {
                        listOf(VerdeAiMessage(role = "user", content = prompt, model = model.displayName))
                    },
                    model = model,
                    mode = mode,
                    onDelta = { partial ->
                        _streamingReply.value = VerdeAiClient.stripFollowUpsFooterForDisplay(partial)
                    },
                )
                result
                    .onSuccess { rawReply ->
                        val (cleanReply, followUps) = VerdeAiClient.parseFollowUpsFooter(rawReply)
                        val bodyToSave = cleanReply.ifBlank { rawReply.trim() }
                        _streamingReply.value = null
                        persistAssistantMessage(bodyToSave, model)
                        if (followUps.isNotEmpty()) {
                            _followUpSuggestions.value = followUps
                        }
                    }
                    .onFailure { err ->
                        _errorMessage.value = err.localizedMessage ?: "VerdeAI could not respond."
                    }
            } catch (ce: CancellationException) {
                val partial = _streamingReply.value
                    ?.let { VerdeAiClient.stripFollowUpsFooterForDisplay(it) }
                    ?.trim()
                    .orEmpty()
                _streamingReply.value = null
                if (partial.isNotEmpty()) {
                    runCatching { persistAssistantMessage(partial, model) }
                }
                throw ce
            } finally {
                _streamingReply.value = null
                _isGenerating.value = false
                activeJob = null
            }
        }
    }

    fun regenerateLast() {
        val model = VerdeAiModel.DEFAULT
        val mode = _activeMode.value
        if (_isGenerating.value) return
        val list = messages.value
        val lastMsg = list.lastOrNull() ?: return
        if (list.none { it.isUser }) return

        // Guard synchronously BEFORE launching coroutine to prevent duplicate requests
        _isGenerating.value = true
        _streamingReply.value = ""
        _errorMessage.value = null
        _followUpSuggestions.value = emptyList()

        activeJob = viewModelScope.launch {
            try {
                val trimmedHistory = if (!lastMsg.isUser && lastMsg.id.isNotBlank()) {
                    runCatching { messagesCollection.document(lastMsg.id).delete().await() }
                    list.dropLast(1)
                } else {
                    list
                }
                val result = VerdeAiClient.streamChatCompletion(
                    history = trimmedHistory,
                    model = model,
                    mode = mode,
                    onDelta = { partial ->
                        _streamingReply.value = VerdeAiClient.stripFollowUpsFooterForDisplay(partial)
                    },
                )
                result
                    .onSuccess { rawReply ->
                        val (cleanReply, followUps) = VerdeAiClient.parseFollowUpsFooter(rawReply)
                        val bodyToSave = cleanReply.ifBlank { rawReply.trim() }
                        _streamingReply.value = null
                        persistAssistantMessage(bodyToSave, model)
                        if (followUps.isNotEmpty()) {
                            _followUpSuggestions.value = followUps
                        }
                    }
                    .onFailure { err ->
                        _errorMessage.value = err.localizedMessage ?: "VerdeAI could not regenerate."
                    }
            } catch (ce: CancellationException) {
                val partial = _streamingReply.value
                    ?.let { VerdeAiClient.stripFollowUpsFooterForDisplay(it) }
                    ?.trim()
                    .orEmpty()
                _streamingReply.value = null
                if (partial.isNotEmpty()) {
                    runCatching { persistAssistantMessage(partial, model) }
                }
                throw ce
            } finally {
                _streamingReply.value = null
                _isGenerating.value = false
                activeJob = null
            }
        }
    }

    fun clearConversation(onDone: () -> Unit = {}) {
        stopGenerating()
        _followUpSuggestions.value = emptyList()
        _errorMessage.value = null
        lastSubmittedPrompt = null
        lastSentKey = null
        lastSentAtMs = 0L

        viewModelScope.launch {
            try {
                val snap = messagesCollection.limit(400).get().await()
                if (!snap.isEmpty) {
                    val batch = db.batch()
                    snap.documents.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed clearing VerdeAI conversation", e)
                _errorMessage.value = "Could not clear conversation."
            } finally {
                onDone()
            }
        }
    }

    fun dismissError() {
        _errorMessage.value = null
    }

    private suspend fun persistAssistantMessage(
        reply: String,
        model: VerdeAiModel,
    ) {
        val aiMsgId = "a_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val cleanReply = reply.take(16_000)
        messagesCollection.document(aiMsgId).set(
            mapOf(
                "role" to "assistant",
                "content" to cleanReply,
                "model" to model.displayName,
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    companion object {
        private const val TAG = "VerdeAiVM"
        private const val MAX_LOADED_MESSAGES = 120L
        private const val SEND_DEBOUNCE_MS = 2_000L
    }
}
