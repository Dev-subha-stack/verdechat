package com.example.data

import android.net.Uri
import androidx.compose.runtime.Immutable

enum class MediaUploadStatus {
    UPLOADING,
    FAILED,
}

@Immutable
data class MediaPreviewDraft(
    val id: String,
    val uri: Uri,
    val isVideo: Boolean,
    val caption: String = "",
)

@Immutable
data class PendingMediaUpload(
    val id: String,
    val chatId: String,
    val uri: Uri,
    val messageType: MessageType,
    val caption: String,
    val displayName: String,
    val sizeBytes: Long = 0L,
    val durationSec: Long? = null,
    val waveform: List<Long>? = null,
    val replyTo: ChatMessage? = null,
    val isHd: Boolean = false,
    val progress: Float = 0.04f,
    val status: MediaUploadStatus = MediaUploadStatus.UPLOADING,
    val errorMessage: String? = null,
    val committedMessageId: String? = null,
    val createdAtMs: Long = System.currentTimeMillis(),
)
