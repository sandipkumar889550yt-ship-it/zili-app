package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PublicProfile
import com.example.data.ShortVideo
import com.example.data.formatCompactCount
import com.example.ui.components.VideoCoverImage
import com.example.ui.theme.ZiliAccentGradient
import com.example.ui.theme.ZiliBackgroundGradient
import com.example.ui.theme.ZiliBlue
import com.example.ui.theme.ZiliCyan
import com.example.ui.theme.ZiliEmerald
import com.example.ui.theme.ZiliOutlineSubtle
import com.example.ui.theme.ZiliPurple
import com.example.ui.theme.ZiliRose
import com.example.ui.theme.ZiliSurfaceDark
import com.example.ui.theme.ZiliSurfaceElevated
import com.example.ui.theme.ZiliTextMuted
import com.example.ui.theme.ZiliTextPrimary

@Composable
fun CreatorDashboardScreen(
    profile: PublicProfile?,
    myVideos: List<ShortVideo>,
    followersCount: Long,
    onBack: () -> Unit,
    onDeleteVideo: (String) -> Unit
) {
    val totalViews = remember(myVideos, profile) {
        maxOf(myVideos.sumOf { it.viewsCount }, profile?.totalViews ?: 0L)
    }
    val totalLikes = remember(myVideos, profile) {
        maxOf(myVideos.sumOf { it.likesCount }, profile?.totalLikes ?: 0L)
    }
    val totalFollowers = remember(followersCount, profile) {
        maxOf(followersCount, profile?.followersCount ?: 0L)
    }
    val engagementRate = remember(totalViews, totalLikes, myVideos) {
        if (totalViews == 0L) "0.0%"
        else {
            val interactions = totalLikes + myVideos.sumOf { it.commentsCount + it.sharesCount }
            String.format("%.1f%%", (interactions * 100.0 / totalViews).coerceAtMost(100.0))
        }
    }

    val chartPoints = remember(myVideos, totalViews) {
        val base = (totalViews.coerceAtLeast(10L)).toFloat()
        listOf(0.32f, 0.48f, 0.41f, 0.68f, 0.75f, 0.89f, 1.0f).map { it * base }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZiliBackgroundGradient)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text(
                text = "Creator Studio",
                style = MaterialTheme.typography.headlineMedium.copy(brush = ZiliAccentGradient)
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // 2x2 KPI Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        DashboardMetricCard(
                            title = "Video Views",
                            value = formatCompactCount(totalViews),
                            icon = Icons.Filled.PlayArrow,
                            accent = ZiliCyan,
                            modifier = Modifier.weight(1f)
                        )
                        DashboardMetricCard(
                            title = "Total Likes",
                            value = formatCompactCount(totalLikes),
                            icon = Icons.Filled.Favorite,
                            accent = ZiliRose,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        DashboardMetricCard(
                            title = "Followers",
                            value = formatCompactCount(totalFollowers),
                            icon = Icons.Filled.Group,
                            accent = ZiliPurple,
                            modifier = Modifier.weight(1f)
                        )
                        DashboardMetricCard(
                            title = "Engagement",
                            value = engagementRate,
                            icon = Icons.Filled.TrendingUp,
                            accent = ZiliEmerald,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 7-Day Views Momentum Chart
            item {
                Surface(
                    color = ZiliSurfaceDark,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ZiliOutlineSubtle, RoundedCornerShape(20.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "7-Day Reach Overview",
                            style = MaterialTheme.typography.titleMedium,
                            color = ZiliTextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Views momentum across your ${myVideos.size} published reels",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ZiliTextMuted
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                        ) {
                            val maxVal = chartPoints.maxOrNull()?.coerceAtLeast(1f) ?: 1f
                            val slotWidth = size.width / chartPoints.size
                            val barWidth = slotWidth * 0.48f
                            chartPoints.forEachIndexed { idx, value ->
                                val barHeight = (value / maxVal) * (size.height * 0.85f)
                                val left = idx * slotWidth + (slotWidth - barWidth) / 2f
                                val top = size.height - barHeight
                                drawRoundRect(
                                    brush = Brush.verticalGradient(listOf(ZiliCyan, ZiliBlue, ZiliPurple)),
                                    topLeft = Offset(left, top),
                                    size = Size(barWidth, barHeight.coerceAtLeast(8f)),
                                    cornerRadius = CornerRadius(12f, 12f)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Today").forEach { day ->
                                Text(day, style = MaterialTheme.typography.labelSmall, color = ZiliTextMuted)
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Your Published Reels (${myVideos.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = ZiliTextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            if (myVideos.isEmpty()) {
                item {
                    Surface(
                        color = ZiliSurfaceDark,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Post your first 8–60s reel to track per-video views, likes, comments, and shares.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ZiliTextMuted,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(myVideos, key = { it.id }) { video ->
                    Surface(
                        color = ZiliSurfaceDark,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, ZiliOutlineSubtle, RoundedCornerShape(16.dp))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            VideoCoverImage(
                                coverPreset = video.coverPreset,
                                contentDescription = video.caption,
                                modifier = Modifier
                                    .width(54.dp)
                                    .height(72.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = video.caption,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ZiliTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${formatCompactCount(video.viewsCount)} views • ${formatCompactCount(video.likesCount)} likes • ${video.commentsCount} comments",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ZiliCyan
                                )
                                Text(
                                    text = "${video.durationSec}s • ${video.visibility}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ZiliTextMuted
                                )
                            }
                            IconButton(onClick = { onDeleteVideo(video.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete video", tint = ZiliRose)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardMetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ZiliSurfaceDark,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.border(1.dp, ZiliOutlineSubtle, RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = ZiliTextPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = ZiliTextMuted
            )
        }
    }
}
