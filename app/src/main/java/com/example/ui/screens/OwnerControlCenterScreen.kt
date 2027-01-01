package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.NourPlatformRules
import com.example.model.ModerationReport
import com.example.model.NoorVideo
import com.example.model.QuranReadingRoom
import com.example.model.SocialPost
import com.example.model.SupportTicket
import com.example.model.UserProfile
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.XButtonDefaults
import com.example.ui.components.xFilterChipBorder
import com.example.ui.components.xFilterChipColors
import com.example.ui.components.xTextFieldColors
import com.example.ui.theme.AmiriFontFamily

@Composable
fun OwnerControlCenterScreen(
    currentUserId: String,
    isAdmin: Boolean,
    allUsers: List<UserProfile>,
    allPosts: List<SocialPost>,
    allVideos: List<NoorVideo>,
    allRooms: List<QuranReadingRoom>,
    adminReports: List<ModerationReport>,
    adminTickets: List<SupportTicket>,
    onBack: () -> Unit,
    onSetUserBan: (userId: String, banned: Boolean, reason: String) -> Unit,
    onSetUserVerified: (userId: String, verified: Boolean) -> Unit,
    onDeleteUserAccountData: (userId: String, username: String) -> Unit,
    onModeratePost: (postId: String, status: String, pinned: Boolean) -> Unit,
    onDeletePost: (postId: String) -> Unit,
    onModerateVideo: (videoId: String, status: String, reason: String, verified: Boolean) -> Unit,
    onDeleteVideo: (videoId: String) -> Unit,
    onResolveReport: (reportId: String, status: String, note: String) -> Unit,
    onResolveTicket: (ticketId: String, status: String, note: String) -> Unit,
    onCompleteRoom: (roomId: String) -> Unit,
    onDeleteRoom: (roomId: String) -> Unit,
    onPublishAnnouncement: (body: String, sourceRef: String, onDone: () -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    if (!isAdmin) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(48.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "هذه الصفحة مخصصة لمالك منصة نور فقط",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "يتم التحقق من صلاحية المالك تلقائياً عبر حساب Google الموثّق في الخادم.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onBack,
                shape = XButtonDefaults.shape,
                colors = XButtonDefaults.primaryColors(),
                border = XButtonDefaults.primaryBorder(),
                modifier = Modifier.testTag("owner_access_denied_back_btn")
            ) {
                Text("العودة")
            }
        }
        return
    }

    // 0 = نظرة عامة, 1 = الحسابات, 2 = المنشورات والمرئيات, 3 = البلاغات والتذاكر, 4 = الحلقات
    var selectedTab by remember { mutableIntStateOf(0) }
    var userSearchQuery by remember { mutableStateOf("") }
    var contentFilter by remember { mutableStateOf("all") } // all, pending, pinned, removed
    var announcementBody by remember { mutableStateOf("") }
    var announcementSource by remember { mutableStateOf("إعلان رسمي من مالك منصة نور") }

    val bannedCount = remember(allUsers) { allUsers.count { it.accountStatus == "banned" } }
    val pendingPostsCount = remember(allPosts) { allPosts.count { it.moderationStatus == "pending_review" } }
    val pendingVideosCount = remember(allVideos) { allVideos.count { it.moderationStatus == "pending_review" } }
    val openReportsCount = remember(adminReports) { adminReports.count { it.status == "pending" || it.status == "reviewing" } }
    val openTicketsCount = remember(adminTickets) { adminTickets.count { it.status == "open" || it.status == "in_progress" } }
    val activeRoomsCount = remember(allRooms) { allRooms.count { it.roomStatus == "active" } }

    val filteredUsers = remember(allUsers, userSearchQuery) {
        val q = userSearchQuery.trim().lowercase()
        if (q.isBlank()) allUsers
        else allUsers.filter {
            it.displayName.lowercase().contains(q) ||
                it.username.lowercase().contains(q) ||
                it.userId.lowercase().contains(q) ||
                it.cityName.lowercase().contains(q)
        }
    }

    val filteredPosts = remember(allPosts, contentFilter) {
        when (contentFilter) {
            "pending" -> allPosts.filter { it.moderationStatus == "pending_review" }
            "pinned" -> allPosts.filter { it.pinned }
            "removed" -> allPosts.filter { it.moderationStatus == "removed" }
            else -> allPosts
        }
    }

    val filteredVideos = remember(allVideos, contentFilter) {
        when (contentFilter) {
            "pending" -> allVideos.filter { it.moderationStatus == "pending_review" }
            "removed" -> allVideos.filter { it.moderationStatus == "removed" }
            "pinned" -> emptyList()
            else -> allVideos
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Owner Header Bar
        Surface(
            color = MaterialTheme.colorScheme.background,
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("owner_panel_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "العودة",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.AdminPanelSettings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.size(26.dp)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = "لوحة تحكم المالك — نور",
                        fontFamily = AmiriFontFamily,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "تحكم كامل وموثّق • ${NourPlatformRules.OWNER_EMAIL}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
        HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)

        // Section Tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                shape = RoundedCornerShape(6.dp),
                colors = xFilterChipColors(),
                border = xFilterChipBorder(selected = selectedTab == 0),
                label = { Text("نظرة عامة") },
                modifier = Modifier.testTag("owner_tab_overview")
            )
            FilterChip(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                shape = RoundedCornerShape(6.dp),
                colors = xFilterChipColors(),
                border = xFilterChipBorder(selected = selectedTab == 1),
                label = { Text("الحسابات (${allUsers.size})") },
                modifier = Modifier.testTag("owner_tab_users")
            )
            FilterChip(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                shape = RoundedCornerShape(6.dp),
                colors = xFilterChipColors(),
                border = xFilterChipBorder(selected = selectedTab == 2),
                label = { Text("المحتوى (${allPosts.size + allVideos.size})") },
                modifier = Modifier.testTag("owner_tab_content")
            )
            FilterChip(
                selected = selectedTab == 3,
                onClick = { selectedTab = 3 },
                shape = RoundedCornerShape(6.dp),
                colors = xFilterChipColors(),
                border = xFilterChipBorder(selected = selectedTab == 3),
                label = { Text("البلاغات والتذاكر (${openReportsCount + openTicketsCount})") },
                modifier = Modifier.testTag("owner_tab_reports")
            )
            FilterChip(
                selected = selectedTab == 4,
                onClick = { selectedTab = 4 },
                shape = RoundedCornerShape(6.dp),
                colors = xFilterChipColors(),
                border = xFilterChipBorder(selected = selectedTab == 4),
                label = { Text("حلقات القرآن (${allRooms.size})") },
                modifier = Modifier.testTag("owner_tab_rooms")
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    item {
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                    Text(
                                        text = "إحصائيات المنصة المباشرة",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OwnerStatTile("الحسابات", "${allUsers.size}", Modifier.weight(1f))
                                    OwnerStatTile("المحظورون", "$bannedCount", Modifier.weight(1f), isAlert = bannedCount > 0)
                                    OwnerStatTile("المنشورات", "${allPosts.size}", Modifier.weight(1f))
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OwnerStatTile("المرئيات", "${allVideos.size}", Modifier.weight(1f))
                                    OwnerStatTile(
                                        "بانتظار المراجعة",
                                        "${pendingPostsCount + pendingVideosCount}",
                                        Modifier.weight(1f),
                                        isAlert = (pendingPostsCount + pendingVideosCount) > 0
                                    )
                                    OwnerStatTile(
                                        "بلاغات / تذاكر",
                                        "${openReportsCount + openTicketsCount}",
                                        Modifier.weight(1f),
                                        isAlert = (openReportsCount + openTicketsCount) > 0
                                    )
                                }
                                OwnerStatTile("حلقات التلاوة النشطة", "$activeRoomsCount", Modifier.fillMaxWidth())
                            }
                        }
                    }

                    item {
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Campaign,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "نشر إعلان رسمي مثبّت لجميع المستخدمين",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                OutlinedTextField(
                                    value = announcementBody,
                                    onValueChange = { announcementBody = it },
                                    label = { Text("نص الإعلان الرسمي") },
                                    minLines = 3,
                                    shape = RoundedCornerShape(8.dp),
                                    colors = xTextFieldColors(),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("owner_announcement_body_input")
                                )
                                OutlinedTextField(
                                    value = announcementSource,
                                    onValueChange = { announcementSource = it },
                                    label = { Text("المصدر أو التوقيع") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(8.dp),
                                    colors = com.example.ui.components.xTextFieldColors(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(
                                    onClick = {
                                        onPublishAnnouncement(announcementBody, announcementSource) {
                                            announcementBody = ""
                                        }
                                    },
                                    enabled = announcementBody.trim().length >= 3,
                                    shape = com.example.ui.components.XButtonDefaults.shape,
                                    colors = com.example.ui.components.XButtonDefaults.primaryColors(),
                                    border = com.example.ui.components.XButtonDefaults.primaryBorder(announcementBody.trim().length >= 3),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("owner_publish_announcement_btn")
                                ) {
                                    Icon(Icons.Rounded.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(8.dp))
                                    Text("نشر وتثبيت الإعلان الآن")
                                }
                            }
                        }
                    }

                    item {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "تنبيه أمني صادق: حظر الحساب هنا يمنعه فورياً من النشر والتعليق والمراسلة على مستوى الخادم، وحذف بياناته يزيل ملفه العام وملف بياناته واسم المستخدم. أما حذف سجل تسجيل الدخول بـ Google نفسه فيتطلب إدارته مباشرة من لوحة تحكم الحسابات في السحابة لحماية أمان التطبيق.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        OutlinedTextField(
                            value = userSearchQuery,
                            onValueChange = { userSearchQuery = it },
                            label = { Text("ابحث بالاسم أو @username أو المدينة") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(8.dp),
                            colors = xTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("owner_user_search_input")
                        )
                    }
                    if (filteredUsers.isEmpty()) {
                        item {
                            OwnerEmptyCard("لا توجد حسابات مطابقة لبحثك حالياً.")
                        }
                    } else {
                        items(filteredUsers, key = { "owner_u_${it.userId.ifBlank { it.id }}" }) { user ->
                            OwnerUserCard(
                                user = user,
                                isSelfOwner = user.userId == currentUserId || user.id == currentUserId,
                                onToggleVerified = { verified ->
                                    onSetUserVerified(user.userId.ifBlank { user.id }, verified)
                                },
                                onSetBan = { banned, reason ->
                                    onSetUserBan(user.userId.ifBlank { user.id }, banned, reason)
                                },
                                onDeleteData = {
                                    onDeleteUserAccountData(user.userId.ifBlank { user.id }, user.username)
                                }
                            )
                        }
                    }
                }

                2 -> {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = contentFilter == "all",
                                onClick = { contentFilter = "all" },
                                shape = RoundedCornerShape(6.dp),
                                colors = xFilterChipColors(),
                                border = xFilterChipBorder(selected = contentFilter == "all"),
                                label = { Text("الكل") }
                            )
                            FilterChip(
                                selected = contentFilter == "pending",
                                onClick = { contentFilter = "pending" },
                                shape = RoundedCornerShape(6.dp),
                                colors = xFilterChipColors(),
                                border = xFilterChipBorder(selected = contentFilter == "pending"),
                                label = { Text("قيد المراجعة") }
                            )
                            FilterChip(
                                selected = contentFilter == "pinned",
                                onClick = { contentFilter = "pinned" },
                                shape = RoundedCornerShape(6.dp),
                                colors = xFilterChipColors(),
                                border = xFilterChipBorder(selected = contentFilter == "pinned"),
                                label = { Text("المثبّتة") }
                            )
                            FilterChip(
                                selected = contentFilter == "removed",
                                onClick = { contentFilter = "removed" },
                                shape = RoundedCornerShape(6.dp),
                                colors = xFilterChipColors(),
                                border = xFilterChipBorder(selected = contentFilter == "removed"),
                                label = { Text("المزالة") }
                            )
                        }
                    }

                    if (filteredPosts.isNotEmpty()) {
                        item {
                            Text(
                                text = "المنشورات (${filteredPosts.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(filteredPosts, key = { "owner_p_${it.id}" }) { post ->
                            OwnerPostModerationCard(
                                post = post,
                                onModerate = { status, pinned -> onModeratePost(post.id, status, pinned) },
                                onDelete = { onDeletePost(post.id) }
                            )
                        }
                    }

                    if (filteredVideos.isNotEmpty()) {
                        item {
                            Text(
                                text = "المرئيات (${filteredVideos.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        items(filteredVideos, key = { "owner_v_${it.id}" }) { video ->
                            OwnerVideoModerationCard(
                                video = video,
                                onModerate = { status, reason, verified ->
                                    onModerateVideo(video.id, status, reason, verified)
                                },
                                onDelete = { onDeleteVideo(video.id) }
                            )
                        }
                    }

                    if (filteredPosts.isEmpty() && filteredVideos.isEmpty()) {
                        item { OwnerEmptyCard("لا يوجد محتوى ضمن هذا الفلتر حالياً.") }
                    }
                }

                3 -> {
                    item {
                        Text(
                            text = "البلاغات والاستئنافات (${adminReports.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (adminReports.isEmpty()) {
                        item { OwnerEmptyCard("لا توجد بلاغات أو استئنافات مفتوحة.") }
                    } else {
                        items(adminReports, key = { "owner_r_${it.id}" }) { report ->
                            OwnerReportCard(
                                report = report,
                                onResolve = { status, note -> onResolveReport(report.id, status, note) }
                            )
                        }
                    }

                    item {
                        Text(
                            text = "تذاكر الدعم والشكاوى (${adminTickets.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (adminTickets.isEmpty()) {
                        item { OwnerEmptyCard("لا توجد تذاكر دعم حالياً.") }
                    } else {
                        items(adminTickets, key = { "owner_t_${it.id}" }) { ticket ->
                            OwnerTicketCard(
                                ticket = ticket,
                                onResolve = { status, note -> onResolveTicket(ticket.id, status, note) }
                            )
                        }
                    }
                }

                4 -> {
                    if (allRooms.isEmpty()) {
                        item { OwnerEmptyCard("لا توجد حلقات قرآن منشأة حالياً.") }
                    } else {
                        items(allRooms, key = { "owner_rm_${it.id}" }) { room ->
                            OwnerRoomCard(
                                room = room,
                                onComplete = { onCompleteRoom(room.id) },
                                onDelete = { onDeleteRoom(room.id) }
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
