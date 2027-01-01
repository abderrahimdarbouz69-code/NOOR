package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.HistoryEdu
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import com.example.data.local.AppLanguage
import com.example.data.local.LocalNourSettings
import com.example.domain.NourPlatformRules
import com.example.model.BookmarkType
import com.example.model.ModerationReport
import com.example.model.NoorVideo
import com.example.model.SocialPost
import com.example.model.SupportTicket
import com.example.model.UserBookmark
import com.example.model.UserProfile
import com.example.model.WatchLibraryEntry
import com.example.ui.components.EditProfileDialog
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.ProfileQrDialog
import com.example.ui.components.SettingsPrivacySection
import com.example.ui.components.SocialProfileHeaderCard
import com.example.ui.components.VerifiedIslamicBadge
import com.example.ui.components.XButtonDefaults
import com.example.ui.components.xFilterChipBorder
import com.example.ui.components.xFilterChipColors
import com.example.ui.theme.AmiriFontFamily
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AccountScreen(
    currentUserId: String,
    profile: UserProfile?,
    isAdmin: Boolean,
    sessionMinutes: Long,
    allVideos: List<NoorVideo>,
    watchLibrary: List<WatchLibraryEntry>,
    myReports: List<ModerationReport>,
    adminReports: List<ModerationReport>,
    onClaimMilestone: (NourPlatformRules.RewardMilestone) -> Unit,
    onUpdateAppearanceAndWellbeing: (cosmeticTheme: String?, parental: Boolean?, dailyLimit: Long?, darkMode: Boolean?) -> Unit,
    onDeleteVideo: (String) -> Unit,
    onRemoveWatchEntry: (String) -> Unit,
    onSubmitReport: (String, String, String, String, String, String) -> Unit,
    onAdminResolveReport: (String, String, String) -> Unit,
    onAdminModerateVideo: (String, String, String, Boolean) -> Unit,
    onNavigateToHadith: () -> Unit,
    onNavigateToAdhkar: () -> Unit,
    onNavigateToLearn: () -> Unit,
    onNavigateToReminders: () -> Unit,
    onNavigateToCommunity: () -> Unit,
    posts: List<SocialPost> = emptyList(),
    bookmarks: List<UserBookmark> = emptyList(),
    subscriptionsCount: Long = 0L,
    onDeletePost: (String) -> Unit = {},
    onRemoveBookmarkById: (String) -> Unit = {},
    onOpenQuranSurah: (Int) -> Unit = {},
    onUpdateSocialProfileDetails: (
        displayName: String,
        username: String,
        bio: String,
        websiteUrl: String,
        visibility: String,
        onDone: (Boolean) -> Unit
    ) -> Unit = { _, _, _, _, _, cb -> cb(false) },
    onUpdateProfileMediaPaths: (avatarPath: String?, coverPath: String?) -> Unit = { _, _ -> },
    localSettings: LocalNourSettings = LocalNourSettings(),
    downloadedAudioBytes: Long = 0L,
    myTickets: List<SupportTicket> = emptyList(),
    onChangeLanguage: (AppLanguage) -> Unit = {},
    onChangeFontScale: (Float) -> Unit = {},
    onChangeDataAndPrivacy: (Boolean?, Boolean?, Boolean?, String?) -> Unit = { _, _, _, _ -> },
    onClearAudioAndCache: () -> Long = { 0L },
    onExportDataJson: () -> String = { "{}" },
    onConfirmDeleteAccount: () -> Unit = {},
    onOpenPolicyViewer: () -> Unit = {},
    onSubmitSupportTicket: (String, String, String, (Boolean) -> Unit) -> Unit = { _, _, _, _ -> },
    onOpenOwnerPanel: () -> Unit = {},
    offlinePackStatus: com.example.viewmodel.NourViewModel.OfflinePackStatus = com.example.viewmodel.NourViewModel.OfflinePackStatus(),
    onDownloadOfflinePack: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var showAppealDialog by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showQrDialog by remember { mutableStateOf(false) }
    var selectedProfileTab by remember { mutableIntStateOf(0) } // 0=Posts, 1=Videos, 2=Stories, 3=Saved
    var settingsExpanded by remember { mutableStateOf(false) }

    val points = profile?.rewardPoints ?: 0L
    val streak = profile?.streakDays ?: 1L
    val verified = profile?.verifiedBadge == true
    val claimed = profile?.claimedMilestones.orEmpty()
    val currentCosmetic = localSettings.cosmeticTheme.ifBlank { profile?.cosmeticTheme ?: "emerald_sanctuary" }
    val effectiveVisibility = profile?.profileVisibility?.ifBlank { localSettings.profileVisibility } ?: localSettings.profileVisibility
    val usernameHandle = profile?.username?.takeIf { it.isNotBlank() }?.let { "@$it" }
        ?: "@noor_${currentUserId.take(6).lowercase()}"

    val myVideos = remember(allVideos, currentUserId) { allVideos.filter { it.creatorId == currentUserId } }
    val myPosts = remember(posts, currentUserId) { posts.filter { it.authorId == currentUserId && it.postType != "story_note" } }
    val myStories = remember(posts, currentUserId) { posts.filter { it.authorId == currentUserId && it.postType == "story_note" } }
    val totalPostsCount = myPosts.size + myVideos.size + myStories.size
    val followersCount = profile?.followersCount ?: 0L
    val followingCount = if (subscriptionsCount > 0L) subscriptionsCount else (profile?.followingCount ?: 0L)
    val watchLaterEntries = remember(watchLibrary) { watchLibrary.filter { it.listType == "watch_later" } }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Modern Social Profile Header (Cover, Avatar, @username, Bio, Website, Stats, QR, Edit, Share)
        item {
            SocialProfileHeaderCard(
                currentUserId = currentUserId,
                profile = profile,
                postsCount = totalPostsCount,
                followersCount = followersCount,
                followingCount = followingCount,
                isVerified = verified,
                isPrivateAccount = effectiveVisibility == "private",
                onEditProfile = { showEditProfileDialog = true },
                onOpenSettings = {
                    settingsExpanded = true
                    scope.launch { listState.animateScrollToItem(index = 4) }
                },
                onOpenQrCode = { showQrDialog = true },
                onUpdateAvatarPath = { path -> onUpdateProfileMediaPaths(path, null) },
                onUpdateCoverPath = { path -> onUpdateProfileMediaPaths(null, path) }
            )
        }

        if (isAdmin) {
            item {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenOwnerPanel() }
                        .testTag("account_open_owner_panel_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = "لوحة تحكم المالك",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(32.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "لوحة تحكم المالك الكاملة",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "إدارة الحسابات والحظر، مراقبة وحذف المنشورات، التوثيق، الإعلانات، والبلاغات.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = onOpenOwnerPanel,
                            shape = XButtonDefaults.shape,
                            colors = XButtonDefaults.primaryColors(),
                            border = XButtonDefaults.primaryBorder(),
                            modifier = Modifier.testTag("account_open_owner_panel_btn")
                        ) {
                            Text("فتح")
                        }
                    }
                }
            }
        }

        // 2. Social Profile Content Tabs (Posts, Videos, Stories, Owner-only Saved & Collections)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedProfileTab == 0,
                    onClick = { selectedProfileTab = 0 },
                    label = { Text("المنشورات (${myPosts.size})") },
                    shape = RoundedCornerShape(6.dp),
                    colors = xFilterChipColors(),
                    border = xFilterChipBorder(selected = selectedProfileTab == 0),
                    modifier = Modifier.testTag("profile_tab_posts")
                )
                FilterChip(
                    selected = selectedProfileTab == 1,
                    onClick = { selectedProfileTab = 1 },
                    label = { Text("المرئيات (${myVideos.size})") },
                    shape = RoundedCornerShape(6.dp),
                    colors = xFilterChipColors(),
                    border = xFilterChipBorder(selected = selectedProfileTab == 1),
                    modifier = Modifier.testTag("profile_tab_videos")
                )
                FilterChip(
                    selected = selectedProfileTab == 2,
                    onClick = { selectedProfileTab = 2 },
                    label = { Text("القصص (${myStories.size})") },
                    shape = RoundedCornerShape(6.dp),
                    colors = xFilterChipColors(),
                    border = xFilterChipBorder(selected = selectedProfileTab == 2),
                    modifier = Modifier.testTag("profile_tab_stories")
                )
                FilterChip(
                    selected = selectedProfileTab == 3,
                    onClick = { selectedProfileTab = 3 },
                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    label = { Text("المحفوظات (${bookmarks.size + watchLaterEntries.size})") },
                    shape = RoundedCornerShape(6.dp),
                    colors = xFilterChipColors(),
                    border = xFilterChipBorder(selected = selectedProfileTab == 3),
                    modifier = Modifier.testTag("profile_tab_saved")
                )
            }
        }

        // 3. Active Tab Content
        when (selectedProfileTab) {
            0 -> {
                if (myPosts.isEmpty()) {
                    item {
                        ProfileEmptyStateCard(
                            icon = Icons.Rounded.HistoryEdu,
                            title = "لا توجد منشورات بعد",
                            subtitle = "شارك فائدة أو استطلاعاً إسلامياً مع المجتمع ليظهر هنا في ملفك الشخصي.",
                            actionLabel = "إضافة منشور جديد",
                            onAction = onNavigateToCommunity
                        )
                    }
                } else {
                    items(myPosts, key = { "p_${it.id}" }) { post ->
                        ProfilePostPreviewCard(post = post, onDelete = { onDeletePost(post.id) })
                    }
                }
            }
            1 -> {
                if (myVideos.isEmpty()) {
                    item {
                        ProfileEmptyStateCard(
                            icon = Icons.Rounded.PlayCircle,
                            title = "لا توجد مرئيات منشورة",
                            subtitle = "ارفع مقاطع تعليمية أو قصيرة نافعة خالية من الموسيقى لتظهر في قناتك.",
                            actionLabel = "الانتقال إلى المنصة المرئية",
                            onAction = onNavigateToCommunity
                        )
                    }
                } else {
                    items(myVideos, key = { "v_${it.id}" }) { video ->
                        ProfileVideoPreviewCard(video = video, onDelete = { onDeleteVideo(video.id) })
                    }
                }
            }
            2 -> {
                if (myStories.isEmpty()) {
                    item {
                        ProfileEmptyStateCard(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "لا توجد قصص أو خواطر سريعة",
                            subtitle = "شارك خاطرة إيمانية قصيرة أو تذكرة يومية من صفحة المجتمع.",
                            actionLabel = "مشاركة خاطرة",
                            onAction = onNavigateToCommunity
                        )
                    }
                } else {
                    items(myStories, key = { "s_${it.id}" }) { story ->
                        ProfilePostPreviewCard(post = story, isStory = true, onDelete = { onDeletePost(story.id) })
                    }
                }
            }
            3 -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = androidx.compose.ui.graphics.Color.Transparent,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Text(
                                text = "المحفوظات والمجموعات خاصة بك وحدك ولا تظهر لأي مستخدم آخر.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                if (bookmarks.isEmpty() && watchLaterEntries.isEmpty()) {
                    item {
                        ProfileEmptyStateCard(
                            icon = Icons.Rounded.Bookmark,
                            title = "مجموعتك المحفوظة فارغة",
                            subtitle = "احفظ الآيات من المصحف أو الأحاديث أو المقاطع لتعود إليها بسرعة من هنا.",
                            actionLabel = "تصفح المكتبة",
                            onAction = onNavigateToHadith
                        )
                    }
                } else {
                    items(bookmarks, key = { "bm_${it.id}" }) { bm ->
                        LiquidGlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (bm.itemType == BookmarkType.QURAN.firestoreKey) {
                                        val surahNum = bm.refId.substringBefore(':').toIntOrNull()
                                        if (surahNum != null) onOpenQuranSurah(surahNum)
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "${BookmarkType.fromKey(bm.itemType).arabicLabel} • ${bm.title}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = bm.excerpt,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontFamily = if (bm.itemType == BookmarkType.QURAN.firestoreKey) AmiriFontFamily else null,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = bm.scholarSource,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onRemoveBookmarkById(bm.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "إزالة من المحفوظات", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                    items(watchLaterEntries, key = { "wl_${it.id}" }) { entry ->
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("المشاهدة لاحقاً • ${entry.videoTitle}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                    Text("${entry.creatorName} • ${entry.sourceReference}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onRemoveWatchEntry(entry.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "إزالة", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Islamic Library Quick Access
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "المكتبة والأدوات الإسلامية",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccountShortcutButton("الأحاديث", Icons.Rounded.MenuBook, onNavigateToHadith, Modifier.weight(1f).testTag("acc_hadith_btn"))
                    AccountShortcutButton("الأذكار", Icons.Rounded.AutoAwesome, onNavigateToAdhkar, Modifier.weight(1f).testTag("acc_adhkar_btn"))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccountShortcutButton("التجويد والدروس", Icons.Rounded.School, onNavigateToLearn, Modifier.weight(1f).testTag("acc_learn_btn"))
                    AccountShortcutButton("التنبيهات والموقع", Icons.Rounded.NotificationsActive, onNavigateToReminders, Modifier.weight(1f).testTag("acc_reminders_btn"))
                }
            }
        }

        // 5. Collapsible Rewards, Creator Tools, Wellbeing, Moderation & Privacy Settings Hub
        item {
            LiquidGlassCard(
                goldBorder = settingsExpanded,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { settingsExpanded = !settingsExpanded }
                    .testTag("toggle_account_settings_hub")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Settings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column {
                            Text(
                                text = "الإعدادات والخصوصية والأمان",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "سلسلة $streak يوم • اللغة • الأمان • استوديو المنشئ",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Icon(
                        imageVector = if (settingsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (settingsExpanded) "طي الإعدادات" else "عرض الإعدادات"
                    )
                }
            }
        }

        item {
            AnimatedVisibility(visible = settingsExpanded) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Dignified Spiritual Consistency Milestones (no fake verification-for-points!)
                    LiquidGlassCard(goldBorder = true, modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Text(
                                text = "مواظبتك على الخير والطاعة",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "سلسلة مداومتك الحالية: $streak يوم متواصل — أحب الأعمال إلى الله أدومها وإن قلّ.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { (streak.toFloat() / 30f).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                            color = MaterialTheme.colorScheme.secondary,
                            trackColor = MaterialTheme.colorScheme.outline
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        NourPlatformRules.streakMilestones.forEach { milestone ->
                            val isClaimed = milestone.id in claimed
                            val eligible = streak >= milestone.requiredDays
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(milestone.arabicTitle, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${milestone.rewardNote} • ${streak.coerceAtMost(milestone.requiredDays)}/${milestone.requiredDays} يوم",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (isClaimed) {
                                    VerifiedIslamicBadge(label = "تم التوثيق", showLabel = false)
                                } else {
                                    Button(
                                        onClick = { onClaimMilestone(milestone) },
                                        enabled = eligible,
                                        shape = XButtonDefaults.shape,
                                        colors = XButtonDefaults.primaryColors(),
                                        border = XButtonDefaults.primaryBorder(eligible),
                                        modifier = Modifier.testTag("claim_${milestone.id}")
                                    ) {
                                        Text("تسجيل")
                                    }
                                }
                            }
                        }
                    }

                    CreatorStudioAnalyticsSection(myVideos = myVideos, onDeleteVideo = onDeleteVideo, onOpenCommunityUpload = onNavigateToCommunity)
                    WatchLibrarySection(watchLibrary = watchLibrary, onRemoveEntry = onRemoveWatchEntry)
                    com.example.ui.components.ThemeCustomizerCard(
                        currentCosmeticTheme = currentCosmetic,
                        darkModeEnabled = localSettings.darkModeEnabled,
                        onSelectCosmeticTheme = { themeId -> onUpdateAppearanceAndWellbeing(themeId, null, null, null) },
                        onToggleDarkMode = { enabled -> onUpdateAppearanceAndWellbeing(null, null, null, enabled) }
                    )
                    val uiLang = com.example.domain.LocalAppLanguage.current
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = com.example.domain.NourStrings.offlineLibraryTitle(uiLang),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            val sizeMb = String.format(java.util.Locale.US, "%.1f", offlinePackStatus.cacheSizeBytes / (1024f * 1024f))
                            Text(
                                text = com.example.domain.NourStrings.offlineLibrarySummary(uiLang, sizeMb),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (offlinePackStatus.isDownloading) {
                                val progress = if (offlinePackStatus.progressTotal > 0) {
                                    offlinePackStatus.progressDone.toFloat() / offlinePackStatus.progressTotal.toFloat()
                                } else 0f
                                androidx.compose.material3.LinearProgressIndicator(
                                    progress = { progress.coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth(),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.outline
                                )
                                Text(
                                    text = "${offlinePackStatus.currentLabel} (${offlinePackStatus.progressDone}/${offlinePackStatus.progressTotal})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                OutlinedButton(
                                    onClick = onDownloadOfflinePack,
                                    shape = XButtonDefaults.shape,
                                    colors = XButtonDefaults.primaryColors(),
                                    border = XButtonDefaults.primaryBorder(true),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("download_offline_library_button")
                                ) {
                                    Text(com.example.domain.NourStrings.offlineDownloadTafsirButton(uiLang))
                                }
                            }
                        }
                    }
                    WellbeingAndSafetySection(
                        profile = profile,
                        sessionMinutes = sessionMinutes,
                        onUpdateSettings = { parental, limit, dark -> onUpdateAppearanceAndWellbeing(null, parental, limit, dark) }
                    )
                    ModerationAndAppealsSection(
                        isAdmin = isAdmin,
                        myReports = myReports,
                        adminReports = adminReports,
                        allVideos = allVideos,
                        onOpenAppealDialog = { showAppealDialog = true },
                        onAdminResolveReport = onAdminResolveReport,
                        onAdminModerateVideo = onAdminModerateVideo
                    )
                    SettingsPrivacySection(
                        localSettings = localSettings,
                        downloadedAudioBytes = downloadedAudioBytes,
                        myTickets = myTickets,
                        onChangeLanguage = onChangeLanguage,
                        onChangeFontScale = onChangeFontScale,
                        onChangeDataAndPrivacy = onChangeDataAndPrivacy,
                        onClearAudioAndCache = onClearAudioAndCache,
                        onExportDataJson = onExportDataJson,
                        onConfirmDeleteAccount = onConfirmDeleteAccount,
                        onOpenPolicyViewer = onOpenPolicyViewer,
                        onSubmitSupportTicket = onSubmitSupportTicket
                    )
                }
            }
        }

        // 6. Security Notice & Safe Google Sign-Out
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            withContext(NonCancellable) {
                                try {
                                    CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
                                } catch (_: Exception) {}
                                Firebase.auth.signOut()
                            }
                        }
                    },
                    shape = XButtonDefaults.shape,
                    colors = XButtonDefaults.secondaryColors(),
                    border = XButtonDefaults.secondaryBorder(),
                    modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "تسجيل الخروج", modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("تسجيل الخروج الآمن")
                }
            }
        }
    }

    if (showEditProfileDialog) {
        EditProfileDialog(
            profile = profile,
            currentVisibility = effectiveVisibility,
            onDismiss = { showEditProfileDialog = false },
            onSave = onUpdateSocialProfileDetails
        )
    }

    if (showQrDialog) {
        ProfileQrDialog(
            displayName = profile?.displayName?.ifBlank { "مسلم" } ?: "مسلم",
            usernameHandle = usernameHandle,
            onDismiss = { showQrDialog = false }
        )
    }

    if (showAppealDialog) {
        ReportAndAppealDialog(
            targetType = "appeal",
            targetId = currentUserId,
            targetTitle = "استئناف قرار إشراف / محتوى",
            onDismiss = { showAppealDialog = false },
            onSubmit = { tType, tId, tTitle, kind, reason, evidence ->
                onSubmitReport(tType, tId, tTitle, kind, reason, evidence)
                showAppealDialog = false
            }
        )
    }
}

@Composable
private fun ProfileEmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(34.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            OutlinedButton(
                onClick = onAction,
                shape = XButtonDefaults.shape,
                colors = XButtonDefaults.secondaryColors(),
                border = XButtonDefaults.secondaryBorder()
            ) { Text(actionLabel) }
        }
    }
}

@Composable
private fun ProfilePostPreviewCard(
    post: SocialPost,
    isStory: Boolean = false,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    LiquidGlassCard(goldBorder = isStory, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when (post.postType) {
                    "poll" -> "استطلاع مجتمعي"
                    "story_note" -> "خاطرة سريعة"
                    else -> "منشور"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Bold
            )
            Row {
                IconButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, post.body.ifBlank { post.pollQuestion })
                        }
                        context.startActivity(Intent.createChooser(intent, "مشاركة المنشور"))
                    }
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "مشاركة", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                }
            }
        }
        if (post.pollQuestion.isNotBlank()) {
            Text(post.pollQuestion, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
        if (post.body.isNotBlank()) {
            Text(post.body, style = MaterialTheme.typography.bodyMedium)
        }
        if (post.sourceReference.isNotBlank()) {
            Text("المرجع: ${post.sourceReference}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Rounded.Favorite, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(15.dp))
                Text("${post.likesCount} إعجاب", style = MaterialTheme.typography.labelSmall)
            }
            if (post.hashtags.isNotEmpty()) {
                Text(post.hashtags.joinToString(" "), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun ProfileVideoPreviewCard(
    video: NoorVideo,
    onDelete: () -> Unit
) {
    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(video.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = "${video.category} • ${if (video.formatType == "short") "فيديو قصير" else "فيديو طويل"} • ${video.resolutionHeight}p",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${video.viewsCount}", style = MaterialTheme.typography.labelSmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.secondary)
                        Text("${video.likesCount}", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = "حذف الفيديو", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun AccountShortcutButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        shape = XButtonDefaults.shape,
        colors = XButtonDefaults.secondaryColors(),
        border = XButtonDefaults.secondaryBorder(),
        modifier = modifier
    ) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.size(6.dp))
        Text(label, maxLines = 1)
    }
}
