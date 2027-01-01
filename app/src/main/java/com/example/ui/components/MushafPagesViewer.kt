package com.example.ui.components

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.NavigateBefore
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BundledOfflineLibrary
import com.example.data.local.QuranDisplayMode
import com.example.domain.LocalAppLanguage
import com.example.domain.NourStrings
import com.example.model.SurahSummary
import com.example.ui.theme.AmiriFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private object MushafPageBitmapCache {
    private val cache = LruCache<Int, ImageBitmap>(6)

    fun get(page: Int): ImageBitmap? = synchronized(cache) { cache.get(page) }

    fun put(page: Int, bitmap: ImageBitmap) {
        synchronized(cache) { cache.put(page, bitmap) }
    }
}

private suspend fun loadMushafPageBitmap(context: Context, page: Int): ImageBitmap? =
    withContext(Dispatchers.IO) {
        MushafPageBitmapCache.get(page)?.let { return@withContext it }
        runCatching {
            val path = String.format(Locale.US, "mushaf_pages/page_%03d.png", page.coerceIn(1, 604))
            context.assets.open(path).use { stream ->
                val opts = BitmapFactory.Options().apply {
                    inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
                }
                val bmp = BitmapFactory.decodeStream(stream, null, opts) ?: return@use null
                bmp.asImageBitmap().also { MushafPageBitmapCache.put(page, it) }
            }
        }.getOrNull()
    }

/**
 * Full 604-page offline Madinah Mushaf viewer powered by authentic Hafs page PNG assets
 * bundled directly inside the APK. Transparent calligraphy adapts automatically to Dark,
 * AMOLED, Sepia, and Light reader palettes with pinch/double-tap zoom and RTL swiping.
 */
@Composable
fun MushafPagesViewer(
    initialPage: Int,
    allSurahs: List<SurahSummary>,
    palette: QuranReaderPalette,
    displayMode: QuranDisplayMode,
    onChangeDisplayMode: (QuranDisplayMode) -> Unit,
    onPageChanged: (page: Int, surahNumber: Int, ayahNumber: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val lang = LocalAppLanguage.current
    val library = remember(context) { BundledOfflineLibrary(context) }

    val safeInitialIndex = (initialPage.coerceIn(1, 604) - 1)
    val pagerState = rememberPagerState(initialPage = safeInitialIndex, pageCount = { 604 })
    var currentZoom by remember { mutableFloatStateOf(1f) }
    var sliderValue by remember { mutableFloatStateOf(initialPage.coerceIn(1, 604).toFloat()) }
    var isDraggingSlider by remember { mutableStateOf(false) }

    LaunchedEffect(initialPage) {
        val target = initialPage.coerceIn(1, 604) - 1
        if (pagerState.currentPage != target) {
            pagerState.scrollToPage(target)
        }
    }

    val currentPageNumber = pagerState.currentPage + 1
    val pageMeta = remember(currentPageNumber) { library.getFirstAyahForPage(currentPageNumber) }
    val pageSurahName = remember(pageMeta, allSurahs) {
        val num = pageMeta?.first ?: 1
        allSurahs.firstOrNull { it.number == num }?.arabicName ?: "الفاتحة"
    }

    LaunchedEffect(currentPageNumber) {
        currentZoom = 1f
        if (!isDraggingSlider) {
            sliderValue = currentPageNumber.toFloat()
        }
        val meta = library.getFirstAyahForPage(currentPageNumber)
        if (meta != null) {
            onPageChanged(currentPageNumber, meta.first, meta.second)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .testTag("mushaf_pages_viewer")
    ) {
        // Quick mode strip + live Madinah Mushaf page metadata
        Surface(color = palette.surface, modifier = Modifier.fillMaxWidth()) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    QuranDisplayMode.entries.forEach { mode ->
                        val selected = displayMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { onChangeDisplayMode(mode) },
                            label = {
                                Text(
                                    text = if (mode == QuranDisplayMode.MUSHAF_PAGES) NourStrings.mushafPagesModeLabel(lang) else mode.arabicLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            },
                            shape = RoundedCornerShape(6.dp),
                            colors = xFilterChipColors(),
                            border = xFilterChipBorder(enabled = true, selected = selected),
                            modifier = Modifier.testTag("mushaf_top_mode_${mode.id}")
                        )
                    }
                }
                HorizontalDivider(thickness = 0.5.dp, color = palette.divider)
            }
        }

        // Swipeable 604-page authentic Madinah Mushaf pager (RTL mirrors automatically in Arabic)
        HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            userScrollEnabled = currentZoom <= 1.02f,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .testTag("mushaf_horizontal_pager")
        ) { pageIdx ->
            val pageNumber = pageIdx + 1
            val imageBitmap by produceState<ImageBitmap?>(
                initialValue = MushafPageBitmapCache.get(pageNumber),
                key1 = pageNumber
            ) {
                if (value == null) {
                    value = loadMushafPageBitmap(context, pageNumber)
                }
            }

            var scale by remember(pageNumber) { mutableFloatStateOf(1f) }
            var offset by remember(pageNumber) { mutableStateOf(Offset.Zero) }

            LaunchedEffect(scale) {
                if (pageIdx == pagerState.currentPage) {
                    currentZoom = scale
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(palette.background)
                    .pointerInput(pageNumber) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scale > 1.1f) {
                                    scale = 1f
                                    offset = Offset.Zero
                                } else {
                                    scale = 2.1f
                                }
                            }
                        )
                    }
                    .pointerInput(pageNumber, scale > 1.02f) {
                        if (scale > 1.02f) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val newScale = (scale * zoom).coerceIn(1f, 3f)
                                scale = newScale
                                if (newScale <= 1.02f) {
                                    offset = Offset.Zero
                                } else {
                                    val maxX = (size.width * (newScale - 1f)) / 2f
                                    val maxY = (size.height * (newScale - 1f)) / 2f
                                    offset = Offset(
                                        x = (offset.x + pan.x).coerceIn(-maxX, maxX),
                                        y = (offset.y + pan.y).coerceIn(-maxY, maxY)
                                    )
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                val bmp = imageBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = "صفحة $pageNumber من مصحف المدينة — سورة $pageSurahName",
                        contentScale = ContentScale.Fit,
                        colorFilter = ColorFilter.tint(palette.primaryText, BlendMode.SrcIn),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offset.x,
                                translationY = offset.y
                            )
                    )
                } else {
                    CircularProgressIndicator(
                        color = palette.accent,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }

        // Bottom page indicator & quick slider scrubber (1–604)
        Surface(color = palette.surface, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                HorizontalDivider(thickness = 0.5.dp, color = palette.divider)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "سورة $pageSurahName",
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = AmiriFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(NourStrings.mushafPageCounter(currentPageNumber, 604, lang))
                            pageMeta?.third?.let { juz ->
                                append(" • جزء $juz")
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.gold,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            val prev = (pagerState.currentPage - 1).coerceAtLeast(0)
                            scope.launch { pagerState.animateScrollToPage(prev) }
                        },
                        enabled = pagerState.currentPage > 0,
                        modifier = Modifier.testTag("mushaf_prev_page_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.NavigateBefore,
                            contentDescription = "الصفحة السابقة",
                            tint = if (pagerState.currentPage > 0) palette.primaryText else palette.secondaryText
                        )
                    }
                    Slider(
                        value = sliderValue,
                        onValueChange = {
                            isDraggingSlider = true
                            sliderValue = it
                        },
                        onValueChangeFinished = {
                            isDraggingSlider = false
                            val target = sliderValue.toInt().coerceIn(1, 604) - 1
                            scope.launch { pagerState.scrollToPage(target) }
                        },
                        valueRange = 1f..604f,
                        colors = SliderDefaults.colors(
                            thumbColor = palette.accent,
                            activeTrackColor = palette.accent,
                            inactiveTrackColor = palette.divider
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mushaf_page_slider")
                    )
                    IconButton(
                        onClick = {
                            val next = (pagerState.currentPage + 1).coerceAtMost(603)
                            scope.launch { pagerState.animateScrollToPage(next) }
                        },
                        enabled = pagerState.currentPage < 603,
                        modifier = Modifier.testTag("mushaf_next_page_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.NavigateNext,
                            contentDescription = "الصفحة التالية",
                            tint = if (pagerState.currentPage < 603) palette.primaryText else palette.secondaryText
                        )
                    }
                }
            }
        }
    }
}
