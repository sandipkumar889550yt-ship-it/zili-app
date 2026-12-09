package com.example.data

import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val bio: String = "",
    val avatarUrl: String = "",
    val avatarPreset: String = "neon_purple",
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val totalLikes: Long = 0L,
    val totalViews: Long = 0L,
    val publicVisible: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val privateAccount: Boolean = false,
    val allowComments: Boolean = true,
    val allowShares: Boolean = true,
    val showLikedVideos: Boolean = true,
    val autoPlayVideos: Boolean = true,
    val dataSaverMode: Boolean = false,
    val pushNotifications: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ShortVideo(
    @DocumentId val id: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val creatorHandle: String = "",
    val creatorAvatarPreset: String = "neon_purple",
    val caption: String = "",
    val hashtags: List<String> = emptyList(),
    val videoUrl: String = "",
    val coverPreset: String = "neon_city",
    val musicTitle: String = "Original Sound",
    val durationSec: Long = 15L,
    val visibility: String = "public",
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val sharesCount: Long = 0L,
    val viewsCount: Long = 0L,
    val aiGenerated: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isCuratedSample: Boolean
        get() = id.startsWith("curated_")
}

@Keep
@IgnoreExtraProperties
data class VideoComment(
    @DocumentId val id: String = "",
    val videoId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val authorAvatarPreset: String = "neon_purple",
    val text: String = "",
    val visibility: String = "public",
    val likesCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FollowEdge(
    @DocumentId val id: String = "",
    val followerId: String = "",
    val followingId: String = "",
    val followingName: String = "",
    val followingHandle: String = "",
    val followingAvatarPreset: String = "neon_purple",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VideoInteraction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val videoId: String = "",
    val creatorId: String = "",
    val caption: String = "",
    val coverPreset: String = "neon_city",
    val durationSec: Long = 15L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiCreation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val kind: String = "video_script", // "photo" or "video_script"
    val prompt: String = "",
    val title: String = "",
    val hook: String = "",
    val scriptBody: String = "",
    val hashtags: List<String> = emptyList(),
    val localImagePath: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val actorId: String = "",
    val actorName: String = "",
    val actorHandle: String = "",
    val actorAvatarPreset: String = "cyber_blue",
    val category: String = "like", // "like", "comment", "follow"
    val message: String = "",
    val videoId: String? = null,
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AiVideoBlueprint(
    val title: String,
    val hook: String,
    val scenes: List<String>,
    val voiceover: String,
    val audioVibe: String,
    val caption: String,
    val hashtags: List<String>
)

data class TrendingHashtag(
    val tag: String,
    val viewsLabel: String,
    val category: String
)

object CuratedFeedCatalog {
    val curatedCreators: List<PublicProfile> = listOf(
        PublicProfile(
            id = "curated_creator_kaelen",
            userId = "curated_creator_kaelen",
            displayName = "Kaelen Voss",
            handle = "@kaelenvoss",
            bio = "Night street cinematographer & neon colorist in Tokyo.",
            avatarPreset = "neon_purple",
            followersCount = 128400L,
            followingCount = 184L,
            totalLikes = 1420000L,
            totalViews = 8400000L,
            publicVisible = true
        ),
        PublicProfile(
            id = "curated_creator_mira",
            userId = "curated_creator_mira",
            displayName = "Mira Sato",
            handle = "@miramoves",
            bio = "Choreographer • Stage visuals • Tour rehearsals.",
            avatarPreset = "cyber_blue",
            followersCount = 342000L,
            followingCount = 92L,
            totalLikes = 4910000L,
            totalViews = 19200000L,
            publicVisible = true
        ),
        PublicProfile(
            id = "curated_creator_zephyr",
            userId = "curated_creator_zephyr",
            displayName = "Zephyr AI",
            handle = "@zephyrstudio",
            bio = "Generative dreamscapes, cosmic shaders & digital art.",
            avatarPreset = "cyan_glow",
            followersCount = 89500L,
            followingCount = 41L,
            totalLikes = 960000L,
            totalViews = 5100000L,
            publicVisible = true
        ),
        PublicProfile(
            id = "curated_creator_aria",
            userId = "curated_creator_aria",
            displayName = "Aria Pulse",
            handle = "@ariapulse",
            bio = "Synthwave producer & micro-film storyteller.",
            avatarPreset = "rose_neon",
            followersCount = 215000L,
            followingCount = 230L,
            totalLikes = 2310000L,
            totalViews = 11300000L,
            publicVisible = true
        )
    )

    val starterVideos: List<ShortVideo> = listOf(
        ShortVideo(
            id = "curated_vid_1",
            creatorId = "curated_creator_kaelen",
            creatorName = "Kaelen Voss",
            creatorHandle = "@kaelenvoss",
            creatorAvatarPreset = "neon_purple",
            caption = "Rain-soaked alleys at 2AM hit different under violet neon.",
            hashtags = listOf("#neon", "#cinema", "#tokyo", "#nightvibes"),
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
            coverPreset = "neon_city",
            musicTitle = "Midnight Drift — Kaelen Voss",
            durationSec = 15L,
            visibility = "public",
            likesCount = 24800L,
            commentsCount = 412L,
            sharesCount = 1320L,
            viewsCount = 310400L,
            aiGenerated = false
        ),
        ShortVideo(
            id = "curated_vid_2",
            creatorId = "curated_creator_mira",
            creatorName = "Mira Sato",
            creatorHandle = "@miramoves",
            creatorAvatarPreset = "cyber_blue",
            caption = "Laser grid choreography warm-up before tonight's arena show!",
            hashtags = listOf("#dance", "#choreography", "#stage", "#fyp"),
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4",
            coverPreset = "dance_stage",
            musicTitle = "Hyperion Beat (Tour Edit) — Mira Sato",
            durationSec = 28L,
            visibility = "public",
            likesCount = 68900L,
            commentsCount = 1140L,
            sharesCount = 4210L,
            viewsCount = 920000L,
            aiGenerated = false
        ),
        ShortVideo(
            id = "curated_vid_3",
            creatorId = "curated_creator_zephyr",
            creatorName = "Zephyr AI",
            creatorHandle = "@zephyrstudio",
            creatorAvatarPreset = "cyan_glow",
            caption = "Bioluminescent nebula waves crafted in ZILI AI Studio.",
            hashtags = listOf("#aiart", "#cosmic", "#zili", "#digitalart"),
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoy.mp4",
            coverPreset = "cosmic_art",
            musicTitle = "Orbital Echoes — Zephyr Synth",
            durationSec = 18L,
            visibility = "public",
            likesCount = 19300L,
            commentsCount = 289L,
            sharesCount = 890L,
            viewsCount = 245000L,
            aiGenerated = true
        ),
        ShortVideo(
            id = "curated_vid_4",
            creatorId = "curated_creator_aria",
            creatorName = "Aria Pulse",
            creatorHandle = "@ariapulse",
            creatorAvatarPreset = "rose_neon",
            caption = "30-second synth breakdown: layering sub-bass & glass arps.",
            hashtags = listOf("#music", "#synthwave", "#producer", "#studio"),
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4",
            coverPreset = "ai_banner",
            musicTitle = "Violet Horizon — Aria Pulse",
            durationSec = 34L,
            visibility = "public",
            likesCount = 41200L,
            commentsCount = 675L,
            sharesCount = 1940L,
            viewsCount = 530000L,
            aiGenerated = false
        ),
        ShortVideo(
            id = "curated_vid_5",
            creatorId = "curated_creator_kaelen",
            creatorName = "Kaelen Voss",
            creatorHandle = "@kaelenvoss",
            creatorAvatarPreset = "neon_purple",
            caption = "One-take handheld gimbal glide through Shibuya reflections.",
            hashtags = listOf("#filmmaking", "#neon", "#transitions", "#fyp"),
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerMeltdowns.mp4",
            coverPreset = "neon_city",
            musicTitle = "Chrome Rain — LoFi Cut",
            durationSec = 45L,
            visibility = "public",
            likesCount = 31500L,
            commentsCount = 520L,
            sharesCount = 1580L,
            viewsCount = 412000L,
            aiGenerated = false
        )
    )

    val trendingHashtags: List<TrendingHashtag> = listOf(
        TrendingHashtag("#neon", "18.4M views", "Visuals"),
        TrendingHashtag("#aiart", "12.9M views", "AI Studio"),
        TrendingHashtag("#dance", "45.2M views", "Music & Moves"),
        TrendingHashtag("#cinema", "9.6M views", "Filmmaking"),
        TrendingHashtag("#synthwave", "6.3M views", "Audio"),
        TrendingHashtag("#fyp", "92.1M views", "Trending")
    )

    fun coverDrawableRes(preset: String): Int = when (preset) {
        "neon_city" -> R.drawable.img_reel_neon_city
        "dance_stage" -> R.drawable.img_reel_dance_stage
        "cosmic_art" -> R.drawable.img_reel_cosmic_art
        else -> R.drawable.img_ai_studio_banner
    }
}

fun formatCompactCount(count: Long): String {
    return when {
        count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000.0).replace(".0M", "M")
        count >= 1_000 -> String.format("%.1fK", count / 1_000.0).replace(".0K", "K")
        else -> count.toString()
    }
}
