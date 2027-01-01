package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.QuranAyah
import com.example.model.TafsirScholar
import com.example.model.WordExplanation
import com.example.ui.theme.AmiriFontFamily
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

data class GroupedMushafPage(
    val pageNumber: Int,
    val ayahs: List<QuranAyah>
)

/**
 * Groups verses into continuous Mushaf reading pages so Surahs read together seamlessly
 * (never split into isolated verse cards). Short Surahs stay on a single connected page.
 */
fun groupAyahsIntoMushafPages(ayahs: List<QuranAyah>): List<GroupedMushafPage> {
    if (ayahs.isEmpty()) return emptyList()
    val chunkSize = if (ayahs.size <= 30) ayahs.size else 16
    return ayahs.chunked(chunkSize).mapIndexed { index, chunk ->
        GroupedMushafPage(pageNumber = index + 1, ayahs = chunk)
    }
}

/**
 * Renders a connected Mushaf reading block where verses flow continuously with inline golden markers ﴿١﴾ ﴿٢﴾.
 * - Single tap on a word shows its meaning + quick buttons to open Tafsir inline or in the full Tafsir page.
 * - Double tap on a verse toggles its inline Tafsir panel directly BELOW that exact verse,
 *   cleanly splitting the flowing block only at the open verse(s) while keeping the rest connected.
 */
@Composable
fun MushafGroupedPageCard(
    surahName: String,
    page: GroupedMushafPage,
    totalPages: Int,
    selectedScholar: TafsirScholar,
    openTafsirKeys: Set<String>,
    expandedTafsirKeys: Set<String>,
    bookmarkedKeys: Set<String>,
    activeWordSelection: Pair<QuranAyah, WordExplanation>?,
    translationEdition: String,
    translationsMap: Map<Int, String>,
    fontSizeSp: Float,
    lineHeightMult: Float,
    palette: QuranReaderPalette,
    onWordTapped: (QuranAyah, String) -> Unit,
    onDismissWord: () -> Unit,
    onToggleInlineTafsir: (QuranAyah) -> Unit,
    onToggleTafsirExpand: (String) -> Unit,
    onCloseInlineTafsir: (String) -> Unit,
    onOpenFullTafsirPage: (QuranAyah) -> Unit,
    onSelectScholar: (TafsirScholar) -> Unit,
    onToggleBookmark: (QuranAyah) -> Unit,
    modifier: Modifier = Modifier
) {
    // Partition this connected page into continuous text segments split ONLY where inline Tafsir is open
    val segments = remember(page.ayahs, openTafsirKeys) {
        val result = mutableListOf<List<QuranAyah>>()
        var current = mutableListOf<QuranAyah>()
        page.ayahs.forEach { ayah ->
            current.add(ayah)
            if (ayah.referenceKey in openTafsirKeys) {
                result.add(current)
                current = mutableListOf()
            }
        }
        if (current.isNotEmpty()) {
            result.add(current)
        }
        result
    }

    val firstAyah = page.ayahs.firstOrNull()?.ayahNumber ?: 1
    val lastAyah = page.ayahs.lastOrNull()?.ayahNumber ?: firstAyah
    val activeWordInThisPage = activeWordSelection?.takeIf { (ayah, _) ->
        page.ayahs.any { it.referenceKey == ayah.referenceKey }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = palette.divider,
                shape = RoundedCornerShape(8.dp)
            )
            .testTag("mushaf_grouped_page_${page.pageNumber}"),
        shape = RoundedCornerShape(8.dp),
        color = palette.surface
    ) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            // Subtle Mushaf page header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "سورة $surahName",
                    style = MaterialTheme.typography.titleSmall,
                    fontFamily = AmiriFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = palette.gold
                )
                Text(
                    text = if (totalPages > 1) {
                        "الآيات ${toArabicIndicDigits(firstAyah)}–${toArabicIndicDigits(lastAyah)}  •  صفحة ${toArabicIndicDigits(page.pageNumber)} من ${toArabicIndicDigits(totalPages)}"
                    } else {
                        "السورة كاملة (${toArabicIndicDigits(page.ayahs.size)} آية)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.secondaryText
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 10.dp),
                thickness = 1.dp,
                color = palette.divider
            )

            // Render continuous flowing segments; inline Tafsir drops immediately under its exact verse!
            segments.forEachIndexed { segIdx, segmentAyahs ->
                val trailingOpenAyah = segmentAyahs.lastOrNull()?.takeIf { it.referenceKey in openTafsirKeys }
                ContinuousAyahFlowBlock(
                    ayahs = segmentAyahs,
                    highlightedAyahKey = activeWordInThisPage?.first?.referenceKey
                        ?: trailingOpenAyah?.referenceKey,
                    selectedWordText = activeWordInThisPage?.second?.word,
                    bookmarkedKeys = bookmarkedKeys,
                    fontSizeSp = fontSizeSp,
                    lineHeightMult = lineHeightMult,
                    palette = palette,
                    onWordTapped = onWordTapped,
                    onDoubleTapAyah = onToggleInlineTafsir,
                    modifier = Modifier.testTag("mushaf_segment_${page.pageNumber}_$segIdx")
                )

                // Word explanation banner right under the segment containing the tapped word
                val wordMatchesSegment = activeWordInThisPage != null &&
                    segmentAyahs.any { it.referenceKey == activeWordInThisPage.first.referenceKey }
                AnimatedVisibility(visible = wordMatchesSegment) {
                    if (activeWordInThisPage != null) {
                        val (wordAyah, explanation) = activeWordInThisPage
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = palette.surfaceHighlight,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp, bottom = 4.dp)
                                .border(1.dp, palette.divider, RoundedCornerShape(8.dp))
                                .testTag("inline_word_meaning_card")
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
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
                                        Icon(
                                            imageVector = Icons.Rounded.TouchApp,
                                            contentDescription = null,
                                            tint = palette.gold,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Text(
                                            text = "معنى «${explanation.word}» — آية ${toArabicIndicDigits(wordAyah.ayahNumber)}",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.gold
                                        )
                                    }
                                    IconButton(onClick = onDismissWord) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "إغلاق",
                                            tint = palette.secondaryText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = explanation.meaning,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.primaryText
                                )
                                Text(
                                    text = "${explanation.rootOrNote} • ${explanation.source}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.secondaryText,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TextButton(
                                        onClick = {
                                            onDismissWord()
                                            onToggleInlineTafsir(wordAyah)
                                        },
                                        colors = ButtonDefaults.textButtonColors(contentColor = palette.accent),
                                        modifier = Modifier.testTag("quick_inline_tafsir_btn")
                                    ) {
                                        Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(4.dp))
                                        Text("تفسير الآية ${toArabicIndicDigits(wordAyah.ayahNumber)}")
                                    }
                                    TextButton(
                                        onClick = {
                                            onDismissWord()
                                            onOpenFullTafsirPage(wordAyah)
                                        },
                                        colors = ButtonDefaults.textButtonColors(contentColor = palette.gold),
                                        modifier = Modifier.testTag("quick_full_tafsir_btn")
                                    ) {
                                        Icon(Icons.Rounded.OpenInFull, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(4.dp))
                                        Text("صفحة التفسير الكاملة")
                                    }
                                    IconButton(onClick = { onToggleBookmark(wordAyah) }) {
                                        val isBm = wordAyah.referenceKey in bookmarkedKeys
                                        Icon(
                                            imageVector = if (isBm) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                            contentDescription = "حفظ الآية",
                                            tint = if (isBm) palette.gold else palette.secondaryText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Inline Tafsir directly BELOW the selected verse (keeps verse visible above & Surah flowing below)
                AnimatedVisibility(
                    visible = trailingOpenAyah != null,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    if (trailingOpenAyah != null) {
                        val refKey = trailingOpenAyah.referenceKey
                        val activeTafsir = trailingOpenAyah.tafsirs[selectedScholar]
                            ?: trailingOpenAyah.tafsirs[TafsirScholar.IBN_KATHIR]
                            ?: trailingOpenAyah.tafsirs.values.firstOrNull()
                        val authorLabel = activeTafsir?.scholar?.arabicName ?: selectedScholar.arabicName
                        val sourceBook = activeTafsir?.sourceBook ?: "المكتبة التفسيرية المعتمدة"
                        val bodyText = activeTafsir?.text
                            ?: "التفسير المعتمد غير محمّل بعد لهذا المفسّر؛ يمكنك التبديل إلى مفسّر آخر."
                        val isExpanded = refKey in expandedTafsirKeys
                        val isLong = bodyText.length > 260
                        val isBookmarked = refKey in bookmarkedKeys

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = palette.tafsirBackground,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp, bottom = 12.dp)
                                .border(
                                    width = 1.dp,
                                    color = palette.accent,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .testTag("inline_tafsir_panel_$refKey")
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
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
                                            Icon(Icons.Rounded.MenuBook, contentDescription = null, tint = palette.accent, modifier = Modifier.size(17.dp))
                                        }
                                        Column {
                                            Text(
                                                text = "$authorLabel — آية ${toArabicIndicDigits(trailingOpenAyah.ayahNumber)}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = palette.accent
                                            )
                                            Text(
                                                text = sourceBook,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.gold
                                            )
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { onToggleBookmark(trailingOpenAyah) }) {
                                            Icon(
                                                imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                                contentDescription = "حفظ الآية",
                                                tint = if (isBookmarked) palette.gold else palette.secondaryText,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onCloseInlineTafsir(refKey) },
                                            modifier = Modifier.testTag("close_tafsir_btn_$refKey")
                                        ) {
                                            Icon(Icons.Rounded.Close, contentDescription = "إغلاق", tint = palette.secondaryText, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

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

                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = palette.divider)

                                Text(
                                    text = bodyText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    lineHeight = 25.sp,
                                    color = palette.primaryText.copy(alpha = 0.94f),
                                    maxLines = if (isExpanded || !isLong) Int.MAX_VALUE else 4,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        onClick = { onOpenFullTafsirPage(trailingOpenAyah) },
                                        colors = ButtonDefaults.textButtonColors(contentColor = palette.gold),
                                        modifier = Modifier.testTag("open_full_tafsir_page_$refKey")
                                    ) {
                                        Icon(Icons.Rounded.OpenInFull, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.size(4.dp))
                                        Text("صفحة التفسير الكاملة", style = MaterialTheme.typography.labelMedium)
                                    }

                                    if (isLong) {
                                        TextButton(
                                            onClick = { onToggleTafsirExpand(refKey) },
                                            colors = ButtonDefaults.textButtonColors(contentColor = palette.accent),
                                            modifier = Modifier.testTag("expand_tafsir_btn_$refKey")
                                        ) {
                                            Icon(
                                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                contentDescription = null,
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Text(if (isExpanded) "طي" else "توسيع", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Optional Translation Section (clearly separated from authentic Quran text)
            if (translationEdition.isNotBlank() && translationsMap.isNotEmpty()) {
                HorizontalDivider(
                    modifier = Modifier.padding(top = 14.dp, bottom = 8.dp),
                    color = palette.divider
                )
                Text(
                    text = if (translationEdition == "fr.hamidullah") {
                        "Traduction des sens (Hamidullah) — غير النص القرآني"
                    } else {
                        "Meaning Translation (Saheeh International) — غير النص القرآني"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.gold,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                page.ayahs.forEach { ayah ->
                    val tr = translationsMap[ayah.ayahNumber]
                    if (!tr.isNullOrBlank()) {
                        Text(
                            text = "(${ayah.ayahNumber}) $tr",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.secondaryText,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ContinuousAyahFlowBlock(
    ayahs: List<QuranAyah>,
    highlightedAyahKey: String?,
    selectedWordText: String?,
    bookmarkedKeys: Set<String>,
    fontSizeSp: Float,
    lineHeightMult: Float,
    palette: QuranReaderPalette,
    onWordTapped: (QuranAyah, String) -> Unit,
    onDoubleTapAyah: (QuranAyah) -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val viewConfig = LocalViewConfiguration.current
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    val builtData = remember(ayahs, highlightedAyahKey, selectedWordText, bookmarkedKeys, palette) {
        val sb = StringBuilder()
        val ayahRanges = mutableListOf<Pair<QuranAyah, IntRange>>()
        val markerRanges = mutableListOf<Triple<IntRange, Boolean, String>>()

        ayahs.forEachIndexed { idx, ayah ->
            if (idx > 0) sb.append(' ')
            val start = sb.length
            sb.append(ayah.text.trim())
            val end = sb.length - 1
            if (end >= start) ayahRanges.add(ayah to (start..end))
            sb.append(' ')
            val mStart = sb.length
            sb.append("﴿${toArabicIndicDigits(ayah.ayahNumber)}﴾")
            val mEnd = sb.length - 1
            markerRanges.add(Triple(mStart..mEnd, ayah.referenceKey in bookmarkedKeys, ayah.referenceKey))
        }

        val combined = sb.toString()
        val annotated = buildAnnotatedString {
            append(combined)

            // Gold ornate verse markers ﴿١﴾ ﴿٢﴾ ...
            markerRanges.forEach { (range, isBm, _) ->
                if (range.first >= 0 && range.last < combined.length) {
                    addStyle(
                        style = SpanStyle(
                            color = if (isBm) palette.accent else palette.gold,
                            fontWeight = FontWeight.Bold,
                            fontSize = (fontSizeSp * 0.85f).sp
                        ),
                        start = range.first,
                        end = range.last + 1
                    )
                }
            }

            // Gently highlight active verse (selected word's verse or open Tafsir verse)
            if (highlightedAyahKey != null) {
                ayahRanges.firstOrNull { it.first.referenceKey == highlightedAyahKey }?.let { (_, r) ->
                    if (r.first >= 0 && r.last < combined.length) {
                        addStyle(
                            style = SpanStyle(background = palette.accent.copy(alpha = 0.16f)),
                            start = r.first,
                            end = r.last + 1
                        )
                    }
                }
            }
        }
        val data = MushafFlowData(combined, annotated, ayahRanges, markerRanges)
        data
    }

    val combinedText = builtData.combinedText
    val annotatedText = builtData.annotatedText
    val ayahRanges = builtData.ayahRanges
    val markerRanges = builtData.markerRanges

    var pendingTapCount by remember(combinedText) { mutableIntStateOf(0) }
    var lastTapPos by remember(combinedText) { mutableStateOf(Offset.Zero) }
    var dispatchJob by remember(combinedText) { mutableStateOf<Job?>(null) }

    Column(modifier = modifier) {
        Text(
            text = annotatedText,
            style = TextStyle(
                fontFamily = AmiriFontFamily,
                fontSize = fontSizeSp.sp,
                lineHeight = (fontSizeSp * lineHeightMult).sp,
                color = palette.primaryText
            ),
            textAlign = TextAlign.Justify,
            onTextLayout = { textLayoutResult = it },
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(combinedText) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val up = waitForUpOrCancellation() ?: return@awaitEachGesture
                        val moved = abs(up.position.x - down.position.x) > viewConfig.touchSlop ||
                            abs(up.position.y - down.position.y) > viewConfig.touchSlop
                        if (moved) return@awaitEachGesture

                        pendingTapCount += 1
                        lastTapPos = up.position
                        val count = pendingTapCount
                        dispatchJob?.cancel()
                        dispatchJob = scope.launch {
                            delay(290L)
                            pendingTapCount = 0
                            val layout = textLayoutResult ?: return@launch
                            val offset = layout.getOffsetForPosition(lastTapPos)
                            val markerMatchKey = markerRanges.firstOrNull { (range, _, _) -> offset in range }?.third
                            val matchedAyah = if (markerMatchKey != null) {
                                ayahs.firstOrNull { it.referenceKey == markerMatchKey }
                            } else {
                                ayahRanges.firstOrNull { (_, r) -> offset in r }?.first
                                    ?: ayahRanges.minByOrNull { (_, r) ->
                                        when {
                                            offset < r.first -> r.first - offset
                                            offset > r.last -> offset - r.last
                                            else -> 0
                                        }
                                    }?.first
                            } ?: return@launch

                            if (count >= 2) {
                                onDoubleTapAyah(matchedAyah)
                            } else {
                                val wordRange = extractWordRangeAtOffset(combinedText, offset)
                                if (wordRange != null) {
                                    val word = combinedText.substring(wordRange.first, wordRange.last + 1)
                                    onWordTapped(matchedAyah, word)
                                } else {
                                    // Tapping directly on an Ayah marker ﴿٥﴾ toggles its inline Tafsir!
                                    onDoubleTapAyah(matchedAyah)
                                }
                            }
                        }
                    }
                }
        )

        AnimatedVisibility(visible = pendingTapCount > 0) {
            Row(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .border(1.dp, palette.divider, RoundedCornerShape(6.dp))
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.surfaceHighlight)
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                repeat(pendingTapCount.coerceAtMost(2)) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(palette.gold))
                }
                Text(
                    text = if (pendingTapCount == 1) "شرح كلمة / خيارات الآية" else "تفسير الآية مباشرة أسفلها",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.gold
                )
            }
        }
    }
}

private data class MushafFlowData(
    val combinedText: String,
    val annotatedText: androidx.compose.ui.text.AnnotatedString,
    val ayahRanges: List<Pair<QuranAyah, IntRange>>,
    val markerRanges: List<Triple<IntRange, Boolean, String>>
)
