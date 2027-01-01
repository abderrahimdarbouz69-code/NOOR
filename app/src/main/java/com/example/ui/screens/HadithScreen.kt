package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BookmarkType
import com.example.model.HadithCategory
import com.example.model.HadithEntry
import com.example.model.UiState
import com.example.model.UserBookmark
import com.example.model.WordExplanation
import com.example.ui.components.GestureGuideStrip
import com.example.ui.components.ScholarlyPanel
import com.example.ui.components.TouchExplainKind
import com.example.ui.components.TouchExplainableText
import com.example.ui.components.WordExplanationBanner
import com.example.ui.components.xFilterChipBorder
import com.example.ui.components.xFilterChipColors
import com.example.ui.components.xTextFieldColors
import com.example.ui.theme.AmiriFontFamily

@Composable
fun HadithScreen(
    selectedCategory: HadithCategory,
    hadithsState: UiState<List<HadithEntry>>,
    bookmarks: List<UserBookmark>,
    onSelectCategory: (HadithCategory) -> Unit,
    onExplainWord: (String) -> WordExplanation,
    onToggleBookmark: (BookmarkType, String, String, String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedWordByHadith = remember(selectedCategory) {
        mutableStateMapOf<String, Pair<IntRange, WordExplanation>>()
    }
    val expandedSharhByHadith = remember(selectedCategory) {
        mutableStateMapOf<String, Boolean>()
    }
    var blockedNotice by remember(selectedCategory) { mutableStateOf<String?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val bookmarkedKeys = remember(bookmarks) {
        bookmarks.filter { it.itemType == BookmarkType.HADITH.firestoreKey }.map { it.refId }.toSet()
    }

    Column(modifier = modifier.fillMaxSize()) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val lang = com.example.domain.LocalAppLanguage.current
                Text(
                    text = com.example.domain.NourStrings.hadithHeaderTitle(lang),
                    style = MaterialTheme.typography.headlineLarge,
                    fontFamily = AmiriFontFamily,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HadithCategory.entries.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { onSelectCategory(category) },
                            shape = RoundedCornerShape(6.dp),
                            colors = xFilterChipColors(),
                            border = xFilterChipBorder(selected = selectedCategory == category),
                            label = { Text(category.arabicTitle) },
                            modifier = Modifier.testTag("hadith_cat_${category.id}")
                        )
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(com.example.domain.NourStrings.hadithSearchHint(com.example.domain.LocalAppLanguage.current)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "بحث في الأحاديث") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "مسح البحث")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(8.dp),
                    colors = xTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hadith_search_input")
                )

                GestureGuideStrip(
                    mode = TouchExplainKind.HADITH,
                    feedbackNotice = blockedNotice
                )
            }
        }

        when (hadithsState) {
            UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(com.example.domain.NourStrings.hadithLoading(com.example.domain.LocalAppLanguage.current))
                    }
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(text = hadithsState.message, color = MaterialTheme.colorScheme.error)
                }
            }
            is UiState.Success -> {
                val filteredHadiths = remember(hadithsState.data, searchQuery) {
                    val q = searchQuery.trim()
                    if (q.isEmpty()) hadithsState.data
                    else {
                        val normQ = com.example.data.seed.QuranScholarlyLibrary.normalizeArabicPhrase(q)
                        hadithsState.data.filter {
                            (normQ.isNotEmpty() && (
                                com.example.data.seed.QuranScholarlyLibrary.normalizeArabicPhrase(it.arabicMatn).contains(normQ) ||
                                    com.example.data.seed.QuranScholarlyLibrary.normalizeArabicPhrase(it.title).contains(normQ) ||
                                    com.example.data.seed.QuranScholarlyLibrary.normalizeArabicPhrase(it.narrator).contains(normQ) ||
                                    com.example.data.seed.QuranScholarlyLibrary.normalizeArabicPhrase(it.sourceReference).contains(normQ)
                                )) ||
                                it.arabicMatn.contains(q, ignoreCase = true) ||
                                it.sourceReference.contains(q, ignoreCase = true)
                        }
                    }
                }
                if (filteredHadiths.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "لا توجد أحاديث مطابقة لـ \"$searchQuery\" ضمن هذا الباب.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredHadiths, key = { it.id }) { hadith ->
                        val wordSelection = selectedWordByHadith[hadith.id]
                        val isSharhOpen = expandedSharhByHadith[hadith.id] == true
                        val isBookmarked = hadith.id in bookmarkedKeys

                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("hadith_card_${hadith.id}"),
                            shape = RoundedCornerShape(8.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = hadith.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        val isWeakGrade = hadith.grade.contains("ضعيف") || hadith.grade.contains("موضوع")
                                        Text(
                                            text = "${hadith.sourceReference} • ${hadith.grade}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isWeakGrade) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            onToggleBookmark(
                                                BookmarkType.HADITH,
                                                hadith.id,
                                                hadith.title,
                                                hadith.arabicMatn,
                                                hadith.sharhSource.ifBlank { hadith.sourceReference }
                                            )
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                            contentDescription = "حفظ الحديث",
                                            tint = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                TouchExplainableText(
                                    text = hadith.arabicMatn,
                                    kind = TouchExplainKind.HADITH,
                                    selectedRange = wordSelection?.first,
                                    onWordTapped = { word, range ->
                                        blockedNotice = null
                                        val exp = onExplainWord(word)
                                        selectedWordByHadith[hadith.id] = range to exp
                                    },
                                    onDoubleTapQuran = {},
                                    onTripleTapHadith = {
                                        blockedNotice = null
                                        expandedSharhByHadith[hadith.id] = !isSharhOpen
                                    },
                                    onBlockedGesture = { notice ->
                                        blockedNotice = notice
                                    },
                                    textStyle = TextStyle(
                                        fontFamily = AmiriFontFamily,
                                        fontSize = 21.sp,
                                        lineHeight = 36.sp
                                    )
                                )

                                WordExplanationBanner(
                                    explanation = wordSelection?.second,
                                    onDismiss = { selectedWordByHadith.remove(hadith.id) }
                                )

                                val hasRealSharh = hadith.sharhText.isNotBlank()
                                val lang = com.example.domain.LocalAppLanguage.current
                                ScholarlyPanel(
                                    visible = isSharhOpen,
                                    title = com.example.domain.NourStrings.hadithSharhTitle(hasRealSharh, lang),
                                    sourceLabel = hadith.sharhSource.ifBlank { hadith.sourceReference },
                                    bodyText = if (hasRealSharh) hadith.sharhText else com.example.domain.NourStrings.hadithNoSharhYet(lang),
                                    isBookmarked = isBookmarked,
                                    onToggleBookmark = {
                                        onToggleBookmark(
                                            BookmarkType.HADITH,
                                            hadith.id,
                                            hadith.title,
                                            hadith.arabicMatn,
                                            hadith.sharhSource.ifBlank { hadith.sourceReference }
                                        )
                                    },
                                    onClose = { expandedSharhByHadith[hadith.id] = false }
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
