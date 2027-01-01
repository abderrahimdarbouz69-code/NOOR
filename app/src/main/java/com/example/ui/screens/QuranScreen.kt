package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.QuranAudioState
import com.example.data.local.QuranDisplayMode
import com.example.data.local.QuranReaderTheme
import com.example.data.local.QuranReciter
import com.example.data.local.QuranSearchHit
import com.example.domain.LocalAppLanguage
import com.example.domain.NourStrings
import com.example.model.BookmarkType
import com.example.model.QuranAyah
import com.example.model.QuranReadingRoom
import com.example.model.SurahSummary
import com.example.model.TafsirScholar
import com.example.model.UiState
import com.example.model.UserBookmark
import com.example.model.WordExplanation
import com.example.ui.components.MushafGroupedPageCard
import com.example.ui.components.MushafPagesViewer
import com.example.ui.components.QuranAudioPlayerBar
import com.example.ui.components.QuranAyahCard
import com.example.ui.components.QuranReaderSettingsSheet
import com.example.ui.components.SurahIndexModalSheet
import com.example.ui.components.TafsirFullPageScreen
import com.example.ui.components.XButtonDefaults
import com.example.ui.components.groupAyahsIntoMushafPages
import com.example.ui.components.paletteForQuranTheme
import com.example.ui.components.toArabicIndicDigits
import com.example.ui.components.xFilterChipBorder
import com.example.ui.components.xFilterChipColors
import com.example.ui.components.xTextFieldColors
import com.example.ui.theme.AmiriFontFamily
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@OptIn(FlowPreview::class)
@Composable
fun QuranScreen(
    allSurahs: List<SurahSummary>,
    selectedSurah: SurahSummary,
    selectedScholar: TafsirScholar,
    ayahsState: UiState<List<QuranAyah>>,
    bookmarks: List<UserBookmark>,
    currentUserId: String,
    quranRoomsState: UiState<List<QuranReadingRoom>>,
    onSelectSurah: (Int) -> Unit,
    onSelectScholar: (TafsirScholar) -> Unit,
    onExplainWord: (String) -> WordExplanation,
    onToggleBookmark: (BookmarkType, String, String, String, String) -> Unit,
    onCreateRoom: (String, SurahSummary, String, () -> Unit) -> Unit,
    onJoinRoom: (QuranReadingRoom, (Int) -> Unit) -> Unit,
    onCompleteRoom: (String) -> Unit,
    onExitReader: () -> Unit = {},
    lastReadSurah: Int = 1,
    lastReadAyah: Int = 1,
    onSaveLastReadPosition: (surahNumber: Int, ayahNumber: Int) -> Unit = { _, _ -> },
    readerFontSizeSp: Float = 26f,
    readerLineHeightMult: Float = 1.95f,
    readerTheme: QuranReaderTheme = QuranReaderTheme.AMOLED_NIGHT,
    displayMode: QuranDisplayMode = QuranDisplayMode.GROUPED_MUSHAF,
    onChangeDisplayMode: (QuranDisplayMode) -> Unit = {},
    onSaveReaderStyle: (fontSizeSp: Float?, lineHeightMult: Float?, theme: QuranReaderTheme?) -> Unit = { _, _, _ -> },
    audioState: QuranAudioState? = null,
    onAudioPlayPause: () -> Unit = {},
    onAudioSeek: (Int) -> Unit = {},
    onAudioSelectReciter: (QuranReciter) -> Unit = {},
    onAudioSelectSpeed: (Float) -> Unit = {},
    onAudioDownloadOffline: () -> Unit = {},
    onAudioDeleteOffline: () -> Unit = {},
    translationEdition: String = "",
    translationsMap: Map<Int, String> = emptyMap(),
    onSelectTranslation: (String) -> Unit = {},
    dailyQuranGoal: Int = 20,
    versesReadToday: Int = 0,
    onMarkGoalProgress: (Int) -> Unit = {},
    onGetPageAndJuz: (Int, Int) -> Pair<Int, Int>? = { _, _ -> null },
    onSearchAllQuran: suspend (String) -> List<QuranSearchHit> = { emptyList() },
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val lang = LocalAppLanguage.current
    val palette = remember(readerTheme) { paletteForQuranTheme(readerTheme) }

    var showReadingRooms by remember { mutableStateOf(false) }
    var showSurahIndexSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showAudioBar by remember { mutableStateOf(false) }
    var showSearchBar by remember { mutableStateOf(false) }
    var globalSearchMode by remember { mutableStateOf(false) }
    var globalSearchHits by remember { mutableStateOf<List<QuranSearchHit>>(emptyList()) }
    var isGlobalSearching by remember { mutableStateOf(false) }
    var verseSearchQuery by remember(selectedSurah.number) { mutableStateOf("") }

    // Cache last successfully loaded ayahs for the SAME surah so switching Tafsir scholars
    // never unmounts the LazyColumn or loses scroll position (even in Surah Al-Baqarah!).
    var cachedSurahNumber by remember { mutableIntStateOf(selectedSurah.number) }
    var cachedAyahs by remember { mutableStateOf<List<QuranAyah>>(emptyList()) }
    LaunchedEffect(ayahsState, selectedSurah.number) {
        if (ayahsState is UiState.Success && ayahsState.data.firstOrNull()?.surahNumber == selectedSurah.number) {
            cachedSurahNumber = selectedSurah.number
            cachedAyahs = ayahsState.data
        }
    }
    val isRefreshingTafsir = ayahsState is UiState.Loading && cachedSurahNumber == selectedSurah.number && cachedAyahs.isNotEmpty()
    val activeAyahs = when {
        ayahsState is UiState.Success && ayahsState.data.firstOrNull()?.surahNumber == selectedSurah.number -> ayahsState.data
        cachedSurahNumber == selectedSurah.number && cachedAyahs.isNotEmpty() -> cachedAyahs
        else -> emptyList()
    }

    // Per-verse inline Tafsir state (supports MULTIPLE verses open simultaneously inside the connected Surah!)
    var openTafsirKeys by remember(selectedSurah.number) { mutableStateOf<Set<String>>(emptySet()) }
    var expandedTafsirKeys by remember(selectedSurah.number) { mutableStateOf<Set<String>>(emptySet()) }
    var wordPickerKeys by remember(selectedSurah.number) { mutableStateOf<Set<String>>(emptySet()) }
    var activeWordSelection by remember(selectedSurah.number) { mutableStateOf<Pair<QuranAyah, WordExplanation>?>(null) }
    var fullTafsirAyahKey by remember(selectedSurah.number) { mutableStateOf<String?>(null) }

    var pendingJumpAyahNumber by remember { mutableStateOf<Int?>(null) }
    var pendingJumpSurahNumber by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(globalSearchMode, verseSearchQuery) {
        if (!globalSearchMode) {
            globalSearchHits = emptyList()
            isGlobalSearching = false
            return@LaunchedEffect
        }
        val trimmed = verseSearchQuery.trim()
        if (trimmed.length < 2) {
            globalSearchHits = emptyList()
            isGlobalSearching = false
            return@LaunchedEffect
        }
        isGlobalSearching = true
        delay(180L)
        globalSearchHits = onSearchAllQuran(trimmed)
        isGlobalSearching = false
    }

    val listState = rememberLazyListState()

    val bookmarkedKeys = remember(bookmarks) {
        bookmarks.filter { it.itemType == BookmarkType.QURAN.firestoreKey }.map { it.refId }.toSet()
    }

    val filteredAyahs = remember(activeAyahs, verseSearchQuery, globalSearchMode) {
        val q = verseSearchQuery.trim()
        if (globalSearchMode || q.isEmpty()) activeAyahs
        else {
            val normQ = com.example.data.seed.QuranScholarlyLibrary.normalizeArabicPhrase(q)
            activeAyahs.filter { ayah ->
                ayah.ayahNumber.toString() == q ||
                    (normQ.isNotEmpty() && com.example.data.seed.QuranScholarlyLibrary.normalizeArabicPhrase(ayah.text).contains(normQ))
            }
        }
    }

    val groupedPages = remember(filteredAyahs) {
        groupAyahsIntoMushafPages(filteredAyahs)
    }

    val showBismillahBanner = selectedSurah.number != 1 && selectedSurah.number != 9 && (globalSearchMode || verseSearchQuery.isBlank())
    val headerItemsCount = 1 + (if (showBismillahBanner) 1 else 0) // 1 for top meta/progress card

    val currentVisibleAyahNumber by remember(groupedPages, filteredAyahs, displayMode, headerItemsCount) {
        derivedStateOf {
            when (displayMode) {
                QuranDisplayMode.GROUPED_MUSHAF -> {
                    if (groupedPages.isEmpty()) 1
                    else {
                        val pageIdx = (listState.firstVisibleItemIndex - headerItemsCount)
                            .coerceIn(0, groupedPages.lastIndex)
                        groupedPages[pageIdx].ayahs.firstOrNull()?.ayahNumber ?: 1
                    }
                }
                QuranDisplayMode.VERSE_BY_VERSE -> {
                    if (filteredAyahs.isEmpty()) 1
                    else {
                        val verseIdx = (listState.firstVisibleItemIndex - headerItemsCount)
                            .coerceIn(0, filteredAyahs.lastIndex)
                        filteredAyahs[verseIdx].ayahNumber
                    }
                }
                QuranDisplayMode.MUSHAF_PAGES -> 1
            }
        }
    }

    // Automatically persist reading position (debounced so scrolling stays silky-smooth)
    LaunchedEffect(listState, selectedSurah.number, verseSearchQuery, activeAyahs.size, displayMode) {
        if (displayMode == QuranDisplayMode.MUSHAF_PAGES || activeAyahs.isEmpty() || verseSearchQuery.isNotBlank()) return@LaunchedEffect
        snapshotFlow { currentVisibleAyahNumber }
            .distinctUntilChanged()
            .debounce(1500L)
            .collect { visibleAyah ->
                onSaveLastReadPosition(selectedSurah.number, visibleAyah)
            }
    }

    // Handle pending jump-to-verse (from Resume, Surah Index sheet, global search, or switching reading mode)
    LaunchedEffect(pendingJumpAyahNumber, pendingJumpSurahNumber, displayMode, groupedPages.size, filteredAyahs.size, selectedSurah.number, activeAyahs) {
        val targetAyah = pendingJumpAyahNumber ?: return@LaunchedEffect
        val targetSurah = pendingJumpSurahNumber
        if (targetSurah != null && (selectedSurah.number != targetSurah || activeAyahs.firstOrNull()?.surahNumber != targetSurah)) {
            return@LaunchedEffect
        }
        when (displayMode) {
            QuranDisplayMode.GROUPED_MUSHAF -> {
                if (groupedPages.isNotEmpty()) {
                    val pageIdx = groupedPages.indexOfFirst { page ->
                        page.ayahs.any { it.ayahNumber == targetAyah }
                    }
                    if (pageIdx >= 0) {
                        listState.scrollToItem(pageIdx + headerItemsCount)
                        pendingJumpAyahNumber = null
                        pendingJumpSurahNumber = null
                    }
                }
            }
            QuranDisplayMode.VERSE_BY_VERSE -> {
                if (filteredAyahs.isNotEmpty()) {
                    val verseIdx = filteredAyahs.indexOfFirst { it.ayahNumber == targetAyah }
                    if (verseIdx >= 0) {
                        listState.scrollToItem(verseIdx + headerItemsCount)
                        pendingJumpAyahNumber = null
                        pendingJumpSurahNumber = null
                    }
                }
            }
            QuranDisplayMode.MUSHAF_PAGES -> {
                pendingJumpAyahNumber = null
                pendingJumpSurahNumber = null
            }
        }
    }

    // Dedicated Full-Page Tafsir Screen when opened for a verse
    val fullTafsirIndex = remember(fullTafsirAyahKey, activeAyahs) {
        fullTafsirAyahKey?.let { key -> activeAyahs.indexOfFirst { it.referenceKey == key } } ?: -1
    }
    if (fullTafsirIndex >= 0 && fullTafsirIndex < activeAyahs.size) {
        val targetAyah = activeAyahs[fullTafsirIndex]
        val refKey = targetAyah.referenceKey
        TafsirFullPageScreen(
            surahName = selectedSurah.arabicName,
            ayah = targetAyah,
            allAyahsCount = activeAyahs.size,
            selectedScholar = selectedScholar,
            isBookmarked = refKey in bookmarkedKeys,
            translationEdition = translationEdition,
            translationText = translationsMap[targetAyah.ayahNumber],
            fontSizeSp = readerFontSizeSp,
            lineHeightMult = readerLineHeightMult,
            palette = palette,
            onSelectScholar = onSelectScholar,
            onExplainWord = onExplainWord,
            onToggleBookmark = {
                val scholarTafsir = targetAyah.tafsirs[selectedScholar]
                    ?: targetAyah.tafsirs.values.firstOrNull()
                onToggleBookmark(
                    BookmarkType.QURAN,
                    refKey,
                    "سورة ${selectedSurah.arabicName} — آية ${toArabicIndicDigits(targetAyah.ayahNumber)}",
                    targetAyah.text,
                    scholarTafsir?.sourceBook ?: selectedScholar.arabicName
                )
            },
            onNavigatePrevAyah = if (fullTafsirIndex > 0) {
                { fullTafsirAyahKey = activeAyahs[fullTafsirIndex - 1].referenceKey }
            } else null,
            onNavigateNextAyah = if (fullTafsirIndex < activeAyahs.lastIndex) {
                { fullTafsirAyahKey = activeAyahs[fullTafsirIndex + 1].referenceKey }
            } else null,
            onClose = { fullTafsirAyahKey = null },
            modifier = modifier
        )
        return
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        color = palette.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Dedicated Compact Full-Screen Reader Top Bar
            Surface(
                color = palette.surface,
                tonalElevation = 0.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = {
                                    if (showReadingRooms) showReadingRooms = false else onExitReader()
                                },
                                modifier = Modifier.testTag("quran_reader_back_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = if (showReadingRooms) "العودة للمصحف" else "العودة للتطبيق",
                                    tint = palette.primaryText
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showSurahIndexSheet = true }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                    .testTag("quran_header_surah_picker")
                            ) {
                                Text(
                                    text = if (showReadingRooms) "غرف قراءة القرآن" else "سورة ${selectedSurah.arabicName}",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontFamily = AmiriFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!showReadingRooms) {
                                    val pageJuz = remember(selectedSurah.number, currentVisibleAyahNumber) {
                                        onGetPageAndJuz(selectedSurah.number, currentVisibleAyahNumber)
                                    }
                                    val subtitle = buildString {
                                        append("${selectedSurah.number} • ${selectedSurah.revelationTypeArabic} • ${selectedSurah.ayahCount} آية")
                                        if (pageJuz != null) {
                                            append(" • ${NourStrings.mushafPageJuzLabel(pageJuz.first, pageJuz.second, lang)}")
                                        }
                                    }
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.gold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (!showReadingRooms) {
                                if (activeAyahs.isNotEmpty()) {
                                    IconButton(
                                        onClick = {
                                            val target = activeWordSelection?.first
                                                ?: activeAyahs.firstOrNull { it.ayahNumber == currentVisibleAyahNumber }
                                                ?: activeAyahs.first()
                                            fullTafsirAyahKey = target.referenceKey
                                        },
                                        modifier = Modifier.testTag("quran_open_full_tafsir_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.MenuBook,
                                            contentDescription = "صفحة التفسير الكاملة",
                                            tint = palette.accent
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { showSearchBar = !showSearchBar },
                                    modifier = Modifier.testTag("quran_toggle_search_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = "بحث في الآيات",
                                        tint = if (showSearchBar) palette.accent else palette.secondaryText
                                    )
                                }
                                if (audioState != null) {
                                    IconButton(
                                        onClick = { showAudioBar = !showAudioBar },
                                        modifier = Modifier.testTag("quran_toggle_audio_bar")
                                    ) {
                                        Icon(
                                            imageVector = if (audioState.isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.PlayArrow,
                                            contentDescription = "الاستماع للتلاوة",
                                            tint = if (audioState.isPlaying || showAudioBar) palette.accent else palette.secondaryText
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { showSurahIndexSheet = true },
                                    modifier = Modifier.testTag("quran_surah_index_toggle")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.FormatListBulleted,
                                        contentDescription = "فهرس السور (١١٤)",
                                        tint = palette.gold
                                    )
                                }
                                IconButton(
                                    onClick = { showSettingsSheet = true },
                                    modifier = Modifier.testTag("quran_reader_settings_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = "إعدادات القراءة",
                                        tint = palette.secondaryText
                                    )
                                }
                            }
                            IconButton(
                                onClick = { showReadingRooms = !showReadingRooms },
                                modifier = Modifier.testTag("quran_tab_rooms")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Groups,
                                    contentDescription = "غرف القراءة",
                                    tint = if (showReadingRooms) palette.accent else palette.secondaryText
                                )
                            }
                        }
                    }

                    // Live Reading Progress Bar across the Surah
                    if (!showReadingRooms) {
                        val progressFraction = (currentVisibleAyahNumber.toFloat() / selectedSurah.ayahCount.coerceAtLeast(1)).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { progressFraction },
                            modifier = Modifier.fillMaxWidth().height(if (isRefreshingTafsir) 3.dp else 2.5.dp),
                            color = if (isRefreshingTafsir) palette.gold else palette.accent,
                            trackColor = palette.divider
                        )
                    }

                    AnimatedVisibility(visible = !showReadingRooms && showSearchBar) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                FilterChip(
                                    selected = !globalSearchMode,
                                    onClick = { globalSearchMode = false },
                                    label = { Text(NourStrings.searchScopeSurah(lang)) },
                                    colors = xFilterChipColors(),
                                    border = xFilterChipBorder(enabled = true, selected = !globalSearchMode),
                                    modifier = Modifier.testTag("quran_search_scope_surah")
                                )
                                FilterChip(
                                    selected = globalSearchMode,
                                    onClick = { globalSearchMode = true },
                                    label = { Text(NourStrings.searchScopeAllQuran(lang)) },
                                    colors = xFilterChipColors(),
                                    border = xFilterChipBorder(enabled = true, selected = globalSearchMode),
                                    modifier = Modifier.testTag("quran_search_scope_all")
                                )
                            }
                            OutlinedTextField(
                                value = verseSearchQuery,
                                onValueChange = { verseSearchQuery = it },
                                placeholder = {
                                    Text(
                                        if (globalSearchMode) NourStrings.globalQuranSearchHint(lang)
                                        else "ابحث في آيات سورة ${selectedSurah.arabicName} أو أدخل رقم آية..."
                                    )
                                },
                                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (verseSearchQuery.isNotEmpty()) {
                                        IconButton(onClick = { verseSearchQuery = "" }) {
                                            Icon(Icons.Rounded.Close, contentDescription = "مسح البحث")
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                colors = xTextFieldColors(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quran_verse_search_input")
                            )
                            if (globalSearchMode && verseSearchQuery.trim().length >= 2) {
                                when {
                                    isGlobalSearching -> {
                                        LinearProgressIndicator(
                                            modifier = Modifier.fillMaxWidth().height(2.dp),
                                            color = palette.accent,
                                            trackColor = palette.divider
                                        )
                                    }
                                    globalSearchHits.isEmpty() -> {
                                        Text(
                                            text = NourStrings.noMatchingResults(lang),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.secondaryText,
                                            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp)
                                        )
                                    }
                                    else -> {
                                        Surface(
                                            color = palette.surface,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .border(1.dp, palette.divider, RoundedCornerShape(10.dp))
                                                .testTag("quran_global_search_results")
                                        ) {
                                            LazyColumn(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(max = 220.dp)
                                            ) {
                                                items(
                                                    items = globalSearchHits,
                                                    key = { "${it.surahNumber}:${it.ayahNumber}" }
                                                ) { hit ->
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clickable {
                                                                pendingJumpSurahNumber = hit.surahNumber
                                                                pendingJumpAyahNumber = hit.ayahNumber
                                                                if (hit.surahNumber != selectedSurah.number) {
                                                                    onSelectSurah(hit.surahNumber)
                                                                }
                                                                onSaveLastReadPosition(hit.surahNumber, hit.ayahNumber)
                                                                showSearchBar = false
                                                                globalSearchMode = false
                                                                verseSearchQuery = ""
                                                            }
                                                            .padding(horizontal = 12.dp, vertical = 10.dp)
                                                    ) {
                                                        val metaLine = buildString {
                                                            append("سورة ${hit.surahName} • آية ${hit.ayahNumber}")
                                                            if (hit.page != null && hit.juz != null) {
                                                                append(" • ${NourStrings.mushafPageJuzLabel(hit.page, hit.juz, lang)}")
                                                            }
                                                        }
                                                        Text(
                                                            text = metaLine,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = palette.gold,
                                                            fontWeight = FontWeight.SemiBold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = hit.text,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontFamily = AmiriFontFamily,
                                                            color = palette.primaryText,
                                                            maxLines = 2,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                    HorizontalDivider(thickness = 0.5.dp, color = palette.divider)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = !showReadingRooms && audioState != null && (showAudioBar || audioState.isPlaying || audioState.isDownloading)) {
                        if (audioState != null) {
                            Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                QuranAudioPlayerBar(
                                    audioState = audioState,
                                    surahNumber = selectedSurah.number,
                                    surahName = selectedSurah.arabicName,
                                    onPlayOrPause = onAudioPlayPause,
                                    onSeek = onAudioSeek,
                                    onSelectReciter = onAudioSelectReciter,
                                    onSelectSpeed = onAudioSelectSpeed,
                                    onDownloadOffline = onAudioDownloadOffline,
                                    onDeleteOffline = onAudioDeleteOffline
                                )
                            }
                        }
                    }
                }
            }

            if (showReadingRooms) {
                QuranReadingRoomsPanel(
                    currentUserId = currentUserId,
                    allSurahs = allSurahs,
                    roomsState = quranRoomsState,
                    onCreateRoom = onCreateRoom,
                    onJoinRoom = { room ->
                        onJoinRoom(room) { _ ->
                            showReadingRooms = false
                        }
                    },
                    onCompleteRoom = onCompleteRoom
                )
                return@Column
            }

            if (displayMode == QuranDisplayMode.MUSHAF_PAGES) {
                val startPage = remember(selectedSurah.number, lastReadSurah, lastReadAyah) {
                    val anchorAyah = if (selectedSurah.number == lastReadSurah) lastReadAyah else 1
                    onGetPageAndJuz(selectedSurah.number, anchorAyah)?.first ?: 1
                }
                MushafPagesViewer(
                    initialPage = startPage,
                    allSurahs = allSurahs,
                    palette = palette,
                    displayMode = displayMode,
                    onChangeDisplayMode = onChangeDisplayMode,
                    onPageChanged = { _, surahNum, ayahNum ->
                        onSaveLastReadPosition(surahNum, ayahNum)
                    },
                    modifier = Modifier.weight(1f).fillMaxWidth()
                )
                return@Column
            }

            // Main Reading Surface: Individual Selectable Ayahs with Inline Tafsir Below Each Verse
            when {
                activeAyahs.isEmpty() && ayahsState is UiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator(color = palette.accent)
                            Text(
                                text = "جاري تحميل سورة ${selectedSurah.arabicName} والتفسير المعتمد...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.secondaryText
                            )
                        }
                    }
                }
                activeAyahs.isEmpty() && ayahsState is UiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(ayahsState.message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                            Button(
                                onClick = { onSelectSurah(selectedSurah.number) },
                                shape = XButtonDefaults.shape,
                                colors = XButtonDefaults.primaryColors(),
                                border = XButtonDefaults.primaryBorder()
                            ) {
                                Text("إعادة المحاولة")
                            }
                        }
                    }
                }
                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize().testTag("quran_ayahs_lazy_column"),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Top Meta Card: Resume Banner, Reading Progress, Tafsir Count, Daily Goal
                        item(key = "reader_meta_header") {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = palette.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, palette.divider, RoundedCornerShape(8.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "آية $currentVisibleAyahNumber من ${selectedSurah.ayahCount}  •  ${((currentVisibleAyahNumber * 100) / selectedSurah.ayahCount.coerceAtLeast(1))}%",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.accent
                                        )
                                        Text(
                                            text = selectedScholar.arabicName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.gold
                                        )
                                    }

                                    // Resume button when user has a saved position beyond verse 1
                                    val savedHere = lastReadSurah == selectedSurah.number && lastReadAyah > 1
                                    val savedElsewhere = lastReadSurah != selectedSurah.number && (lastReadSurah > 1 || lastReadAyah > 1)
                                    if (savedHere || savedElsewhere) {
                                        val savedSurahName = allSurahs.firstOrNull { it.number == lastReadSurah }?.arabicName ?: "الفاتحة"
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = palette.surfaceHighlight,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .border(1.dp, palette.divider, RoundedCornerShape(8.dp))
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    if (savedHere) {
                                                        pendingJumpAyahNumber = lastReadAyah
                                                    } else {
                                                        pendingJumpAyahNumber = lastReadAyah
                                                        onSelectSurah(lastReadSurah)
                                                    }
                                                }
                                                .testTag("resume_last_read_banner")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = palette.gold, modifier = Modifier.size(16.dp))
                                                    Text(
                                                        text = "متابعة من سورة $savedSurahName — آية $lastReadAyah",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = palette.primaryText
                                                    )
                                                }
                                                Text("انتقال", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = palette.accent)
                                            }
                                        }
                                    }

                                    // Display Mode Switcher (Grouped Mushaf vs Verse-by-Verse) preserving reading position
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        QuranDisplayMode.entries.forEach { mode ->
                                            val selected = displayMode == mode
                                            FilterChip(
                                                selected = selected,
                                                onClick = {
                                                    if (displayMode != mode) {
                                                        val anchor = currentVisibleAyahNumber
                                                        onChangeDisplayMode(mode)
                                                        pendingJumpAyahNumber = anchor
                                                    }
                                                },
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
                                                modifier = Modifier.testTag("quran_mode_${mode.id}")
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        FilterChip(
                                            selected = false,
                                            onClick = { onMarkGoalProgress(5) },
                                            label = { Text("الورد اليومي: $versesReadToday/$dailyQuranGoal (+5)", style = MaterialTheme.typography.labelSmall) },
                                            shape = RoundedCornerShape(6.dp),
                                            colors = xFilterChipColors(),
                                            border = xFilterChipBorder(selected = false),
                                            modifier = Modifier.testTag("quran_goal_add_5")
                                        )
                                        if (openTafsirKeys.isNotEmpty()) {
                                            FilterChip(
                                                selected = true,
                                                onClick = { openTafsirKeys = emptySet() },
                                                label = { Text("إغلاق التفاسير (${openTafsirKeys.size})", style = MaterialTheme.typography.labelSmall) },
                                                shape = RoundedCornerShape(6.dp),
                                                colors = xFilterChipColors(),
                                                border = xFilterChipBorder(selected = true),
                                                modifier = Modifier.testTag("close_all_tafsirs_btn")
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (displayMode == QuranDisplayMode.GROUPED_MUSHAF) {
                                            "وضع المصحف المتصل — اضغط على كلمة لمعناها، واضغط مرتين على الآية أو رقمها لعرض التفسير مباشرة أسفلها."
                                        } else {
                                            "وضع آية بآية — اختر أي آية لعرض تفسيرها المعتمد، ومعاني كلماتها، وحفظها بسهولة."
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.secondaryText
                                    )
                                }
                            }
                        }

                        // Ornate Bismillah Header (except Al-Fatiha 1 & At-Tawbah 9)
                        if (showBismillahBanner) {
                            item(key = "bismillah_banner") {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = palette.surfaceHighlight,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, palette.divider, RoundedCornerShape(8.dp))
                                ) {
                                    Text(
                                        text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                                        fontFamily = AmiriFontFamily,
                                        fontSize = (readerFontSizeSp * 1.05f).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.gold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 12.dp)
                                    )
                                }
                            }
                        }

                        if (filteredAyahs.isEmpty() && verseSearchQuery.isNotBlank()) {
                            item(key = "no_search_matches") {
                                Text(
                                    text = "لا توجد آيات مطابقة لـ \"${verseSearchQuery.trim()}\" في سورة ${selectedSurah.arabicName}.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.secondaryText,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(24.dp)
                                )
                            }
                        } else if (displayMode == QuranDisplayMode.GROUPED_MUSHAF) {
                            // Continuous connected Mushaf pages (short Surahs in 1 seamless block; long Surahs in smooth 16-verse pages)
                            items(
                                items = groupedPages,
                                key = { page -> "${selectedSurah.number}_page_${page.pageNumber}_${verseSearchQuery}" }
                            ) { page ->
                                MushafGroupedPageCard(
                                    surahName = selectedSurah.arabicName,
                                    page = page,
                                    totalPages = groupedPages.size,
                                    selectedScholar = selectedScholar,
                                    openTafsirKeys = openTafsirKeys,
                                    expandedTafsirKeys = expandedTafsirKeys,
                                    bookmarkedKeys = bookmarkedKeys,
                                    activeWordSelection = activeWordSelection,
                                    translationEdition = translationEdition,
                                    translationsMap = translationsMap,
                                    fontSizeSp = readerFontSizeSp,
                                    lineHeightMult = readerLineHeightMult,
                                    palette = palette,
                                    onWordTapped = { ayah, rawWord ->
                                        activeWordSelection = ayah to onExplainWord(rawWord)
                                    },
                                    onDismissWord = { activeWordSelection = null },
                                    onToggleInlineTafsir = { ayah ->
                                        val refKey = ayah.referenceKey
                                        openTafsirKeys = if (refKey in openTafsirKeys) {
                                            openTafsirKeys - refKey
                                        } else {
                                            openTafsirKeys + refKey
                                        }
                                    },
                                    onToggleTafsirExpand = { refKey ->
                                        expandedTafsirKeys = if (refKey in expandedTafsirKeys) {
                                            expandedTafsirKeys - refKey
                                        } else {
                                            expandedTafsirKeys + refKey
                                        }
                                    },
                                    onCloseInlineTafsir = { refKey ->
                                        openTafsirKeys = openTafsirKeys - refKey
                                    },
                                    onOpenFullTafsirPage = { ayah ->
                                        fullTafsirAyahKey = ayah.referenceKey
                                    },
                                    onSelectScholar = onSelectScholar,
                                    onToggleBookmark = { ayah ->
                                        val refKey = ayah.referenceKey
                                        val scholarTafsir = ayah.tafsirs[selectedScholar]
                                            ?: ayah.tafsirs.values.firstOrNull()
                                        onToggleBookmark(
                                            BookmarkType.QURAN,
                                            refKey,
                                            "سورة ${selectedSurah.arabicName} — آية ${toArabicIndicDigits(ayah.ayahNumber)}",
                                            ayah.text,
                                            scholarTafsir?.sourceBook ?: selectedScholar.arabicName
                                        )
                                    }
                                )
                            }
                        } else {
                            // Verse-by-Verse organized mode with inline Tafsir immediately underneath each verse
                            items(
                                items = filteredAyahs,
                                key = { ayah -> "${selectedSurah.number}_ayah_${ayah.ayahNumber}_${verseSearchQuery}" }
                            ) { ayah ->
                                val refKey = ayah.referenceKey
                                QuranAyahCard(
                                    ayah = ayah,
                                    surahName = selectedSurah.arabicName,
                                    selectedScholar = selectedScholar,
                                    isTafsirOpen = refKey in openTafsirKeys,
                                    isTafsirExpanded = refKey in expandedTafsirKeys,
                                    isBookmarked = refKey in bookmarkedKeys,
                                    showWordPicker = refKey in wordPickerKeys,
                                    activeWordExplanation = activeWordSelection?.takeIf { it.first.referenceKey == refKey }?.second,
                                    translationEdition = translationEdition,
                                    translationText = translationsMap[ayah.ayahNumber],
                                    fontSizeSp = readerFontSizeSp,
                                    lineHeightMult = readerLineHeightMult,
                                    palette = palette,
                                    onToggleTafsir = {
                                        openTafsirKeys = if (refKey in openTafsirKeys) {
                                            openTafsirKeys - refKey
                                        } else {
                                            openTafsirKeys + refKey
                                        }
                                    },
                                    onToggleTafsirExpand = {
                                        expandedTafsirKeys = if (refKey in expandedTafsirKeys) {
                                            expandedTafsirKeys - refKey
                                        } else {
                                            expandedTafsirKeys + refKey
                                        }
                                    },
                                    onCloseTafsir = {
                                        openTafsirKeys = openTafsirKeys - refKey
                                    },
                                    onSelectScholar = onSelectScholar,
                                    onToggleWordPicker = {
                                        wordPickerKeys = if (refKey in wordPickerKeys) {
                                            wordPickerKeys - refKey
                                        } else {
                                            wordPickerKeys + refKey
                                        }
                                    },
                                    onExplainWord = { word ->
                                        activeWordSelection = ayah to onExplainWord(word)
                                    },
                                    onDismissWord = {
                                        if (activeWordSelection?.first?.referenceKey == refKey) {
                                            activeWordSelection = null
                                        }
                                    },
                                    onToggleBookmark = {
                                        val scholarTafsir = ayah.tafsirs[selectedScholar]
                                            ?: ayah.tafsirs.values.firstOrNull()
                                        onToggleBookmark(
                                            BookmarkType.QURAN,
                                            refKey,
                                            "سورة ${selectedSurah.arabicName} — آية ${toArabicIndicDigits(ayah.ayahNumber)}",
                                            ayah.text,
                                            scholarTafsir?.sourceBook ?: selectedScholar.arabicName
                                        )
                                    }
                                )
                            }
                        }

                        // Next / Previous Surah Footer Navigation
                        item(key = "surah_footer_nav") {
                            Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 20.dp)) {
                                HorizontalDivider(color = palette.divider, modifier = Modifier.padding(bottom = 12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (selectedSurah.number > 1) {
                                        val prev = allSurahs.firstOrNull { it.number == selectedSurah.number - 1 }
                                        OutlinedButton(
                                            onClick = {
                                                onSelectSurah(selectedSurah.number - 1)
                                                scope.launch { listState.scrollToItem(0) }
                                            },
                                            shape = XButtonDefaults.shape,
                                            colors = XButtonDefaults.secondaryColors(),
                                            border = XButtonDefaults.secondaryBorder(),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("السابقة: ${prev?.arabicName ?: ""}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                    if (selectedSurah.number < 114) {
                                        val next = allSurahs.firstOrNull { it.number == selectedSurah.number + 1 }
                                        Button(
                                            onClick = {
                                                onSelectSurah(selectedSurah.number + 1)
                                                scope.launch { listState.scrollToItem(0) }
                                            },
                                            shape = XButtonDefaults.shape,
                                            colors = XButtonDefaults.primaryColors(),
                                            border = XButtonDefaults.primaryBorder(),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("التالية: ${next?.arabicName ?: ""}", maxLines = 1, overflow = TextOverflow.Ellipsis)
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

    if (showSurahIndexSheet) {
        SurahIndexModalSheet(
            allSurahs = allSurahs,
            selectedSurah = selectedSurah,
            lastReadSurah = lastReadSurah,
            lastReadAyah = lastReadAyah,
            onSelectSurah = { surahNum ->
                onSelectSurah(surahNum)
                scope.launch { listState.scrollToItem(0) }
            },
            onJumpToVerse = { ayahNum ->
                verseSearchQuery = ""
                pendingJumpAyahNumber = ayahNum
            },
            onResumeLastRead = {
                verseSearchQuery = ""
                pendingJumpAyahNumber = lastReadAyah
                if (lastReadSurah != selectedSurah.number) {
                    onSelectSurah(lastReadSurah)
                }
            },
            onDismiss = { showSurahIndexSheet = false }
        )
    }

    if (showSettingsSheet) {
        QuranReaderSettingsSheet(
            fontSizeSp = readerFontSizeSp,
            lineHeightMult = readerLineHeightMult,
            readerTheme = readerTheme,
            displayMode = displayMode,
            selectedScholar = selectedScholar,
            translationEdition = translationEdition,
            onChangeFontSize = { onSaveReaderStyle(it, null, null) },
            onChangeLineHeight = { onSaveReaderStyle(null, it, null) },
            onChangeReaderTheme = { onSaveReaderStyle(null, null, it) },
            onChangeDisplayMode = { newMode ->
                if (displayMode != newMode) {
                    val anchor = currentVisibleAyahNumber
                    onChangeDisplayMode(newMode)
                    pendingJumpAyahNumber = anchor
                }
            },
            onSelectScholar = onSelectScholar,
            onSelectTranslation = onSelectTranslation,
            onDismiss = { showSettingsSheet = false }
        )
    }
}
