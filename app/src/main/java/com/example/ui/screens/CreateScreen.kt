package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FileOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.AiVideoBlueprint
import com.example.ui.components.ZiliGradientButton
import com.example.ui.components.ZiliVideoPlayer
import com.example.ui.theme.ZiliAccentGradient
import com.example.ui.theme.ZiliBackgroundGradient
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
import java.io.File

enum class CreateMode(val label: String) {
    RECORD("Record"),
    UPLOAD("Upload"),
    AI_STUDIO("AI Studio")
}

@Composable
fun CreateScreen(
    teleprompterBlueprint: AiVideoBlueprint?,
    onClearTeleprompter: () -> Unit,
    onOpenAiStudio: () -> Unit,
    onPublishVideo: (
        caption: String,
        hashtags: String,
        videoUrl: String,
        coverPreset: String,
        musicTitle: String,
        durationSec: Long,
        visibility: String,
        aiGenerated: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    var mode by remember { mutableStateOf(CreateMode.RECORD) }
    var selectedVideoUri by remember { mutableStateOf<Uri?>(null) }
    var selectedDurationSec by remember { mutableLongStateOf(15L) }
    var selectedAiGenerated by remember { mutableStateOf(false) }

    // If a video has been recorded or picked, show the Publish composer
    val activeUri = selectedVideoUri
    if (activeUri != null) {
        PublishVideoComposer(
            videoUri = activeUri,
            initialDurationSec = selectedDurationSec,
            initialCaption = teleprompterBlueprint?.caption.orEmpty(),
            initialHashtags = teleprompterBlueprint?.hashtags?.joinToString(" ").orEmpty(),
            initialMusic = teleprompterBlueprint?.audioVibe ?: "Original Sound — ZILI",
            aiGenerated = selectedAiGenerated || teleprompterBlueprint != null,
            onCancel = { selectedVideoUri = null },
            onPublish = { caption, hashtags, coverPreset, music, duration, visibility ->
                onPublishVideo(
                    caption,
                    hashtags,
                    activeUri.toString(),
                    coverPreset,
                    music,
                    duration,
                    visibility,
                    selectedAiGenerated || teleprompterBlueprint != null
                )
                selectedVideoUri = null
                onClearTeleprompter()
            }
        )
        return
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val durationSec = extractVideoDurationSec(context, uri).coerceIn(8L, 60L)
            selectedDurationSec = durationSec
            selectedAiGenerated = false
            selectedVideoUri = uri
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZiliObsidian)
    ) {
        // Mode Selector Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CreateMode.entries.forEach { item ->
                val selected = mode == item
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (selected) ZiliPrimaryGradient
                            else Brush.horizontalGradient(listOf(ZiliSurfaceDark, ZiliSurfaceDark))
                        )
                        .border(
                            1.dp,
                            if (selected) Color.Transparent else ZiliOutlineSubtle,
                            RoundedCornerShape(14.dp)
                        )
                        .testTag("create_mode_${item.name.lowercase()}")
                        .clickable {
                            if (item == CreateMode.AI_STUDIO) {
                                onOpenAiStudio()
                            } else {
                                mode = item
                            }
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = when (item) {
                                CreateMode.RECORD -> Icons.Filled.Videocam
                                CreateMode.UPLOAD -> Icons.Filled.PhotoLibrary
                                CreateMode.AI_STUDIO -> Icons.Filled.AutoAwesome
                            },
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }
            }
        }

        when (mode) {
            CreateMode.RECORD -> {
                CameraRecordSection(
                    teleprompterBlueprint = teleprompterBlueprint,
                    onClearTeleprompter = onClearTeleprompter,
                    onOpenPicker = {
                        videoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    onVideoRecorded = { uri, duration ->
                        selectedDurationSec = duration.coerceIn(8L, 60L)
                        selectedAiGenerated = teleprompterBlueprint != null
                        selectedVideoUri = uri
                    }
                )
            }

            CreateMode.UPLOAD -> {
                UploadPickerSection(
                    onPickVideo = {
                        videoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                        )
                    },
                    onUseSampleTemplate = { durationSec, coverPreset ->
                        selectedDurationSec = durationSec
                        selectedAiGenerated = false
                        selectedVideoUri = Uri.parse("https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4")
                    }
                )
            }

            CreateMode.AI_STUDIO -> Unit
        }
    }
}

@Composable
private fun CameraRecordSection(
    teleprompterBlueprint: AiVideoBlueprint?,
    onClearTeleprompter: () -> Unit,
    onOpenPicker: () -> Unit,
    onVideoRecorded: (Uri, Long) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasPermissions by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasPermissions = result[Manifest.permission.CAMERA] == true &&
            result[Manifest.permission.RECORD_AUDIO] == true
    }

    var useFrontCamera by remember { mutableStateOf(false) }
    var targetMaxSec by remember { mutableIntStateOf(15) }
    var isRecording by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isRecording, targetMaxSec) {
        if (isRecording) {
            elapsedSec = 0
            while (isRecording && elapsedSec < targetMaxSec) {
                delay(1000L)
                elapsedSec += 1
            }
            if (isRecording && elapsedSec >= targetMaxSec) {
                activeRecording?.stop()
                isRecording = false
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activeRecording?.stop()
        }
    }

    if (!hasPermissions) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ZiliBackgroundGradient)
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(ZiliPrimaryGradient),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Videocam,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "Camera & Mic Access",
                style = MaterialTheme.typography.headlineMedium,
                color = ZiliTextPrimary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Allow camera and microphone permissions to record 8–60 second ZILI reels directly.",
                style = MaterialTheme.typography.bodyMedium,
                color = ZiliTextMuted,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(22.dp))
            ZiliGradientButton(
                text = "Grant Camera & Audio Access",
                onClick = {
                    permissionLauncher.launch(
                        arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("grant_camera_permission_button")
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onOpenPicker,
                colors = ButtonDefaults.buttonColors(containerColor = ZiliSurfaceElevated),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Or Upload Video from Gallery", color = ZiliCyan)
            }
        }
        return
    }

    val previewView = remember { PreviewView(context) }

    LaunchedEffect(useFrontCamera, hasPermissions) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val recorder = Recorder.Builder()
                    .setQualitySelector(QualitySelector.from(Quality.HD))
                    .build()
                val capture = VideoCapture.withOutput(recorder)
                val selector = if (useFrontCamera) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                videoCapture = capture
                cameraError = null
            } catch (e: Exception) {
                Log.e("CreateScreen", "CameraX binding failed", e)
                cameraError = e.localizedMessage ?: "Camera unavailable on this device."
            }
        }, ContextCompat.getMainExecutor(context))
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (cameraError == null) {
            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ZiliBackgroundGradient)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "Camera preview unavailable: ${cameraError}",
                        color = ZiliTextMuted,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    ZiliGradientButton(
                        text = "Upload Video Instead",
                        onClick = onOpenPicker
                    )
                }
            }
        }

        // Top recording progress + AI Teleprompter overlay
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            if (isRecording) {
                LinearProgressIndicator(
                    progress = { (elapsedSec.toFloat() / targetMaxSec.toFloat()).coerceIn(0f, 1f) },
                    color = ZiliRose,
                    trackColor = Color.White.copy(alpha = 0.25f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp))
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (isRecording) "REC ${elapsedSec}s / ${targetMaxSec}s (min 8s)" else "8–60s Reel",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isRecording) ZiliRose else ZiliCyan,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                IconButton(
                    onClick = { if (!isRecording) useFrontCamera = !useFrontCamera },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.5f))
                ) {
                    Icon(
                        imageVector = Icons.Filled.Cameraswitch,
                        contentDescription = "Flip camera",
                        tint = Color.White
                    )
                }
            }

            if (teleprompterBlueprint != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = ZiliObsidian.copy(alpha = 0.82f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ZiliPurple, RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "AI Teleprompter • ${teleprompterBlueprint.title}",
                                style = MaterialTheme.typography.labelLarge,
                                color = ZiliCyan
                            )
                            IconButton(
                                onClick = onClearTeleprompter,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Dismiss teleprompter",
                                    tint = ZiliTextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = "Hook: ${teleprompterBlueprint.hook}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = teleprompterBlueprint.voiceover,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ZiliTextPrimary,
                            maxLines = 4
                        )
                    }
                }
            }
        }

        // Bottom Controls: Duration Chips + Record Button + Gallery
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 22.dp, start = 16.dp, end = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                listOf(15, 30, 60).forEach { sec ->
                    val selected = targetMaxSec == sec
                    FilterChip(
                        selected = selected,
                        onClick = { if (!isRecording) targetMaxSec = sec },
                        label = { Text("${sec}s") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ZiliPurple,
                            selectedLabelColor = Color.White,
                            containerColor = Color.Black.copy(alpha = 0.55f),
                            labelColor = Color.White
                        )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable(enabled = !isRecording, onClick = onOpenPicker)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhotoLibrary,
                            contentDescription = "Upload from gallery",
                            tint = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Upload", style = MaterialTheme.typography.labelSmall, color = Color.White)
                }

                // Main Record / Stop Shutter
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .border(4.dp, Color.White, CircleShape)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(if (isRecording) ZiliRose else ZiliPurple)
                        .testTag("camera_record_button")
                        .clickable {
                            val capture = videoCapture ?: return@clickable
                            if (isRecording) {
                                activeRecording?.stop()
                                isRecording = false
                            } else {
                                val outFile = File(context.cacheDir, "zili_rec_${System.currentTimeMillis()}.mp4")
                                val outputOptions = FileOutputOptions.Builder(outFile).build()
                                val pendingRecording = capture.output
                                    .prepareRecording(context, outputOptions)
                                    .withAudioEnabled()
                                val startedRecording = pendingRecording.start(
                                    ContextCompat.getMainExecutor(context)
                                ) { event ->
                                    when (event) {
                                        is VideoRecordEvent.Start -> isRecording = true
                                        is VideoRecordEvent.Finalize -> {
                                            isRecording = false
                                            if (!event.hasError()) {
                                                val duration = elapsedSec.toLong().coerceIn(8L, 60L)
                                                onVideoRecorded(event.outputResults.outputUri, duration)
                                            }
                                        }
                                    }
                                }
                                activeRecording = startedRecording
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isRecording) Icons.Filled.Stop else Icons.Filled.FiberManualRecord,
                        contentDescription = if (isRecording) "Stop recording" else "Start recording",
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Spacer(modifier = Modifier.size(46.dp))
            }
        }
    }
}

@Composable
private fun UploadPickerSection(
    onPickVideo: () -> Unit,
    onUseSampleTemplate: (Long, String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ZiliBackgroundGradient)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(82.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(ZiliPrimaryGradient),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Movie,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(40.dp)
            )
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = "Upload Short Video",
            style = MaterialTheme.typography.headlineMedium,
            color = ZiliTextPrimary
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Select an 8–60 second clip using Android Photo Picker (no broad storage permission required).",
            style = MaterialTheme.typography.bodyMedium,
            color = ZiliTextMuted,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        ZiliGradientButton(
            text = "Choose Video from Device",
            onClick = onPickVideo,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pick_video_button")
        )
        Spacer(modifier = Modifier.height(14.dp))
        Button(
            onClick = { onUseSampleTemplate(15L, "neon_city") },
            colors = ButtonDefaults.buttonColors(containerColor = ZiliSurfaceElevated),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Quick Post with Neon Sample Clip (15s)", color = ZiliCyan)
        }
    }
}

@Composable
private fun PublishVideoComposer(
    videoUri: Uri,
    initialDurationSec: Long,
    initialCaption: String,
    initialHashtags: String,
    initialMusic: String,
    aiGenerated: Boolean,
    onCancel: () -> Unit,
    onPublish: (
        caption: String,
        hashtags: String,
        coverPreset: String,
        musicTitle: String,
        durationSec: Long,
        visibility: String
    ) -> Unit
) {
    var caption by remember { mutableStateOf(initialCaption) }
    var hashtags by remember { mutableStateOf(initialHashtags.ifBlank { "#zili #fyp #vibes" }) }
    var musicTitle by remember { mutableStateOf(initialMusic) }
    var durationSec by remember { mutableLongStateOf(initialDurationSec.coerceIn(8L, 60L)) }
    var coverPreset by remember { mutableStateOf("neon_city") }
    var visibility by remember { mutableStateOf("public") }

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
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onCancel) {
                Icon(Icons.Filled.Close, contentDescription = "Discard", tint = Color.White)
            }
            Text(
                text = "Publish Reel",
                style = MaterialTheme.typography.titleLarge.copy(brush = ZiliAccentGradient)
            )
            Spacer(modifier = Modifier.size(48.dp))
        }

        Spacer(modifier = Modifier.height(12.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(1.dp, ZiliOutlineSubtle, RoundedCornerShape(20.dp))
        ) {
            ZiliVideoPlayer(
                videoUrl = videoUri.toString(),
                coverPreset = coverPreset,
                isActive = true,
                isPaused = false,
                isMuted = true,
                durationSec = durationSec,
                onProgressUpdate = { _, _ -> },
                modifier = Modifier.fillMaxSize()
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = caption,
            onValueChange = { caption = it.take(300) },
            label = { Text("Caption") },
            placeholder = { Text("Describe your reel...") },
            maxLines = 3,
            colors = fieldColors,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("publish_caption_input")
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = hashtags,
            onValueChange = { hashtags = it.take(150) },
            label = { Text("Hashtags") },
            placeholder = { Text("#neon #dance #zili") },
            singleLine = true,
            colors = fieldColors,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = musicTitle,
            onValueChange = { musicTitle = it.take(100) },
            label = { Text("Soundtrack") },
            singleLine = true,
            colors = fieldColors,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text("Duration (8–60s)", style = MaterialTheme.typography.labelLarge, color = ZiliTextPrimary)
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(8L, 15L, 30L, 45L, 60L).forEach { sec ->
                FilterChip(
                    selected = durationSec == sec,
                    onClick = { durationSec = sec },
                    label = { Text("${sec}s") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ZiliPurple,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text("Visibility", style = MaterialTheme.typography.labelLarge, color = ZiliTextPrimary)
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf("public" to "Public", "private" to "Private").forEach { (value, label) ->
                FilterChip(
                    selected = visibility == value,
                    onClick = { visibility = value },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ZiliBlue,
                        selectedLabelColor = Color.White
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        ZiliGradientButton(
            text = if (aiGenerated) "Publish AI Reel" else "Post to ZILI Feed",
            enabled = caption.trim().isNotEmpty(),
            onClick = {
                onPublish(caption, hashtags, coverPreset, musicTitle, durationSec, visibility)
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("publish_submit_button")
        )
    }
}

private fun extractVideoDurationSec(context: android.content.Context, uri: Uri): Long {
    val retriever = MediaMetadataRetriever()
    return try {
        retriever.setDataSource(context, uri)
        val ms = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 15_000L
        (ms / 1000L).coerceIn(8L, 60L)
    } catch (_: Exception) {
        15L
    } finally {
        try {
            retriever.release()
        } catch (_: Exception) {
        }
    }
}
