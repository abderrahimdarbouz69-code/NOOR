package com.example.domain

import com.example.model.NoorVideo
import com.example.model.PublicUserProfile
import com.example.model.SocialPost

/**
 * Arabic/Latin-aware normalization and multi-field relevance scoring for
 * YouTube-style unified search across Friends, Videos, and Posts.
 */
object ArabicSearchUtils {

    private val DIACRITICS_REGEX = Regex("[\\u064B-\\u065F\\u0670\\u0640]")

    fun normalize(input: String): String {
        if (input.isBlank()) return ""
        return input
            .trim()
            .lowercase()
            .removePrefix("@")
            .removePrefix("#")
            .replace(DIACRITICS_REGEX, "")
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ٱ', 'ا')
            .replace('ة', 'ه')
            .replace('ى', 'ي')
            .replace('ؤ', 'و')
            .replace('ئ', 'ي')
            .replace(Regex("\\s+"), " ")
    }

    /**
     * Merges public directory profiles with any creators/authors observed in
     * videos or posts so every user who has ever interacted can still be discovered.
     */
    fun buildUnifiedFriendDirectory(
        publicProfiles: List<PublicUserProfile>,
        videos: List<NoorVideo>,
        posts: List<SocialPost>,
        currentUserId: String
    ): List<PublicUserProfile> {
        val byUid = LinkedHashMap<String, PublicUserProfile>()
        publicProfiles.forEach { p ->
            val uid = p.userId.ifBlank { p.id }
            if (uid.isNotBlank()) byUid[uid] = p.copy(userId = uid)
        }
        videos.forEach { v ->
            if (v.creatorId.isNotBlank() && v.creatorId !in byUid) {
                byUid[v.creatorId] = PublicUserProfile(
                    id = v.creatorId,
                    userId = v.creatorId,
                    displayName = v.creatorName.ifBlank { "صانع محتوى نور" },
                    bio = "صانع محتوى في مجتمع نور • ${v.category}",
                    verifiedBadge = v.verifiedIslamicContent,
                    profileVisibility = "public",
                    allowDirectMessages = true,
                    searchKeywords = "${v.creatorName} ${v.category} ${v.creatorId}"
                )
            }
        }
        posts.forEach { post ->
            if (post.authorId.isNotBlank() && post.authorId !in byUid) {
                byUid[post.authorId] = PublicUserProfile(
                    id = post.authorId,
                    userId = post.authorId,
                    displayName = post.authorName.ifBlank { "عضو نور" },
                    bio = "عضو نشط في مجتمع نور",
                    verifiedBadge = post.authorVerified,
                    profileVisibility = "public",
                    allowDirectMessages = true,
                    searchKeywords = "${post.authorName} ${post.authorId}"
                )
            }
        }
        return byUid.values.sortedWith(
            compareByDescending<PublicUserProfile> { it.userId != currentUserId }
                .thenByDescending { it.verifiedBadge }
                .thenByDescending { it.username.isNotBlank() }
                .thenBy { it.displayName }
        )
    }

    fun scoreProfile(profile: PublicUserProfile, rawQuery: String): Int {
        val q = normalize(rawQuery)
        if (q.isEmpty()) return 1
        val tokens = q.split(" ").filter { it.isNotBlank() }
        if (tokens.isEmpty()) return 1

        val usernameNorm = normalize(profile.username)
        val displayNorm = normalize(profile.displayName)
        val uidNorm = normalize(profile.userId)
        val isPrivate = profile.profileVisibility == "private"
        val bioNorm = if (isPrivate) "" else normalize(profile.bio)
        val cityNorm = if (isPrivate) "" else normalize(profile.cityName)
        val webNorm = if (isPrivate) "" else normalize(profile.websiteUrl)
        val keywordsNorm = if (isPrivate) "$usernameNorm $displayNorm $uidNorm" else normalize(profile.searchKeywords)

        val haystack = "$usernameNorm $displayNorm $uidNorm $bioNorm $cityNorm $webNorm $keywordsNorm"
        if (!tokens.all { token -> haystack.contains(token) }) return 0

        var score = 10
        when {
            usernameNorm.isNotEmpty() && usernameNorm == q -> score += 120
            uidNorm == q -> score += 110
            displayNorm == q -> score += 100
            usernameNorm.startsWith(q) -> score += 75
            displayNorm.startsWith(q) -> score += 65
            uidNorm.startsWith(q) -> score += 55
            usernameNorm.contains(q) -> score += 45
            displayNorm.contains(q) -> score += 35
            cityNorm.contains(q) -> score += 20
            bioNorm.contains(q) -> score += 15
            webNorm.contains(q) -> score += 12
        }
        if (profile.verifiedBadge) score += 5
        return score
    }

    fun scoreVideo(video: NoorVideo, rawQuery: String): Int {
        val q = normalize(rawQuery)
        if (q.isEmpty()) return 1
        val tokens = q.split(" ").filter { it.isNotBlank() }
        if (tokens.isEmpty()) return 1

        val titleNorm = normalize(video.title)
        val creatorNorm = normalize(video.creatorName)
        val categoryNorm = normalize(video.category)
        val descNorm = normalize(video.description)
        val sourceNorm = normalize(video.sourceReference)
        val formatNorm = if (video.formatType == "short") "شورتس short قصير shorts" else "فيديو طويل long"

        val haystack = "$titleNorm $creatorNorm $categoryNorm $descNorm $sourceNorm $formatNorm"
        if (!tokens.all { token -> haystack.contains(token) }) return 0

        var score = 10
        when {
            titleNorm == q -> score += 120
            titleNorm.startsWith(q) -> score += 80
            titleNorm.contains(q) -> score += 55
            creatorNorm.contains(q) -> score += 40
            categoryNorm.contains(q) -> score += 30
            sourceNorm.contains(q) -> score += 20
            descNorm.contains(q) -> score += 12
        }
        if (video.verifiedIslamicContent) score += 5
        score += (video.viewsCount.coerceAtMost(200L) / 20L).toInt()
        return score
    }

    fun scorePost(post: SocialPost, rawQuery: String): Int {
        val q = normalize(rawQuery)
        if (q.isEmpty()) return 1
        val tokens = q.split(" ").filter { it.isNotBlank() }
        if (tokens.isEmpty()) return 1

        val bodyNorm = normalize(post.body)
        val authorNorm = normalize(post.authorName)
        val pollQNorm = normalize(post.pollQuestion)
        val pollOptsNorm = normalize(post.pollOptions.joinToString(" "))
        val tagsNorm = normalize(post.hashtags.joinToString(" "))
        val sourceNorm = normalize(post.sourceReference)
        val typeNorm = when (post.postType) {
            "poll" -> "استطلاع poll تصويت"
            "story_note" -> "خاطره قصه story"
            else -> "منشور post"
        }

        val haystack = "$bodyNorm $authorNorm $pollQNorm $pollOptsNorm $tagsNorm $sourceNorm $typeNorm"
        if (!tokens.all { token -> haystack.contains(token) }) return 0

        var score = 10
        when {
            tagsNorm.contains(q) -> score += 60
            pollQNorm.contains(q) -> score += 55
            bodyNorm.startsWith(q) -> score += 50
            bodyNorm.contains(q) -> score += 40
            authorNorm.contains(q) -> score += 35
            sourceNorm.contains(q) -> score += 20
        }
        if (post.authorVerified) score += 5
        if (post.pinned) score += 4
        return score
    }
}
