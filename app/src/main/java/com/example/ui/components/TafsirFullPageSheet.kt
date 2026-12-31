package com.example.ui.components

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.QuranAyah
import com.example.model.TafsirScholar
import com.example.model.WordExplanation
import com.example.ui.theme.AmiriFontFamily

/**
 * Dedicated full-screen Tafsir & Explanation page for focused scholarly study.
 */
@Composable
fun TafsirFullPageScreen(
    surahName: String,
    ayah: QuranAyah,
    allAyahsCount: Int,
    selectedScholar: TafsirScholar,
    isBookmarked: Boolean,
    translationEdition: String,
    translationText: String?,
    fontSizeSp: Float,
    lineHeightMult: Float,
    palette: QuranReaderPalette,
    onSelectScholar: (TafsirScholar) -> Unit,
    onExplainWord: (String) -> WordExplanation,
    onToggleBookmark: () -> Unit,
    onNavigatePrevAyah: (() -> Unit)?,
    onNavigateNextAyah: (() -> Unit)?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onClose() }

    val context = LocalContext.current
    var selectedWordExp by remember(ayah.referenceKey) { mutableStateOf<WordExplanation?>(null) }

    val activeTafsir = ayah.tafsirs[selectedScholar]
        ?: ayah.tafsirs[TafsirScholar.IBN_KATHIR]
        ?: ayah.tafsirs.values.firstOrNull()
    val authorLabel = activeTafsir?.scholar?.arabicName ?: selectedScholar.arabicName
    val sourceBook = activeTafsir?.sourceBook ?: "المكتبة التفسيرية المعتمدة"
    val explanationText = activeTafsir?.text
        ?: "التفسير المعتمد غير محمّل بعد لهذا المفسّر؛ يمكنك اختيار مفسّر آخر من الأعلى."

    Surface(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("full_tafsir_page_screen"),
        color = palette.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Bar
            Surface(color = palette.surface, tonalElevation = 0.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("full_tafsir_back_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "العودة للمصحف",
                                tint = palette.primaryText
                            )
                        }
                        Column {
                            Text(
                                text = "صفحة التفسير والشرح",
                                style = MaterialTheme.typography.titleLarge,
                                fontFamily = AmiriFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = palette.primaryText
                            )
                            Text(
                                text = "سورة $surahName — آية ${toArabicIndicDigits(ayah.ayahNumber)} من ${toArabicIndicDigits(allAyahsCount)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.gold
                            )
                        }
                    }

                    Row {
                        IconButton(onClick = onToggleBookmark) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = "حفظ الآية",
                                tint = if (isBookmarked) palette.gold else palette.secondaryText
                            )
                        }
                        IconButton(
                            onClick = {
                                val shareBody = buildString {
                                    appendLine("﴿${ayah.text.trim()}﴾ [سورة $surahName: ${ayah.ayahNumber}]")
                                    appendLine()
                                    appendLine("$authorLabel ($sourceBook):")
                                    append(explanationText)
                                }
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareBody)
                                }
                                context.startActivity(Intent.createChooser(intent, "مشاركة الآية والتفسير"))
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = "مشاركة التفسير",
                                tint = palette.secondaryText
                            )
                        }
                    }
                }
            }

            // Scrollable Content
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Authentic Verse Showcase Card
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.surfaceHighlight,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.divider, RoundedCornerShape(8.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "النص القرآني الكريم",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.gold
                        )
                        Text(
                            text = "${ayah.text.trim()}  ﴿${toArabicIndicDigits(ayah.ayahNumber)}﴾",
                            fontFamily = AmiriFontFamily,
                            fontSize = (fontSizeSp + 2f).coerceAtMost(40f).sp,
                            lineHeight = ((fontSizeSp + 2f).coerceAtMost(40f) * lineHeightMult).sp,
                            color = palette.primaryText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Word-by-word meanings strip
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = palette.gold, modifier = Modifier.size(16.dp))
                        Text("معاني الكلمات (اضغط على كلمة):", style = MaterialTheme.typography.labelMedium, color = palette.secondaryText)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ayah.words.filter { it.isNotBlank() }.forEach { word ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = palette.surface,
                                modifier = Modifier
                                    .border(1.dp, palette.divider, RoundedCornerShape(6.dp))
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { selectedWordExp = onExplainWord(word) }
                            ) {
                                Text(
                                    text = word,
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 17.sp,
                                    color = palette.primaryText,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    selectedWordExp?.let { exp ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = palette.surfaceHighlight,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, palette.divider, RoundedCornerShape(8.dp))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("معنى «${exp.word}»: ${exp.meaning}", style = MaterialTheme.typography.bodyMedium, color = palette.primaryText)
                                Text("${exp.rootOrNote} • ${exp.source}", style = MaterialTheme.typography.labelSmall, color = palette.secondaryText)
                            }
                        }
                    }
                }

                // Scholar Tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TafsirScholar.entries.forEach { scholar ->
                        val isCurrent = scholar == selectedScholar
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isCurrent) palette.surfaceHighlight else palette.surface,
                            modifier = Modifier
                                .border(
                                    width = 1.dp,
                                    color = if (isCurrent) palette.accent else palette.divider,
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onSelectScholar(scholar) }
                        ) {
                            Text(
                                text = scholar.arabicName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                color = if (isCurrent) palette.accent else palette.secondaryText,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                // Full Scholarly Tafsir Body
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.tafsirBackground,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.divider, RoundedCornerShape(8.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .border(1.dp, palette.divider, RoundedCornerShape(6.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                            }
                            Column {
                                Text(authorLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.accent)
                                Text("المصدر: $sourceBook", style = MaterialTheme.typography.labelSmall, color = palette.gold)
                            }
                        }

                        HorizontalDivider(color = palette.divider)

                        Text(
                            text = explanationText,
                            style = MaterialTheme.typography.bodyLarge,
                            lineHeight = 30.sp,
                            color = palette.primaryText.copy(alpha = 0.96f)
                        )
                    }
                }

                // Optional Meaning Translation (clearly separated)
                if (!translationText.isNullOrBlank() && translationEdition.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = palette.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, palette.divider, RoundedCornerShape(8.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (translationEdition == "fr.hamidullah") {
                                    "Traduction des sens (Hamidullah)"
                                } else {
                                    "Meaning Translation (Saheeh International)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.gold
                            )
                            Text(text = translationText, style = MaterialTheme.typography.bodyMedium, color = palette.secondaryText)
                        }
                    }
                }
            }

            // Bottom Prev / Next Verse Bar
            Surface(color = palette.surface, tonalElevation = 0.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = { onNavigatePrevAyah?.invoke() },
                        enabled = onNavigatePrevAyah != null,
                        shape = XButtonDefaults.shape,
                        colors = XButtonDefaults.secondaryColors(),
                        border = XButtonDefaults.secondaryBorder(),
                        modifier = Modifier.weight(1f).testTag("full_tafsir_prev_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("الآية السابقة")
                    }
                    Button(
                        onClick = { onNavigateNextAyah?.invoke() },
                        enabled = onNavigateNextAyah != null,
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, palette.accent),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.background,
                            contentColor = palette.primaryText,
                            disabledContainerColor = palette.background,
                            disabledContentColor = palette.secondaryText
                        ),
                        modifier = Modifier.weight(1f).testTag("full_tafsir_next_btn")
                    ) {
                        Text("الآية التالية", color = palette.primaryText)
                        Spacer(modifier = Modifier.size(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp), tint = palette.primaryText)
                    }
                }
            }
        }
    }
}
