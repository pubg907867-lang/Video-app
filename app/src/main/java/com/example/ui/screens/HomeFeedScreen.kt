package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.example.R
import com.example.data.FeedClip
import com.example.data.formatCompactCount
import com.example.data.thumbnailResForKey
import com.example.ui.FeedFilter
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.CyanWave
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftWhite
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun HomeFeedScreen(
    clips: List<FeedClip>,
    feedFilter: FeedFilter,
    isMuted: Boolean,
    isPaused: Boolean,
    isScreenActive: Boolean,
    targetClipId: String?,
    likedIds: Set<String>,
    savedIds: Set<String>,
    followedIds: Set<String>,
    commentCountsByClip: Map<String, Int>,
    onSelectFilter: (FeedFilter) -> Unit,
    onToggleMute: () -> Unit,
    onTogglePause: () -> Unit,
    onSetPaused: (Boolean) -> Unit,
    onConsumeTargetClip: () -> Unit,
    onLike: (FeedClip) -> Unit,
    onDoubleTapLike: (FeedClip) -> Unit,
    onSave: (FeedClip) -> Unit,
    onFollow: (FeedClip) -> Unit,
    onOpenComments: (FeedClip) -> Unit,
    onOpenSearch: () -> Unit,
    onTagClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val pagerState = rememberPagerState(initialPage = 0, pageCount = { clips.size })

    LaunchedEffect(targetClipId, clips) {
        if (targetClipId != null) {
            val idx = clips.indexOfFirst { it.id == targetClipId }
            if (idx >= 0) {
                pagerState.scrollToPage(idx)
                onConsumeTargetClip()
            } else {
                // Allow a brief window for Firestore snapshot updates before clearing missing clip targets
                delay(2500L)
                val retryIdx = clips.indexOfFirst { it.id == targetClipId }
                if (retryIdx >= 0) {
                    pagerState.scrollToPage(retryIdx)
                }
                onConsumeTargetClip()
            }
        }
    }

    LaunchedEffect(clips.size) {
        if (clips.isNotEmpty() && pagerState.currentPage >= clips.size) {
            pagerState.scrollToPage(0)
        }
    }

    var isBuffering by remember { mutableStateOf(true) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    var hasRenderedFirstFrame by remember { mutableStateOf(false) }
    var hasAudioTrack by remember { mutableStateOf(true) }
    var currentPosMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(15_000L) }
    var retryCounter by remember { mutableStateOf(0) }
    var isLifecycleResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    val handleToggleMute: () -> Unit = {
        if (isMuted) {
            try {
                val vol = audioManager?.getStreamVolume(AudioManager.STREAM_MUSIC) ?: -1
                if (vol == 0) {
                    audioManager?.adjustStreamVolume(
                        AudioManager.STREAM_MUSIC,
                        AudioManager.ADJUST_RAISE,
                        AudioManager.FLAG_SHOW_UI
                    )
                }
            } catch (_: Exception) {
                // Ignore if device restricts volume changes.
            }
        }
        onToggleMute()
    }

    val exoPlayer = remember(context) {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
        ExoPlayer.Builder(context)
            .setAudioAttributes(audioAttributes, /* handleAudioFocus = */ true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                repeatMode = Player.REPEAT_MODE_ONE
            }
    }

    val currentIsMuted by rememberUpdatedState(isMuted)

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    playbackError = null
                    durationMs = exoPlayer.duration.takeIf { it > 0 } ?: 15_000L
                    exoPlayer.volume = if (currentIsMuted) 0f else 1f
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                hasAudioTrack = tracks.groups.any { group ->
                    group.type == C.TRACK_TYPE_AUDIO && group.length > 0
                }
            }

            override fun onRenderedFirstFrame() {
                hasRenderedFirstFrame = true
                playbackError = null
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                playbackError = "Video unavailable right now"
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    DisposableEffect(lifecycleOwner, exoPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isLifecycleResumed = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                    isLifecycleResumed = false
                    exoPlayer.pause()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val activeClip = clips.getOrNull(pagerState.settledPage)

    LaunchedEffect(activeClip?.id, activeClip?.videoUrl, retryCounter) {
        if (activeClip != null) {
            hasRenderedFirstFrame = false
            hasAudioTrack = true
            playbackError = null
            isBuffering = true
            currentPosMs = 0L
            durationMs = (activeClip.durationSec * 1000L).coerceAtLeast(1000L)
            onSetPaused(false)
            try {
                val uri = Uri.parse(activeClip.videoUrl)
                exoPlayer.setMediaItem(MediaItem.fromUri(uri))
                exoPlayer.volume = if (isMuted) 0f else 1f
                exoPlayer.prepare()
                exoPlayer.playWhenReady = isScreenActive && isLifecycleResumed
            } catch (_: Exception) {
                isBuffering = false
                playbackError = "Could not load video stream"
            }
        } else {
            exoPlayer.stop()
        }
    }

    LaunchedEffect(isMuted) {
        exoPlayer.volume = if (isMuted) 0f else 1f
    }

    LaunchedEffect(isPaused, isScreenActive, isLifecycleResumed) {
        val shouldPlay = isScreenActive && isLifecycleResumed && !isPaused
        exoPlayer.playWhenReady = shouldPlay
        if (shouldPlay) {
            exoPlayer.play()
        } else {
            exoPlayer.pause()
        }
    }

    LaunchedEffect(exoPlayer, isScreenActive, isPaused, activeClip?.id) {
        while (true) {
            if (isScreenActive && !isPaused && exoPlayer.playbackState == Player.STATE_READY) {
                currentPosMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                val dur = exoPlayer.duration
                if (dur > 0L) durationMs = dur
            }
            delay(180L)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        if (clips.isEmpty()) {
            EmptyFollowingState(
                onBrowseForYou = { onSelectFilter(FeedFilter.FOR_YOU) },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            VerticalPager(
                state = pagerState,
                key = { idx -> clips.getOrNull(idx)?.id ?: "empty_$idx" },
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("vertical_video_pager")
            ) { page ->
                val clip = clips[page]
                val isCurrentSettled = page == pagerState.settledPage
                VideoFeedPage(
                    clip = clip,
                    exoPlayer = if (isCurrentSettled) exoPlayer else null,
                    isCurrentPage = isCurrentSettled,
                    isBuffering = isCurrentSettled && isBuffering && !hasRenderedFirstFrame && playbackError == null,
                    hasRenderedFirstFrame = isCurrentSettled && hasRenderedFirstFrame,
                    playbackError = if (isCurrentSettled) playbackError else null,
                    isPaused = isPaused,
                    isMuted = isMuted,
                    hasAudioTrack = if (isCurrentSettled) hasAudioTrack else true,
                    isLiked = clip.id in likedIds,
                    isSaved = clip.id in savedIds,
                    isFollowing = clip.creatorId in followedIds,
                    commentCount = clip.baseComments + (commentCountsByClip[clip.id] ?: 0),
                    currentPosMs = if (isCurrentSettled) currentPosMs else 0L,
                    durationMs = if (isCurrentSettled) durationMs else (clip.durationSec * 1000L),
                    onTapTogglePause = onTogglePause,
                    onDoubleTapLike = { onDoubleTapLike(clip) },
                    onToggleMute = handleToggleMute,
                    onSeekTo = { pos ->
                        if (exoPlayer.playbackState != Player.STATE_IDLE) {
                            exoPlayer.seekTo(pos)
                            currentPosMs = pos
                        }
                    },
                    onRetry = { retryCounter++ },
                    onLike = { onLike(clip) },
                    onSave = { onSave(clip) },
                    onFollow = { onFollow(clip) },
                    onOpenComments = { onOpenComments(clip) },
                    onShare = {
                        try {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Check out @${clip.creatorHandle} on ClipPulse: ${clip.caption}\n${clip.videoUrl}"
                                )
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Clip"))
                        } catch (_: Exception) {
                            // No compatible share handler available on this device.
                        }
                    },
                    onTagClick = onTagClick
                )
            }
        }

        // Top floating overlay: Following | For You + Search + Mute toggle
        TopFeedOverlay(
            feedFilter = feedFilter,
            isMuted = isMuted,
            onSelectFilter = onSelectFilter,
            onToggleMute = handleToggleMute,
            onOpenSearch = onOpenSearch,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun TopFeedOverlay(
    feedFilter: FeedFilter,
    isMuted: Boolean,
    onSelectFilter: (FeedFilter) -> Unit,
    onToggleMute: () -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Surface(
            shape = CircleShape,
            color = GlassSurface,
            border = BorderStroke(1.dp, GlassBorder)
        ) {
            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier.testTag("feed_search_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = stringResource(R.string.cd_search),
                    tint = PureWhite,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(GlassSurface)
                .border(1.dp, GlassBorder, RoundedCornerShape(24.dp))
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            FeedTabItem(
                label = stringResource(R.string.tab_following),
                selected = feedFilter == FeedFilter.FOLLOWING,
                onClick = { onSelectFilter(FeedFilter.FOLLOWING) },
                testTag = "filter_following_tab"
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(14.dp)
                    .background(PureWhite.copy(alpha = 0.25f))
            )
            FeedTabItem(
                label = stringResource(R.string.tab_for_you),
                selected = feedFilter == FeedFilter.FOR_YOU,
                onClick = { onSelectFilter(FeedFilter.FOR_YOU) },
                testTag = "filter_for_you_tab"
            )
        }

        Surface(
            shape = CircleShape,
            color = if (isMuted) CoralPulse.copy(alpha = 0.85f) else GlassSurface,
            border = BorderStroke(1.dp, if (isMuted) CoralPulse else GlassBorder)
        ) {
            IconButton(
                onClick = onToggleMute,
                modifier = Modifier.testTag("top_mute_button")
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                    contentDescription = stringResource(if (isMuted) R.string.cd_unmute else R.string.cd_mute),
                    tint = PureWhite,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun FeedTabItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 4.dp)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) PureWhite else PureWhite.copy(alpha = 0.65f)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 24.dp else 0.dp)
                .height(2.5.dp)
                .clip(CircleShape)
                .background(if (selected) CyanWave else Color.Transparent)
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun VideoFeedPage(
    clip: FeedClip,
    exoPlayer: ExoPlayer?,
    isCurrentPage: Boolean,
    isBuffering: Boolean,
    hasRenderedFirstFrame: Boolean,
    playbackError: String?,
    isPaused: Boolean,
    isMuted: Boolean,
    hasAudioTrack: Boolean,
    isLiked: Boolean,
    isSaved: Boolean,
    isFollowing: Boolean,
    commentCount: Int,
    currentPosMs: Long,
    durationMs: Long,
    onTapTogglePause: () -> Unit,
    onDoubleTapLike: () -> Unit,
    onToggleMute: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onRetry: () -> Unit,
    onLike: () -> Unit,
    onSave: () -> Unit,
    onFollow: () -> Unit,
    onOpenComments: () -> Unit,
    onShare: () -> Unit,
    onTagClick: (String) -> Unit
) {
    var showHeartBurst by remember { mutableStateOf(false) }

    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            delay(650L)
            showHeartBurst = false
        }
    }

    val posterRes = thumbnailResForKey(clip.thumbnailKey)
    val previewPoster = if (LocalInspectionMode.current) painterResource(posterRes) else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .pointerInput(clip.id) {
                detectTapGestures(
                    onTap = { onTapTogglePause() },
                    onDoubleTap = {
                        showHeartBurst = true
                        onDoubleTapLike()
                    }
                )
            }
            .testTag("video_surface_${clip.id}")
    ) {
        // High-res poster visible before first frame or on non-active pages
        AsyncImage(
            model = posterRes,
            contentDescription = clip.caption,
            placeholder = previewPoster,
            error = previewPoster,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Live Media3 ExoPlayer TextureView surface for the active settled page
        if (exoPlayer != null && isCurrentPage) {
            AndroidView(
                factory = { ctx ->
                    val view = LayoutInflater.from(ctx)
                        .inflate(R.layout.view_clip_player, null, false) as PlayerView
                    view.apply {
                        useController = false
                        controllerAutoShow = false
                        isClickable = false
                        isLongClickable = false
                        isFocusable = false
                        isFocusableInTouchMode = false
                        setOnTouchListener { _, _ -> false }
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                        setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                        player = exoPlayer
                    }
                },
                update = { view ->
                    if (view.player !== exoPlayer) {
                        view.player = exoPlayer
                    }
                },
                onRelease = { view ->
                    view.player = null
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Subtle top and strong bottom readability scrims
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to ObsidianVoid.copy(alpha = 0.55f),
                        0.22f to Color.Transparent,
                        0.58f to Color.Transparent,
                        0.82f to ObsidianVoid.copy(alpha = 0.72f),
                        1f to ObsidianVoid.copy(alpha = 0.92f)
                    )
                )
        )

        // Buffering indicator
        if (isBuffering) {
            CircularProgressIndicator(
                color = CyanWave,
                strokeWidth = 3.dp,
                modifier = Modifier
                    .size(44.dp)
                    .align(Alignment.Center)
            )
        }

        // Error fallback overlay
        if (playbackError != null && !hasRenderedFirstFrame) {
            Surface(
                color = ObsidianVoid.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, GlassBorder),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 32.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = playbackError,
                        style = MaterialTheme.typography.titleSmall,
                        color = PureWhite
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.buttonColors(containerColor = CoralPulse),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("retry_video_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_retry))
                    }
                }
            }
        }

        // Animated Play glyph when manually paused
        AnimatedVisibility(
            visible = isCurrentPage && isPaused && playbackError == null,
            enter = fadeIn(tween(140)) + scaleIn(spring(dampingRatio = 0.65f)),
            exit = fadeOut(tween(140)) + scaleOut(tween(140)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Surface(
                shape = CircleShape,
                color = ObsidianVoid.copy(alpha = 0.56f),
                border = BorderStroke(1.5.dp, PureWhite.copy(alpha = 0.35f)),
                modifier = Modifier.size(76.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.cd_play),
                        tint = PureWhite,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }
        }

        // Double-tap heart burst animation
        AnimatedVisibility(
            visible = showHeartBurst,
            enter = scaleIn(spring(dampingRatio = 0.5f, stiffness = 420f)) + fadeIn(tween(100)),
            exit = scaleOut(tween(240), targetScale = 1.4f) + fadeOut(tween(240)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = CoralPulse,
                modifier = Modifier.size(116.dp)
            )
        }

        // Bottom overlay: Creator info + Right action rail + Explicit Playback Control Bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 8.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ClipMetadataBlock(
                    clip = clip,
                    onTagClick = onTagClick,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp, bottom = 6.dp)
                )

                RightActionRail(
                    clip = clip,
                    isLiked = isLiked,
                    isSaved = isSaved,
                    isFollowing = isFollowing,
                    isPlaying = isCurrentPage && !isPaused,
                    commentCount = commentCount,
                    onLike = onLike,
                    onSave = onSave,
                    onFollow = onFollow,
                    onOpenComments = onOpenComments,
                    onShare = onShare
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Explicit Play / Pause + Scrubber + Time + Mute / Unmute Control Bar
            PlaybackControlBar(
                isPaused = isPaused,
                isMuted = isMuted,
                hasAudioTrack = hasAudioTrack || !hasRenderedFirstFrame || playbackError != null,
                currentPosMs = currentPosMs,
                durationMs = durationMs,
                onTogglePause = onTapTogglePause,
                onToggleMute = onToggleMute,
                onSeekTo = onSeekTo,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClipMetadataBlock(
    clip: FeedClip,
    onTagClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "@${clip.creatorHandle}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = PureWhite,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (clip.localOnly) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CyanWave.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, CyanWave.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = stringResource(R.string.badge_device_clip),
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanWave,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = clip.caption,
            style = MaterialTheme.typography.bodyMedium,
            color = SoftWhite,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )

        if (clip.hashtags.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                clip.hashtags.take(4).forEach { tag ->
                    val normalized = if (tag.startsWith("#")) tag else "#$tag"
                    Text(
                        text = normalized,
                        style = MaterialTheme.typography.labelMedium,
                        color = CyanWave,
                        modifier = Modifier
                            .clickable { onTagClick(normalized) }
                            .padding(vertical = 2.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = GlassSurface,
            border = BorderStroke(1.dp, GlassBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = PureWhite,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = clip.soundName,
                    style = MaterialTheme.typography.labelSmall,
                    color = SoftWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun RightActionRail(
    clip: FeedClip,
    isLiked: Boolean,
    isSaved: Boolean,
    isFollowing: Boolean,
    isPlaying: Boolean,
    commentCount: Int,
    onLike: () -> Unit,
    onSave: () -> Unit,
    onFollow: () -> Unit,
    onOpenComments: () -> Unit,
    onShare: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "disc")
    val discAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "discAngle"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Creator avatar + follow badge
        Box(
            modifier = Modifier
                .size(56.dp)
                .clickable(enabled = !clip.isUserCreated, onClick = onFollow)
                .testTag("follow_button_${clip.id}"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(listOf(CoralPulse, CyanWave))
                    )
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(ObsidianElevated),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = clip.creatorName.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = PureWhite
                )
            }
            if (!clip.isUserCreated) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = 2.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (isFollowing) CyanWave else CoralPulse)
                        .border(1.5.dp, ObsidianVoid, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isFollowing) Icons.Rounded.Check else Icons.Rounded.Add,
                        contentDescription = stringResource(if (isFollowing) R.string.cd_following else R.string.cd_follow),
                        tint = if (isFollowing) ObsidianVoid else PureWhite,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        RailActionButton(
            icon = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            label = formatCompactCount(clip.baseLikes + if (isLiked) 1 else 0),
            tint = if (isLiked) CoralPulse else PureWhite,
            contentDescription = stringResource(R.string.cd_like),
            onClick = onLike,
            testTag = "like_button_${clip.id}"
        )

        RailActionButton(
            icon = Icons.Rounded.ChatBubble,
            label = formatCompactCount(commentCount),
            tint = PureWhite,
            contentDescription = stringResource(R.string.cd_comments),
            onClick = onOpenComments,
            testTag = "comment_button_${clip.id}"
        )

        RailActionButton(
            icon = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
            label = formatCompactCount(clip.baseSaves + if (isSaved) 1 else 0),
            tint = if (isSaved) AmberGold else PureWhite,
            contentDescription = stringResource(R.string.cd_save),
            onClick = onSave,
            testTag = "save_button_${clip.id}"
        )

        RailActionButton(
            icon = Icons.Rounded.Share,
            label = formatCompactCount(clip.baseShares),
            tint = PureWhite,
            contentDescription = stringResource(R.string.cd_share),
            onClick = onShare,
            testTag = "share_button_${clip.id}"
        )

        // Rotating vinyl sound disc
        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .size(44.dp)
                .rotate(if (isPlaying) discAngle else 0f)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFF3E4550), Color(0xFF14181F), Color(0xFF0A0C10))
                    )
                )
                .border(2.dp, GlassBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(CoralPulse),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(ObsidianVoid)
                )
            }
        }
    }
}

@Composable
private fun RailActionButton(
    icon: ImageVector,
    label: String,
    tint: Color,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.testTag(testTag)
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(30.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = PureWhite,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.offset(y = (-6).dp)
        )
    }
}

@Composable
private fun PlaybackControlBar(
    isPaused: Boolean,
    isMuted: Boolean,
    hasAudioTrack: Boolean,
    currentPosMs: Long,
    durationMs: Long,
    onTogglePause: () -> Unit,
    onToggleMute: () -> Unit,
    onSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }

    val safeDuration = durationMs.coerceAtLeast(1000L)
    val progress = if (dragging) dragFraction else (currentPosMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = GlassSurface,
        border = BorderStroke(1.dp, GlassBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onTogglePause,
                modifier = Modifier.testTag("bottom_play_pause_button")
            ) {
                Icon(
                    imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                    contentDescription = stringResource(if (isPaused) R.string.cd_play else R.string.cd_pause),
                    tint = PureWhite,
                    modifier = Modifier.size(24.dp)
                )
            }

            Slider(
                value = progress,
                onValueChange = { value ->
                    dragging = true
                    dragFraction = value
                },
                onValueChangeFinished = {
                    dragging = false
                    onSeekTo((dragFraction * safeDuration).toLong())
                },
                colors = SliderDefaults.colors(
                    thumbColor = CyanWave,
                    activeTrackColor = CyanWave,
                    inactiveTrackColor = PureWhite.copy(alpha = 0.25f)
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("video_progress_slider")
            )

            Text(
                text = formatTimeMs(if (dragging) (dragFraction * safeDuration).toLong() else currentPosMs),
                style = MaterialTheme.typography.labelSmall,
                color = SoftWhite,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            if (!hasAudioTrack) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicOff,
                        contentDescription = stringResource(R.string.badge_no_audio),
                        tint = MutedSlate,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.badge_no_audio),
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSlate
                    )
                }
            } else {
                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier.testTag("bottom_mute_button")
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = stringResource(if (isMuted) R.string.cd_unmute else R.string.cd_mute),
                        tint = if (isMuted) CoralPulse else PureWhite,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyFollowingState(
    onBrowseForYou: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .background(ObsidianVoid)
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = ObsidianElevated,
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.VideoLibrary,
                    contentDescription = null,
                    tint = CyanWave,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.following_empty_title),
            style = MaterialTheme.typography.titleLarge,
            color = PureWhite
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.following_empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MutedSlate
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onBrowseForYou,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CoralPulse),
            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
            modifier = Modifier.testTag("browse_for_you_button")
        ) {
            Text(stringResource(R.string.tab_for_you), fontWeight = FontWeight.Bold)
        }
    }
}

private fun formatTimeMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format("%d:%02d", mins, secs)
}
