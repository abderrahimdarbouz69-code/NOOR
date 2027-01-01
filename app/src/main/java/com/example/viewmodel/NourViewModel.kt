package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AdhanAlarmPreferences
import com.example.data.local.AppLanguage
import com.example.data.local.LocalNourSettings
import com.example.data.local.NetworkConnectivityMonitor
import com.example.data.local.NourPreferencesStore
import com.example.data.local.QuranAudioManager
import com.example.data.local.QuranAudioState
import com.example.data.local.QuranReaderTheme
import com.example.data.local.QuranReciter
import com.example.data.repository.IslamicContentRepository
import com.example.data.repository.NourSocialRepository
import com.example.data.repository.NourUserRepository
import com.example.data.seed.QuranScholarlyLibrary
import com.example.domain.HijriCalendarEngine
import com.example.domain.NourPlatformRules
import com.example.domain.PrayerTimeCalculator
import com.example.model.BlockedUser
import com.example.model.BookmarkType
import com.example.model.CreatorSubscription
import com.example.model.DailyPrayerSchedule
import com.example.model.DailyWorshipLog
import com.example.model.DhikrCategory
import com.example.model.DhikrItem
import com.example.model.HadithCategory
import com.example.model.HadithEntry
import com.example.model.HijriCalendarDay
import com.example.model.HijriDateInfo
import com.example.model.IslamicLesson
import com.example.model.ModerationReport
import com.example.model.NoorMessage
import com.example.model.NoorVideo
import com.example.model.PublicUserProfile
import com.example.model.QuranAyah
import com.example.model.QuranReadingRoom
import com.example.model.ReminderSettings
import com.example.model.SocialPost
import com.example.model.SupportTicket
import com.example.model.SurahSummary
import com.example.model.TafsirScholar
import com.example.model.TajweedRule
import com.example.model.UiState
import com.example.model.UserBookmark
import com.example.model.UserProfile
import com.example.model.VideoComment
import com.example.model.WatchLibraryEntry
import com.example.model.WordExplanation
import com.example.notifications.NourReminderScheduler
import org.json.JSONArray
import org.json.JSONObject
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class NourViewModel(
    private val appContext: Context,
    private val preferencesStore: NourPreferencesStore,
    private val quranAudioManager: QuranAudioManager,
    private val userRepository: NourUserRepository,
    private val socialRepository: NourSocialRepository,
    private val contentRepository: IslamicContentRepository,
    val currentUserId: String,
    private val initialDisplayName: String,
    private val connectivityMonitor: NetworkConnectivityMonitor? = null
) : ViewModel() {

    val localSettingsState: StateFlow<LocalNourSettings> = preferencesStore.settingsFlow
    val quranAudioState: StateFlow<QuranAudioState> = quranAudioManager.state
    val isOnline: StateFlow<Boolean> = connectivityMonitor?.isOnline ?: MutableStateFlow(true)

    data class OfflinePackStatus(
        val isDownloading: Boolean = false,
        val progressDone: Int = 0,
        val progressTotal: Int = 118,
        val currentLabel: String = "",
        val cachedSurahs: Int = 0,
        val cachedHadithCategories: Int = 0,
        val cacheSizeBytes: Long = 0L
    )

    private val _offlinePackStatus = MutableStateFlow(
        OfflinePackStatus(
            cachedSurahs = contentRepository.getCachedSurahCount(),
            cachedHadithCategories = contentRepository.getCachedHadithCount(),
            cacheSizeBytes = contentRepository.getOfflineCacheSizeBytes()
        )
    )
    val offlinePackStatus: StateFlow<OfflinePackStatus> = _offlinePackStatus.asStateFlow()

    val userProfileState: StateFlow<UiState<UserProfile?>> = userRepository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error -> handleStreamError("UserProfile", error, this) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val bookmarksState: StateFlow<UiState<List<UserBookmark>>> = userRepository.observeBookmarks(currentUserId)
        .map<List<UserBookmark>, UiState<List<UserBookmark>>> { UiState.Success(it) }
        .catch { error -> handleStreamError("Bookmarks", error, this) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val todayLogState: StateFlow<UiState<DailyWorshipLog?>> = userRepository.observeTodayLog(currentUserId)
        .map<DailyWorshipLog?, UiState<DailyWorshipLog?>> { UiState.Success(it) }
        .catch { error -> handleStreamError("TodayLog", error, this) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val reminderSettingsState: StateFlow<UiState<ReminderSettings?>> = userRepository.observeReminderSettings(currentUserId)
        .map<ReminderSettings?, UiState<ReminderSettings?>> { UiState.Success(it) }
        .catch { error -> handleStreamError("ReminderSettings", error, this) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val watchLibraryState: StateFlow<UiState<List<WatchLibraryEntry>>> = userRepository.observeWatchLibrary(currentUserId)
        .map<List<WatchLibraryEntry>, UiState<List<WatchLibraryEntry>>> { UiState.Success(it) }
        .catch { error -> handleStreamError("WatchLibrary", error, this) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val subscriptionsState: StateFlow<UiState<List<CreatorSubscription>>> = userRepository.observeSubscriptions(currentUserId)
        .map<List<CreatorSubscription>, UiState<List<CreatorSubscription>>> { UiState.Success(it) }
        .catch { error -> handleStreamError("Subscriptions", error, this) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    // ---- Social, Videos, Rooms, Messages & Moderation ----

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    val videosState: StateFlow<UiState<List<NoorVideo>>> = socialRepository.observeVideos()
        .map<List<NoorVideo>, UiState<List<NoorVideo>>> { UiState.Success(it) }
        .catch { error -> handleStreamError("Videos", error, this) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _selectedVideoForComments = MutableStateFlow<String?>(null)
    val activeCommentsState: StateFlow<List<VideoComment>> = _selectedVideoForComments
        .flatMapLatest { videoId ->
            if (videoId.isNullOrBlank()) flowOf(emptyList())
            else socialRepository.observeComments(videoId).catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val quranRoomsState: StateFlow<UiState<List<QuranReadingRoom>>> = socialRepository.observeQuranRooms()
        .map<List<QuranReadingRoom>, UiState<List<QuranReadingRoom>>> { UiState.Success(it) }
        .catch { error -> handleStreamError("QuranRooms", error, this) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val messagesState: StateFlow<UiState<List<NoorMessage>>> = socialRepository.observeMyMessages(currentUserId)
        .map<List<NoorMessage>, UiState<List<NoorMessage>>> { UiState.Success(it) }
        .catch { error -> handleStreamError("Messages", error, this) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val myReportsState: StateFlow<UiState<List<ModerationReport>>> = socialRepository.observeMyReports(currentUserId)
        .map<List<ModerationReport>, UiState<List<ModerationReport>>> { UiState.Success(it) }
        .catch { error -> handleStreamError("MyReports", error, this) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val adminReportsState: StateFlow<UiState<List<ModerationReport>>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else socialRepository.observeAllReportsForAdmin()
                .map<List<ModerationReport>, UiState<List<ModerationReport>>> { UiState.Success(it) }
                .catch { error -> handleStreamError("AdminReports", error, this) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    val allUsersAdminState: StateFlow<UiState<List<UserProfile>>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else userRepository.observeAllUsersForAdmin()
                .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
                .catch { error -> handleStreamError("AdminUsers", error, this) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    val adminTicketsState: StateFlow<UiState<List<SupportTicket>>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else socialRepository.observeAllSupportTicketsForAdmin()
                .map<List<SupportTicket>, UiState<List<SupportTicket>>> { UiState.Success(it) }
                .catch { error -> handleStreamError("AdminTickets", error, this) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    val postsState: StateFlow<UiState<List<SocialPost>>> = socialRepository.observePosts()
        .map<List<SocialPost>, UiState<List<SocialPost>>> { UiState.Success(it) }
        .catch { error -> handleStreamError("Posts", error, this) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val blockedUsersState: StateFlow<UiState<List<BlockedUser>>> = socialRepository.observeBlockedUsers(currentUserId)
        .map<List<BlockedUser>, UiState<List<BlockedUser>>> { UiState.Success(it) }
        .catch { error -> handleStreamError("Blocks", error, this) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    val myTicketsState: StateFlow<UiState<List<SupportTicket>>> = socialRepository.observeMySupportTickets(currentUserId)
        .map<List<SupportTicket>, UiState<List<SupportTicket>>> { UiState.Success(it) }
        .catch { error -> handleStreamError("Tickets", error, this) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    val publicProfilesState: StateFlow<UiState<List<PublicUserProfile>>> = socialRepository.observePublicProfiles()
        .map<List<PublicUserProfile>, UiState<List<PublicUserProfile>>> { UiState.Success(it) }
        .catch { error -> handleStreamError("PublicProfiles", error, this) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    fun addRecentSearch(query: String) = preferencesStore.addRecentSearch(query)
    fun removeRecentSearch(query: String) = preferencesStore.removeRecentSearch(query)
    fun clearRecentSearches() = preferencesStore.clearRecentSearches()

    // Session likes tracked locally to prevent double-tapping increments
    private val _likedVideoIds = MutableStateFlow<Set<String>>(emptySet())
    val likedVideoIds: StateFlow<Set<String>> = _likedVideoIds.asStateFlow()

    // Digital wellbeing live session minutes
    private val _sessionMinutes = MutableStateFlow(0L)
    val sessionMinutes: StateFlow<Long> = _sessionMinutes.asStateFlow()

    // ---- Quran Reader State ----
    val allSurahs: List<SurahSummary> = contentRepository.getAllSurahs()

    private val _selectedSurah = MutableStateFlow(allSurahs.first())
    val selectedSurah: StateFlow<SurahSummary> = _selectedSurah.asStateFlow()

    private val _selectedScholar = MutableStateFlow(TafsirScholar.IBN_KATHIR)
    val selectedScholar: StateFlow<TafsirScholar> = _selectedScholar.asStateFlow()

    private val _surahAyahsState = MutableStateFlow<UiState<List<QuranAyah>>>(UiState.Loading)
    val surahAyahsState: StateFlow<UiState<List<QuranAyah>>> = _surahAyahsState.asStateFlow()

    private val _translationEdition = MutableStateFlow("")
    val translationEdition: StateFlow<String> = _translationEdition.asStateFlow()

    private val _translationsMap = MutableStateFlow<Map<Int, String>>(emptyMap())
    val translationsMap: StateFlow<Map<Int, String>> = _translationsMap.asStateFlow()

    // ---- Hadith State ----
    private val _selectedHadithCategory = MutableStateFlow(HadithCategory.NAWAWI)
    val selectedHadithCategory: StateFlow<HadithCategory> = _selectedHadithCategory.asStateFlow()

    private val _hadithsState = MutableStateFlow<UiState<List<HadithEntry>>>(UiState.Loading)
    val hadithsState: StateFlow<UiState<List<HadithEntry>>> = _hadithsState.asStateFlow()

    // ---- Prayer & Hijri State (100% Automatic Offline by TimeZone when no explicit city is saved) ----
    private val initialOfflineLocation: Triple<String, Double, Double> = run {
        val local = preferencesStore.current
        if (!local.hasExplicitLocation) {
            val detected = PrayerTimeCalculator.detectDefaultCityFromTimeZone()
            preferencesStore.saveAutoDetectedLocation(detected.arabicName, detected.latitude, detected.longitude)
            Triple(detected.arabicName, detected.latitude, detected.longitude)
        } else {
            Triple(local.cityName, local.latitude, local.longitude)
        }
    }

    private val _prayerSchedule = MutableStateFlow(
        PrayerTimeCalculator.calculateDailySchedule(
            cityName = initialOfflineLocation.first,
            latitude = initialOfflineLocation.second,
            longitude = initialOfflineLocation.third,
            adhanPrefs = preferencesStore.current.adhanPrefs,
            sourceLabel = "تلقائي بدون إنترنت (${preferencesStore.current.adhanPrefs.calcMethod.arabicName})"
        )
    )
    val prayerSchedule: StateFlow<DailyPrayerSchedule> = _prayerSchedule.asStateFlow()

    private val _hijriToday = MutableStateFlow(HijriCalendarEngine.getHijriDate())
    val hijriToday: StateFlow<HijriDateInfo> = _hijriToday.asStateFlow()

    private val _hijriMonthOffset = MutableStateFlow(0)
    val hijriMonthOffset: StateFlow<Int> = _hijriMonthOffset.asStateFlow()

    private val _hijriCalendarGrid = MutableStateFlow(HijriCalendarEngine.getMonthGrid(0))
    val hijriCalendarGrid: StateFlow<Pair<HijriDateInfo, List<HijriCalendarDay>>> = _hijriCalendarGrid.asStateFlow()

    // ---- Static Curated Content ----
    val tajweedRules: List<TajweedRule> = contentRepository.getTajweedRules()
    val islamicLessons: List<IslamicLesson> = contentRepository.getIslamicLessons()

    fun getAdhkar(category: DhikrCategory): List<DhikrItem> = contentRepository.getAdhkar(category)

    fun explainWord(word: String): WordExplanation = contentRepository.explainWord(word)

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private var streakCheckedForToday = false

    init {
        viewModelScope.launch {
            userRepository.ensureUserInitialized(initialDisplayName)
            _isAdmin.value = userRepository.checkIsAdmin(currentUserId)
        }
        viewModelScope.launch {
            while (true) {
                delay(60_000L)
                _sessionMinutes.value += 1L
            }
        }
        loadSurah(1, TafsirScholar.IBN_KATHIR)
        loadHadiths(HadithCategory.NAWAWI)
        // Immediately schedule automatic offline Adhan + independent 30-min pre-Fajr alarm
        NourReminderScheduler.syncAllFromPreferences(
            appContext,
            preferencesStore.current.adhanPrefs,
            _prayerSchedule.value
        )
        refreshPrayerTimes(
            initialOfflineLocation.first,
            initialOfflineLocation.second,
            initialOfflineLocation.third
        )

        viewModelScope.launch {
            userProfileState.collect { state ->
                if (state is UiState.Success && state.data != null) {
                    val profile = state.data
                    val scholar = TafsirScholar.fromKey(profile.preferredTafsir)
                    if (_selectedScholar.value != scholar) {
                        _selectedScholar.value = scholar
                    }
                    // Only overwrite local offline timezone detection if user explicitly picked a city
                    if (preferencesStore.current.hasExplicitLocation) {
                        refreshPrayerTimes(profile.cityName, profile.latitude, profile.longitude)
                    }
                    if (!preferencesStore.hasExplicitCosmeticTheme() && profile.cosmeticTheme.isNotBlank()) {
                        preferencesStore.setCosmeticTheme(profile.cosmeticTheme)
                    }
                    if (!streakCheckedForToday) {
                        streakCheckedForToday = true
                        userRepository.recordDailyCheckInAndStreak(profile)
                    }
                }
            }
        }
    }

    private fun currentProfileOrDefault(): UserProfile {
        return (userProfileState.value as? UiState.Success)?.data
            ?: UserProfile(userId = currentUserId, displayName = initialDisplayName)
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun selectSurah(surahNumber: Int) {
        val summary = allSurahs.firstOrNull { it.number == surahNumber } ?: return
        _selectedSurah.value = summary
        quranAudioManager.syncSurahContext(summary.number, summary.arabicName)
        preferencesStore.saveLastRead(surahNumber, 1)
        loadSurah(surahNumber, _selectedScholar.value)
        if (_translationEdition.value.isNotBlank()) {
            loadTranslation(surahNumber, _translationEdition.value)
        }
        viewModelScope.launch {
            userRepository.updateLastRead(surahNumber, 1)
        }
    }

    fun saveLastReadPosition(surahNumber: Int, ayahNumber: Int) {
        val safeSurah = surahNumber.coerceIn(1, 114)
        val safeAyah = ayahNumber.coerceIn(1, 286)
        val current = preferencesStore.current
        if (current.lastSurahNumber == safeSurah && current.lastAyahNumber == safeAyah) return
        preferencesStore.saveLastRead(safeSurah, safeAyah)
        viewModelScope.launch {
            userRepository.updateLastRead(safeSurah, safeAyah)
        }
    }

    fun saveQuranReaderStyle(
        fontSizeSp: Float? = null,
        lineHeightMult: Float? = null,
        theme: QuranReaderTheme? = null
    ) {
        preferencesStore.saveQuranReaderStyle(
            fontSizeSp = fontSizeSp,
            lineHeightMult = lineHeightMult,
            theme = theme
        )
    }

    fun selectTranslationEdition(edition: String) {
        _translationEdition.value = edition
        if (edition.isBlank()) {
            _translationsMap.value = emptyMap()
        } else {
            loadTranslation(_selectedSurah.value.number, edition)
        }
    }

    private fun loadTranslation(surahNumber: Int, edition: String) {
        viewModelScope.launch {
            _translationsMap.value = contentRepository.loadSurahTranslation(surahNumber, edition)
        }
    }

    fun audioPlayOrPause() {
        val s = _selectedSurah.value
        quranAudioManager.playOrPause(s.number, s.arabicName)
    }

    fun audioSeek(ms: Int) = quranAudioManager.seekTo(ms)

    fun audioSelectReciter(reciter: QuranReciter) {
        val s = _selectedSurah.value
        quranAudioManager.selectReciter(reciter, s.number, s.arabicName)
    }

    fun audioSelectSpeed(speed: Float) = quranAudioManager.setSpeed(speed)

    fun audioDownloadOffline() {
        val s = _selectedSurah.value
        quranAudioManager.downloadSurahOffline(s.number, s.arabicName)
    }

    fun audioDeleteOffline() {
        quranAudioManager.deleteSurahOffline(_selectedSurah.value.number)
    }

    fun clearAllAudioDownloads(): Long {
        val audioBytes = quranAudioManager.clearAllDownloads()
        val offlineBytes = contentRepository.clearOfflineContentCache()
        refreshOfflinePackStats()
        return audioBytes + offlineBytes
    }

    suspend fun searchAllQuran(query: String): List<com.example.data.local.QuranSearchHit> =
        contentRepository.searchAllQuran(query, limit = 50)

    fun getMushafPageAndJuz(surahNumber: Int, ayahNumber: Int): Pair<Int, Int>? =
        contentRepository.getPageAndJuz(surahNumber, ayahNumber)

    fun refreshOfflinePackStats() {
        _offlinePackStatus.value = _offlinePackStatus.value.copy(
            cachedSurahs = contentRepository.getCachedSurahCount(),
            cachedHadithCategories = contentRepository.getCachedHadithCount(),
            cacheSizeBytes = contentRepository.getOfflineCacheSizeBytes()
        )
    }

    fun downloadFullOfflinePack() {
        if (_offlinePackStatus.value.isDownloading) return
        if (!isOnline.value) {
            _actionMessage.value = "يلزم الاتصال بالإنترنت لتنزيل القرآن والأحاديث للقراءة لاحقاً دون إنترنت"
            return
        }
        viewModelScope.launch {
            _offlinePackStatus.value = _offlinePackStatus.value.copy(isDownloading = true, progressDone = 0, currentLabel = "جاري التحضير...")
            val ok = contentRepository.downloadFullQuranAndHadithOffline { done, total, label ->
                _offlinePackStatus.value = _offlinePackStatus.value.copy(
                    isDownloading = true,
                    progressDone = done,
                    progressTotal = total,
                    currentLabel = label
                )
            }
            _offlinePackStatus.value = OfflinePackStatus(
                isDownloading = false,
                progressDone = 0,
                progressTotal = 118,
                currentLabel = "",
                cachedSurahs = contentRepository.getCachedSurahCount(),
                cachedHadithCategories = contentRepository.getCachedHadithCount(),
                cacheSizeBytes = contentRepository.getOfflineCacheSizeBytes()
            )
            _actionMessage.value = if (ok) {
                "تم حفظ تفسير ابن كثير الإضافي لجميع السور بلا إنترنت!"
            } else {
                "تعذّر إكمال التنزيل — تحقق من الاتصال بالإنترنت"
            }
        }
    }

    fun incrementQuranGoalProgress(delta: Int) {
        viewModelScope.launch {
            val log = (todayLogState.value as? UiState.Success)?.data
            val res = userRepository.incrementQuranVersesRead(
                delta = delta,
                currentVerses = log?.quranVersesRead ?: 0L,
                currentAdhkar = log?.completedAdhkarIds.orEmpty(),
                currentPrayers = log?.prayersLogged.orEmpty()
            )
            if (res.isSuccess) _actionMessage.value = "تم تسجيل قراءة $delta آيات اليوم، بارك الله في وقتك!"
        }
    }

    fun selectTafsirScholar(scholar: TafsirScholar) {
        _selectedScholar.value = scholar
        loadSurah(_selectedSurah.value.number, scholar)
        viewModelScope.launch {
            userRepository.updatePreferredTafsir(scholar)
        }
    }

    private fun loadSurah(surahNumber: Int, scholar: TafsirScholar) {
        viewModelScope.launch {
            _surahAyahsState.value = UiState.Loading
            try {
                val ayahs = contentRepository.loadSurahWithTafsir(surahNumber, scholar)
                _surahAyahsState.value = UiState.Success(ayahs)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _surahAyahsState.value = UiState.Success(QuranScholarlyLibrary.getFallbackSurahAyahs(surahNumber))
            }
        }
    }

    fun selectHadithCategory(category: HadithCategory) {
        _selectedHadithCategory.value = category
        loadHadiths(category)
    }

    private fun loadHadiths(category: HadithCategory) {
        viewModelScope.launch {
            _hadithsState.value = UiState.Loading
            try {
                val list = contentRepository.loadHadithsByCategory(category)
                _hadithsState.value = UiState.Success(list)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _hadithsState.value = UiState.Error("تعذّر تحميل الأحاديث")
            }
        }
    }

    fun refreshPrayerTimes(
        cityName: String,
        latitude: Double,
        longitude: Double,
        adhanPrefs: AdhanAlarmPreferences = preferencesStore.current.adhanPrefs
    ) {
        viewModelScope.launch {
            val schedule = contentRepository.loadPrayerSchedule(cityName, latitude, longitude, adhanPrefs)
            _prayerSchedule.value = schedule
            NourReminderScheduler.syncAllFromPreferences(appContext, adhanPrefs, schedule)
        }
    }

    fun updateUserLocation(cityName: String, latitude: Double, longitude: Double) {
        preferencesStore.saveLocation(cityName, latitude, longitude, explicit = true)
        refreshPrayerTimes(cityName, latitude, longitude)
        viewModelScope.launch {
            val res = userRepository.updateLocation(cityName, latitude, longitude)
            if (res.isSuccess) {
                runCatching {
                    userRepository.syncPublicProfile(currentProfileOrDefault().copy(cityName = cityName))
                }
                _actionMessage.value = "تم تحديث مواقيت الصلاة لمدينة $cityName"
            }
        }
    }

    fun resetToAutoTimezoneLocation() {
        val detected = PrayerTimeCalculator.detectDefaultCityFromTimeZone()
        preferencesStore.saveAutoDetectedLocation(detected.arabicName, detected.latitude, detected.longitude)
        refreshPrayerTimes(detected.arabicName, detected.latitude, detected.longitude)
        _actionMessage.value = "تم الضبط التلقائي بدون إنترنت أو GPS حسب منطقتك الزمنية (${detected.arabicName})"
    }

    fun saveAdhanPreferences(adhan: AdhanAlarmPreferences) {
        preferencesStore.saveAdhanPreferences(adhan)
        val local = preferencesStore.current
        refreshPrayerTimes(local.cityName, local.latitude, local.longitude, adhan)
        _actionMessage.value = "تم حفظ وجدولة إعدادات الأذان ومنبّه ما قبل الفجر"
    }

    fun shiftHijriMonth(delta: Int) {
        val next = (_hijriMonthOffset.value + delta).coerceIn(-12, 12)
        _hijriMonthOffset.value = next
        _hijriCalendarGrid.value = HijriCalendarEngine.getMonthGrid(next)
    }

    fun toggleBookmark(
        type: BookmarkType,
        refId: String,
        title: String,
        excerpt: String,
        scholarSource: String
    ) {
        viewModelScope.launch {
            val existing = (bookmarksState.value as? UiState.Success)?.data.orEmpty()
                .firstOrNull { it.itemType == type.firestoreKey && it.refId == refId }
            if (existing != null) {
                val res = userRepository.removeBookmark(existing.id)
                _actionMessage.value = if (res.isSuccess) "تمت الإزالة من المحفوظات" else "تعذّر تحديث المحفوظات"
            } else {
                val res = userRepository.addBookmark(type, refId, title, excerpt, scholarSource)
                _actionMessage.value = if (res.isSuccess) "تم الحفظ في المحفوظات" else "تعذّر الحفظ"
            }
        }
    }

    fun removeBookmarkById(bookmarkId: String) {
        viewModelScope.launch {
            userRepository.removeBookmark(bookmarkId)
        }
    }

    fun toggleDhikrCompleted(dhikrId: String) {
        viewModelScope.launch {
            val log = (todayLogState.value as? UiState.Success)?.data
            val currentAdhkar = log?.completedAdhkarIds.orEmpty()
            val currentPrayers = log?.prayersLogged.orEmpty()
            userRepository.toggleDhikrCompletion(dhikrId, currentAdhkar, currentPrayers)
        }
    }

    fun togglePrayerLogged(prayerKey: String) {
        viewModelScope.launch {
            val log = (todayLogState.value as? UiState.Success)?.data
            val currentPrayers = log?.prayersLogged.orEmpty()
            val currentAdhkar = log?.completedAdhkarIds.orEmpty()
            userRepository.togglePrayerLogged(prayerKey, currentPrayers, currentAdhkar)
        }
    }

    fun saveAndScheduleReminders(context: Context, updated: ReminderSettings) {
        val withUid = updated.copy(userId = currentUserId)
        NourReminderScheduler.syncReminders(context.applicationContext, withUid, _prayerSchedule.value)
        viewModelScope.launch {
            val res = userRepository.saveReminderSettings(withUid)
            _actionMessage.value = if (res.isSuccess) {
                "تم حفظ وجدولة التنبيهات بنجاح"
            } else {
                "تمت الجدولة محلياً، تعذّر الحفظ السحابي"
            }
        }
    }

    // ---- Rewards, Appearance & Wellbeing Actions ----

    fun claimMilestone(milestone: NourPlatformRules.RewardMilestone) {
        viewModelScope.launch {
            val profile = currentProfileOrDefault()
            val res = userRepository.claimMilestoneReward(
                milestoneId = milestone.id,
                requiredDays = milestone.requiredDays,
                pointsAwarded = milestone.pointsAwarded,
                currentProfile = profile
            )
            _actionMessage.value = res.fold(
                onSuccess = {
                    "تقبّل الله طاعتك! تم توثيق ${milestone.arabicTitle} بنجاح."
                },
                onFailure = { it.message ?: "تعذّر تسجيل الإنجاز" }
            )
        }
    }

    fun updateAppearanceAndWellbeing(
        cosmeticTheme: String? = null,
        parentalModeEnabled: Boolean? = null,
        dailyLimitMinutes: Long? = null,
        darkModeEnabled: Boolean? = null
    ) {
        viewModelScope.launch {
            val profile = currentProfileOrDefault()
            val targetTheme = cosmeticTheme ?: localSettingsState.value.cosmeticTheme.ifBlank { profile.cosmeticTheme }
            val targetParental = parentalModeEnabled ?: profile.parentalModeEnabled
            val targetLimit = dailyLimitMinutes ?: profile.dailyLimitMinutes
            val targetDark = darkModeEnabled ?: localSettingsState.value.darkModeEnabled
            if (cosmeticTheme != null) preferencesStore.setCosmeticTheme(targetTheme)
            if (darkModeEnabled != null) preferencesStore.setDarkMode(darkModeEnabled)
            val res = userRepository.updateWellbeingAndAppearance(
                cosmeticTheme = targetTheme,
                parentalModeEnabled = targetParental,
                dailyLimitMinutes = targetLimit,
                darkModeEnabled = targetDark
            )
            if (res.isFailure) {
                _actionMessage.value = "تم الحفظ محلياً، تعذّر الحفظ السحابي"
            }
        }
    }

    fun setLanguage(lang: AppLanguage) {
        preferencesStore.setLanguage(lang)
        syncPrefsToFirestore()
    }

    fun setFontScale(scale: Float) {
        preferencesStore.setFontScale(scale)
        syncPrefsToFirestore()
    }

    fun setQuranDisplayMode(mode: com.example.data.local.QuranDisplayMode) {
        preferencesStore.saveQuranDisplayMode(mode)
    }

    fun setDataAndPrivacy(
        autoplayVideos: Boolean? = null,
        dataSaverEnabled: Boolean? = null,
        allowDirectMessages: Boolean? = null,
        profileVisibility: String? = null
    ) {
        preferencesStore.setDataAndPrivacy(autoplayVideos, dataSaverEnabled, allowDirectMessages, profileVisibility)
        syncPrefsToFirestore()
    }

    private fun syncPrefsToFirestore() {
        val local = preferencesStore.current
        viewModelScope.launch {
            userRepository.syncPolicyAndPreferences(
                acceptedPolicyVersion = local.acceptedPolicyVersion,
                acceptedPolicyAt = local.acceptedPolicyTimestamp,
                appLanguage = local.language.code,
                fontScale = local.fontScale.toDouble(),
                allowDirectMessages = local.allowDirectMessages,
                profileVisibility = local.profileVisibility,
                autoplayVideos = local.autoplayVideos,
                dataSaverEnabled = local.dataSaverEnabled
            )
            runCatching {
                userRepository.syncPublicProfile(
                    currentProfileOrDefault().copy(
                        allowDirectMessages = local.allowDirectMessages,
                        profileVisibility = local.profileVisibility
                    )
                )
            }
        }
    }

    fun updateSocialProfileDetails(
        displayName: String,
        username: String,
        bio: String,
        websiteUrl: String,
        profileVisibility: String,
        onDone: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val currentUsername = currentProfileOrDefault().username
            val res = userRepository.updateSocialProfileDetails(
                displayName = displayName,
                requestedUsername = username,
                currentUsername = currentUsername,
                bio = bio,
                websiteUrl = websiteUrl,
                profileVisibility = profileVisibility
            )
            res.fold(
                onSuccess = {
                    preferencesStore.setDataAndPrivacy(profileVisibility = profileVisibility)
                    _actionMessage.value = "تم تحديث الملف الشخصي بنجاح!"
                    onDone(true)
                },
                onFailure = { error ->
                    _actionMessage.value = error.message ?: "تعذّر حفظ تعديلات الملف الشخصي"
                    onDone(false)
                }
            )
        }
    }

    fun updateProfileMediaPaths(avatarLocalPath: String? = null, coverLocalPath: String? = null) {
        viewModelScope.launch {
            val res = userRepository.updateProfileMediaPaths(
                avatarLocalPath = avatarLocalPath,
                coverLocalPath = coverLocalPath
            )
            res.fold(
                onSuccess = {
                    val isRemove = avatarLocalPath == "" || coverLocalPath == ""
                    _actionMessage.value = if (isRemove) "تمت إزالة الصورة" else "تم تحديث الصورة محلياً بنجاح"
                },
                onFailure = {
                    _actionMessage.value = "تعذّر حفظ مسار الصورة في السحابة"
                }
            )
        }
    }

    // ---- Islamic Video Platform Actions ----

    fun publishVideo(
        title: String,
        description: String,
        category: String,
        formatType: String,
        orientation: String,
        mimeType: String,
        resolutionHeight: Int,
        fileSizeBytes: Long,
        mediaUrl: String,
        sourceReference: String,
        contentLabel: String,
        noMusicAttested: Boolean,
        licenseAttested: Boolean,
        offlineSupported: Boolean,
        onDone: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val profile = currentProfileOrDefault()
            val res = socialRepository.publishVideo(
                creatorName = profile.displayName,
                title = title,
                description = description,
                category = category,
                formatType = formatType,
                orientation = orientation,
                mimeType = mimeType,
                resolutionHeight = resolutionHeight,
                fileSizeBytes = fileSizeBytes,
                mediaUrl = mediaUrl,
                thumbnailLabel = category,
                sourceReference = sourceReference,
                contentLabel = contentLabel,
                noMusicAttested = noMusicAttested,
                licenseAttested = licenseAttested,
                offlineSupported = offlineSupported
            )
            res.fold(
                onSuccess = { status ->
                    _actionMessage.value = if (status == "approved") {
                        "تم نشر الفيديو بنجاح في مجتمع نور!"
                    } else {
                        "حُفظ الفيديو وأُحيل للمراجعة البشرية لوجود ملاحظة سياسة."
                    }
                    onDone(true)
                },
                onFailure = { error ->
                    _actionMessage.value = error.message ?: "تعذّر نشر الفيديو"
                    onDone(false)
                }
            )
        }
    }

    fun selectVideoForComments(videoId: String?) {
        _selectedVideoForComments.value = videoId
    }

    fun addVideoComment(video: NoorVideo, text: String, onDone: () -> Unit) {
        viewModelScope.launch {
            val profile = currentProfileOrDefault()
            val res = socialRepository.addComment(
                video = video,
                authorName = profile.displayName,
                authorVerified = profile.verifiedBadge,
                text = text
            )
            res.fold(
                onSuccess = {
                    _actionMessage.value = "تم إضافة تعليقك"
                    onDone()
                },
                onFailure = { _actionMessage.value = it.message ?: "تعذّر إرسال التعليق" }
            )
        }
    }

    fun toggleVideoLike(video: NoorVideo) {
        val alreadyLiked = video.id in _likedVideoIds.value
        val nextLiked = !alreadyLiked
        _likedVideoIds.value = if (nextLiked) _likedVideoIds.value + video.id else _likedVideoIds.value - video.id
        viewModelScope.launch {
            socialRepository.toggleVideoLike(video, increment = nextLiked)
        }
    }

    fun recordVideoWatched(video: NoorVideo) {
        viewModelScope.launch {
            socialRepository.incrementVideoView(video)
            userRepository.upsertWatchLibraryEntry(video, "history")
        }
    }

    fun toggleWatchLater(video: NoorVideo) {
        viewModelScope.launch {
            val existing = (watchLibraryState.value as? UiState.Success)?.data.orEmpty()
                .firstOrNull { it.listType == "watch_later" && it.videoId == video.id }
            if (existing != null) {
                userRepository.removeWatchLibraryEntry(existing.id)
                _actionMessage.value = "أُزيل من قائمة المشاهدة لاحقاً"
            } else {
                userRepository.upsertWatchLibraryEntry(video, "watch_later")
                _actionMessage.value = "أُضيف إلى المشاهدة لاحقاً"
            }
        }
    }

    fun removeWatchLibraryEntry(entryId: String) {
        viewModelScope.launch {
            userRepository.removeWatchLibraryEntry(entryId)
        }
    }

    fun toggleSubscribe(creatorId: String, creatorName: String, verifiedCreator: Boolean) {
        viewModelScope.launch {
            val subscribed = (subscriptionsState.value as? UiState.Success)?.data.orEmpty()
                .any { it.creatorId == creatorId }
            val res = userRepository.toggleSubscription(creatorId, creatorName, verifiedCreator, subscribed)
            if (res.isSuccess) {
                _actionMessage.value = if (subscribed) "تم إلغاء الاشتراك" else "تم الاشتراك في قناة $creatorName"
            }
        }
    }

    fun deleteVideo(videoId: String) {
        viewModelScope.launch {
            val res = socialRepository.deleteVideo(videoId)
            _actionMessage.value = if (res.isSuccess) "تم حذف الفيديو" else "تعذّر حذف الفيديو"
        }
    }

    // ---- Quran Reading Rooms ----

    fun createQuranRoom(title: String, surah: SurahSummary, scheduledLabel: String, onDone: () -> Unit) {
        if (!isOnline.value) {
            _actionMessage.value = "إنشاء حلقات التلاوة يحتاج اتصالاً بالإنترنت"
            return
        }
        viewModelScope.launch {
            val profile = currentProfileOrDefault()
            val res = socialRepository.createQuranRoom(
                hostName = profile.displayName,
                verifiedHost = profile.verifiedBadge,
                title = title,
                targetSurahNumber = surah.number,
                targetSurahName = surah.arabicName,
                scheduledLabel = scheduledLabel
            )
            res.fold(
                onSuccess = {
                    _actionMessage.value = "تم إنشاء غرفة القراءة بنجاح"
                    onDone()
                },
                onFailure = { _actionMessage.value = it.message ?: "تعذّر إنشاء الغرفة" }
            )
        }
    }

    fun joinQuranRoom(room: QuranReadingRoom, onOpenSurah: (Int) -> Unit) {
        viewModelScope.launch {
            socialRepository.joinQuranRoom(room)
            selectSurah(room.targetSurahNumber.toInt().coerceIn(1, 114))
            onOpenSurah(room.targetSurahNumber.toInt().coerceIn(1, 114))
            _actionMessage.value = "انضممت إلى غرفة «${room.title}»"
        }
    }

    fun completeQuranRoom(roomId: String) {
        viewModelScope.launch {
            val res = socialRepository.completeQuranRoom(roomId)
            if (res.isSuccess) _actionMessage.value = "تم إنهاء الجلسة بحمد الله"
        }
    }

    // ---- Messages ----

    fun sendMessage(
        recipientId: String,
        body: String,
        messageType: String,
        replyToBody: String = "",
        voiceNotePath: String = "",
        onDone: () -> Unit
    ) {
        if (!isOnline.value) {
            _actionMessage.value = "إرسال الرسائل يحتاج اتصالاً بالإنترنت — جرّب عند عودة الشبكة"
            return
        }
        viewModelScope.launch {
            val profile = currentProfileOrDefault()
            val res = socialRepository.sendMessage(
                senderName = profile.displayName,
                recipientId = recipientId,
                body = body,
                messageType = messageType,
                replyToBody = replyToBody,
                voiceNotePath = voiceNotePath
            )
            res.fold(
                onSuccess = {
                    _actionMessage.value = "تم إرسال الرسالة"
                    onDone()
                },
                onFailure = { _actionMessage.value = it.message ?: "تعذّر إرسال الرسالة" }
            )
        }
    }

    fun markMessageRead(messageId: String) {
        viewModelScope.launch { socialRepository.markMessageRead(messageId) }
    }

    fun deleteMessage(messageId: String) {
        viewModelScope.launch {
            socialRepository.deleteMessage(messageId)
        }
    }

    // ---- Social Posts, Polls, Drafts, Blocks, Support & Data Export ----

    fun savePostDraft(text: String) {
        preferencesStore.savePostDraft(text)
        if (text.isNotBlank()) _actionMessage.value = "تم حفظ المسودة محلياً"
    }

    fun createPost(
        postType: String,
        body: String,
        sourceReference: String,
        pollQuestion: String,
        pollOptions: List<String>,
        onDone: (Boolean) -> Unit
    ) {
        if (!isOnline.value) {
            preferencesStore.savePostDraft(body)
            _actionMessage.value = "أنت بدون إنترنت — تم حفظ منشورك كمسودة محلياً للنشر لاحقاً"
            onDone(false)
            return
        }
        viewModelScope.launch {
            val profile = currentProfileOrDefault()
            val res = socialRepository.createPost(
                authorName = profile.displayName,
                authorVerified = profile.verifiedBadge,
                postType = postType,
                body = body,
                sourceReference = sourceReference,
                pollQuestion = pollQuestion,
                pollOptions = pollOptions
            )
            res.fold(
                onSuccess = { status ->
                    _actionMessage.value = if (status == "approved") "تم نشر المشاركة بنجاح!" else "حُفظت وأُحيلت للمراجعة."
                    onDone(true)
                },
                onFailure = {
                    _actionMessage.value = it.message ?: "تعذّر النشر"
                    onDone(false)
                }
            )
        }
    }

    fun togglePostLike(post: SocialPost) {
        viewModelScope.launch { socialRepository.togglePostLike(post) }
    }

    fun votePoll(post: SocialPost, optionIndex: Int) {
        viewModelScope.launch {
            val res = socialRepository.votePoll(post, optionIndex)
            if (res.isFailure) _actionMessage.value = res.exceptionOrNull()?.message ?: "تعذّر التصويت"
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            val res = socialRepository.deletePost(postId)
            if (res.isSuccess) _actionMessage.value = "تم حذف المنشور"
        }
    }

    fun toggleBlockUser(targetUserId: String, targetName: String) {
        viewModelScope.launch {
            val blocked = (blockedUsersState.value as? UiState.Success)?.data.orEmpty()
                .any { it.blockedUserId == targetUserId }
            val res = socialRepository.toggleBlockUser(targetUserId, targetName, blocked)
            if (res.isSuccess) {
                _actionMessage.value = if (blocked) "تم إلغاء حظر $targetName" else "تم حظر $targetName"
            }
        }
    }

    fun submitSupportTicket(
        ticketType: String,
        subject: String,
        message: String,
        onDone: (Boolean) -> Unit
    ) {
        viewModelScope.launch {
            val profile = currentProfileOrDefault()
            val res = socialRepository.submitSupportTicket(profile.displayName, ticketType, subject, message)
            res.fold(
                onSuccess = {
                    _actionMessage.value = "تم إرسال رسالتك إلى الدعم بنجاح"
                    onDone(true)
                },
                onFailure = {
                    _actionMessage.value = it.message ?: "تعذّر الإرسال"
                    onDone(false)
                }
            )
        }
    }

    fun exportUserDataJson(): String {
        val profile = (userProfileState.value as? UiState.Success)?.data
        val bookmarks = (bookmarksState.value as? UiState.Success)?.data.orEmpty()
        val local = preferencesStore.current
        val root = JSONObject().apply {
            put("app", "NOOR")
            put("exportedAt", System.currentTimeMillis())
            put("policyVersion", local.acceptedPolicyVersion)
            put("policyAcceptedAt", local.acceptedPolicyTimestamp)
            put("language", local.language.code)
            put("cityName", local.cityName)
            put("profile", JSONObject().apply {
                put("userId", currentUserId)
                put("displayName", profile?.displayName ?: initialDisplayName)
                put("rewardPoints", profile?.rewardPoints ?: 0L)
                put("streakDays", profile?.streakDays ?: 1L)
                put("verifiedBadge", profile?.verifiedBadge ?: false)
            })
            put("bookmarksCount", bookmarks.size)
            put("bookmarks", JSONArray().apply {
                bookmarks.forEach { b ->
                    put(JSONObject().apply {
                        put("type", b.itemType)
                        put("title", b.title)
                        put("source", b.scholarSource)
                    })
                }
            })
        }
        return root.toString(2)
    }

    fun deleteAccountAndSignOut(onAfterDelete: () -> Unit) {
        viewModelScope.launch {
            userRepository.deleteUserProfileDoc()
            quranAudioManager.clearAllDownloads()
            _actionMessage.value = "تم حذف بيانات ملفك الشخصي."
            onAfterDelete()
        }
    }

    override fun onCleared() {
        quranAudioManager.release()
        super.onCleared()
    }

    // ---- Moderation Reports, Copyright Claims, Reference Corrections & Appeals ----

    fun submitReportOrAppeal(
        targetType: String,
        targetId: String,
        targetTitle: String,
        reportKind: String,
        reason: String,
        evidenceReference: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val profile = currentProfileOrDefault()
            val res = socialRepository.submitReportOrAppeal(
                reporterName = profile.displayName,
                targetType = targetType,
                targetId = targetId,
                targetTitle = targetTitle,
                reportKind = reportKind,
                reason = reason,
                evidenceReference = evidenceReference
            )
            res.fold(
                onSuccess = {
                    _actionMessage.value = if (targetType == "appeal") {
                        "تم رفع طلب الاستئناف للمراجعة البشرية"
                    } else {
                        "تم إرسال البلاغ بنجاح وسيُراجع بعدالة وشفافية"
                    }
                    onDone()
                },
                onFailure = { _actionMessage.value = it.message ?: "تعذّر الإرسال" }
            )
        }
    }

    fun adminResolveReport(reportId: String, status: String, note: String) {
        viewModelScope.launch {
            val res = socialRepository.resolveReport(reportId, status, note)
            _actionMessage.value = if (res.isSuccess) "تم تحديث حالة البلاغ" else "تعذّر التحديث (يتطلب صلاحية مشرف)"
        }
    }

    fun adminModerateVideo(videoId: String, newStatus: String, reason: String, verified: Boolean) {
        viewModelScope.launch {
            val res = socialRepository.moderateVideo(videoId, newStatus, reason, verified)
            _actionMessage.value = if (res.isSuccess) "تم تنفيذ قرار الإشراف على المرئي" else "تعذّر التنفيذ (يتطلب صلاحية المالك)"
        }
    }

    fun adminSetUserBan(targetUserId: String, banned: Boolean, reason: String) {
        viewModelScope.launch {
            val res = userRepository.adminSetUserBan(targetUserId, banned, reason)
            _actionMessage.value = if (res.isSuccess) {
                if (banned) "تم حظر الحساب ومنعه من النشر والتواصل" else "تم رفع الحظر وإعادة تفعيل الحساب"
            } else {
                res.exceptionOrNull()?.message ?: "تعذّر تحديث حالة الحساب"
            }
        }
    }

    fun adminSetUserVerified(targetUserId: String, verified: Boolean) {
        viewModelScope.launch {
            val res = userRepository.adminSetUserVerified(targetUserId, verified)
            _actionMessage.value = if (res.isSuccess) {
                if (verified) "تم منح شارة التوثيق للحساب" else "تمت إزالة شارة التوثيق"
            } else {
                res.exceptionOrNull()?.message ?: "تعذّر تحديث التوثيق"
            }
        }
    }

    fun adminDeleteUserAccountData(targetUserId: String, username: String) {
        viewModelScope.launch {
            val res = userRepository.adminDeleteUserAccountData(targetUserId, username)
            _actionMessage.value = if (res.isSuccess) {
                "تم حذف بيانات الحساب من المنصة بنجاح"
            } else {
                res.exceptionOrNull()?.message ?: "تعذّر حذف بيانات الحساب"
            }
        }
    }

    fun adminModeratePost(postId: String, moderationStatus: String, pinned: Boolean) {
        viewModelScope.launch {
            val res = socialRepository.adminModeratePost(postId, moderationStatus, pinned)
            _actionMessage.value = if (res.isSuccess) "تم تحديث حالة المنشور" else "تعذّر تحديث المنشور"
        }
    }

    fun adminPublishAnnouncement(body: String, sourceReference: String, onDone: () -> Unit = {}) {
        val displayName = (userProfileState.value as? UiState.Success)?.data?.displayName ?: "إدارة نور"
        viewModelScope.launch {
            val res = socialRepository.adminPublishAnnouncement(displayName, body, sourceReference)
            res.fold(
                onSuccess = {
                    _actionMessage.value = "تم نشر الإعلان الرسمي وتثبيته في المجتمع"
                    onDone()
                },
                onFailure = {
                    _actionMessage.value = it.message ?: "تعذّر نشر الإعلان"
                }
            )
        }
    }

    fun adminDeleteQuranRoom(roomId: String) {
        viewModelScope.launch {
            val res = socialRepository.adminDeleteQuranRoom(roomId)
            _actionMessage.value = if (res.isSuccess) "تم حذف حلقة التلاوة" else "تعذّر حذف الحلقة"
        }
    }

    fun adminResolveSupportTicket(ticketId: String, status: String, responseNote: String) {
        viewModelScope.launch {
            val res = socialRepository.adminResolveSupportTicket(ticketId, status, responseNote)
            _actionMessage.value = if (res.isSuccess) "تم الرد على التذكرة وتحديث حالتها" else "تعذّر تحديث التذكرة"
        }
    }

    private suspend fun <T> handleStreamError(
        tag: String,
        error: Throwable,
        collector: kotlinx.coroutines.flow.FlowCollector<UiState<T>>
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w("NourVM", "Error observing $tag", rootError)
        collector.emit(UiState.Error(rootError.message ?: "تعذّر تحميل البيانات"))
    }
}
