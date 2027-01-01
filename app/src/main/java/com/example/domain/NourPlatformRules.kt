package com.example.domain

/**
 * Core policy, validation, filtering, and reward rules for NOOR platform.
 */
object NourPlatformRules {

    const val MAX_VIDEO_SIZE_BYTES: Long = 10L * 1024L * 1024L * 1024L // 10 GB
    const val MIN_VIDEO_HEIGHT_EXCLUSIVE: Int = 360 // Strictly higher than 360p (e.g., 480p+)
    val ALLOWED_VIDEO_MIMES = setOf("video/mp4", "video/webm")

    const val VERIFIED_BADGE_POINTS_THRESHOLD: Long = 100L
    const val OWNER_EMAIL: String = "darbouzabderrahim812@gmail.com"

    fun isVerifiedOwner(email: String?, isEmailVerified: Boolean): Boolean =
        isEmailVerified && email?.trim().equals(OWNER_EMAIL, ignoreCase = true)

    data class RewardMilestone(
        val id: String,
        val requiredDays: Long,
        val pointsAwarded: Long,
        val arabicTitle: String,
        val rewardNote: String
    )

    val streakMilestones: List<RewardMilestone> = listOf(
        RewardMilestone("streak_7", 7L, 50L, "مثابر الأسبوع (٧ أيام)", "وسام المواظبة الأسبوعي"),
        RewardMilestone("streak_30", 30L, 100L, "همّة الشهر (٣٠ يوماً)", "وسام المداومة الشهري"),
        RewardMilestone("streak_90", 90L, 200L, "ثبات الفصل (٩٠ يوماً)", "وسام الثبات والسكينة"),
        RewardMilestone("streak_180", 180L, 500L, "رفيق القرآن (١٨٠ يوماً)", "وسام رفيق القرآن الكريم")
    )

    data class CosmeticThemeOption(
        val id: String,
        val arabicName: String,
        val requiredPoints: Long,
        val description: String
    )

    // All elegant Liquid Glass themes are unlocked free for every user (no point gating!)
    val cosmeticThemes: List<CosmeticThemeOption> = listOf(
        CosmeticThemeOption("emerald_sanctuary", "روضة الزمرد", 0L, "المظهر الأسود والزمردي الهادئ"),
        CosmeticThemeOption("royal_gold", "الذهب الملكي", 0L, "لمسة ذهبية دافئة للبطاقات"),
        CosmeticThemeOption("night_sky", "سماء الفجر", 0L, "تدرجات ليلية مريحة للعين"),
        CosmeticThemeOption("madinah_rose", "نفحة المدينة", 0L, "أجواء هادئة مستوحاة من السكينة"),
        CosmeticThemeOption("x_classic", "ثيم X الإسلامي", 0L, "أسود كامل مثل X مع شارات وروابط زرقاء وهلال إسلامي")
    )

    data class NameOfAllah(
        val number: Int,
        val nameArabic: String,
        val meaningArabic: String,
        val quranRef: String
    )

    val namesOfAllah: List<NameOfAllah> = listOf(
        NameOfAllah(1, "الرَّحْمَٰنُ", "ذو الرحمة الواسعة التي وسعت كل شيء من خلقه.", "سورة الفاتحة (1)"),
        NameOfAllah(2, "السَّلَامُ", "المنزَّه عن كل عيب ونقص، ومانح السكينة والطمأنينة لعباده.", "سورة الحشر (23)"),
        NameOfAllah(3, "اللَّطِيفُ", "الرفيق بعباده، الذي ييسر لهم الخير من حيث لا يحتسبون.", "سورة الشورى (19)"),
        NameOfAllah(4, "الْغَفُورُ", "الذي يستر الذنوب ويغفرها لمن تاب وأناب مهما عظمت.", "سورة الزمر (53)"),
        NameOfAllah(5, "الْوَكِيلُ", "الكافل بأرزاق العباد وأمورهم لمن توكّل عليه وصدقه.", "سورة آل عمران (173)"),
        NameOfAllah(6, "الْمُجِيبُ", "الذي يجيب دعاء الداعين إذا دعوه بصدق وإخلاص.", "سورة هود (61)"),
        NameOfAllah(7, "الشَّكُورُ", "الذي يثيب على العمل القليل بالأجر العظيم الجزيل.", "سورة فاطر (30)"),
        NameOfAllah(8, "الْحَلِيمُ", "الذي لا يعاجل عباده بالعقوبة رغم قدرته، ويمهلهم للتوبة.", "سورة البقرة (225)")
    )

    data class AuthenticDua(
        val id: String,
        val title: String,
        val duaText: String,
        val sourceRef: String
    )

    val dailyDuas: List<AuthenticDua> = listOf(
        AuthenticDua(
            id = "dua_1",
            title = "دعاء السكينة والطمأنينة",
            duaText = "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْهُدَى وَالتُّقَى وَالْعَفَافَ وَالْغِنَى.",
            sourceRef = "صحيح مسلم (2721)"
        ),
        AuthenticDua(
            id = "dua_2",
            title = "دعاء العلم النافع",
            duaText = "اللَّهُمَّ إِنِّي أَسْأَلُكَ عِلْماً نَافِعاً، وَرِزْقاً طَيِّباً، وَعَمَلاً مُتَقَبَّلاً.",
            sourceRef = "سنن ابن ماجه (925) — صحيح"
        ),
        AuthenticDua(
            id = "dua_3",
            title = "دعاء تفريج الهمّ",
            duaText = "اللَّهُمَّ رَحْمَتَكَ أَرْجُو فَلَا تَكِلْنِي إِلَى نَفْسِي طَرْفَةَ عَيْنٍ، وَأَصْلِحْ لِي شَأْنِي كُلَّهُ.",
            sourceRef = "سنن أبي داود (5090)"
        ),
        AuthenticDua(
            id = "dua_4",
            title = "دعاء الثبات على الدين",
            duaText = "يَا مُقَلِّبَ الْقُلُوبِ ثَبِّتْ قَلْبِي عَلَى دِينِكَ.",
            sourceRef = "سنن الترمذي (2140)"
        )
    )

    fun arabicModerationStatus(status: String): String = when (status.lowercase()) {
        "approved" -> "معتمد"
        "pending_review" -> "قيد المراجعة"
        "removed" -> "تمت الإزالة"
        "pending" -> "بانتظار المراجعة"
        "reviewing" -> "قيد الفحص"
        "resolved" -> "تمت المعالجة"
        "dismissed" -> "مغلق"
        "open" -> "مفتوح"
        else -> status
    }

    fun arabicReportKind(kind: String): String = when (kind.lowercase()) {
        "music" -> "موسيقى أو أغنية"
        "inappropriate" -> "محتوى غير لائق"
        "copyright" -> "حقوق ملكية"
        "inaccurate_ref" -> "تصحيح مرجع شرعي"
        "appeal" -> "استئناف"
        else -> "ملاحظة عامة"
    }

    data class DailyKnowledgeCard(
        val id: String,
        val title: String,
        val category: String,
        val body: String,
        val sourceReference: String,
        val isVerifiedFact: Boolean = true
    )

    val dailyKnowledgeFeed: List<DailyKnowledgeCard> = listOf(
        DailyKnowledgeCard(
            id = "dk_1",
            title = "فضل قراءة القرآن وتدبره",
            category = "علم القرآن",
            body = "عن أبي أمامة الباهلي رضي الله عنه قال: سمعت رسول الله ﷺ يقول: «اقرؤوا القرآن فإنه يأتي يوم القيامة شفيعاً لأصحابه».",
            sourceReference = "صحيح مسلم (804)"
        ),
        DailyKnowledgeCard(
            id = "dk_2",
            title = "التثبت في نقل الأحاديث والآراء",
            category = "منهج التثبت",
            body = "تمييز المعلومة الشرعية الموثقة بالآية والحديث الصحيح عن الرأي الشخصي أو الاجتهاد يحفظ المجتمع من الخطأ وينشر العلم النافع بأمانة.",
            sourceReference = "سورة الحجرات (6) — قاعدة التثبت"
        ),
        DailyKnowledgeCard(
            id = "dk_3",
            title = "أثر الذكر اليومي في طمأنينة القلب",
            category = "تزكية وأذكار",
            body = "قال تعالى: ﴿أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ﴾. المواظبة على أذكار الصباح والمساء حصنٌ وسكينةٌ في زحام الحياة.",
            sourceReference = "سورة الرعد (28) — تفسير ابن كثير"
        )
    )

    val videoCategories = listOf(
        "الكل",
        "تفسير وتدبر",
        "تلاوات ومقرؤون",
        "حديث وسيرة",
        "فقه مبسط",
        "تجويد وتعليم",
        "أخلاق وأسرة",
        "شورتس نور"
    )

    val communityRules: List<Pair<String, String>> = listOf(
        "لا موسيقى ولا أغانٍ" to "يُسمح فقط بالتلاوة، الإلقاء، المؤثرات الصوتية الطبيعية، أو الصمت دون موسيقى أو غناء.",
        "المصادر والتثبت" to "كل معلومة شرعية تُنسب لمصدرها الموثوق (آية، حديث صحيح، أو كتاب معتمد) مع التمييز عن الرأي الشخصي.",
        "احترام الخلاف المعتبر" to "لا يُعاقب أحد لمجرد اختلاف رأيه الفقهي المعتبر ما دام يلتزم بالأدب والدليل.",
        "حقوق الملكية" to "يمنع رفع محتوى مملوك للغير دون إذن أو توثيق ملكية أو ترخيص واضح.",
        "عقوبات شفافة ومتدرجة" to "تنبيه توضيحي أولاً ← إزالة مؤقتة مع ذكر السبب ← تقييد نشر مؤقت للمخالفات المتكررة ← حق الاستئناف متاح للجميع."
    )

    private val blockedMusicKeywords = listOf(
        "أغنية", "اغنية", "أغاني", "اغاني", "موسيقى", "موسيقى تصويرية", "دي جي", "dj", "remix", "ريمكس",
        "music video", "official song", "rap battle", "راب", "مهرجان", "كليب غنائي"
    )

    private val blockedInappropriateKeywords = listOf(
        "قمار", "مراهنات", "إباحي", "اباحي", "شتائم", "سب الدين", "تحريض على العنف", "مخدرات", "احتيال"
    )

    data class FilterResult(
        val allowed: Boolean,
        val requiresHumanReview: Boolean = false,
        val reasonArabic: String = ""
    )

    /**
     * Smart Islamic content & No-Music filter run on client before submission
     * (paired with server-side Firestore validation and human moderation appeals).
     */
    fun evaluateContentPolicy(title: String, description: String): FilterResult {
        val combined = "$title $description".lowercase()
        if (title.trim().length < 3) {
            return FilterResult(false, false, "يرجى إدخال عنوان واضح لا يقل عن ٣ أحرف.")
        }
        val musicHit = blockedMusicKeywords.firstOrNull { combined.contains(it) }
        if (musicHit != null) {
            return FilterResult(
                allowed = false,
                requiresHumanReview = true,
                reasonArabic = "حُفظت مشاركتك للمراجعة اللطيفة لتأكيد خلوّها من الموسيقى والأغاني (وردت كلمة: «$musicHit»). إذا كان طرحاً علمياً أو تذكيراً يمكنك طلب المراجعة فوراً."
            )
        }
        val inappropriateHit = blockedInappropriateKeywords.firstOrNull { combined.contains(it) }
        if (inappropriateHit != null) {
            return FilterResult(
                allowed = false,
                requiresHumanReview = true,
                reasonArabic = "حُفظت مشاركتك للمراجعة للتثبت من ملاءمتها لآداب مجتمع نور (وردت كلمة: «$inappropriateHit»)."
            )
        }
        return FilterResult(allowed = true)
    }

    data class VideoSpecValidation(
        val valid: Boolean,
        val errorMessage: String? = null
    )

    fun validateVideoUploadSpecs(
        mimeType: String,
        fileSizeBytes: Long,
        heightPx: Int,
        noMusicAttested: Boolean,
        licenseAttested: Boolean
    ): VideoSpecValidation {
        if (mimeType.lowercase() !in ALLOWED_VIDEO_MIMES) {
            return VideoSpecValidation(false, "الصيغة غير مدعومة. الصيغ المسموحة هي MP4 و WebM فقط.")
        }
        if (fileSizeBytes > MAX_VIDEO_SIZE_BYTES) {
            return VideoSpecValidation(false, "حجم الفيديو يتجاوز الحد الأقصى المسموح به (10 GB).")
        }
        if (heightPx <= MIN_VIDEO_HEIGHT_EXCLUSIVE) {
            return VideoSpecValidation(false, "الدقة منخفضة جداً (${heightPx}p). يجب أن تكون الدقة أعلى من 360p (مثلاً 480p أو 720p أو 1080p).")
        }
        if (!noMusicAttested) {
            return VideoSpecValidation(false, "يجب الإقرار بأن الفيديو خالٍ تماماً من الأغاني والموسيقى.")
        }
        if (!licenseAttested) {
            return VideoSpecValidation(false, "يجب تأكيد ملكيتك للمحتوى أو امتلاك ترخيص قانوني لنشره.")
        }
        return VideoSpecValidation(true)
    }

    fun formatBytesReadable(bytes: Long): String {
        if (bytes <= 0L) return "غير محدد"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(java.util.Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(java.util.Locale.US, "%.1f MB", bytes / mb)
            else -> String.format(java.util.Locale.US, "%.0f KB", bytes / kb)
        }
    }

    /**
     * Strictly validates external web links before saving or launching ACTION_VIEW intents.
     * Rejects non-HTTP(S) schemes (javascript:, data:, file:, content:, tel:, intent:, etc.),
     * whitespace, and malformed hostnames.
     */
    fun sanitizeHttpUrl(raw: String, autoPrefixHttps: Boolean = false): String? {
        val trimmed = raw.trim().take(200)
        if (trimmed.isEmpty() || trimmed.any { it.isWhitespace() || it.code < 0x20 }) return null
        val lower = trimmed.lowercase(java.util.Locale.ROOT)
        val hasScheme = lower.contains("://") || Regex("^[a-z][a-z0-9+.-]*:").containsMatchIn(lower)
        val candidate = when {
            lower.startsWith("https://") || lower.startsWith("http://") -> trimmed
            !hasScheme && autoPrefixHttps -> "https://$trimmed"
            else -> return null
        }
        return runCatching {
            val uri = java.net.URI(candidate)
            val scheme = uri.scheme?.lowercase(java.util.Locale.ROOT) ?: return null
            val host = uri.host ?: return null
            if (scheme !in setOf("http", "https")) return null
            if (host.isBlank() || !host.contains('.') || host.startsWith('.') || host.endsWith('.')) return null
            candidate
        }.getOrNull()
    }
}
