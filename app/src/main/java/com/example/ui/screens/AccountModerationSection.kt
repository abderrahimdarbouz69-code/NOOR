package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.WatchLater
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.example.model.UserProfile
import com.example.model.WatchLibraryEntry
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.VerifiedIslamicBadge
import com.example.ui.components.XButtonDefaults
import com.example.ui.components.xFilterChipBorder
import com.example.ui.components.xFilterChipColors

@Composable
fun CreatorStudioAnalyticsSection(
    myVideos: List<NoorVideo>,
    onDeleteVideo: (String) -> Unit,
    onOpenCommunityUpload: () -> Unit
) {
    val totalViews = myVideos.sumOf { it.viewsCount }
    val totalLikes = myVideos.sumOf { it.likesCount }
    val totalComments = myVideos.sumOf { it.commentsCount }

    LiquidGlassCard(goldBorder = true, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Insights, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Text(
                    text = "استوديو الصانع والتحليلات",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold
                )
            }
            OutlinedButton(
                onClick = onOpenCommunityUpload,
                shape = XButtonDefaults.shape,
                colors = XButtonDefaults.secondaryColors(),
                border = XButtonDefaults.secondaryBorder()
            ) {
                Text("نشر جديد")
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            MetricPill("الفيديوهات", "${myVideos.size}")
            MetricPill("المشاهدات", "$totalViews")
            MetricPill("الإعجابات", "$totalLikes")
            MetricPill("التعليقات", "$totalComments")
        }

        if (myVideos.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            myVideos.take(5).forEach { video ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(video.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(
                            text = "${NourPlatformRules.arabicModerationStatus(video.moderationStatus)} • ${video.resolutionHeight}p • ${video.viewsCount} مشاهدة",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onDeleteVideo(video.id) }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "حذف الفيديو", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricPill(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun WatchLibrarySection(
    watchLibrary: List<WatchLibraryEntry>,
    onRemoveEntry: (String) -> Unit
) {
    var activeList by remember { mutableStateOf("watch_later") }
    val filtered = watchLibrary.filter { it.listType == activeList }

    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = activeList == "watch_later",
                onClick = { activeList = "watch_later" },
                leadingIcon = { Icon(Icons.Rounded.WatchLater, contentDescription = null) },
                label = { Text("المشاهدة لاحقاً") },
                shape = RoundedCornerShape(6.dp),
                colors = xFilterChipColors(),
                border = xFilterChipBorder(selected = activeList == "watch_later")
            )
            FilterChip(
                selected = activeList == "history",
                onClick = { activeList = "history" },
                leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null) },
                label = { Text("سجل المشاهدة") },
                shape = RoundedCornerShape(6.dp),
                colors = xFilterChipColors(),
                border = xFilterChipBorder(selected = activeList == "history")
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        if (filtered.isEmpty()) {
            Text(
                text = if (activeList == "watch_later") "لا توجد مقاطع محفوظة للمشاهدة لاحقاً." else "لم تشاهد أي فيديو بعد في هذه الجلسة.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            filtered.take(8).forEach { entry ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.videoTitle, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text(
                            text = "${entry.creatorName} • ${if (entry.formatType == "short") "شورتس" else "فيديو طويل"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onRemoveEntry(entry.id) }) {
                        Icon(Icons.Rounded.Close, contentDescription = "إزالة", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
fun WellbeingAndSafetySection(
    profile: UserProfile?,
    sessionMinutes: Long,
    onUpdateSettings: (parental: Boolean?, dailyLimit: Long?, darkMode: Boolean?) -> Unit
) {
    val parental = profile?.parentalModeEnabled == true
    val savedLimit = (profile?.dailyLimitMinutes ?: 60L).coerceIn(15L, 480L)
    var sliderValue by remember(savedLimit) { mutableFloatStateOf(savedLimit.toFloat()) }

    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
                text = "السلامة الأبوية والرفاهية الرقمية",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("الوضع الأبوي المحمي", style = MaterialTheme.typography.bodyMedium)
                Text("إخفاء أي محتوى غير معتمد أو قيد المراجعة.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(
                checked = parental,
                onCheckedChange = { onUpdateSettings(it, null, null) },
                modifier = Modifier.testTag("parental_mode_switch")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "الحد اليومي للتصفح: ${sliderValue.toInt()} دقيقة • جلستك الحالية: $sessionMinutes دقيقة",
            style = MaterialTheme.typography.labelMedium,
            color = if (sessionMinutes >= savedLimit) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
        )
        Slider(
            value = sliderValue,
            onValueChange = { sliderValue = it },
            valueRange = 15f..240f,
            onValueChangeFinished = {
                onUpdateSettings(null, sliderValue.toLong(), null)
            }
        )
    }
}

@Composable
fun ModerationAndAppealsSection(
    isAdmin: Boolean,
    myReports: List<ModerationReport>,
    adminReports: List<ModerationReport>,
    allVideos: List<NoorVideo>,
    onOpenAppealDialog: () -> Unit,
    onAdminResolveReport: (String, String, String) -> Unit,
    onAdminModerateVideo: (String, String, String, Boolean) -> Unit
) {
    LiquidGlassCard(goldBorder = isAdmin, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    if (isAdmin) Icons.Rounded.AdminPanelSettings else Icons.Rounded.Gavel,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = if (isAdmin) "لوحة الإشراف والبلاغات (مشرف)" else "البلاغات والاستئنافات",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold
                )
            }
            OutlinedButton(
                onClick = onOpenAppealDialog,
                shape = XButtonDefaults.shape,
                colors = XButtonDefaults.secondaryColors(),
                border = XButtonDefaults.secondaryBorder(),
                modifier = Modifier.testTag("open_appeal_button")
            ) {
                Text("تقديم استئناف")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (isAdmin) {
            VerifiedIslamicBadge(label = "صلاحية مشرف معتمد", isGold = true, showLabel = true)
            Spacer(modifier = Modifier.height(8.dp))
            Text("طلبات المراجعة المفتوحة (${adminReports.size})", style = MaterialTheme.typography.labelLarge)
            adminReports.take(6).forEach { rep ->
                LiquidGlassCard(padding = 10.dp, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Text("${rep.targetTitle} (${NourPlatformRules.arabicReportKind(rep.reportKind)})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    Text(rep.reason, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("الحالة: ${NourPlatformRules.arabicModerationStatus(rep.status)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    if (rep.status == "pending" || rep.status == "reviewing") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onAdminResolveReport(rep.id, "resolved", "تمت المراجعة البشرية واتخاذ الإجراء العادل.") },
                                shape = XButtonDefaults.shape,
                                colors = XButtonDefaults.primaryColors(),
                                border = XButtonDefaults.primaryBorder()
                            ) {
                                Text("معالجة")
                            }
                            OutlinedButton(
                                onClick = { onAdminResolveReport(rep.id, "dismissed", "تم رفض البلاغ بعد التحقق العلمي.") },
                                shape = XButtonDefaults.shape,
                                colors = XButtonDefaults.secondaryColors(),
                                border = XButtonDefaults.secondaryBorder()
                            ) {
                                Text("رفض البلاغ")
                            }
                        }
                    }
                }
            }
            val pendingVideos = allVideos.filter { it.moderationStatus == "pending_review" }
            if (pendingVideos.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text("فيديوهات بانتظار المراجعة (${pendingVideos.size})", style = MaterialTheme.typography.labelLarge)
                pendingVideos.take(4).forEach { vid ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(vid.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, maxLines = 1)
                        IconButton(onClick = { onAdminModerateVideo(vid.id, "approved", "تمت الموافقة والتوثيق بعد الفحص.", true) }) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = "اعتماد وتوثيق", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { onAdminModerateVideo(vid.id, "removed", "أُزيل لمخالفة سياسة المنصة الإسلامية. يمكنك الاستئناف.", false) }) {
                            Icon(Icons.Rounded.Close, contentDescription = "إزالة مع سبب", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        } else {
            Text(
                text = "لا يُعاقب أحد لاختلاف رأيه الفقهي المعتبر، ويُوضَّح السبب دائماً عند الإزالة مع إتاحة الاستئناف. يراجع فريق الإشراف المعتمد البلاغات بعدالة وشفافية.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (myReports.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text("بلاغاتك واستئنافاتك (${myReports.size})", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            myReports.take(5).forEach { rep ->
                Text(
                    text = "• ${rep.targetTitle} — [${NourPlatformRules.arabicModerationStatus(rep.status)}] ${rep.resolutionNote.ifBlank { rep.reason }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
        }
    }
}
