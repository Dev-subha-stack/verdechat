package com.example.data

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.AggregateSource
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * Cohesive repository delegate owning feedback reports, privacy-first Admin Center metrics,
 * remote runtime configuration (system status & feature flags), and admin channel moderation.
 */
internal class AdminFeedbackRepositoryDelegate(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val requireUserId: () -> String,
    private val wrapFirestoreFlow: Flow<*>.(String) -> Flow<*>,
    private val batchDeleteRefs: suspend (List<DocumentReference>) -> Result<Int>,
) {
    fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return isVerdeAdminUser(user.email, user.isEmailVerified)
    }

    @Suppress("UNCHECKED_CAST")
    fun observeMyFeedbackReports(uid: String, limit: Long = 50L): Flow<List<FeedbackReport>> = flow {
        val current = requireUserId()
        check(current == uid) { "Cross-user feedback query forbidden" }
        val path = "feedback_reports"
        val baseFlow = db.collection("feedback_reports")
            .whereEqualTo("userId", uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit.coerceIn(1L, 100L))
            .snapshots()
            .map { snap ->
                snap.toObjects(FeedbackReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .distinctUntilChanged()
        emitAll(wrapFirestoreFlow(baseFlow, path) as Flow<List<FeedbackReport>>)
    }

    @Suppress("UNCHECKED_CAST")
    fun observeAllFeedbackReportsForAdmin(limit: Long = 100L): Flow<List<FeedbackReport>> = flow {
        requireUserId()
        if (!isCurrentUserAdmin()) {
            emit(emptyList())
            return@flow
        }
        val path = "feedback_reports"
        val baseFlow = db.collection("feedback_reports")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limit.coerceIn(1L, 200L))
            .snapshots()
            .map { snap ->
                snap.toObjects(FeedbackReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .distinctUntilChanged()
        emitAll(wrapFirestoreFlow(baseFlow, path) as Flow<List<FeedbackReport>>)
    }

    suspend fun submitFeedbackReport(
        category: FeedbackCategory,
        subject: String,
        message: String,
        userName: String,
        appVersion: String,
        deviceInfo: String,
    ): Result<Unit> {
        val reportId = "fb_${UUID.randomUUID().toString().replace("-", "").take(18)}"
        val path = "feedback_reports/$reportId"
        return try {
            val uid = requireUserId()
            val user = auth.currentUser
            val cleanSubject = subject.trim().take(120)
            val cleanMessage = message.trim().take(2000)
            require(cleanSubject.isNotEmpty()) { "Please enter a brief subject." }
            require(cleanMessage.isNotEmpty()) { "Please describe your feedback or bug report." }
            val cleanName = userName.trim().ifBlank {
                user?.displayName?.takeIf { it.isNotBlank() } ?: "VerdeChat User"
            }.take(80)
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "userName" to cleanName,
                "category" to category.name,
                "subject" to cleanSubject,
                "message" to cleanMessage,
                "status" to FeedbackStatus.OPEN.name,
                "appVersion" to appVersion.trim().take(40),
                "deviceInfo" to deviceInfo.trim().take(120),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            user?.email?.trim()?.takeIf { it.isNotEmpty() }?.let {
                payload["userEmail"] = it.take(200)
            }
            db.document(path).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateFeedbackReportStatus(
        reportId: String,
        status: FeedbackStatus,
        adminNote: String?,
    ): Result<Unit> {
        val path = "feedback_reports/$reportId"
        return try {
            requireUserId()
            check(isCurrentUserAdmin()) { "Admin access required." }
            val updates = mutableMapOf<String, Any>(
                "status" to status.name,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            val cleanNote = adminNote?.trim().orEmpty().take(1000)
            if (cleanNote.isNotEmpty()) {
                updates["adminNote"] = cleanNote
            } else {
                updates["adminNote"] = FieldValue.delete()
            }
            db.document(path).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFeedbackReport(reportId: String): Result<Unit> {
        val path = "feedback_reports/$reportId"
        return try {
            requireUserId()
            check(isCurrentUserAdmin()) { "Admin access required." }
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeSystemStatus(): Flow<SystemStatusConfig> = flow {
        requireUserId()
        val path = "app_config/system_status"
        emitAll(
            db.document(path)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) {
                        SystemStatusConfig()
                    } else {
                        snap.toObject(SystemStatusConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: SystemStatusConfig()
                    }
                }
                .distinctUntilChanged()
                .catch { e ->
                    if (e is CancellationException) throw e
                    Log.w("MessagingRepo", "system_status stream fallback to defaults", e)
                    emit(SystemStatusConfig())
                }
        )
    }

    fun observeFeatureFlags(): Flow<FeatureFlagsConfig> = flow {
        requireUserId()
        val path = "app_config/feature_flags"
        emitAll(
            db.document(path)
                .snapshots()
                .map { snap ->
                    if (!snap.exists()) {
                        FeatureFlagsConfig()
                    } else {
                        snap.toObject(FeatureFlagsConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: FeatureFlagsConfig()
                    }
                }
                .distinctUntilChanged()
                .catch { e ->
                    if (e is CancellationException) throw e
                    Log.w("MessagingRepo", "feature_flags stream fallback to defaults", e)
                    emit(FeatureFlagsConfig())
                }
        )
    }

    suspend fun saveSystemStatus(config: SystemStatusConfig): Result<Unit> {
        val path = "app_config/system_status"
        return try {
            requireUserId()
            check(isCurrentUserAdmin()) { "Admin access required." }
            val severity = AnnouncementSeverity.fromRaw(config.announcementSeverity).name
            val payload = mapOf(
                "announcementEnabled" to config.announcementEnabled,
                "announcementId" to config.announcementId.trim().take(80),
                "announcementTitle" to config.announcementTitle.trim().take(80),
                "announcementBody" to config.announcementBody.trim().take(280),
                "announcementSeverity" to severity,
                "maintenanceEnabled" to config.maintenanceEnabled,
                "maintenanceTitle" to config.maintenanceTitle.trim().ifBlank { "Under maintenance" }.take(80),
                "maintenanceMessage" to config.maintenanceMessage.trim().ifBlank { "We are improving VerdeChat. Please check back shortly." }.take(280),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.document(path).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveFeatureFlags(flags: FeatureFlagsConfig): Result<Unit> {
        val path = "app_config/feature_flags"
        return try {
            requireUserId()
            check(isCurrentUserAdmin()) { "Admin access required." }
            val payload = mapOf(
                "verdeAiEnabled" to flags.verdeAiEnabled,
                "callsEnabled" to flags.callsEnabled,
                "statusesEnabled" to flags.statusesEnabled,
                "channelsEnabled" to flags.channelsEnabled,
                "gifsEnabled" to flags.gifsEnabled,
                "stickersEnabled" to flags.stickersEnabled,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.document(path).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchAdminOverviewStats(): Result<AdminOverviewStats> {
        val path = "aggregate_stats"
        return try {
            requireUserId()
            check(isCurrentUserAdmin()) { "Admin access required." }
            val stats = coroutineScope {
                val usersDef = async {
                    db.collection("users_public")
                        .whereEqualTo("discoverable", true)
                        .count()
                        .get(AggregateSource.SERVER)
                        .await()
                        .count
                }
                val channelsDef = async {
                    db.collection("channels")
                        .whereEqualTo("visibility", "PUBLIC")
                        .count()
                        .get(AggregateSource.SERVER)
                        .await()
                        .count
                }
                val totalReportsDef = async {
                    db.collection("feedback_reports")
                        .count()
                        .get(AggregateSource.SERVER)
                        .await()
                        .count
                }
                val openReportsDef = async {
                    db.collection("feedback_reports")
                        .whereEqualTo("status", FeedbackStatus.OPEN.name)
                        .count()
                        .get(AggregateSource.SERVER)
                        .await()
                        .count
                }
                val reviewReportsDef = async {
                    db.collection("feedback_reports")
                        .whereEqualTo("status", FeedbackStatus.IN_REVIEW.name)
                        .count()
                        .get(AggregateSource.SERVER)
                        .await()
                        .count
                }
                val resolvedReportsDef = async {
                    db.collection("feedback_reports")
                        .whereEqualTo("status", FeedbackStatus.RESOLVED.name)
                        .count()
                        .get(AggregateSource.SERVER)
                        .await()
                        .count
                }
                AdminOverviewStats(
                    discoverableUserCount = usersDef.await(),
                    publicChannelCount = channelsDef.await(),
                    totalReports = totalReportsDef.await(),
                    openReports = openReportsDef.await(),
                    inReviewReports = reviewReportsDef.await(),
                    resolvedReports = resolvedReportsDef.await(),
                    lastRefreshedAtMs = System.currentTimeMillis(),
                )
            }
            Result.success(stats)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun deleteChannelPostAsAdmin(channelId: String, postId: String): Result<Unit> {
        val path = "channels/$channelId/posts/$postId"
        return try {
            requireUserId()
            check(isCurrentUserAdmin()) { "Admin access required." }
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteChannelAsAdmin(channelId: String): Result<Unit> {
        val path = "channels/$channelId"
        return try {
            requireUserId()
            check(isCurrentUserAdmin()) { "Admin access required." }
            val postsSnap = db.document(path)
                .collection("posts")
                .whereEqualTo("visibility", "PUBLIC")
                .limit(200L)
                .get()
                .await()
            val refs = postsSnap.documents.map { it.reference } + db.document(path)
            batchDeleteRefs(refs).getOrThrow()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
