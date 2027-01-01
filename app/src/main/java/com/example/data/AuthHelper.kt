package com.example.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Holds a newly registered user's chosen display name so Firestore initialization
 * avoids the race where AuthStateListener fires before updateProfile() completes.
 */
@Volatile
var pendingSignUpDisplayName: String? = null

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

fun isEmailProviderDisabledError(error: Throwable): Boolean {
    if (error is FirebaseAuthException && error.errorCode == "ERROR_OPERATION_NOT_ALLOWED") {
        return true
    }
    val msg = error.message.orEmpty()
    return msg.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) ||
        msg.contains("operation is not allowed", ignoreCase = true) ||
        msg.contains("sign-in provider is disabled", ignoreCase = true)
}

private fun mapAuthException(error: Throwable): String {
    if (error is FirebaseNetworkException) {
        return "Network error. Check your internet connection and try again."
    }
    if (isEmailProviderDisabledError(error)) {
        return "Email/Password sign-in is disabled for this Firebase project. Enable it in Firebase Console or continue with Google below."
    }
    if (error is FirebaseAuthException) {
        return when (error.errorCode) {
            "ERROR_INVALID_EMAIL" -> "Please enter a valid email address."
            "ERROR_WRONG_PASSWORD" -> "Incorrect password. Please try again."
            "ERROR_INVALID_CREDENTIAL" -> "Incorrect email or password. Please check your details and try again."
            "ERROR_USER_NOT_FOUND" -> "No account found with this email. Switch to Sign Up to create one."
            "ERROR_USER_DISABLED" -> "This account has been disabled."
            "ERROR_EMAIL_ALREADY_IN_USE" -> "An account with this email already exists. Try signing in instead."
            "ERROR_WEAK_PASSWORD" -> "Password is too weak. Use at least 6 characters."
            "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Please wait a moment and try again."
            else -> error.localizedMessage ?: "Authentication failed. Please try again."
        }
    }
    return error.localizedMessage ?: "Authentication failed. Please try again."
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope,
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val response = withTimeoutOrNull(4500L) {
                credentialManager.getCredential(activity, request)
            }
            val cred = response?.credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {},
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(mapAuthException(e))
        }
    }
}

fun signInWithEmail(
    email: String,
    password: String,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
) {
    scope.launch {
        try {
            Firebase.auth.signInWithEmailAndPassword(email.trim(), password).await()
            onAuthSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("Auth", "Email sign-in failed", e)
            onAuthError(mapAuthException(e))
        }
    }
}

fun signUpWithEmail(
    displayName: String,
    email: String,
    password: String,
    scope: CoroutineScope,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
) {
    val cleanName = displayName.trim().take(80)
    scope.launch {
        try {
            pendingSignUpDisplayName = cleanName.ifBlank { null }
            val result = Firebase.auth.createUserWithEmailAndPassword(email.trim(), password).await()
            val user = result.user
            if (user != null && cleanName.isNotBlank()) {
                try {
                    val profileUpdates = UserProfileChangeRequest.Builder()
                        .setDisplayName(cleanName)
                        .build()
                    user.updateProfile(profileUpdates).await()
                    user.reload().await()
                } catch (profileErr: Exception) {
                    Log.w("Auth", "Failed to update display name after sign-up", profileErr)
                }
            }
            onAuthSuccess()
        } catch (e: CancellationException) {
            pendingSignUpDisplayName = null
            throw e
        } catch (e: Exception) {
            pendingSignUpDisplayName = null
            Log.w("Auth", "Email sign-up failed", e)
            onAuthError(mapAuthException(e))
        }
    }
}

fun sendPasswordReset(
    email: String,
    scope: CoroutineScope,
    onSuccess: () -> Unit,
    onError: (String) -> Unit,
) {
    scope.launch {
        try {
            Firebase.auth.sendPasswordResetEmail(email.trim()).await()
            onSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("Auth", "Password reset failed", e)
            onError(mapAuthException(e))
        }
    }
}

fun signOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    beforeSignOut: suspend () -> Unit = {},
    onSignOutComplete: () -> Unit = {},
) {
    pendingSignUpDisplayName = null
    scope.launch {
        withContext(NonCancellable) {
            try {
                runCatching { beforeSignOut() }
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onSignOutComplete()
            }
        }
    }
}

private const val RECENT_LOGIN_MAX_AGE_MS = 4L * 60L * 1000L

private suspend fun deleteCollectionInBatches(
    db: FirebaseFirestore,
    collection: CollectionReference,
) {
    val snapshot = collection.get().await()
    if (snapshot.isEmpty) return
    val refs = snapshot.documents.map { it.reference }
    deleteReferencesInBatches(db, refs)
}

private suspend fun deleteReferencesInBatches(
    db: FirebaseFirestore,
    refs: List<DocumentReference>,
) {
    if (refs.isEmpty()) return
    refs.chunked(400).forEach { chunk ->
        val batch = db.batch()
        chunk.forEach { batch.delete(it) }
        batch.commit().await()
    }
}

/**
 * Deletes the signed-in user's owned Firestore records, Firebase Auth account,
 * and device-local caches. Enforces recent sign-in before deleting any data so
 * a user is never left with wiped records and a still-active Auth account.
 */
fun deleteUserAccount(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    beforeCleanup: suspend () -> Unit = {},
    onSuccess: () -> Unit = {},
    onError: (String) -> Unit,
) {
    val user = Firebase.auth.currentUser
    if (user == null) {
        onError("No active account found. Please sign in and try again.")
        return
    }
    val uid = user.uid
    val lastSignInMs = user.metadata?.lastSignInTimestamp ?: 0L
    if (lastSignInMs == 0L || System.currentTimeMillis() - lastSignInMs > RECENT_LOGIN_MAX_AGE_MS) {
        onError("For security, please sign out and sign back in, then delete your account right away.")
        return
    }

    val appContext = context.applicationContext
    val dbId = appContext.getString(R.string.firestore_database_id)

    scope.launch {
        try {
            val db = FirebaseFirestore.getInstance(dbId)
            val userDoc = db.collection("users").document(uid)

            // Delete nested ai_threads/{threadId}/messages before deleting threads
            val threadsSnap = runCatching { userDoc.collection("ai_threads").get().await() }.getOrNull()
            if (threadsSnap != null) {
                for (threadDoc in threadsSnap.documents) {
                    runCatching { deleteCollectionInBatches(db, threadDoc.reference.collection("messages")) }
                }
                runCatching { deleteReferencesInBatches(db, threadsSnap.documents.map { it.reference }) }
            }

            // Delete owner-scoped subcollections allowed by firestore.rules (skip ai_usage: allow delete: if false)
            val subcollections = listOf(
                "calls",
                "scheduled_messages",
                "ai_messages",
                "fcm_tokens",
                "chat_lists",
                "saved_stickers",
            )
            for (sub in subcollections) {
                runCatching { deleteCollectionInBatches(db, userDoc.collection(sub)) }
            }

            // Delete public profile and private user doc
            runCatching { db.collection("users_public").document(uid).delete().await() }
            runCatching { userDoc.delete().await() }

            // Delete Firebase Auth account
            user.delete().await()

            // Clear device-local caches & session state
            withContext(NonCancellable) {
                runCatching { beforeCleanup() }
                runCatching { SavedCodeSnippetsStore.clearAll(appContext) }
                runCatching { VerdeAiClient.clearPersonalMemories(appContext, uid) }
                runCatching { PreferencesManager(appContext).clearAppLock() }
                runCatching { credentialManager.clearCredentialState(ClearCredentialStateRequest()) }
                runCatching { Firebase.auth.signOut() }
            }
            pendingSignUpDisplayName = null
            onSuccess()
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthRecentLoginRequiredException) {
            Log.w("Auth", "Recent login required to delete account", e)
            onError("For security, please sign out and sign back in, then try deleting your account again.")
        } catch (e: Exception) {
            Log.e("Auth", "Failed to delete user account", e)
            onError(e.localizedMessage ?: "Could not delete your account right now. Please try again.")
        }
    }
}
