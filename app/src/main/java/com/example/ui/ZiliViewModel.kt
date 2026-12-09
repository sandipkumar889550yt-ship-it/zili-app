package com.example.ui

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.AiCreation
import com.example.data.AiStudioRepository
import com.example.data.AiVideoBlueprint
import com.example.data.AppNotification
import com.example.data.CuratedFeedCatalog
import com.example.data.FollowEdge
import com.example.data.PublicProfile
import com.example.data.ShortVideo
import com.example.data.UiState
import com.example.data.UserSettings
import com.example.data.VideoComment
import com.example.data.VideoInteraction
import com.example.data.ZiliRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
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

class ZiliViewModel(
    private val repository: ZiliRepository,
    private val aiRepository: AiStudioRepository,
    val currentUserId: String
) : ViewModel() {

    private fun Throwable.isPureCancellation(): Boolean =
        this is CancellationException &&
            generateSequence<Throwable>(this) { it.cause }.none { it is FirebaseFirestoreException }

    private fun <T> Flow<T>.toUiStateFlow(initial: UiState<T> = UiState.Loading): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                if (error.isPureCancellation()) throw error
                val firestoreError = generateSequence<Throwable>(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                val rootError = firestoreError ?: error
                Log.w(TAG, "Stream error", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load data"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = initial
            )

    val myProfile: StateFlow<PublicProfile?> = repository.observeMyProfile(currentUserId)
        .catch { error ->
            if (error.isPureCancellation()) throw error
            Log.w(TAG, "Failed observing my profile", error)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val userSettings: StateFlow<UserSettings?> = repository.observeUserSettings(currentUserId)
        .catch { error ->
            if (error.isPureCancellation()) throw error
            Log.w(TAG, "Failed observing settings", error)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), null)

    val allPublicProfiles: StateFlow<List<PublicProfile>> = repository.observeAllPublicProfiles()
        .map { remote ->
            val remoteIds = remote.map { it.userId }.toSet()
            remote + CuratedFeedCatalog.curatedCreators.filterNot { it.userId in remoteIds }
        }
        .catch { error ->
            if (error.isPureCancellation()) throw error
            emit(CuratedFeedCatalog.curatedCreators)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), CuratedFeedCatalog.curatedCreators)

    val feedVideos: StateFlow<UiState<List<ShortVideo>>> = repository.observePublicVideos()
        .map { remoteVideos ->
            val myVideos = remoteVideos.filter { it.creatorId == currentUserId }
            val otherRemote = remoteVideos.filter { it.creatorId != currentUserId }
            myVideos + otherRemote + CuratedFeedCatalog.starterVideos
        }
        .toUiStateFlow()

    val myVideos: StateFlow<List<ShortVideo>> = repository.observeMyVideos(currentUserId)
        .catch { error ->
            if (error.isPureCancellation()) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val likedInteractions: StateFlow<List<VideoInteraction>> = repository.observeLikedVideos(currentUserId)
        .catch { error ->
            if (error.isPureCancellation()) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val savedInteractions: StateFlow<List<VideoInteraction>> = repository.observeSavedVideos(currentUserId)
        .catch { error ->
            if (error.isPureCancellation()) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val followingEdges: StateFlow<List<FollowEdge>> = repository.observeFollowing(currentUserId)
        .catch { error ->
            if (error.isPureCancellation()) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val followerEdges: StateFlow<List<FollowEdge>> = repository.observeFollowers(currentUserId)
        .catch { error ->
            if (error.isPureCancellation()) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val notifications: StateFlow<UiState<List<AppNotification>>> = repository.observeNotifications(currentUserId)
        .toUiStateFlow()

    val aiCreations: StateFlow<List<AiCreation>> = repository.observeAiCreations(currentUserId)
        .catch { error ->
            if (error.isPureCancellation()) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    // Active video comments drawer state
    private val _activeCommentVideoId = MutableStateFlow<String?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeVideoComments: StateFlow<UiState<List<VideoComment>>> = _activeCommentVideoId
        .flatMapLatest { videoId ->
            if (videoId == null) flowOf(UiState.Success(emptyList()))
            else repository.observeComments(videoId)
                .map<List<VideoComment>, UiState<List<VideoComment>>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Failed loading comments"))
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(emptyList()))

    // AI Studio UI states
    private val _aiScriptState = MutableStateFlow<UiState<AiVideoBlueprint>?>(null)
    val aiScriptState: StateFlow<UiState<AiVideoBlueprint>?> = _aiScriptState.asStateFlow()

    private val _aiPhotoState = MutableStateFlow<UiState<Pair<Bitmap, String?>>?>(null)
    val aiPhotoState: StateFlow<UiState<Pair<Bitmap, String?>>?> = _aiPhotoState.asStateFlow()

    // Pending teleprompter script passed from AI Studio to CameraX Recorder
    private val _teleprompterScript = MutableStateFlow<AiVideoBlueprint?>(null)
    val teleprompterScript: StateFlow<AiVideoBlueprint?> = _teleprompterScript.asStateFlow()

    // User-facing feedback message (Snackbar / Toast)
    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    val unreadNotificationsCount: StateFlow<Int> = notifications.map { state ->
        (state as? UiState.Success)?.data?.count { !it.read } ?: 0
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), 0)

    val likedVideoIds: StateFlow<Set<String>> = likedInteractions
        .map { list -> list.map { it.videoId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    val savedVideoIds: StateFlow<Set<String>> = savedInteractions
        .map { list -> list.map { it.videoId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    val followingIds: StateFlow<Set<String>> = followingEdges
        .map { list -> list.map { it.followingId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    init {
        viewModelScope.launch {
            repository.ensureUserProfileOnSignIn()
        }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun postActionMessage(msg: String) {
        _actionMessage.value = msg
    }

    fun completeOnboardingProfile(displayName: String, handle: String, bio: String) {
        viewModelScope.launch {
            repository.ensureUserProfileOnSignIn(displayName, handle, bio)
            val result = repository.updateMyProfile(
                displayName = displayName,
                handle = handle,
                bio = bio,
                avatarPreset = myProfile.value?.avatarPreset ?: "neon_purple"
            )
            result.onSuccess {
                _actionMessage.value = "Profile updated!"
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not save profile."
            }
        }
    }

    fun updateProfile(displayName: String, handle: String, bio: String, avatarPreset: String) {
        viewModelScope.launch {
            repository.updateMyProfile(displayName, handle, bio, avatarPreset)
                .onSuccess { _actionMessage.value = "Profile saved" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to update profile" }
        }
    }

    fun updateSettings(settings: UserSettings) {
        viewModelScope.launch {
            repository.updateUserSettings(settings)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed saving settings" }
        }
    }

    fun openCommentsForVideo(videoId: String?) {
        _activeCommentVideoId.value = videoId
    }

    fun toggleLike(video: ShortVideo) {
        viewModelScope.launch {
            val liked = video.id in likedVideoIds.value
            repository.toggleLike(video, liked, myProfile.value)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not update like" }
        }
    }

    fun toggleSave(video: ShortVideo) {
        viewModelScope.launch {
            val saved = video.id in savedVideoIds.value
            repository.toggleSave(video, saved)
                .onSuccess {
                    _actionMessage.value = if (saved) "Removed from Saved" else "Saved to your profile"
                }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Could not save video" }
        }
    }

    fun recordShare(video: ShortVideo) {
        viewModelScope.launch {
            repository.recordShare(video)
        }
    }

    fun recordView(video: ShortVideo) {
        viewModelScope.launch {
            repository.recordView(video)
        }
    }

    fun addComment(video: ShortVideo, text: String) {
        viewModelScope.launch {
            repository.addComment(video, text, myProfile.value)
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to post comment" }
        }
    }

    fun toggleFollow(
        creatorId: String,
        creatorName: String,
        creatorHandle: String,
        creatorAvatarPreset: String
    ) {
        if (creatorId == currentUserId) return
        viewModelScope.launch {
            val isFollowing = creatorId in followingIds.value
            repository.toggleFollow(
                targetCreatorId = creatorId,
                targetName = creatorName,
                targetHandle = creatorHandle,
                targetAvatarPreset = creatorAvatarPreset,
                currentlyFollowing = isFollowing,
                actorProfile = myProfile.value
            ).onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not update follow status"
            }
        }
    }

    fun publishVideo(
        caption: String,
        hashtagsInput: String,
        videoUrl: String,
        coverPreset: String,
        musicTitle: String,
        durationSec: Long,
        visibility: String = "public",
        aiGenerated: Boolean = false,
        onPublished: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val tags = hashtagsInput.split(" ", ",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
            repository.publishVideo(
                profile = myProfile.value,
                caption = caption,
                hashtags = tags,
                videoUrl = videoUrl,
                coverPreset = coverPreset,
                musicTitle = musicTitle,
                durationSec = durationSec,
                visibility = visibility,
                aiGenerated = aiGenerated
            ).onSuccess {
                _actionMessage.value = "Reel published to ZILI!"
                onPublished()
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Failed to publish video"
            }
        }
    }

    fun deleteVideo(videoId: String) {
        viewModelScope.launch {
            repository.deleteVideo(videoId)
                .onSuccess { _actionMessage.value = "Video deleted" }
                .onFailure { _actionMessage.value = it.localizedMessage ?: "Failed to delete video" }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notificationId)
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            val list = (notifications.value as? UiState.Success)?.data ?: emptyList()
            repository.markAllNotificationsRead(list)
                .onSuccess { _actionMessage.value = "All notifications marked as read" }
        }
    }

    fun generateAiVideoScript(topic: String, durationSeconds: Int, styleVibe: String) {
        viewModelScope.launch {
            _aiScriptState.value = UiState.Loading
            aiRepository.generateVideoBlueprint(topic, durationSeconds, styleVibe)
                .onSuccess { blueprint ->
                    _aiScriptState.value = UiState.Success(blueprint)
                    val body = buildString {
                        appendLine("Scenes:")
                        blueprint.scenes.forEach { appendLine("• $it") }
                        appendLine()
                        appendLine("Voiceover:")
                        appendLine(blueprint.voiceover)
                        appendLine()
                        append("Audio Vibe: ${blueprint.audioVibe}")
                    }
                    repository.saveAiCreation(
                        kind = "video_script",
                        prompt = topic,
                        title = blueprint.title,
                        hook = blueprint.hook,
                        scriptBody = body,
                        hashtags = blueprint.hashtags,
                        localImagePath = null
                    )
                }
                .onFailure { err ->
                    _aiScriptState.value = UiState.Error(err.localizedMessage ?: "AI script generation failed.")
                }
        }
    }

    fun generateAiPhoto(
        context: Context,
        prompt: String,
        stylePreset: String,
        referenceBitmap: Bitmap? = null
    ) {
        viewModelScope.launch {
            _aiPhotoState.value = UiState.Loading
            aiRepository.generateAiPhoto(prompt, stylePreset, referenceBitmap)
                .onSuccess { bitmap ->
                    val savedPath = aiRepository.saveBitmapToInternalStorage(context, bitmap)
                    _aiPhotoState.value = UiState.Success(bitmap to savedPath)
                    repository.saveAiCreation(
                        kind = "photo",
                        prompt = prompt,
                        title = prompt.take(60),
                        hook = "AI Studio • $stylePreset",
                        scriptBody = "Generated 9:16 visual ($stylePreset)",
                        hashtags = listOf("#aiart", "#zili", "#nanobanana"),
                        localImagePath = savedPath
                    )
                }
                .onFailure { err ->
                    _aiPhotoState.value = UiState.Error(err.localizedMessage ?: "AI photo generation failed.")
                }
        }
    }

    fun setTeleprompterBlueprint(blueprint: AiVideoBlueprint?) {
        _teleprompterScript.value = blueprint
    }

    fun deleteAiCreation(creationId: String) {
        viewModelScope.launch {
            repository.deleteAiCreation(creationId)
                .onSuccess { _actionMessage.value = "Creation deleted" }
        }
    }

    companion object {
        private const val TAG = "ZiliViewModel"
        private const val STOP_TIMEOUT_MILLIS = 5000L

        fun provideFactory(
            context: Context,
            currentUserId: String
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val appContext = context.applicationContext
                val db = FirebaseFirestore.getInstance(
                    appContext.getString(R.string.firestore_database_id)
                )
                ZiliViewModel(
                    repository = ZiliRepository(db),
                    aiRepository = AiStudioRepository(),
                    currentUserId = currentUserId
                )
            }
        }
    }
}
