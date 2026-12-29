package com.example.data

import androidx.annotation.DrawableRes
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

enum class VideoCategory(val label: String) {
    Music("Music"),
    Travel("Travel"),
    Food("Food"),
    Tech("Tech"),
    Comedy("Comedy"),
    Lifestyle("Lifestyle");

    companion object {
        fun fromRaw(raw: String): VideoCategory =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: Lifestyle
    }
}

enum class NotificationKind {
    LIKE, COMMENT, FOLLOW, POST, SAVE;

    companion object {
        fun fromRaw(raw: String): NotificationKind =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: POST
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val handle: String = "",
    val bio: String = "",
    val avatarUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VideoPost(
    @DocumentId val id: String = "",
    val userId: String = "",
    val creatorName: String = "",
    val creatorHandle: String = "",
    val caption: String = "",
    val hashtags: String = "",
    val soundName: String = "",
    val videoUrl: String = "",
    val thumbnailKey: String = "neon",
    val category: String = VideoCategory.Music.label,
    val localOnly: Boolean = false,
    val durationSec: Long = 15L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VideoBookmark(
    @DocumentId val id: String = "",
    val videoId: String = "",
    val caption: String = "",
    val creatorHandle: String = "",
    val videoUrl: String = "",
    val thumbnailKey: String = "neon",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FollowedCreator(
    @DocumentId val id: String = "",
    val creatorId: String = "",
    val creatorHandle: String = "",
    val creatorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VideoComment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val videoId: String = "",
    val authorName: String = "",
    val authorHandle: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ActivityNotification(
    @DocumentId val id: String = "",
    val kind: String = NotificationKind.POST.name,
    val title: String = "",
    val detail: String = "",
    val targetVideoId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class FeedClip(
    val id: String,
    val creatorId: String,
    val creatorName: String,
    val creatorHandle: String,
    val caption: String,
    val hashtags: List<String>,
    val soundName: String,
    val videoUrl: String,
    val thumbnailKey: String,
    val category: VideoCategory,
    val durationSec: Int,
    val baseLikes: Int,
    val baseComments: Int,
    val baseShares: Int,
    val baseSaves: Int,
    val isUserCreated: Boolean = false,
    val localOnly: Boolean = false,
    val presetComments: List<PresetComment> = emptyList()
)

data class PresetComment(
    val id: String,
    val authorName: String,
    val authorHandle: String,
    val text: String,
    val timeAgo: String,
    val likes: Int
)

@DrawableRes
fun thumbnailResForKey(key: String): Int = when (key.lowercase()) {
    "nature", "travel" -> R.drawable.img_thumb_nature
    "cooking", "food" -> R.drawable.img_thumb_cooking
    else -> R.drawable.img_thumb_neon
}

fun formatCompactCount(count: Int): String = when {
    count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000f).replace(".0M", "M")
    count >= 1_000 -> String.format("%.1fK", count / 1_000f).replace(".0K", "K")
    else -> count.toString()
}

fun VideoPost.toFeedClip(): FeedClip = FeedClip(
    id = id,
    creatorId = userId,
    creatorName = creatorName.ifBlank { "Creator" },
    creatorHandle = creatorHandle.ifBlank { "creator" },
    caption = caption,
    hashtags = hashtags.split(" ", ",").map { it.trim() }.filter { it.isNotBlank() },
    soundName = soundName.ifBlank { "Original Sound" },
    videoUrl = videoUrl,
    thumbnailKey = thumbnailKey,
    category = VideoCategory.fromRaw(category),
    durationSec = durationSec.toInt().coerceAtLeast(1),
    baseLikes = 1,
    baseComments = 0,
    baseShares = 0,
    baseSaves = 0,
    isUserCreated = true,
    localOnly = localOnly,
    presetComments = emptyList()
)

object StarterClips {
    val items: List<FeedClip> = listOf(
        FeedClip(
            id = "clip_wok_flames",
            creatorId = "creator_chef_rafi",
            creatorName = "Chef Rafi",
            creatorHandle = "chef_rafi",
            caption = "Quick animated trailer with full audio — test Mute / Unmute right here!",
            hashtags = listOf("#cinema", "#trailer", "#audio", "#viral"),
            soundName = "Trailer Score - Original Audio",
            videoUrl = "https://media.w3.org/2010/05/sintel/trailer.mp4",
            thumbnailKey = "cooking",
            category = VideoCategory.Food,
            durationSec = 52,
            baseLikes = 41300,
            baseComments = 910,
            baseShares = 5620,
            baseSaves = 11400,
            presetComments = listOf(
                PresetComment("pc6", "Farah Clips", "farah_eats", "Sound quality bohat zabardast hai!", "35m", 98),
                PresetComment("pc7", "Usman Edits", "usman_kitchen", "Love the pacing on this one", "3h", 64)
            )
        ),
        FeedClip(
            id = "clip_neon_drop",
            creatorId = "creator_maya_beats",
            creatorName = "Maya Beats",
            creatorHandle = "maya_beats",
            caption = "Ocean glow in slow motion — swipe up for the next clip!",
            hashtags = listOf("#music", "#nightlife", "#glow", "#fyp"),
            soundName = "Original Sound - Maya Beats (Ambient)",
            videoUrl = "https://test-videos.co.uk/vids/jellyfish/mp4/h264/360/Jellyfish_360_10s_1MB.mp4",
            thumbnailKey = "neon",
            category = VideoCategory.Music,
            durationSec = 10,
            baseLikes = 12400,
            baseComments = 418,
            baseShares = 1820,
            baseSaves = 3090,
            presetComments = listOf(
                PresetComment("pc1", "Bilal Khan", "bilal_k", "Yeh lighting aur motion dono kamaal hain!", "2h", 84),
                PresetComment("pc2", "Sana Ali", "sana_vibes", "Sound on karke dekhna zabardast hai", "4h", 41),
                PresetComment("pc3", "Zain Dev", "zain_creates", "Smooth loop bhai!", "6h", 19)
            )
        ),
        FeedClip(
            id = "clip_alpine_drive",
            creatorId = "creator_omar_travels",
            creatorName = "Omar Trails",
            creatorHandle = "omar_trails",
            caption = "Morning garden bloom in crisp close-up. Tap pause to inspect the frame.",
            hashtags = listOf("#travel", "#nature", "#macro", "#peace"),
            soundName = "Horizon Drift - Ambient LoFi",
            videoUrl = "https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4",
            thumbnailKey = "nature",
            category = VideoCategory.Travel,
            durationSec = 5,
            baseLikes = 28900,
            baseComments = 642,
            baseShares = 4210,
            baseSaves = 8750,
            presetComments = listOf(
                PresetComment("pc4", "Areeba N.", "areeba_frames", "Nature macro shots are always relaxing", "1h", 132),
                PresetComment("pc5", "Hamza Tariq", "hamza_rider", "Crisp colors!", "5h", 57)
            )
        ),
        FeedClip(
            id = "clip_joy_ride",
            creatorId = "creator_nina_motion",
            creatorName = "Nina Motion",
            creatorHandle = "nina_motion",
            caption = "Tiny wings in golden daylight. Swipe up or down to switch reels.",
            hashtags = listOf("#lifestyle", "#nature", "#reels", "#cinema"),
            soundName = "Daylight Pulse - Synth Loop",
            videoUrl = "https://flutter.github.io/assets-for-api-docs/assets/videos/butterfly.mp4",
            thumbnailKey = "neon",
            category = VideoCategory.Lifestyle,
            durationSec = 7,
            baseLikes = 16700,
            baseComments = 294,
            baseShares = 1490,
            baseSaves = 2810,
            presetComments = listOf(
                PresetComment("pc8", "Karan M.", "karan_edits", "Color grading 10/10", "2h", 45)
            )
        ),
        FeedClip(
            id = "clip_tech_rush",
            creatorId = "creator_danish_tech",
            creatorName = "Danish Tech",
            creatorHandle = "danish_tech",
            caption = "Smooth playback test with looping short clip and instant scrubbing.",
            hashtags = listOf("#tech", "#camera", "#creator", "#gear"),
            soundName = "Digital Echo - Studio Loop",
            videoUrl = "https://flutter.github.io/assets-for-api-docs/assets/videos/bee.mp4",
            thumbnailKey = "nature",
            category = VideoCategory.Tech,
            durationSec = 4,
            baseLikes = 9240,
            baseComments = 188,
            baseShares = 790,
            baseSaves = 1940,
            presetComments = listOf(
                PresetComment("pc9", "Taha Clips", "taha_vlogs", "Playback bohat smooth hai", "1d", 27)
            )
        ),
        FeedClip(
            id = "clip_comedy_spark",
            creatorId = "creator_zoya_laughs",
            creatorName = "Zoya Laughs",
            creatorHandle = "zoya_laughs",
            caption = "Classic 10-second loop — double-tap anywhere to drop a heart!",
            hashtags = listOf("#comedy", "#relatable", "#loop", "#foryou"),
            soundName = "Funny Loop - Original Audio",
            videoUrl = "https://test-videos.co.uk/vids/bigbuckbunny/mp4/h264/360/Big_Buck_Bunny_360_10s_1MB.mp4",
            thumbnailKey = "cooking",
            category = VideoCategory.Comedy,
            durationSec = 10,
            baseLikes = 53800,
            baseComments = 1420,
            baseShares = 9340,
            baseSaves = 6120,
            presetComments = listOf(
                PresetComment("pc10", "Hina R.", "hina_daily", "Har raat ka yahi haal hai haha", "40m", 211),
                PresetComment("pc11", "Ali Raza", "ali_r", "Double tap animation awesome hai", "2h", 77)
            )
        )
    )

    val trendingTags: List<String> = listOf(
        "#fyp", "#music", "#travel", "#streetfood", "#tech", "#comedy", "#sunset", "#beats"
    )
}
