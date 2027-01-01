package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.AdhanAlarmPreferences
import com.example.data.local.PrayerCalcMethod
import com.example.domain.PrayerTimeCalculator
import com.example.model.DailyPrayerSchedule
import com.example.model.HijriCalendarDay
import com.example.model.HijriDateInfo
import com.example.model.PrayerType
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.QiblaCompassCard
import com.example.ui.components.XButtonDefaults
import com.example.ui.components.xFilterChipBorder
import com.example.ui.components.xFilterChipColors
import com.example.ui.components.xTextFieldColors
import com.example.ui.theme.AmiriFontFamily
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

@Composable
fun PrayerCalendarScreen(
    initialTab: Int,
    prayerSchedule: DailyPrayerSchedule,
    hijriToday: HijriDateInfo,
    hijriCalendarGrid: Pair<HijriDateInfo, List<HijriCalendarDay>>,
    adhanPrefs: AdhanAlarmPreferences,
    onUpdateLocation: (cityName: String, lat: Double, lng: Double) -> Unit,
    onUpdateAdhanPrefs: (AdhanAlarmPreferences) -> Unit,
    onShiftHijriMonth: (Int) -> Unit,
    hasExplicitLocation: Boolean = false,
    onResetAutoLocation: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var locationStatus by remember { mutableStateOf<String?>(null) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scope.launch {
                locationStatus = "جاري تحديد موقعك..."
                val result = fetchCurrentLocationAndCity(context)
                if (result != null) {
                    onUpdateLocation(result.first, result.second, result.third)
                    locationStatus = "تم تحديث الموقع: ${result.first}"
                } else {
                    locationStatus = "تعذّر قراءة إحداثيات GPS حالياً، يمكنك اختيار المدينة يدوياً."
                }
            }
        } else {
            locationStatus = "تم رفض إذن الموقع — يمكنك اختيار مدينتك من القائمة أدناه."
        }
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
                Text(
                    text = if (selectedTab == 0) "أوقات الصلاة والقبلة" else "التقويم الهجري والميلادي",
                    style = MaterialTheme.typography.headlineLarge,
                    fontFamily = AmiriFontFamily,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = RoundedCornerShape(6.dp),
                        colors = xFilterChipColors(),
                        border = xFilterChipBorder(selected = selectedTab == 0),
                        label = { Text("أوقات الصلاة") },
                        modifier = Modifier.testTag("tab_prayer_times")
                    )
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = RoundedCornerShape(6.dp),
                        colors = xFilterChipColors(),
                        border = xFilterChipBorder(selected = selectedTab == 1),
                        label = { Text("التقويم الهجري") },
                        modifier = Modifier.testTag("tab_hijri_calendar")
                    )
                }
            }
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = prayerSchedule.cityName,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = androidx.compose.ui.graphics.Color.Transparent,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Explore,
                                            contentDescription = "اتجاه القبلة",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .rotate(prayerSchedule.qiblaDegrees.toFloat())
                                        )
                                        Text(
                                            text = "القبلة ${prayerSchedule.qiblaDegrees.roundToInt()}°",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "الصلاة القادمة: ${prayerSchedule.nextPrayer?.type?.arabicName ?: ""} — ${prayerSchedule.nextPrayer?.formattedTime ?: ""}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${prayerSchedule.remainingLabel} • ${prayerSchedule.sourceLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item {
                    val tzId = remember { TimeZone.getDefault().id }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Offline Automatic Mode Badge (zero internet / zero GPS required)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = androidx.compose.ui.graphics.Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = 1.dp,
                                    color = MaterialTheme.colorScheme.outline,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .testTag("offline_auto_adhan_badge")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.OfflinePin,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "يعمل تلقائياً بدون إنترنت أو GPS",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = if (!hasExplicitLocation) {
                                            "ضُبط تلقائياً حسب المنطقة الزمنية للجهاز ($tzId) وتُجدول تنبيهات الأذان محلياً."
                                        } else {
                                            "يستخدم مدينتك المختارة (${prayerSchedule.cityName}) بحساب فلكي محلي دون إنترنت."
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        scope.launch {
                                            locationStatus = "جاري تحديد موقعك..."
                                            val res = fetchCurrentLocationAndCity(context)
                                            if (res != null) {
                                                onUpdateLocation(res.first, res.second, res.third)
                                                locationStatus = "تم التحديث إلى: ${res.first}"
                                            } else {
                                                locationStatus = "تعذّر الحصول على الموقع من الجهاز؛ يعمل الحساب التلقائي دون إنترنت."
                                            }
                                        }
                                    } else {
                                        locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                    }
                                },
                                shape = XButtonDefaults.shape,
                                colors = XButtonDefaults.primaryColors(),
                                border = XButtonDefaults.primaryBorder(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("detect_gps_location_button")
                            ) {
                                Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("تحديث عبر GPS (اختياري)")
                            }

                            if (hasExplicitLocation) {
                                OutlinedButton(
                                    onClick = {
                                        onResetAutoLocation()
                                        locationStatus = "تمت العودة للضبط التلقائي حسب المنطقة الزمنية."
                                    },
                                    shape = XButtonDefaults.shape,
                                    colors = XButtonDefaults.secondaryColors(),
                                    border = XButtonDefaults.secondaryBorder(),
                                    modifier = Modifier.testTag("reset_auto_timezone_button")
                                ) {
                                    Text("تلقائي")
                                }
                            }
                        }

                        if (locationStatus != null) {
                            Text(
                                text = locationStatus.orEmpty(),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PrayerTimeCalculator.popularCities.forEach { city ->
                                FilterChip(
                                    selected = prayerSchedule.cityName == city.arabicName,
                                    onClick = {
                                        onUpdateLocation(city.arabicName, city.latitude, city.longitude)
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    colors = xFilterChipColors(),
                                    border = xFilterChipBorder(selected = prayerSchedule.cityName == city.arabicName),
                                    label = { Text(city.arabicName) }
                                )
                            }
                        }
                    }
                }

                item {
                    QiblaCompassCard(
                        qiblaBearingDegrees = prayerSchedule.qiblaDegrees,
                        cityName = prayerSchedule.cityName
                    )
                }

                item {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "طريقة الحساب وتعديل الدقائق",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PrayerCalcMethod.entries.forEach { method ->
                                FilterChip(
                                    selected = adhanPrefs.calcMethod == method,
                                    onClick = { onUpdateAdhanPrefs(adhanPrefs.copy(calcMethod = method)) },
                                    shape = RoundedCornerShape(6.dp),
                                    colors = xFilterChipColors(),
                                    border = xFilterChipBorder(selected = adhanPrefs.calcMethod == method),
                                    label = { Text(method.arabicName) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("اتباع جدول المسجد المحلي", style = MaterialTheme.typography.bodySmall)
                            androidx.compose.material3.Switch(
                                checked = adhanPrefs.useLocalMosqueSchedule,
                                onCheckedChange = { onUpdateAdhanPrefs(adhanPrefs.copy(useLocalMosqueSchedule = it)) }
                            )
                        }
                        if (adhanPrefs.useLocalMosqueSchedule) {
                            androidx.compose.material3.OutlinedTextField(
                                value = adhanPrefs.mosqueName,
                                onValueChange = { onUpdateAdhanPrefs(adhanPrefs.copy(mosqueName = it)) },
                                label = { Text("اسم المسجد المحلي") },
                                singleLine = true,
                                shape = RoundedCornerShape(8.dp),
                                colors = xTextFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                items(prayerSchedule.slots, key = { it.type.key }) { slot ->
                    val currentOffset = adhanPrefs.offsetForPrayer(slot.type.key)
                    Card(
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (slot.isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        ),
                        colors = CardDefaults.cardColors(
                            containerColor = androidx.compose.ui.graphics.Color.Transparent
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccessTime,
                                    contentDescription = null,
                                    tint = if (slot.isNext) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                                )
                                Column {
                                    Text(
                                        text = slot.type.arabicName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = if (slot.isNext) FontWeight.Bold else FontWeight.SemiBold
                                    )
                                    if (slot.isNext) {
                                        Text(
                                            text = "الصلاة القادمة",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (slot.type != PrayerType.SUNRISE) {
                                    IconButton(
                                        onClick = {
                                            val updated = (currentOffset - 1).coerceIn(-60, 60)
                                            onUpdateAdhanPrefs(
                                                when (slot.type) {
                                                    PrayerType.FAJR -> adhanPrefs.copy(fajrOffsetMin = updated)
                                                    PrayerType.DHUHR -> adhanPrefs.copy(dhuhrOffsetMin = updated)
                                                    PrayerType.ASR -> adhanPrefs.copy(asrOffsetMin = updated)
                                                    PrayerType.MAGHRIB -> adhanPrefs.copy(maghribOffsetMin = updated)
                                                    PrayerType.ISHA -> adhanPrefs.copy(ishaOffsetMin = updated)
                                                    else -> adhanPrefs
                                                }
                                            )
                                        }
                                    ) { Text("−", style = MaterialTheme.typography.titleMedium) }
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = slot.formattedTime,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (currentOffset != 0) {
                                        Text(
                                            text = "${if (currentOffset > 0) "+" else ""}$currentOffset د",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                }
                                if (slot.type != PrayerType.SUNRISE) {
                                    IconButton(
                                        onClick = {
                                            val updated = (currentOffset + 1).coerceIn(-60, 60)
                                            onUpdateAdhanPrefs(
                                                when (slot.type) {
                                                    PrayerType.FAJR -> adhanPrefs.copy(fajrOffsetMin = updated)
                                                    PrayerType.DHUHR -> adhanPrefs.copy(dhuhrOffsetMin = updated)
                                                    PrayerType.ASR -> adhanPrefs.copy(asrOffsetMin = updated)
                                                    PrayerType.MAGHRIB -> adhanPrefs.copy(maghribOffsetMin = updated)
                                                    PrayerType.ISHA -> adhanPrefs.copy(ishaOffsetMin = updated)
                                                    else -> adhanPrefs
                                                }
                                            )
                                        }
                                    ) { Text("+", style = MaterialTheme.typography.titleMedium) }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val (monthHeader, daysGrid) = hijriCalendarGrid
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "تاريخ اليوم (أم القرى)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${hijriToday.weekdayArabic} ${hijriToday.day} ${hijriToday.monthNameArabic} ${hijriToday.year} هـ",
                                style = MaterialTheme.typography.headlineLarge,
                                fontFamily = AmiriFontFamily,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "الموافق: ${hijriToday.gregorianLabel}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item {
                    Card(
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.Color.Transparent),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { onShiftHijriMonth(-1) }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = "الشهر السابق"
                                    )
                                }
                                Text(
                                    text = "${monthHeader.monthNameArabic} ${monthHeader.year} هـ",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontFamily = AmiriFontFamily,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                IconButton(onClick = { onShiftHijriMonth(1) }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "الشهر التالي"
                                    )
                                }
                            }

                            // 5-column clean Hijri calendar grid showing Hijri day + Gregorian day
                            val rows = daysGrid.chunked(5)
                            rows.forEach { weekRow ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    weekRow.forEach { day ->
                                        val bgColor = when {
                                            day.isToday -> MaterialTheme.colorScheme.surfaceVariant
                                            else -> androidx.compose.ui.graphics.Color.Transparent
                                        }
                                        val borderColor = when {
                                            day.isToday -> MaterialTheme.colorScheme.primary
                                            day.isWhiteDay -> MaterialTheme.colorScheme.secondary
                                            else -> MaterialTheme.colorScheme.outline
                                        }
                                        val textColor = when {
                                            day.isToday -> MaterialTheme.colorScheme.primary
                                            day.isWhiteDay -> MaterialTheme.colorScheme.onSurface
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(bgColor)
                                                .border(
                                                    width = 1.dp,
                                                    color = borderColor,
                                                    shape = RoundedCornerShape(8.dp)
                                                )
                                                .padding(vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = "${day.hijriDay}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = textColor
                                            )
                                            Text(
                                                text = "${day.gregorianDay}/${day.gregorianMonth}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                    repeat(5 - weekRow.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LegendDot(MaterialTheme.colorScheme.primary, "اليوم", filled = true)
                                LegendDot(MaterialTheme.colorScheme.secondary, "الأيام البيض (١٣-١٤-١٥)", filled = false)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: androidx.compose.ui.graphics.Color, label: String, filled: Boolean = false) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(if (filled) color else androidx.compose.ui.graphics.Color.Transparent)
                .border(1.dp, color, RoundedCornerShape(3.dp))
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@SuppressLint("MissingPermission")
private suspend fun fetchCurrentLocationAndCity(context: Context): Triple<String, Double, Double>? {
    return try {
        val client = LocationServices.getFusedLocationProviderClient(context)
        val loc = client.lastLocation.await()
            ?: client.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null).await()
            ?: return null

        val cityName = withContext(Dispatchers.IO) {
            try {
                @Suppress("DEPRECATION")
                val addresses = Geocoder(context, Locale("ar"))
                    .getFromLocation(loc.latitude, loc.longitude, 1)
                addresses?.firstOrNull()?.let { addr ->
                    addr.locality ?: addr.subAdminArea ?: addr.adminArea ?: addr.countryName
                }
            } catch (_: Exception) {
                null
            }
        } ?: "موقعي الحالي"

        Triple(cityName, loc.latitude, loc.longitude)
    } catch (_: Exception) {
        null
    }
}
