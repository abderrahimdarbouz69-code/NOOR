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
}
