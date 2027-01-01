package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.ArabicSearchUtils
import com.example.model.CreatorSubscription
import com.example.model.NoorVideo
import com.example.model.PublicUserProfile
import com.example.model.SocialPost
import com.example.model.VideoComment
import com.example.model.WatchLibraryEntry
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.PublicProfileAvatar
import com.example.ui.components.PublicProfilePreviewSheet
import com.example.ui.components.VerifiedIslamicBadge
import com.example.ui.components.xFilterChipBorder
import com.example.ui.components.xFilterChipColors
import com.example.ui.components.xTextFieldColors
import com.example.ui.theme.AmiriFontFamily

private val SUGGESTED_SEARCH_TERMS = listOf(
    "القرآن",
    "تفسير",
    "شورتس",
    "أذكار",
    "ابن كثير",
    "مكة",
    "السيرة",
    "#تدبر"
)

@Composable
fun ExploreSearchScreen(
    currentUserId: String,
    publicProfiles: List<PublicUserProfile>,
    videos: List<NoorVideo>,
    posts: List<SocialPost>,
    activeComments: List<VideoComment>,
    likedVideoIds: Set<String>,
    watchLibrary: List<WatchLibraryEntry>,
    subscriptions: List<CreatorSubscription>,
    blockedUserIds: Set<String>,
    recentSearches: List<String>,
    initialQuery: String = "",
    onSaveRecentSearch: (String) -> Unit,
    onRemoveRecentSearch: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    onBack: () -> Unit,
    onMessageFriend: (userId: String, displayName: String) -> Unit,
    onToggleSubscribe: (creatorId: String, creatorName: String, verified: Boolean) -> Unit,
    onBlockUser: (userId: String, displayName: String) -> Unit,
    onSelectVideoForComments: (String?) -> Unit,
    onAddComment: (NoorVideo, String, () -> Unit) -> Unit,
    onRecordVideoWatched: (NoorVideo) -> Unit,
    onToggleVideoLike: (NoorVideo) -> Unit,
    onToggleWatchLater: (NoorVideo) -> Unit,
    onTogglePostLike: (SocialPost) -> Unit,
    onVotePoll: (SocialPost, Int) -> Unit,
    onSubmitReport: (String, String, String, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current

    var query by remember(initialQuery) { mutableStateOf(initialQuery) }
    var activeFilter by remember { mutableIntStateOf(0) } // 0=All, 1=Friends, 2=Videos, 3=Posts
    var selectedFriendPreview by remember { mutableStateOf<PublicUserProfile?>(null) }
    var playingVideo by remember { mutableStateOf<NoorVideo?>(null) }
    var reportTarget by remember { mutableStateOf<Triple<String, String, String>?>(null) } // type, id, title

    val subscribedIds = remember(subscriptions) { subscriptions.map { it.creatorId }.toSet() }
    val watchLaterIds = remember(watchLibrary) {
        watchLibrary.filter { it.listType == "watch_later" }.map { it.videoId }.toSet()
    }

    val mergedFriends = remember(publicProfiles, videos, posts, currentUserId) {
        ArabicSearchUtils.buildUnifiedFriendDirectory(publicProfiles, videos, posts, currentUserId)
    }

    val visibleVideos = remember(videos, blockedUserIds, currentUserId) {
        videos.filter {
            (it.moderationStatus == "approved" || it.creatorId == currentUserId) &&
                it.creatorId !in blockedUserIds
        }
    }

    val visiblePosts = remember(posts, blockedUserIds, currentUserId) {
        posts.filter {
            (it.moderationStatus == "approved" || it.authorId == currentUserId) &&
                it.authorId !in blockedUserIds
        }
    }

    val trimmedQuery = query.trim()

    val matchedFriends = remember(mergedFriends, trimmedQuery) {
        if (trimmedQuery.isEmpty()) mergedFriends
        else mergedFriends
            .map { it to ArabicSearchUtils.scoreProfile(it, trimmedQuery) }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .map { it.first }
    }

    val matchedVideos = remember(visibleVideos, trimmedQuery) {
        if (trimmedQuery.isEmpty()) visibleVideos
        else visibleVideos
            .map { it to ArabicSearchUtils.scoreVideo(it, trimmedQuery) }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .map { it.first }
    }

    val matchedPosts = remember(visiblePosts, trimmedQuery) {
        if (trimmedQuery.isEmpty()) visiblePosts
        else visiblePosts
            .map { it to ArabicSearchUtils.scorePost(it, trimmedQuery) }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .map { it.first }
    }

    fun submitQuery(raw: String) {
        val clean = raw.trim()
        query = clean
        if (clean.isNotEmpty()) {
            onSaveRecentSearch(clean)
            focusManager.clearFocus()
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // YouTube-style Sticky Pill Search Bar
        Surface(
            color = MaterialTheme.colorScheme.background,
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("search_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "رجوع",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = {
                            Text(
                                text = "ابحث عن صديق (@username)، فيديو أو منشور...",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "بحث",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(
                                    onClick = { query = "" },
                                    modifier = Modifier.testTag("search_clear_button")
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "مسح البحث")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { submitQuery(query) }),
                        colors = xTextFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("global_search_input")
                    )
                }

                // Classic X Category Filter Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = activeFilter == 0,
                        onClick = { activeFilter = 0 },
                        shape = RoundedCornerShape(6.dp),
                        colors = xFilterChipColors(),
                        border = xFilterChipBorder(selected = activeFilter == 0),
                        label = { Text("الكل") },
                        modifier = Modifier.testTag("search_tab_all")
                    )
                    FilterChip(
                        selected = activeFilter == 1,
                        onClick = { activeFilter = 1 },
                        shape = RoundedCornerShape(6.dp),
                        colors = xFilterChipColors(),
                        border = xFilterChipBorder(selected = activeFilter == 1),
                        label = { Text("الأشخاص (${matchedFriends.size})") },
                        modifier = Modifier.testTag("search_tab_friends")
                    )
                    FilterChip(
                        selected = activeFilter == 2,
                        onClick = { activeFilter = 2 },
                        shape = RoundedCornerShape(6.dp),
                        colors = xFilterChipColors(),
                        border = xFilterChipBorder(selected = activeFilter == 2),
                        label = { Text("الفيديوهات (${matchedVideos.size})") },
                        modifier = Modifier.testTag("search_tab_videos")
                    )
                    FilterChip(
                        selected = activeFilter == 3,
                        onClick = { activeFilter = 3 },
                        shape = RoundedCornerShape(6.dp),
                        colors = xFilterChipColors(),
                        border = xFilterChipBorder(selected = activeFilter == 3),
                        label = { Text("المنشورات (${matchedPosts.size})") },
                        modifier = Modifier.testTag("search_tab_posts")
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag("search_results_list"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Empty Query Discovery View: Recent History + Suggestions
            if (trimmedQuery.isEmpty() && activeFilter == 0) {
                if (recentSearches.isNotEmpty()) {
                    item(key = "recent_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "عمليات البحث الأخيرة",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            TextButton(onClick = onClearRecentSearches) {
                                Text("مسح الكل", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    items(recentSearches, key = { "rec_$it" }) { term ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { submitQuery(term) }
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.History, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                Text(term, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { onRemoveRecentSearch(term) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "حذف", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                item(key = "suggestions_strip") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text("اقتراحات البحث الرائجة", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SUGGESTED_SEARCH_TERMS.forEach { term ->
                                FilterChip(
                                    selected = false,
                                    onClick = { submitQuery(term) },
                                    shape = RoundedCornerShape(6.dp),
                                    colors = xFilterChipColors(),
                                    border = xFilterChipBorder(selected = false),
                                    label = { Text(term) }
                                )
                            }
                        }
                    }
                }
            }

            // 1. Friends & Creators Section
            val showFriends = activeFilter == 1 || (activeFilter == 0 && matchedFriends.isNotEmpty())
            if (showFriends) {
                item(key = "friends_section_header") {
                    Text(
                        text = if (trimmedQuery.isEmpty()) "أصدقاء وصنّاع محتوى مقترحون" else "الأشخاص والحسابات (${matchedFriends.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = AmiriFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                if (activeFilter == 0 && trimmedQuery.isEmpty() && matchedFriends.size > 2) {
                    // Compact horizontal carousel in initial discovery view
                    item(key = "friends_carousel") {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(matchedFriends.take(12), key = { "fc_${it.userId}" }) { friend ->
                                CompactFriendChipCard(
                                    profile = friend,
                                    isSelf = friend.userId == currentUserId,
                                    isSubscribed = friend.userId in subscribedIds,
                                    onOpen = { selectedFriendPreview = friend },
                                    onToggleSubscribe = {
                                        onToggleSubscribe(friend.userId, friend.displayName, friend.verifiedBadge)
                                    }
                                )
                            }
                        }
                    }
                } else if (matchedFriends.isEmpty()) {
                    item(key = "friends_empty") {
                        SearchEmptyCard(message = "لم يُعثر على حسابات مطابقة لـ \"$trimmedQuery\". جرّب الاسم أو @username أو المدينة.")
                    }
                } else {
                    val friendsToShow = if (activeFilter == 0) matchedFriends.take(4) else matchedFriends
                    items(friendsToShow, key = { "fr_${it.userId}" }) { friend ->
                        FriendSearchResultCard(
                            profile = friend,
                            isSelf = friend.userId == currentUserId,
                            isSubscribed = friend.userId in subscribedIds,
                            onOpen = {
                                if (trimmedQuery.isNotEmpty()) onSaveRecentSearch(trimmedQuery)
                                selectedFriendPreview = friend
                            },
                            onToggleSubscribe = {
                                onToggleSubscribe(friend.userId, friend.displayName, friend.verifiedBadge)
                            },
                            onMessage = {
                                onMessageFriend(friend.userId, friend.displayName)
                            }
                        )
                    }
                    if (activeFilter == 0 && matchedFriends.size > 4) {
                        item(key = "see_more_friends") {
                            TextButton(onClick = { activeFilter = 1 }, modifier = Modifier.fillMaxWidth()) {
                                Text("عرض جميع الحسابات (${matchedFriends.size})")
                            }
                        }
                    }
                }
            }

            // 2. Videos Section (YouTube-style Results)
            val showVideos = activeFilter == 2 || (activeFilter == 0 && matchedVideos.isNotEmpty())
            if (showVideos) {
                item(key = "videos_section_header") {
                    Text(
                        text = if (trimmedQuery.isEmpty()) "فيديوهات إسلامية مميزة" else "الفيديوهات (${matchedVideos.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = AmiriFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                if (matchedVideos.isEmpty()) {
                    item(key = "videos_empty") {
                        SearchEmptyCard(message = "لا توجد فيديوهات مطابقة لـ \"$trimmedQuery\".")
                    }
                } else {
                    val videosToShow = if (activeFilter == 0) matchedVideos.take(5) else matchedVideos
                    items(videosToShow, key = { "vid_${it.id}" }) { video ->
                        SearchVideoResultCard(
                            video = video,
                            isLiked = video.id in likedVideoIds,
                            isWatchLater = video.id in watchLaterIds,
                            onPlay = {
                                if (trimmedQuery.isNotEmpty()) onSaveRecentSearch(trimmedQuery)
                                onRecordVideoWatched(video)
                                onSelectVideoForComments(video.id)
                                playingVideo = video
                            },
                            onToggleLike = { onToggleVideoLike(video) },
                            onToggleWatchLater = { onToggleWatchLater(video) },
                            onShare = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "${video.title} — ${video.creatorName} (تطبيق نور)")
                                }
                                context.startActivity(Intent.createChooser(intent, "مشاركة الفيديو"))
                            },
                            onReport = { reportTarget = Triple("video", video.id, video.title) }
                        )
                    }
                    if (activeFilter == 0 && matchedVideos.size > 5) {
                        item(key = "see_more_videos") {
                            TextButton(onClick = { activeFilter = 2 }, modifier = Modifier.fillMaxWidth()) {
                                Text("عرض جميع الفيديوهات (${matchedVideos.size})")
                            }
                        }
                    }
                }
            }

            // 3. Posts & Polls Section
            val showPosts = activeFilter == 3 || (activeFilter == 0 && matchedPosts.isNotEmpty())
            if (showPosts) {
                item(key = "posts_section_header") {
                    Text(
                        text = if (trimmedQuery.isEmpty()) "أحدث المنشورات والاستطلاعات" else "المنشورات (${matchedPosts.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = AmiriFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (matchedPosts.isEmpty()) {
                    item(key = "posts_empty") {
                        SearchEmptyCard(message = "لا توجد منشورات مطابقة لـ \"$trimmedQuery\".")
                    }
                } else {
                    val postsToShow = if (activeFilter == 0) matchedPosts.take(5) else matchedPosts
                    items(postsToShow, key = { "pst_${it.id}" }) { post ->
                        SearchPostResultCard(
                            post = post,
                            currentUserId = currentUserId,
                            onToggleLike = { onTogglePostLike(post) },
                            onVotePoll = { idx -> onVotePoll(post, idx) },
                            onShare = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "${post.body.ifBlank { post.pollQuestion }}\n— ${post.authorName} (تطبيق نور)")
                                }
                                context.startActivity(Intent.createChooser(intent, "مشاركة المنشور"))
                            },
                            onReport = { reportTarget = Triple("comment", post.id, post.body.ifBlank { post.pollQuestion }.take(60)) }
                        )
                    }
                }
            }

            // Global empty fallback when searching in "All" tab with zero matches anywhere
            if (activeFilter == 0 && trimmedQuery.isNotEmpty() && matchedFriends.isEmpty() && matchedVideos.isEmpty() && matchedPosts.isEmpty()) {
                item(key = "global_empty") {
                    SearchEmptyCard(
                        message = "لا توجد نتائج مطابقة لـ \"$trimmedQuery\" في الأشخاص أو الفيديوهات أو المنشورات.\nجرّب كلمة أقصر أو ابحث بـ @username."
                    )
                }
            }
        }
    }

    selectedFriendPreview?.let { friend ->
        val friendVideos = remember(visibleVideos, friend.userId) {
            visibleVideos.filter { it.creatorId == friend.userId }
        }
        val friendPosts = remember(visiblePosts, friend.userId) {
            visiblePosts.filter { it.authorId == friend.userId }
        }
        PublicProfilePreviewSheet(
            profile = friend,
            currentUserId = currentUserId,
            isSubscribed = friend.userId in subscribedIds,
            isBlocked = friend.userId in blockedUserIds,
            userVideos = friendVideos,
            userPosts = friendPosts,
            onToggleSubscribe = {
                onToggleSubscribe(friend.userId, friend.displayName, friend.verifiedBadge)
            },
            onMessageUser = { onMessageFriend(friend.userId, friend.displayName) },
            onBlockUser = { onBlockUser(friend.userId, friend.displayName) },
            onPlayVideo = { v ->
                onRecordVideoWatched(v)
                onSelectVideoForComments(v.id)
                playingVideo = v
            },
            onDismiss = { selectedFriendPreview = null }
        )
    }

    playingVideo?.let { video ->
        VideoPlayerDialog(
            video = video,
            comments = activeComments,
            onDismiss = {
                playingVideo = null
                onSelectVideoForComments(null)
            },
            onAddComment = { text, onDone -> onAddComment(video, text, onDone) },
            onReport = { reportTarget = Triple("video", video.id, video.title) }
        )
    }

    reportTarget?.let { (tType, tId, tTitle) ->
        ReportAndAppealDialog(
            targetType = tType,
            targetId = tId,
            targetTitle = tTitle,
            onDismiss = { reportTarget = null },
            onSubmit = { type, id, title, kind, reason, evidence ->
                onSubmitReport(type, id, title, kind, reason, evidence)
                reportTarget = null
            }
        )
    }
}

@Composable
private fun CompactFriendChipCard(
    profile: PublicUserProfile,
    isSelf: Boolean,
    isSubscribed: Boolean,
    onOpen: () -> Unit,
    onToggleSubscribe: () -> Unit
) {
    LiquidGlassCard(
        goldBorder = profile.verifiedBadge,
        modifier = Modifier
            .width(146.dp)
            .clickable { onOpen() }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            PublicProfileAvatar(profile = profile, sizeDp = 48)
            Text(
                text = profile.displayName,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = profile.username.takeIf { it.isNotBlank() }?.let { "@$it" } ?: "عضو نور",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!isSelf) {
                FilterChip(
                    selected = isSubscribed,
                    onClick = onToggleSubscribe,
                    shape = RoundedCornerShape(6.dp),
                    colors = xFilterChipColors(),
                    border = xFilterChipBorder(selected = isSubscribed),
                    label = { Text(if (isSubscribed) "متابَع" else "متابعة", style = MaterialTheme.typography.labelSmall) }
                )
            }
        }
    }
}

@Composable
private fun FriendSearchResultCard(
    profile: PublicUserProfile,
    isSelf: Boolean,
    isSubscribed: Boolean,
    onOpen: () -> Unit,
    onToggleSubscribe: () -> Unit,
    onMessage: () -> Unit
) {
    val isPrivate = profile.profileVisibility == "private" && !isSelf
    val handle = profile.username.takeIf { it.isNotBlank() }?.let { "@$it" } ?: "ID: ${profile.userId.take(10)}"

    LiquidGlassCard(
        goldBorder = profile.verifiedBadge,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen() }
            .testTag("friend_result_${profile.userId}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PublicProfileAvatar(profile = profile, sizeDp = 52)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = profile.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (profile.verifiedBadge) {
                        Icon(Icons.Rounded.Verified, contentDescription = "موثق", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(16.dp))
                    }
                    if (isPrivate) {
                        Icon(Icons.Rounded.Lock, contentDescription = "خاص", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                    }
                }
                Text(handle, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                if (!isPrivate && profile.bio.isNotBlank()) {
                    Text(
                        text = profile.bio,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!isPrivate && profile.cityName.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.secondary)
                        Text(profile.cityName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            if (!isSelf) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (profile.allowDirectMessages) {
                        IconButton(onClick = onMessage, modifier = Modifier.testTag("msg_friend_${profile.userId}")) {
                            Icon(Icons.AutoMirrored.Rounded.Message, contentDescription = "مراسلة", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    IconButton(onClick = onToggleSubscribe, modifier = Modifier.testTag("follow_friend_${profile.userId}")) {
                        Icon(
                            Icons.Rounded.PersonAdd,
                            contentDescription = if (isSubscribed) "إلغاء المتابعة" else "متابعة",
                            tint = if (isSubscribed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchVideoResultCard(
    video: NoorVideo,
    isLiked: Boolean,
    isWatchLater: Boolean,
    onPlay: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleWatchLater: () -> Unit,
    onShare: () -> Unit,
    onReport: () -> Unit
) {
    LiquidGlassCard(
        goldBorder = video.verifiedIslamicContent,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onPlay() }
            .testTag("search_video_${video.id}")
    ) {
        // YouTube-style Thumb Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 7.5f)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.background)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Transparent,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "تشغيل الفيديو",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(10.dp).size(30.dp)
                )
            }
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = MaterialTheme.colorScheme.background,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
            ) {
                Text(
                    text = if (video.formatType == "short") "شورتس • ${video.resolutionHeight}p" else "${video.resolutionHeight}p • ${video.category}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(video.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(
            text = "${video.creatorName} • ${video.viewsCount} مشاهدة • ${video.likesCount} إعجاب",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (video.description.isNotBlank()) {
            Text(video.description, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggleLike) {
                    Icon(if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, contentDescription = "إعجاب", tint = if (isLiked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onToggleWatchLater) {
                    Icon(if (isWatchLater) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, contentDescription = "لاحقاً", tint = if (isWatchLater) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onShare) { Icon(Icons.Rounded.Share, contentDescription = "مشاركة") }
                IconButton(onClick = onReport) { Icon(Icons.Rounded.Flag, contentDescription = "إبلاغ") }
            }
        }
    }
}

@Composable
private fun SearchPostResultCard(
    post: SocialPost,
    currentUserId: String,
    onToggleLike: () -> Unit,
    onVotePoll: (Int) -> Unit,
    onShare: () -> Unit,
    onReport: () -> Unit
) {
    val isLiked = currentUserId in post.likedUserIds
    val hasVoted = currentUserId in post.votedUserIds
    LiquidGlassCard(
        goldBorder = post.authorVerified || post.pinned,
        modifier = Modifier.fillMaxWidth().testTag("search_post_${post.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(post.authorName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                if (post.authorVerified) VerifiedIslamicBadge(label = "موثق", isGold = true)
            }
            Text(
                text = when (post.postType) {
                    "poll" -> "استطلاع"
                    "story_note" -> "خاطرة"
                    else -> "منشور"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }
        if (post.pollQuestion.isNotBlank()) {
            Text(post.pollQuestion, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
            if (!hasVoted && post.authorId != currentUserId) {
                post.pollOptions.forEachIndexed { idx, opt ->
                    TextButton(onClick = { onVotePoll(idx) }) { Text("• $opt") }
                }
            }
        }
        if (post.body.isNotBlank()) {
            Text(post.body, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp), maxLines = 4, overflow = TextOverflow.Ellipsis)
        }
        if (post.hashtags.isNotEmpty()) {
            Text(post.hashtags.joinToString(" "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 4.dp))
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggleLike) {
                    Icon(if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, contentDescription = "إعجاب", tint = if (isLiked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("${post.likesCount}", style = MaterialTheme.typography.labelSmall)
            }
            Row {
                IconButton(onClick = onShare) { Icon(Icons.Rounded.Share, contentDescription = "مشاركة") }
                IconButton(onClick = onReport) { Icon(Icons.Rounded.Flag, contentDescription = "إبلاغ") }
            }
        }
    }
}

@Composable
private fun SearchEmptyCard(message: String) {
    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(32.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
