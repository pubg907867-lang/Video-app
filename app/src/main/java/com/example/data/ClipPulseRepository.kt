package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class ClipPulseRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            userDoc(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error -> logFlowError(error, OperationType.GET, path, userId); throw error }
        )
    }

    fun observeMyVideos(userId: String): Flow<List<VideoPost>> = flow {
        val path = "users/$userId/videos"
        emitAll(
            userDoc(userId).collection("videos")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(VideoPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, userId); throw error }
        )
    }

    fun observeLikedVideos(userId: String): Flow<List<VideoBookmark>> = flow {
        val path = "users/$userId/likedVideos"
        emitAll(
            userDoc(userId).collection("likedVideos")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(VideoBookmark::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, userId); throw error }
        )
    }

    fun observeSavedVideos(userId: String): Flow<List<VideoBookmark>> = flow {
        val path = "users/$userId/savedVideos"
        emitAll(
            userDoc(userId).collection("savedVideos")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(VideoBookmark::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, userId); throw error }
        )
    }

    fun observeFollowing(userId: String): Flow<List<FollowedCreator>> = flow {
        val path = "users/$userId/following"
        emitAll(
            userDoc(userId).collection("following")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FollowedCreator::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, userId); throw error }
        )
    }

    fun observeComments(userId: String): Flow<List<VideoComment>> = flow {
        val path = "users/$userId/comments"
        emitAll(
            userDoc(userId).collection("comments")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(VideoComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, userId); throw error }
        )
    }

    fun observeNotifications(userId: String): Flow<List<ActivityNotification>> = flow {
        val path = "users/$userId/notifications"
        emitAll(
            userDoc(userId).collection("notifications")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ActivityNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> logFlowError(error, OperationType.LIST, path, userId); throw error }
        )
    }

    private fun logFlowError(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    suspend fun ensureProfile(displayName: String, handle: String, avatarUrl: String?): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifBlank { "Creator" }.take(60)
                val safeHandle = sanitizeHandle(handle, fallback = "creator_${uid.take(6)}").take(40)
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "handle" to safeHandle,
                    "bio" to "Sharing short moments on ClipPulse.",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!avatarUrl.isNullOrBlank()) {
                    payload["avatarUrl"] = avatarUrl.take(500)
                }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(displayName: String, handle: String, bio: String): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            path = ref.path
            val cleanName = displayName.trim().take(60)
            val cleanHandle = sanitizeHandle(handle).take(40)
            val cleanBio = bio.trim().take(200)
            require(cleanName.isNotEmpty()) { "Display name cannot be empty." }
            require(cleanHandle.length >= 2) { "Handle must be at least 2 characters." }
            ref.update(
                mapOf(
                    "displayName" to cleanName,
                    "handle" to cleanHandle,
                    "bio" to cleanBio,
                    "updatedAt" to FieldValue.serverTimestamp()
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

    suspend fun publishVideo(
        creatorName: String,
        creatorHandle: String,
        caption: String,
        hashtags: String,
        soundName: String,
        videoUrl: String,
        thumbnailKey: String,
        category: VideoCategory,
        localOnly: Boolean,
        durationSec: Int
    ): Result<String> {
        var path = "users/unknown/videos"
        return try {
            val uid = requireUserId()
            val cleanCaption = caption.trim().take(300)
            val cleanUrl = videoUrl.trim().take(1000)
            val cleanSound = soundName.trim().ifBlank { "Original Sound - $creatorName" }.take(100)
            val cleanTags = hashtags.trim().take(160)
            val cleanName = creatorName.trim().ifBlank { "Creator" }.take(60)
            val cleanHandle = sanitizeHandle(creatorHandle, fallback = "creator_${uid.take(6)}").take(40)
            require(cleanCaption.isNotEmpty()) { "Caption is required." }
            require(cleanUrl.isNotEmpty()) { "Select a video or enter a valid MP4 link." }
            val safeId = "vid_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val ref = userDoc(uid).collection("videos").document(safeId)
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "creatorName" to cleanName,
                    "creatorHandle" to cleanHandle,
                    "caption" to cleanCaption,
                    "hashtags" to cleanTags,
                    "soundName" to cleanSound,
                    "videoUrl" to cleanUrl,
                    "thumbnailKey" to thumbnailKey.ifBlank { "neon" }.take(120),
                    "category" to category.label,
                    "localOnly" to localOnly,
                    "durationSec" to durationSec.coerceIn(0, 600),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logNotificationInternal(
                uid = uid,
                kind = NotificationKind.POST,
                title = "Reel published",
                detail = cleanCaption.take(120),
                targetVideoId = safeId
            )
            Result.success(safeId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteVideo(videoId: String): Result<Unit> {
        var path = "users/unknown/videos/$videoId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("videos").document(sanitizeId(videoId))
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(clip: FeedClip, currentlyLiked: Boolean): Result<Unit> {
        val safeId = sanitizeId(clip.id)
        var path = "users/unknown/likedVideos/$safeId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("likedVideos").document(safeId)
            path = ref.path
            if (currentlyLiked) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "videoId" to safeId,
                        "caption" to clip.caption.take(300),
                        "creatorHandle" to clip.creatorHandle.take(40).ifBlank { "creator" },
                        "videoUrl" to clip.videoUrl.take(1000).ifBlank { "local" },
                        "thumbnailKey" to clip.thumbnailKey.take(120).ifBlank { "neon" },
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                logNotificationInternal(
                    uid = uid,
                    kind = NotificationKind.LIKE,
                    title = "Liked @${clip.creatorHandle.take(32)}",
                    detail = clip.caption.take(120),
                    targetVideoId = safeId
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSave(clip: FeedClip, currentlySaved: Boolean): Result<Unit> {
        val safeId = sanitizeId(clip.id)
        var path = "users/unknown/savedVideos/$safeId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("savedVideos").document(safeId)
            path = ref.path
            if (currentlySaved) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "videoId" to safeId,
                        "caption" to clip.caption.take(300),
                        "creatorHandle" to clip.creatorHandle.take(40).ifBlank { "creator" },
                        "videoUrl" to clip.videoUrl.take(1000).ifBlank { "local" },
                        "thumbnailKey" to clip.thumbnailKey.take(120).ifBlank { "neon" },
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                logNotificationInternal(
                    uid = uid,
                    kind = NotificationKind.SAVE,
                    title = "Saved clip",
                    detail = clip.caption.take(120),
                    targetVideoId = safeId
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFollow(creatorId: String, creatorHandle: String, creatorName: String, currentlyFollowing: Boolean): Result<Unit> {
        val safeCreatorId = sanitizeId(creatorId)
        var path = "users/unknown/following/$safeCreatorId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("following").document(safeCreatorId)
            path = ref.path
            if (currentlyFollowing) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "creatorId" to safeCreatorId,
                        "creatorHandle" to creatorHandle.take(40).ifBlank { "creator" },
                        "creatorName" to creatorName.take(60).ifBlank { "Creator" },
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                logNotificationInternal(
                    uid = uid,
                    kind = NotificationKind.FOLLOW,
                    title = "Following @${creatorHandle.take(32)}",
                    detail = "New clips from $creatorName will appear in Following.",
                    targetVideoId = null
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addComment(clip: FeedClip, authorName: String, authorHandle: String, text: String): Result<Unit> {
        var path = "users/unknown/comments"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(300)
            require(cleanText.isNotEmpty()) { "Comment cannot be empty." }
            val safeVideoId = sanitizeId(clip.id)
            val safeCommentId = "cmt_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val ref = userDoc(uid).collection("comments").document(safeCommentId)
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "videoId" to safeVideoId,
                    "authorName" to authorName.trim().ifBlank { "Creator" }.take(60),
                    "authorHandle" to sanitizeHandle(authorHandle, fallback = "creator_${uid.take(6)}").take(40),
                    "text" to cleanText,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logNotificationInternal(
                uid = uid,
                kind = NotificationKind.COMMENT,
                title = "Commented on @${clip.creatorHandle.take(32)}",
                detail = cleanText.take(120),
                targetVideoId = safeVideoId
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteComment(commentId: String): Result<Unit> {
        var path = "users/unknown/comments/$commentId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("comments").document(sanitizeId(commentId))
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun clearNotifications(ids: List<String>): Result<Unit> {
        var path = "users/unknown/notifications"
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            ids.take(40).forEach { id ->
                val ref = userDoc(uid).collection("notifications").document(sanitizeId(id))
                path = ref.path
                batch.delete(ref)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private suspend fun logNotificationInternal(
        uid: String,
        kind: NotificationKind,
        title: String,
        detail: String,
        targetVideoId: String?
    ) {
        val safeNotifId = "ntf_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val payload = mutableMapOf<String, Any>(
            "kind" to kind.name,
            "title" to title.take(80).ifBlank { "Activity" },
            "detail" to detail.take(200),
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (!targetVideoId.isNullOrBlank()) {
            payload["targetVideoId"] = sanitizeId(targetVideoId)
        }
        userDoc(uid).collection("notifications").document(safeNotifId).set(payload).await()
    }

    private fun sanitizeId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { "item_0" }

    private fun sanitizeHandle(raw: String, fallback: String = "creator"): String {
        val cleaned = raw.lowercase()
            .replace("@", "")
            .replace(Regex("[^a-z0-9_.]"), "_")
            .trim('_')
        return if (cleaned.length >= 2) cleaned else fallback
    }
}
