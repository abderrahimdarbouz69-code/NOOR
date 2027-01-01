package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.UserProfile
import com.example.ui.theme.AmiriFontFamily

@Composable
fun EditProfileDialog(
    profile: UserProfile?,
    currentVisibility: String,
    onDismiss: () -> Unit,
    onSave: (
        displayName: String,
        username: String,
        bio: String,
        websiteUrl: String,
        visibility: String,
        onDone: (Boolean) -> Unit
    ) -> Unit
) {
    var displayName by remember(profile) { mutableStateOf(profile?.displayName.orEmpty()) }
    var username by remember(profile) { mutableStateOf(profile?.username.orEmpty()) }
    var bio by remember(profile) { mutableStateOf(profile?.bio.orEmpty()) }
    var website by remember(profile) { mutableStateOf(profile?.websiteUrl.orEmpty()) }
    var visibility by remember(currentVisibility) { mutableStateOf(currentVisibility) }
    var isSaving by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(8.dp),
        title = {
            Text(
                text = "تعديل الملف الشخصي",
                fontFamily = AmiriFontFamily,
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it.take(60) },
                    label = { Text("الاسم الكامل / الظاهر") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    colors = xTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("edit_display_name_input")
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { raw ->
                        username = raw.lowercase().filter { it in 'a'..'z' || it in '0'..'9' || it == '_' }.take(24)
                    },
                    prefix = { Text("@") },
                    label = { Text("اسم المستخدم الفريد") },
                    supportingText = { Text("أحرف إنجليزية صغيرة، أرقام، أو _ (٣-٢٤ حرفاً)") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    colors = xTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("edit_username_input")
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it.take(240) },
                    label = { Text("النبذة الشخصية (Bio)") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(8.dp),
                    colors = xTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("edit_bio_input")
                )
                OutlinedTextField(
                    value = website,
                    onValueChange = { website = it.take(200) },
                    label = { Text("الموقع الإلكتروني أو رابط اجتماعي (اختياري)") },
                    placeholder = { Text("https://...") },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    colors = xTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("edit_website_input")
                )
                Text(
                    text = "خصوصية الحساب:",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = visibility == "public",
                        onClick = { visibility = "public" },
                        shape = RoundedCornerShape(6.dp),
                        colors = xFilterChipColors(),
                        border = xFilterChipBorder(selected = visibility == "public"),
                        label = { Text("حساب عام") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = visibility == "private",
                        onClick = { visibility = "private" },
                        shape = RoundedCornerShape(6.dp),
                        colors = xFilterChipColors(),
                        border = xFilterChipBorder(selected = visibility == "private"),
                        label = { Text("حساب خاص") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Text(
                    text = "ملاحظة: الصور الشخصية وصورة الغلاف تُحفظ محلياً عبر منتقي الصور الآمن من Android. لمزامنة الصور بين أجهزة متعددة يُنصح بتفعيل Firebase Cloud Storage.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                validationError?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                shape = XButtonDefaults.shape,
                colors = XButtonDefaults.primaryColors(),
                border = XButtonDefaults.primaryBorder(!isSaving),
                onClick = {
                    val cleanName = displayName.trim()
                    if (cleanName.length < 2) {
                        validationError = "يرجى إدخال اسم ظاهر لا يقل عن حرفين."
                        return@Button
                    }
                    if (username.isNotEmpty() && username.length < 3) {
                        validationError = "اسم المستخدم يجب أن يكون ٣ أحرف على الأقل."
                        return@Button
                    }
                    validationError = null
                    isSaving = true
                    onSave(cleanName, username, bio, website, visibility) { ok ->
                        isSaving = false
                        if (ok) onDismiss()
                    }
                },
                modifier = Modifier.testTag("save_profile_button")
            ) {
                Text(if (isSaving) "جاري الحفظ..." else "حفظ التعديلات")
            }
        },
        dismissButton = {
            TextButton(enabled = !isSaving, onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

@Composable
fun ProfileQrDialog(
    displayName: String,
    usernameHandle: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val qrPayload = "noor://profile/$usernameHandle"
    val qrBitmap = remember(qrPayload) {
        ProfileMediaHelper.generateProfileQrBitmap(qrPayload, sizePx = 560)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(8.dp),
        title = {
            Text(
                text = "بطاقة QR لحسابك",
                fontFamily = AmiriFontFamily,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White,
                    tonalElevation = 0.dp
                ) {
                    Box(modifier = Modifier.padding(16.dp), contentAlignment = Alignment.Center) {
                        if (qrBitmap != null) {
                            Image(
                                bitmap = qrBitmap.asImageBitmap(),
                                contentDescription = "رمز QR للملف الشخصي $usernameHandle",
                                modifier = Modifier.size(210.dp)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(210.dp)
                                    .background(Color.LightGray),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("تعذّر إنشاء الرمز")
                            }
                        }
                    }
                }
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = usernameHandle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "امسح هذا الرمز للوصول إلى معرف حسابك في مجتمع نور.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(2.dp))
                OutlinedButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "$displayName ($usernameHandle)\n$qrPayload")
                        }
                        context.startActivity(Intent.createChooser(intent, "مشاركة رابط الحساب"))
                    },
                    shape = XButtonDefaults.shape,
                    colors = XButtonDefaults.secondaryColors(),
                    border = XButtonDefaults.secondaryBorder(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("مشاركة المعرّف والرابط")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                shape = XButtonDefaults.shape,
                colors = XButtonDefaults.primaryColors(),
                border = XButtonDefaults.primaryBorder()
            ) {
                Text("إغلاق")
            }
        }
    )
}
