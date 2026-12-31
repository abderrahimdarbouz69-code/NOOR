# NOOR (`نور`) — Upgrade & Feature Integration Documentation

## 1. Original Project Inspection & Backup
- An exact unmodified backup of the original project (`app/src`, `firestore.rules`, `firebase-blueprint.json`, `firebase.json`, `app/build.gradle.kts`, `settings.gradle.kts`, `metadata.json`) is preserved in `.backup_original_noor/` (added to `.gitignore`).
- All upgrades were implemented incrementally on top of the existing Kotlin + Jetpack Compose + Firebase project (`applicationId`: `com.aistudio.nourislamic.kqzmpw`, Firestore DB ID: `ai-studio-android-2fafb226-6099-44b6-8028-e72804548578`).
- Zero existing features were deleted. All v1 features are preserved: Google Sign-In via Jetpack Credential Manager, continuous Mushaf Quran reader with inline Arabic-Indic markers and touch-to-explain gestures (1-tap word, 2-tap Tafsir only), Hadith library (1-tap word, 3-tap Sharh only), Daily Adhkar with Tasbih counters, Prayer Times + Qibla bearing, Umm al-Qura Hijri/Gregorian calendar, Tajweed rules, Islamic lessons, bookmarks, and local alarm reminders.

## 2. Architecture & Design Upgrade
- **Premium Liquid Glass Dark Mode** (default, with live Dark/Light mode toggle in My Account): Obsidian black (`#050A09`), translucent emerald glass cards with specular rims, crisp white typography, and burnished gold accents (`#E3C059`).
- **Arabic RTL & Typography**: Full RTL layout direction (`LayoutDirection.Rtl`) with bundled `Cairo` and `Amiri` `.ttf` fonts.
- **Responsive Navigation**: 6 primary tabs (`الرئيسية` Home, `الرسائل` Messages, `القرآن` Quran, `المجتمع` Community, `الصلاة` Prayer, `حسابي` My Account) using `NavigationBar` on compact screens and `NavigationRail` on expanded screens (`>= 600.dp`).

## 3. Implemented Features
### Islamic Video Platform (`CommunityVideoScreen.kt` & `CommunityVideoDialogs.kt`)
- Long-form videos and vertical Islamic Shorts with format and category filters.
- Real Android `VideoView` player for local picked `content://` URIs and HTTPS MP4/WebM URLs.
- Creator Studio upload flow using the zero-permission Android Photo Picker (`PickVisualMedia`), inspecting MIME type, file size, width/height, and orientation via `ContentResolver` & `MediaMetadataRetriever`.
- Strict validation enforced both client-side (`NourPlatformRules.validateVideoUploadSpecs`) and server-side (`firestore.rules`):
  - Allowed MIME types: `video/mp4`, `video/webm` only.
  - Maximum file size: `10 GB` (`10,737,418,240` bytes).
  - Minimum resolution: strictly higher than `360p` (e.g., 480p, 720p, 1080p+).
  - Mandatory No-Music and copyright/license attestations.
- Likes, comments, sharing (`Intent.ACTION_SEND`), creator subscriptions, Watch Later, Watch History, offline availability indicators for local picked files, Verified Islamic Content badge, `verified_source` vs `personal_reflection` labels, and Community Rules & Proportional Penalties dialog.

### Content Moderation, Reporting & Appeals
- Smart client-side Islamic content & No-Music policy filter (`NourPlatformRules.evaluateContentPolicy`). Content triggering a warning is routed to `pending_review` for human moderation with a clear Arabic explanation.
- Reporting dialog for music, inappropriate content, copyright infringement, inaccurate religious references, and policy violations.
- Appeals submission flow for disputed removals, with transparent status tracking (`pending`, `reviewing`, `resolved`, `dismissed`).
- Human Moderation Dashboard visible exclusively to users listed in the read-only `/admins/{uid}` Firestore collection.

### NOOR Rewards & Achievement System
- Automatic daily streak check-in (`recordDailyCheckInAndStreak`) on API 24+.
- Anti-duplicate claimable milestones:
  - 7 consecutive days: **50 points**
  - 30 consecutive days: **100 points (= Verified Badge unlocked)**
  - 90 consecutive days: **200 points**
  - 180 consecutive days: **500 points**
- Cosmetic profile themes unlocked by points (`روضة الزمرد`, `الذهب الملكي`, `سماء الفجر`, `نفحة المدينة`).
- Server-side rules prevent jumping more than +500 points in one update or enabling `verifiedBadge` below 100 points.

### Quran Reading Rooms (`QuranReadingRoomsPanel.kt`)
- Integrated tab switcher inside the Quran screen alongside the untouched continuous Mushaf reader.
- Users can create group reading rooms for a chosen Surah, browse active rooms, join (incrementing participant count safely), and open the target Surah directly in the Mushaf.

### Participant-Scoped Messages (`MessagesScreen.kt`)
- Real Firestore messaging supporting direct messages (via participant UID) and personal faith notes, filtered by the No-Music/policy check and strictly isolated by `participantIds`.

### Home & My Account Hub (`HomeScreen.kt`, `AccountScreen.kt`, `AccountModerationSection.kt`)
- Daily Islamic Knowledge carousel with cited authentic sources.
- Creator Studio analytics (videos, views, likes, comments, delete own videos).
- Watch Later & Watch History lists.
- Parental Safety mode (hides non-approved/pending content).
- Digital Wellbeing live session tracker and daily time limit slider (15–240 minutes).
- Safe Google Sign-Out clearing Credential Manager state inside `NonCancellable`.

## 4. Permissions & Google Play Policy Compliance
- No broad storage permissions (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`) are declared or requested.
- Video selection uses the zero-permission Android System Photo Picker (`ActivityResultContracts.PickVisualMedia`).
- Optional `CAMERA` and `RECORD_AUDIO` permissions are declared with `uses-feature required="false"` and requested at runtime only when tapped by the user.
- Existing `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_COARSE_LOCATION`, `POST_NOTIFICATIONS`, and `RECEIVE_BOOT_COMPLETED` permissions are preserved.

## 5. Security Rules & Verification
- Zero-trust `firestore.rules` deployed to database `ai-studio-android-2fafb226-6099-44b6-8028-e72804548578`.
- Fixed operator precedence bug in `match /quran_rooms/{roomId}` `allow update` by enclosing both `||` branches in parentheses.
- Replaced ternary optional field check in `users` update rule with safe `.get('rewardPoints', 0)` defaults.
- **8/8** automated tests passed against the Firestore Emulator (`firestore.test.js`), covering policy/language fields, `blocks`, `posts`/`polls`, participant-only message `readAt`, and `support_tickets`.
- Verified zero occurrences of `signInAnonymously`, `signInWithEmailAndPassword`, or broad media storage permissions in `app/src/main/`.

## 6. Pass 2 Upgrade Additions
- **Mandatory First-Launch Legal Gate (`FirstLaunchAgreementScreen.kt`)**: Displays Terms of Service, Privacy Policy, Community Rules, and Android alarm reliability notice; checkbox starts unchecked, button stays disabled until explicitly checked, stores policy version (`2.0.0`) & timestamp locally and syncs to Firestore. Also viewable in read-only mode from Settings.
- **Trilingual Localization & Accessibility (`NourLocalization.kt`, `Theme.kt`, `NourPreferencesStore.kt`)**: Instant switching between **Arabic (RTL)**, **French (LTR)**, and **English (LTR)** plus adjustable font scale (`0.85x–1.35x`) and Dark/Light mode.
- **Adhan & Independent Fajr Pre-Alarm (`NourReminderScheduler.kt`, `NourReminderReceiver.kt`, `AdhanAudioPlayer.kt`)**: Per-prayer Adhan toggles, master mute, custom local MP3 picker (`OpenDocument`), Test/Stop buttons, weekly Friday reminder, automatic rescheduling on `BOOT_COMPLETED`/`TIMEZONE_CHANGED`/`TIME_SET`/`MY_PACKAGE_REPLACED`, exact-alarm & battery-optimization health diagnostics, and an **independent 30-min-before-Fajr alarm enabled by default that is never silenced by Adhan mute**.
- **Prayer Calculation Methods & Live Qibla Compass (`PrayerCalendarScreen.kt`, `QiblaCompassCard.kt`)**: 5 calculation methods (Umm al-Qura, MWL, Egypt, ISNA, Karachi), independent per-prayer minute offsets, local mosque label override, and real `SensorManager` (accelerometer + magnetometer) Qibla compass with `DisplayManager` rotation remapping and figure-8 calibration warning.
- **Quran Audio Player, Offline MP3s, Verse Search, Translations & Daily Goal (`QuranAudioManager.kt`, `QuranAudioPlayerBar.kt`, `QuranScreen.kt`)**: Multiple reciters (Alafasy, Al-Husary, Al-Minshawi, Abdul Basit), playback speed (`0.75x–1.5x`), auto-resume, real offline MP3 downloads into `filesDir/quran_audio/`, current-surah verse search, clearly labeled EN (`en.sahih`) and FR (`fr.hamidullah`) translations, and daily reading goal progress.
- **Hadith Search & Digital Tasbeeh (`HadithScreen.kt`, `AdhkarScreen.kt`)**: Live search across Hadith matn, title, narrator, and reference; standalone Digital Tasbeeh (`33`/`99`/`100` target).
- **Social Posts, Polls & Drafts (`SocialPostsSection.kt`)**: Text posts, polls, story notes, hashtag filtering, local draft persistence, likes, voting, share, report, and block.
- **Enhanced Private Messaging (`MessagesScreen.kt`)**: Reply-to quotes, delivery/read check indicators (`readAt`), local voice note recording (`RECORD_AUDIO` runtime permission + `.m4a` playback), block user, and receive-DM privacy toggle.
- **Settings & Privacy Hub (`SettingsPrivacySection.kt`)**: Real internal audio & cache byte counter + cleaner, JSON personal data export (`Intent.ACTION_SEND`), account deletion confirmation dialog, support/complaint/suggestion ticket tracker, policy viewer, and backend health summary.
- **Fresh APK Archive**: Built and packaged as `Nour-debug-apk.zip` (29 MB).

## 7. Pass 3 Upgrade Additions — Social Profile Page & Dedicated Full-Screen Quran Reader
- **Modern Social Profile Page (`AccountScreen.kt`, `ProfileHeaderCard.kt`, `ProfileDialogs.kt`, `ProfileMediaHelper.kt`)**:
  - Cover/banner image & overlapping profile photo with upload/change/remove controls using zero-permission `ActivityResultContracts.PickVisualMedia` (copied into `filesDir/profile_media/`). Note: cross-device image sync requires enabling Firebase Cloud Storage.
  - Unique `@username` reservation enforced server-side via atomic Firestore transaction on `/usernames/{username}` (rejects invalid format, duplicates, and takeover attempts).
  - Full display name, bio, clickable optional website/social link, followers/following/posts stats row, official verification badge, public/private account indicator, Edit Profile dialog, Share Profile (`Intent.ACTION_SEND`), and real scannable QR code (`ZXing`).
  - Tabbed content inside profile: **Posts** (`المنشورات`), **Videos** (`المرئيات`), **Stories** (`القصص`), and **owner-only Saved & Collections** (`المحفوظات`).
  - Existing Islamic Library shortcuts, Rewards, Cosmetic Themes, Creator Studio Analytics, Watch Library, Wellbeing & Safety, Moderation & Appeals, Settings/Privacy hub, and safe Google Sign-Out preserved in a clean collapsible Settings & Privacy hub.
- **Dedicated Full-Screen Quran Reading Sanctuary (`QuranScreen.kt`, `QuranAyahCard.kt`, `QuranReaderSheets.kt`)**:
  - Hides global `TopAppBar` and `NavigationBar`/`NavigationRail` while reading the Quran so readers have a calm, distraction-free full-screen experience with safe system bar insets.
  - Renders every verse as an **individually selectable `LazyColumn` item** keyed by `ayah.referenceKey` (`"2:10"`, `"2:50"`, ...), supporting long Surahs like **Surah Al-Baqarah (286 verses)** cleanly without giant combined blocks or lag.
  - **Inline Tafsir Directly Below the Selected Verse**: Tapping any verse or its `تفسير` button opens its scholarly Tafsir immediately beneath that exact verse while keeping the authentic Quran text visible above, displaying scholar author & source book, expand/collapse for long Tafsir, close button, quick scholar switcher (`ابن كثير`, `الطبري`, `القرطبي`, `الميسر`), and **multiple verses open simultaneously**. Switching scholars keeps the previous verses visible during refresh so scroll position never jumps.
  - Surah Index sheet with all **114 surahs**, search, **Jump to Verse #**, automatic debounced last reading position saving + **Resume reading** banner, and per-verse bookmarks.
  - Reading Settings sheet with **4 reading themes** (`DARK_EMERALD`, `AMOLED_NIGHT`, `WARM_SEPIA`, `LIGHT_CRISP`), Arabic font size (`18–40sp`), line spacing (`1.4x–2.5x`), translation EN/FR/Off (clearly separated from authentic Quran text), audio reciter player, and Reading Rooms toggle.
- **Security Rules & Testing**:
  - Updated and deployed `firestore.rules` with `/usernames/{username}` uniqueness collection and optional social profile fields (`username`, `bio`, `websiteUrl`, `avatarLocalPath`, `avatarUrl`, `coverLocalPath`, `followersCount`, `followingCount`).
  - **9/9** Firestore emulator tests passed (`firestore.test.js`), `CLEAN_AUDIT` passed, `compile_applet` succeeded, and `Nour-debug-apk.zip` (29 MB) rebuilt cleanly.

## 8. Pass 4 Upgrade Additions — Unified YouTube-Style Search (Friends, Videos & Posts)
- **Arabic & Latin Smart Search Engine (`ArabicSearchUtils.kt`)**:
  - Normalizes Arabic diacritics, hamzas, taa marbuta, alif maqsura, leading `@`/`#`, and Latin casing for reliable matching.
  - Builds a unified friend directory merging `/public_profiles` with creators/authors discovered across `videos` and `posts`, deduplicated by `userId`.
  - Scores and ranks relevance across `@username`, display name, bio, city, website, user ID, video titles/descriptions/categories/sources, and post text/polls/hashtags.
- **YouTube-Style Unified Search Screen (`ExploreSearchScreen.kt` & `SearchProfilePreviewSheet.kt`)**:
  - Sticky pill search bar with back/clear buttons, live filtering, edge-to-edge `statusBarsPadding()`, and 4 filter chips (`الكل`, `الأشخاص`, `الفيديوهات`, `المنشورات`).
  - Accessible via the top app bar search icon (`topbar_search_button`) and the clickable pill search bar inside Community (`community_search_pill`).
  - Persistent recent search history (`NourPreferencesStore`), trending suggestions, and horizontal suggested friends carousel.
  - Friend cards open `PublicProfilePreviewSheet` with avatar, verified badge, privacy indicator, follow/unfollow, pre-filled direct message (`MessagesScreen`), share, block, and friend's videos/posts tabs.
  - Video results open directly in the full `VideoPlayerDialog` with comments, like, watch later, share, and report. Post results support like, poll voting, share, and report.
- **Connected Grouped Mushaf & Full-Page Tafsir (`MushafGroupedPageCard.kt`, `TafsirFullPageSheet.kt`, `QuranScreen.kt`)**:
  - Renders Surahs as **continuous connected Mushaf paragraphs** with ornate golden inline markers `﴿١﴾ ﴿٢﴾ ...` (short Surahs `<= 30` verses on a single connected page; longer Surahs smoothly chunked into 16-verse pages).
  - Single tap on a word opens its meaning banner with quick actions (`تفسير الآية` inline, `صفحة التفسير الكاملة`, bookmark); single tap on a verse marker `﴿N﴾` or double-tap on a verse toggles inline Tafsir **directly beneath that exact verse** while keeping the rest of the Surah flowing continuously.
  - Added dedicated **`TafsirFullPageScreen`** with large gold-framed Uthmani verse header, word-by-word meaning chips, scholar tabs (`ابن كثير`, `الطبري`, `القرطبي`, `الميسر`), full un-truncated Tafsir, optional translation, bookmark/share, and Prev/Next verse navigation.
- **Automatic Offline Adhan & Prayer Times (`PrayerTimeCalculator.kt`, `NourPreferencesStore.kt`, `IslamicContentRepository.kt`, `NourViewModel.kt`, `NourReminderReceiver.kt`, `PrayerCalendarScreen.kt`)**:
  - Works **100% automatically offline with zero internet and zero GPS required** via `detectDefaultCityFromTimeZone()` (40+ Islamic and world timezones with UTC-offset longitude fallback).
  - Computes astronomical prayer times immediately locally and schedules Adhan + independent 30-min-before-Fajr alarms on app startup, boot, and timezone/time changes (preserving explicit manual/GPS picks via `hasExplicitLocation`).
  - Added a clear offline automatic status badge on `PrayerCalendarScreen` with an optional reset-to-auto button.
- **Security Rules & Verification**:
  - Added `isValidPublicProfile(data)` and `match /public_profiles/{userId}` to `firestore.rules`: signed-in discovery reads, owner-only writes, anti-spoof locks preventing self-verification or altered follower counts, and privacy-respecting redaction (private accounts omit `bio`, `cityName`, and `websiteUrl` from public cards).
  - **10/10** Firestore emulator tests passed (`firestore.test.js`), `CLEAN_AUDIT` passed, `compile_applet` succeeded, `firestore.rules` deployed successfully, and `Nour-debug-apk.zip` (29 MB) rebuilt cleanly.

## 9. External Backend Requirements (Not Provisioned Automatically)
To operate at full public production scale, configure these services in your Firebase Console:
1. **Firebase Cloud Storage**: Required to host and stream large binary MP4/WebM video files (up to 10 GB) and cross-device voice notes across different users' devices. Without Storage, picked `content://` videos and `.m4a` voice notes play locally on the sender's device and external playback requires valid public HTTPS URLs.
2. **Cloud Functions / Media Transcoding & Audio Analysis**: Required for automated server-side video transcoding, HLS/DASH adaptive streaming, copyright fingerprinting, and server-side audio music detection beyond keyword filtering.
3. **Email/Password Authentication Provider**: Not enabled in this environment; authentication uses Google Sign-In via Jetpack Credential Manager.
4. **Admin Roster Provisioning**: Grant moderation dashboard access by creating a document `/admins/<firebase_uid>` manually in the Firebase Console (`allow write: if false` in rules prevents client self-promotion).
5. **Release Signing**: Supply `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` environment variables for production Play Store APK/AAB signing.
6. **Android Battery / Doze Reality**: Exact prayer/Fajr alarms depend on user-granted `SCHEDULE_EXACT_ALARM`, `POST_NOTIFICATIONS`, and battery-optimization exemption on OEM devices; the app discloses this honestly inside Settings/Reminders.

## 10. Pass 5 Upgrade Additions — Owner Control Center (`لوحة تحكم المالك`)
- **Cryptographically Verified Owner Authorization**:
  - Zero fake passwords, zero PIN bypasses, zero client-writable admin flags.
  - `firestore.rules` `isAdmin()` recognizes **both** read-only `/admins/{uid}` documents **and** the verified Google owner account (`request.auth.token.get('email', '') == 'darbouzabderrahim812@gmail.com' && request.auth.token.get('email_verified', false) == true`). Unverified spoofed emails are strictly denied.
- **Full-Screen Owner Control Center (`OwnerControlCenterScreen.kt` & `OwnerControlCards.kt`)**:
  - Accessible exclusively when `isAdmin == true` via the gold shield button in the top app bar and the prominent gold card inside `AccountScreen`.
  - **Overview (`نظرة عامة`)**: Live platform metrics (accounts, banned accounts, posts, videos, pending reviews, open reports/tickets, active Quran rooms) + **Official Pinned Announcement** publisher.
  - **Accounts (`الحسابات`)**: Searchable directory of all user accounts with official **Verify/Unverify** toggle (points can no longer self-grant verification badges!), **Ban/Unban** dialog with reason (enforced server-side via `isNotBanned()` blocking posts, videos, comments, messages, and Quran rooms), and **Delete Account Data** confirmation (removes `/users/{uid}`, `/public_profiles/{uid}`, and `/usernames/{username}`).
  - **Content Moderation (`المحتوى`)**: Filter by All / Pending / Pinned / Removed; Approve, Pin/Unpin, Hide, Verify Video, or permanently delete any post or video.
  - **Reports & Tickets (`البلاغات والتذاكر`)**: Manage all moderation reports, appeals, and support tickets with custom response notes.
  - **Quran Rooms (`حلقات القرآن`)**: End or delete any reading room.
- **Suspended Account Experience**:
  - When `profile.accountStatus == "banned"`, `NourApp` renders a clear suspension banner displaying the reason while Firestore rules enforce the restriction server-side.
- **Honest Security Boundary (Auth Login Record)**:
  - Client Android SDKs cannot delete another user's Firebase Auth login identity directly (that requires Firebase Admin SDK / Cloud Functions). Deleting an account from the Owner Control Center permanently deletes all profile/directory/username data from Firestore and banning blocks all platform writes immediately; removing the raw Google Auth entry itself is performed in the Firebase Console.
- **Verification**:
  - **11/11** Firestore emulator tests passed (`firestore.test.js`, including Pass 5 owner email verification, spoofed unverified rejection, ban write blocking, self-unban rejection, pinned announcement creation, and account data deletion).
  - `CLEAN_AUDIT` passed, `compile_applet` succeeded, updated `firestore.rules` deployed, and `Nour-debug-apk.zip` (29 MB) rebuilt cleanly.

