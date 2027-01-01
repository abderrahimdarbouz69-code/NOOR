package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.QuranReaderTheme
import com.example.model.QuranAyah
import com.example.model.TafsirScholar
import com.example.model.WordExplanation
import com.example.ui.theme.AmiriFontFamily

data class QuranReaderPalette(
    val background: Color,
    val surface: Color,
    val surfaceHighlight: Color,
    val tafsirBackground: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val accent: Color,
    val gold: Color,
    val divider: Color
)

fun paletteForQuranTheme(theme: QuranReaderTheme): QuranReaderPalette = when (theme) {
    QuranReaderTheme.DARK_EMERALD -> QuranReaderPalette(
        background = Color(0xFF041410),
        surface = Color(0xFF08201A),
        surfaceHighlight = Color(0xFF0F3329),
        tafsirBackground = Color(0xFF0A261F),
        primaryText = Color(0xFFF2F6F4),
        secondaryText = Color(0xFF9EB9AE),
        accent = Color(0xFF10B981),
        gold = Color(0xFFD4AF37),
        divider = Color(0xFF1F4035)
    )
    QuranReaderTheme.AMOLED_NIGHT -> QuranReaderPalette(
        background = Color(0xFF000000),
        surface = Color(0xFF0A0A0A),
        surfaceHighlight = Color(0xFF161616),
        tafsirBackground = Color(0xFF101010),
        primaryText = Color(0xFFF5F5F5),
        secondaryText = Color(0xFFA0A5AA),
        accent = Color(0xFF10B981),
        gold = Color(0xFFD4AF37),
        divider = Color(0xFF282B2E)
    )
    QuranReaderTheme.WARM_SEPIA -> QuranReaderPalette(
        background = Color(0xFFF5ECD7),
        surface = Color(0xFFFAF4E6),
        surfaceHighlight = Color(0xFFEBE0C4),
        tafsirBackground = Color(0xFFEFE4C9),
        primaryText = Color(0xFF2A2016),
        secondaryText = Color(0xFF6B5C47),
        accent = Color(0xFF0D5C46),
        gold = Color(0xFF9B711C),
        divider = Color(0xFFD5C7A5)
    )
    QuranReaderTheme.LIGHT_CRISP -> QuranReaderPalette(
        background = Color(0xFFFFFFFF),
        surface = Color(0xFFF8FAF9),
        surfaceHighlight = Color(0xFFEBF2EF),
        tafsirBackground = Color(0xFFF2F7F5),
        primaryText = Color(0xFF11211B),
        secondaryText = Color(0xFF536960),
        accent = Color(0xFF0D5C46),
        gold = Color(0xFFA67B1B),
        divider = Color(0xFFD8E2DE)
    )
}

@Composable
fun QuranAyahCard(
    ayah: QuranAyah,
    surahName: String,
    selectedScholar: TafsirScholar,
    isTafsirOpen: Boolean,
    isTafsirExpanded: Boolean,
    isBookmarked: Boolean,
    showWordPicker: Boolean,
    activeWordExplanation: WordExplanation?,
    translationEdition: String,
    translationText: String?,
    fontSizeSp: Float,
    lineHeightMult: Float,
    palette: QuranReaderPalette,
    onToggleTafsir: () -> Unit,
    onToggleTafsirExpand: () -> Unit,
    onCloseTafsir: () -> Unit,
    onSelectScholar: (TafsirScholar) -> Unit,
    onToggleWordPicker: () -> Unit,
    onExplainWord: (String) -> Unit,
    onDismissWord: () -> Unit,
    onToggleBookmark: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTafsir = ayah.tafsirs[selectedScholar]
        ?: ayah.tafsirs[TafsirScholar.IBN_KATHIR]
        ?: ayah.tafsirs.values.firstOrNull()

    val tafsirAuthorLabel = activeTafsir?.scholar?.arabicName ?: selectedScholar.arabicName
    val tafsirSourceBook = activeTafsir?.sourceBook ?: "المكتبة التفسيرية المعتمدة"
    val tafsirBody = activeTafsir?.text
        ?: "التفسير المعتمد غير محمّل بعد لهذا المفسّر؛ يمكنك التبديل إلى تفسير آخر أو إعادة التحميل."
    val isLongTafsir = tafsirBody.length > 260

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = if (isTafsirOpen) palette.gold else palette.divider,
                shape = RoundedCornerShape(8.dp)
            )
            .clip(RoundedCornerShape(8.dp))
            .clickable { onToggleTafsir() }
            .testTag("quran_ayah_card_${ayah.referenceKey}"),
        shape = RoundedCornerShape(8.dp),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // Top Verse Meta Bar: Verse Number Badge + Inline Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.Transparent,
                    modifier = Modifier.border(1.dp, palette.divider, RoundedCornerShape(6.dp))
                ) {
                    Text(
                        text = "﴿${toArabicIndicDigits(ayah.ayahNumber)}﴾  آية ${ayah.ayahNumber}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    FilterChip(
                        selected = isTafsirOpen,
                        onClick = onToggleTafsir,
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.MenuBook,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = { Text(if (isTafsirOpen) "إخفاء التفسير" else "تفسير", style = MaterialTheme.typography.labelSmall) },
                        shape = RoundedCornerShape(6.dp),
                        colors = xFilterChipColors(),
                        border = xFilterChipBorder(selected = isTafsirOpen),
                        modifier = Modifier.testTag("ayah_tafsir_btn_${ayah.referenceKey}")
                    )

                    IconButton(
                        onClick = onToggleWordPicker,
                        modifier = Modifier.testTag("ayah_words_btn_${ayah.referenceKey}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TouchApp,
                            contentDescription = "معاني الكلمات",
                            tint = if (showWordPicker) palette.accent else palette.secondaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier.testTag("ayah_bookmark_btn_${ayah.referenceKey}")
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = if (isBookmarked) "إزالة الإشارة المرجعية" else "حفظ الآية",
                            tint = if (isBookmarked) palette.gold else palette.secondaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Authentic Quran Text (Always clearly separated & kept visible above Tafsir!)
            Text(
                text = "${ayah.text.trim()}  ﴿${toArabicIndicDigits(ayah.ayahNumber)}﴾",
                fontFamily = AmiriFontFamily,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * lineHeightMult).sp,
                color = palette.primaryText,
                textAlign = TextAlign.Start,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ayah_text_${ayah.referenceKey}")
            )

            // Optional Translation Block (clearly distinguished from Quran text)
            if (!translationText.isNullOrBlank() && translationEdition.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.tafsirBackground,
                    border = BorderStroke(1.dp, palette.divider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Text(
                            text = if (translationEdition == "fr.hamidullah") {
                                "Traduction des sens (Hamidullah)"
                            } else {
                                "Meaning Translation (Saheeh International)"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.gold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = translationText,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryText,
                            lineHeight = 20.sp
                        )
                    }
                }
            }

            // Optional Tap-Word Chips Strip
            AnimatedVisibility(visible = showWordPicker) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    Text(
                        text = "اضغط على أي كلمة لمعرفة معناها:",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondaryText
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ayah.words.filter { it.isNotBlank() }.forEach { word ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = palette.background,
                                modifier = Modifier
                                    .border(1.dp, palette.divider, RoundedCornerShape(6.dp))
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { onExplainWord(word) }
                            ) {
                                Text(
                                    text = word,
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 16.sp,
                                    color = palette.primaryText,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            WordExplanationBanner(
                explanation = activeWordExplanation,
                onDismiss = onDismissWord
            )

            // INLINE TAFSIR PANEL IMMEDIATELY BELOW THE SELECTED VERSE
            AnimatedVisibility(
                visible = isTafsirOpen,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.tafsirBackground,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp)
                        .border(
                            width = 1.dp,
                            color = palette.divider,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .testTag("inline_tafsir_panel_${ayah.referenceKey}")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        // Tafsir Header: Author + Source Book + Close Button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(palette.accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MenuBook,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "$tafsirAuthorLabel — سورة $surahName (${ayah.ayahNumber})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.accent
                                    )
                                    Text(
                                        text = "المصدر: $tafsirSourceBook",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.gold
                                    )
                                }
                            }
                            IconButton(
                                onClick = onCloseTafsir,
                                modifier = Modifier.testTag("close_tafsir_btn_${ayah.referenceKey}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "إغلاق التفسير",
                                    tint = palette.secondaryText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Quick Scholar Switcher right inside the inline Tafsir panel
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            TafsirScholar.entries.forEach { scholar ->
                                val isCurrent = selectedScholar == scholar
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
                                        text = scholar.arabicName.removePrefix("تفسير ").removePrefix("ال"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isCurrent) palette.accent else palette.secondaryText,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 10.dp),
                            color = palette.divider
                        )

                        // Tafsir Explanation Body (Expandable / Collapsible)
                        Text(
                            text = tafsirBody,
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = 25.sp,
                            color = palette.primaryText.copy(alpha = 0.94f),
                            maxLines = if (isTafsirExpanded || !isLongTafsir) Int.MAX_VALUE else 4,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (isLongTafsir) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(
                                    onClick = onToggleTafsirExpand,
                                    modifier = Modifier.testTag("expand_tafsir_btn_${ayah.referenceKey}")
                                ) {
                                    Icon(
                                        imageVector = if (isTafsirExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.size(4.dp))
                                    Text(
                                        text = if (isTafsirExpanded) "طي التفسير" else "عرض التفسير كاملاً",
                                        color = palette.accent,
                                        style = MaterialTheme.typography.labelMedium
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
