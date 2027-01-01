package com.example.data

import android.util.Log
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Cohesive repository delegate owning 24-hour Status / Story queries, expiry purging,
 * private audience synchronization, likes, reactions, and view receipts.
 */
internal class StatusRepositoryDelegate(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val requireUserId: () -> String,
    private val batchDeleteRefs: suspend (List<DocumentReference>) -> Result<Int>,
    private val statusTtlMs: Long,
) {
    private val purgedExpiredStatusIds = ConcurrentHashMap.newKeySet<String>()

    fun observeStatuses(uid: String? = auth.currentUser?.uid): Flow<List<StatusUpdate>> = flow {
        val currentUid = requireUserId()
        val effectiveUid = uid?.takeIf { it.isNotBlank() } ?: currentUid
        val cutoff = Timestamp(Date(System.currentTimeMillis() - statusTtlMs))

        val sharedFlow = db.collection("statuses")
            .whereArrayContains("allowedUids", effectiveUid)
            .whereGreaterThan("createdAt", cutoff)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(60L)
            .snapshots()
            .map { it.toObjects(StatusUpdate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { emit(emptyList()) }

        val ownFlow = db.collection("statuses")
            .whereEqualTo("authorId", effectiveUid)
            .whereGreaterThan("createdAt", cutoff)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(60L)
            .snapshots()
            .map { it.toObjects(StatusUpdate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { emit(emptyList()) }

        val clockTickerFlow = flow {
            while (true) {
                emit(System.currentTimeMillis())
                delay(30_000L)
            }
        }

        emitAll(
            combine(sharedFlow, ownFlow, clockTickerFlow) { shared, own, nowMs ->
                (shared + own)
                    .distinctBy { it.id }
                    .filter { st -> !st.isExpiredAt(nowMs) }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }.distinctUntilChanged()
        )
    }

    suspend fun purgeExpiredOwnStatuses(uid: String? = auth.currentUser?.uid) {
        val currentUid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return
        val effectiveUid = uid?.takeIf { it.isNotBlank() } ?: currentUid
        if (effectiveUid != currentUid) return
        val nowMs = System.currentTimeMillis()
        val cutoff = Timestamp(Date(nowMs - statusTtlMs))
        runCatching {
            val snap = db.collection("statuses")
                .whereEqualTo("authorId", currentUid)
                .whereLessThanOrEqualTo("createdAt", cutoff)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(200L)
                .get()
                .await()
            val docs = snap.toObjects(StatusUpdate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val expired = docs.filter { st ->
                st.id.isNotBlank() && purgedExpiredStatusIds.add(st.id)
            }
            if (expired.isNotEmpty()) {
                batchDeleteRefs(expired.map { db.document("statuses/${it.id}") })
                    .onFailure { expired.forEach { st -> purgedExpiredStatusIds.remove(st.id) } }
            }
        }
    }

    suspend fun postStatus(
        authorName: String,
        authorPhotoUrl: String?,
        statusType: StatusType,
        text: String,
        backgroundColorHex: Long,
        mediaData: String? = null,
        songData: String? = null,
        songTitle: String? = null,
        songArtist: String? = null,
        songDurationSec: Long? = null,
        audienceMode: String = "ALL",
        allowedUids: List<String> = emptyList(),
    ): Result<Unit> {
        val statusId = "st_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "statuses/$statusId"
        return try {
            val uid = requireUserId()
            val mediaLen = mediaData?.length ?: 0
            val songLen = songData?.length ?: 0
            require(songLen <= 700_000) { "Selected song is too large. Please pick a shorter clip." }
            require(mediaLen + songLen <= 895_000) { "Status photo and song exceed cloud size limit. Please pick a shorter song clip." }
            val safeAvatarUrl = authorPhotoUrl?.take(245_000)?.takeIf {
                it.length + mediaLen + songLen <= 920_000
            }
            val cleanMode = if (audienceMode in listOf("ALL", "ONLY", "EXCEPT")) audienceMode else "ALL"
            // Never broadcast statuses publicly: always scope to explicit allowedUids (accepted contacts + author).
            val visibility = "PRIVATE"
            val cleanAllowed = (allowedUids.filter { it.isNotBlank() } + uid).distinct().take(200)
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to authorName.ifBlank { "You" }.take(80),
                "authorPhotoUrl" to safeAvatarUrl,
                "statusType" to statusType.name,
                "text" to text.trim().take(500),
                "backgroundColorHex" to backgroundColorHex,
                "mediaData" to mediaData,
                "songData" to songData,
                "songTitle" to songTitle?.trim()?.take(100)?.takeIf { it.isNotEmpty() },
                "songArtist" to songArtist?.trim()?.take(80)?.takeIf { it.isNotEmpty() },
                "songDurationSec" to songDurationSec?.coerceIn(0L, 600L),
                "visibility" to visibility,
                "audienceMode" to cleanMode,
                "allowedUids" to cleanAllowed,
                "viewedBy" to emptyList<String>(),
                "viewerTimestamps" to emptyMap<String, Long>(),
                "reactions" to emptyMap<String, String>(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null }
            db.document(path).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncStatusAudienceForPeer(peerUid: String, add: Boolean) {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return
        if (peerUid.isBlank() || peerUid == uid) return
        val nowMs = System.currentTimeMillis()
        runCatching {
            val snap = db.collection("statuses")
                .whereEqualTo("authorId", uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(60L)
                .get()
                .await()
            val docs = snap.toObjects(StatusUpdate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val batch = db.batch()
            var ops = 0
            docs.filter { it.id.isNotBlank() && !it.isExpiredAt(nowMs) }.forEach { st ->
                val updatedAllowed = if (add) {
                    if (st.audienceMode != "ALL") return@forEach
                    (st.allowedUids + uid + peerUid).distinct().take(200)
                } else {
                    if (peerUid !in st.allowedUids && st.visibility != "PUBLIC") return@forEach
                    ((st.allowedUids - peerUid) + uid).distinct().take(200)
                }
                if (updatedAllowed != st.allowedUids || st.visibility != "PRIVATE") {
                    batch.update(
                        db.document("statuses/${st.id}"),
                        mapOf(
                            "visibility" to "PRIVATE",
                            "allowedUids" to updatedAllowed,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                    ops++
                }
            }
            if (ops > 0) batch.commit().await()
        }.onFailure { err ->
            Log.w("MessagingRepo", "Failed syncing status audience for $peerUid", err)
        }
    }

    suspend fun lockDownLegacyPublicOwnStatuses(uid: String, acceptedPeerUids: Set<String>) {
        val currentUid = auth.currentUser?.uid?.takeIf { it.isNotBlank() } ?: return
        if (uid != currentUid) return
        val nowMs = System.currentTimeMillis()
        val cutoff = Timestamp(Date(nowMs - statusTtlMs))
        runCatching {
            val snap = db.collection("statuses")
                .whereEqualTo("authorId", currentUid)
                .whereEqualTo("visibility", "PUBLIC")
                .whereGreaterThan("createdAt", cutoff)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(60L)
                .get()
                .await()
            val docs = snap.toObjects(StatusUpdate::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val batch = db.batch()
            var ops = 0
            docs.filter { it.id.isNotBlank() && !it.isExpiredAt(nowMs) }.forEach { st ->
                val lockedAllowed = (acceptedPeerUids + currentUid).distinct().take(200)
                batch.update(
                    db.document("statuses/${st.id}"),
                    mapOf(
                        "visibility" to "PRIVATE",
                        "allowedUids" to lockedAllowed,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                ops++
            }
            if (ops > 0) batch.commit().await()
        }.onFailure { err ->
            Log.w("MessagingRepo", "Failed locking down legacy public statuses", err)
        }
    }

    suspend fun markStatusViewed(status: StatusUpdate): Result<Unit> {
        val path = "statuses/${status.id}"
        return try {
            val uid = requireUserId()
            if (uid == status.authorId) return Result.success(Unit)
            if (uid in status.viewedBy && status.viewerTimestamps.containsKey(uid)) {
                return Result.success(Unit)
            }
            db.document(path).update(
                mapOf(
                    "viewedBy" to FieldValue.arrayUnion(uid),
                    "viewerTimestamps.$uid" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleStatusReaction(status: StatusUpdate, emoji: String): Result<Unit> {
        val path = "statuses/${status.id}"
        return try {
            val uid = requireUserId()
            val cleanEmoji = emoji.trim().take(16)
            require(cleanEmoji.isNotEmpty()) { "Emoji must not be empty" }
            val value: Any = if (status.reactions[uid] == cleanEmoji) {
                FieldValue.delete()
            } else {
                cleanEmoji
            }
            db.document(path).update(
                mapOf(
                    "reactions.$uid" to value,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleStatusLike(status: StatusUpdate, liked: Boolean): Result<Unit> {
        val path = "statuses/${status.id}"
        return try {
            val uid = requireUserId()
            val op: FieldValue = if (liked) FieldValue.arrayUnion(uid) else FieldValue.arrayRemove(uid)
            db.document(path).update(
                mapOf(
                    "likedBy" to op,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteStatus(statusId: String): Result<Unit> {
        val path = "statuses/$statusId"
        return try {
            requireUserId()
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
