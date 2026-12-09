package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.data.ZiliRepository
import com.example.data.onGoogleSignInClicked
import com.example.ui.components.ZiliGradientButton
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
import com.example.ui.theme.ZiliTextSecondary
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isSignUpMode by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Sign-Up creator onboarding fields
    var displayName by remember { mutableStateOf("") }
    var handle by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ZiliBackgroundGradient)
            .safeDrawingPadding()
    ) {
        // Ambient purple/blue glow orbs
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ZiliPurple.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(size.width * 0.2f, size.height * 0.16f),
                    radius = size.width * 0.65f
                ),
                center = Offset(size.width * 0.2f, size.height * 0.16f),
                radius = size.width * 0.65f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ZiliBlue.copy(alpha = 0.22f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.72f),
                    radius = size.width * 0.7f
                ),
                center = Offset(size.width * 0.85f, size.height * 0.72f),
                radius = size.width * 0.7f
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 480.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Brand Emblem
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(ZiliPrimaryGradient)
                        .border(1.5.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "ZILI Logo",
                        tint = Color.White,
                        modifier = Modifier.size(44.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "ZILI",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 42.sp,
                        letterSpacing = 3.sp,
                        brush = ZiliAccentGradient
                    )
                )

                Text(
                    text = "Create. Watch. Share.",
                    style = MaterialTheme.typography.titleMedium,
                    color = ZiliTextSecondary
                )

                Spacer(modifier = Modifier.height(28.dp))

                // Mode Switcher Pills (Login vs Sign Up)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(ZiliSurfaceDark)
                        .border(1.dp, ZiliOutlineSubtle, RoundedCornerShape(16.dp))
                        .padding(4.dp)
                ) {
                    AuthModeTab(
                        title = "Log In",
                        selected = !isSignUpMode,
                        testTag = "switch_to_login_button",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            isSignUpMode = false
                            errorMessage = null
                        }
                    )
                    AuthModeTab(
                        title = "Sign Up",
                        selected = isSignUpMode,
                        testTag = "switch_to_signup_button",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            isSignUpMode = true
                            errorMessage = null
                        }
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Surface(
                    color = ZiliSurfaceDark.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, ZiliOutlineSubtle, RoundedCornerShape(24.dp))
                ) {
                    AnimatedContent(
                        targetState = isSignUpMode,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "auth_mode_transition"
                    ) { signUp ->
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (!signUp) {
                                Text(
                                    text = "Welcome back, Creator",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = ZiliTextPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Dive back into 8–60s short videos, live creator analytics, and Gemini AI visual tools.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ZiliTextMuted,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(20.dp))

                                FeatureHighlightRow(
                                    icon = Icons.Filled.Movie,
                                    text = "Full-screen vertical feed with smooth 8–60s reels"
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                FeatureHighlightRow(
                                    icon = Icons.Filled.AutoAwesome,
                                    text = "AI Studio for viral scripts & Nano Banana photos"
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                FeatureHighlightRow(
                                    icon = Icons.Filled.VerifiedUser,
                                    text = "Secured with Google Sign-In & cloud sync"
                                )
                            } else {
                                Text(
                                    text = "Create your ZILI profile",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = ZiliTextPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Customize your creator handle before linking your Google account.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ZiliTextMuted,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))

                                val fieldColors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ZiliPurple,
                                    unfocusedBorderColor = ZiliOutlineSubtle,
                                    focusedTextColor = ZiliTextPrimary,
                                    unfocusedTextColor = ZiliTextPrimary,
                                    focusedLabelColor = ZiliTextSecondary,
                                    unfocusedLabelColor = ZiliTextMuted,
                                    focusedContainerColor = ZiliObsidian.copy(alpha = 0.6f),
                                    unfocusedContainerColor = ZiliObsidian.copy(alpha = 0.6f)
                                )

                                OutlinedTextField(
                                    value = displayName,
                                    onValueChange = { displayName = it.take(50) },
                                    label = { Text("Display Name") },
                                    placeholder = { Text("e.g. Nova Vibes") },
                                    singleLine = true,
                                    colors = fieldColors,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("signup_name_input")
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = handle,
                                    onValueChange = { handle = it.take(30) },
                                    label = { Text("Creator Handle") },
                                    placeholder = { Text("@novavibes") },
                                    singleLine = true,
                                    colors = fieldColors,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("signup_handle_input")
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                OutlinedTextField(
                                    value = bio,
                                    onValueChange = { bio = it.take(200) },
                                    label = { Text("Bio (optional)") },
                                    placeholder = { Text("Filmmaker, dancer & AI creator") },
                                    maxLines = 2,
                                    colors = fieldColors,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("signup_bio_input")
                                )
                            }

                            if (!errorMessage.isNullOrBlank()) {
                                Spacer(modifier = Modifier.height(14.dp))
                                Surface(
                                    color = ZiliRose.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = errorMessage!!,
                                        color = ZiliRose,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(22.dp))

                            ZiliGradientButton(
                                text = if (signUp) "Sign up with Google" else "Sign in with Google",
                                isLoading = isLoading,
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (signUp) Icons.Filled.PersonAdd else Icons.Filled.Login,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag(if (signUp) "signup_google_button" else "login_google_button"),
                                onClick = {
                                    isLoading = true
                                    errorMessage = null
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            scope.launch {
                                                if (signUp && (displayName.isNotBlank() || handle.isNotBlank() || bio.isNotBlank())) {
                                                    ZiliRepository(context).ensureUserProfileOnSignIn(
                                                        preferredDisplayName = displayName.ifBlank { null },
                                                        preferredHandle = handle.ifBlank { null },
                                                        preferredBio = bio.ifBlank { null }
                                                    )
                                                }
                                                isLoading = false
                                                onAuthSuccess()
                                            }
                                        },
                                        onAuthError = { msg ->
                                            isLoading = false
                                            errorMessage = msg
                                        },
                                        scope = scope,
                                        onAuthCancelled = {
                                            isLoading = false
                                        }
                                    )
                                }
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            TextButton(
                                onClick = {
                                    isSignUpMode = !isSignUpMode
                                    errorMessage = null
                                }
                            ) {
                                Text(
                                    text = if (signUp) "Already on ZILI? Log in" else "New to ZILI? Create an account",
                                    color = ZiliCyan,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthModeTab(
    title: String,
    selected: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) ZiliPrimaryGradient
                else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
            )
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = if (selected) Color.White else ZiliTextMuted
        )
    }
}

@Composable
private fun FeatureHighlightRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(ZiliSurfaceElevated),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ZiliCyan,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = ZiliTextPrimary
        )
    }
}
