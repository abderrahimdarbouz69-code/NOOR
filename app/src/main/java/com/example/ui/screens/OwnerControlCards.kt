package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.ui.components.VerifiedIslamicBadge

@Composable
internal fun OwnerStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    isAlert: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = 1.dp,
            color = if (isAlert) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (isAlert) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun OwnerEmptyCard(message: String) {
    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 12.dp)
        )
    }
}

@Composable
internal fun OwnerUserCard(
    user: UserProfile,
    isSelfOwner: Boolean,
    onToggleVerified: (Boolean) -> Unit,
    onSetBan: (Boolean, String) -> Unit,
    onDeleteData: () -> Unit
) {
    var showBanDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var banReason by remember { mutableStateOf("مخالفة ضوابط مجتمع نور") }
    val isBanned = user.accountStatus == "banned"

    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = user.displayName.ifBlank { "مستخدم" },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (user.verifiedBadge) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = "حساب موثّق",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (isSelfOwner) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                        ) {
                            Text(
                                text = "المالك",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, if (isBanned) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline)
                ) {
                    Text(
                        text = if (isBanned) "محظور" else "نشط",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isBanned) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Text(
                text = buildString {
                    if (user.username.isNotBlank()) append("@${user.username} • ")
                    append(user.cityName.ifBlank { "بدون مدينة" })
                    append(" • مواظبة ${user.streakDays} يوم")
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (isBanned && user.banReason.isNotBlank()) {
                Text(
                    text = "سبب الحظر: ${user.banReason}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onToggleVerified(!user.verifiedBadge) },
                    shape = com.example.ui.components.XButtonDefaults.shape,
                    colors = com.example.ui.components.XButtonDefaults.secondaryColors(),
                    border = com.example.ui.components.XButtonDefaults.secondaryBorder(),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(if (user.verifiedBadge) "إزالة التوثيق" else "توثيق", maxLines = 1)
                }

                if (!isSelfOwner) {
                    if (isBanned) {
                        Button(
                            onClick = { onSetBan(false, "") },
                            shape = com.example.ui.components.XButtonDefaults.shape,
                            colors = com.example.ui.components.XButtonDefaults.primaryColors(),
                            border = com.example.ui.components.XButtonDefaults.primaryBorder(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("فك الحظر", maxLines = 1)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { showBanDialog = true },
                            shape = com.example.ui.components.XButtonDefaults.shape,
                            colors = com.example.ui.components.XButtonDefaults.secondaryColors(),
                            border = com.example.ui.components.XButtonDefaults.secondaryBorder(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Rounded.Block,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.size(4.dp))
                            Text("حظر", color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                        }
                    }
                    OutlinedButton(
                        onClick = { showDeleteDialog = true },
                        shape = com.example.ui.components.XButtonDefaults.shape,
                        colors = com.example.ui.components.XButtonDefaults.secondaryColors(),
                        border = com.example.ui.components.XButtonDefaults.secondaryBorder(),
                        modifier = Modifier.testTag("owner_delete_user_btn")
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = "حذف بيانات الحساب", modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }

    if (showBanDialog) {
        AlertDialog(
            onDismissRequest = { showBanDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
            title = { Text("حظر حساب ${user.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "سيتم منع هذا الحساب فوراً من نشر المنشورات والمرئيات والتعليق والمراسلة وإنشاء حلقات القرآن.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = banReason,
                        onValueChange = { banReason = it },
                        label = { Text("سبب الحظر") },
                        singleLine = false,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                        colors = com.example.ui.components.xTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSetBan(true, banReason)
                        showBanDialog = false
                    },
                    shape = com.example.ui.components.XButtonDefaults.shape,
                    colors = com.example.ui.components.XButtonDefaults.primaryColors(),
                    border = com.example.ui.components.XButtonDefaults.primaryBorder()
                ) {
                    Text("تأكيد الحظر")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBanDialog = false }) { Text("إلغاء") }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
            title = { Text("حذف بيانات حساب ${user.displayName}؟") },
            text = {
                Text(
                    text = "سيُحذف ملف المستخدم وملفه العام واسم المستخدم الخاص به من منصة نور نهائياً. لإزالة حساب Google من قائمة الدخول نفسها، يمكنك ذلك من وحدة تحكم السحابة.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteData()
                        showDeleteDialog = false
                    },
                    shape = com.example.ui.components.XButtonDefaults.shape,
                    colors = com.example.ui.components.XButtonDefaults.primaryColors(),
                    border = com.example.ui.components.XButtonDefaults.primaryBorder()
                ) {
                    Text("حذف البيانات نهائياً")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
internal fun OwnerPostModerationCard(
    post: SocialPost,
    onModerate: (status: String, pinned: Boolean) -> Unit,
    onDelete: () -> Unit
) {
    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = post.authorName + if (post.pinned) " • مثبّت" else "",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = NourPlatformRules.arabicModerationStatus(post.moderationStatus),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (post.moderationStatus == "removed") {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.secondary
                    }
                )
            }
            Text(
                text = post.body.ifBlank { post.pollQuestion },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 4
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = { onModerate("approved", post.pinned) },
                    shape = com.example.ui.components.XButtonDefaults.shape,
                    colors = com.example.ui.components.XButtonDefaults.secondaryColors(),
                    border = com.example.ui.components.XButtonDefaults.secondaryBorder(),
                    modifier = Modifier.weight(1f)
                ) { Text("اعتماد", maxLines = 1) }
                OutlinedButton(
                    onClick = { onModerate(post.moderationStatus, !post.pinned) },
                    shape = com.example.ui.components.XButtonDefaults.shape,
                    colors = com.example.ui.components.XButtonDefaults.secondaryColors(),
                    border = com.example.ui.components.XButtonDefaults.secondaryBorder(),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(if (post.pinned) "إلغاء" else "تثبيت", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { onModerate("removed", false) },
                    shape = com.example.ui.components.XButtonDefaults.shape,
                    colors = com.example.ui.components.XButtonDefaults.secondaryColors(),
                    border = com.example.ui.components.XButtonDefaults.secondaryBorder(),
                    modifier = Modifier.weight(1f)
                ) { Text("إخفاء", maxLines = 1) }
                OutlinedButton(
                    onClick = onDelete,
                    shape = com.example.ui.components.XButtonDefaults.shape,
                    colors = com.example.ui.components.XButtonDefaults.secondaryColors(),
                    border = com.example.ui.components.XButtonDefaults.secondaryBorder()
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = "حذف المنشور", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
internal fun OwnerVideoModerationCard(
    video: NoorVideo,
    onModerate: (status: String, reason: String, verified: Boolean) -> Unit,
    onDelete: () -> Unit
) {
    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = video.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1
                )
                Text(
                    text = NourPlatformRules.arabicModerationStatus(video.moderationStatus),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Text(
                text = "${video.creatorName} • ${video.category} • ${video.viewsCount} مشاهدة",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedButton(
                    onClick = { onModerate("approved", "تمت المراجعة والاعتماد من المالك", true) },
                    shape = com.example.ui.components.XButtonDefaults.shape,
                    colors = com.example.ui.components.XButtonDefaults.secondaryColors(),
                    border = com.example.ui.components.XButtonDefaults.secondaryBorder(),
                    modifier = Modifier.weight(1f)
                ) { Text("اعتماد وتوثيق", maxLines = 1) }
                OutlinedButton(
                    onClick = { onModerate("removed", "أُزيل لمخالفة ضوابط المحتوى", false) },
                    shape = com.example.ui.components.XButtonDefaults.shape,
                    colors = com.example.ui.components.XButtonDefaults.secondaryColors(),
                    border = com.example.ui.components.XButtonDefaults.secondaryBorder(),
                    modifier = Modifier.weight(1f)
                ) { Text("إزالة", maxLines = 1) }
                OutlinedButton(
                    onClick = onDelete,
                    shape = com.example.ui.components.XButtonDefaults.shape,
                    colors = com.example.ui.components.XButtonDefaults.secondaryColors(),
                    border = com.example.ui.components.XButtonDefaults.secondaryBorder()
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = "حذف المرئي", tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
internal fun OwnerReportCard(
    report: ModerationReport,
    onResolve: (status: String, note: String) -> Unit
) {
    var noteText by remember(report.id) { mutableStateOf(report.resolutionNote) }
    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${NourPlatformRules.arabicReportKind(report.reportKind)} — ${report.targetTitle}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f),
                    maxLines = 1
                )
                Text(
                    text = NourPlatformRules.arabicModerationStatus(report.status),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = "المُبلِّغ: ${report.reporterName} • ${report.reason}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text("ملاحظة قرار المالك") },
                singleLine = true,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                colors = com.example.ui.components.xTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onResolve("resolved", noteText.ifBlank { "تمت المعالجة من إدارة نور" }) },
                    shape = com.example.ui.components.XButtonDefaults.shape,
                    colors = com.example.ui.components.XButtonDefaults.primaryColors(),
                    border = com.example.ui.components.XButtonDefaults.primaryBorder(),
                    modifier = Modifier.weight(1f)
                ) { Text("معالجة", maxLines = 1) }
                OutlinedButton(
                    onClick = { onResolve("dismissed", noteText.ifBlank { "أُغلق بعد المراجعة" }) },
                    shape = com.example.ui.components.XButtonDefaults.shape,
                    colors = com.example.ui.components.XButtonDefaults.secondaryColors(),
                    border = com.example.ui.components.XButtonDefaults.secondaryBorder(),
                    modifier = Modifier.weight(1f)
                ) { Text("إغلاق", maxLines = 1) }
            }
        }
    }
}

@Composable
internal fun OwnerTicketCard(
    ticket: SupportTicket,
    onResolve: (status: String, note: String) -> Unit
) {
    var replyText by remember(ticket.id) { mutableStateOf(ticket.responseNote) }
    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = ticket.subject,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1
                )
                Text(
                    text = NourPlatformRules.arabicModerationStatus(ticket.status),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
            Text(
                text = "${ticket.userName}: ${ticket.message}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = replyText,
                onValueChange = { replyText = it },
                label = { Text("رد الإدارة للمستخدم") },
                singleLine = true,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                colors = com.example.ui.components.xTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onResolve("resolved", replyText.ifBlank { "تمت متابعة طلبك بنجاح، جزاك الله خيراً." }) },
                    shape = com.example.ui.components.XButtonDefaults.shape,
                    colors = com.example.ui.components.XButtonDefaults.primaryColors(),
                    border = com.example.ui.components.XButtonDefaults.primaryBorder(),
                    modifier = Modifier.weight(1f)
                ) { Text("إرسال الرد وحل التذكرة", maxLines = 1) }
            }
        }
    }
}

@Composable
internal fun OwnerRoomCard(
    room: QuranReadingRoom,
    onComplete: () -> Unit,
    onDelete: () -> Unit
) {
    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = room.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = if (room.roomStatus == "active") "نشطة" else "منتهية",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = "المستضيف: ${room.hostName} • سورة ${room.targetSurahName} • ${room.participantCount} مشارك",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (room.roomStatus == "active") {
                    OutlinedButton(
                        onClick = onComplete,
                        shape = com.example.ui.components.XButtonDefaults.shape,
                        colors = com.example.ui.components.XButtonDefaults.secondaryColors(),
                        border = com.example.ui.components.XButtonDefaults.secondaryBorder(),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("إنهاء الحلقة", maxLines = 1)
                    }
                }
                OutlinedButton(
                    onClick = onDelete,
                    shape = com.example.ui.components.XButtonDefaults.shape,
                    colors = com.example.ui.components.XButtonDefaults.secondaryColors(),
                    border = com.example.ui.components.XButtonDefaults.secondaryBorder(),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text("حذف", maxLines = 1)
                }
            }
        }
    }
}
