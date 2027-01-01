package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Surface
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import com.example.ui.theme.XBlack
import com.example.ui.theme.XBorderGray
import com.example.ui.theme.XGraySecondary
import com.example.ui.theme.XWhite
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.local.AppLanguage
import com.example.data.local.BundledOfflineLibrary
import com.example.data.local.NetworkConnectivityMonitor
import com.example.data.local.NourPreferencesStore
import com.example.data.local.OfflineIslamicCache
import com.example.data.local.QuranAudioManager
import com.example.data.network.NetworkModule
import com.example.data.repository.IslamicContentRepository
import com.example.data.repository.NourSocialRepository
import com.example.data.repository.NourUserRepository
import com.example.domain.NourStrings
import com.example.model.UiState
import com.example.ui.auth.AuthScreen
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.OfflineModeBanner
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AdhkarScreen
import com.example.ui.screens.CommunityVideoScreen
import com.example.ui.screens.ExploreSearchScreen
import com.example.ui.screens.FirstLaunchAgreementScreen
import com.example.ui.screens.HadithScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LearnScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.OfflineReaderShell
import com.example.ui.screens.OwnerControlCenterScreen
import com.example.ui.screens.PrayerCalendarScreen
import com.example.ui.screens.QuranScreen
import com.example.ui.screens.RemindersProfileScreen
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.NourTheme
import com.example.viewmodel.NourViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings

enum class NourDestination(
    val route: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector
) {
    HOME("home", Icons.Rounded.Home, Icons.Outlined.Home),
    MESSAGES("messages", Icons.Rounded.Forum, Icons.Outlined.Forum),
    QURAN("quran", Icons.Rounded.AutoStories, Icons.Outlined.AutoStories),
    COMMUNITY("community", Icons.Rounded.PlayCircle, Icons.Outlined.PlayCircle),
    MORE_PRAYER("prayer_calendar", Icons.Rounded.AccessTime, Icons.Outlined.AccessTime),
    ACCOUNT("account", Icons.Rounded.AccountCircle, Icons.Outlined.AccountCircle),
    // Secondary screens reached from Home / Account hub
    HADITH("hadith", Icons.Rounded.MenuBook, Icons.Outlined.MenuBook),
    ADHKAR("adhkar", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    LEARN("learn", Icons.Rounded.School, Icons.Outlined.School),
    REMINDERS("reminders", Icons.Rounded.NotificationsActive, Icons.Outlined.NotificationsActive),
    SEARCH("search", Icons.Rounded.Search, Icons.Outlined.Search),
    OWNER_PANEL("owner_panel", Icons.Rounded.AdminPanelSettings, Icons.Outlined.AdminPanelSettings);

    fun label(lang: AppLanguage): String = when (this) {
        HOME -> NourStrings.navHome(lang)
        MESSAGES -> NourStrings.navMessages(lang)
        QURAN -> NourStrings.navQuran(lang)
        COMMUNITY -> NourStrings.navCommunity(lang)
        MORE_PRAYER -> NourStrings.navPrayer(lang)
        ACCOUNT -> NourStrings.navAccount(lang)
        HADITH -> NourStrings.navHadith(lang)
        ADHKAR -> NourStrings.navAdhkar(lang)
        LEARN -> NourStrings.navLearn(lang)
        REMINDERS -> NourStrings.navReminders(lang)
        SEARCH -> NourStrings.navSearch(lang)
        OWNER_PANEL -> when (lang) {
            AppLanguage.FR -> "Contrôle"
            AppLanguage.EN -> "Owner"
            AppLanguage.AR -> "المالك"
        }
    }
}

@Composable
fun AppContent() {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        NetworkModule.initCache(context)
        runCatching {
            val dbId = context.getString(R.string.firestore_database_id)
            FirebaseFirestore.getInstance(dbId).firestoreSettings = firestoreSettings {
                setLocalCacheSettings(persistentCacheSettings {
                    setSizeBytes(100L * 1024L * 1024L)
                })
            }
        }
    }
    val preferencesStore = remember(context) { NourPreferencesStore(context) }
    val localSettings by preferencesStore.settingsFlow.collectAsStateWithLifecycle()
    val policyAccepted = localSettings.acceptedPolicyVersion == NourPreferencesStore.CURRENT_POLICY_VERSION &&
        localSettings.acceptedPolicyTimestamp > 0L

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var offlineGuestMode by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) offlineGuestMode = false
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (!policyAccepted) {
        NourTheme(
            darkTheme = localSettings.darkModeEnabled,
            cosmeticTheme = localSettings.cosmeticTheme,
            language = localSettings.language,
            fontScaleMultiplier = localSettings.fontScale
        ) {
            LiquidGlassBackdrop(
                cosmeticTheme = localSettings.cosmeticTheme,
                modifier = Modifier.fillMaxSize()
            ) {
                FirstLaunchAgreementScreen(
                    selectedLanguage = localSettings.language,
                    onSelectLanguage = { preferencesStore.setLanguage(it) },
                    onAcceptPolicy = { preferencesStore.acceptCurrentPolicy() }
                )
            }
        }
        return
    }

    val user = currentUser
    if (user == null) {
        NourTheme(
            darkTheme = localSettings.darkModeEnabled,
            cosmeticTheme = localSettings.cosmeticTheme,
            language = localSettings.language,
            fontScaleMultiplier = localSettings.fontScale
        ) {
            LiquidGlassBackdrop(
                cosmeticTheme = localSettings.cosmeticTheme,
                modifier = Modifier.fillMaxSize()
            ) {
                if (offlineGuestMode) {
                    OfflineReaderShell(
                        preferencesStore = preferencesStore,
                        onRequestSignIn = { offlineGuestMode = false }
                    )
                } else {
                    AuthScreen(
                        onAuthSuccess = {
                            currentUser = Firebase.auth.currentUser
                        },
                        onContinueOffline = {
                            offlineGuestMode = true
                        }
                    )
                }
            }
        }
    } else {
        key(user.uid) {
            NourAuthenticatedShell(
                currentUserId = user.uid,
                displayName = user.displayName ?: "مسلم",
                preferencesStore = preferencesStore
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NourAuthenticatedShell(
    currentUserId: String,
    displayName: String,
    preferencesStore: NourPreferencesStore
) {
    val context = LocalContext.current
    val connectivityMonitor = remember(context) { NetworkConnectivityMonitor(context) }
    val offlineCache = remember(context) { OfflineIslamicCache(context) }
    val bundledLibrary = remember(context) { BundledOfflineLibrary(context) }
    DisposableEffect(connectivityMonitor) {
        onDispose { connectivityMonitor.unregister() }
    }
    val viewModel: NourViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                NourViewModel(
                    appContext = app.applicationContext,
                    preferencesStore = preferencesStore,
                    quranAudioManager = QuranAudioManager(app.applicationContext, preferencesStore),
                    userRepository = NourUserRepository(db),
                    socialRepository = NourSocialRepository(db),
                    contentRepository = IslamicContentRepository(
                        offlineCache = offlineCache,
                        bundledLibrary = bundledLibrary,
                        isOnlineCheck = { connectivityMonitor.checkCurrentConnectivity() }
                    ),
                    currentUserId = currentUserId,
                    initialDisplayName = displayName,
                    connectivityMonitor = connectivityMonitor
                )
            }
        }
    )
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val offlinePackStatus by viewModel.offlinePackStatus.collectAsStateWithLifecycle()

    val localSettings by viewModel.localSettingsState.collectAsStateWithLifecycle()
    val quranAudioState by viewModel.quranAudioState.collectAsStateWithLifecycle()
    val translationEdition by viewModel.translationEdition.collectAsStateWithLifecycle()
    val translationsMap by viewModel.translationsMap.collectAsStateWithLifecycle()
    val profileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val bookmarksState by viewModel.bookmarksState.collectAsStateWithLifecycle()
    val todayLogState by viewModel.todayLogState.collectAsStateWithLifecycle()
    val reminderSettingsState by viewModel.reminderSettingsState.collectAsStateWithLifecycle()
    val watchLibraryState by viewModel.watchLibraryState.collectAsStateWithLifecycle()
    val subscriptionsState by viewModel.subscriptionsState.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val videosState by viewModel.videosState.collectAsStateWithLifecycle()
    val activeComments by viewModel.activeCommentsState.collectAsStateWithLifecycle()
    val quranRoomsState by viewModel.quranRoomsState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val postsState by viewModel.postsState.collectAsStateWithLifecycle()
    val publicProfilesState by viewModel.publicProfilesState.collectAsStateWithLifecycle()
    val blockedUsersState by viewModel.blockedUsersState.collectAsStateWithLifecycle()
    val myTicketsState by viewModel.myTicketsState.collectAsStateWithLifecycle()
    val myReportsState by viewModel.myReportsState.collectAsStateWithLifecycle()
    val adminReportsState by viewModel.adminReportsState.collectAsStateWithLifecycle()
    val allUsersAdminState by viewModel.allUsersAdminState.collectAsStateWithLifecycle()
    val adminTicketsState by viewModel.adminTicketsState.collectAsStateWithLifecycle()
    val likedVideoIds by viewModel.likedVideoIds.collectAsStateWithLifecycle()
    val sessionMinutes by viewModel.sessionMinutes.collectAsStateWithLifecycle()

    val selectedSurah by viewModel.selectedSurah.collectAsStateWithLifecycle()
    val selectedScholar by viewModel.selectedScholar.collectAsStateWithLifecycle()
    val surahAyahsState by viewModel.surahAyahsState.collectAsStateWithLifecycle()
    val selectedHadithCat by viewModel.selectedHadithCategory.collectAsStateWithLifecycle()
    val hadithsState by viewModel.hadithsState.collectAsStateWithLifecycle()

    val prayerSchedule by viewModel.prayerSchedule.collectAsStateWithLifecycle()
    val hijriToday by viewModel.hijriToday.collectAsStateWithLifecycle()
    val hijriCalendarGrid by viewModel.hijriCalendarGrid.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val bookmarks = (bookmarksState as? UiState.Success)?.data.orEmpty()
    val todayLog = (todayLogState as? UiState.Success)?.data
    val reminderSettings = (reminderSettingsState as? UiState.Success)?.data
    val watchLibrary = (watchLibraryState as? UiState.Success)?.data.orEmpty()
    val subscriptions = (subscriptionsState as? UiState.Success)?.data.orEmpty()
    val allVideos = (videosState as? UiState.Success)?.data.orEmpty()
    val allPosts = (postsState as? UiState.Success)?.data.orEmpty()
    val allRooms = (quranRoomsState as? UiState.Success)?.data.orEmpty()
    val publicProfiles = (publicProfilesState as? UiState.Success)?.data.orEmpty()
    val myReports = (myReportsState as? UiState.Success)?.data.orEmpty()
    val adminReports = (adminReportsState as? UiState.Success)?.data.orEmpty()
    val allUsersAdmin = (allUsersAdminState as? UiState.Success)?.data.orEmpty()
    val adminTickets = (adminTicketsState as? UiState.Success)?.data.orEmpty()
    val blockedUsers = (blockedUsersState as? UiState.Success)?.data.orEmpty()
    val blockedUserIds = remember(blockedUsers) { blockedUsers.map { it.blockedUserId }.toSet() }
    val myTickets = (myTicketsState as? UiState.Success)?.data.orEmpty()
    val unreadMessagesCount = remember(messagesState, currentUserId) {
        (messagesState as? UiState.Success)?.data?.count {
            it.recipientId == currentUserId && it.readAt == null
        } ?: 0
    }

    val lang = localSettings.language
    var currentDestination by remember { mutableStateOf(NourDestination.HOME) }
    val isFullScreenQuranReader = currentDestination == NourDestination.QURAN
    val hideTopBar = isFullScreenQuranReader ||
        currentDestination == NourDestination.SEARCH ||
        currentDestination == NourDestination.OWNER_PANEL
    var messagePrefillRecipient by remember { mutableStateOf<Pair<String, String>?>(null) }
    var prayerCalendarTab by remember { mutableIntStateOf(0) }
    var learnTab by remember { mutableIntStateOf(0) }
    var showPolicyViewer by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionMessage()
        }
    }

    BackHandler(enabled = showPolicyViewer || currentDestination != NourDestination.HOME) {
        if (showPolicyViewer) {
            showPolicyViewer = false
        } else {
            currentDestination = when (currentDestination) {
                NourDestination.HADITH,
                NourDestination.ADHKAR,
                NourDestination.LEARN,
                NourDestination.REMINDERS,
                NourDestination.OWNER_PANEL -> NourDestination.ACCOUNT
                else -> NourDestination.HOME
            }
        }
    }

    val primaryNavItems = listOf(
        NourDestination.HOME,
        NourDestination.MESSAGES,
        NourDestination.QURAN,
        NourDestination.COMMUNITY,
        NourDestination.MORE_PRAYER,
        NourDestination.ACCOUNT
    )

    val activeCosmeticTheme = localSettings.cosmeticTheme.ifBlank { profile?.cosmeticTheme ?: NourPreferencesStore.DEFAULT_COSMETIC_THEME }
    NourTheme(
        darkTheme = localSettings.darkModeEnabled,
        cosmeticTheme = activeCosmeticTheme,
        language = lang,
        fontScaleMultiplier = localSettings.fontScale
    ) {
        LiquidGlassBackdrop(
            cosmeticTheme = activeCosmeticTheme,
            modifier = Modifier.fillMaxSize()
        ) {
            if (showPolicyViewer) {
                FirstLaunchAgreementScreen(
                    selectedLanguage = lang,
                    onSelectLanguage = viewModel::setLanguage,
                    onAcceptPolicy = { showPolicyViewer = false },
                    readOnlyMode = true,
                    acceptedTimestampMillis = localSettings.acceptedPolicyTimestamp,
                    onDismissReadOnly = { showPolicyViewer = false }
                )
                return@LiquidGlassBackdrop
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    containerColor = Color.Transparent,
                    snackbarHost = {
                        SnackbarHost(snackbarHostState) { data ->
                            androidx.compose.material3.Snackbar(
                                snackbarData = data,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface,
                                actionColor = MaterialTheme.colorScheme.primary,
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
                            )
                        }
                    },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    topBar = {
                        if (!hideTopBar) {
                            Column {
                                TopAppBar(
                                    title = {
                                        Row(
                                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (activeCosmeticTheme == "x_classic") {
                                                Icon(
                                                    imageVector = Icons.Rounded.NightsStay,
                                                    contentDescription = "نور الإسلامي",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            Text(
                                                text = if (currentDestination == NourDestination.HOME) NourStrings.appTitle(lang) else currentDestination.label(lang),
                                                fontFamily = AmiriFontFamily,
                                                style = MaterialTheme.typography.headlineMedium
                                            )
                                            if (activeCosmeticTheme == "x_classic" && currentDestination == NourDestination.HOME) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Verified,
                                                    contentDescription = "منصة إسلامية موثقة",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    },
                                    actions = {
                                        if (isAdmin) {
                                            IconButton(
                                                onClick = { currentDestination = NourDestination.OWNER_PANEL },
                                                modifier = Modifier.testTag("topbar_owner_panel_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.AdminPanelSettings,
                                                    contentDescription = "لوحة تحكم المالك",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { currentDestination = NourDestination.SEARCH },
                                            modifier = Modifier.testTag("topbar_search_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Search,
                                                contentDescription = NourStrings.navSearch(lang),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(
                                            onClick = { currentDestination = NourDestination.LEARN },
                                            modifier = Modifier.testTag("topbar_learn_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.School,
                                                contentDescription = NourStrings.navLearn(lang),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(
                                            onClick = { currentDestination = NourDestination.REMINDERS },
                                            modifier = Modifier.testTag("topbar_reminders_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.NotificationsActive,
                                                contentDescription = NourStrings.navReminders(lang),
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    },
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = MaterialTheme.colorScheme.background,
                                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                                        actionIconContentColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
                            }
                        }
                    },
                    bottomBar = {
                        if (!useRail && !isFullScreenQuranReader) {
                            Column {
                                HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
                                NavigationBar(
                                    containerColor = MaterialTheme.colorScheme.background,
                                    tonalElevation = 0.dp
                                ) {
                                    primaryNavItems.forEach { dest ->
                                        NavigationBarItem(
                                            selected = currentDestination == dest,
                                            onClick = {
                                                if (dest == NourDestination.MESSAGES && currentDestination != NourDestination.MESSAGES) {
                                                    messagePrefillRecipient = null
                                                }
                                                currentDestination = dest
                                            },
                                            icon = {
                                                val selected = currentDestination == dest
                                                if (dest == NourDestination.MESSAGES && unreadMessagesCount > 0) {
                                                    androidx.compose.material3.BadgedBox(
                                                        badge = {
                                                            androidx.compose.material3.Badge(
                                                                containerColor = MaterialTheme.colorScheme.primary,
                                                                contentColor = MaterialTheme.colorScheme.onPrimary
                                                            ) {
                                                                Text(if (unreadMessagesCount > 9) "9+" else "$unreadMessagesCount")
                                                            }
                                                        }
                                                    ) {
                                                        Icon(
                                                            if (selected) dest.activeIcon else dest.inactiveIcon,
                                                            contentDescription = dest.label(lang)
                                                        )
                                                    }
                                                } else {
                                                    Icon(
                                                        if (selected) dest.activeIcon else dest.inactiveIcon,
                                                        contentDescription = dest.label(lang)
                                                    )
                                                }
                                            },
                                            label = { Text(dest.label(lang), maxLines = 1) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = if (activeCosmeticTheme == "x_classic") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimaryContainer,
                                                selectedTextColor = if (activeCosmeticTheme == "x_classic") MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.primary,
                                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                indicatorColor = if (activeCosmeticTheme == "x_classic") Color.Transparent else MaterialTheme.colorScheme.primaryContainer
                                            ),
                                            modifier = Modifier.testTag("nav_${dest.route}")
                                        )
                                    }
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail && !isFullScreenQuranReader && currentDestination != NourDestination.OWNER_PANEL) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.background
                            ) {
                                NourDestination.entries
                                    .filter { it != NourDestination.OWNER_PANEL || isAdmin }
                                    .forEach { dest ->
                                        NavigationRailItem(
                                            selected = currentDestination == dest,
                                            onClick = { currentDestination = dest },
                                            icon = {
                                                val selected = currentDestination == dest
                                                Icon(
                                                    if (selected) dest.activeIcon else dest.inactiveIcon,
                                                    contentDescription = dest.label(lang)
                                                )
                                            },
                                            label = { Text(dest.label(lang)) },
                                            colors = NavigationRailItemDefaults.colors(
                                                selectedIconColor = if (activeCosmeticTheme == "x_classic") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimaryContainer,
                                                selectedTextColor = if (activeCosmeticTheme == "x_classic") MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.primary,
                                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                                indicatorColor = if (activeCosmeticTheme == "x_classic") Color.Transparent else MaterialTheme.colorScheme.primaryContainer
                                            )
                                        )
                                    }
                            }
                            VerticalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outline)
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            if (!isOnline) {
                                OfflineModeBanner()
                            }
                            if (profile?.accountStatus == "banned" && currentDestination != NourDestination.OWNER_PANEL) {
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Block,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                        Text(
                                            text = "تم تقييد هذا الحساب مؤقتاً من النشر والتواصل${if (!profile.banReason.isBlank()) ": ${profile.banReason}" else "."}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                }
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                Crossfade(targetState = currentDestination, label = "nour_nav") { dest ->
                                    when (dest) {
                                    NourDestination.HOME -> HomeScreen(
                                        profile = profile,
                                        prayerSchedule = prayerSchedule,
                                        hijriToday = hijriToday,
                                        todayLog = todayLog,
                                        sessionMinutes = sessionMinutes,
                                        onNavigateToQuran = { surahNum ->
                                            if (surahNum != null) viewModel.selectSurah(surahNum)
                                            currentDestination = NourDestination.QURAN
                                        },
                                        onNavigateToHadith = { currentDestination = NourDestination.HADITH },
                                        onNavigateToAdhkar = { currentDestination = NourDestination.ADHKAR },
                                        onNavigateToPrayerCalendar = { tab ->
                                            prayerCalendarTab = tab
                                            currentDestination = NourDestination.MORE_PRAYER
                                        },
                                        onNavigateToLearn = { tab ->
                                            learnTab = tab
                                            currentDestination = NourDestination.LEARN
                                        },
                                        onNavigateToReminders = { currentDestination = NourDestination.REMINDERS },
                                        onNavigateToCommunity = { currentDestination = NourDestination.COMMUNITY },
                                        onNavigateToMessages = { currentDestination = NourDestination.MESSAGES },
                                        onNavigateToAccount = { currentDestination = NourDestination.ACCOUNT },
                                        onTogglePrayerLogged = viewModel::togglePrayerLogged,
                                        onExplainWord = viewModel::explainWord
                                    )

                                    NourDestination.MESSAGES -> MessagesScreen(
                                        currentUserId = currentUserId,
                                        messagesState = messagesState,
                                        onSendMessage = viewModel::sendMessage,
                                        onDeleteMessage = viewModel::deleteMessage,
                                        blockedUserIds = blockedUserIds,
                                        allowDirectMessages = localSettings.allowDirectMessages,
                                        onToggleAllowDms = { allow -> viewModel.setDataAndPrivacy(allowDirectMessages = allow) },
                                        onBlockUser = viewModel::toggleBlockUser,
                                        onMarkMessageRead = viewModel::markMessageRead,
                                        initialRecipientId = messagePrefillRecipient?.first.orEmpty(),
                                        initialRecipientName = messagePrefillRecipient?.second.orEmpty()
                                    )

                                    NourDestination.QURAN -> QuranScreen(
                                        allSurahs = viewModel.allSurahs,
                                        selectedSurah = selectedSurah,
                                        selectedScholar = selectedScholar,
                                        ayahsState = surahAyahsState,
                                        bookmarks = bookmarks,
                                        currentUserId = currentUserId,
                                        quranRoomsState = quranRoomsState,
                                        onSelectSurah = viewModel::selectSurah,
                                        onSelectScholar = viewModel::selectTafsirScholar,
                                        onExplainWord = viewModel::explainWord,
                                        onToggleBookmark = viewModel::toggleBookmark,
                                        onCreateRoom = viewModel::createQuranRoom,
                                        onJoinRoom = viewModel::joinQuranRoom,
                                        onCompleteRoom = viewModel::completeQuranRoom,
                                        onExitReader = { currentDestination = NourDestination.HOME },
                                        lastReadSurah = (profile?.lastSurahNumber?.toInt() ?: localSettings.lastSurahNumber).coerceIn(1, 114),
                                        lastReadAyah = (profile?.lastAyahNumber?.toInt() ?: localSettings.lastAyahNumber).coerceIn(1, 286),
                                        onSaveLastReadPosition = viewModel::saveLastReadPosition,
                                        readerFontSizeSp = localSettings.quranFontSizeSp,
                                        readerLineHeightMult = localSettings.quranLineHeightMult,
                                        readerTheme = localSettings.quranReaderTheme,
                                        displayMode = localSettings.quranDisplayMode,
                                        onChangeDisplayMode = viewModel::setQuranDisplayMode,
                                        onSaveReaderStyle = viewModel::saveQuranReaderStyle,
                                        audioState = quranAudioState,
                                        onAudioPlayPause = viewModel::audioPlayOrPause,
                                        onAudioSeek = viewModel::audioSeek,
                                        onAudioSelectReciter = viewModel::audioSelectReciter,
                                        onAudioSelectSpeed = viewModel::audioSelectSpeed,
                                        onAudioDownloadOffline = viewModel::audioDownloadOffline,
                                        onAudioDeleteOffline = viewModel::audioDeleteOffline,
                                        translationEdition = translationEdition,
                                        translationsMap = translationsMap,
                                        onSelectTranslation = viewModel::selectTranslationEdition,
                                        dailyQuranGoal = localSettings.dailyQuranGoalVerses,
                                        versesReadToday = (todayLog?.quranVersesRead ?: 0L).toInt(),
                                        onMarkGoalProgress = viewModel::incrementQuranGoalProgress,
                                        onGetPageAndJuz = viewModel::getMushafPageAndJuz,
                                        onSearchAllQuran = viewModel::searchAllQuran
                                    )

                                    NourDestination.COMMUNITY -> CommunityVideoScreen(
                                        currentUserId = currentUserId,
                                        profile = profile,
                                        videosState = videosState,
                                        activeComments = activeComments,
                                        likedVideoIds = likedVideoIds,
                                        watchLibrary = watchLibrary,
                                        subscriptions = subscriptions,
                                        onSelectVideoForComments = viewModel::selectVideoForComments,
                                        onAddComment = viewModel::addVideoComment,
                                        onToggleLike = viewModel::toggleVideoLike,
                                        onRecordWatched = viewModel::recordVideoWatched,
                                        onToggleWatchLater = viewModel::toggleWatchLater,
                                        onToggleSubscribe = viewModel::toggleSubscribe,
                                        onPublishVideo = viewModel::publishVideo,
                                        onSubmitReport = { tType, tId, tTitle, kind, reason, evidence ->
                                            viewModel.submitReportOrAppeal(tType, tId, tTitle, kind, reason, evidence)
                                        },
                                        postsState = postsState,
                                        blockedUserIds = blockedUserIds,
                                        postDraftText = localSettings.postDraftText,
                                        onSavePostDraft = viewModel::savePostDraft,
                                        onCreatePost = viewModel::createPost,
                                        onTogglePostLike = viewModel::togglePostLike,
                                        onVotePoll = viewModel::votePoll,
                                        onDeletePost = viewModel::deletePost,
                                        onBlockUser = viewModel::toggleBlockUser,
                                        onOpenSearch = { currentDestination = NourDestination.SEARCH }
                                    )

                                    NourDestination.MORE_PRAYER -> PrayerCalendarScreen(
                                        initialTab = prayerCalendarTab,
                                        prayerSchedule = prayerSchedule,
                                        hijriToday = hijriToday,
                                        hijriCalendarGrid = hijriCalendarGrid,
                                        adhanPrefs = localSettings.adhanPrefs,
                                        onUpdateLocation = viewModel::updateUserLocation,
                                        onUpdateAdhanPrefs = viewModel::saveAdhanPreferences,
                                        onShiftHijriMonth = viewModel::shiftHijriMonth,
                                        hasExplicitLocation = localSettings.hasExplicitLocation,
                                        onResetAutoLocation = viewModel::resetToAutoTimezoneLocation
                                    )

                                    NourDestination.ACCOUNT -> AccountScreen(
                                        currentUserId = currentUserId,
                                        profile = profile,
                                        isAdmin = isAdmin,
                                        sessionMinutes = sessionMinutes,
                                        allVideos = allVideos,
                                        watchLibrary = watchLibrary,
                                        myReports = myReports,
                                        adminReports = adminReports,
                                        onClaimMilestone = viewModel::claimMilestone,
                                        onUpdateAppearanceAndWellbeing = viewModel::updateAppearanceAndWellbeing,
                                        onDeleteVideo = viewModel::deleteVideo,
                                        onRemoveWatchEntry = viewModel::removeWatchLibraryEntry,
                                        onSubmitReport = { tType, tId, tTitle, kind, reason, evidence ->
                                            viewModel.submitReportOrAppeal(tType, tId, tTitle, kind, reason, evidence)
                                        },
                                        onAdminResolveReport = viewModel::adminResolveReport,
                                        onAdminModerateVideo = viewModel::adminModerateVideo,
                                        onNavigateToHadith = { currentDestination = NourDestination.HADITH },
                                        onNavigateToAdhkar = { currentDestination = NourDestination.ADHKAR },
                                        onNavigateToLearn = { currentDestination = NourDestination.LEARN },
                                        onNavigateToReminders = { currentDestination = NourDestination.REMINDERS },
                                        onNavigateToCommunity = { currentDestination = NourDestination.COMMUNITY },
                                        posts = allPosts,
                                        bookmarks = bookmarks,
                                        subscriptionsCount = subscriptions.size.toLong(),
                                        onDeletePost = viewModel::deletePost,
                                        onRemoveBookmarkById = viewModel::removeBookmarkById,
                                        onOpenQuranSurah = { surahNum ->
                                            viewModel.selectSurah(surahNum)
                                            currentDestination = NourDestination.QURAN
                                        },
                                        onUpdateSocialProfileDetails = viewModel::updateSocialProfileDetails,
                                        onUpdateProfileMediaPaths = viewModel::updateProfileMediaPaths,
                                        localSettings = localSettings,
                                        downloadedAudioBytes = quranAudioState.downloadedSurahsBytes,
                                        myTickets = myTickets,
                                        onChangeLanguage = viewModel::setLanguage,
                                        onChangeFontScale = viewModel::setFontScale,
                                        onChangeDataAndPrivacy = { auto, saver, dms, vis ->
                                            viewModel.setDataAndPrivacy(auto, saver, dms, vis)
                                        },
                                        onClearAudioAndCache = viewModel::clearAllAudioDownloads,
                                        onExportDataJson = viewModel::exportUserDataJson,
                                        onConfirmDeleteAccount = {
                                            viewModel.deleteAccountAndSignOut {
                                                Firebase.auth.signOut()
                                            }
                                        },
                                        onOpenPolicyViewer = { showPolicyViewer = true },
                                        onSubmitSupportTicket = viewModel::submitSupportTicket,
                                        onOpenOwnerPanel = { currentDestination = NourDestination.OWNER_PANEL },
                                        offlinePackStatus = offlinePackStatus,
                                        onDownloadOfflinePack = viewModel::downloadFullOfflinePack
                                    )

                                    NourDestination.HADITH -> HadithScreen(
                                        selectedCategory = selectedHadithCat,
                                        hadithsState = hadithsState,
                                        bookmarks = bookmarks,
                                        onSelectCategory = viewModel::selectHadithCategory,
                                        onExplainWord = viewModel::explainWord,
                                        onToggleBookmark = viewModel::toggleBookmark
                                    )

                                    NourDestination.ADHKAR -> AdhkarScreen(
                                        getAdhkarForCategory = viewModel::getAdhkar,
                                        todayLog = todayLog,
                                        onToggleDhikrCompleted = viewModel::toggleDhikrCompleted
                                    )

                                    NourDestination.LEARN -> LearnScreen(
                                        initialTab = learnTab,
                                        tajweedRules = viewModel.tajweedRules,
                                        islamicLessons = viewModel.islamicLessons,
                                        bookmarks = bookmarks,
                                        onToggleBookmark = viewModel::toggleBookmark,
                                        onRemoveBookmarkById = viewModel::removeBookmarkById
                                    )

                                    NourDestination.REMINDERS -> RemindersProfileScreen(
                                        profile = profile,
                                        reminderSettings = reminderSettings,
                                        adhanPrefs = localSettings.adhanPrefs,
                                        selectedScholar = selectedScholar,
                                        onSelectScholar = viewModel::selectTafsirScholar,
                                        onSaveReminders = { updated ->
                                            viewModel.saveAndScheduleReminders(context, updated)
                                        },
                                        onSaveAdhanPreferences = viewModel::saveAdhanPreferences
                                    )

                                    NourDestination.SEARCH -> ExploreSearchScreen(
                                        currentUserId = currentUserId,
                                        publicProfiles = publicProfiles,
                                        videos = allVideos,
                                        posts = allPosts,
                                        activeComments = activeComments,
                                        likedVideoIds = likedVideoIds,
                                        watchLibrary = watchLibrary,
                                        subscriptions = subscriptions,
                                        blockedUserIds = blockedUserIds,
                                        recentSearches = localSettings.recentSearches,
                                        onSaveRecentSearch = viewModel::addRecentSearch,
                                        onRemoveRecentSearch = viewModel::removeRecentSearch,
                                        onClearRecentSearches = viewModel::clearRecentSearches,
                                        onBack = { currentDestination = NourDestination.HOME },
                                        onMessageFriend = { uid, name ->
                                            messagePrefillRecipient = uid to name
                                            currentDestination = NourDestination.MESSAGES
                                        },
                                        onToggleSubscribe = viewModel::toggleSubscribe,
                                        onBlockUser = viewModel::toggleBlockUser,
                                        onSelectVideoForComments = viewModel::selectVideoForComments,
                                        onAddComment = viewModel::addVideoComment,
                                        onRecordVideoWatched = viewModel::recordVideoWatched,
                                        onToggleVideoLike = viewModel::toggleVideoLike,
                                        onToggleWatchLater = viewModel::toggleWatchLater,
                                        onTogglePostLike = viewModel::togglePostLike,
                                        onVotePoll = viewModel::votePoll,
                                        onSubmitReport = { tType, tId, tTitle, kind, reason, evidence ->
                                            viewModel.submitReportOrAppeal(tType, tId, tTitle, kind, reason, evidence)
                                        }
                                    )
                                    NourDestination.OWNER_PANEL -> OwnerControlCenterScreen(
                                        currentUserId = currentUserId,
                                        isAdmin = isAdmin,
                                        allUsers = allUsersAdmin,
                                        allPosts = allPosts,
                                        allVideos = allVideos,
                                        allRooms = allRooms,
                                        adminReports = adminReports,
                                        adminTickets = adminTickets,
                                        onBack = { currentDestination = NourDestination.ACCOUNT },
                                        onSetUserBan = viewModel::adminSetUserBan,
                                        onSetUserVerified = viewModel::adminSetUserVerified,
                                        onDeleteUserAccountData = viewModel::adminDeleteUserAccountData,
                                        onModeratePost = viewModel::adminModeratePost,
                                        onDeletePost = viewModel::deletePost,
                                        onModerateVideo = viewModel::adminModerateVideo,
                                        onDeleteVideo = viewModel::deleteVideo,
                                        onResolveReport = viewModel::adminResolveReport,
                                        onResolveTicket = viewModel::adminResolveSupportTicket,
                                        onCompleteRoom = viewModel::completeQuranRoom,
                                        onDeleteRoom = viewModel::adminDeleteQuranRoom,
                                        onPublishAnnouncement = viewModel::adminPublishAnnouncement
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
}
