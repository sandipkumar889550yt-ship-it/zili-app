package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.PublicProfile
import com.example.data.UiState
import com.example.data.attemptAutoSignIn
import com.example.data.authStateFlow
import com.example.data.configureAppCheck
import com.example.data.performSignOut
import com.example.ui.ZiliViewModel
import com.example.ui.components.ZiliBottomBar
import com.example.ui.components.ZiliTab
import com.example.ui.screens.AiStudioScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CreateScreen
import com.example.ui.screens.CreatorDashboardScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeFeedScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.ZiliAccentGradient
import com.example.ui.theme.ZiliBackgroundGradient
import com.example.ui.theme.ZiliCyan
import com.example.ui.theme.ZiliObsidian
import com.example.ui.theme.ZiliPrimaryGradient
import com.example.ui.theme.ZiliPurple
import com.example.ui.theme.ZiliSurfaceElevated
import com.example.ui.theme.ZiliTextPrimary
import com.example.ui.theme.ZiliTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.serialization.Serializable

@Serializable
data class HomeRoute(val initialVideoId: String? = null)

@Serializable
data class ExploreRoute(val initialQuery: String = "")

@Serializable
object CreateRoute

@Serializable
object NotificationsRoute

@Serializable
data class ProfileRoute(val userId: String? = null)

@Serializable
object AiStudioRoute

@Serializable
object DashboardRoute

@Serializable
object SettingsRoute

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            ZiliTheme {
                ZiliAppRoot()
            }
        }
    }
}

@Composable
private fun ZiliAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val authFlow = remember { Firebase.auth.authStateFlow() }
    val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
    var autoSignInChecked by remember { mutableStateOf(Firebase.auth.currentUser != null) }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { autoSignInChecked = true },
                onUnauthenticated = { autoSignInChecked = true },
                scope = scope
            )
        } else {
            autoSignInChecked = true
        }
    }

    val activeUser = currentUser
    if (!autoSignInChecked && activeUser == null) {
        ZiliLaunchSplash()
    } else if (activeUser == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        key(activeUser.uid) {
            ZiliMainShell(
                currentUserId = activeUser.uid,
                onSignOut = {
                    performSignOut(
                        credentialManager = credentialManager,
                        scope = scope
                    )
                }
            )
        }
    }
}

@Composable
private fun ZiliLaunchSplash() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ZiliBackgroundGradient),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(ZiliPrimaryGradient),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = "ZILI",
                    tint = Color.White,
                    modifier = Modifier.size(40.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "ZILI",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 36.sp,
                    letterSpacing = 3.sp,
                    brush = ZiliAccentGradient
                )
            )
            Spacer(modifier = Modifier.height(20.dp))
            CircularProgressIndicator(
                color = ZiliCyan,
                modifier = Modifier.size(28.dp),
                strokeWidth = 2.5.dp
            )
        }
    }
}

@Composable
private fun ZiliMainShell(
    currentUserId: String,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: ZiliViewModel = viewModel(
        key = currentUserId,
        factory = ZiliViewModel.provideFactory(context, currentUserId)
    )

    val myProfile by viewModel.myProfile.collectAsStateWithLifecycle()
    val userSettings by viewModel.userSettings.collectAsStateWithLifecycle()
    val allPublicProfiles by viewModel.allPublicProfiles.collectAsStateWithLifecycle()
    val feedState by viewModel.feedVideos.collectAsStateWithLifecycle()
    val myVideos by viewModel.myVideos.collectAsStateWithLifecycle()
    val likedInteractions by viewModel.likedInteractions.collectAsStateWithLifecycle()
    val savedInteractions by viewModel.savedInteractions.collectAsStateWithLifecycle()
    val likedIds by viewModel.likedVideoIds.collectAsStateWithLifecycle()
    val savedIds by viewModel.savedVideoIds.collectAsStateWithLifecycle()
    val followingIds by viewModel.followingIds.collectAsStateWithLifecycle()
    val followingEdges by viewModel.followingEdges.collectAsStateWithLifecycle()
    val followerEdges by viewModel.followerEdges.collectAsStateWithLifecycle()
    val notificationsState by viewModel.notifications.collectAsStateWithLifecycle()
    val unreadNotificationsCount by viewModel.unreadNotificationsCount.collectAsStateWithLifecycle()
    val activeVideoComments by viewModel.activeVideoComments.collectAsStateWithLifecycle()
    val aiScriptState by viewModel.aiScriptState.collectAsStateWithLifecycle()
    val aiPhotoState by viewModel.aiPhotoState.collectAsStateWithLifecycle()
    val teleprompterBlueprint by viewModel.teleprompterScript.collectAsStateWithLifecycle()
    val aiCreations by viewModel.aiCreations.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionMessage()
        }
    }

    val isViewingOwnProfileRoute = remember(currentDestination, navBackStackEntry, currentUserId) {
        if (currentDestination?.hasRoute<ProfileRoute>() == true) {
            val routeArgs = runCatching { navBackStackEntry?.toRoute<ProfileRoute>() }.getOrNull()
            routeArgs?.userId == null || routeArgs.userId == currentUserId
        } else {
            false
        }
    }

    val showBottomBar = remember(currentDestination, isViewingOwnProfileRoute) {
        currentDestination?.hasRoute<HomeRoute>() == true ||
            currentDestination?.hasRoute<ExploreRoute>() == true ||
            currentDestination?.hasRoute<CreateRoute>() == true ||
            currentDestination?.hasRoute<NotificationsRoute>() == true ||
            isViewingOwnProfileRoute
    }

    val currentTab = remember(currentDestination) {
        when {
            currentDestination?.hasRoute<ExploreRoute>() == true -> ZiliTab.EXPLORE
            currentDestination?.hasRoute<CreateRoute>() == true -> ZiliTab.CREATE
            currentDestination?.hasRoute<NotificationsRoute>() == true -> ZiliTab.NOTIFICATIONS
            currentDestination?.hasRoute<ProfileRoute>() == true -> ZiliTab.PROFILE
            else -> ZiliTab.HOME
        }
    }

    fun navigateToTab(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = ZiliObsidian,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = ZiliSurfaceElevated,
                    contentColor = ZiliTextPrimary,
                    actionColor = ZiliCyan,
                    shape = RoundedCornerShape(14.dp)
                )
            }
        },
        bottomBar = {
            if (showBottomBar) {
                ZiliBottomBar(
                    currentTab = currentTab,
                    unreadNotifications = unreadNotificationsCount,
                    onSelectTab = { tab ->
                        when (tab) {
                            ZiliTab.HOME -> navigateToTab(HomeRoute())
                            ZiliTab.EXPLORE -> navigateToTab(ExploreRoute())
                            ZiliTab.CREATE -> navigateToTab(CreateRoute)
                            ZiliTab.NOTIFICATIONS -> navigateToTab(NotificationsRoute)
                            ZiliTab.PROFILE -> navigateToTab(ProfileRoute(userId = null))
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = HomeRoute(),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable<HomeRoute> { backStackEntry ->
                val args = backStackEntry.toRoute<HomeRoute>()
                HomeFeedScreen(
                    feedState = feedState,
                    currentUserId = currentUserId,
                    likedIds = likedIds,
                    savedIds = savedIds,
                    followingIds = followingIds,
                    autoPlayEnabled = userSettings?.autoPlayVideos ?: true,
                    initialVideoId = args.initialVideoId,
                    commentsState = activeVideoComments,
                    onOpenComments = viewModel::openCommentsForVideo,
                    onAddComment = viewModel::addComment,
                    onToggleLike = viewModel::toggleLike,
                    onToggleSave = viewModel::toggleSave,
                    onRecordShare = viewModel::recordShare,
                    onRecordView = viewModel::recordView,
                    onToggleFollow = viewModel::toggleFollow,
                    onOpenCreatorProfile = { creatorId ->
                        if (creatorId == currentUserId) {
                            navigateToTab(ProfileRoute(userId = null))
                        } else {
                            navController.navigate(ProfileRoute(userId = creatorId))
                        }
                    },
                    onOpenSearch = {
                        navigateToTab(ExploreRoute())
                    },
                    onFilterHashtag = { tag ->
                        navController.navigate(ExploreRoute(initialQuery = tag)) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = false
                            }
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable<ExploreRoute> { backStackEntry ->
                val args = backStackEntry.toRoute<ExploreRoute>()
                ExploreScreen(
                    feedState = feedState,
                    creators = allPublicProfiles,
                    currentUserId = currentUserId,
                    followingIds = followingIds,
                    initialQuery = args.initialQuery,
                    onQueryConsumed = {},
                    onWatchVideo = { videoId ->
                        navController.navigate(HomeRoute(initialVideoId = videoId)) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                inclusive = false
                            }
                            launchSingleTop = true
                        }
                    },
                    onOpenCreatorProfile = { creatorId ->
                        if (creatorId == currentUserId) {
                            navigateToTab(ProfileRoute(userId = null))
                        } else {
                            navController.navigate(ProfileRoute(userId = creatorId))
                        }
                    },
                    onToggleFollow = { creator ->
                        viewModel.toggleFollow(
                            creatorId = creator.userId,
                            creatorName = creator.displayName,
                            creatorHandle = creator.handle,
                            creatorAvatarPreset = creator.avatarPreset
                        )
                    },
                    onOpenAiStudio = {
                        navController.navigate(AiStudioRoute)
                    }
                )
            }

            composable<CreateRoute> {
                CreateScreen(
                    teleprompterBlueprint = teleprompterBlueprint,
                    onClearTeleprompter = { viewModel.setTeleprompterBlueprint(null) },
                    onOpenAiStudio = {
                        navController.navigate(AiStudioRoute)
                    },
                    onPublishVideo = { caption, hashtags, videoUrl, coverPreset, musicTitle, durationSec, visibility, aiGenerated ->
                        viewModel.publishVideo(
                            caption = caption,
                            hashtagsInput = hashtags,
                            videoUrl = videoUrl,
                            coverPreset = coverPreset,
                            musicTitle = musicTitle,
                            durationSec = durationSec,
                            visibility = visibility,
                            aiGenerated = aiGenerated,
                            onPublished = {
                                navigateToTab(HomeRoute())
                            }
                        )
                    }
                )
            }

            composable<NotificationsRoute> {
                NotificationsScreen(
                    notificationsState = notificationsState,
                    onMarkRead = viewModel::markNotificationRead,
                    onMarkAllRead = viewModel::markAllNotificationsRead,
                    onOpenVideo = { videoId ->
                        navController.navigate(HomeRoute(initialVideoId = videoId)) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                inclusive = false
                            }
                            launchSingleTop = true
                        }
                    },
                    onOpenProfile = { creatorId ->
                        if (creatorId == currentUserId) {
                            navigateToTab(ProfileRoute(userId = null))
                        } else {
                            navController.navigate(ProfileRoute(userId = creatorId))
                        }
                    }
                )
            }

            composable<ProfileRoute> { backStackEntry ->
                val args = backStackEntry.toRoute<ProfileRoute>()
                val targetUserId = args.userId ?: currentUserId
                val isOwn = targetUserId == currentUserId
                val allVideos = (feedState as? UiState.Success)?.data ?: emptyList()

                val resolvedProfile: PublicProfile? = if (isOwn) {
                    myProfile
                } else {
                    allPublicProfiles.firstOrNull { it.userId == targetUserId || it.id == targetUserId }
                        ?: allVideos.firstOrNull { it.creatorId == targetUserId }?.let { sample ->
                            PublicProfile(
                                id = sample.creatorId,
                                userId = sample.creatorId,
                                displayName = sample.creatorName,
                                handle = sample.creatorHandle,
                                avatarPreset = sample.creatorAvatarPreset,
                                bio = "ZILI Creator"
                            )
                        }
                }

                val creatorVideos = remember(isOwn, myVideos, allVideos, targetUserId) {
                    if (isOwn) myVideos
                    else allVideos.filter { it.creatorId == targetUserId }
                }

                ProfileScreen(
                    profile = resolvedProfile,
                    isOwnProfile = isOwn,
                    isFollowingCreator = targetUserId in followingIds,
                    creatorVideos = creatorVideos,
                    allFeedVideos = allVideos,
                    savedInteractions = if (isOwn) savedInteractions else emptyList(),
                    likedInteractions = if (isOwn) likedInteractions else emptyList(),
                    aiCreations = if (isOwn) aiCreations else emptyList(),
                    followingEdges = if (isOwn) followingEdges else emptyList(),
                    followerEdges = if (isOwn) followerEdges else emptyList(),
                    showLikedTab = if (isOwn) (userSettings?.showLikedVideos ?: true) else false,
                    onBack = if (isOwn) null else {
                        { navController.popBackStack() }
                    },
                    onWatchVideo = { videoId ->
                        navController.navigate(HomeRoute(initialVideoId = videoId)) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                inclusive = false
                            }
                            launchSingleTop = true
                        }
                    },
                    onToggleFollow = {
                        val target = resolvedProfile ?: return@ProfileScreen
                        viewModel.toggleFollow(
                            creatorId = target.userId.ifBlank { targetUserId },
                            creatorName = target.displayName,
                            creatorHandle = target.handle,
                            creatorAvatarPreset = target.avatarPreset
                        )
                    },
                    onUpdateProfile = viewModel::updateProfile,
                    onOpenDashboard = { navController.navigate(DashboardRoute) },
                    onOpenSettings = { navController.navigate(SettingsRoute) },
                    onOpenAiStudio = { navController.navigate(AiStudioRoute) },
                    onDeleteAiCreation = viewModel::deleteAiCreation,
                    onOpenCreatorProfile = { creatorId ->
                        if (creatorId == currentUserId) {
                            navigateToTab(ProfileRoute(userId = null))
                        } else {
                            navController.navigate(ProfileRoute(userId = creatorId))
                        }
                    }
                )
            }

            composable<AiStudioRoute> {
                AiStudioScreen(
                    aiPhotoState = aiPhotoState,
                    aiScriptState = aiScriptState,
                    onBack = { navController.popBackStack() },
                    onGeneratePhoto = { prompt, style, referenceBitmap ->
                        viewModel.generateAiPhoto(
                            context = context,
                            prompt = prompt,
                            stylePreset = style,
                            referenceBitmap = referenceBitmap
                        )
                    },
                    onGenerateVideoScript = { topic, durationSec, style ->
                        viewModel.generateAiVideoScript(
                            topic = topic,
                            durationSeconds = durationSec,
                            styleVibe = style
                        )
                    },
                    onPublishPhotoReel = { caption, localImagePath ->
                        viewModel.publishVideo(
                            caption = caption,
                            hashtagsInput = "#aiart #zili #nanobanana",
                            videoUrl = "",
                            coverPreset = localImagePath,
                            musicTitle = "ZILI AI Ambient Synth",
                            durationSec = 12L,
                            visibility = "public",
                            aiGenerated = true,
                            onPublished = {
                                navigateToTab(HomeRoute())
                            }
                        )
                    },
                    onUseScriptInCamera = { blueprint ->
                        viewModel.setTeleprompterBlueprint(blueprint)
                        navigateToTab(CreateRoute)
                    }
                )
            }

            composable<DashboardRoute> {
                CreatorDashboardScreen(
                    profile = myProfile,
                    myVideos = myVideos,
                    followersCount = followerEdges.size.toLong(),
                    onBack = { navController.popBackStack() },
                    onDeleteVideo = viewModel::deleteVideo
                )
            }

            composable<SettingsRoute> {
                SettingsScreen(
                    settings = userSettings,
                    onBack = { navController.popBackStack() },
                    onUpdateSettings = viewModel::updateSettings,
                    onSignOut = onSignOut
                )
            }
        }
    }
}
