package com.example.data

import android.content.Context
import com.example.R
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

class ZiliRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun <T> wrapListErrors(path: String, source: Flow<T>): Flow<T> = source.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser != null) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
        throw error
    }

    suspend fun ensureUserProfileOnSignIn(
        preferredDisplayName: String? = null,
        preferredHandle: String? = null,
        preferredBio: String? = null
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val user = auth.currentUser
        val profilePath = "public_profiles/$uid"
        val settingsPath = "users/$uid"
        return try {
            val profileRef = db.collection("public_profiles").document(uid)
            val profileSnap = profileRef.get().await()
            if (!profileSnap.exists()) {
                val rawName = preferredDisplayName?.trim()?.takeIf { it.isNotEmpty() }
                    ?: user?.displayName?.trim()?.takeIf { it.isNotEmpty() }
                    ?: "ZILI Creator"
                val safeName = rawName.take(50)
                val baseHandle = preferredHandle?.trim()?.removePrefix("@")
                    ?.replace(Regex("[^a-zA-Z0-9_.]"), "")
                    ?.lowercase()
                    ?.takeIf { it.length >= 2 }
                    ?: (safeName.replace(Regex("[^a-zA-Z0-9_]"), "").lowercase().take(16).ifBlank { "creator" } + uid.take(4).lowercase())
                val handle = "@${baseHandle.take(28)}"
                val bio = (preferredBio?.trim() ?: "Creating 8-60s vibes on ZILI").take(200)
                val avatarUrl = user?.photoUrl?.toString().orEmpty().take(500)

                val profilePayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "handle" to handle,
                    "bio" to bio,
                    "avatarUrl" to avatarUrl,
                    "avatarPreset" to "neon_purple",
                    "followersCount" to 0L,
                    "followingCount" to 0L,
                    "totalLikes" to 0L,
                    "totalViews" to 0L,
                    "publicVisible" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                profileRef.set(profilePayload).await()
            }

            val settingsRef = db.collection("users").document(uid)
            val settingsSnap = settingsRef.get().await()
            if (!settingsSnap.exists()) {
                val settingsPayload = mapOf(
                    "userId" to uid,
                    "email" to (user?.email.orEmpty().take(200)),
                    "privateAccount" to false,
                    "allowComments" to true,
                    "allowShares" to true,
                    "showLikedVideos" to true,
                    "autoPlayVideos" to true,
                    "dataSaverMode" to false,
                    "pushNotifications" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                settingsRef.set(settingsPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$profilePath / $settingsPath")
            Result.failure(e)
        }
    }

    fun observeMyProfile(userId: String): Flow<PublicProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "public_profiles/$userId"
        emitAll(
            wrapListErrors(
                path,
                db.collection("public_profiles").document(userId)
                    .snapshots()
                    .map { snap -> snap.toObject(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            )
        )
    }

    fun observeAllPublicProfiles(): Flow<List<PublicProfile>> = flow {
        requireUserId()
        val path = "public_profiles"
        emitAll(
            wrapListErrors(
                path,
                db.collection("public_profiles")
                    .whereEqualTo("publicVisible", true)
                    .snapshots()
                    .map { snap -> snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            )
        )
    }

    fun observeUserSettings(userId: String): Flow<UserSettings?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "users/$userId"
        emitAll(
            wrapListErrors(
                path,
                db.collection("users").document(userId)
                    .snapshots()
                    .map { snap -> snap.toObject(UserSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            )
        )
    }

    fun observePublicVideos(): Flow<List<ShortVideo>> = flow {
        requireUserId()
        val path = "videos"
        emitAll(
            wrapListErrors(
                path,
                db.collection("videos")
                    .whereEqualTo("visibility", "public")
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(ShortVideo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
                    }
            )
        )
    }

    fun observeMyVideos(userId: String): Flow<List<ShortVideo>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "User mismatch" }
        val path = "videos"
        emitAll(
            wrapListErrors(
                path,
                db.collection("videos")
                    .whereEqualTo("creatorId", userId)
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(ShortVideo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
                    }
            )
        )
    }

    fun observeLikedVideos(userId: String): Flow<List<VideoInteraction>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$userId/liked_videos"
        emitAll(
            wrapListErrors(
                path,
                db.collection("users").document(userId).collection("liked_videos")
                    .snapshots()
                    .map { snap -> snap.toObjects(VideoInteraction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            )
        )
    }

    fun observeSavedVideos(userId: String): Flow<List<VideoInteraction>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$userId/saved_videos"
        emitAll(
            wrapListErrors(
                path,
                db.collection("users").document(userId).collection("saved_videos")
                    .snapshots()
                    .map { snap -> snap.toObjects(VideoInteraction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            )
        )
    }

    fun observeFollowing(userId: String): Flow<List<FollowEdge>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "follows"
        emitAll(
            wrapListErrors(
                path,
                db.collection("follows")
                    .whereEqualTo("followerId", userId)
                    .snapshots()
                    .map { snap -> snap.toObjects(FollowEdge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            )
        )
    }

    fun observeFollowers(userId: String): Flow<List<FollowEdge>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "follows"
        emitAll(
            wrapListErrors(
                path,
                db.collection("follows")
                    .whereEqualTo("followingId", userId)
                    .snapshots()
                    .map { snap -> snap.toObjects(FollowEdge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            )
        )
    }

    fun observeComments(videoId: String): Flow<List<VideoComment>> = flow {
        requireUserId()
        val path = "video_comments"
        emitAll(
            wrapListErrors(
                path,
                db.collection("video_comments")
                    .whereEqualTo("videoId", videoId)
                    .whereEqualTo("visibility", "public")
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(VideoComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
                    }
            )
        )
    }

    fun observeNotifications(userId: String): Flow<List<AppNotification>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "notifications"
        emitAll(
            wrapListErrors(
                path,
                db.collection("notifications")
                    .whereEqualTo("recipientId", userId)
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
                    }
            )
        )
    }

    fun observeAiCreations(userId: String): Flow<List<AiCreation>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$userId/ai_creations"
        emitAll(
            wrapListErrors(
                path,
                db.collection("users").document(userId).collection("ai_creations")
                    .snapshots()
                    .map { snap ->
                        snap.toObjects(AiCreation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
                    }
            )
        )
    }

    suspend fun updateMyProfile(
        displayName: String,
        handle: String,
        bio: String,
        avatarPreset: String
    ): Result<Unit> {
        var docPath = "public_profiles"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(50)
            require(cleanName.isNotEmpty()) { "Display name cannot be empty." }
            val normalizedHandle = ("@" + handle.trim().removePrefix("@").replace(Regex("[^a-zA-Z0-9_.]"), "")).take(32)
            require(normalizedHandle.length >= 3) { "Handle must be at least 3 characters." }
            val cleanBio = bio.trim().take(200)
            val docRef = db.collection("public_profiles").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "displayName" to cleanName,
                    "handle" to normalizedHandle,
                    "bio" to cleanBio,
                    "avatarPreset" to avatarPreset.take(40),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateUserSettings(settings: UserSettings): Result<Unit> {
        var docPath = "users"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "privateAccount" to settings.privateAccount,
                    "allowComments" to settings.allowComments,
                    "allowShares" to settings.allowShares,
                    "showLikedVideos" to settings.showLikedVideos,
                    "autoPlayVideos" to settings.autoPlayVideos,
                    "dataSaverMode" to settings.dataSaverMode,
                    "pushNotifications" to settings.pushNotifications,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            // Sync publicVisible on public_profiles
            db.collection("public_profiles").document(uid).update(
                mapOf(
                    "publicVisible" to !settings.privateAccount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun publishVideo(
        profile: PublicProfile?,
        caption: String,
        hashtags: List<String>,
        videoUrl: String,
        coverPreset: String,
        musicTitle: String,
        durationSec: Long,
        visibility: String,
        aiGenerated: Boolean
    ): Result<String> {
        var docPath = "videos"
        return try {
            val uid = requireUserId()
            val cleanCaption = caption.trim().take(300)
            require(cleanCaption.isNotEmpty()) { "Caption is required." }
            val clampedDuration = durationSec.coerceIn(8L, 60L)
            val cleanTags = hashtags.map {
                val t = it.trim()
                if (t.startsWith("#")) t else "#$t"
            }.filter { it.length > 1 }.distinct().take(10)
            val docRef = db.collection("videos").document()
            docPath = docRef.path

            val payload = mapOf(
                "creatorId" to uid,
                "creatorName" to (profile?.displayName?.ifBlank { "ZILI Creator" } ?: "ZILI Creator").take(50),
                "creatorHandle" to (profile?.handle?.ifBlank { "@zilicreator" } ?: "@zilicreator").take(32),
                "creatorAvatarPreset" to (profile?.avatarPreset?.ifBlank { "neon_purple" } ?: "neon_purple").take(40),
                "caption" to cleanCaption,
                "hashtags" to cleanTags,
                "videoUrl" to videoUrl.take(1000),
                "coverPreset" to coverPreset.take(500),
                "musicTitle" to musicTitle.trim().ifBlank { "Original Sound" }.take(100),
                "durationSec" to clampedDuration,
                "visibility" to if (visibility == "private") "private" else "public",
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "sharesCount" to 0L,
                "viewsCount" to 1L,
                "aiGenerated" to aiGenerated,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteVideo(videoId: String): Result<Unit> {
        val docPath = "videos/$videoId"
        return try {
            requireUserId()
            require(videoId.isNotBlank())
            db.collection("videos").document(videoId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(
        video: ShortVideo,
        currentlyLiked: Boolean,
        actorProfile: PublicProfile?
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val likeRef = db.collection("users").document(uid)
                .collection("liked_videos").document(video.id)
            path = likeRef.path
            if (currentlyLiked) {
                likeRef.delete().await()
                if (!video.isCuratedSample) {
                    db.collection("videos").document(video.id).update(
                        mapOf(
                            "likesCount" to FieldValue.increment(-1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "videoId" to video.id,
                    "creatorId" to video.creatorId,
                    "caption" to video.caption.take(300),
                    "coverPreset" to video.coverPreset.take(500),
                    "durationSec" to video.durationSec.coerceIn(8L, 60L),
                    "createdAt" to FieldValue.serverTimestamp()
                )
                likeRef.set(payload).await()
                if (!video.isCuratedSample) {
                    db.collection("videos").document(video.id).update(
                        mapOf(
                            "likesCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    if (video.creatorId != uid) {
                        sendNotificationInternal(
                            recipientId = video.creatorId,
                            actorProfile = actorProfile,
                            actorUid = uid,
                            category = "like",
                            message = "liked your video \"${video.caption.take(40)}\"",
                            videoId = video.id
                        )
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSave(video: ShortVideo, currentlySaved: Boolean): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val saveRef = db.collection("users").document(uid)
                .collection("saved_videos").document(video.id)
            path = saveRef.path
            if (currentlySaved) {
                saveRef.delete().await()
            } else {
                saveRef.set(
                    mapOf(
                        "userId" to uid,
                        "videoId" to video.id,
                        "creatorId" to video.creatorId,
                        "caption" to video.caption.take(300),
                        "coverPreset" to video.coverPreset.take(500),
                        "durationSec" to video.durationSec.coerceIn(8L, 60L),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordShare(video: ShortVideo): Result<Unit> {
        val path = "videos/${video.id}"
        return try {
            requireUserId()
            if (!video.isCuratedSample) {
                db.collection("videos").document(video.id).update(
                    mapOf(
                        "sharesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordView(video: ShortVideo): Result<Unit> {
        val path = "videos/${video.id}"
        return try {
            requireUserId()
            if (!video.isCuratedSample) {
                db.collection("videos").document(video.id).update(
                    mapOf(
                        "viewsCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addComment(
        video: ShortVideo,
        text: String,
        actorProfile: PublicProfile?
    ): Result<Unit> {
        var path = "video_comments"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(300)
            require(cleanText.isNotEmpty()) { "Comment cannot be empty." }
            val commentRef = db.collection("video_comments").document()
            path = commentRef.path
            commentRef.set(
                mapOf(
                    "videoId" to video.id,
                    "authorId" to uid,
                    "authorName" to (actorProfile?.displayName?.ifBlank { "ZILI Creator" } ?: "ZILI Creator").take(50),
                    "authorHandle" to (actorProfile?.handle?.ifBlank { "@zilicreator" } ?: "@zilicreator").take(32),
                    "authorAvatarPreset" to (actorProfile?.avatarPreset?.ifBlank { "neon_purple" } ?: "neon_purple").take(40),
                    "text" to cleanText,
                    "visibility" to "public",
                    "likesCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            if (!video.isCuratedSample) {
                db.collection("videos").document(video.id).update(
                    mapOf(
                        "commentsCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                if (video.creatorId != uid) {
                    sendNotificationInternal(
                        recipientId = video.creatorId,
                        actorProfile = actorProfile,
                        actorUid = uid,
                        category = "comment",
                        message = "commented: \"${cleanText.take(60)}\"",
                        videoId = video.id
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFollow(
        targetCreatorId: String,
        targetName: String,
        targetHandle: String,
        targetAvatarPreset: String,
        currentlyFollowing: Boolean,
        actorProfile: PublicProfile?
    ): Result<Unit> {
        var path = "follows"
        return try {
            val uid = requireUserId()
            require(uid != targetCreatorId) { "You cannot follow yourself." }
            val followId = "${uid}_$targetCreatorId"
            val followRef = db.collection("follows").document(followId)
            path = followRef.path

            if (currentlyFollowing) {
                followRef.delete().await()
                db.collection("public_profiles").document(uid).update(
                    mapOf(
                        "followingCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                if (!targetCreatorId.startsWith("curated_")) {
                    db.collection("public_profiles").document(targetCreatorId).update(
                        mapOf(
                            "followersCount" to FieldValue.increment(-1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else {
                followRef.set(
                    mapOf(
                        "followerId" to uid,
                        "followingId" to targetCreatorId,
                        "followingName" to targetName.ifBlank { "Creator" }.take(50),
                        "followingHandle" to targetHandle.ifBlank { "@creator" }.take(32),
                        "followingAvatarPreset" to targetAvatarPreset.ifBlank { "neon_purple" }.take(40),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                db.collection("public_profiles").document(uid).update(
                    mapOf(
                        "followingCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                if (!targetCreatorId.startsWith("curated_")) {
                    db.collection("public_profiles").document(targetCreatorId).update(
                        mapOf(
                            "followersCount" to FieldValue.increment(1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                    sendNotificationInternal(
                        recipientId = targetCreatorId,
                        actorProfile = actorProfile,
                        actorUid = uid,
                        category = "follow",
                        message = "started following you",
                        videoId = null
                    )
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAiCreation(
        kind: String,
        prompt: String,
        title: String,
        hook: String,
        scriptBody: String,
        hashtags: List<String>,
        localImagePath: String?
    ): Result<String> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("ai_creations").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "kind" to if (kind == "photo") "photo" else "video_script",
                "prompt" to prompt.trim().take(500),
                "title" to title.trim().ifBlank { "AI Creation" }.take(120),
                "hook" to hook.trim().take(400),
                "scriptBody" to scriptBody.trim().take(4000),
                "hashtags" to hashtags.take(10),
                "localImagePath" to localImagePath?.take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAiCreation(creationId: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("ai_creations").document(creationId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId).update(
                mapOf(
                    "read" to true,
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

    suspend fun markAllNotificationsRead(notifications: List<AppNotification>): Result<Unit> {
        return try {
            requireUserId()
            val unread = notifications.filter { !it.read && it.id.isNotBlank() }
            if (unread.isEmpty()) return Result.success(Unit)
            val batch = db.batch()
            unread.forEach { notif ->
                val ref = db.collection("notifications").document(notif.id)
                batch.update(ref, mapOf("read" to true, "updatedAt" to FieldValue.serverTimestamp()))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications")
            Result.failure(e)
        }
    }

    private suspend fun sendNotificationInternal(
        recipientId: String,
        actorProfile: PublicProfile?,
        actorUid: String,
        category: String,
        message: String,
        videoId: String?
    ) {
        val notifRef = db.collection("notifications").document()
        val payload = mapOf(
            "recipientId" to recipientId,
            "actorId" to actorUid,
            "actorName" to (actorProfile?.displayName?.ifBlank { "ZILI Creator" } ?: "ZILI Creator").take(50),
            "actorHandle" to (actorProfile?.handle?.ifBlank { "@zilicreator" } ?: "@zilicreator").take(32),
            "actorAvatarPreset" to (actorProfile?.avatarPreset?.ifBlank { "neon_purple" } ?: "neon_purple").take(40),
            "category" to category,
            "message" to message.take(200),
            "videoId" to videoId?.take(128),
            "read" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }
        notifRef.set(payload).await()
    }
}
