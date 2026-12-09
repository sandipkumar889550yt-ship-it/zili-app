package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Publish
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AiVideoBlueprint
import com.example.data.UiState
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

enum class AiStudioTab(val label: String) {
    PHOTO("AI Photo"),
    VIDEO("AI Video Script")
}

@Composable
fun AiStudioScreen(
    aiPhotoState: UiState<Pair<Bitmap, String?>>?,
    aiScriptState: UiState<AiVideoBlueprint>?,
    onBack: () -> Unit,
    onGeneratePhoto: (prompt: String, style: String, referenceBitmap: Bitmap?) -> Unit,
    onGenerateVideoScript: (topic: String, durationSec: Int, style: String) -> Unit,
    onPublishPhotoReel: (caption: String, localImagePath: String) -> Unit,
    onUseScriptInCamera: (AiVideoBlueprint) -> Unit
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(AiStudioTab.PHOTO) }

    // AI Photo state
    var photoPrompt by remember { mutableStateOf("") }
    var photoStyle by remember { mutableStateOf("Cyberpunk Neon") }
    var referenceBitmap by remember { mutableStateOf<Bitmap?>(null) }

    // AI Video Script state
    var videoTopic by remember { mutableStateOf("") }
    var videoDuration by remember { mutableIntStateOf(15) }
    var videoStyle by remember { mutableStateOf("Cinematic Fast Cuts") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                val bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri))
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
                referenceBitmap = bmp
            } catch (_: Exception) {
            }
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = ZiliPurple,
        unfocusedBorderColor = ZiliOutlineSubtle,
        focusedTextColor = ZiliTextPrimary,
        unfocusedTextColor = ZiliTextPrimary,
        focusedContainerColor = ZiliSurfaceDark,
        unfocusedContainerColor = ZiliSurfaceDark
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZiliBackgroundGradient)
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = ZiliCyan,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "ZILI AI Studio",
                style = MaterialTheme.typography.headlineMedium.copy(brush = ZiliAccentGradient)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Tab Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ZiliSurfaceDark)
                .border(1.dp, ZiliOutlineSubtle, RoundedCornerShape(16.dp))
                .padding(4.dp)
        ) {
            AiStudioTab.entries.forEach { tab ->
                val selected = activeTab == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (selected) ZiliPrimaryGradient
                            else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                        )
                        .testTag("ai_tab_${tab.name.lowercase()}")
                        .clickable { activeTab = tab }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (tab == AiStudioTab.PHOTO) Icons.Filled.Image else Icons.Filled.MovieCreation,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 28.dp)
        ) {
            if (activeTab == AiStudioTab.PHOTO) {
                Text(
                    text = "Generate 9:16 AI Artwork & Photo Reels",
                    style = MaterialTheme.typography.titleMedium,
                    color = ZiliTextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Powered by Nano Banana 2.1 — describe a scene or remix a reference photo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZiliTextMuted
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = photoPrompt,
                    onValueChange = { photoPrompt = it.take(400) },
                    label = { Text("Visual Prompt") },
                    placeholder = { Text("A holographic DJ performing in a neon rain city...") },
                    maxLines = 3,
                    colors = fieldColors,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_photo_prompt_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Cyberpunk Neon", "3D Glass", "Anime Dream", "Studio Noir").forEach { style ->
                        FilterChip(
                            selected = photoStyle == style,
                            onClick = { photoStyle = style },
                            label = { Text(style) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ZiliPurple,
                                selectedLabelColor = Color.White,
                                containerColor = ZiliSurfaceDark,
                                labelColor = ZiliTextMuted
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ZiliSurfaceElevated),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.PhotoLibrary, contentDescription = null, tint = ZiliCyan, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (referenceBitmap != null) "Change Reference" else "Remix Photo (Optional)", color = ZiliCyan)
                    }

                    if (referenceBitmap != null) {
                        Button(
                            onClick = { referenceBitmap = null },
                            colors = ButtonDefaults.buttonColors(containerColor = ZiliSurfaceDark)
                        ) {
                            Text("Clear", color = ZiliRose)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                ZiliGradientButton(
                    text = "Generate AI Visual",
                    enabled = photoPrompt.trim().isNotEmpty() && aiPhotoState !is UiState.Loading,
                    isLoading = aiPhotoState is UiState.Loading,
                    onClick = { onGeneratePhoto(photoPrompt.trim(), photoStyle, referenceBitmap) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_generate_photo_button")
                )

                Spacer(modifier = Modifier.height(18.dp))

                when (aiPhotoState) {
                    is UiState.Loading -> {
                        Surface(
                            color = ZiliSurfaceDark,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(9f / 12f)
                                .border(1.dp, ZiliPurple.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                CircularProgressIndicator(color = ZiliCyan)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Synthesizing AI visual (may take 30–60s)...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ZiliTextMuted
                                )
                            }
                        }
                    }

                    is UiState.Error -> {
                        Surface(
                            color = ZiliRose.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = aiPhotoState.message,
                                color = ZiliRose,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }

                    is UiState.Success -> {
                        val (bitmap, savedPath) = aiPhotoState.data
                        Surface(
                            color = ZiliSurfaceDark,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ZiliOutlineSubtle, RoundedCornerShape(20.dp))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = "Generated AI Photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(9f / 14f)
                                        .clip(RoundedCornerShape(14.dp))
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                if (!savedPath.isNullOrBlank()) {
                                    ZiliGradientButton(
                                        text = "Publish to ZILI Feed",
                                        leadingIcon = {
                                            Icon(Icons.Filled.Publish, contentDescription = null, tint = Color.White)
                                        },
                                        onClick = {
                                            onPublishPhotoReel(
                                                photoPrompt.ifBlank { "Created with ZILI AI Studio" },
                                                savedPath
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }

                    null -> Unit
                }
            } else {
                // AI Video Script & Storyboard Generator
                Text(
                    text = "AI Video Director (8–60s Reels)",
                    style = MaterialTheme.typography.titleMedium,
                    color = ZiliTextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Generate a viral hook, shot-by-shot storyboard, and voiceover script ready for your camera teleprompter.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ZiliTextMuted
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = videoTopic,
                    onValueChange = { videoTopic = it.take(300) },
                    label = { Text("Video Topic or Idea") },
                    placeholder = { Text("3 lighting tricks for cyberpunk night street photography") },
                    maxLines = 3,
                    colors = fieldColors,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_video_topic_input")
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text("Target Duration", style = MaterialTheme.typography.labelLarge, color = ZiliTextPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 30, 45, 60).forEach { sec ->
                        FilterChip(
                            selected = videoDuration == sec,
                            onClick = { videoDuration = sec },
                            label = { Text("${sec}s") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ZiliBlue,
                                selectedLabelColor = Color.White,
                                containerColor = ZiliSurfaceDark,
                                labelColor = ZiliTextMuted
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text("Editing Vibe", style = MaterialTheme.typography.labelLarge, color = ZiliTextPrimary)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Cinematic Fast Cuts", "Storytelling POV", "Tutorial Breakdown").forEach { style ->
                        FilterChip(
                            selected = videoStyle == style,
                            onClick = { videoStyle = style },
                            label = { Text(style) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ZiliPurple,
                                selectedLabelColor = Color.White,
                                containerColor = ZiliSurfaceDark,
                                labelColor = ZiliTextMuted
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                ZiliGradientButton(
                    text = "Generate Video Blueprint",
                    enabled = videoTopic.trim().isNotEmpty() && aiScriptState !is UiState.Loading,
                    isLoading = aiScriptState is UiState.Loading,
                    onClick = { onGenerateVideoScript(videoTopic.trim(), videoDuration, videoStyle) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_generate_script_button")
                )

                Spacer(modifier = Modifier.height(18.dp))

                when (aiScriptState) {
                    is UiState.Loading -> {
                        Surface(
                            color = ZiliSurfaceDark,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(18.dp)
                            ) {
                                CircularProgressIndicator(color = ZiliCyan, modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.width(14.dp))
                                Text("Gemini is crafting your viral hook & scenes...", color = ZiliTextPrimary)
                            }
                        }
                    }

                    is UiState.Error -> {
                        Surface(
                            color = ZiliRose.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = aiScriptState.message,
                                color = ZiliRose,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }

                    is UiState.Success -> {
                        val bp = aiScriptState.data
                        Surface(
                            color = ZiliSurfaceDark,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, ZiliPurple.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = bp.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = ZiliCyan,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Opening Hook (0–3s)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ZiliPurple
                                )
                                Text(
                                    text = bp.hook,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = ZiliTextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Scene Storyboard",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ZiliPurple
                                )
                                bp.scenes.forEach { scene ->
                                    Text(
                                        text = "• $scene",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ZiliTextPrimary,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Voiceover Script",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ZiliPurple
                                )
                                Text(
                                    text = bp.voiceover,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ZiliTextPrimary
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Audio: ${bp.audioVibe} • ${bp.hashtags.joinToString(" ")}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ZiliCyan
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                ZiliGradientButton(
                                    text = "Record with AI Teleprompter",
                                    leadingIcon = {
                                        Icon(Icons.Filled.Videocam, contentDescription = null, tint = Color.White)
                                    },
                                    onClick = { onUseScriptInCamera(bp) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    null -> Unit
                }
            }
        }
    }
}
