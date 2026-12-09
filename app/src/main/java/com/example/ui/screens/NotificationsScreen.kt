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
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppNotification
import com.example.data.UiState
import com.example.ui.components.AvatarBubble
import com.example.ui.theme.ZiliAccentGradient
import com.example.ui.theme.ZiliBackgroundGradient
import com.example.ui.theme.ZiliBlue
import com.example.ui.theme.ZiliCyan
import com.example.ui.theme.ZiliOutlineSubtle
import com.example.ui.theme.ZiliPurple
import com.example.ui.theme.ZiliRose
import com.example.ui.theme.ZiliSurfaceDark
import com.example.ui.theme.ZiliSurfaceElevated
import com.example.ui.theme.ZiliTextMuted
import com.example.ui.theme.ZiliTextPrimary

enum class NotificationFilter(val label: String, val categoryKey: String?) {
    ALL("All", null),
    LIKES("Likes", "like"),
    COMMENTS("Comments", "comment"),
    FOLLOWERS("Followers", "follow")
}

@Composable
fun NotificationsScreen(
    notificationsState: UiState<List<AppNotification>>,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onOpenVideo: (String) -> Unit,
    onOpenProfile: (String) -> Unit
) {
    var filter by remember { mutableStateOf(NotificationFilter.ALL) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZiliBackgroundGradient)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Activity",
                style = MaterialTheme.typography.headlineMedium.copy(brush = ZiliAccentGradient)
            )
            TextButton(
                onClick = onMarkAllRead,
                modifier = Modifier.testTag("mark_all_read_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.DoneAll,
                    contentDescription = null,
                    tint = ZiliCyan,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Mark all read", color = ZiliCyan)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            NotificationFilter.entries.forEach { item ->
                FilterChip(
                    selected = filter == item,
                    onClick = { filter = item },
                    label = { Text(item.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ZiliPurple,
                        selectedLabelColor = Color.White,
                        containerColor = ZiliSurfaceDark,
                        labelColor = ZiliTextMuted
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (notificationsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ZiliPurple)
                }
            }

            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(notificationsState.message, color = ZiliRose)
                }
            }

            is UiState.Success -> {
                val filtered = remember(notificationsState.data, filter) {
                    val key = filter.categoryKey
                    if (key == null) notificationsState.data
                    else notificationsState.data.filter { it.category == key }
                }

                if (filtered.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(ZiliSurfaceElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsNone,
                                contentDescription = null,
                                tint = ZiliCyan,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "You're all caught up",
                            style = MaterialTheme.typography.titleLarge,
                            color = ZiliTextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Likes, comments, and new followers on your reels will appear here in real time.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ZiliTextMuted
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { notif ->
                            Surface(
                                color = if (notif.read) ZiliSurfaceDark else ZiliSurfaceElevated,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(
                                        1.dp,
                                        if (notif.read) ZiliOutlineSubtle else ZiliPurple.copy(alpha = 0.6f),
                                        RoundedCornerShape(18.dp)
                                    )
                                    .clickable {
                                        if (!notif.read) onMarkRead(notif.id)
                                        val vid = notif.videoId
                                        if (!vid.isNullOrBlank()) onOpenVideo(vid)
                                        else onOpenProfile(notif.actorId)
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(14.dp)
                                ) {
                                    AvatarBubble(
                                        displayName = notif.actorName,
                                        avatarPreset = notif.actorAvatarPreset,
                                        size = 46.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${notif.actorName} (${notif.actorHandle})",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = ZiliTextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = notif.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ZiliTextMuted
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when (notif.category) {
                                                    "like" -> ZiliRose.copy(alpha = 0.2f)
                                                    "comment" -> ZiliBlue.copy(alpha = 0.2f)
                                                    else -> ZiliPurple.copy(alpha = 0.2f)
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = when (notif.category) {
                                                "like" -> Icons.Filled.Favorite
                                                "comment" -> Icons.Filled.ChatBubble
                                                else -> Icons.Filled.PersonAdd
                                            },
                                            contentDescription = notif.category,
                                            tint = when (notif.category) {
                                                "like" -> ZiliRose
                                                "comment" -> ZiliCyan
                                                else -> ZiliPurple
                                            },
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    if (!notif.read) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(ZiliCyan)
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
}
