package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.BundledOfflineLibrary
import com.example.data.local.NetworkConnectivityMonitor
import com.example.data.local.NourPreferencesStore
import com.example.data.local.OfflineIslamicCache
import com.example.data.local.QuranAudioManager
import com.example.data.repository.IslamicContentRepository
import com.example.domain.HijriCalendarEngine
import com.example.domain.PrayerTimeCalculator
import com.example.model.HadithCategory
import com.example.model.HadithEntry
import com.example.model.QuranAyah
import com.example.model.TafsirScholar
import com.example.model.UiState
import com.example.ui.components.OfflineModeBanner
import com.example.ui.components.XButtonDefaults
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalNourCosmeticTheme
import kotlinx.coroutines.launch

/**
 * Allows users to read the Quran, Tafsir, Hadith, Adhkar, Prayer Times, Qibla, Hijri Calendar,
 * and Tajweed/Islamic lessons completely offline without requiring a login first.
 * Tapping "تسجيل الدخول" returns to Google Sign-In for cloud sync, messaging, and community.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflineReaderShell(
    preferencesStore: NourPreferencesStore,
    onRequestSignIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val localSettings by preferencesStore.settingsFlow.collectAsStateWithLifecycle()
    val connectivityMonitor = remember(context) { NetworkConnectivityMonitor(context) }
    val isOnline by connectivityMonitor.isOnline.collectAsStateWithLifecycle()
    val offlineCache = remember(context) { OfflineIslamicCache(context) }
    val bundledLibrary = remember(context) { BundledOfflineLibrary(context) }
    val contentRepo = remember(offlineCache, bundledLibrary, connectivityMonitor) {
        IslamicContentRepository(
            offlineCache = offlineCache,
            bundledLibrary = bundledLibrary,
            isOnlineCheck = { connectivityMonitor.checkCurrentConnectivity() }
        )
    }
    val audioManager = remember(context, preferencesStore) {
        QuranAudioManager(context.applicationContext, preferencesStore)
    }
    val audioState by audioManager.state.collectAsStateWithLifecycle()

    androidx.compose.runtime.DisposableEffect(connectivityMonitor, audioManager) {
        onDispose {
            connectivityMonitor.unregister()
            audioManager.release()
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    var activeTab by remember { mutableIntStateOf(0) } // 0=Quran, 1=Hadith, 2=Adhkar, 3=Prayer, 4=Learn

    val allSurahs = remember(contentRepo) { contentRepo.getAllSurahs() }
    var selectedSurahNumber by remember { mutableIntStateOf(localSettings.lastSurahNumber.coerceIn(1, 114)) }
    val selectedSurah = remember(selectedSurahNumber, allSurahs) {
        allSurahs.firstOrNull { it.number == selectedSurahNumber } ?: allSurahs.first()
    }
    var selectedScholar by remember { mutableStateOf(TafsirScholar.MUYASSAR) }
    var surahAyahsState by remember { mutableStateOf<UiState<List<QuranAyah>>>(UiState.Loading) }
    var translationEdition by remember { mutableStateOf("") }
    var translationsMap by remember { mutableStateOf<Map<Int, String>>(emptyMap()) }

    var selectedHadithCat by remember { mutableStateOf(HadithCategory.NAWAWI) }
    var hadithsState by remember { mutableStateOf<UiState<List<HadithEntry>>>(UiState.Loading) }

    var hijriMonthOffset by remember { mutableIntStateOf(0) }
    val hijriToday = remember { HijriCalendarEngine.getHijriDate() }
    val hijriGrid = remember(hijriMonthOffset) { HijriCalendarEngine.getMonthGrid(hijriMonthOffset) }
    val prayerSchedule = remember(localSettings.cityName, localSettings.latitude, localSettings.longitude, localSettings.adhanPrefs) {
        PrayerTimeCalculator.calculateDailySchedule(
            cityName = localSettings.cityName,
            latitude = localSettings.latitude,
            longitude = localSettings.longitude,
            adhanPrefs = localSettings.adhanPrefs,
            sourceLabel = "تلقائي بدون إنترنت (${localSettings.adhanPrefs.calcMethod.arabicName})"
        )
    }

    LaunchedEffect(selectedSurahNumber, selectedScholar) {
        surahAyahsState = UiState.Loading
        val loaded = contentRepo.loadSurahWithTafsir(selectedSurahNumber, selectedScholar)
        surahAyahsState = UiState.Success(loaded)
        if (translationEdition.isNotBlank()) {
            translationsMap = contentRepo.loadSurahTranslation(selectedSurahNumber, translationEdition)
        }
    }

    LaunchedEffect(selectedHadithCat) {
        hadithsState = UiState.Loading
        hadithsState = UiState.Success(contentRepo.loadHadithsByCategory(selectedHadithCat))
    }

    BackHandler(enabled = activeTab != 0) {
        activeTab = 0
    }

    val isXClassic = LocalNourCosmeticTheme.current == "x_classic"
    val lang = com.example.domain.LocalAppLanguage.current
    val needOnlineMsg = "سجّل الدخول بالإنترنت لاستخدام المفضلة السحابية والتواصل والمجتمع"

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (activeTab != 0) {
                Column {
                    TopAppBar(
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (isXClassic) {
                                    Icon(
                                        imageVector = Icons.Rounded.NightsStay,
                                        contentDescription = "نور",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Text(
                                    text = com.example.domain.NourStrings.offlineHeaderLabel(lang),
                                    fontFamily = AmiriFontFamily,
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                        },
                        actions = {
                            OutlinedButton(
                                onClick = onRequestSignIn,
                                shape = XButtonDefaults.shape,
                                colors = XButtonDefaults.primaryColors(),
                                border = XButtonDefaults.primaryBorder(true),
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .testTag("offline_sign_in_button")
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Login,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(" ${com.example.domain.NourStrings.signInShort(lang)}")
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
                }
            }
        },
        bottomBar = {
            Column {
                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
                NavigationBar(containerColor = MaterialTheme.colorScheme.background) {
                    val items = listOf(
                        Triple(0, com.example.domain.NourStrings.navQuran(lang), Icons.AutoMirrored.Rounded.MenuBook to Icons.AutoMirrored.Outlined.MenuBook),
                        Triple(1, com.example.domain.NourStrings.offlineTabHadith(lang), Icons.Rounded.AutoStories to Icons.Outlined.AutoStories),
                        Triple(2, com.example.domain.NourStrings.offlineTabAdhkar(lang), Icons.Rounded.Spa to Icons.Outlined.Spa),
                        Triple(3, com.example.domain.NourStrings.offlineTabPrayer(lang), Icons.Rounded.Mosque to Icons.Outlined.Mosque),
                        Triple(4, com.example.domain.NourStrings.offlineTabLearn(lang), Icons.Rounded.School to Icons.Outlined.School)
                    )
                    items.forEach { (index, label, icons) ->
                        val selected = activeTab == index
                        NavigationBarItem(
                            selected = selected,
                            onClick = { activeTab = index },
                            icon = {
                                Icon(
                                    imageVector = if (selected) icons.first else icons.second,
                                    contentDescription = label
                                )
                            },
                            label = { Text(label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                indicatorColor = Color.Transparent
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (!isOnline) {
                OfflineModeBanner()
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                when (activeTab) {
                    0 -> QuranScreen(
                        allSurahs = allSurahs,
                        selectedSurah = selectedSurah,
                        selectedScholar = selectedScholar,
                        ayahsState = surahAyahsState,
                        bookmarks = emptyList(),
                        currentUserId = "offline_guest",
                        quranRoomsState = UiState.Success(emptyList()),
                        onSelectSurah = { num ->
                            selectedSurahNumber = num
                            preferencesStore.saveLastRead(num, 1)
                            audioManager.syncSurahContext(
                                num,
                                allSurahs.firstOrNull { it.number == num }?.arabicName ?: "سورة $num"
                            )
                        },
                        onSelectScholar = { selectedScholar = it },
                        onExplainWord = contentRepo::explainWord,
                        onToggleBookmark = { _, _, _, _, _ ->
                            scope.launch { snackbarHostState.showSnackbar(needOnlineMsg) }
                        },
                        onCreateRoom = { _, _, _, _ ->
                            scope.launch { snackbarHostState.showSnackbar("حلقات التلاوة تحتاج اتصالاً وتسجيل الدخول") }
                        },
                        onJoinRoom = { _, _ ->
                            scope.launch { snackbarHostState.showSnackbar("حلقات التلاوة تحتاج اتصالاً وتسجيل الدخول") }
                        },
                        onCompleteRoom = {
                            scope.launch { snackbarHostState.showSnackbar("حلقات التلاوة تحتاج اتصالاً وتسجيل الدخول") }
                        },
                        onExitReader = onRequestSignIn,
                        lastReadSurah = localSettings.lastSurahNumber,
                        lastReadAyah = localSettings.lastAyahNumber,
                        onSaveLastReadPosition = { s, a -> preferencesStore.saveLastRead(s, a) },
                        readerFontSizeSp = localSettings.quranFontSizeSp,
                        readerLineHeightMult = localSettings.quranLineHeightMult,
                        readerTheme = localSettings.quranReaderTheme,
                        displayMode = localSettings.quranDisplayMode,
                        onChangeDisplayMode = preferencesStore::saveQuranDisplayMode,
                        onSaveReaderStyle = { size, line, theme ->
                            preferencesStore.saveQuranReaderStyle(size, line, theme)
                        },
                        audioState = audioState,
                        onAudioPlayPause = { audioManager.playOrPause(selectedSurah.number, selectedSurah.arabicName) },
                        onAudioSeek = audioManager::seekTo,
                        onAudioSelectReciter = { reciter ->
                            audioManager.selectReciter(reciter, selectedSurah.number, selectedSurah.arabicName)
                        },
                        onAudioSelectSpeed = audioManager::setSpeed,
                        onAudioDownloadOffline = {
                            audioManager.downloadSurahOffline(selectedSurah.number, selectedSurah.arabicName)
                        },
                        onAudioDeleteOffline = { audioManager.deleteSurahOffline(selectedSurah.number) },
                        translationEdition = translationEdition,
                        translationsMap = translationsMap,
                        onSelectTranslation = { ed ->
                            translationEdition = ed
                            scope.launch {
                                translationsMap = if (ed.isBlank()) emptyMap()
                                else contentRepo.loadSurahTranslation(selectedSurah.number, ed)
                            }
                        },
                        onGetPageAndJuz = contentRepo::getPageAndJuz,
                        onSearchAllQuran = { q -> contentRepo.searchAllQuran(q, 50) }
                    )

                    1 -> HadithScreen(
                        selectedCategory = selectedHadithCat,
                        hadithsState = hadithsState,
                        bookmarks = emptyList(),
                        onSelectCategory = { selectedHadithCat = it },
                        onExplainWord = contentRepo::explainWord,
                        onToggleBookmark = { _, _, _, _, _ ->
                            scope.launch { snackbarHostState.showSnackbar(needOnlineMsg) }
                        }
                    )

                    2 -> AdhkarScreen(
                        getAdhkarForCategory = contentRepo::getAdhkar,
                        todayLog = null,
                        onToggleDhikrCompleted = {
                            scope.launch { snackbarHostState.showSnackbar("سجّل الدخول لحفظ تقدم الأذكار اليومي سحابياً") }
                        }
                    )

                    3 -> PrayerCalendarScreen(
                        initialTab = 0,
                        prayerSchedule = prayerSchedule,
                        hijriToday = hijriToday,
                        hijriCalendarGrid = hijriGrid,
                        adhanPrefs = localSettings.adhanPrefs,
                        onUpdateLocation = { city, lat, lng -> preferencesStore.saveLocation(city, lat, lng, true) },
                        onUpdateAdhanPrefs = preferencesStore::saveAdhanPreferences,
                        onShiftHijriMonth = { delta -> hijriMonthOffset += delta },
                        hasExplicitLocation = localSettings.hasExplicitLocation,
                        onResetAutoLocation = {
                            val d = PrayerTimeCalculator.detectDefaultCityFromTimeZone()
                            preferencesStore.saveAutoDetectedLocation(d.arabicName, d.latitude, d.longitude)
                        }
                    )

                    4 -> LearnScreen(
                        initialTab = 0,
                        tajweedRules = remember(contentRepo) { contentRepo.getTajweedRules() },
                        islamicLessons = remember(contentRepo) { contentRepo.getIslamicLessons() },
                        bookmarks = emptyList(),
                        onToggleBookmark = { _, _, _, _, _ ->
                            scope.launch { snackbarHostState.showSnackbar(needOnlineMsg) }
                        },
                        onRemoveBookmarkById = {}
                    )
                }
            }
        }
    }
}
