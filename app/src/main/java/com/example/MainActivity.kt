package com.example

import android.media.AudioManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.signOutUser
import com.example.data.ClipPulseRepository
import com.example.data.UiState
import com.example.ui.AppTab
import com.example.ui.ClipPulseViewModel
import com.example.ui.screens.CommentsBottomSheet
import com.example.ui.screens.CreateScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.HomeFeedScreen
import com.example.ui.screens.InboxScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.ClipPulseTheme
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.CyanWave
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PureWhite
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        volumeControlStream = AudioManager.STREAM_MUSIC
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            ClipPulseTheme {
                ClipPulseRoot()
            }
        }
    }
}

@Composable
private fun ClipPulseRoot() {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                currentUser = Firebase.auth.currentUser
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            ClipPulseAuthenticatedApp(user = user)
        }
    }
}

@Composable
private fun ClipPulseAuthenticatedApp(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: ClipPulseViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ClipPulseViewModel(
                    repository = ClipPulseRepository(db),
                    currentUserId = user.uid,
                    initialDisplayName = user.displayName.orEmpty(),
                    initialEmail = user.email.orEmpty(),
                    initialAvatarUrl = user.photoUrl?.toString()
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val myVideosState by viewModel.myVideosState.collectAsStateWithLifecycle()
    val likedVideosState by viewModel.likedVideosState.collectAsStateWithLifecycle()
    val savedVideosState by viewModel.savedVideosState.collectAsStateWithLifecycle()
    val followingState by viewModel.followingState.collectAsStateWithLifecycle()
    val commentsState by viewModel.commentsState.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notificationsState.collectAsStateWithLifecycle()
    val allClips by viewModel.allClips.collectAsStateWithLifecycle()
    val feedClips by viewModel.feedClips.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedIds.collectAsStateWithLifecycle()
    val savedIds by viewModel.savedIds.collectAsStateWithLifecycle()
    val followedIds by viewModel.followedIds.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.message) {
        val msg = uiState.message
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    // Back handler on secondary tabs returns cleanly to Home
    if (uiState.activeTab != AppTab.HOME) {
        BackHandler {
            viewModel.selectTab(AppTab.HOME)
        }
    }

    val allUserComments = (commentsState as? UiState.Success)?.data.orEmpty()
    val commentCountsByClip = remember(allUserComments) {
        allUserComments.groupingBy { it.videoId }.eachCount()
    }

    Scaffold(
        containerColor = ObsidianVoid,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            ClipPulseBottomBar(
                activeTab = uiState.activeTab,
                onSelectTab = viewModel::selectTab
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            when (uiState.activeTab) {
                AppTab.HOME -> {
                    HomeFeedScreen(
                        clips = feedClips,
                        feedFilter = uiState.feedFilter,
                        isMuted = uiState.isMuted,
                        isPaused = uiState.isPaused,
                        isScreenActive = uiState.activeTab == AppTab.HOME,
                        targetClipId = uiState.targetClipId,
                        likedIds = likedIds,
                        savedIds = savedIds,
                        followedIds = followedIds,
                        commentCountsByClip = commentCountsByClip,
                        onSelectFilter = viewModel::selectFeedFilter,
                        onToggleMute = viewModel::toggleMute,
                        onTogglePause = viewModel::togglePause,
                        onSetPaused = viewModel::setPaused,
                        onConsumeTargetClip = viewModel::consumeTargetClip,
                        onLike = viewModel::toggleLike,
                        onDoubleTapLike = viewModel::likeFromDoubleTap,
                        onSave = viewModel::toggleSave,
                        onFollow = viewModel::toggleFollow,
                        onOpenComments = { clip -> viewModel.openComments(clip.id) },
                        onOpenSearch = { viewModel.selectTab(AppTab.DISCOVER) },
                        onTagClick = { tag ->
                            viewModel.updateSearchQuery(tag)
                            viewModel.selectTab(AppTab.DISCOVER)
                        }
                    )
                }
                AppTab.DISCOVER -> {
                    DiscoverScreen(
                        allClips = allClips,
                        searchQuery = uiState.searchQuery,
                        selectedCategory = uiState.selectedCategory,
                        likedIds = likedIds,
                        onSearchChange = viewModel::updateSearchQuery,
                        onSelectCategory = viewModel::selectCategory,
                        onClipClick = { clip -> viewModel.openClipInFeed(clip.id) }
                    )
                }
                AppTab.CREATE -> {
                    CreateScreen(
                        isPublishing = uiState.isPublishing,
                        onPublish = { caption, hashtags, sound, url, thumb, cat, local, dur, onDone ->
                            viewModel.publishVideo(
                                caption = caption,
                                hashtags = hashtags,
                                soundName = sound,
                                videoUrl = url,
                                thumbnailKey = thumb,
                                category = cat,
                                localOnly = local,
                                durationSec = dur,
                                onPublished = onDone
                            )
                        }
                    )
                }
                AppTab.INBOX -> {
                    InboxScreen(
                        notificationsState = notificationsState,
                        onNotificationClick = { notif ->
                            val target = notif.targetVideoId
                            if (!target.isNullOrBlank()) {
                                viewModel.openClipInFeed(target)
                            }
                        },
                        onClearAll = viewModel::clearAllNotifications
                    )
                }
                AppTab.PROFILE -> {
                    ProfileScreen(
                        profile = (profileState as? UiState.Success)?.data,
                        fallbackName = viewModel.defaultDisplayName,
                        fallbackHandle = viewModel.defaultHandle,
                        fallbackAvatarUrl = viewModel.userAvatarUrl,
                        myVideos = (myVideosState as? UiState.Success)?.data.orEmpty(),
                        likedVideos = (likedVideosState as? UiState.Success)?.data.orEmpty(),
                        savedVideos = (savedVideosState as? UiState.Success)?.data.orEmpty(),
                        followingCount = (followingState as? UiState.Success)?.data?.size ?: 0,
                        isSavingProfile = uiState.isSavingProfile,
                        onOpenVideoId = { id -> viewModel.openClipInFeed(id) },
                        onDeleteMyVideo = viewModel::deleteVideo,
                        onSaveProfile = viewModel::updateProfile,
                        onSignOut = {
                            signOutUser(credentialManager = credentialManager, scope = scope)
                        }
                    )
                }
            }
        }
    }

    val activeCommentClip = uiState.activeCommentClipId?.let { id ->
        allClips.firstOrNull { it.id == id }
    }
    if (activeCommentClip != null) {
        val clipComments = allUserComments.filter { it.videoId == activeCommentClip.id }
        CommentsBottomSheet(
            clip = activeCommentClip,
            userComments = clipComments,
            onDismiss = { viewModel.openComments(null) },
            onPostComment = { text -> viewModel.postComment(activeCommentClip, text) },
            onDeleteComment = viewModel::deleteComment
        )
    }
}

@Composable
private fun ClipPulseBottomBar(
    activeTab: AppTab,
    onSelectTab: (AppTab) -> Unit
) {
    Surface(
        color = ObsidianVoid,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
            HorizontalDivider(color = ObsidianOutline.copy(alpha = 0.6f), thickness = 0.75.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavItem(
                    label = stringResource(R.string.nav_home),
                    selected = activeTab == AppTab.HOME,
                    selectedIcon = Icons.Rounded.Home,
                    unselectedIcon = Icons.Outlined.Home,
                    onClick = { onSelectTab(AppTab.HOME) },
                    testTag = "nav_home_tab"
                )
                BottomNavItem(
                    label = stringResource(R.string.nav_discover),
                    selected = activeTab == AppTab.DISCOVER,
                    selectedIcon = Icons.Rounded.Explore,
                    unselectedIcon = Icons.Outlined.Explore,
                    onClick = { onSelectTab(AppTab.DISCOVER) },
                    testTag = "nav_discover_tab"
                )
                CreatePulseButton(
                    selected = activeTab == AppTab.CREATE,
                    onClick = { onSelectTab(AppTab.CREATE) }
                )
                BottomNavItem(
                    label = stringResource(R.string.nav_inbox),
                    selected = activeTab == AppTab.INBOX,
                    selectedIcon = Icons.Rounded.Notifications,
                    unselectedIcon = Icons.Outlined.Notifications,
                    onClick = { onSelectTab(AppTab.INBOX) },
                    testTag = "nav_inbox_tab"
                )
                BottomNavItem(
                    label = stringResource(R.string.nav_profile),
                    selected = activeTab == AppTab.PROFILE,
                    selectedIcon = Icons.Rounded.Person,
                    unselectedIcon = Icons.Outlined.Person,
                    onClick = { onSelectTab(AppTab.PROFILE) },
                    testTag = "nav_profile_tab"
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    selected: Boolean,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = if (selected) selectedIcon else unselectedIcon,
            contentDescription = label,
            tint = if (selected) PureWhite else MutedSlate,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) PureWhite else MutedSlate,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun CreatePulseButton(
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag("nav_create_tab")
    ) {
        // Iconic dual-edge Cyan / Coral split offset pill
        Box(
            modifier = Modifier
                .offset(x = (-4).dp)
                .width(46.dp)
                .height(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(CyanWave)
        )
        Box(
            modifier = Modifier
                .offset(x = 4.dp)
                .width(46.dp)
                .height(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(CoralPulse)
        )
        Box(
            modifier = Modifier
                .width(46.dp)
                .height(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (selected) CoralPulse else PureWhite),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.nav_create),
                tint = if (selected) PureWhite else Color(0xFF07080B),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
