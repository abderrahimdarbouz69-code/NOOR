package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.AppLanguage
import com.example.data.local.NourPreferencesStore
import com.example.domain.NourStrings
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.xFilterChipBorder
import com.example.ui.components.xFilterChipColors
import com.example.ui.theme.AmiriFontFamily

@Composable
fun FirstLaunchAgreementScreen(
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onAcceptPolicy: () -> Unit,
    readOnlyMode: Boolean = false,
    acceptedTimestampMillis: Long = 0L,
    onDismissReadOnly: () -> Unit = {}
) {
    // Initially unchecked — user MUST explicitly accept before button enables
    var acceptedChecked by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "نور • NOOR",
                style = MaterialTheme.typography.displaySmall,
                fontFamily = AmiriFontFamily,
                color = MaterialTheme.colorScheme.secondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = NourStrings.policyTitle(selectedLanguage),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            // Language picker right on first launch (AR / FR / EN)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                AppLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = selectedLanguage == lang,
                        onClick = { onSelectLanguage(lang) },
                        shape = RoundedCornerShape(6.dp),
                        colors = xFilterChipColors(),
                        border = xFilterChipBorder(selected = selectedLanguage == lang),
                        label = { Text(lang.nativeLabel) },
                        modifier = Modifier.testTag("agreement_lang_${lang.code}")
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(4.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                val versionBadge = if (readOnlyMode && acceptedTimestampMillis > 0L) {
                    val date = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US)
                        .format(java.util.Date(acceptedTimestampMillis))
                    "v${NourPreferencesStore.CURRENT_POLICY_VERSION} • Accepted $date"
                } else {
                    "Policy Version v${NourPreferencesStore.CURRENT_POLICY_VERSION}"
                }
                Text(
                    text = versionBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }

            PolicySectionCard(
                icon = Icons.Rounded.Gavel,
                title = when (selectedLanguage) {
                    AppLanguage.AR -> "١. شروط الاستخدام"
                    AppLanguage.FR -> "1. Conditions d'utilisation"
                    AppLanguage.EN -> "1. Terms of Service"
                },
                body = when (selectedLanguage) {
                    AppLanguage.AR -> "يهدف تطبيق نور إلى تقديم خدمات دينية ومجتمعية نافعة بمصادر موثقة قدر الإمكان. لا يقدّم التطبيق إعلانات مزعجة فوق القرآن أو مواقيت الصلاة، ولا يحتوي على مساعد ذكاء اصطناعي يختلق الفتاوى أو النصوص. يلتزم المستخدم باحترام حقوق الملكية وعدم نشر محتوى مخالف."
                    AppLanguage.FR -> "NOOR offre des outils islamiques et communautaires avec des sources clairement identifiées. Aucune publicité intrusive ne couvre le Coran ou les horaires de prière, et aucun assistant IA ne génère de fatwas. L'utilisateur s'engage à respecter les droits d'auteur."
                    AppLanguage.EN -> "NOOR provides Islamic worship, learning, and community features with clearly attributed sources. There are no intrusive ads over Quran or prayer times, and no AI chatbot fabricating religious rulings. Users must respect copyright and platform rules."
                }
            )

            PolicySectionCard(
                icon = Icons.Rounded.Lock,
                title = when (selectedLanguage) {
                    AppLanguage.AR -> "٢. سياسة الخصوصية وحماية البيانات"
                    AppLanguage.FR -> "2. Confidentialité et données"
                    AppLanguage.EN -> "2. Privacy Policy & Data Protection"
                },
                body = when (selectedLanguage) {
                    AppLanguage.AR -> "نلتزم بأقل قدر من الأذونات: إذن الموقع الجغرافي اختياري وتقريبي لحساب مواقيت الصلاة والقبلة ويمكن استبداله باختيار المدينة يدوياً. نستخدم منتقي الوسائط الرسمي من Android دون أي أذونات تخزين واسعة. رسائلك الخاصة محمية بقواعد وصول تقتصر على أطراف المحادثة فقط. يمكنك تصدير بياناتك أو طلب حذف حسابك من الإعدادات في أي وقت."
                    AppLanguage.FR -> "Autorisations minimales : la localisation approximative est facultative pour les prières et la Qibla. Le sélecteur système Android est utilisé sans accès global au stockage. Vos messages privés sont strictement isolés aux participants. Vous pouvez exporter ou supprimer vos données à tout moment."
                    AppLanguage.EN -> "We follow least-privilege permissions: approximate location is optional for prayer times and Qibla (manual city selection always works). Media uploads use the zero-permission Android Photo Picker. Private messages are isolated strictly to conversation participants. You can export or delete your account anytime."
                }
            )

            PolicySectionCard(
                icon = Icons.Rounded.Shield,
                title = when (selectedLanguage) {
                    AppLanguage.AR -> "٣. قواعد مجتمع نور"
                    AppLanguage.FR -> "3. Règles de la communauté NOOR"
                    AppLanguage.EN -> "3. NOOR Community Rules"
                },
                body = when (selectedLanguage) {
                    AppLanguage.AR -> "يُمنع نشر الأغاني والموسيقى والمحتوى غير اللائق أو التحرش أو البلاغات الكيدية. كل معلومة شرعية تُنسب لمصدرها مع تمييز الرأي الشخصي. تُطبَّق العقوبات بتدرج وشفافية مع توضيح السبب وإتاحة الاستئناف والمراجعة البشرية، ولا يُعاقب أحد لاختلاف الرأي الفقهي المعتبر."
                    AppLanguage.FR -> "La musique, les contenus inappropriés, le harcèlement et les signalements abusifs sont interdits. Les sources religieuses doivent être citées. Les sanctions sont proportionnées, motivées et susceptibles d'appel avec révision humaine."
                    AppLanguage.EN -> "Music, inappropriate content, harassment, and abusive reporting are prohibited. Religious claims should cite verified sources and distinguish personal opinion. Penalties are proportional, explained transparently, and eligible for human appeal."
                }
            )

            PolicySectionCard(
                icon = Icons.Rounded.Shield,
                title = when (selectedLanguage) {
                    AppLanguage.AR -> "٤. تنبيه نظام أندرويد للتنبيهات والأذان"
                    AppLanguage.FR -> "4. Fiabilité Android (Adhan & Alarmes)"
                    AppLanguage.EN -> "4. Android Alarm & Battery Reliability"
                },
                body = when (selectedLanguage) {
                    AppLanguage.AR -> "يحاول نور جدولة الأذان ومنبّه ما قبل الفجر بـ٣٠ دقيقة بدقة وإعادة جدولتها بعد إعادة تشغيل الهاتف أو تغير المنطقة الزمنية، لكن قيود البطارية ووضع السكون في بعض أجهزة أندرويد قد تؤثر على التنبيهات ما لم يتم منح الأذونات المناسبة من إعدادات الجهاز."
                    AppLanguage.FR -> "NOOR planifie l'Adhan et l'alarme Fajr (-30 min) avec replanification après redémarrage, mais les restrictions de batterie Android peuvent limiter la fiabilité selon le fabricant."
                    AppLanguage.EN -> "NOOR schedules Adhan and the independent 30-min pre-Fajr alarm and reschedules after reboot or time-zone changes, though Android battery optimization policies on some devices can delay alerts unless exempted."
                }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        LiquidGlassCard(
            goldBorder = true,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
        ) {
            if (readOnlyMode) {
                Button(
                    onClick = onDismissReadOnly,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        when (selectedLanguage) {
                            AppLanguage.AR -> "إغلاق"
                            AppLanguage.FR -> "Fermer"
                            AppLanguage.EN -> "Close"
                        }
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = acceptedChecked,
                        onCheckedChange = { acceptedChecked = it },
                        modifier = Modifier.testTag("policy_accept_checkbox")
                    )
                    Text(
                        text = NourStrings.policyAcceptCheckbox(selectedLanguage),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = onAcceptPolicy,
                    enabled = acceptedChecked,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, if (acceptedChecked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        contentColor = MaterialTheme.colorScheme.primary,
                        disabledContainerColor = MaterialTheme.colorScheme.background,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("policy_continue_button")
                ) {
                    Text(
                        text = NourStrings.policyContinueButton(selectedLanguage),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun PolicySectionCard(
    icon: ImageVector,
    title: String,
    body: String
) {
    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(20.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
