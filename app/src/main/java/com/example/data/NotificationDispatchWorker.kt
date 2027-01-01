package com.example.data

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

/**
 * One-time persistent WorkManager job that notifies the Cloudflare Worker after a Firestore
 * message write or call state change succeeds. Uses exponential backoff for transient network
 * outages and idempotency keys on the Worker so retries never send duplicate notifications.
 *
 * Strictly event-driven — never scheduled as a periodic polling job.
 */
class NotificationDispatchWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        if (!NotificationApiClient.isConfigured()) {
            return Result.success()
        }
        if (runAttemptCount >= MAX_ATTEMPTS) {
            Log.w(TAG, "Exceeded max notify retry attempts; dropping job")
            return Result.failure()
        }

        if (FirebaseApp.getApps(applicationContext).isEmpty()) {
            FirebaseApp.initializeApp(applicationContext)
        }
        val user = Firebase.auth.currentUser
        if (user == null) {
            return Result.failure()
        }

        val forceRefresh = runAttemptCount > 0
        val idToken = runCatching {
            user.getIdToken(forceRefresh).await().token.orEmpty()
        }.getOrElse {
            return if (runAttemptCount + 1 < MAX_ATTEMPTS) Result.retry() else Result.failure()
        }
        if (idToken.isBlank()) {
            return if (runAttemptCount + 1 < MAX_ATTEMPTS) Result.retry() else Result.failure()
        }

        val type = inputData.getString(KEY_TYPE).orEmpty()
        val apiResult = when (type) {
            TYPE_MESSAGE -> {
                val conversationId = inputData.getString(KEY_CONVERSATION_ID).orEmpty()
                val messageId = inputData.getString(KEY_MESSAGE_ID).orEmpty()
                if (conversationId.isBlank() || messageId.isBlank()) {
                    return Result.failure()
                }
                NotificationApiClient.notifyMessage(idToken, conversationId, messageId)
            }
            TYPE_CALL_START, TYPE_CALL_END -> {
                val sessionId = inputData.getString(KEY_SESSION_ID).orEmpty()
                if (sessionId.isBlank()) {
                    return Result.failure()
                }
                NotificationApiClient.notifyCallEvent(idToken, type, sessionId)
            }
            else -> return Result.failure()
        }

        return when (apiResult) {
            is NotifyApiResult.Success -> Result.success()
            is NotifyApiResult.RetryableError -> {
                if (runAttemptCount + 1 < MAX_ATTEMPTS) Result.retry() else Result.failure()
            }
            is NotifyApiResult.PermanentError -> Result.failure()
        }
    }

    companion object {
        private const val TAG = "NotifyDispatchWorker"
        private const val MAX_ATTEMPTS = 5

        const val KEY_TYPE = "type"
        const val KEY_CONVERSATION_ID = "conversation_id"
        const val KEY_MESSAGE_ID = "message_id"
        const val KEY_SESSION_ID = "session_id"

        const val TYPE_MESSAGE = "message"
        const val TYPE_CALL_START = "call_start"
        const val TYPE_CALL_END = "call_end"
    }
}

/**
 * Non-blocking scheduler for persistent one-time push notification jobs.
 */
object NotificationWorkScheduler {
    private const val TAG = "NotifyWorkScheduler"

    fun enqueueMessageNotify(
        context: Context?,
        conversationId: String,
        messageId: String,
    ) {
        val appContext = context?.applicationContext ?: return
        if (!NotificationApiClient.isConfigured()) return
        if (conversationId.isBlank() || messageId.isBlank()) return

        val data = workDataOf(
            NotificationDispatchWorker.KEY_TYPE to NotificationDispatchWorker.TYPE_MESSAGE,
            NotificationDispatchWorker.KEY_CONVERSATION_ID to conversationId,
            NotificationDispatchWorker.KEY_MESSAGE_ID to messageId,
        )
        enqueueUnique(appContext, "notify_msg_${conversationId}_$messageId", data)
    }

    fun enqueueCallNotify(
        context: Context?,
        eventType: String,
        sessionId: String,
    ) {
        val appContext = context?.applicationContext ?: return
        if (!NotificationApiClient.isConfigured()) return
        if (sessionId.isBlank()) return

        val data = workDataOf(
            NotificationDispatchWorker.KEY_TYPE to eventType,
            NotificationDispatchWorker.KEY_SESSION_ID to sessionId,
        )
        enqueueUnique(appContext, "notify_call_${eventType}_$sessionId", data)
    }

    private fun enqueueUnique(
        appContext: Context,
        uniqueWorkName: String,
        data: androidx.work.Data,
    ) {
        runCatching {
            val request = OneTimeWorkRequestBuilder<NotificationDispatchWorker>()
                .setInputData(data)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10L, TimeUnit.SECONDS)
                .build()

            WorkManager.getInstance(appContext).enqueueUniqueWork(
                uniqueWorkName,
                ExistingWorkPolicy.KEEP,
                request,
            )
        }.onFailure { err ->
            Log.w(TAG, "Unable to enqueue notify job: ${err.javaClass.simpleName}")
        }
    }
}
