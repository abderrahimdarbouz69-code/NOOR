package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.WordExplanation
import com.example.ui.theme.AmiriFontFamily
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class TouchExplainKind {
    QURAN,
    HADITH
}

/**
 * Extracts the exact word boundaries [start, end) at character index [charOffset] inside [text].
 */
fun extractWordRangeAtOffset(text: String, charOffset: Int): IntRange? {
    if (text.isEmpty()) return null
    val idx = charOffset.coerceIn(0, text.lastIndex)
    if (text[idx].isWhitespace()) return null

    var start = idx
    while (start > 0 && !text[start - 1].isWhitespace()) {
        start--
    }
    var end = idx
    while (end < text.length && !text[end].isWhitespace()) {
        end++
    }
    if (start >= end) return null
    val candidate = text.substring(start, end)
    // Ignore standalone Quranic pause ornaments and Ayah number markers
    if (candidate in listOf("ۚ", "ۖ", "ۗ", "ۘ", "ۙ", "ۛ", "۞") ||
        candidate.contains('﴿') || candidate.contains('﴾')
    ) return null
    return start until end
}

/**
 * Interactive Touch-to-Explain text block:
 * - Single tap (1x): identifies tapped Arabic word and displays simplified word meaning below.
 * - Double tap (2x): ONLY active on [TouchExplainKind.QURAN] to show Tafsir. Blocked on Hadith.
 * - Triple tap (3x): ONLY active on [TouchExplainKind.HADITH] to show Sharh. Blocked on Quran.
 */
@Composable
fun TouchExplainableText(
    text: String,
    kind: TouchExplainKind,
    selectedRange: IntRange?,
    onWordTapped: (word: String, range: IntRange) -> Unit,
    onDoubleTapQuran: () -> Unit,
    onTripleTapHadith: () -> Unit,
    onBlockedGesture: (String) -> Unit,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = TextStyle(
        fontFamily = AmiriFontFamily,
        fontSize = 23.sp,
        lineHeight = 42.sp
    )
) {
    val scope = rememberCoroutineScope()
    val viewConfig = LocalViewConfiguration.current
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    var pendingTapCount by remember(text, kind) { mutableIntStateOf(0) }
    var lastTapPosition by remember(text, kind) { mutableStateOf(Offset.Zero) }
    var dispatchJob by remember(text, kind) { mutableStateOf<Job?>(null) }

    val highlightBg = MaterialTheme.colorScheme.secondaryContainer
    val highlightText = MaterialTheme.colorScheme.onSecondaryContainer

    val annotatedText: AnnotatedString = remember(text, selectedRange, highlightBg, highlightText) {
        buildAnnotatedString {
            append(text)
            if (selectedRange != null &&
                selectedRange.first >= 0 &&
                selectedRange.last < text.length
            ) {
                addStyle(
                    style = SpanStyle(
                        background = highlightBg,
                        color = highlightText,
                        fontWeight = FontWeight.Bold
                    ),
                    start = selectedRange.first,
                    end = selectedRange.last + 1
                )
            }
        }
    }

    Column(modifier = modifier) {
        Text(
            text = annotatedText,
            style = textStyle.copy(color = MaterialTheme.colorScheme.onSurface),
            textAlign = TextAlign.Start,
            onTextLayout = { textLayoutResult = it },
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(text, kind) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val up = waitForUpOrCancellation() ?: return@awaitEachGesture
                        val moved = abs(up.position.x - down.position.x) > viewConfig.touchSlop ||
                            abs(up.position.y - down.position.y) > viewConfig.touchSlop
                        if (moved) return@awaitEachGesture

                        pendingTapCount += 1
                        lastTapPosition = up.position
                        val currentCount = pendingTapCount

                        dispatchJob?.cancel()
                        dispatchJob = scope.launch {
                            delay(310L)
                            pendingTapCount = 0
                            when (kind) {
                                TouchExplainKind.QURAN -> when (currentCount) {
                                    1 -> {
                                        val layout = textLayoutResult ?: return@launch
                                        val offset = layout.getOffsetForPosition(lastTapPosition)
                                        val range = extractWordRangeAtOffset(text, offset)
                                        if (range != null) {
                                            val word = text.substring(range.first, range.last + 1)
                                            onWordTapped(word, range)
                                        }
                                    }
                                    2 -> onDoubleTapQuran()
                                    else -> {
                                        // 3+ taps strictly ignored on Quran verses per spec
                                        onBlockedGesture("الضغط ٣ مرات لا يعمل على الآية القرآنية — اضغط مرتين للتفسير")
                                    }
                                }
                                TouchExplainKind.HADITH -> when (currentCount) {
                                    1 -> {
                                        val layout = textLayoutResult ?: return@launch
                                        val offset = layout.getOffsetForPosition(lastTapPosition)
                                        val range = extractWordRangeAtOffset(text, offset)
                                        if (range != null) {
                                            val word = text.substring(range.first, range.last + 1)
                                            onWordTapped(word, range)
                                        }
                                    }
                                    2 -> {
                                        // 2 taps strictly ignored on Hadith per spec
                                        onBlockedGesture("الضغط مرتين لا يعمل على الحديث — اضغط ٣ مرات لعرض الشرح")
                                    }
                                    3 -> onTripleTapHadith()
                                    else -> Unit
                                }
                            }
                        }
                    }
                }
        )

        AnimatedVisibility(visible = pendingTapCount > 0) {
            Row(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.background)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp))
                    .padding(horizontal = 10.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                repeat(pendingTapCount.coerceAtMost(3)) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary)
                    )
                }
                Text(
                    text = when {
                        kind == TouchExplainKind.QURAN && pendingTapCount == 1 -> "كلمة (١)"
                        kind == TouchExplainKind.QURAN && pendingTapCount == 2 -> "تفسير الآية (٢)"
                        kind == TouchExplainKind.QURAN && pendingTapCount >= 3 -> "غير مفعّل للآيات (٣)"
                        kind == TouchExplainKind.HADITH && pendingTapCount == 1 -> "كلمة (١)"
                        kind == TouchExplainKind.HADITH && pendingTapCount == 2 -> "غير مفعّل للحديث (٢)"
                        else -> "شرح الحديث (٣)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

data class MushafAyahEntry(
    val ayahNumber: Int,
    val text: String
)

fun toArabicIndicDigits(number: Int): String {
    val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
    return number.toString().map { ch ->
        if (ch.isDigit()) arabicDigits[ch - '0'] else ch
    }.joinToString("")
}

/**
 * Renders multiple Quranic Ayahs together in a continuous, unbroken Mushaf flow
 * with inline golden Ayah ornaments ﴿١﴾ ﴿٢﴾ ...
 * - 1 tap: explains the tapped word
 * - 2 taps: opens Tafsir for the tapped Ayah
 * - 3+ taps: strictly ignored on Quran verses
 */
@Composable
fun MushafContinuousText(
    ayahs: List<MushafAyahEntry>,
    selectedWordRange: IntRange?,
    highlightedAyahNumber: Int?,
    onWordTapped: (ayahNumber: Int, word: String, rangeInBlock: IntRange) -> Unit,
    onDoubleTapAyah: (ayahNumber: Int) -> Unit,
    onBlockedGesture: (String) -> Unit,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = TextStyle(
        fontFamily = AmiriFontFamily,
        fontSize = 24.sp,
        lineHeight = 46.sp
    )
) {
    val scope = rememberCoroutineScope()
    val viewConfig = LocalViewConfiguration.current
    var textLayoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }

    var pendingTapCount by remember(ayahs) { mutableIntStateOf(0) }
    var lastTapPosition by remember(ayahs) { mutableStateOf(Offset.Zero) }
    var dispatchJob by remember(ayahs) { mutableStateOf<Job?>(null) }

    val highlightWordBg = MaterialTheme.colorScheme.secondaryContainer
    val highlightWordText = MaterialTheme.colorScheme.onSecondaryContainer
    val highlightAyahBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    val markerColor = MaterialTheme.colorScheme.secondary
    val baseColor = MaterialTheme.colorScheme.onSurface

    val built = remember(
        ayahs,
        selectedWordRange,
        highlightedAyahNumber,
        highlightWordBg,
        highlightWordText,
        highlightAyahBg,
        markerColor,
        baseColor
    ) {
        val ranges = mutableListOf<Pair<Int, IntRange>>()
        val annotated = buildAnnotatedString {
            ayahs.forEachIndexed { index, entry ->
                val ayahStart = length
                append(entry.text)
                val ayahEnd = length - 1
                if (ayahEnd >= ayahStart) {
                    ranges.add(entry.ayahNumber to (ayahStart..ayahEnd))
                }

                if (highlightedAyahNumber == entry.ayahNumber && ayahEnd >= ayahStart) {
                    addStyle(
                        style = SpanStyle(background = highlightAyahBg),
                        start = ayahStart,
                        end = ayahEnd + 1
                    )
                }

                val markerStart = length
                val marker = " ﴿${toArabicIndicDigits(entry.ayahNumber)}﴾"
                append(marker)
                addStyle(
                    style = SpanStyle(
                        color = markerColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    ),
                    start = markerStart,
                    end = length
                )
                if (index < ayahs.lastIndex) {
                    append(" ")
                }
            }

            if (selectedWordRange != null &&
                selectedWordRange.first >= 0 &&
                selectedWordRange.last < length
            ) {
                addStyle(
                    style = SpanStyle(
                        background = highlightWordBg,
                        color = highlightWordText,
                        fontWeight = FontWeight.Bold
                    ),
                    start = selectedWordRange.first,
                    end = selectedWordRange.last + 1
                )
            }
        }
        annotated to ranges
    }

    val annotatedText = built.first
    val ayahRanges = built.second
    val fullPlainText = annotatedText.text

    Column(modifier = modifier) {
        Text(
            text = annotatedText,
            style = textStyle.copy(color = baseColor),
            textAlign = TextAlign.Justify,
            onTextLayout = { textLayoutResult = it },
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(fullPlainText) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val up = waitForUpOrCancellation() ?: return@awaitEachGesture
                        val moved = abs(up.position.x - down.position.x) > viewConfig.touchSlop ||
                            abs(up.position.y - down.position.y) > viewConfig.touchSlop
                        if (moved) return@awaitEachGesture

                        pendingTapCount += 1
                        lastTapPosition = up.position
                        val currentCount = pendingTapCount

                        dispatchJob?.cancel()
                        dispatchJob = scope.launch {
                            delay(310L)
                            pendingTapCount = 0
                            val layout = textLayoutResult ?: return@launch
                            val offset = layout.getOffsetForPosition(lastTapPosition)
                            val hitAyah = ayahRanges.firstOrNull { offset in it.second }?.first
                                ?: ayahRanges.minByOrNull { (_, range) ->
                                    when {
                                        offset < range.first -> range.first - offset
                                        offset > range.last -> offset - range.last
                                        else -> 0
                                    }
                                }?.first

                            when (currentCount) {
                                1 -> {
                                    val range = extractWordRangeAtOffset(fullPlainText, offset)
                                    if (range != null && hitAyah != null) {
                                        val word = fullPlainText.substring(range.first, range.last + 1)
                                        if (!word.contains("﴿") && !word.contains("﴾")) {
                                            onWordTapped(hitAyah, word, range)
                                        }
                                    }
                                }
                                2 -> {
                                    if (hitAyah != null) {
                                        onDoubleTapAyah(hitAyah)
                                    }
                                }
                                else -> {
                                    onBlockedGesture("الضغط ٣ مرات لا يعمل على الآية القرآنية — اضغط مرتين للتفسير")
                                }
                            }
                        }
                    }
                }
        )

        AnimatedVisibility(visible = pendingTapCount > 0) {
            Row(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.background)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp))
                    .padding(horizontal = 10.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                repeat(pendingTapCount.coerceAtMost(3)) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondary)
                    )
                }
                Text(
                    text = when {
                        pendingTapCount == 1 -> "شرح الكلمة (١)"
                        pendingTapCount == 2 -> "تفسير الآية (٢)"
                        else -> "غير مفعّل للآيات (٣)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

@Composable
fun WordExplanationBanner(
    explanation: WordExplanation?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = explanation != null,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        if (explanation != null) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .testTag("word_explanation_card"),
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(
                    containerColor = androidx.compose.ui.graphics.Color.Transparent
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TouchApp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "معنى كلمة: ${explanation.word}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "إغلاق شرح الكلمة",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = explanation.meaning,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "${explanation.rootOrNote} • ${explanation.source}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun ScholarlyPanel(
    visible: Boolean,
    title: String,
    sourceLabel: String,
    bodyText: String,
    isBookmarked: Boolean,
    onToggleBookmark: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline,
                    shape = RoundedCornerShape(8.dp)
                ),
            shape = RoundedCornerShape(8.dp),
            color = com.example.ui.theme.XSubtleSurface
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = sourceLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onToggleBookmark) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = if (isBookmarked) "إزالة من المحفوظات" else "حفظ في المحفوظات",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        IconButton(onClick = onClose) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "إغلاق",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                Text(
                    text = bodyText,
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 24.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun GestureGuideStrip(
    mode: TouchExplainKind,
    feedbackNotice: String?,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp)),
        shape = RoundedCornerShape(8.dp),
        color = com.example.ui.theme.XBlack
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (mode == TouchExplainKind.QURAN) {
                        "ضغطة على الكلمة: معناها • ضغطتان على الآية: التفسير (٣ ضغطات معطّلة)"
                    } else {
                        "ضغطة على الكلمة: معناها • ٣ ضغطات على الحديث: الشرح (ضغطتان معطّلة)"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AnimatedVisibility(visible = feedbackNotice != null) {
                Text(
                    text = feedbackNotice.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}
