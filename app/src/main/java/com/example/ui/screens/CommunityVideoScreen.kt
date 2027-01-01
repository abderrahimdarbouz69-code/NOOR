package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Color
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.NourPlatformRules
import com.example.model.CreatorSubscription
import com.example.model.NoorVideo
import com.example.model.SocialPost
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.VideoComment
import com.example.model.WatchLibraryEntry
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.SocialPostsFeedSection
import com.example.ui.components.VerifiedIslamicBadge
import com.example.ui.theme.AmiriFontFamily

@Composable
fun CommunityVideoScreen(
    currentUserId: String,
    profile: UserProfile?,
    videosState: UiState<List<NoorVideo>>,
    activeComments: List<VideoComment>,
    likedVideoIds: Set<String>,
    watchLibrary: List<WatchLibraryEntry>,
    subscriptions: List<CreatorSubscription>,
    onSelectVideoForComments: (String?) -> Unit,
    onAddComment: (NoorVideo, String, () -> Unit) -> Unit,
    onToggleLike: (NoorVideo) -> Unit,
    onRecordWatched: (NoorVideo) -> Unit,
    onToggleWatchLater: (NoorVideo) -> Unit,
    onToggleSubscribe: (String, String, Boolean) -> Unit,
    onPublishVideo: (
        title: String,
        description: String,
        category: String,
        formatType: String,
        orientation: String,
        mimeType: String,
        resolutionHeight: Int,
        fileSizeBytes: Long,
        mediaUrl: String,
        sourceReference: String,
        contentLabel: String,
        noMusicAttested: Boolean,
        licenseAttested: Boolean,
        offlineSupported: Boolean,
        onDone: (Boolean) -> Unit
    ) -> Unit,
    onSubmitReport: (String, String, String, String, String, String) -> Unit,
    postsState: UiState<List<SocialPost>> = UiState.Success(emptyList()),
    blockedUserIds: Set<String> = emptySet(),
    postDraftText: String = "",
    onSavePostDraft: (String) -> Unit = {},
    onCreatePost: (String, String, String, String, List<String>, (Boolean) -> Unit) -> Unit = { _, _, _, _, _, _ -> },
    onTogglePostLike: (SocialPost) -> Unit = {},
    onVotePoll: (SocialPost, Int) -> Unit = { _, _ -> },
    onDeletePost: (String) -> Unit = {},
    onBlockUser: (String, String) -> Unit = { _, _ -> },
    onOpenSearch: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(0) } // 0 = Videos, 1 = Posts & Polls
    var formatFilter by remember { mutableStateOf("all") } // all, long, short
    var selectedCategory by remember { mutableStateOf("الكل") }
    var showUploadDialog by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }
    var playingVideo by remember { mutableStateOf<NoorVideo?>(null) }
    var reportTarget by remember { mutableStateOf<NoorVideo?>(null) }
    var reportPostTarget by remember { mutableStateOf<SocialPost?>(null) }

    val watchLaterIds = remember(watchLibrary) {
        watchLibrary.filter { it.listType == "watch_later" }.map { it.videoId }.toSet()
    }
    val subscribedCreatorIds = remember(subscriptions) {
        subscriptions.map { it.creatorId }.toSet()
    }
    val parentalMode = profile?.parentalModeEnabled == true

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // YouTube-style Quick Search Pill Bar
        item {
            Surface(
                onClick = onOpenSearch,
                shape = RoundedCornerShape(8.dp),
                color = Color.Transparent,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                tonalElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("community_search_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "بحث",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "ابحث عن صديق (@username)، فيديو أو منشور...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }

        // Community Header & No-Music Charter
        item {
            LiquidGlassCard(goldBorder = true, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "مجتمع ومرئيات نور",
                            style = MaterialTheme.typography.headlineMedium,
                            fontFamily = AmiriFontFamily,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = "مرئيات ودروس وتلاوات نافعة خالية من الموسيقى وبمصادر موثقة",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { showRulesDialog = true },
                        modifier = Modifier.testTag("community_rules_button")
                    ) {
                        Icon(
                            Icons.Rounded.Gavel,
                            contentDescription = "قواعد المجتمع",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { showUploadDialog = true },
                        shape = com.example.ui.components.XButtonDefaults.shape,
                        colors = com.example.ui.components.XButtonDefaults.primaryColors(),
                        border = com.example.ui.components.XButtonDefaults.primaryBorder(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_upload_video_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("نشر فيديو إسلامي")
                    }
                    OutlinedButton(
                        onClick = { showRulesDialog = true },
                        shape = com.example.ui.components.XButtonDefaults.shape,
                        colors = com.example.ui.components.XButtonDefaults.secondaryColors(),
                        border = com.example.ui.components.XButtonDefaults.secondaryBorder(),
                        modifier = Modifier.testTag("community_policy_chip")
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("الضوابط")
                    }
                }
            }
        }

        // Top section switcher: Videos vs Posts & Polls
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    shape = RoundedCornerShape(6.dp),
                    colors = com.example.ui.components.xFilterChipColors(),
                    border = com.example.ui.components.xFilterChipBorder(selected = activeTab == 0),
                    label = { Text("المرئيات والشورتس") },
                    modifier = Modifier.weight(1f).testTag("community_tab_videos")
                )
                FilterChip(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    shape = RoundedCornerShape(6.dp),
                    colors = com.example.ui.components.xFilterChipColors(),
                    border = com.example.ui.components.xFilterChipBorder(selected = activeTab == 1),
                    label = { Text("المنشورات والاستطلاعات") },
                    modifier = Modifier.weight(1f).testTag("community_tab_posts")
                )
            }
        }

        if (activeTab == 1) {
            item {
                SocialPostsFeedSection(
                    currentUserId = currentUserId,
                    postsState = postsState,
                    blockedUserIds = blockedUserIds,
                    draftText = postDraftText,
                    onSaveDraft = onSavePostDraft,
                    onCreatePost = onCreatePost,
                    onToggleLike = onTogglePostLike,
                    onVotePoll = onVotePoll,
                    onDeletePost = onDeletePost,
                    onBlockUser = onBlockUser,
                    onReportPost = { reportPostTarget = it }
                )
            }
        } else {

        // Format switcher: All / Long-form / Shorts
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = formatFilter == "all",
                    onClick = { formatFilter = "all" },
                    shape = RoundedCornerShape(6.dp),
                    colors = com.example.ui.components.xFilterChipColors(),
                    border = com.example.ui.components.xFilterChipBorder(selected = formatFilter == "all"),
                    label = { Text("الكل") },
                    modifier = Modifier.testTag("filter_videos_all")
                )
                FilterChip(
                    selected = formatFilter == "long",
                    onClick = { formatFilter = "long" },
                    shape = RoundedCornerShape(6.dp),
                    colors = com.example.ui.components.xFilterChipColors(),
                    border = com.example.ui.components.xFilterChipBorder(selected = formatFilter == "long"),
                    label = { Text("فيديوهات طويلة") },
                    modifier = Modifier.testTag("filter_videos_long")
                )
                FilterChip(
                    selected = formatFilter == "short",
                    onClick = { formatFilter = "short" },
                    shape = RoundedCornerShape(6.dp),
                    colors = com.example.ui.components.xFilterChipColors(),
                    border = com.example.ui.components.xFilterChipBorder(selected = formatFilter == "short"),
                    label = { Text("شورتس إسلامية") },
                    modifier = Modifier.testTag("filter_videos_short")
                )
            }
        }

        // Categories
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                NourPlatformRules.videoCategories.forEach { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        shape = RoundedCornerShape(6.dp),
                        colors = com.example.ui.components.xFilterChipColors(),
                        border = com.example.ui.components.xFilterChipBorder(selected = selectedCategory == category),
                        label = { Text(category) }
                    )
                }
            }
        }

        when (videosState) {
            UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Error -> {
                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "تعذّر تحميل المرئيات حالياً: ${videosState.message}",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            is UiState.Success -> {
                val visibleVideos = videosState.data.filter { video ->
                    val statusOk = video.moderationStatus == "approved" || video.creatorId == currentUserId
                    val parentalOk = !parentalMode || video.moderationStatus == "approved"
                    val formatOk = when (formatFilter) {
                        "long" -> video.formatType == "long"
                        "short" -> video.formatType == "short"
                        else -> true
                    }
                    val catOk = selectedCategory == "الكل" ||
                        (selectedCategory == "شورتس نور" && video.formatType == "short") ||
                        video.category == selectedCategory
                    statusOk && parentalOk && formatOk && catOk
                }

                if (visibleVideos.isEmpty()) {
                    item {
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.VideoLibrary,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(44.dp)
                                )
                                Text(
                                    text = "لا توجد مرئيات منشورة في هذا التصنيف بعد",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "كن أول من يشارك مقطعاً قرآنياً أو درساً نافعاً موثقاً بالصيغ المدعومة (MP4 / WebM).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = { showUploadDialog = true },
                                    shape = com.example.ui.components.XButtonDefaults.shape,
                                    colors = com.example.ui.components.XButtonDefaults.primaryColors(),
                                    border = com.example.ui.components.XButtonDefaults.primaryBorder()
                                ) {
                                    Text("إضافة أول فيديو")
                                }
                            }
                        }
                    }
                } else {
                    items(visibleVideos, key = { it.id }) { video ->
                        val isLiked = video.id in likedVideoIds
                        val isWatchLater = video.id in watchLaterIds
                        val isSubscribed = video.creatorId in subscribedCreatorIds

                        VideoFeedCard(
                            video = video,
                            isOwnVideo = video.creatorId == currentUserId,
                            isLiked = isLiked,
                            isWatchLater = isWatchLater,
                            isSubscribed = isSubscribed,
                            onPlay = {
                                playingVideo = video
                                onSelectVideoForComments(video.id)
                                onRecordWatched(video)
                            },
                            onToggleLike = { onToggleLike(video) },
                            onToggleWatchLater = { onToggleWatchLater(video) },
                            onToggleSubscribe = {
                                onToggleSubscribe(video.creatorId, video.creatorName, video.verifiedIslamicContent)
                            },
                            onShare = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "${video.title}\nبواسطة: ${video.creatorName}\nالمصدر: ${video.sourceReference}\nعبر تطبيق نور"
                                    )
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "مشاركة فيديو"))
                            },
                            onReport = { reportTarget = video }
                        )
                    }
                }
            }
        }
        }
    }

    playingVideo?.let { current ->
        val freshVideo = (videosState as? UiState.Success)?.data
            ?.firstOrNull { it.id == current.id } ?: current
        VideoPlayerDialog(
            video = freshVideo,
            comments = activeComments,
            onDismiss = {
                playingVideo = null
                onSelectVideoForComments(null)
            },
            onAddComment = { text, clear -> onAddComment(freshVideo, text, clear) },
            onReport = { reportTarget = freshVideo }
        )
    }

    if (showUploadDialog) {
        VideoUploadDialog(
            onDismiss = { showUploadDialog = false },
            onSubmit = { title, desc, cat, fmt, orient, mime, resH, sizeB, url, ref, label, noMusic, lic, offline ->
                onPublishVideo(
                    title, desc, cat, fmt, orient, mime, resH, sizeB, url, ref, label, noMusic, lic, offline
                ) { ok ->
                    if (ok) showUploadDialog = false
                }
            }
        )
    }

    reportTarget?.let { target ->
        ReportAndAppealDialog(
            targetType = "video",
            targetId = target.id,
            targetTitle = target.title,
            onDismiss = { reportTarget = null },
            onSubmit = { tType, tId, tTitle, kind, reason, evidence ->
                onSubmitReport(tType, tId, tTitle, kind, reason, evidence)
                reportTarget = null
            }
        )
    }

    reportPostTarget?.let { post ->
        ReportAndAppealDialog(
            targetType = "comment",
            targetId = post.id,
            targetTitle = post.pollQuestion.ifBlank { post.body.take(40) },
            onDismiss = { reportPostTarget = null },
            onSubmit = { tType, tId, tTitle, kind, reason, evidence ->
                onSubmitReport(tType, tId, tTitle, kind, reason, evidence)
                reportPostTarget = null
            }
        )
    }

    if (showRulesDialog) {
        CommunityRulesDialog(onDismiss = { showRulesDialog = false })
    }
}

@Composable
private fun VideoFeedCard(
    video: NoorVideo,
    isOwnVideo: Boolean,
    isLiked: Boolean,
    isWatchLater: Boolean,
    isSubscribed: Boolean,
    onPlay: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleWatchLater: () -> Unit,
    onToggleSubscribe: () -> Unit,
    onShare: () -> Unit,
    onReport: () -> Unit
) {
    val isShort = video.formatType == "short" || video.orientation == "portrait"

    LiquidGlassCard(
        goldBorder = video.verifiedIslamicContent,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("video_card_${video.id}"),
        onClick = onPlay
    ) {
        // Preview Canvas Frame
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(if (isShort) 4f / 3f else 16f / 9f)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.background)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = CircleShape,
                color = Color.Transparent,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = "تشغيل الفيديو",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            // Top badges
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = if (isShort) "شورتس • ${video.resolutionHeight}p" else "${video.resolutionHeight}p • ${video.mimeType.substringAfter('/').uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                if (video.offlineSupported) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.background,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Rounded.CloudDone, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.primary)
                            Text("متاح محلياً", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Creator + Verified badge + Content label
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${video.creatorName} • ${video.category} • ${video.viewsCount} مشاهدة",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!isOwnVideo) {
                FilterChip(
                    selected = isSubscribed,
                    onClick = onToggleSubscribe,
                    shape = RoundedCornerShape(6.dp),
                    colors = com.example.ui.components.xFilterChipColors(),
                    border = com.example.ui.components.xFilterChipBorder(selected = isSubscribed),
                    leadingIcon = {
                        Icon(Icons.Rounded.Subscriptions, contentDescription = null, modifier = Modifier.size(14.dp))
                    },
                    label = { Text(if (isSubscribed) "مشترك" else "اشتراك") }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (video.verifiedIslamicContent) {
                VerifiedIslamicBadge(label = "موثق إسلامياً", isGold = true)
            }
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = Color.Transparent,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Text(
                    text = if (video.contentLabel == "verified_source") "معلومة بمصدر موثق" else "رأي / تأمل شخصي",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        if (video.moderationStatus != "approved") {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "حالة المراجعة: ${if (video.moderationStatus == "pending_review") "قيد المراجعة البشرية" else "مُزال"} — ${video.moderationReason}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary
            )
        }

        if (video.sourceReference.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "المرجع: ${video.sourceReference}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggleLike, modifier = Modifier.testTag("like_${video.id}")) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "إعجاب",
                        tint = if (isLiked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text("${video.likesCount}", style = MaterialTheme.typography.labelMedium)

                IconButton(onClick = onPlay) {
                    Icon(
                        Icons.Rounded.ChatBubbleOutline,
                        contentDescription = "التعليقات",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text("${video.commentsCount}", style = MaterialTheme.typography.labelMedium)
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggleWatchLater, modifier = Modifier.testTag("watch_later_${video.id}")) {
                    Icon(
                        imageVector = if (isWatchLater) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        contentDescription = "المشاهدة لاحقاً",
                        tint = if (isWatchLater) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Rounded.Share, contentDescription = "مشاركة", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onReport) {
                    Icon(Icons.Rounded.Flag, contentDescription = "إبلاغ", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
