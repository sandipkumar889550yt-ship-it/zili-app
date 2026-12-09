package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ShortVideo
import com.example.data.UiState
import com.example.data.VideoComment
import com.example.data.formatCompactCount
import com.example.ui.components.AvatarBubble
import com.example.ui.components.ZiliVideoPlayer
import com.example.ui.theme.ZiliAccentGradient
import com.example.ui.theme.ZiliBlue
import com.example.ui.theme.ZiliCyan
import com.example.ui.theme.ZiliObsidian
import com.example.ui.theme.ZiliOutlineSubtle
import com.example.ui.theme.ZiliPrimaryGradient
import com.example.ui.theme.ZiliPurple
import com.example.ui.theme.ZiliRose
import com.example.ui.theme.ZiliSurfaceDark
import com.example.ui.theme.ZiliSurfaceElevated
import com.example.ui.theme.ZiliTextMuted
import com.example.ui.theme.ZiliTextPrimary
import kotlinx.coroutines.delay

enum class FeedFilter { FOR_YOU, FOLLOWING }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeFeedScreen(
    feedState: UiState<List<ShortVideo>>,
    currentUserId: String,
    likedIds: Set<String>,
    savedIds: Set<String>,
    followingIds: Set<String>,
    autoPlayEnabled: Boolean,
    initialVideoId: String?,
    commentsState: UiState<List<VideoComment>>,
    onOpenComments: (String?) -> Unit,
    onAddComment: (ShortVideo, String) -> Unit,
    onToggleLike: (ShortVideo) -> Unit,
    onToggleSave: (ShortVideo) -> Unit,
    onRecordShare: (ShortVideo) -> Unit,
    onRecordView: (ShortVideo) -> Unit,
    onToggleFollow: (String, String, String, String) -> Unit,
    onOpenCreatorProfile: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onFilterHashtag: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedFeedTab by remember { mutableStateOf(FeedFilter.FOR_YOU) }
    var commentSheetVideo by remember { mutableStateOf<ShortVideo?>(null) }
    var isMuted by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ZiliObsidian)
    ) {
        when (feedState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ZiliPurple)
                }
            }

            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = feedState.message,
                        color = ZiliRose,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }

            is UiState.Success -> {
                val filteredVideos = remember(feedState.data, selectedFeedTab, followingIds) {
                    if (selectedFeedTab == FeedFilter.FOLLOWING) {
                        feedState.data.filter { it.creatorId in followingIds }
                    } else {
                        feedState.data
                    }
                }

                if (filteredVideos.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = ZiliPurple,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No reels from followed creators yet",
                            style = MaterialTheme.typography.titleLarge,
                            color = ZiliTextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Switch to For You or follow creators in Explore to fill your Following feed.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ZiliTextMuted
                        )
                    }
                } else {
                    val startIndex = remember(initialVideoId, filteredVideos) {
                        if (initialVideoId != null) {
                            filteredVideos.indexOfFirst { it.id == initialVideoId }.coerceAtLeast(0)
                        } else 0
                    }
                    val pagerState = rememberPagerState(
                        initialPage = startIndex,
                        pageCount = { filteredVideos.size }
                    )

                    LaunchedEffect(initialVideoId, filteredVideos.size) {
                        if (initialVideoId != null) {
                            val idx = filteredVideos.indexOfFirst { it.id == initialVideoId }
                            if (idx >= 0 && idx != pagerState.currentPage) {
                                pagerState.scrollToPage(idx)
                            }
                        }
                    }

                    LaunchedEffect(pagerState.currentPage, filteredVideos) {
                        val activeVideo = filteredVideos.getOrNull(pagerState.currentPage)
                        if (activeVideo != null) {
                            onRecordView(activeVideo)
                        }
                    }

                    VerticalPager(
                        state = pagerState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("home_vertical_pager"),
                        beyondViewportPageCount = 1
                    ) { page ->
                        val video = filteredVideos[page]
                        val isActive = page == pagerState.currentPage
                        val isLiked = video.id in likedIds
                        val isSaved = video.id in savedIds
                        val isFollowing = video.creatorId in followingIds

                        ReelPageItem(
                            video = video,
                            isActive = isActive,
                            autoPlayEnabled = autoPlayEnabled,
                            isMuted = isMuted,
                            isOwnVideo = video.creatorId == currentUserId,
                            isLiked = isLiked,
                            isSaved = isSaved,
                            isFollowing = isFollowing,
                            onToggleMute = { isMuted = !isMuted },
                            onToggleLike = { onToggleLike(video) },
                            onOpenComments = {
                                commentSheetVideo = video
                                onOpenComments(video.id)
                            },
                            onToggleSave = { onToggleSave(video) },
                            onShare = {
                                onRecordShare(video)
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Watch ${video.creatorHandle}'s reel on ZILI: ${video.caption} ${video.hashtags.joinToString(" ")}"
                                    )
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share ZILI Reel"))
                            },
                            onFollow = {
                                onToggleFollow(
                                    video.creatorId,
                                    video.creatorName,
                                    video.creatorHandle,
                                    video.creatorAvatarPreset
                                )
                            },
                            onOpenCreator = { onOpenCreatorProfile(video.creatorId) },
                            onHashtagClick = onFilterHashtag
                        )
                    }
                }
            }
        }

        // Top Bar Overlay: Following | For You + Search
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "ZILI",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    brush = ZiliAccentGradient
                )
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                FeedTabLabel(
                    title = "Following",
                    selected = selectedFeedTab == FeedFilter.FOLLOWING,
                    testTag = "feed_tab_following",
                    onClick = { selectedFeedTab = FeedFilter.FOLLOWING }
                )
                FeedTabLabel(
                    title = "For You",
                    selected = selectedFeedTab == FeedFilter.FOR_YOU,
                    testTag = "feed_tab_for_you",
                    onClick = { selectedFeedTab = FeedFilter.FOR_YOU }
                )
            }

            IconButton(
                onClick = onOpenSearch,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("home_search_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = "Search videos, users, hashtags",
                    tint = Color.White
                )
            }
        }
    }

    // Comments Modal Bottom Sheet
    val targetVideo = commentSheetVideo
    if (targetVideo != null) {
        CommentsBottomSheet(
            video = targetVideo,
            commentsState = commentsState,
            onDismiss = {
                commentSheetVideo = null
                onOpenComments(null)
            },
            onSubmitComment = { text ->
                onAddComment(targetVideo, text)
            },
            onOpenProfile = { uid ->
                commentSheetVideo = null
                onOpenComments(null)
                onOpenCreatorProfile(uid)
            }
        )
    }
}

@Composable
private fun FeedTabLabel(
    title: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.6f)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(24.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(
                    if (selected) ZiliAccentGradient
                    else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                )
        )
    }
}

@Composable
private fun ReelPageItem(
    video: ShortVideo,
    isActive: Boolean,
    autoPlayEnabled: Boolean,
    isMuted: Boolean,
    isOwnVideo: Boolean,
    isLiked: Boolean,
    isSaved: Boolean,
    isFollowing: Boolean,
    onToggleMute: () -> Unit,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    onToggleSave: () -> Unit,
    onShare: () -> Unit,
    onFollow: () -> Unit,
    onOpenCreator: () -> Unit,
    onHashtagClick: (String) -> Unit
) {
    var userPaused by remember(video.id) { mutableStateOf(!autoPlayEnabled) }
    var progressFraction by remember(video.id) { mutableFloatStateOf(0f) }
    var elapsedSec by remember(video.id) { mutableLongStateOf(0L) }
    var showHeartBurst by remember { mutableStateOf(false) }

    val likeScale = remember { Animatable(1f) }
    LaunchedEffect(isLiked) {
        likeScale.animateTo(1.28f, spring(dampingRatio = 0.45f))
        likeScale.animateTo(1f, spring(dampingRatio = 0.6f))
    }

    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            delay(700L)
            showHeartBurst = false
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "disc_spin")
    val discAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "disc_rotation"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(video.id, isLiked) {
                detectTapGestures(
                    onTap = { userPaused = !userPaused },
                    onDoubleTap = {
                        showHeartBurst = true
                        if (!isLiked) onToggleLike()
                    }
                )
            }
    ) {
        ZiliVideoPlayer(
            videoUrl = video.videoUrl,
            coverPreset = video.coverPreset,
            isActive = isActive,
            isPaused = userPaused,
            isMuted = isMuted,
            durationSec = video.durationSec,
            onProgressUpdate = { frac, sec ->
                progressFraction = frac
                elapsedSec = sec
            },
            modifier = Modifier.fillMaxSize()
        )

        // Top and Bottom Readability Vignette
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.55f),
                        0.22f to Color.Transparent,
                        0.62f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.88f)
                    )
                )
        )

        // Center Pause / Play indicator
        AnimatedVisibility(
            visible = userPaused,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .border(1.5.dp, Color.White.copy(alpha = 0.3f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "Resume video",
                    tint = Color.White,
                    modifier = Modifier.size(40.dp)
                )
            }
        }

        // Double-Tap Heart Burst
        AnimatedVisibility(
            visible = showHeartBurst,
            enter = scaleIn(spring(dampingRatio = 0.5f)) + fadeIn(),
            exit = scaleOut() + fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                tint = ZiliRose,
                modifier = Modifier.size(110.dp)
            )
        }

        // Right-Side Engagement Action Rail
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Creator Avatar + Quick Follow Badge
            Box(contentAlignment = Alignment.BottomCenter) {
                AvatarBubble(
                    displayName = video.creatorName,
                    avatarPreset = video.creatorAvatarPreset,
                    size = 50.dp,
                    modifier = Modifier
                        .testTag("reel_creator_avatar_${video.id}")
                        .clickable(onClick = onOpenCreator)
                )
                if (!isOwnVideo) {
                    Box(
                        modifier = Modifier
                            .offset(y = 8.dp)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(if (isFollowing) ZiliSurfaceElevated else ZiliRose)
                            .border(1.5.dp, Color.White, CircleShape)
                            .testTag("reel_follow_badge_${video.id}")
                            .clickable(onClick = onFollow),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isFollowing) Icons.Filled.Check else Icons.Filled.Add,
                            contentDescription = if (isFollowing) "Following" else "Follow creator",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            // Like
            val displayedLikes = if (isLiked && video.isCuratedSample) video.likesCount + 1 else video.likesCount
            ActionRailButton(
                icon = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                tint = if (isLiked) ZiliRose else Color.White,
                label = formatCompactCount(displayedLikes),
                contentDescription = "Like video",
                testTag = "reel_like_${video.id}",
                iconModifier = Modifier.scale(likeScale.value),
                onClick = onToggleLike
            )

            // Comment
            ActionRailButton(
                icon = Icons.Filled.ChatBubble,
                tint = Color.White,
                label = formatCompactCount(video.commentsCount),
                contentDescription = "Comments",
                testTag = "reel_comment_${video.id}",
                onClick = onOpenComments
            )

            // Save / Bookmark
            ActionRailButton(
                icon = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                tint = if (isSaved) ZiliCyan else Color.White,
                label = if (isSaved) "Saved" else "Save",
                contentDescription = "Save video",
                testTag = "reel_save_${video.id}",
                onClick = onToggleSave
            )

            // Share
            ActionRailButton(
                icon = Icons.Filled.Share,
                tint = Color.White,
                label = formatCompactCount(video.sharesCount),
                contentDescription = "Share video",
                testTag = "reel_share_${video.id}",
                onClick = onShare
            )

            // Mute / Unmute
            IconButton(
                onClick = onToggleMute,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
            ) {
                Icon(
                    imageVector = if (isMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                    contentDescription = if (isMuted) "Unmute" else "Mute",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Rotating Music Vinyl Disc
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .rotate(if (isActive && !userPaused) discAngle else 0f)
                    .clip(CircleShape)
                    .background(ZiliPrimaryGradient)
                    .border(2.dp, Color.White.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = "Soundtrack",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Bottom-Left Creator Info, Caption, Hashtags, Sound & 8-60s Progress Bar
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 88.dp, bottom = 18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = video.creatorHandle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.clickable(onClick = onOpenCreator)
                )
                Spacer(modifier = Modifier.width(8.dp))
                if (video.aiGenerated) {
                    Surface(
                        color = ZiliPurple.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "AI Studio",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Surface(
                    color = Color.Black.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "${elapsedSec}s / ${video.durationSec}s",
                        style = MaterialTheme.typography.labelSmall,
                        color = ZiliCyan,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = video.caption,
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            if (video.hashtags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    video.hashtags.take(4).forEach { tag ->
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelLarge,
                            color = ZiliCyan,
                            modifier = Modifier.clickable { onHashtagClick(tag) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = video.musicTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Bottom 8-60s Playback Progress Bar
        LinearProgressIndicator(
            progress = { progressFraction },
            color = ZiliCyan,
            trackColor = Color.White.copy(alpha = 0.2f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(3.dp)
        )
    }
}

@Composable
private fun ActionRailButton(
    icon: ImageVector,
    tint: Color,
    label: String,
    contentDescription: String,
    testTag: String,
    iconModifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clickable(onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = iconModifier.size(32.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsBottomSheet(
    video: ShortVideo,
    commentsState: UiState<List<VideoComment>>,
    onDismiss: () -> Unit,
    onSubmitComment: (String) -> Unit,
    onOpenProfile: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var commentDraft by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = ZiliSurfaceDark,
        contentColor = ZiliTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp)
        ) {
            Text(
                text = "Comments",
                style = MaterialTheme.typography.titleLarge,
                color = ZiliTextPrimary,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Spacer(modifier = Modifier.height(12.dp))

            when (commentsState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = ZiliPurple)
                    }
                }

                is UiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = commentsState.message, color = ZiliRose)
                    }
                }

                is UiState.Success -> {
                    val comments = commentsState.data
                    if (comments.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Be the first to drop a comment on ${video.creatorHandle}'s reel!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ZiliTextMuted
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 160.dp, max = 340.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            contentPadding = PaddingValues(vertical = 8.dp)
                        ) {
                            items(comments, key = { it.id }) { comment ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    AvatarBubble(
                                        displayName = comment.authorName,
                                        avatarPreset = comment.authorAvatarPreset,
                                        size = 36.dp,
                                        modifier = Modifier.clickable { onOpenProfile(comment.authorId) }
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${comment.authorName} • ${comment.authorHandle}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = ZiliCyan
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = comment.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ZiliTextPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = commentDraft,
                    onValueChange = { commentDraft = it.take(300) },
                    placeholder = { Text("Add a comment...") },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ZiliPurple,
                        unfocusedBorderColor = ZiliOutlineSubtle,
                        focusedTextColor = ZiliTextPrimary,
                        unfocusedTextColor = ZiliTextPrimary,
                        focusedContainerColor = ZiliSurfaceElevated,
                        unfocusedContainerColor = ZiliSurfaceElevated
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("comment_input_field")
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        val trimmed = commentDraft.trim()
                        if (trimmed.isNotEmpty()) {
                            onSubmitComment(trimmed)
                            commentDraft = ""
                        }
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(ZiliPrimaryGradient)
                        .testTag("comment_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Post comment",
                        tint = Color.White
                    )
                }
            }
        }
    }
}
