package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.model.NoorMessage
import com.example.model.UiState
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.xFilterChipBorder
import com.example.ui.components.xFilterChipColors
import com.example.ui.components.xTextFieldColors
import com.example.ui.theme.AmiriFontFamily
import java.io.File

@Composable
fun MessagesScreen(
    currentUserId: String,
    messagesState: UiState<List<NoorMessage>>,
    onSendMessage: (recipientId: String, body: String, messageType: String, replyToBody: String, voiceNotePath: String, onDone: () -> Unit) -> Unit,
    onDeleteMessage: (String) -> Unit,
    blockedUserIds: Set<String> = emptySet(),
    allowDirectMessages: Boolean = true,
    onToggleAllowDms: (Boolean) -> Unit = {},
    onBlockUser: (String, String) -> Unit = { _, _ -> },
    onMarkMessageRead: (String) -> Unit = {},
    initialRecipientId: String = "",
    initialRecipientName: String = "",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = com.example.domain.LocalAppLanguage.current
    var recipientInput by remember(initialRecipientId) { mutableStateOf(initialRecipientId) }
    var bodyInput by remember { mutableStateOf("") }
    var messageType by remember { mutableStateOf("direct") }
    var replyingTo by remember { mutableStateOf<NoorMessage?>(null) }

    var isRecording by remember { mutableStateOf(false) }
    var recordedPath by remember { mutableStateOf("") }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var activePlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var playingMessageId by remember { mutableStateOf<String?>(null) }
    var voiceNotice by remember { mutableStateOf<String?>(null) }

    fun stopActivePlayer() {
        activePlayer?.let { mp ->
            runCatching { if (mp.isPlaying) mp.stop() }
            runCatching { mp.release() }
        }
        activePlayer = null
        playingMessageId = null
    }

    fun startRecording() {
        stopActivePlayer()
        var pendingRecorder: MediaRecorder? = null
        try {
            val outDir = File(context.filesDir, "voice_notes").apply { mkdirs() }
            val outFile = File(outDir, "vn_${System.currentTimeMillis()}.m4a")
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            pendingRecorder = r
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setOutputFile(outFile.absolutePath)
            r.prepare()
            r.start()
            recorder = r
            recordedPath = outFile.absolutePath
            isRecording = true
            voiceNotice = "جاري تسجيل ملاحظة صوتية محلية..."
        } catch (e: Exception) {
            runCatching { pendingRecorder?.release() }
            recorder = null
            voiceNotice = "تعذّر بدء التسجيل: ${e.localizedMessage ?: "خطأ بالميكروفون"}"
            isRecording = false
        }
    }

    fun stopRecording() {
        runCatching {
            recorder?.stop()
        }
        runCatching {
            recorder?.release()
        }
        recorder = null
        isRecording = false
        if (recordedPath.isNotBlank() && File(recordedPath).exists()) {
            voiceNotice = "تم حفظ الملاحظة الصوتية على جهازك بنجاح."
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startRecording()
        else voiceNotice = "تم رفض إذن الميكروفون — يمكنك متابعة إرسال الرسائل النصية."
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { recorder?.release() }
            recorder = null
            stopActivePlayer()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LiquidGlassCard(goldBorder = true, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                    Text(
                        text = "الرسائل الآمنة وملاحظات التذكرة",
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = AmiriFontFamily,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("استقبال", style = MaterialTheme.typography.labelSmall)
                    Spacer(modifier = Modifier.size(4.dp))
                    Switch(checked = allowDirectMessages, onCheckedChange = onToggleAllowDms)
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "الرسائل محمية بقواعد وصول خاصة بحيث لا يقرأها إلا أطراف المحادثة فقط. معرّفك: ${currentUserId.take(10)}…",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = messageType == "direct",
                    onClick = { messageType = "direct" },
                    shape = RoundedCornerShape(6.dp),
                    colors = xFilterChipColors(),
                    border = xFilterChipBorder(selected = messageType == "direct"),
                    label = { Text("رسالة خاصة") }
                )
                FilterChip(
                    selected = messageType == "community_note",
                    onClick = { messageType = "community_note" },
                    shape = RoundedCornerShape(6.dp),
                    colors = xFilterChipColors(),
                    border = xFilterChipBorder(selected = messageType == "community_note"),
                    label = { Text("تذكرة شخصية") }
                )
            }

            if (messageType == "direct") {
                if (initialRecipientName.isNotBlank() && recipientInput == initialRecipientId) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "مراسلة: $initialRecipientName",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = recipientInput,
                    onValueChange = { recipientInput = it },
                    label = { Text("معرّف المستلم (فارغ = حفظ في صندوقك)") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    colors = xTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("message_recipient_input")
                )
            }

            replyingTo?.let { target ->
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "رد على: ${target.body.take(50)}",
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { replyingTo = null }) {
                            Icon(Icons.Rounded.Close, contentDescription = "إلغاء الرد", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = {
                        if (isRecording) {
                            stopRecording()
                        } else {
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasPerm) startRecording()
                            else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    modifier = Modifier.testTag("record_voice_note_button")
                ) {
                    Icon(
                        imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = if (isRecording) "إيقاف التسجيل" else "تسجيل ملاحظة صوتية",
                        tint = if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                    )
                }

                OutlinedTextField(
                    value = bodyInput,
                    onValueChange = { bodyInput = it },
                    placeholder = { Text("اكتب رسالة طيبة...") },
                    shape = RoundedCornerShape(8.dp),
                    colors = xTextFieldColors(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("message_body_input")
                )
                IconButton(
                    onClick = {
                        val target = if (messageType == "community_note" || recipientInput.isBlank()) {
                            currentUserId
                        } else {
                            recipientInput.trim()
                        }
                        onSendMessage(
                            target,
                            bodyInput,
                            messageType,
                            replyingTo?.body.orEmpty(),
                            recordedPath
                        ) {
                            bodyInput = ""
                            replyingTo = null
                            recordedPath = ""
                            voiceNotice = null
                        }
                    },
                    modifier = Modifier.testTag("send_message_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "إرسال",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            voiceNotice?.let {
                Spacer(modifier = Modifier.height(4.dp))
                Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
            }
        }

        when (messagesState) {
            UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "تعذّر تحميل الرسائل: ${messagesState.message}",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            is UiState.Success -> {
                val visible = remember(messagesState.data, blockedUserIds) {
                    messagesState.data.filter { it.senderId !in blockedUserIds || it.senderId == currentUserId }
                }
                if (visible.isEmpty()) {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.Forum,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = "صندوق الرسائل فارغ حالياً",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "اكتب فائدة قرآنية لحفظها أو راسل صديقاً عبر معرّفه.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(visible, key = { it.id }) { msg ->
                            val isMine = msg.senderId == currentUserId
                            LiquidGlassCard(
                                goldBorder = msg.messageType == "community_note",
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    if (!isMine && msg.readAt == null) onMarkMessageRead(msg.id)
                                }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = if (isMine) "أنت" else msg.senderName,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = Color.Transparent,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                        ) {
                                            Text(
                                                text = if (msg.messageType == "community_note") "ملاحظة" else "خاصة",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.DoneAll,
                                            contentDescription = if (msg.readAt != null) "مقروءة" else "مرسلة",
                                            tint = if (msg.readAt != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { replyingTo = msg }) {
                                            Icon(
                                                Icons.AutoMirrored.Rounded.Reply,
                                                contentDescription = "رد على الرسالة",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        if (!isMine) {
                                            IconButton(onClick = { onBlockUser(msg.senderId, msg.senderName) }) {
                                                Icon(
                                                    Icons.Rounded.Block,
                                                    contentDescription = "حظر المرسل",
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        if (isMine) {
                                            IconButton(onClick = { onDeleteMessage(msg.id) }) {
                                                Icon(
                                                    Icons.Rounded.Delete,
                                                    contentDescription = "حذف الرسالة",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                if (msg.replyToBody.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = Color.Transparent,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "↪ ${msg.replyToBody}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = msg.body,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (msg.voiceNotePath.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    val voiceFile = remember(msg.voiceNotePath) { File(msg.voiceNotePath) }
                                    if (voiceFile.exists()) {
                                        val isThisPlaying = playingMessageId == msg.id
                                        FilterChip(
                                            selected = isThisPlaying,
                                            onClick = {
                                                if (isThisPlaying) {
                                                    stopActivePlayer()
                                                } else {
                                                    stopActivePlayer()
                                                    var mp: MediaPlayer? = null
                                                    try {
                                                        mp = MediaPlayer().apply {
                                                            setDataSource(voiceFile.absolutePath)
                                                            setOnCompletionListener { player ->
                                                                runCatching { player.release() }
                                                                if (activePlayer === player) {
                                                                    activePlayer = null
                                                                    playingMessageId = null
                                                                }
                                                            }
                                                            setOnErrorListener { player, _, _ ->
                                                                runCatching { player.release() }
                                                                if (activePlayer === player) {
                                                                    activePlayer = null
                                                                    playingMessageId = null
                                                                }
                                                                true
                                                            }
                                                            prepare()
                                                            start()
                                                        }
                                                        activePlayer = mp
                                                        playingMessageId = msg.id
                                                    } catch (_: Exception) {
                                                        runCatching { mp?.release() }
                                                        stopActivePlayer()
                                                        voiceNotice = "تعذّر تشغيل الملاحظة الصوتية."
                                                    }
                                                }
                                            },
                                            shape = RoundedCornerShape(6.dp),
                                            colors = xFilterChipColors(),
                                            border = xFilterChipBorder(selected = isThisPlaying),
                                            leadingIcon = { Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                            label = { Text(com.example.domain.NourStrings.voiceNoteLocalPlay(lang)) }
                                        )
                                    } else {
                                        Text(
                                            text = com.example.domain.NourStrings.voiceNoteDeviceOnly(lang),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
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
