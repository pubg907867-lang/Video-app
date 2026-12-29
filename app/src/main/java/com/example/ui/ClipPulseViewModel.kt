package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivityNotification
import com.example.data.ClipPulseRepository
import com.example.data.FeedClip
import com.example.data.FollowedCreator
import com.example.data.StarterClips
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.VideoBookmark
import com.example.data.VideoCategory
import com.example.data.VideoComment
import com.example.data.VideoPost
import com.example.data.toFeedClip
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab {
    HOME, DISCOVER, CREATE, INBOX, PROFILE
}

enum class FeedFilter {
    FOLLOWING, FOR_YOU
}

data class ClipPulseUiState(
    val activeTab: AppTab = AppTab.HOME,
    val feedFilter: FeedFilter = FeedFilter.FOR_YOU,
    val isMuted: Boolean = false,
    val isPaused: Boolean = false,
    val targetClipId: String? = null,
    val activeCommentClipId: String? = null,
    val searchQuery: String = "",
    val selectedCategory: VideoCategory? = null,
    val message: String? = null,
    val isPublishing: Boolean = false,
    val isSavingProfile: Boolean = false
)

class ClipPulseViewModel(
    private val repository: ClipPulseRepository,
    private val currentUserId: String,
    initialDisplayName: String,
    initialEmail: String,
    initialAvatarUrl: String?
) : ViewModel() {

    private val _uiState = MutableStateFlow(ClipPulseUiState())
    val uiState: StateFlow<ClipPulseUiState> = _uiState.asStateFlow()

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .asUiState("Failed to load profile")

    val myVideosState: StateFlow<UiState<List<VideoPost>>> = repository.observeMyVideos(currentUserId)
        .asUiState("Failed to load your clips")

    val likedVideosState: StateFlow<UiState<List<VideoBookmark>>> = repository.observeLikedVideos(currentUserId)
        .asUiState("Failed to load liked clips")

    val savedVideosState: StateFlow<UiState<List<VideoBookmark>>> = repository.observeSavedVideos(currentUserId)
        .asUiState("Failed to load saved clips")

    val followingState: StateFlow<UiState<List<FollowedCreator>>> = repository.observeFollowing(currentUserId)
        .asUiState("Failed to load following list")

    val commentsState: StateFlow<UiState<List<VideoComment>>> = repository.observeComments(currentUserId)
        .asUiState("Failed to load comments")

    val notificationsState: StateFlow<UiState<List<ActivityNotification>>> = repository.observeNotifications(currentUserId)
        .asUiState("Failed to load activity")

    val allClips: StateFlow<List<FeedClip>> = myVideosState
        .map { state ->
            val userClips = (state as? UiState.Success)?.data?.map { it.toFeedClip() }.orEmpty()
            userClips + StarterClips.items
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = StarterClips.items
        )

    val likedIds: StateFlow<Set<String>> = likedVideosState
        .map { state -> (state as? UiState.Success)?.data?.map { it.videoId }?.toSet().orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    val savedIds: StateFlow<Set<String>> = savedVideosState
        .map { state -> (state as? UiState.Success)?.data?.map { it.videoId }?.toSet().orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    val followedIds: StateFlow<Set<String>> = followingState
        .map { state -> (state as? UiState.Success)?.data?.map { it.creatorId }?.toSet().orEmpty() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    val feedClips: StateFlow<List<FeedClip>> = combine(
        allClips,
        followedIds,
        _uiState
    ) { clips, followed, ui ->
        when (ui.feedFilter) {
            FeedFilter.FOR_YOU -> clips
            FeedFilter.FOLLOWING -> clips.filter { it.creatorId in followed || it.isUserCreated }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), StarterClips.items)

    val defaultDisplayName: String = initialDisplayName.ifBlank {
        initialEmail.substringBefore("@").ifBlank { "Creator" }
    }
    val defaultHandle: String = initialEmail.substringBefore("@")
        .lowercase()
        .replace(Regex("[^a-z0-9_.]"), "_")
        .trim('_')
        .let { if (it.length >= 2) it else "creator_${currentUserId.take(5)}" }
    val userAvatarUrl: String? = initialAvatarUrl

    init {
        viewModelScope.launch {
            repository.ensureProfile(
                displayName = defaultDisplayName,
                handle = defaultHandle,
                avatarUrl = initialAvatarUrl
            )
        }
    }

    private fun <T> Flow<T>.asUiState(fallbackMessage: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                emit(UiState.Error(rootError.localizedMessage ?: fallbackMessage))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectFeedFilter(filter: FeedFilter) {
        _uiState.update { it.copy(feedFilter = filter, isPaused = false, targetClipId = null) }
    }

    fun toggleMute() {
        _uiState.update { it.copy(isMuted = !it.isMuted) }
    }

    fun togglePause() {
        _uiState.update { it.copy(isPaused = !it.isPaused) }
    }

    fun setPaused(paused: Boolean) {
        _uiState.update { it.copy(isPaused = paused) }
    }

    fun openClipInFeed(clipId: String) {
        _uiState.update {
            it.copy(
                activeTab = AppTab.HOME,
                feedFilter = FeedFilter.FOR_YOU,
                targetClipId = clipId,
                isPaused = false
            )
        }
    }

    fun consumeTargetClip() {
        _uiState.update { it.copy(targetClipId = null) }
    }

    fun openComments(clipId: String?) {
        _uiState.update { it.copy(activeCommentClipId = clipId) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectCategory(category: VideoCategory?) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }

    private fun showMessage(msg: String) {
        _uiState.update { it.copy(message = msg) }
    }

    fun toggleLike(clip: FeedClip) {
        val isCurrentlyLiked = clip.id in likedIds.value
        viewModelScope.launch {
            repository.toggleLike(clip, isCurrentlyLiked)
                .onFailure { showMessage("Could not update like. Check your connection.") }
        }
    }

    fun likeFromDoubleTap(clip: FeedClip) {
        if (clip.id !in likedIds.value) {
            toggleLike(clip)
        }
    }

    fun toggleSave(clip: FeedClip) {
        val isCurrentlySaved = clip.id in savedIds.value
        viewModelScope.launch {
            repository.toggleSave(clip, isCurrentlySaved)
                .onSuccess {
                    showMessage(if (isCurrentlySaved) "Removed from saved" else "Saved to your profile")
                }
                .onFailure { showMessage("Could not update bookmark.") }
        }
    }

    fun toggleFollow(clip: FeedClip) {
        if (clip.isUserCreated) return
        val isCurrentlyFollowing = clip.creatorId in followedIds.value
        viewModelScope.launch {
            repository.toggleFollow(
                creatorId = clip.creatorId,
                creatorHandle = clip.creatorHandle,
                creatorName = clip.creatorName,
                currentlyFollowing = isCurrentlyFollowing
            ).onSuccess {
                showMessage(if (isCurrentlyFollowing) "Unfollowed @${clip.creatorHandle}" else "Following @${clip.creatorHandle}")
            }.onFailure {
                showMessage("Could not update follow status.")
            }
        }
    }

    fun postComment(clip: FeedClip, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val profile = (profileState.value as? UiState.Success)?.data
        val authorName = profile?.displayName?.ifBlank { defaultDisplayName } ?: defaultDisplayName
        val authorHandle = profile?.handle?.ifBlank { defaultHandle } ?: defaultHandle
        viewModelScope.launch {
            repository.addComment(clip, authorName, authorHandle, trimmed)
                .onFailure { showMessage("Could not post comment.") }
        }
    }

    fun deleteComment(commentId: String) {
        viewModelScope.launch {
            repository.deleteComment(commentId)
                .onFailure { showMessage("Could not delete comment.") }
        }
    }

    fun publishVideo(
        caption: String,
        hashtags: String,
        soundName: String,
        videoUrl: String,
        thumbnailKey: String,
        category: VideoCategory,
        localOnly: Boolean,
        durationSec: Int,
        onPublished: () -> Unit
    ) {
        val profile = (profileState.value as? UiState.Success)?.data
        val creatorName = profile?.displayName?.ifBlank { defaultDisplayName } ?: defaultDisplayName
        val creatorHandle = profile?.handle?.ifBlank { defaultHandle } ?: defaultHandle
        _uiState.update { it.copy(isPublishing = true) }
        viewModelScope.launch {
            repository.publishVideo(
                creatorName = creatorName,
                creatorHandle = creatorHandle,
                caption = caption,
                hashtags = hashtags,
                soundName = soundName,
                videoUrl = videoUrl,
                thumbnailKey = thumbnailKey,
                category = category,
                localOnly = localOnly,
                durationSec = durationSec
            ).onSuccess { newId ->
                _uiState.update {
                    it.copy(
                        isPublishing = false,
                        activeTab = AppTab.HOME,
                        feedFilter = FeedFilter.FOR_YOU,
                        targetClipId = newId,
                        isPaused = false,
                        message = "Your reel is live in your feed!"
                    )
                }
                onPublished()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isPublishing = false,
                        message = err.localizedMessage ?: "Failed to publish clip."
                    )
                }
            }
        }
    }

    fun deleteVideo(videoId: String) {
        viewModelScope.launch {
            repository.deleteVideo(videoId)
                .onSuccess { showMessage("Clip removed from your profile.") }
                .onFailure { showMessage("Could not delete clip.") }
        }
    }

    fun updateProfile(displayName: String, handle: String, bio: String, onDone: () -> Unit) {
        _uiState.update { it.copy(isSavingProfile = true) }
        viewModelScope.launch {
            repository.updateProfile(displayName, handle, bio)
                .onSuccess {
                    _uiState.update { it.copy(isSavingProfile = false, message = "Profile updated!") }
                    onDone()
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isSavingProfile = false,
                            message = err.localizedMessage ?: "Could not update profile."
                        )
                    }
                }
        }
    }

    fun clearAllNotifications() {
        val ids = (notificationsState.value as? UiState.Success)?.data?.map { it.id }.orEmpty()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.clearNotifications(ids)
                .onSuccess { showMessage("Activity cleared.") }
                .onFailure { showMessage("Could not clear activity.") }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
