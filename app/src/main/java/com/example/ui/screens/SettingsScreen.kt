package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.UserSettings
import com.example.ui.theme.ZiliAccentGradient
import com.example.ui.theme.ZiliBackgroundGradient
import com.example.ui.theme.ZiliCyan
import com.example.ui.theme.ZiliOutlineSubtle
import com.example.ui.theme.ZiliPurple
import com.example.ui.theme.ZiliRose
import com.example.ui.theme.ZiliSurfaceDark
import com.example.ui.theme.ZiliSurfaceElevated
import com.example.ui.theme.ZiliTextMuted
import com.example.ui.theme.ZiliTextPrimary

@Composable
fun SettingsScreen(
    settings: UserSettings?,
    onBack: () -> Unit,
    onUpdateSettings: (UserSettings) -> Unit,
    onSignOut: () -> Unit
) {
    val current = settings ?: UserSettings()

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
                text = "Settings & Privacy",
                style = MaterialTheme.typography.headlineMedium.copy(brush = ZiliAccentGradient)
            )
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            item {
                SettingsSectionCard(
                    title = "Privacy & Safety",
                    icon = Icons.Filled.Lock
                ) {
                    SettingsToggleRow(
                        title = "Private Account",
                        subtitle = "Only you can discover your profile in Explore",
                        checked = current.privateAccount,
                        onCheckedChange = { onUpdateSettings(current.copy(privateAccount = it)) }
                    )
                    SettingsToggleRow(
                        title = "Allow Comments",
                        subtitle = "Let creators comment on your reels",
                        checked = current.allowComments,
                        onCheckedChange = { onUpdateSettings(current.copy(allowComments = it)) }
                    )
                    SettingsToggleRow(
                        title = "Allow Sharing",
                        subtitle = "Enable share sheet for your public reels",
                        checked = current.allowShares,
                        onCheckedChange = { onUpdateSettings(current.copy(allowShares = it)) }
                    )
                    SettingsToggleRow(
                        title = "Show Liked Videos Tab",
                        subtitle = "Display your liked videos tab on profile",
                        checked = current.showLikedVideos,
                        onCheckedChange = { onUpdateSettings(current.copy(showLikedVideos = it)) }
                    )
                }
            }

            item {
                SettingsSectionCard(
                    title = "Playback & Alerts",
                    icon = Icons.Filled.PlayCircle
                ) {
                    SettingsToggleRow(
                        title = "Auto-Play Vertical Feed",
                        subtitle = "Automatically play videos as you scroll",
                        checked = current.autoPlayVideos,
                        onCheckedChange = { onUpdateSettings(current.copy(autoPlayVideos = it)) }
                    )
                    SettingsToggleRow(
                        title = "Data Saver Mode",
                        subtitle = "Optimize playback for lower data usage",
                        checked = current.dataSaverMode,
                        onCheckedChange = { onUpdateSettings(current.copy(dataSaverMode = it)) }
                    )
                    SettingsToggleRow(
                        title = "Activity Notifications",
                        subtitle = "Receive alerts for likes, comments, and followers",
                        checked = current.pushNotifications,
                        onCheckedChange = { onUpdateSettings(current.copy(pushNotifications = it)) }
                    )
                }
            }

            item {
                SettingsSectionCard(
                    title = "Account",
                    icon = Icons.Filled.Notifications
                ) {
                    if (current.email.isNotBlank()) {
                        Text(
                            text = "Signed in as ${current.email}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ZiliCyan,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = onSignOut,
                        colors = ButtonDefaults.buttonColors(containerColor = ZiliRose.copy(alpha = 0.2f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("settings_sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            tint = ZiliRose
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sign Out", color = ZiliRose, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        color = ZiliSurfaceDark,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, ZiliOutlineSubtle, RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = ZiliCyan)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = ZiliTextPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, color = ZiliTextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = ZiliTextMuted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = ZiliPurple,
                uncheckedThumbColor = ZiliTextMuted,
                uncheckedTrackColor = ZiliSurfaceElevated
            )
        )
    }
}
