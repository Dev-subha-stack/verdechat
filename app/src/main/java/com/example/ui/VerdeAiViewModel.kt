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
import com.example.data.VerdeAiThread
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class VerdeAiViewModel(
    context: Context,
    private val currentUserId: String,
) : ViewModel() {
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )

    private val userDoc = db.collection("users").document(currentUserId)
    private val threadsCollection = userDoc.collection("ai_threads")
    private val legacyCollection = userDoc.collection("ai_messages")

    private val _activeThreadId = MutableStateFlow<String?>(null)
    val activeThreadId: StateFlow<String?> = _activeThreadId.asStateFlow()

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
    private var initializedDefaultThread = false

    private val cloudThreads: StateFlow<List<VerdeAiThread>> = threadsCollection
        .orderBy("updatedAt", Query.Direction.DESCENDING)
        .limit(MAX_THREADS)
        .snapshots()
        .map { snap ->
            snap.documents.mapNotNull { doc ->
                runCatching { doc.toObject(VerdeAiThread::class.java) }.getOrNull()
            }
        }
        .catch { err ->
            Log.w(TAG, "ai_threads stream error", err)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList(),
        )

    private val legacyMessages: StateFlow<List<VerdeAiMessage>> = legacyCollection
        .orderBy("createdAt", Query.Direction.ASCENDING)
        .limitToLast(MAX_LOADED_MESSAGES)
        .snapshots()
        .map { snap ->
            snap.documents.mapNotNull { doc ->
                runCatching { doc.toObject(VerdeAiMessage::class.java) }.getOrNull()
            }
        }
        .catch { err ->
            Log.w(TAG, "legacy ai_messages stream error", err)
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList(),
        )

    val threads: StateFlow<List<VerdeAiThread>> = combine(cloudThreads, legacyMessages) { list, legacy ->
        val legacyEntry = if (legacy.isNotEmpty()) {
            val lastLegacy = legacy.last()
            listOf(
                VerdeAiThread(
                    id = LEGACY_THREAD_ID,
                    title = "Previous chat",
                    mode = VerdeAiMode.BALANCED.id,
                    lastMessagePreview = lastLegacy.content.replace('\n', ' ').take(90),
                    messageCount = legacy.size.toLong(),
                    createdAt = legacy.first().createdAt,
                    updatedAt = lastLegacy.createdAt,
                    isLegacy = true,
                )
            )
        } else {
            emptyList()
        }
        list + legacyEntry
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = emptyList(),
    )

    val messages: StateFlow<List<VerdeAiMessage>> = _activeThreadId
        .flatMapLatest { threadId ->
            when (threadId) {
                null -> flowOf(emptyList())
                LEGACY_THREAD_ID -> legacyMessages
                else -> messagesCollection(threadId)
                    .orderBy("createdAt", Query.Direction.ASCENDING)
                    .limitToLast(MAX_LOADED_MESSAGES)
                    .snapshots()
                    .map { snap ->
                        snap.documents.mapNotNull { doc ->
                            runCatching { doc.toObject(VerdeAiMessage::class.java) }.getOrNull()
                        }
                    }
                    .catch { err ->
                        Log.w(TAG, "thread messages stream error", err)
                        emit(emptyList())
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList(),
        )

    init {
        // Select the most recent existing thread once on first load (keeps history handy)
        viewModelScope.launch {
            threads.collect { list ->
                if (!initializedDefaultThread && list.isNotEmpty()) {
                    initializedDefaultThread = true
                    if (_activeThreadId.value == null) {
                        val first = list.first()
                        _activeThreadId.value = first.id
                        _activeMode.value = first.modeEnum
                    }
                }
            }
        }
    }

    private fun messagesCollection(threadId: String) =
        if (threadId == LEGACY_THREAD_ID) legacyCollection
        else threadsCollection.document(threadId).collection("messages")

    fun startNewChat() {
        stopGenerating()
        initializedDefaultThread = true
        _activeThreadId.value = null
        _followUpSuggestions.value = emptyList()
        _errorMessage.value = null
        lastSubmittedPrompt = null
        lastSentKey = null
        lastSentAtMs = 0L
    }

    fun selectThread(thread: VerdeAiThread) {
        if (_activeThreadId.value == thread.id) return
        stopGenerating()
        initializedDefaultThread = true
        _activeThreadId.value = thread.id
        _activeMode.value = thread.modeEnum
        _followUpSuggestions.value = emptyList()
        _errorMessage.value = null
        lastSubmittedPrompt = null
        lastSentKey = null
        lastSentAtMs = 0L
    }

    fun setMode(mode: VerdeAiMode) {
        if (_activeMode.value == mode) return
        _activeMode.value = mode
        val tid = _activeThreadId.value
        if (tid != null && tid != LEGACY_THREAD_ID) {
            viewModelScope.launch {
                runCatching {
                    threadsCollection.document(tid).update(
                        mapOf(
                            "mode" to mode.id,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }
        }
    }

    fun renameThread(threadId: String, newTitle: String, onDone: () -> Unit = {}) {
        val clean = newTitle.trim().take(80)
        if (clean.isEmpty() || threadId == LEGACY_THREAD_ID) return
        viewModelScope.launch {
            runCatching {
                threadsCollection.document(threadId).update(
                    mapOf(
                        "title" to clean,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }.onFailure { err ->
                Log.w(TAG, "Failed renaming VerdeAI thread", err)
                _errorMessage.value = "Could not rename chat."
            }
            onDone()
        }
    }

    fun deleteThread(threadId: String, onDone: () -> Unit = {}) {
        if (_activeThreadId.value == threadId) {
            stopGenerating()
            _followUpSuggestions.value = emptyList()
            _activeThreadId.value = null
        }
        viewModelScope.launch {
            try {
                val targetCol = messagesCollection(threadId)
                val snap = targetCol.limit(400).get().await()
                if (!snap.isEmpty) {
                    val batch = db.batch()
                    snap.documents.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
                if (threadId != LEGACY_THREAD_ID) {
                    threadsCollection.document(threadId).delete().await()
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed deleting VerdeAI thread", e)
                _errorMessage.value = "Could not delete chat."
            } finally {
                onDone()
            }
        }
    }

    fun sendPrompt(rawPrompt: String) {
        val model = VerdeAiModel.DEFAULT
        val mode = _activeMode.value
        val clean = rawPrompt.trim().take(4_000)
        if (clean.isEmpty() || _isGenerating.value) return

        val existingThreadId = _activeThreadId.value
        val now = System.currentTimeMillis()
        val dedupeKey = "${existingThreadId ?: "new"}|${clean.lowercase()}"
        if (dedupeKey == lastSentKey && (now - lastSentAtMs) < SEND_DEBOUNCE_MS) return
        lastSentKey = dedupeKey
        lastSentAtMs = now

        // Guard synchronously BEFORE launching coroutine to prevent double-tap races
        _isGenerating.value = true
        _streamingReply.value = ""
        _errorMessage.value = null
        _followUpSuggestions.value = emptyList()
        lastSubmittedPrompt = clean
        initializedDefaultThread = true

        val userMsgId = "u_${now}_${UUID.randomUUID().toString().take(6)}"
        val isBrandNewThread = existingThreadId == null
        val targetThreadId = existingThreadId ?: "t_${now}_${UUID.randomUUID().toString().take(6)}"

        val baseHistory = if (isBrandNewThread) emptyList() else messages.value.filterNot { it.id == userMsgId }
        val historySnapshot = baseHistory + VerdeAiMessage(
            id = userMsgId,
            role = "user",
            content = clean,
            model = model.displayName,
        )

        activeJob = viewModelScope.launch {
            try {
                if (isBrandNewThread) {
                    val initialTitle = VerdeAiClient.fallbackTitleFromPrompt(clean)
                    threadsCollection.document(targetThreadId).set(
                        mapOf(
                            "title" to initialTitle,
                            "mode" to mode.id,
                            "lastMessagePreview" to clean.replace('\n', ' ').take(120),
                            "messageCount" to 1L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                    _activeThreadId.value = targetThreadId
                }

                // Persist user message
                messagesCollection(targetThreadId).document(userMsgId).set(
                    mapOf(
                        "role" to "user",
                        "content" to clean,
                        "model" to model.displayName,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()

                if (!isBrandNewThread && targetThreadId != LEGACY_THREAD_ID) {
                    val newCount = historySnapshot.size.toLong().coerceIn(1L, 10_000L)
                    runCatching {
                        threadsCollection.document(targetThreadId).update(
                            mapOf(
                                "mode" to mode.id,
                                "lastMessagePreview" to clean.replace('\n', ' ').take(120),
                                "messageCount" to newCount,
                                "updatedAt" to FieldValue.serverTimestamp(),
                            )
                        ).await()
                    }
                }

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
                        persistAssistantMessage(targetThreadId, bodyToSave, model, historySnapshot.size + 1L)
                        if (_activeThreadId.value == targetThreadId && followUps.isNotEmpty()) {
                            _followUpSuggestions.value = followUps
                        }
                    }
                    .onFailure { err ->
                        _errorMessage.value = err.localizedMessage ?: "VerdeAI could not respond."
                    }
            } catch (ce: CancellationException) {
                val partial = _streamingReply.value?.let { VerdeAiClient.stripFollowUpsFooterForDisplay(it) }?.trim().orEmpty()
                _streamingReply.value = null
                if (partial.isNotEmpty()) {
                    runCatching { persistAssistantMessage(targetThreadId, partial, model, historySnapshot.size + 1L) }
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
        val threadId = _activeThreadId.value ?: return
        val prompt = lastSubmittedPrompt ?: messages.value.lastOrNull { it.isUser }?.content ?: return
        if (_isGenerating.value) return
        // Set flags synchronously BEFORE launching to prevent duplicate requests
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
                        persistAssistantMessage(threadId, bodyToSave, model, historySnapshot.size + 1L)
                        if (_activeThreadId.value == threadId && followUps.isNotEmpty()) {
                            _followUpSuggestions.value = followUps
                        }
                    }
                    .onFailure { err -> _errorMessage.value = err.localizedMessage ?: "VerdeAI could not respond." }
            } catch (ce: CancellationException) {
                val partial = _streamingReply.value?.let { VerdeAiClient.stripFollowUpsFooterForDisplay(it) }?.trim().orEmpty()
                _streamingReply.value = null
                if (partial.isNotEmpty()) {
                    runCatching { persistAssistantMessage(threadId, partial, model, historySnapshot.size + 1L) }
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
        val threadId = _activeThreadId.value ?: return
        if (_isGenerating.value) return
        val list = messages.value
        val lastMsg = list.lastOrNull() ?: return
        if (list.none { it.isUser }) return

        // Set flags synchronously BEFORE launching to prevent duplicate requests
        _isGenerating.value = true
        _streamingReply.value = ""
        _errorMessage.value = null
        _followUpSuggestions.value = emptyList()

        activeJob = viewModelScope.launch {
            try {
                val trimmedHistory = if (!lastMsg.isUser && lastMsg.id.isNotBlank()) {
                    runCatching { messagesCollection(threadId).document(lastMsg.id).delete().await() }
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
                        persistAssistantMessage(threadId, bodyToSave, model, trimmedHistory.size + 1L)
                        if (_activeThreadId.value == threadId && followUps.isNotEmpty()) {
                            _followUpSuggestions.value = followUps
                        }
                    }
                    .onFailure { err -> _errorMessage.value = err.localizedMessage ?: "VerdeAI could not regenerate." }
            } catch (ce: CancellationException) {
                val partial = _streamingReply.value?.let { VerdeAiClient.stripFollowUpsFooterForDisplay(it) }?.trim().orEmpty()
                _streamingReply.value = null
                if (partial.isNotEmpty()) {
                    runCatching { persistAssistantMessage(threadId, partial, model, list.size.toLong()) }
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
        val tid = _activeThreadId.value
        if (tid == null) {
            onDone()
            return
        }
        deleteThread(tid, onDone)
    }

    fun dismissError() {
        _errorMessage.value = null
    }

    private suspend fun persistAssistantMessage(
        threadId: String,
        reply: String,
        model: VerdeAiModel,
        totalCount: Long,
    ) {
        val aiMsgId = "a_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val cleanReply = reply.take(16_000)
        messagesCollection(threadId).document(aiMsgId).set(
            mapOf(
                "role" to "assistant",
                "content" to cleanReply,
                "model" to model.displayName,
                "createdAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        if (threadId != LEGACY_THREAD_ID) {
            val preview = cleanReply
                .replace(Regex("""[#*_`>~]"""), "")
                .replace('\n', ' ')
                .replace(Regex("""\s+"""), " ")
                .trim()
                .take(120)
            runCatching {
                threadsCollection.document(threadId).update(
                    mapOf(
                        "lastMessagePreview" to preview,
                        "messageCount" to totalCount.coerceIn(1L, 10_000L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
        }
    }

    companion object {
        const val LEGACY_THREAD_ID = "__legacy_ai_messages__"
        private const val TAG = "VerdeAiVM"
        private const val MAX_LOADED_MESSAGES = 120L
        private const val MAX_THREADS = 50L
        private const val SEND_DEBOUNCE_MS = 2_000L
    }
}
