package com.example.ui.components

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.QuranDisplayMode
import com.example.data.local.QuranReaderTheme
import com.example.model.SurahSummary
import com.example.model.TafsirScholar
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.XBlack
import com.example.ui.theme.XBorderGray
import com.example.ui.theme.XSubtleSurface
import com.example.ui.theme.XWhite

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurahIndexModalSheet(
    allSurahs: List<SurahSummary>,
    selectedSurah: SurahSummary,
    lastReadSurah: Int,
    lastReadAyah: Int,
    onSelectSurah: (Int) -> Unit,
    onJumpToVerse: (Int) -> Unit,
    onResumeLastRead: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var searchQuery by remember { mutableStateOf("") }
    var verseJumpText by remember { mutableStateOf("") }

    val filtered = remember(allSurahs, searchQuery) {
        val q = searchQuery.trim()
        if (q.isBlank()) allSurahs
        else {
            val normQ = com.example.data.seed.QuranScholarlyLibrary.normalizeArabicPhrase(q)
            allSurahs.filter {
                it.number.toString() == q ||
                    (normQ.isNotEmpty() && com.example.data.seed.QuranScholarlyLibrary.normalizeArabicPhrase(it.arabicName).contains(normQ))
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .padding(horizontal = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "فهرس القرآن الكريم (١١٤ سورة)",
                    style = MaterialTheme.typography.headlineSmall,
                    fontFamily = AmiriFontFamily,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق الفهرس")
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Resume Reading Card
            val lastSurahName = remember(allSurahs, lastReadSurah) {
                allSurahs.firstOrNull { it.number == lastReadSurah }?.arabicName ?: "الفاتحة"
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        onResumeLastRead()
                        onDismiss()
                    }
                    .testTag("sheet_resume_reading_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Column {
                            Text("متابعة القراءة من حيث توقفت", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                            Text("سورة $lastSurahName — آية $lastReadAyah", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Jump to Verse in Current Surah
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = verseJumpText,
                    onValueChange = { verseJumpText = it.filter(Char::isDigit).take(3) },
                    label = { Text("الانتقال لآية في ${selectedSurah.arabicName} (1–${selectedSurah.ayahCount})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(8.dp),
                    colors = xTextFieldColors(),
                    modifier = Modifier.weight(1f).testTag("jump_to_verse_input")
                )
                Button(
                    onClick = {
                        val num = verseJumpText.toIntOrNull()
                        if (num != null && num in 1..selectedSurah.ayahCount) {
                            onJumpToVerse(num)
                            onDismiss()
                        }
                    },
                    enabled = verseJumpText.toIntOrNull()?.let { it in 1..selectedSurah.ayahCount } == true,
                    shape = XButtonDefaults.shape,
                    colors = XButtonDefaults.primaryColors(),
                    border = XButtonDefaults.primaryBorder(verseJumpText.toIntOrNull()?.let { it in 1..selectedSurah.ayahCount } == true),
                    modifier = Modifier.testTag("jump_to_verse_btn")
                ) {
                    Text("انتقال")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Search Surahs
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("ابحث باسم السورة أو رقمها...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "بحث") },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "مسح")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(8.dp),
                colors = xTextFieldColors(),
                modifier = Modifier.fillMaxWidth().testTag("quran_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.number }) { surah ->
                    val isSelected = surah.number == selectedSurah.number
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                onSelectSurah(surah.number)
                                onDismiss()
                            }
                            .testTag("surah_item_${surah.number}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .border(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${surah.number}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "سورة ${surah.arabicName}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontFamily = AmiriFontFamily,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${surah.revelationTypeArabic} • ${surah.ayahCount} آية",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "فتح السورة",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranReaderSettingsSheet(
    fontSizeSp: Float,
    lineHeightMult: Float,
    readerTheme: QuranReaderTheme,
    displayMode: QuranDisplayMode,
    selectedScholar: TafsirScholar,
    translationEdition: String,
    onChangeFontSize: (Float) -> Unit,
    onChangeLineHeight: (Float) -> Unit,
    onChangeReaderTheme: (QuranReaderTheme) -> Unit = {},
    onChangeDisplayMode: (QuranDisplayMode) -> Unit,
    onSelectScholar: (TafsirScholar) -> Unit,
    onSelectTranslation: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "إعدادات القراءة والتفسير",
                    style = MaterialTheme.typography.headlineSmall,
                    fontFamily = AmiriFontFamily,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "إغلاق الإعدادات")
                }
            }

            // Live Preview (pure black Classic X)
            val previewPalette = paletteForQuranTheme(readerTheme)
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = previewPalette.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, previewPalette.divider, RoundedCornerShape(8.dp))
            ) {
                Text(
                    text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ ﴿١﴾",
                    fontFamily = AmiriFontFamily,
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp * lineHeightMult).sp,
                    color = previewPalette.primaryText,
                    modifier = Modifier.padding(16.dp)
                )
            }

            // Reading Theme Picker (Dark Emerald, AMOLED Night, Warm Sepia, Light Crisp)
            Text("لون خلفية المصحف:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuranReaderTheme.entries.forEach { themeOption ->
                    val selected = readerTheme == themeOption
                    FilterChip(
                        selected = selected,
                        onClick = { onChangeReaderTheme(themeOption) },
                        label = { Text(themeOption.arabicLabel) },
                        shape = RoundedCornerShape(8.dp),
                        colors = xFilterChipColors(),
                        border = xFilterChipBorder(selected = selected),
                        modifier = Modifier.testTag("settings_quran_theme_${themeOption.id}")
                    )
                }
            }

            // Reading Layout Mode Picker (Grouped Mushaf vs Verse-by-Verse)
            Text("نمط عرض القرآن الكريم:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val lang = com.example.domain.LocalAppLanguage.current
                QuranDisplayMode.entries.forEach { mode ->
                    val selected = displayMode == mode
                    FilterChip(
                        selected = selected,
                        onClick = { onChangeDisplayMode(mode) },
                        label = {
                            Text(
                                text = if (mode == QuranDisplayMode.MUSHAF_PAGES) com.example.domain.NourStrings.mushafPagesModeLabel(lang) else mode.arabicLabel,
                                maxLines = 1
                            )
                        },
                        shape = RoundedCornerShape(8.dp),
                        colors = xFilterChipColors(),
                        border = xFilterChipBorder(enabled = true, selected = selected),
                        modifier = Modifier.testTag("settings_mode_${mode.id}")
                    )
                }
            }

            // Font Size Slider
            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("حجم الخط العربي", style = MaterialTheme.typography.titleSmall)
                    Text("${fontSizeSp.toInt()} sp", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = fontSizeSp,
                    onValueChange = onChangeFontSize,
                    valueRange = 18f..40f,
                    modifier = Modifier.testTag("quran_font_size_slider")
                )
            }

            // Line Spacing Slider
            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("تباعد الأسطر", style = MaterialTheme.typography.titleSmall)
                    Text("${String.format("%.2f", lineHeightMult)}×", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
                Slider(
                    value = lineHeightMult,
                    onValueChange = onChangeLineHeight,
                    valueRange = 1.4f..2.5f,
                    modifier = Modifier.testTag("quran_line_spacing_slider")
                )
            }

            HorizontalDivider()

            // Default Tafsir Scholar
            Text("المفسّر المعتمد:", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TafsirScholar.entries.forEach { scholar ->
                    FilterChip(
                        selected = selectedScholar == scholar,
                        onClick = { onSelectScholar(scholar) },
                        label = { Text(scholar.arabicName) },
                        shape = RoundedCornerShape(6.dp),
                        colors = xFilterChipColors(),
                        border = xFilterChipBorder(selected = selectedScholar == scholar),
                        modifier = Modifier.testTag("settings_tafsir_${scholar.firestoreKey}")
                    )
                }
            }

            // Translation Toggle
            Text("عرض ترجمة المعاني (تُعرض منفصلة عن النص القرآني):", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = translationEdition.isBlank(),
                    onClick = { onSelectTranslation("") },
                    shape = RoundedCornerShape(6.dp),
                    colors = xFilterChipColors(),
                    border = xFilterChipBorder(selected = translationEdition.isBlank()),
                    label = { Text("إيقاف") }
                )
                FilterChip(
                    selected = translationEdition == "en.sahih",
                    onClick = { onSelectTranslation("en.sahih") },
                    leadingIcon = { Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    shape = RoundedCornerShape(6.dp),
                    colors = xFilterChipColors(),
                    border = xFilterChipBorder(selected = translationEdition == "en.sahih"),
                    label = { Text("English") }
                )
                FilterChip(
                    selected = translationEdition == "fr.hamidullah",
                    onClick = { onSelectTranslation("fr.hamidullah") },
                    leadingIcon = { Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    shape = RoundedCornerShape(6.dp),
                    colors = xFilterChipColors(),
                    border = xFilterChipBorder(selected = translationEdition == "fr.hamidullah"),
                    label = { Text("Français") }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
