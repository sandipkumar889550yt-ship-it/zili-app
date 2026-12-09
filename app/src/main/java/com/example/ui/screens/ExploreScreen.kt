package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CuratedFeedCatalog
import com.example.data.PublicProfile
import com.example.data.ShortVideo
import com.example.data.UiState
import com.example.data.formatCompactCount
import com.example.ui.components.AvatarBubble
import com.example.ui.components.VideoGridCard
import com.example.ui.theme.ZiliAccentGradient
import com.example.ui.theme.ZiliBackgroundGradient
import com.example.ui.theme.ZiliBlue
import com.example.ui.theme.ZiliCyan
import com.example.ui.theme.ZiliOutlineSubtle
import com.example.ui.theme.ZiliPrimaryGradient
import com.example.ui.theme.ZiliPurple
import com.example.ui.theme.ZiliSurfaceDark
import com.example.ui.theme.ZiliSurfaceElevated
import com.example.ui.theme.ZiliTextMuted
import com.example.ui.theme.ZiliTextPrimary

enum class ExploreSegment(val label: String) {
    VIDEOS("Videos"),
    CREATORS("Creators"),
    HASHTAGS("Hashtags")
}

@Composable
fun ExploreScreen(
    feedState: UiState<List<ShortVideo>>,
    creators: List<PublicProfile>,
    currentUserId: String,
    followingIds: Set<String>,
    initialQuery: String,
    onQueryConsumed: () -> Unit,
    onWatchVideo: (String) -> Unit,
    onOpenCreatorProfile: (String) -> Unit,
    onToggleFollow: (PublicProfile) -> Unit,
    onOpenAiStudio: () -> Unit
) {
    var searchQuery by remember(initialQuery) { mutableStateOf(initialQuery) }
    var selectedSegment by remember { mutableStateOf(ExploreSegment.VIDEOS) }

    val allVideos = (feedState as? UiState.Success)?.data ?: emptyList()

    val filteredVideos = remember(allVideos, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) allVideos
        else allVideos.filter { v ->
            v.caption.lowercase().contains(q) ||
                v.creatorName.lowercase().contains(q) ||
                v.creatorHandle.lowercase().contains(q) ||
                v.hashtags.any { it.lowercase().contains(q) }
        }
    }

    val filteredCreators = remember(creators, searchQuery, currentUserId) {
        val q = searchQuery.trim().lowercase()
        creators.filter { c ->
            c.userId != currentUserId && (
                q.isEmpty() ||
                    c.displayName.lowercase().contains(q) ||
                    c.handle.lowercase().contains(q) ||
                    c.bio.lowercase().contains(q)
                )
        }
    }

    val filteredHashtags = remember(searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) CuratedFeedCatalog.trendingHashtags
        else CuratedFeedCatalog.trendingHashtags.filter {
            it.tag.lowercase().contains(q) || it.category.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZiliBackgroundGradient)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "Explore ZILI",
            style = MaterialTheme.typography.headlineMedium.copy(brush = ZiliAccentGradient)
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Search Bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = {
                searchQuery = it
                onQueryConsumed()
            },
            placeholder = { Text("Search videos, @creators, or #hashtags") },
            leadingIcon = {
                Icon(Icons.Filled.Search, contentDescription = null, tint = ZiliCyan)
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Filled.Clear, contentDescription = "Clear search", tint = ZiliTextMuted)
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(18.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ZiliPurple,
                unfocusedBorderColor = ZiliOutlineSubtle,
                focusedTextColor = ZiliTextPrimary,
                unfocusedTextColor = ZiliTextPrimary,
                focusedContainerColor = ZiliSurfaceDark,
                unfocusedContainerColor = ZiliSurfaceDark
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("explore_search_input")
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Segment Filter Chips
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            ExploreSegment.entries.forEach { segment ->
                val selected = selectedSegment == segment
                FilterChip(
                    selected = selected,
                    onClick = { selectedSegment = segment },
                    label = {
                        Text(
                            text = segment.label,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ZiliPurple,
                        selectedLabelColor = Color.White,
                        containerColor = ZiliSurfaceDark,
                        labelColor = ZiliTextMuted
                    ),
                    modifier = Modifier.testTag("explore_segment_${segment.name.lowercase()}")
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (selectedSegment) {
            ExploreSegment.VIDEOS -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    // AI Studio Promo Banner when not searching
                    if (searchQuery.isBlank()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(124.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .border(1.dp, ZiliPurple.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                                    .clickable(onClick = onOpenAiStudio)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_ai_studio_banner),
                                    contentDescription = "AI Studio Banner",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    Color.Black.copy(alpha = 0.85f),
                                                    Color.Black.copy(alpha = 0.3f)
                                                )
                                            )
                                        )
                                )
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .padding(16.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            tint = ZiliCyan,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "ZILI AI STUDIO",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = ZiliCyan,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "Generate AI Photos & Viral Video Scripts",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Tap to launch Gemini + Nano Banana",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ZiliTextMuted
                                    )
                                }
                            }
                        }

                        // Trending Hashtag Pills
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(CuratedFeedCatalog.trendingHashtags) { trend ->
                                    Surface(
                                        color = ZiliSurfaceElevated,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .border(1.dp, ZiliOutlineSubtle, RoundedCornerShape(14.dp))
                                            .clickable { searchQuery = trend.tag }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = trend.tag,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = ZiliCyan
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = trend.viewsLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ZiliTextMuted
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (filteredVideos.isEmpty()) {
                        item {
                            EmptyExploreState("No matching videos found for \"$searchQuery\"")
                        }
                    } else {
                        val rows = filteredVideos.chunked(2)
                        items(rows) { pair ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                pair.forEach { video ->
                                    VideoGridCard(
                                        video = video,
                                        onClick = { onWatchVideo(video.id) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            ExploreSegment.CREATORS -> {
                if (filteredCreators.isEmpty()) {
                    EmptyExploreState("No matching creators found")
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredCreators, key = { it.userId }) { creator ->
                            val isFollowing = creator.userId in followingIds
                            Surface(
                                color = ZiliSurfaceDark,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, ZiliOutlineSubtle, RoundedCornerShape(18.dp))
                                    .clickable { onOpenCreatorProfile(creator.userId) }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    AvatarBubble(
                                        displayName = creator.displayName,
                                        avatarPreset = creator.avatarPreset,
                                        avatarUrl = creator.avatarUrl,
                                        size = 52.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = creator.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = ZiliTextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${creator.handle} • ${formatCompactCount(creator.followersCount)} followers",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ZiliCyan
                                        )
                                        if (creator.bio.isNotBlank()) {
                                            Text(
                                                text = creator.bio,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = ZiliTextMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Button(
                                        onClick = { onToggleFollow(creator) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isFollowing) ZiliSurfaceElevated else ZiliPurple
                                        ),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            text = if (isFollowing) "Following" else "Follow",
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ExploreSegment.HASHTAGS -> {
                if (filteredHashtags.isEmpty()) {
                    EmptyExploreState("No hashtags match \"$searchQuery\"")
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 155.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filteredHashtags) { tagItem ->
                            Surface(
                                color = ZiliSurfaceDark,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .border(1.dp, ZiliOutlineSubtle, RoundedCornerShape(18.dp))
                                    .clickable {
                                        searchQuery = tagItem.tag
                                        selectedSegment = ExploreSegment.VIDEOS
                                    }
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(ZiliPrimaryGradient),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Tag,
                                            contentDescription = null,
                                            tint = Color.White
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = tagItem.tag,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = ZiliTextPrimary
                                    )
                                    Text(
                                        text = tagItem.viewsLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ZiliCyan
                                    )
                                    Text(
                                        text = tagItem.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ZiliTextMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyExploreState(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = ZiliTextMuted
        )
    }
}
