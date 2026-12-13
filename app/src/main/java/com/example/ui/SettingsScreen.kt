package com.example.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.NoorStaticData
import com.example.service.*
import com.example.ui.theme.*

@Composable
fun SettingsScreen(viewModel: NoorViewModel) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val strings by viewModel.strings.collectAsStateWithLifecycle()
    val prayerDay by viewModel.prayerTimesDay.collectAsStateWithLifecycle()
    val rawBookmarks by viewModel.allBookmarks.collectAsStateWithLifecycle()
    val totalLogCount by viewModel.allTasbeehs.collectAsStateWithLifecycle()
    val quizHist by viewModel.quizHistory.collectAsStateWithLifecycle()

    var hasNotifPermission by remember { mutableStateOf(PrayerNotificationHelper.hasNotificationPermission(context)) }
    var hasExactAlarmPermission by remember { mutableStateOf(PrayerAlarmScheduler.canScheduleExactAlarms(context)) }
    var isBatteryUnrestricted by remember { mutableStateOf(PrayerAlarmScheduler.isIgnoringBatteryOptimizations(context)) }
    var showCityMenu by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPermission = PrayerNotificationHelper.hasNotificationPermission(context)
                hasExactAlarmPermission = PrayerAlarmScheduler.canScheduleExactAlarms(context)
                isBatteryUnrestricted = PrayerAlarmScheduler.isIgnoringBatteryOptimizations(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted || PrayerNotificationHelper.hasNotificationPermission(context)
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.refreshGpsLocation()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Screen Header
        item {
            Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = AmiriFontFamily,
                    color = LuxuryGold,
                    fontWeight = FontWeight.Bold
                )
            )
        }

        // 1. Language Selector (1. English, 2. Hindi, 3. Urdu)
        item {
            LuxuryIslamicCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Translate, strings.languageSetting, tint = LuxuryGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.languageSetting,
                            style = MaterialTheme.typography.titleMedium.copy(color = PureWhite, fontWeight = FontWeight.Bold)
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    val languages = listOf(
                        Triple("en", "1. English", "English"),
                        Triple("hi", "2. हिन्दी", "Hindi"),
                        Triple("ur", "3. اردو", "Urdu")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        languages.forEach { (code, primaryLabel, subLabel) ->
                            val selected = settings.languageCode == code
                            Surface(
                                onClick = { viewModel.setLanguage(code) },
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) LuxuryGold else EmeraldMainBg.copy(alpha = 0.75f),
                                border = BorderStroke(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) LuxuryGoldSoft else LuxuryGoldMuted
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 54.dp)
                                    .testTag("lang_chip_$code")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = primaryLabel,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) EmeraldMainBg else PureWhite
                                        ),
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                    if (primaryLabel != "1. $subLabel") {
                                        Text(
                                            text = subLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = if (selected) EmeraldSecondaryBg else CreamMuted,
                                                fontSize = 10.sp
                                            ),
                                            textAlign = TextAlign.Center,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Location Settings (India • Rajasthan • Merta City + GPS)
        item {
            LuxuryIslamicCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOn, strings.locationSettings, tint = LuxuryGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = strings.locationSettings,
                                style = MaterialTheme.typography.titleMedium.copy(color = PureWhite, fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = strings.countryIndiaStateRaj,
                                style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGoldSoft)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { showCityMenu = true },
                            modifier = Modifier.fillMaxWidth(),
                            border = BorderStroke(1.dp, LuxuryGoldMuted),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite)
                        ) {
                            Text(
                                text = "${strings.selectCity}: ${prayerDay.location.displayName(settings.languageCode)}",
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Default.ArrowDropDown, "Cities", tint = LuxuryGold)
                        }
                        DropdownMenu(
                            expanded = showCityMenu,
                            onDismissRequest = { showCityMenu = false },
                            modifier = Modifier.background(EmeraldSecondaryBg)
                        ) {
                            PrayerTimeCalculator.RAJASTHAN_AND_INDIA_CITIES.forEach { city ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = city.displayName(settings.languageCode),
                                            color = if (!settings.useGpsLocation && settings.selectedCityId == city.id) LuxuryGold else PureWhite
                                        )
                                    },
                                    onClick = {
                                        viewModel.selectCity(city.id)
                                        showCityMenu = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.useGpsLocation,
                            style = MaterialTheme.typography.bodyMedium.copy(color = SoftCream),
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = settings.useGpsLocation,
                            onCheckedChange = { enabled ->
                                if (enabled && !LocationHelper.hasLocationPermission(context)) {
                                    locationPermissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_COARSE_LOCATION,
                                            Manifest.permission.ACCESS_FINE_LOCATION
                                        )
                                    )
                                }
                                viewModel.setUseGps(enabled)
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = EmeraldMainBg, checkedTrackColor = LuxuryGold)
                        )
                    }
                }
            }
        }

        // 3. Prayer Calculation & Hijri Date Adjustment
        item {
            LuxuryIslamicCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Calculate, strings.calculationSettings, tint = LuxuryGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.calculationSettings,
                            style = MaterialTheme.typography.titleMedium.copy(color = PureWhite, fontWeight = FontWeight.Bold)
                        )
                    }

                    Text(strings.calculationMethod, style = MaterialTheme.typography.labelLarge, color = LuxuryGoldSoft)
                    CalculationMethod.entries.forEach { method ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { viewModel.setCalculationMethod(method.id) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.calculationMethodId == method.id,
                                onClick = { viewModel.setCalculationMethod(method.id) },
                                colors = RadioButtonDefaults.colors(selectedColor = LuxuryGold, unselectedColor = CreamMuted)
                            )
                            Text(
                                text = method.label(settings.languageCode),
                                style = MaterialTheme.typography.bodySmall.copy(color = PureWhite)
                            )
                        }
                    }

                    HorizontalDivider(color = LuxuryGoldMuted)
                    Text(strings.asrJuristicMethod, style = MaterialTheme.typography.labelLarge, color = LuxuryGoldSoft)
                    AsrJuristicMethod.entries.forEach { jur ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { viewModel.setJuristicMethod(jur.id) }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.juristicMethodId == jur.id,
                                onClick = { viewModel.setJuristicMethod(jur.id) },
                                colors = RadioButtonDefaults.colors(selectedColor = LuxuryGold, unselectedColor = CreamMuted)
                            )
                            Text(
                                text = jur.label(settings.languageCode),
                                style = MaterialTheme.typography.bodySmall.copy(color = PureWhite)
                            )
                        }
                    }

                    HorizontalDivider(color = LuxuryGoldMuted)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.hijriAdjustment, style = MaterialTheme.typography.labelLarge, color = PureWhite)
                            Text(strings.adjustDaysDesc, style = MaterialTheme.typography.labelSmall, color = CreamMuted)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { viewModel.setHijriAdjustment(settings.hijriAdjustmentDays - 1) },
                                enabled = settings.hijriAdjustmentDays > -2
                            ) {
                                Icon(Icons.Default.Remove, "Decrease", tint = LuxuryGold)
                            }
                            Text(
                                text = if (settings.hijriAdjustmentDays > 0) "+${settings.hijriAdjustmentDays}" else "${settings.hijriAdjustmentDays}",
                                color = LuxuryGold,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = { viewModel.setHijriAdjustment(settings.hijriAdjustmentDays + 1) },
                                enabled = settings.hijriAdjustmentDays < 2
                            ) {
                                Icon(Icons.Default.Add, "Increase", tint = LuxuryGold)
                            }
                        }
                    }
                }
            }
        }

        // 4. Prayer Notifications, Sound, Adhan Audio, Exact Alarm & Battery Settings
        item {
            LuxuryIslamicCard(borderColor = LuxuryGold.copy(alpha = 0.45f)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.NotificationsActive, strings.notificationSettings, tint = LuxuryGold)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.notificationSettings,
                            style = MaterialTheme.typography.titleMedium.copy(color = PureWhite, fontWeight = FontWeight.Bold)
                        )
                    }

                    // Permission Check Buttons
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                        Button(
                            onClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                            colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = EmeraldMainBg),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.grantNotificationPermission, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !hasExactAlarmPermission) {
                        OutlinedButton(
                            onClick = {
                                try {
                                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                }
                            },
                            border = BorderStroke(1.dp, LuxuryGold),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = LuxuryGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(strings.exactAlarmPermission, fontWeight = FontWeight.Bold)
                        }
                    }

                    // Sound / Adhan / Vibration toggles
                    SettingsSwitchRow(
                        label = strings.notificationSound,
                        checked = settings.notificationSoundEnabled,
                        onCheckedChange = { viewModel.setNotificationSound(it) }
                    )
                    SettingsSwitchRow(
                        label = strings.adhanAudioOption,
                        checked = settings.adhanAudioEnabled,
                        onCheckedChange = { viewModel.setAdhanAudio(it) }
                    )
                    SettingsSwitchRow(
                        label = strings.vibration,
                        checked = settings.notificationVibrationEnabled,
                        onCheckedChange = { viewModel.setNotificationVibration(it) }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.previewNotificationSound() },
                            border = BorderStroke(1.dp, LuxuryGoldMuted),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = LuxuryGold),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.VolumeUp, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.previewSound, maxLines = 1)
                        }

                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !PrayerNotificationHelper.hasNotificationPermission(context)) {
                                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    viewModel.sendTestPrayerNotification()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = EmeraldMainBg),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_prayer_notification_btn")
                        ) {
                            Text(strings.sendTestNotification, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }

                    HorizontalDivider(color = LuxuryGoldMuted)

                    // Individual Prayer Alerts
                    listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha").forEach { key ->
                        SettingsSwitchRow(
                            label = strings.prayerName(key),
                            checked = settings.isPrayerNotifyEnabled(key),
                            onCheckedChange = { viewModel.togglePrayerNotify(key) }
                        )
                    }

                    HorizontalDivider(color = LuxuryGoldMuted)

                    // Battery Optimization Guidance
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(EmeraldMainBg.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                            .padding(12.dp)
                    ) {
                        Text(
                            text = strings.batteryOptimizationTitle,
                            style = MaterialTheme.typography.labelLarge.copy(color = LuxuryGoldSoft, fontWeight = FontWeight.Bold)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.batteryOptimizationDesc,
                            style = MaterialTheme.typography.bodySmall.copy(color = CreamMuted)
                        )
                        if (!isBatteryUnrestricted) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    try {
                                        context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                                    } catch (_: Exception) {
                                    }
                                    isBatteryUnrestricted = PrayerAlarmScheduler.isIgnoringBatteryOptimizations(context)
                                },
                                border = BorderStroke(1.dp, LuxuryGoldMuted),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = LuxuryGold)
                            ) {
                                Text(strings.openBatterySettings)
                            }
                        }
                    }
                }
            }
        }

        // 5. Dark Mode
        item {
            LuxuryIslamicCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    SettingsSwitchRow(
                        label = strings.darkMode,
                        checked = settings.isDarkMode,
                        onCheckedChange = { viewModel.setDarkMode(it) }
                    )
                }
            }
        }

        // 6. Preserved Profile Stats & Bookmarks
        item {
            val totalTasbeehSessions = totalLogCount.sumOf { it.totalDone }
            LuxuryIslamicCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.profileStats,
                        style = MaterialTheme.typography.titleMedium.copy(color = LuxuryGold, fontWeight = FontWeight.Bold)
                    )
                    StatLine(
                        when (settings.languageCode) {
                            "ur" -> "مجموعی تسبیحات"
                            "hi" -> "कुल तस्बीह गिनती"
                            else -> "Tasbeeh Zikr Count"
                        },
                        "$totalTasbeehSessions"
                    )
                    StatLine(strings.savedBookmarks, "${rawBookmarks.size}")
                    StatLine(strings.dailyPrayerTracker, "${viewModel.prayerTrackerStateByDay.value.values.count { it }}/5")
                    StatLine(strings.navQuiz, "${quizHist.size}")
                }
            }
        }

        if (rawBookmarks.isNotEmpty()) {
            item {
                LuxuryIslamicCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = strings.savedBookmarks,
                            style = MaterialTheme.typography.titleMedium.copy(color = LuxuryGold, fontWeight = FontWeight.Bold)
                        )
                        rawBookmarks.forEach { bookmark ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(EmeraldMainBg.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${bookmark.surahNameUrdu} (${bookmark.surahNumber}:${bookmark.verseNumber})",
                                        style = MaterialTheme.typography.labelLarge.copy(color = LuxuryGoldSoft, fontWeight = FontWeight.Bold)
                                    )
                                    Row {
                                        IconButton(
                                            onClick = {
                                                val target = NoorStaticData.surahsList.find { it.number == bookmark.surahNumber }
                                                viewModel.selectSurah(target, initialAyah = bookmark.verseNumber)
                                                viewModel.activeRoute = "quran"
                                            }
                                        ) {
                                            Icon(Icons.Default.MenuBook, "Open Surah", tint = LuxuryGold)
                                        }
                                        IconButton(
                                            onClick = {
                                                viewModel.toggleBookmark(
                                                    bookmark.surahNumber,
                                                    bookmark.verseNumber,
                                                    bookmark.arabicText,
                                                    bookmark.urduTranslation,
                                                    bookmark.surahNameUrdu
                                                )
                                            }
                                        ) {
                                            Icon(Icons.Default.Delete, "Remove Bookmark", tint = Color(0xFFE57373))
                                        }
                                    }
                                }
                                Text(
                                    text = bookmark.arabicText,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = AmiriFontFamily, color = PureWhite)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7. About IBADAT ISLAM
        item {
            LuxuryIslamicCard(borderColor = LuxuryGold.copy(alpha = 0.4f)) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_noor_logo_1796960066694),
                        contentDescription = "IBADAT ISLAM Emblem",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, LuxuryGold, CircleShape)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = strings.aboutTitle,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = AmiriFontFamily,
                            color = LuxuryGold,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "${strings.arabicBranding} • ${strings.subtitle}",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = LuxuryGoldSoft,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.aboutDescription,
                        style = MaterialTheme.typography.bodySmall.copy(color = SoftCream),
                        lineHeight = 20.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "IBADAT ISLAM • Version 2.0 • Rajasthan, India Edition",
                        style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGoldSoft)
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(color = PureWhite),
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = EmeraldMainBg,
                checkedTrackColor = LuxuryGold,
                uncheckedThumbColor = CreamMuted,
                uncheckedTrackColor = EmeraldMainBg
            )
        )
    }
}

@Composable
private fun StatLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = SoftCream)
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold, color = LuxuryGold))
    }
}
