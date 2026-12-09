package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AiCreation
import com.example.data.FollowEdge
import com.example.data.PublicProfile
import com.example.data.ShortVideo
import com.example.data.VideoInteraction
import com.example.data.formatCompactCount
import com.example.ui.components.AvatarBubble
import com.example.ui.components.VideoGridCard
import com.example.ui.components.ZiliGradientButton
import com.example.ui.theme.ZiliAccentGradient
import com.example.ui.theme.ZiliBackgroundGradient
import com.example.ui.theme.ZiliBlue
import com.example.ui.theme.ZiliCyan
import com.example.ui.theme.ZiliOutlineSubtle
import com.example.ui.theme.ZiliPrimaryGradient
import com.example.ui.theme.ZiliPurple
import com.example.ui.theme.ZiliRose
import com.example.ui.theme.ZiliSurfaceDark
import com.example.ui.theme.ZiliSurfaceElevated
import com.example.ui.theme.ZiliTextMuted
import com.example.ui.theme.ZiliTextPrimary
import java.io.File

enum class ProfileTab(val label: String) {
    VIDEOS("Videos"),
    SAVED("Saved"),
    LIKED("Liked"),
    AI("AI")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    profile: PublicProfile?,
    isOwnProfile: Boolean,
    isFollowingCreator: Boolean,
    creatorVideos: List<ShortVideo>,
    allFeedVideos: List<ShortVideo>,
    savedInteractions: List<VideoInteraction>,
    likedInteractions: List<VideoInteraction>,
    aiCreations: List<AiCreation>,
    followingEdges: List<FollowEdge>,
    followerEdges: List<FollowEdge>,
    showLikedTab: Boolean,
    onBack: (() -> Unit)?,
    onWatchVideo: (String) -> Unit,
    onToggleFollow: () -> Unit,
    onUpdateProfile: (displayName: String, handle: String, bio: String, avatarPreset: String) -> Unit,
    onOpenDashboard: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAiStudio: () -> Unit,
    onDeleteAiCreation: (String) -> Unit,
    onOpenCreatorProfile: (String) -> Unit
) {
    var selectedTab by remember { mutableStateOf(ProfileTab.VIDEOS) }
    var showEditDialog by remember { mutableStateOf(false) }
    var followListMode by remember { mutableStateOf<String?>(null) } // "Followers" or "Following"

    val displayProfile = profile ?: PublicProfile(
        displayName = "ZILI Creator",
        handle = "@zilicreator",
        bio = "Create. Watch. Share.",
        avatarPreset = "neon_purple"
    )

    val savedVideosResolved = remember(savedInteractions, allFeedVideos) {
        val map = allFeedVideos.associateBy { it.id }
        savedInteractions.map { inter ->
            map[inter.videoId] ?: ShortVideo(
                id = inter.videoId,
                creatorId = inter.creatorId,
                creatorHandle = "@creator",
                caption = inter.caption,
                coverPreset = inter.coverPreset,
                durationSec = inter.durationSec
            )
        }
    }

    val likedVideosResolved = remember(likedInteractions, allFeedVideos) {
        val map = allFeedVideos.associateBy { it.id }
        likedInteractions.map { inter ->
            map[inter.videoId] ?: ShortVideo(
                id = inter.videoId,
                creatorId = inter.creatorId,
                creatorHandle = "@creator",
                caption = inter.caption,
                coverPreset = inter.coverPreset,
                durationSec = inter.durationSec
            )
        }
    }

    val totalLikesDisplay = remember(displayProfile, creatorVideos) {
        val videoLikes = creatorVideos.sumOf { it.likesCount }
        maxOf(displayProfile.totalLikes, videoLikes)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZiliBackgroundGradient)
            .statusBarsPadding()
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
            } else {
                Spacer(modifier = Modifier.size(48.dp))
            }

            Text(
                text = displayProfile.handle,
                style = MaterialTheme.typography.titleLarge,
                color = ZiliTextPrimary,
                fontWeight = FontWeight.Bold
            )

            if (isOwnProfile) {
                Row {
                    IconButton(
                        onClick = onOpenDashboard,
                        modifier = Modifier.testTag("profile_dashboard_icon")
                    ) {
                        Icon(Icons.Filled.Analytics, contentDescription = "Creator Dashboard", tint = ZiliCyan)
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("profile_settings_icon")
                    ) {
                        Icon(Icons.Filled.Settings, contentDescription = "Settings and Privacy", tint = Color.White)
                    }
                }
            } else {
                Spacer(modifier = Modifier.size(48.dp))
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(bottom = 28.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Profile Hero Header
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AvatarBubble(
                        displayName = displayProfile.displayName,
                        avatarPreset = displayProfile.avatarPreset,
                        avatarUrl = displayProfile.avatarUrl,
                        size = 92.dp,
                        ringWidth = 3.dp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = displayProfile.displayName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = ZiliTextPrimary
                    )
                    if (displayProfile.bio.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = displayProfile.bio,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ZiliTextMuted,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Stats Row: Following | Followers | Likes
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(ZiliSurfaceDark)
                            .border(1.dp, ZiliOutlineSubtle, RoundedCornerShape(18.dp))
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ProfileStatColumn(
                            value = formatCompactCount(
                                if (isOwnProfile) maxOf(displayProfile.followingCount, followingEdges.size.toLong())
                                else displayProfile.followingCount
                            ),
                            label = "Following",
                            onClick = { if (isOwnProfile) followListMode = "Following" }
                        )
                        ProfileStatColumn(
                            value = formatCompactCount(
                                if (isOwnProfile) maxOf(displayProfile.followersCount, followerEdges.size.toLong())
                                else displayProfile.followersCount
                            ),
                            label = "Followers",
                            onClick = { if (isOwnProfile) followListMode = "Followers" }
                        )
                        ProfileStatColumn(
                            value = formatCompactCount(totalLikesDisplay),
                            label = "Likes",
                            onClick = {}
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (isOwnProfile) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = { showEditDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("edit_profile_button")
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Edit Profile", color = Color.White)
                            }
                            ZiliGradientButton(
                                text = "Creator Studio",
                                leadingIcon = {
                                    Icon(Icons.Filled.Analytics, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                },
                                onClick = onOpenDashboard,
                                modifier = Modifier
                                    .weight(1.15f)
                                    .height(48.dp)
                                    .testTag("creator_dashboard_button")
                            )
                        }
                    } else {
                        ZiliGradientButton(
                            text = if (isFollowingCreator) "Following" else "Follow Creator",
                            onClick = onToggleFollow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("creator_profile_follow_button")
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Profile Content Tabs
                    val visibleTabs = remember(isOwnProfile, showLikedTab) {
                        buildList {
                            add(ProfileTab.VIDEOS)
                            if (isOwnProfile) add(ProfileTab.SAVED)
                            if (isOwnProfile || showLikedTab) add(ProfileTab.LIKED)
                            if (isOwnProfile) add(ProfileTab.AI)
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ZiliSurfaceDark)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        visibleTabs.forEach { tab ->
                            val selected = selectedTab == tab
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (selected) ZiliPrimaryGradient
                                        else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                    )
                                    .testTag("profile_tab_${tab.name.lowercase()}")
                                    .clickable { selectedTab = tab }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = when (tab) {
                                            ProfileTab.VIDEOS -> Icons.Filled.GridOn
                                            ProfileTab.SAVED -> Icons.Filled.Bookmark
                                            ProfileTab.LIKED -> Icons.Filled.Favorite
                                            ProfileTab.AI -> Icons.Filled.AutoAwesome
                                        },
                                        contentDescription = tab.label,
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) Color.White else ZiliTextMuted
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }

            // Tab Grid / List Content
            when (selectedTab) {
                ProfileTab.VIDEOS -> {
                    if (creatorVideos.isEmpty()) {
                        item {
                            EmptyProfileSection(
                                title = "No reels posted yet",
                                subtitle = "Tap + to record, upload, or generate an AI reel."
                            )
                        }
                    } else {
                        items(creatorVideos.chunked(2)) { pair ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                pair.forEach { video ->
                                    VideoGridCard(
                                        video = video,
                                        onClick = { onWatchVideo(video.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                ProfileTab.SAVED -> {
                    if (savedVideosResolved.isEmpty()) {
                        item {
                            EmptyProfileSection(
                                title = "No saved reels",
                                subtitle = "Tap Bookmark on any reel to keep it here."
                            )
                        }
                    } else {
                        items(savedVideosResolved.chunked(2)) { pair ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                pair.forEach { video ->
                                    VideoGridCard(
                                        video = video,
                                        onClick = { onWatchVideo(video.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                ProfileTab.LIKED -> {
                    if (likedVideosResolved.isEmpty()) {
                        item {
                            EmptyProfileSection(
                                title = "No liked reels yet",
                                subtitle = "Double-tap or tap the heart icon on videos you love."
                            )
                        }
                    } else {
                        items(likedVideosResolved.chunked(2)) { pair ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                            ) {
                                pair.forEach { video ->
                                    VideoGridCard(
                                        video = video,
                                        onClick = { onWatchVideo(video.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                ProfileTab.AI -> {
                    if (aiCreations.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                EmptyProfileSection(
                                    title = "No AI creations yet",
                                    subtitle = "Create AI photos or video scripts in ZILI AI Studio."
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                ZiliGradientButton(
                                    text = "Open AI Studio",
                                    onClick = onOpenAiStudio
                                )
                            }
                        }
                    } else {
                        items(aiCreations, key = { it.id }) { item ->
                            Surface(
                                color = ZiliSurfaceDark,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .border(1.dp, ZiliOutlineSubtle, RoundedCornerShape(16.dp))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    if (!item.localImagePath.isNullOrBlank() && File(item.localImagePath).exists()) {
                                        AsyncImage(
                                            model = File(item.localImagePath),
                                            contentDescription = item.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(ZiliPrimaryGradient),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color.White)
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = ZiliTextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = item.hook,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ZiliCyan,
                                            maxLines = 2
                                        )
                                    }
                                    IconButton(onClick = { onDeleteAiCreation(item.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete creation", tint = ZiliRose)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditDialog) {
        EditProfileDialog(
            profile = displayProfile,
            onDismiss = { showEditDialog = false },
            onSave = { name, handle, bio, preset ->
                onUpdateProfile(name, handle, bio, preset)
                showEditDialog = false
            }
        )
    }

    if (followListMode != null) {
        val isFollowingList = followListMode == "Following"
        ModalBottomSheet(
            onDismissRequest = { followListMode = null },
            containerColor = ZiliSurfaceDark,
            contentColor = ZiliTextPrimary
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(
                    text = followListMode!!,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                Spacer(modifier = Modifier.height(12.dp))
                val edges = if (isFollowingList) followingEdges else followerEdges
                if (edges.isEmpty()) {
                    Text(
                        text = if (isFollowingList) "You aren't following anyone yet." else "No followers yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ZiliTextMuted,
                        modifier = Modifier
                            .padding(vertical = 32.dp)
                            .align(Alignment.CenterHorizontally)
                    )
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(edges, key = { it.id }) { edge ->
                            val targetId = if (isFollowingList) edge.followingId else edge.followerId
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ZiliSurfaceElevated)
                                    .clickable {
                                        followListMode = null
                                        onOpenCreatorProfile(targetId)
                                    }
                                    .padding(12.dp)
                            ) {
                                AvatarBubble(
                                    displayName = edge.followingName.ifBlank { "Creator" },
                                    avatarPreset = edge.followingAvatarPreset,
                                    size = 42.dp
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = if (isFollowingList) edge.followingName else "Follower ${edge.followerId.take(6)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ZiliTextPrimary
                                    )
                                    Text(
                                        text = if (isFollowingList) edge.followingHandle else "@ziliuser",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ZiliCyan
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun ProfileStatColumn(
    value: String,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = ZiliTextPrimary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = ZiliTextMuted
        )
    }
}

@Composable
private fun EmptyProfileSection(title: String, subtitle: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = title, style = MaterialTheme.typography.titleMedium, color = ZiliTextPrimary)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = ZiliTextMuted,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun EditProfileDialog(
    profile: PublicProfile,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(profile.displayName) }
    var handle by remember { mutableStateOf(profile.handle) }
    var bio by remember { mutableStateOf(profile.bio) }
    var preset by remember { mutableStateOf(profile.avatarPreset) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ZiliPurple,
        unfocusedBorderColor = ZiliOutlineSubtle,
        focusedTextColor = ZiliTextPrimary,
        unfocusedTextColor = ZiliTextPrimary
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ZiliSurfaceDark,
        title = { Text("Edit Profile", color = ZiliTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(50) },
                    label = { Text("Display Name") },
                    singleLine = true,
                    colors = fieldColors
                )
                OutlinedTextField(
                    value = handle,
                    onValueChange = { handle = it.take(32) },
                    label = { Text("Handle") },
                    singleLine = true,
                    colors = fieldColors
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it.take(200) },
                    label = { Text("Bio") },
                    maxLines = 3,
                    colors = fieldColors
                )
                Text("Avatar Aura", style = MaterialTheme.typography.labelLarge, color = ZiliTextMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf("neon_purple", "cyber_blue", "cyan_glow", "rose_neon").forEach { item ->
                        AvatarBubble(
                            displayName = name.ifBlank { "Z" },
                            avatarPreset = item,
                            size = 38.dp,
                            ringWidth = if (preset == item) 3.dp else 1.dp,
                            modifier = Modifier.clickable { preset = item }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, handle, bio, preset) },
                colors = ButtonDefaults.buttonColors(containerColor = ZiliPurple)
            ) {
                Text("Save", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = ZiliTextMuted)
            }
        }
    )
}
