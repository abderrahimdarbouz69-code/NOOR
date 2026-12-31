package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class TafsirScholar(val firestoreKey: String, val arabicName: String, val quranComId: Int) {
    IBN_KATHIR("ibn_kathir", "تفسير ابن كثير", 14),
    TABARI("tabari", "تفسير الطبري", 15),
    QURTUBI("qurtubi", "تفسير القرطبي", 90),
    MUYASSAR("muyassar", "التفسير الميسر", 16);

    companion object {
        fun fromKey(raw: String?): TafsirScholar =
            entries.firstOrNull { it.firestoreKey == raw } ?: IBN_KATHIR
    }
}

enum class BookmarkType(val firestoreKey: String, val arabicLabel: String) {
    QURAN("quran", "آية قرآنية"),
    HADITH("hadith", "حديث شريف"),
    LESSON("lesson", "درس إسلامي"),
    TAJWEED("tajweed", "قاعدة تجويد"),
    VIDEO("video", "مرئي إسلامي");

    companion object {
        fun fromKey(raw: String?): BookmarkType =
            entries.firstOrNull { it.firestoreKey == raw } ?: QURAN
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "مسلم",
    val cityName: String = "مكة المكرمة",
    val latitude: Double = 21.4225,
    val longitude: Double = 39.8262,
    val preferredTafsir: String = TafsirScholar.IBN_KATHIR.firestoreKey,
    val lastSurahNumber: Long = 1L,
    val lastAyahNumber: Long = 1L,
    // Upgraded NOOR profile, rewards, wellbeing & privacy fields (optional in existing docs)
    val rewardPoints: Long = 0L,
    val streakDays: Long = 1L,
    val verifiedBadge: Boolean = false,
    val claimedMilestones: List<String> = emptyList(),
    val lastActiveDateKey: String = "",
    val cosmeticTheme: String = "emerald_sanctuary",
    val parentalModeEnabled: Boolean = false,
    val dailyLimitMinutes: Long = 60L,
    val darkModeEnabled: Boolean = true,
    val acceptedPolicyVersion: String = "",
    val acceptedPolicyAt: Long = 0L,
    val appLanguage: String = "ar",
    val fontScale: Double = 1.0,
    val allowDirectMessages: Boolean = true,
    val profileVisibility: String = "public",
    val autoplayVideos: Boolean = false,
    val dataSaverEnabled: Boolean = false,
    // Complete social profile fields (optional for backwards compatibility)
    val username: String = "",
    val bio: String = "",
    val websiteUrl: String = "",
    val avatarLocalPath: String = "",
    val avatarUrl: String = "",
    val coverLocalPath: String = "",
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val accountStatus: String = "active",
    val banReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserBookmark(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemType: String = BookmarkType.QURAN.firestoreKey,
    val refId: String = "",
    val title: String = "",
    val excerpt: String = "",
    val scholarSource: String = "",
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyWorshipLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val completedAdhkarIds: List<String> = emptyList(),
    val prayersLogged: List<String> = emptyList(),
    val quranVersesRead: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReminderSettings(
    @DocumentId val id: String = "",
    val userId: String = "",
    val prayerAlertsEnabled: Boolean = true,
    val morningAdhkarEnabled: Boolean = true,
    val eveningAdhkarEnabled: Boolean = true,
    val sleepAdhkarEnabled: Boolean = true,
    val postPrayerAdhkarEnabled: Boolean = true,
    val morningHour: Long = 6L,
    val morningMinute: Long = 0L,
    val eveningHour: Long = 17L,
    val eveningMinute: Long = 0L,
    val sleepHour: Long = 22L,
    val sleepMinute: Long = 30L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// ---- NOOR Upgraded Social, Video, Community, Rooms & Moderation Models ----

@Keep
@IgnoreExtraProperties
data class NoorVideo(
    @DocumentId val id: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "تفسير وتدبر",
    val formatType: String = "long",       // "long" or "short"
    val orientation: String = "landscape", // "landscape" or "portrait"
    val mimeType: String = "video/mp4",    // "video/mp4" or "video/webm"
    val resolutionHeight: Long = 720L,     // strictly > 360
    val fileSizeBytes: Long = 0L,          // strictly <= 10GB
    val mediaUrl: String = "",             // local content:// or https:// MP4/WebM
    val thumbnailLabel: String = "",
    val sourceReference: String = "",
    val contentLabel: String = "verified_source", // "verified_source" or "personal_reflection"
    val noMusicAttested: Boolean = true,
    val licenseAttested: Boolean = true,
    val moderationStatus: String = "approved", // "approved", "pending_review", "removed"
    val moderationReason: String = "",
    val verifiedIslamicContent: Boolean = false,
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val viewsCount: Long = 0L,
    val offlineSupported: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VideoComment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val authorVerified: Boolean = false,
    val text: String = "",
    val moderationStatus: String = "approved",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WatchLibraryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val videoId: String = "",
    val listType: String = "watch_later", // "watch_later" or "history"
    val videoTitle: String = "",
    val creatorName: String = "",
    val formatType: String = "long",
    val mediaUrl: String = "",
    val sourceReference: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CreatorSubscription(
    @DocumentId val id: String = "",
    val userId: String = "",
    val creatorId: String = "",
    val creatorName: String = "",
    val verifiedCreator: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class QuranReadingRoom(
    @DocumentId val id: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val title: String = "",
    val targetSurahNumber: Long = 1L,
    val targetSurahName: String = "الفاتحة",
    val scheduledLabel: String = "",
    val participantCount: Long = 1L,
    val roomStatus: String = "active", // "active" or "completed"
    val verifiedHost: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NoorMessage(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val recipientId: String = "",
    val participantIds: List<String> = emptyList(),
    val threadId: String = "",
    val body: String = "",
    val messageType: String = "direct", // "direct" or "community_note"
    val replyToBody: String = "",
    val voiceNotePath: String = "",
    val readAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ModerationReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val reporterName: String = "",
    val targetType: String = "video", // "video", "comment", "appeal", "reference_correction"
    val targetId: String = "",
    val targetTitle: String = "",
    val reportKind: String = "policy_violation", // "music", "inappropriate", "copyright", "inaccurate_ref", "appeal", "policy_violation"
    val reason: String = "",
    val evidenceReference: String = "",
    val status: String = "pending", // "pending", "reviewing", "resolved", "dismissed"
    val resolutionNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SocialPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorVerified: Boolean = false,
    val postType: String = "text", // "text", "poll", "story_note"
    val body: String = "",
    val hashtags: List<String> = emptyList(),
    val pollQuestion: String = "",
    val pollOptions: List<String> = emptyList(),
    val pollVotes: Map<String, Long> = emptyMap(),
    val votedUserIds: List<String> = emptyList(),
    val pinned: Boolean = false,
    val likesCount: Long = 0L,
    val likedUserIds: List<String> = emptyList(),
    val sourceReference: String = "",
    val moderationStatus: String = "approved",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BlockedUser(
    @DocumentId val id: String = "",
    val userId: String = "",
    val blockedUserId: String = "",
    val blockedUserName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val ticketType: String = "support", // "support", "complaint", "suggestion", "bug"
    val subject: String = "",
    val message: String = "",
    val status: String = "open", // "open", "in_progress", "resolved"
    val responseNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "مسلم",
    val username: String = "",
    val bio: String = "",
    val cityName: String = "",
    val websiteUrl: String = "",
    val avatarUrl: String = "",
    val verifiedBadge: Boolean = false,
    val profileVisibility: String = "public",
    val allowDirectMessages: Boolean = true,
    val followersCount: Long = 0L,
    val followingCount: Long = 0L,
    val searchKeywords: String = "",
    val accountStatus: String = "active",
    val banReason: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

