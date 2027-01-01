package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.domain.NourPlatformRules
import com.example.model.NoorVideo
import com.example.model.VideoComment
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.VerifiedIslamicBadge
import com.example.ui.components.XButtonDefaults
import com.example.ui.components.xFilterChipBorder
import com.example.ui.components.xFilterChipColors
import com.example.ui.components.xTextFieldColors

@Composable
fun VideoPlayerDialog(
    video: NoorVideo,
    comments: List<VideoComment>,
    onDismiss: () -> Unit,
    onAddComment: (String, () -> Unit) -> Unit,
    onReport: () -> Unit
) {
    val context = LocalContext.current
    var commentText by remember { mutableStateOf("") }
    var playbackError by remember { mutableStateOf<String?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = video.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 2
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("video_player_close")) {
                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق المشغل")
                    }
                }

                // Real Android VideoView player for picked local content:// URIs or HTTPS MP4/WebM URLs
                val isPortrait = video.orientation == "portrait" || video.formatType == "short"
                val isLocalContent = video.mediaUrl.startsWith("content://")
                val safeRemoteVideoUrl = remember(video.mediaUrl) {
                    com.example.domain.NourPlatformRules.sanitizeHttpUrl(video.mediaUrl)
                        ?.takeIf { it.startsWith("https://", ignoreCase = true) }
                }
                if (isLocalContent || safeRemoteVideoUrl != null) {
                    val effectiveUrl = if (isLocalContent) video.mediaUrl else safeRemoteVideoUrl!!
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(if (isPortrait) 9f / 14f else 16f / 9f)
                            .clip(RoundedCornerShape(8.dp))
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    val controller = MediaController(ctx)
                                    controller.setAnchorView(this)
                                    setMediaController(controller)
                                    setOnErrorListener { _, _, _ ->
                                        playbackError = "تعذّر تشغيل هذا الرابط مباشرة على الجهاز (قد يكون ملفاً محلياً على جهاز آخر أو يتطلب خادم بث سحابي)."
                                        true
                                    }
                                    try {
                                        val parsed = Uri.parse(effectiveUrl)
                                        if (isLocalContent) {
                                            ctx.contentResolver.openInputStream(parsed)?.close()
                                        }
                                        setVideoURI(parsed)
                                        setOnPreparedListener { mp ->
                                            mp.isLooping = video.formatType == "short"
                                            start()
                                        }
                                    } catch (_: Exception) {
                                        playbackError = "هذا المقطع محفوظ محلياً على جهاز الناشر ولا يتوفر رابط بث مباشر له حالياً."
                                    }
                                }
                            },
                            onRelease = { view ->
                                runCatching { view.stopPlayback() }
                            },
                            modifier = Modifier.matchParentSize()
                        )
                    }
                } else {
                    LiquidGlassCard(goldBorder = true, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Text(
                                text = "هذا المقطع محفوظ محلياً أو قيد التجهيز للبث المباشر.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (playbackError != null) {
                    Text(
                        text = playbackError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${video.creatorName} • ${video.resolutionHeight}p • ${video.mimeType.substringAfter('/').uppercase()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (video.sourceReference.isNotBlank()) {
                            Text(
                                text = "المصدر: ${video.sourceReference}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                    if (video.verifiedIslamicContent) {
                        VerifiedIslamicBadge(label = "موثق")
                    }
                }

                if (video.description.isNotBlank()) {
                    Text(
                        text = video.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "${video.title}\nبواسطة: ${video.creatorName}\nالمصدر: ${video.sourceReference}\nعبر تطبيق نور الإسلامي"
                                )
                            }
                            context.startActivity(Intent.createChooser(sendIntent, "مشاركة فيديو نور"))
                        },
                        shape = XButtonDefaults.shape,
                        colors = XButtonDefaults.secondaryColors(),
                        border = XButtonDefaults.secondaryBorder(),
                        modifier = Modifier.testTag("player_share_button")
                    ) {
                        Text("مشاركة")
                    }
                    OutlinedButton(
                        onClick = onReport,
                        shape = XButtonDefaults.shape,
                        colors = XButtonDefaults.secondaryColors(),
                        border = XButtonDefaults.secondaryBorder(),
                        modifier = Modifier.testTag("player_report_button")
                    ) {
                        Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Text("إبلاغ / تصحيح مرجع")
                    }
                }

                HorizontalDivider()

                Text(
                    text = "التعليقات (${comments.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it },
                        placeholder = { Text("اكتب تعليقاً نافعاً بأدب...") },
                        singleLine = true,
                        shape = RoundedCornerShape(8.dp),
                        colors = xTextFieldColors(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("comment_input")
                    )
                    IconButton(
                        onClick = {
                            val text = commentText
                            onAddComment(text) { commentText = "" }
                        },
                        modifier = Modifier.testTag("comment_send_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "إرسال تعليق",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                comments.forEach { comment ->
                    LiquidGlassCard(padding = 12.dp, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = comment.authorName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            if (comment.authorVerified) {
                                VerifiedIslamicBadge(label = "موثق", isGold = true)
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = comment.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VideoUploadDialog(
    onDismiss: () -> Unit,
    onSubmit: (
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
        offlineSupported: Boolean
    ) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("تفسير وتدبر") }
    var formatType by remember { mutableStateOf("long") }
    var orientation by remember { mutableStateOf("landscape") }
    var mimeType by remember { mutableStateOf("video/mp4") }
    var resolutionHeight by remember { mutableIntStateOf(720) }
    var fileSizeBytes by remember { mutableLongStateOf(0L) }
    var mediaUrl by remember { mutableStateOf("") }
    var pickedFileName by remember { mutableStateOf("") }
    var sourceReference by remember { mutableStateOf("") }
    var contentLabel by remember { mutableStateOf("verified_source") }
    var noMusicAttested by remember { mutableStateOf(false) }
    var licenseAttested by remember { mutableStateOf(false) }
    var offlineSupported by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var permissionNote by remember { mutableStateOf<String?>(null) }

    val mediaPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val cam = grants[Manifest.permission.CAMERA] == true
        val mic = grants[Manifest.permission.RECORD_AUDIO] == true
        permissionNote = when {
            cam && mic -> "تم منح إذن الكاميرا والميكروفون للتسجيل عند الحاجة."
            else -> "يمكنك اختيار فيديو جاهز مباشرة من المعرض عبر منتقي النظام الآمن دون أي إذن تخزين."
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, flags)
            } catch (_: Exception) { /* Some providers don't support persistable grants */ }

            mediaUrl = uri.toString()
            val detectedMime = context.contentResolver.getType(uri)?.lowercase() ?: "video/mp4"
            mimeType = detectedMime

            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) pickedFileName = cursor.getString(nameIdx) ?: ""
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) fileSizeBytes = cursor.getLong(sizeIdx)
                }
            }

            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                val h = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull()
                val w = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull()
                if (h != null && w != null) {
                    resolutionHeight = minOf(h, w).takeIf { it > 0 } ?: h
                    orientation = if (h > w) "portrait" else "landscape"
                    if (h > w) formatType = "short"
                }
            } catch (_: Exception) {
                // Keep defaults if codec metadata unavailable
            } finally {
                try { retriever.release() } catch (_: Exception) {}
            }

            val spec = NourPlatformRules.validateVideoUploadSpecs(
                mimeType = mimeType,
                fileSizeBytes = fileSizeBytes,
                heightPx = resolutionHeight,
                noMusicAttested = true,
                licenseAttested = true
            )
            validationError = if (!spec.valid) spec.errorMessage else null
            offlineSupported = true
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "استوديو النشر — فيديو إسلامي",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق")
                    }
                }

                Text(
                    text = "الشروط: صيغة MP4 أو WebM فقط • حد أقصى 10 GB • دقة أعلى من 360p • خالٍ تماماً من الأغاني والموسيقى.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            videoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        shape = XButtonDefaults.shape,
                        colors = XButtonDefaults.primaryColors(),
                        border = XButtonDefaults.primaryBorder(),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pick_video_button")
                    ) {
                        Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("اختيار فيديو")
                    }
                    OutlinedButton(
                        onClick = {
                            mediaPermissionsLauncher.launch(
                                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
                            )
                        },
                        shape = XButtonDefaults.shape,
                        colors = XButtonDefaults.secondaryColors(),
                        border = XButtonDefaults.secondaryBorder(),
                        modifier = Modifier.testTag("request_camera_mic_button")
                    ) {
                        Icon(Icons.Rounded.Videocam, contentDescription = "إذن الكاميرا", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(4.dp))
                        Icon(Icons.Rounded.Mic, contentDescription = "إذن الميكروفون", modifier = Modifier.size(16.dp))
                    }
                }

                if (permissionNote != null) {
                    Text(permissionNote.orEmpty(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                }

                if (pickedFileName.isNotBlank() || mediaUrl.startsWith("content://")) {
                    LiquidGlassCard(padding = 10.dp, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "تم فحص الملف: ${pickedFileName.ifBlank { "فيديو محلي" }} • $mimeType • ${resolutionHeight}p • ${NourPlatformRules.formatBytesReadable(fileSizeBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                OutlinedTextField(
                    value = mediaUrl,
                    onValueChange = { mediaUrl = it },
                    label = { Text("رابط فيديو HTTPS (MP4 / WebM) أو اختر ملفاً") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    colors = xTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان الفيديو") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    colors = xTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upload_title_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("وصف موجز ونافع") },
                    shape = RoundedCornerShape(8.dp),
                    colors = xTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 72.dp)
                )

                OutlinedTextField(
                    value = sourceReference,
                    onValueChange = { sourceReference = it },
                    label = { Text("المصدر الشرعي (آية، حديث صحيح، كتاب معتمد)") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    colors = xTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = formatType == "long",
                        onClick = { formatType = "long"; orientation = "landscape" },
                        shape = RoundedCornerShape(6.dp),
                        colors = xFilterChipColors(),
                        border = xFilterChipBorder(selected = formatType == "long"),
                        label = { Text("فيديو طويل (أفقي)") }
                    )
                    FilterChip(
                        selected = formatType == "short",
                        onClick = { formatType = "short"; orientation = "portrait" },
                        shape = RoundedCornerShape(6.dp),
                        colors = xFilterChipColors(),
                        border = xFilterChipBorder(selected = formatType == "short"),
                        label = { Text("شورتس (عمودي)") }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = contentLabel == "verified_source",
                        onClick = { contentLabel = "verified_source" },
                        shape = RoundedCornerShape(6.dp),
                        colors = xFilterChipColors(),
                        border = xFilterChipBorder(selected = contentLabel == "verified_source"),
                        label = { Text("معلومة بمصدر موثق") }
                    )
                    FilterChip(
                        selected = contentLabel == "personal_reflection",
                        onClick = { contentLabel = "personal_reflection" },
                        shape = RoundedCornerShape(6.dp),
                        colors = xFilterChipColors(),
                        border = xFilterChipBorder(selected = contentLabel == "personal_reflection"),
                        label = { Text("تأمل / رأي شخصي") }
                    )
                }

                Text("التصنيف", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("تفسير وتدبر", "تلاوات ومقرؤون", "حديث وسيرة").forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            shape = RoundedCornerShape(6.dp),
                            colors = xFilterChipColors(),
                            border = xFilterChipBorder(selected = category == cat),
                            label = { Text(cat, maxLines = 1) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("فقه مبسط", "تجويد وتعليم", "أخلاق وأسرة").forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            shape = RoundedCornerShape(6.dp),
                            colors = xFilterChipColors(),
                            border = xFilterChipBorder(selected = category == cat),
                            label = { Text(cat, maxLines = 1) }
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = noMusicAttested,
                        onCheckedChange = { noMusicAttested = it },
                        modifier = Modifier.testTag("no_music_checkbox")
                    )
                    Text(
                        "أقرّ بأن الفيديو خالٍ تماماً من الأغاني والموسيقى والمحتوى غير اللائق.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = licenseAttested,
                        onCheckedChange = { licenseAttested = it },
                        modifier = Modifier.testTag("license_checkbox")
                    )
                    Text(
                        "أملك حقوق هذا المحتوى أو لدي ترخيص قانوني واضح لنشره.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("إلغاء") }
                    Button(
                        onClick = {
                            val check = NourPlatformRules.validateVideoUploadSpecs(
                                mimeType = mimeType,
                                fileSizeBytes = fileSizeBytes,
                                heightPx = resolutionHeight,
                                noMusicAttested = noMusicAttested,
                                licenseAttested = licenseAttested
                            )
                            if (!check.valid) {
                                validationError = check.errorMessage
                                return@Button
                            }
                            if (title.trim().length < 3) {
                                validationError = "يرجى إدخال عنوان واضح لا يقل عن ٣ أحرف."
                                return@Button
                            }
                            validationError = null
                            onSubmit(
                                title,
                                description,
                                category,
                                formatType,
                                orientation,
                                mimeType,
                                resolutionHeight,
                                fileSizeBytes,
                                mediaUrl,
                                sourceReference,
                                contentLabel,
                                noMusicAttested,
                                licenseAttested,
                                offlineSupported
                            )
                        },
                        shape = XButtonDefaults.shape,
                        colors = XButtonDefaults.primaryColors(),
                        border = XButtonDefaults.primaryBorder(),
                        modifier = Modifier.testTag("submit_video_button")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("نشر بعد الفحص")
                    }
                }
            }
        }
    }
}

@Composable
fun ReportAndAppealDialog(
    targetType: String,
    targetId: String,
    targetTitle: String,
    onDismiss: () -> Unit,
    onSubmit: (targetType: String, targetId: String, targetTitle: String, kind: String, reason: String, evidence: String) -> Unit
) {
    var kind by remember {
        mutableStateOf(if (targetType == "appeal") "appeal" else "music")
    }
    var reason by remember { mutableStateOf("") }
    var evidence by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (targetType == "appeal") "تقديم استئناف للمراجعة البشرية" else "إبلاغ أو تصحيح مرجع",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "بخصوص: $targetTitle",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (targetType != "appeal") {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("music" to "موسيقى", "copyright" to "حقوق ملكية", "inaccurate_ref" to "تصحيح مصدر").forEach { (k, label) ->
                            FilterChip(
                                selected = kind == k,
                                onClick = { kind = k },
                                shape = RoundedCornerShape(6.dp),
                                colors = xFilterChipColors(),
                                border = xFilterChipBorder(selected = kind == k),
                                label = { Text(label) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("inappropriate" to "غير لائق", "policy_violation" to "مخالفة أخرى").forEach { (k, label) ->
                            FilterChip(
                                selected = kind == k,
                                onClick = { kind = k },
                                shape = RoundedCornerShape(6.dp),
                                colors = xFilterChipColors(),
                                border = xFilterChipBorder(selected = kind == k),
                                label = { Text(label) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("وضّح السبب بإنصاف وموضوعية") },
                    shape = RoundedCornerShape(8.dp),
                    colors = xTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 84.dp)
                        .testTag("report_reason_input")
                )

                OutlinedTextField(
                    value = evidence,
                    onValueChange = { evidence = it },
                    label = { Text("مرجع علمي أو رابط دليل / ترخيص (اختياري)") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    colors = xTextFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("إلغاء") }
                    Button(
                        onClick = { onSubmit(targetType, targetId, targetTitle, kind, reason, evidence) },
                        shape = XButtonDefaults.shape,
                        colors = XButtonDefaults.primaryColors(),
                        border = XButtonDefaults.primaryBorder(),
                        modifier = Modifier.testTag("report_submit_button")
                    ) {
                        Text("إرسال للمراجعة")
                    }
                }
            }
        }
    }
}

@Composable
fun CommunityRulesDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Gavel, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Text(
                        text = "قواعد مجتمع نور والعقوبات الشفافة",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                NourPlatformRules.communityRules.forEach { (ruleTitle, ruleBody) ->
                    LiquidGlassCard(padding = 12.dp, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = ruleTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = ruleBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Button(
                    onClick = onDismiss,
                    shape = XButtonDefaults.shape,
                    colors = XButtonDefaults.primaryColors(),
                    border = XButtonDefaults.primaryBorder(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("فهمت والتزمت")
                }
            }
        }
    }
}
