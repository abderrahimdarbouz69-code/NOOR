package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.seed.QuranScholarlyLibrary
import com.example.domain.NourPlatformRules
import com.example.model.DailyPrayerSchedule
import com.example.model.DailyWorshipLog
import com.example.model.HijriDateInfo
import com.example.model.PrayerType
import com.example.model.TafsirScholar
import com.example.model.UserProfile
import com.example.model.WordExplanation
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.ScholarlyPanel
import com.example.ui.components.TouchExplainKind
import com.example.ui.components.TouchExplainableText
import com.example.ui.components.VerifiedIslamicBadge
import com.example.ui.components.WordExplanationBanner
import com.example.ui.theme.AmiriFontFamily

@Composable
fun HomeScreen(
    profile: UserProfile?,
    prayerSchedule: DailyPrayerSchedule,
    hijriToday: HijriDateInfo,
    todayLog: DailyWorshipLog?,
    sessionMinutes: Long,
    onNavigateToQuran: (surahNumber: Int?) -> Unit,
    onNavigateToHadith: () -> Unit,
    onNavigateToAdhkar: () -> Unit,
    onNavigateToPrayerCalendar: (initialTab: Int) -> Unit,
    onNavigateToLearn: (initialTab: Int) -> Unit,
    onNavigateToReminders: () -> Unit,
    onNavigateToCommunity: () -> Unit,
    onNavigateToMessages: () -> Unit,
    onNavigateToAccount: () -> Unit,
    onTogglePrayerLogged: (String) -> Unit,
    onExplainWord: (String) -> WordExplanation,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val displayName = profile?.displayName ?: "أهلاً بك"
    val loggedPrayers = todayLog?.prayersLogged.orEmpty()
    val completedAdhkar = todayLog?.completedAdhkarIds.orEmpty().size
    val totalDailyAdhkar = 16
    val streak = profile?.streakDays ?: 1L
    val verified = profile?.verifiedBadge == true
    val dailyLimit = (profile?.dailyLimitMinutes ?: 60L).coerceAtLeast(15L)

    val dailyAyah = remember {
        QuranScholarlyLibrary.getFallbackSurahAyahs(1).getOrElse(4) {
            QuranScholarlyLibrary.getFallbackSurahAyahs(1).first()
        }
    }
    var selectedRange by remember { mutableStateOf<IntRange?>(null) }
    var wordExplanation by remember { mutableStateOf<WordExplanation?>(null) }
    var showDailyTafsir by remember { mutableStateOf(false) }
    var gestureNotice by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Liquid Glass Hero Sanctuary Card
        item {
            LiquidGlassCard(
                goldBorder = true,
                padding = 20.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "السلام عليكم، $displayName",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (verified) {
                                    VerifiedIslamicBadge(label = "موثق", isGold = true)
                                }
                            }
                            Text(
                                text = "${hijriToday.weekdayArabic} ${hijriToday.day} ${hijriToday.monthNameArabic} ${hijriToday.year} هـ",
                                style = MaterialTheme.typography.headlineLarge,
                                fontFamily = AmiriFontFamily,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = hijriToday.gregorianLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = androidx.compose.ui.graphics.Color.Transparent,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            onClick = { onNavigateToPrayerCalendar(0) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = "الموقع",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = prayerSchedule.cityName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    // Streak, Points & Digital Wellbeing Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = androidx.compose.ui.graphics.Color.Transparent,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            onClick = onNavigateToAccount
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.secondary)
                                Text(
                                    text = "مداومة: $streak يوم متواصل",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = androidx.compose.ui.graphics.Color.Transparent,
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            onClick = onNavigateToAccount
                        ) {
                            Text(
                                text = "جلستك: $sessionMinutes/$dailyLimit د",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sessionMinutes >= dailyLimit) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = androidx.compose.ui.graphics.Color.Transparent,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "الصلاة القادمة: ${prayerSchedule.nextPrayer?.type?.arabicName ?: "الفجر"}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = prayerSchedule.remainingLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            Text(
                                text = prayerSchedule.nextPrayer?.formattedTime ?: "",
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 2. Daily Worship Check-In
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "متابعة عبادات اليوم",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${loggedPrayers.size}/5 صلوات • $completedAdhkar ذكر",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val fardPrayers = listOf(
                            PrayerType.FAJR,
                            PrayerType.DHUHR,
                            PrayerType.ASR,
                            PrayerType.MAGHRIB,
                            PrayerType.ISHA
                        )
                        fardPrayers.forEach { prayer ->
                            val isDone = prayer.key in loggedPrayers
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onTogglePrayerLogged(prayer.key) }
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = prayer.arabicName,
                                    tint = if (isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = prayer.arabicName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    LinearProgressIndicator(
                        progress = { (completedAdhkar.toFloat() / totalDailyAdhkar).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.outline
                    )
                }
            }
        }

        // 3. Daily Islamic Knowledge (المعرفة الإسلامية اليومية الموثقة)
        item {
            Text(
                text = "المعرفة الإسلامية اليومية",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NourPlatformRules.dailyKnowledgeFeed.forEach { card ->
                    LiquidGlassCard(
                        goldBorder = true,
                        modifier = Modifier.width(270.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            VerifiedIslamicBadge(label = card.category, isGold = true, showLabel = true)
                            IconButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "${card.title}\n\n${card.body}\n\nالمصدر: ${card.sourceReference}\n— تطبيق نور"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "مشاركة تذكرة اليوم"))
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "مشاركة الفائدة",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = card.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = card.body,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "المصدر: ${card.sourceReference}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // 3b. Names of Allah (أسماء الله الحسنى) — authentic & beloved daily contemplation
        item {
            Text(
                text = "من أسماء الله الحسنى",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NourPlatformRules.namesOfAllah.forEach { item ->
                    LiquidGlassCard(
                        goldBorder = true,
                        padding = 14.dp,
                        modifier = Modifier.width(210.dp)
                    ) {
                        Text(
                            text = item.nameArabic,
                            style = MaterialTheme.typography.headlineMedium,
                            fontFamily = AmiriFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.meaningArabic,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = item.quranRef,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // 3c. Authentic Prophetic Daily Duas (أدعية نبوية مأثورة) with 1-tap Share
        item {
            Text(
                text = "أدعية نبوية مأثورة",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NourPlatformRules.dailyDuas.forEach { dua ->
                    LiquidGlassCard(
                        padding = 14.dp,
                        modifier = Modifier.width(280.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = dua.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "${dua.title}\n\n«${dua.duaText}»\n\nالمصدر: ${dua.sourceRef}\n— تطبيق نور"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "مشاركة الدعاء"))
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = "مشاركة الدعاء",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = dua.duaText,
                            style = MaterialTheme.typography.bodyLarge,
                            fontFamily = AmiriFontFamily,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = dua.sourceRef,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }

        // 4. Main Menu Grid
        item {
            Text(
                text = "القائمة الرئيسية",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HomeMenuTile(
                        title = "القرآن وغرف القراءة",
                        subtitle = "مصحف متصل وتفسير",
                        icon = Icons.Rounded.AutoStories,
                        onClick = { onNavigateToQuran(profile?.lastSurahNumber?.toInt()) },
                        modifier = Modifier.weight(1f).testTag("menu_quran")
                    )
                    HomeMenuTile(
                        title = "مجتمع ومرئيات نور",
                        subtitle = "فيديو وشورتس بلا موسيقى",
                        icon = Icons.Rounded.PlayCircle,
                        onClick = onNavigateToCommunity,
                        modifier = Modifier.weight(1f).testTag("menu_community")
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HomeMenuTile(
                        title = "الأحاديث النبوية",
                        subtitle = "صحيحة ومصنفة",
                        icon = Icons.Rounded.MenuBook,
                        onClick = onNavigateToHadith,
                        modifier = Modifier.weight(1f).testTag("menu_hadith")
                    )
                    HomeMenuTile(
                        title = "الأذكار اليومية",
                        subtitle = "الصباح، المساء، النوم",
                        icon = Icons.Rounded.AutoAwesome,
                        onClick = onNavigateToAdhkar,
                        modifier = Modifier.weight(1f).testTag("menu_adhkar")
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HomeMenuTile(
                        title = "أوقات الصلاة",
                        subtitle = "حسب موقعك والقبلة",
                        icon = Icons.Rounded.AccessTime,
                        onClick = { onNavigateToPrayerCalendar(0) },
                        modifier = Modifier.weight(1f).testTag("menu_prayer")
                    )
                    HomeMenuTile(
                        title = "التقويم الهجري",
                        subtitle = "هجري وميلادي دقيق",
                        icon = Icons.Rounded.CalendarMonth,
                        onClick = { onNavigateToPrayerCalendar(1) },
                        modifier = Modifier.weight(1f).testTag("menu_calendar")
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HomeMenuTile(
                        title = "التجويد والدروس",
                        subtitle = "شرح تعليمي مبسط",
                        icon = Icons.Rounded.GraphicEq,
                        onClick = { onNavigateToLearn(0) },
                        modifier = Modifier.weight(1f).testTag("menu_tajweed")
                    )
                    HomeMenuTile(
                        title = "الرسائل الآمنة",
                        subtitle = "تواصل وفوائد",
                        icon = Icons.Rounded.Forum,
                        onClick = onNavigateToMessages,
                        modifier = Modifier.weight(1f).testTag("menu_messages")
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    HomeMenuTile(
                        title = "دروس إسلامية",
                        subtitle = "عقيدة، فقه، سيرة",
                        icon = Icons.Rounded.School,
                        onClick = { onNavigateToLearn(1) },
                        modifier = Modifier.weight(1f).testTag("menu_lessons")
                    )
                    HomeMenuTile(
                        title = "التنبيهات والمحفوظات",
                        subtitle = "جدولة الأذان والأذكار",
                        icon = Icons.Rounded.NotificationsActive,
                        onClick = onNavigateToReminders,
                        modifier = Modifier.weight(1f).testTag("menu_reminders")
                    )
                }
            }
        }

        // 5. Interactive Daily Touch-to-Explain Card
        item {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "آية وتفسير باللمس — ${dailyAyah.surahName} (${dailyAyah.ayahNumber})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = androidx.compose.ui.graphics.Color.Transparent,
                        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        onClick = { onNavigateToLearn(2) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bookmark,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = "المحفوظات",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "جرّب الآن: اضغط مرة على كلمة لمعناها، ومرتين على الآية لتفسير ابن كثير",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))

                TouchExplainableText(
                    text = dailyAyah.text,
                    kind = TouchExplainKind.QURAN,
                    selectedRange = selectedRange,
                    onWordTapped = { word, range ->
                        gestureNotice = null
                        selectedRange = range
                        wordExplanation = onExplainWord(word)
                    },
                    onDoubleTapQuran = {
                        gestureNotice = null
                        showDailyTafsir = !showDailyTafsir
                    },
                    onTripleTapHadith = {},
                    onBlockedGesture = { notice ->
                        gestureNotice = notice
                    }
                )

                if (gestureNotice != null) {
                    Text(
                        text = gestureNotice.orEmpty(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }

                WordExplanationBanner(
                    explanation = wordExplanation,
                    onDismiss = {
                        wordExplanation = null
                        selectedRange = null
                    }
                )

                val scholar = TafsirScholar.fromKey(profile?.preferredTafsir)
                val tafsir = dailyAyah.tafsirs[scholar] ?: dailyAyah.tafsirs.values.firstOrNull()
                if (tafsir != null) {
                    ScholarlyPanel(
                        visible = showDailyTafsir,
                        title = tafsir.scholar.arabicName,
                        sourceLabel = tafsir.sourceBook,
                        bodyText = tafsir.text,
                        isBookmarked = false,
                        onToggleBookmark = { onNavigateToQuran(1) },
                        onClose = { showDailyTafsir = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeMenuTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        padding = 14.dp,
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier.size(36.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}
