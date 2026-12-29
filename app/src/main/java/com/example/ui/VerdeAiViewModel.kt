package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import android.graphics.BitmapFactory
import android.util.Base64
import com.example.data.MediaHelper
import com.example.data.VerdeAiClient
import com.example.data.VerdeAiMessage
import com.example.data.VerdeAiMode
import com.example.data.VerdeAiModel
import com.example.data.VerdeAiWatermark
import com.example.data.WorkersAiClient
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

class VerdeAiViewModel(
    context: Context,
    private val currentUserId: String,
    private val isAdmin: Boolean = false,
) : ViewModel() {
    private val appContext: Context = context.applicationContext
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        appContext.getString(R.string.firestore_database_id)
    )

    private val messagesCollection = db
        .collection("users")
        .document(currentUserId)
        .collection("ai_messages")

    private val usageCollection = db
        .collection("users")
        .document(currentUserId)
        .collection("ai_usage")

    private fun currentUtcDateKey(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return sdf.format(Date())
    }

    val dailyImageCount: StateFlow<Int> = usageCollection
        .document(currentUtcDateKey())
        .snapshots()
        .map { snap ->
            if (snap.exists()) (snap.getLong("imageGenCount") ?: 0L).toInt().coerceAtLeast(0) else 0
        }
        .catch { err ->
            Log.w(TAG, "ai_usage stream error", err)
            emit(0)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = 0,
        )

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

    private val _personalMemories = MutableStateFlow(
        VerdeAiClient.getPersonalMemories(appContext, currentUserId)
    )
    val personalMemories: StateFlow<List<String>> = _personalMemories.asStateFlow()

    private var activeJob: Job? = null
    private var lastSubmittedPrompt: String? = null
    private var lastSubmittedImageDataUrl: String? = null
    private var lastSubmittedImageGenPrompt: String? = null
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

    fun addMemory(fact: String) {
        _personalMemories.value = VerdeAiClient.addPersonalMemory(appContext, currentUserId, fact)
    }

    fun removeMemory(index: Int) {
        _personalMemories.value = VerdeAiClient.removePersonalMemory(appContext, currentUserId, index)
    }

    fun clearMemories() {
        VerdeAiClient.clearPersonalMemories(appContext, currentUserId)
        _personalMemories.value = emptyList()
    }

    fun sendPrompt(rawPrompt: String, imageUri: Uri? = null) {
        val model = VerdeAiModel.DEFAULT
        val mode = _activeMode.value
        val clean = rawPrompt.trim().take(4_000)
        if ((clean.isEmpty() && imageUri == null) || _isGenerating.value) return
        if (imageUri == null) {
            VerdeAiClient.extractImageGenPrompt(clean)?.let { imgPrompt ->
                generateImage(imgPrompt)
                return
            }
        }
        val promptForStorage = clean.ifBlank { "Analyze this image." }

        val now = System.currentTimeMillis()
        val dedupeKey = "${promptForStorage.lowercase()}_${imageUri?.toString().orEmpty()}"
        if (dedupeKey == lastSentKey && (now - lastSentAtMs) < SEND_DEBOUNCE_MS) return
        lastSentKey = dedupeKey
        lastSentAtMs = now

        // Guard synchronously BEFORE launching coroutine to prevent double-tap races
        _isGenerating.value = true
        _streamingReply.value = ""
        _errorMessage.value = null
        _followUpSuggestions.value = emptyList()
        lastSubmittedPrompt = promptForStorage
        lastSubmittedImageGenPrompt = null

        val userMsgId = "u_${now}_${UUID.randomUUID().toString().take(6)}"

        activeJob = viewModelScope.launch {
            try {
                val visionDataUrl = if (imageUri != null) {
                    MediaHelper.encodeUriToDataUrl(
                        context = appContext,
                        uri = imageUri,
                        maxBase64Len = 280_000,
                        maxDimPx = 1024,
                    )
                } else null
                if (imageUri != null && visionDataUrl == null) {
                    _errorMessage.value = "Could not process the selected image. Try another photo or screenshot."
                    return@launch
                }
                val thumbDataUrl = if (imageUri != null) {
                    MediaHelper.encodeUriToDataUrl(
                        context = appContext,
                        uri = imageUri,
                        maxBase64Len = 140_000,
                        maxDimPx = 640,
                    ) ?: visionDataUrl?.takeIf { it.length <= 220_000 }
                } else null
                lastSubmittedImageDataUrl = visionDataUrl

                val historySnapshot = messages.value.filterNot { it.id == userMsgId } + VerdeAiMessage(
                    id = userMsgId,
                    role = "user",
                    content = promptForStorage,
                    model = model.displayName,
                    imageDataUrl = thumbDataUrl,
                )

                val msgMap = buildMap<String, Any> {
                    put("role", "user")
                    put("content", promptForStorage)
                    put("model", model.displayName)
                    put("createdAt", FieldValue.serverTimestamp())
                    if (!thumbDataUrl.isNullOrBlank()) {
                        put("imageDataUrl", thumbDataUrl)
                    }
                }
                messagesCollection.document(userMsgId).set(msgMap).await()

                // Prefer streaming vision first to conserve Cloudflare Workers AI Neurons;
                // fall back to Workers AI vision (compact thumbnail) only if unavailable.
                val result = if (!visionDataUrl.isNullOrBlank() && !VerdeAiClient.isConfigured() && WorkersAiClient.isConfigured()) {
                    val compactForWorkers = thumbDataUrl ?: visionDataUrl
                    WorkersAiClient.analyzeImage(compactForWorkers, promptForStorage)
                        .onSuccess { partial -> _streamingReply.value = partial }
                } else {
                    val primary = VerdeAiClient.streamChatCompletion(
                        history = historySnapshot,
                        model = model,
                        mode = mode,
                        personalMemories = _personalMemories.value,
                        attachedImageDataUrl = visionDataUrl,
                        onDelta = { partial ->
                            _streamingReply.value = VerdeAiClient.stripFollowUpsFooterForDisplay(partial)
                        },
                    )
                    if (primary.isFailure && !visionDataUrl.isNullOrBlank() && WorkersAiClient.isConfigured()) {
                        val compactForWorkers = thumbDataUrl ?: visionDataUrl
                        WorkersAiClient.analyzeImage(compactForWorkers, promptForStorage)
                            .onSuccess { partial -> _streamingReply.value = partial }
                    } else {
                        primary
                    }
                }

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

    fun generateImage(rawPrompt: String, onLimitReached: () -> Unit = {}) {
        val cleanPrompt = rawPrompt.trim().replace(Regex("\\s+"), " ").take(WorkersAiClient.MAX_IMAGE_PROMPT_CHARS)
        if (cleanPrompt.isEmpty() || _isGenerating.value) return
        val now = System.currentTimeMillis()
        val dedupeKey = "img_${cleanPrompt.lowercase()}"
        if (dedupeKey == lastSentKey && (now - lastSentAtMs) < SEND_DEBOUNCE_MS) return
        lastSentKey = dedupeKey
        lastSentAtMs = now

        if (!isAdmin && dailyImageCount.value >= VerdeAiWatermark.DAILY_IMAGE_LIMIT) {
            _errorMessage.value = "You've reached your daily limit of 3 generated images. Resets at midnight UTC."
            onLimitReached()
            return
        }
        if (!WorkersAiClient.isConfigured()) {
            _errorMessage.value = "Image generation is temporarily unavailable right now."
            return
        }

        _isGenerating.value = true
        _streamingReply.value = "Generating your image..."
        _errorMessage.value = null
        _followUpSuggestions.value = emptyList()
        lastSubmittedImageGenPrompt = cleanPrompt

        val userMsgId = "u_img_${now}_${UUID.randomUUID().toString().take(6)}"
        val aiMsgId = "a_img_${now}_${UUID.randomUUID().toString().take(6)}"

        activeJob = viewModelScope.launch {
            try {
                // Pre-check quota in Firestore BEFORE calling Workers AI so exhausted users burn 0 Neurons
                val dateKey = currentUtcDateKey()
                val usageRef = usageCollection.document(dateKey)
                if (!isAdmin) {
                    val existingCount = runCatching {
                        val snap = usageRef.get().await()
                        if (snap.exists()) (snap.getLong("imageGenCount") ?: 0L).toInt() else 0
                    }.getOrDefault(dailyImageCount.value)
                    if (existingCount >= VerdeAiWatermark.DAILY_IMAGE_LIMIT) {
                        _errorMessage.value = "Daily limit reached (3 images per day). Resets at midnight UTC."
                        onLimitReached()
                        return@launch
                    }
                }

                // Save user prompt message first
                messagesCollection.document(userMsgId).set(
                    mapOf(
                        "role" to "user",
                        "content" to "Create image: $cleanPrompt",
                        "model" to VerdeAiModel.LABEL,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()

                val rawBytes = WorkersAiClient.generateImageBytes(cleanPrompt).getOrThrow()
                val dataUrl = withContext(Dispatchers.Default) {
                    val watermarkedBitmap = VerdeAiWatermark.applyBottomRightWatermark(rawBytes)
                        ?: throw IllegalStateException("Could not decode generated image.")
                    try {
                        VerdeAiWatermark.cacheFullResImage(appContext, aiMsgId, watermarkedBitmap)
                        VerdeAiWatermark.encodeDataUrlUnderLimit(watermarkedBitmap)
                    } finally {
                        watermarkedBitmap.recycle()
                    }
                }

                // Enforce & record daily image quota atomically in Firestore (exempt for admin)
                db.runTransaction { txn ->
                    val snap = txn.get(usageRef)
                    val current = if (snap.exists()) (snap.getLong("imageGenCount") ?: 0L).toInt() else 0
                    if (!isAdmin && current >= VerdeAiWatermark.DAILY_IMAGE_LIMIT) {
                        throw IllegalStateException("Daily limit reached (3 images per day). Resets at midnight UTC.")
                    }
                    txn.set(
                        usageRef,
                        mapOf(
                            "dateKey" to dateKey,
                            "imageGenCount" to (current + 1),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }.await()

                _streamingReply.value = null
                messagesCollection.document(aiMsgId).set(
                    mapOf(
                        "role" to "assistant",
                        "content" to "Generated image: \"$cleanPrompt\"",
                        "model" to VerdeAiModel.LABEL,
                        "imageDataUrl" to dataUrl,
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                lastSentKey = null
                _errorMessage.value = e.localizedMessage ?: "Could not generate image right now."
            } finally {
                _streamingReply.value = null
                _isGenerating.value = false
                activeJob = null
            }
        }
    }

    fun saveGeneratedImageToGallery(imageDataUrl: String, onDone: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = runCatching {
                val base64 = imageDataUrl.substringAfter("base64,", "")
                require(base64.isNotEmpty()) { "Invalid image data" }
                val bytes = Base64.decode(base64, Base64.DEFAULT)
                val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    ?: throw IllegalStateException("Could not decode image.")
                try {
                    VerdeAiWatermark.saveBitmapToGallery(appContext, bitmap).getOrThrow()
                } finally {
                    bitmap.recycle()
                }
                Unit
            }
            onDone(res)
        }
    }

    fun stopGenerating() {
        activeJob?.cancel()
    }

    fun retryLast() {
        lastSubmittedImageGenPrompt?.let { imgPrompt ->
            if (!_isGenerating.value) {
                lastSentKey = null
                generateImage(imgPrompt)
            }
            return
        }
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
                    personalMemories = _personalMemories.value,
                    attachedImageDataUrl = lastSubmittedImageDataUrl ?: historySnapshot.lastOrNull { it.isUser }?.imageDataUrl,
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
                    personalMemories = _personalMemories.value,
                    attachedImageDataUrl = trimmedHistory.lastOrNull { it.isUser }?.imageDataUrl,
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
        lastSubmittedImageGenPrompt = null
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
