package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.VerdeAiClient
import com.example.data.VerdeAiMessage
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

    private val aiCollection = db.collection("users")
        .document(currentUserId)
        .collection("ai_messages")

    val messages: StateFlow<List<VerdeAiMessage>> = aiCollection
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

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private var activeJob: Job? = null
    private var lastSubmittedPrompt: String? = null

    fun sendPrompt(rawPrompt: String) {
        val model = VerdeAiModel.DEFAULT
        val clean = rawPrompt.trim().take(8_000)
        if (clean.isEmpty() || _isGenerating.value) return
        _errorMessage.value = null
        lastSubmittedPrompt = clean

        val userMsgId = "u_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val historySnapshot = messages.value + VerdeAiMessage(
            id = userMsgId,
            role = "user",
            content = clean,
            model = model.displayName,
        )

        activeJob = viewModelScope.launch {
            _isGenerating.value = true
            _streamingReply.value = ""
            try {
                // Save user message to owner-only Firestore subcollection
                aiCollection.document(userMsgId).set(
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
                    onDelta = { partial ->
                        _streamingReply.value = partial
                    },
                )

                result
                    .onSuccess { reply ->
                        persistAssistantMessage(reply, model)
                    }
                    .onFailure { err ->
                        _errorMessage.value = err.localizedMessage ?: "VerdeAI could not respond."
                    }
            } catch (ce: CancellationException) {
                val partial = _streamingReply.value?.trim().orEmpty()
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
        val prompt = lastSubmittedPrompt ?: messages.value.lastOrNull { it.isUser }?.content ?: return
        if (_isGenerating.value) return
        _errorMessage.value = null
        viewModelScope.launch {
            val historySnapshot = messages.value
            _isGenerating.value = true
            _streamingReply.value = ""
            try {
                val result = VerdeAiClient.streamChatCompletion(
                    history = historySnapshot.ifEmpty {
                        listOf(VerdeAiMessage(role = "user", content = prompt, model = model.displayName))
                    },
                    model = model,
                    onDelta = { partial -> _streamingReply.value = partial },
                )
                result
                    .onSuccess { reply -> persistAssistantMessage(reply, model) }
                    .onFailure { err -> _errorMessage.value = err.localizedMessage ?: "VerdeAI could not respond." }
            } catch (ce: CancellationException) {
                val partial = _streamingReply.value?.trim().orEmpty()
                if (partial.isNotEmpty()) {
                    runCatching { persistAssistantMessage(partial, model) }
                }
                throw ce
            } finally {
                _streamingReply.value = null
                _isGenerating.value = false
                activeJob = null
            }
        }.also { activeJob = it }
    }

    fun regenerateLast() {
        val model = VerdeAiModel.DEFAULT
        if (_isGenerating.value) return
        val list = messages.value
        val lastMsg = list.lastOrNull() ?: return
        if (list.none { it.isUser }) return

        activeJob = viewModelScope.launch {
            _errorMessage.value = null
            _isGenerating.value = true
            _streamingReply.value = ""
            try {
                val trimmedHistory = if (!lastMsg.isUser && lastMsg.id.isNotBlank()) {
                    runCatching { aiCollection.document(lastMsg.id).delete().await() }
                    list.dropLast(1)
                } else {
                    list
                }
                val result = VerdeAiClient.streamChatCompletion(
                    history = trimmedHistory,
                    model = model,
                    onDelta = { partial -> _streamingReply.value = partial },
                )
                result
                    .onSuccess { reply -> persistAssistantMessage(reply, model) }
                    .onFailure { err -> _errorMessage.value = err.localizedMessage ?: "VerdeAI could not regenerate." }
            } catch (ce: CancellationException) {
                val partial = _streamingReply.value?.trim().orEmpty()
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
        _errorMessage.value = null
        viewModelScope.launch {
            try {
                val snap = aiCollection.limit(400).get().await()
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

    private suspend fun persistAssistantMessage(reply: String, model: VerdeAiModel) {
        val aiMsgId = "a_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        aiCollection.document(aiMsgId).set(
            mapOf(
                "role" to "assistant",
                "content" to reply.take(16_000),
                "model" to model.displayName,
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
    }

    private companion object {
        const val TAG = "VerdeAiVM"
        const val MAX_LOADED_MESSAGES = 120L
    }
}
