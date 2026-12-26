package com.example.data

import android.content.Context
import android.os.Build
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.security.MessageDigest

/**
 * Manages per-device FCM registration tokens in the owner-only Firestore subcollection:
 *   users/{uid}/fcm_tokens/{tokenHash}
 *
 * Hashing the token into a deterministic document ID guarantees idempotent refreshes,
 * multi-device support, and compliance with Firestore document ID validation rules.
 */
object FcmTokenManager {
    private const val TAG = "FcmTokenManager"
    private const val PREFS_NAME = "verdechat_fcm_prefs"
    private const val KEY_LAST_TOKEN_PREFIX = "last_token_"
    private const val KEY_LAST_TOKEN_ID_PREFIX = "last_token_id_"

    fun tokenDocId(token: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(token.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(40)
    }

    private fun getDb(context: Context): FirebaseFirestore {
        val appContext = context.applicationContext
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseApp.initializeApp(appContext)
        }
        return FirebaseFirestore.getInstance(appContext.getString(R.string.firestore_database_id))
    }

    suspend fun syncCurrentToken(context: Context, uid: String): Result<String> = withContext(Dispatchers.IO) {
        if (uid.isBlank()) return@withContext Result.failure(IllegalArgumentException("UID is blank"))
        try {
            val token = FirebaseMessaging.getInstance().token.await().trim()
            if (token.isEmpty()) {
                return@withContext Result.failure(IllegalStateException("Empty FCM token"))
            }
            registerToken(context, uid, token)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w(TAG, "Unable to fetch FCM token: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun registerToken(context: Context, uid: String, token: String): Result<String> =
        withContext(Dispatchers.IO) {
            val cleanToken = token.trim()
            if (uid.isBlank() || cleanToken.isEmpty()) {
                return@withContext Result.failure(IllegalArgumentException("UID or token is blank"))
            }
            try {
                val appContext = context.applicationContext
                val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val previousTokenId = prefs.getString(KEY_LAST_TOKEN_ID_PREFIX + uid, null)
                val newTokenId = tokenDocId(cleanToken)
                val db = getDb(appContext)
                val tokensCol = db.collection("users").document(uid).collection("fcm_tokens")

                // Remove rotated token doc for this same device if it changed
                if (!previousTokenId.isNullOrBlank() && previousTokenId != newTokenId) {
                    runCatching { tokensCol.document(previousTokenId).delete().await() }
                }

                val deviceName = buildString {
                    val mfr = Build.MANUFACTURER.orEmpty().trim()
                    val model = Build.MODEL.orEmpty().trim()
                    if (mfr.isNotEmpty() && !model.startsWith(mfr, ignoreCase = true)) {
                        append(mfr.replaceFirstChar { it.uppercase() }).append(' ')
                    }
                    append(model.ifEmpty { "Android" })
                }.take(80)

                val payload = mapOf(
                    "token" to cleanToken,
                    "platform" to "android",
                    "deviceName" to deviceName,
                    "appVersion" to BuildConfig.VERSION_NAME.take(40),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                tokensCol.document(newTokenId).set(payload, SetOptions.merge()).await()

                prefs.edit()
                    .putString(KEY_LAST_TOKEN_PREFIX + uid, cleanToken)
                    .putString(KEY_LAST_TOKEN_ID_PREFIX + uid, newTokenId)
                    .apply()

                Result.success(newTokenId)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                Log.w(TAG, "Unable to register FCM token for $uid: ${e.message}")
                Result.failure(e)
            }
        }

    suspend fun unregisterCurrentToken(context: Context, uid: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            if (uid.isBlank()) return@withContext Result.success(Unit)
            try {
                val appContext = context.applicationContext
                val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val cachedTokenId = prefs.getString(KEY_LAST_TOKEN_ID_PREFIX + uid, null)
                val liveTokenId = runCatching {
                    FirebaseMessaging.getInstance().token.await().trim()
                        .takeIf { it.isNotEmpty() }
                        ?.let(::tokenDocId)
                }.getOrNull()

                val idsToDelete = setOfNotNull(cachedTokenId, liveTokenId).filter { it.isNotBlank() }
                if (idsToDelete.isNotEmpty()) {
                    val tokensCol = getDb(appContext)
                        .collection("users")
                        .document(uid)
                        .collection("fcm_tokens")
                    idsToDelete.forEach { id ->
                        runCatching { tokensCol.document(id).delete().await() }
                    }
                }

                prefs.edit()
                    .remove(KEY_LAST_TOKEN_PREFIX + uid)
                    .remove(KEY_LAST_TOKEN_ID_PREFIX + uid)
                    .apply()

                Result.success(Unit)
            } catch (ce: CancellationException) {
                throw ce
            } catch (e: Exception) {
                Log.w(TAG, "Unable to unregister FCM token for $uid: ${e.message}")
                Result.failure(e)
            }
        }
}
