package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.SocialPost
import com.example.model.UiState
import com.example.ui.theme.AmiriFontFamily

@Composable
fun SocialPostsFeedSection(
    currentUserId: String,
    postsState: UiState<List<SocialPost>>,
    blockedUserIds: Set<String>,
    draftText: String,
    onSaveDraft: (String) -> Unit,
    onCreatePost: (
        postType: String,
        body: String,
        sourceReference: String,
        pollQuestion: String,
        pollOptions: List<String>,
        onDone: (Boolean) -> Unit
    ) -> Unit,
    onToggleLike: (SocialPost) -> Unit,
    onVotePoll: (SocialPost, Int) -> Unit,
    onDeletePost: (String) -> Unit,
    onBlockUser: (String, String) -> Unit,
    onReportPost: (SocialPost) -> Unit
) {
    val context = LocalContext.current
    var postType by remember { mutableStateOf("text") } // text, poll, story_note
    var bodyInput by remember(draftText) { mutableStateOf(draftText) }
    var sourceInput by remember { mutableStateOf("") }
    var pollQuestion by remember { mutableStateOf("") }
    var pollOpt1 by remember { mutableStateOf("") }
    var pollOpt2 by remember { mutableStateOf("") }
    var pollOpt3 by remember { mutableStateOf("") }
    var activeHashtag by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Composer with Draft Saving
        LiquidGlassCard(goldBorder = true, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "شارك فائدة أو استطلاعاً إسلامياً",
                style = MaterialTheme.typography.titleMedium,
                fontFamily = AmiriFontFamily,
                color = MaterialTheme.colorScheme.secondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = postType == "text",
                    onClick = { postType = "text" },
                    shape = RoundedCornerShape(6.dp),
                    colors = xFilterChipColors(),
                    border = xFilterChipBorder(selected = postType == "text"),
                    label = { Text("منشور") }
                )
                FilterChip(
                    selected = postType == "poll",
                    onClick = { postType = "poll" },
                    shape = RoundedCornerShape(6.dp),
                    colors = xFilterChipColors(),
                    border = xFilterChipBorder(selected = postType == "poll"),
                    leadingIcon = { Icon(Icons.Rounded.HowToVote, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("استطلاع") }
                )
                FilterChip(
                    selected = postType == "story_note",
                    onClick = { postType = "story_note" },
                    shape = RoundedCornerShape(6.dp),
                    colors = xFilterChipColors(),
                    border = xFilterChipBorder(selected = postType == "story_note"),
                    label = { Text("خاطرة سريعة") }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            if (postType == "poll") {
                OutlinedTextField(
                    value = pollQuestion,
                    onValueChange = { pollQuestion = it },
                    label = { Text("سؤال الاستطلاع") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    colors = xTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("poll_question_input")
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = pollOpt1,
                    onValueChange = { pollOpt1 = it },
                    label = { Text("الخيار الأول") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    colors = xTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = pollOpt2,
                    onValueChange = { pollOpt2 = it },
                    label = { Text("الخيار الثاني") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    colors = xTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = pollOpt3,
                    onValueChange = { pollOpt3 = it },
                    label = { Text("الخيار الثالث (اختياري)") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    colors = xTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(6.dp))
            }

            OutlinedTextField(
                value = bodyInput,
                onValueChange = { bodyInput = it },
                placeholder = { Text("اكتب نصاً نافعاً... يمكنك إضافة وسوم مثل #تدبر #القرآن") },
                minLines = 2,
                maxLines = 5,
                shape = RoundedCornerShape(8.dp),
                colors = xTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("post_body_input")
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = sourceInput,
                onValueChange = { sourceInput = it },
                label = { Text("المرجع أو المصدر الموثق (اختياري)") },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                colors = xTextFieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onSaveDraft(bodyInput) },
                    shape = XButtonDefaults.shape,
                    colors = XButtonDefaults.secondaryColors(),
                    border = XButtonDefaults.secondaryBorder(),
                    modifier = Modifier.testTag("save_post_draft_button")
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(4.dp))
                    Text("حفظ مسودة")
                }
                Button(
                    onClick = {
                        val opts = listOf(pollOpt1, pollOpt2, pollOpt3).filter { it.isNotBlank() }
                        onCreatePost(postType, bodyInput, sourceInput, pollQuestion, opts) { ok ->
                            if (ok) {
                                bodyInput = ""
                                sourceInput = ""
                                pollQuestion = ""
                                pollOpt1 = ""
                                pollOpt2 = ""
                                pollOpt3 = ""
                                onSaveDraft("")
                            }
                        }
                    },
                    shape = XButtonDefaults.shape,
                    colors = XButtonDefaults.primaryColors(),
                    border = XButtonDefaults.primaryBorder(),
                    modifier = Modifier.weight(1f).testTag("publish_post_button")
                ) {
                    Text("نشر الآن")
                }
            }
        }

        // Feed
        when (postsState) {
            UiState.Loading -> {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally))
            }
            is UiState.Error -> {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "تعذّر تحميل المنشورات: ${postsState.message}",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            is UiState.Success -> {
                val allVisible = postsState.data.filter { post ->
                    (post.moderationStatus == "approved" || post.authorId == currentUserId) &&
                        post.authorId !in blockedUserIds
                }
                val tags = remember(allVisible) {
                    allVisible.flatMap { it.hashtags }.distinct().take(10)
                }
                if (tags.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = activeHashtag.isEmpty(),
                            onClick = { activeHashtag = "" },
                            shape = RoundedCornerShape(6.dp),
                            colors = xFilterChipColors(),
                            border = xFilterChipBorder(selected = activeHashtag.isEmpty()),
                            label = { Text("كل الوسوم") }
                        )
                        tags.forEach { tag ->
                            FilterChip(
                                selected = activeHashtag == tag,
                                onClick = { activeHashtag = if (activeHashtag == tag) "" else tag },
                                shape = RoundedCornerShape(6.dp),
                                colors = xFilterChipColors(),
                                border = xFilterChipBorder(selected = activeHashtag == tag),
                                label = { Text(tag) }
                            )
                        }
                    }
                }

                val filtered = if (activeHashtag.isEmpty()) allVisible
                else allVisible.filter { activeHashtag in it.hashtags }

                if (filtered.isEmpty()) {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "لا توجد منشورات بعد. ابدأ بمشاركة فائدة أو آية أو استطلاع نافع!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    filtered.forEach { post ->
                        val isMine = post.authorId == currentUserId
                        val isLiked = currentUserId in post.likedUserIds
                        val hasVoted = currentUserId in post.votedUserIds
                        val totalVotes = post.pollVotes.values.sum().coerceAtLeast(1L)

                        LiquidGlassCard(
                            goldBorder = post.pinned || post.authorVerified,
                            modifier = Modifier.fillMaxWidth().testTag("post_card_${post.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (post.pinned) {
                                        Icon(
                                            Icons.Rounded.PushPin,
                                            contentDescription = "منشور مثبت",
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Text(
                                        text = post.authorName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (com.example.ui.theme.LocalNourCosmeticTheme.current == "x_classic") MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary
                                    )
                                    if (post.authorVerified) {
                                        VerifiedIslamicBadge(label = "موثق", isGold = true)
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = Color.Transparent,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Text(
                                        text = when (post.postType) {
                                            "poll" -> "استطلاع"
                                            "story_note" -> "خاطرة"
                                            else -> "منشور"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            if (post.postType == "poll" && post.pollQuestion.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = post.pollQuestion,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                post.pollOptions.forEachIndexed { idx, option ->
                                    val votes = post.pollVotes[idx.toString()] ?: 0L
                                    val pct = if (hasVoted) votes.toFloat() / totalVotes.toFloat() else 0f
                                    Column(modifier = Modifier.padding(vertical = 3.dp)) {
                                        if (hasVoted || isMine) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(option, style = MaterialTheme.typography.bodySmall)
                                                Text("$votes صوت", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                            }
                                            LinearProgressIndicator(
                                                progress = { pct },
                                                color = MaterialTheme.colorScheme.primary,
                                                trackColor = MaterialTheme.colorScheme.outline,
                                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
                                            )
                                        } else {
                                            OutlinedButton(
                                                onClick = { onVotePoll(post, idx) },
                                                shape = XButtonDefaults.shape,
                                                colors = XButtonDefaults.secondaryColors(),
                                                border = XButtonDefaults.secondaryBorder(),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text(option)
                                            }
                                        }
                                    }
                                }
                            }

                            if (post.body.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = post.body,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            if (post.sourceReference.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "المصدر: ${post.sourceReference}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { onToggleLike(post) }) {
                                        Icon(
                                            if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = "إعجاب",
                                            tint = if (isLiked) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text("${post.likesCount}", style = MaterialTheme.typography.labelMedium)
                                    IconButton(onClick = {
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, "${post.body}\n— ${post.authorName} (تطبيق نور)")
                                        }
                                        context.startActivity(Intent.createChooser(intent, "مشاركة منشور"))
                                    }) {
                                        Icon(Icons.Rounded.Share, contentDescription = "مشاركة")
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isMine) {
                                        IconButton(onClick = { onDeletePost(post.id) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "حذف المنشور", tint = MaterialTheme.colorScheme.error)
                                        }
                                    } else {
                                        IconButton(onClick = { onBlockUser(post.authorId, post.authorName) }) {
                                            Icon(Icons.Rounded.Block, contentDescription = "حظر الكاتب")
                                        }
                                        IconButton(onClick = { onReportPost(post) }) {
                                            Icon(Icons.Rounded.Flag, contentDescription = "إبلاغ عن المنشور")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
