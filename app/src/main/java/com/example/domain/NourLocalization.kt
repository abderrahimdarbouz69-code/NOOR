package com.example.domain

import androidx.compose.runtime.staticCompositionLocalOf
import com.example.data.local.AppLanguage

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.AR }

object NourStrings {

    fun appTitle(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "نور — رفيقك اليومي"
        AppLanguage.FR -> "NOOR — Compagnon Islamique"
        AppLanguage.EN -> "NOOR — Daily Islamic Companion"
    }

    fun navHome(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "الرئيسية"
        AppLanguage.FR -> "Accueil"
        AppLanguage.EN -> "Home"
    }

    fun navMessages(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "الرسائل"
        AppLanguage.FR -> "Messages"
        AppLanguage.EN -> "Messages"
    }

    fun navQuran(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "القرآن"
        AppLanguage.FR -> "Coran"
        AppLanguage.EN -> "Quran"
    }

    fun navCommunity(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "المجتمع"
        AppLanguage.FR -> "Communauté"
        AppLanguage.EN -> "Community"
    }

    fun navPrayer(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "الصلاة"
        AppLanguage.FR -> "Prière"
        AppLanguage.EN -> "Prayer"
    }

    fun navAccount(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "حسابي"
        AppLanguage.FR -> "Compte"
        AppLanguage.EN -> "Account"
    }

    fun navHadith(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "الحديث"
        AppLanguage.FR -> "Hadiths"
        AppLanguage.EN -> "Hadith"
    }

    fun navAdhkar(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "الأذكار"
        AppLanguage.FR -> "Adhkar"
        AppLanguage.EN -> "Adhkar"
    }

    fun navLearn(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "التجويد والدروس"
        AppLanguage.FR -> "Tajwid & Cours"
        AppLanguage.EN -> "Tajweed & Lessons"
    }

    fun navReminders(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "الأذان والتنبيهات"
        AppLanguage.FR -> "Adhan & Alertes"
        AppLanguage.EN -> "Adhan & Alerts"
    }

    fun navSearch(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "البحث"
        AppLanguage.FR -> "Rechercher"
        AppLanguage.EN -> "Search"
    }

    fun policyTitle(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "اتفاقية الاستخدام والخصوصية وقواعد المجتمع"
        AppLanguage.FR -> "Conditions, Confidentialité et Règles"
        AppLanguage.EN -> "Terms, Privacy & Community Rules"
    }

    fun policyAcceptCheckbox(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "قرأتُ وأوافق على شروط الاستخدام وسياسة الخصوصية وقواعد مجتمع نور."
        AppLanguage.FR -> "J'ai lu et j'accepte les conditions d'utilisation, la politique de confidentialité et les règles de NOOR."
        AppLanguage.EN -> "I have read and agree to the Terms of Service, Privacy Policy, and NOOR Community Rules."
    }

    fun policyContinueButton(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "موافقة والمتابعة إلى نور"
        AppLanguage.FR -> "Accepter et continuer vers NOOR"
        AppLanguage.EN -> "Accept & Continue to NOOR"
    }

    fun prayerLabel(key: String, lang: AppLanguage): String = when (key) {
        "fajr" -> when (lang) { AppLanguage.AR -> "الفجر"; AppLanguage.FR -> "Fajr"; AppLanguage.EN -> "Fajr" }
        "sunrise" -> when (lang) { AppLanguage.AR -> "الشروق"; AppLanguage.FR -> "Lever"; AppLanguage.EN -> "Sunrise" }
        "dhuhr" -> when (lang) { AppLanguage.AR -> "الظهر"; AppLanguage.FR -> "Dhuhr"; AppLanguage.EN -> "Dhuhr" }
        "asr" -> when (lang) { AppLanguage.AR -> "العصر"; AppLanguage.FR -> "Asr"; AppLanguage.EN -> "Asr" }
        "maghrib" -> when (lang) { AppLanguage.AR -> "المغرب"; AppLanguage.FR -> "Maghrib"; AppLanguage.EN -> "Maghrib" }
        "isha" -> when (lang) { AppLanguage.AR -> "العشاء"; AppLanguage.FR -> "Isha"; AppLanguage.EN -> "Isha" }
        else -> key
    }

    fun settingsLabel(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "الإعدادات والخصوصية"
        AppLanguage.FR -> "Paramètres & Confidentialité"
        AppLanguage.EN -> "Settings & Privacy"
    }

    fun languageLabel(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "لغة التطبيق"
        AppLanguage.FR -> "Langue de l'application"
        AppLanguage.EN -> "App Language"
    }

    fun fontSizeLabel(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "حجم الخط"
        AppLanguage.FR -> "Taille du texte"
        AppLanguage.EN -> "Font Size"
    }

    fun signOutLabel(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "تسجيل الخروج الآمن"
        AppLanguage.FR -> "Déconnexion sécurisée"
        AppLanguage.EN -> "Secure Sign Out"
    }

    fun cancelLabel(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "إلغاء"
        AppLanguage.FR -> "Annuler"
        AppLanguage.EN -> "Cancel"
    }

    fun saveLabel(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "حفظ"
        AppLanguage.FR -> "Enregistrer"
        AppLanguage.EN -> "Save"
    }

    fun hadithSharhTitle(hasRealSharh: Boolean, lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> if (hasRealSharh) "شرح الحديث المعتمد" else "ملاحظة حول الشرح"
        AppLanguage.FR -> if (hasRealSharh) "Explication du hadith" else "Note sur l'explication"
        AppLanguage.EN -> if (hasRealSharh) "Hadith Commentary" else "Commentary Note"
    }

    fun hadithNoSharhYet(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "الشرح التفصيلي غير مضاف لهذا الحديث بعد — المعروض هو نص الحديث ومصدره ودرجته فقط. يمكنك الضغط مرة واحدة على أي كلمة في المتن لعرض معناها من المعجم."
        AppLanguage.FR -> "Le commentaire détaillé n'est pas encore ajouté pour ce hadith — seuls le texte, la source et le degré sont affichés. Touchez un mot pour afficher sa signification."
        AppLanguage.EN -> "Detailed commentary has not been added for this hadith yet — only the text, source, and grading are shown. Tap any word for its lexical meaning."
    }

    fun offlineLibraryTitle(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "المكتبة دون إنترنت (مدمجة بالكامل)"
        AppLanguage.FR -> "Bibliothèque hors ligne (intégrée)"
        AppLanguage.EN -> "Offline Library (Built-in)"
    }

    fun offlineLibrarySummary(lang: AppLanguage, extraMb: String) = when (lang) {
        AppLanguage.AR -> "مدمج في التطبيق: 114/114 سورة + التفسير الميسر • 402 حديث من كتب السنة بدرجاتها • الأذكار والمواقيت ($extraMb MB إضافي)"
        AppLanguage.FR -> "Intégré : 114/114 sourates + Tafsir Muyassar • 402 hadiths avec degrés • Adhkar & Prières ($extraMb MB sup.)"
        AppLanguage.EN -> "Built-in: 114/114 Surahs + Tafsir Muyassar • 402 graded Hadiths • Adhkar & Prayer times ($extraMb MB cached)"
    }

    fun offlineDownloadTafsirButton(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "تنزيل تفسير ابن كثير الإضافي بلا إنترنت"
        AppLanguage.FR -> "Télécharger Tafsir Ibn Kathir hors ligne"
        AppLanguage.EN -> "Download Extra Ibn Kathir Tafsir Offline"
    }

    fun offlineBannerMessage(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "أنت بدون إنترنت — القرآن والأحاديث والأذكار والمواقيت متاحة، والتواصل يحتاج اتصالاً"
        AppLanguage.FR -> "Hors ligne — Coran, hadiths, adhkar et prières disponibles ; le social nécessite Internet"
        AppLanguage.EN -> "Offline — Quran, Hadith, Adhkar & Prayer times work; messaging requires Internet"
    }

    fun offlineBrowseButton(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "تصفح القرآن والأحاديث والأذكار بدون إنترنت"
        AppLanguage.FR -> "Lire Coran, Hadiths & Adhkar hors ligne"
        AppLanguage.EN -> "Browse Quran, Hadith & Adhkar Offline"
    }

    fun searchScopeSurah(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "في هذه السورة"
        AppLanguage.FR -> "Cette sourate"
        AppLanguage.EN -> "This Surah"
    }

    fun searchScopeAllQuran(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "في كل القرآن (114)"
        AppLanguage.FR -> "Tout le Coran (114)"
        AppLanguage.EN -> "All Quran (114)"
    }

    fun globalQuranSearchHint(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "ابحث في جميع آيات القرآن (6,236 آية)..."
        AppLanguage.FR -> "Rechercher dans tout le Coran (6 236 versets)..."
        AppLanguage.EN -> "Search all 6,236 Quran verses..."
    }

    fun mushafPageJuzLabel(page: Int, juz: Int, lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "ص $page • جزء $juz"
        AppLanguage.FR -> "P. $page • Juz $juz"
        AppLanguage.EN -> "P. $page • Juz $juz"
    }

    fun hadithHeaderTitle(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "الأحاديث النبوية ودرجاتها"
        AppLanguage.FR -> "Hadiths et authentification"
        AppLanguage.EN -> "Hadith & Grading"
    }

    fun hadithSearchHint(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "ابحث في الأحاديث (المتن، العنوان، الراوي، المصدر)..."
        AppLanguage.FR -> "Rechercher (texte, titre, rapporteur, source)..."
        AppLanguage.EN -> "Search (text, title, narrator, source)..."
    }

    fun hadithLoading(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "جاري تحميل الأحاديث ومراجعها..."
        AppLanguage.FR -> "Chargement des hadiths et sources..."
        AppLanguage.EN -> "Loading hadiths and sources..."
    }

    fun noMatchingResults(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "لا توجد نتائج مطابقة"
        AppLanguage.FR -> "Aucun résultat correspondant"
        AppLanguage.EN -> "No matching results"
    }

    fun voiceNoteLocalPlay(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "تشغيل الملاحظة الصوتية المحلية"
        AppLanguage.FR -> "Lire la note vocale locale"
        AppLanguage.EN -> "Play local voice note"
    }

    fun voiceNoteDeviceOnly(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "ملاحظة صوتية محفوظة على جهاز المرسل فقط (المشاركة السحابية قيد التجهيز)"
        AppLanguage.FR -> "Note vocale locale sur l'appareil de l'expéditeur uniquement"
        AppLanguage.EN -> "Voice note stored locally on sender's device only"
    }

    fun offlineTabHadith(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "الأحاديث"
        AppLanguage.FR -> "Hadiths"
        AppLanguage.EN -> "Hadith"
    }

    fun offlineTabAdhkar(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "الأذكار"
        AppLanguage.FR -> "Adhkar"
        AppLanguage.EN -> "Adhkar"
    }

    fun offlineTabPrayer(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "الصلاة"
        AppLanguage.FR -> "Prière"
        AppLanguage.EN -> "Prayer"
    }

    fun offlineTabLearn(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "التعلم"
        AppLanguage.FR -> "Apprendre"
        AppLanguage.EN -> "Learn"
    }

    fun offlineHeaderLabel(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "نور • وضع القراءة"
        AppLanguage.FR -> "NOOR • Lecture"
        AppLanguage.EN -> "NOOR • Reader"
    }

    fun signInShort(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "دخول"
        AppLanguage.FR -> "Connexion"
        AppLanguage.EN -> "Sign in"
    }

    fun mushafPagesModeLabel(lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "صفحات المصحف"
        AppLanguage.FR -> "Pages Mushaf"
        AppLanguage.EN -> "Mushaf Pages"
    }

    fun mushafPageCounter(page: Int, total: Int, lang: AppLanguage) = when (lang) {
        AppLanguage.AR -> "صفحة $page من $total"
        AppLanguage.FR -> "Page $page / $total"
        AppLanguage.EN -> "Page $page / $total"
    }
}
