package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.service.HijriCalendarCell
import com.example.service.HijriCalendarService
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun IslamicCalendarScreen(viewModel: NoorViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val strings by viewModel.strings.collectAsStateWithLifecycle()
    val hijriToday by viewModel.hijriToday.collectAsStateWithLifecycle()
    val gregorianToday by viewModel.gregorianToday.collectAsStateWithLifecycle()
    val ramadanStatus by viewModel.ramadanStatus.collectAsStateWithLifecycle()
    val upcomingEvents by viewModel.upcomingEvents.collectAsStateWithLifecycle()
    val prayerDay by viewModel.prayerTimesDay.collectAsStateWithLifecycle()

    val targetTz = remember(prayerDay.location) {
        com.example.service.PrayerTimeCalculator.resolveTimeZone(prayerDay.location)
    }

    var displayYear by remember(hijriToday.year) { mutableStateOf(hijriToday.year) }
    var displayMonth by remember(hijriToday.month) { mutableStateOf(hijriToday.month) }
    var selectedCell by remember { mutableStateOf<HijriCalendarCell?>(null) }

    val monthHeader = remember(displayYear, displayMonth) {
        HijriCalendarService.getMonthHeaderInfo(displayYear, displayMonth)
    }
    val (leadingEmpty, monthCells) = remember(displayYear, displayMonth, settings.hijriAdjustmentDays, targetTz) {
        HijriCalendarService.getHijriMonthGrid(displayYear, displayMonth, settings.hijriAdjustmentDays, targetTz)
    }

    val fullDateFmt = remember(targetTz) {
        SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.ENGLISH).apply { timeZone = targetTz }
    }
    val shortDateFmt = remember(targetTz) {
        SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).apply { timeZone = targetTz }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Banner
        item {
            LuxuryIslamicCard(cornerRadius = 22.dp, borderColor = LuxuryGold.copy(alpha = 0.45f)) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.qaCalendar,
                                style = MaterialTheme.typography.headlineSmall.copy(
                                    fontFamily = AmiriFontFamily,
                                    color = LuxuryGold,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = hijriToday.formatted(settings.languageCode),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = PureWhite
                                )
                            )
                            Text(
                                text = gregorianToday,
                                style = MaterialTheme.typography.bodySmall.copy(color = SoftCream)
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                displayYear = hijriToday.year
                                displayMonth = hijriToday.month
                                val todayGrid = HijriCalendarService.getHijriMonthGrid(
                                    hijriToday.year,
                                    hijriToday.month,
                                    settings.hijriAdjustmentDays,
                                    targetTz
                                ).second
                                selectedCell = todayGrid.firstOrNull { it.isToday }
                            },
                            border = androidx.compose.foundation.BorderStroke(1.dp, LuxuryGold),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = LuxuryGold)
                        ) {
                            Text(strings.todayLabel, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Hijri Date Adjustment (+/- 2 days for moon sighting)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(EmeraldMainBg.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.hijriAdjustment,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = PureWhite,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            Text(
                                text = strings.adjustDaysDesc,
                                style = MaterialTheme.typography.labelSmall.copy(color = CreamMuted)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { viewModel.setHijriAdjustment(settings.hijriAdjustmentDays - 1) },
                                enabled = settings.hijriAdjustmentDays > -2,
                                modifier = Modifier.testTag("hijri_adjust_minus")
                            ) {
                                Icon(Icons.Default.RemoveCircleOutline, "Decrease Hijri Day", tint = LuxuryGold)
                            }
                            Text(
                                text = if (settings.hijriAdjustmentDays > 0) "+${settings.hijriAdjustmentDays}d" else "${settings.hijriAdjustmentDays}d",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = LuxuryGold,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            IconButton(
                                onClick = { viewModel.setHijriAdjustment(settings.hijriAdjustmentDays + 1) },
                                enabled = settings.hijriAdjustmentDays < 2,
                                modifier = Modifier.testTag("hijri_adjust_plus")
                            ) {
                                Icon(Icons.Default.AddCircleOutline, "Increase Hijri Day", tint = LuxuryGold)
                            }
                        }
                    }
                }
            }
        }

        // Ramadan Countdown Card
        item {
            val (isRamadan, value) = ramadanStatus
            LuxuryIslamicCard(
                containerColor = EmeraldCardSurface,
                borderColor = LuxuryGold.copy(alpha = 0.45f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .background(LuxuryGold.copy(alpha = 0.18f), CircleShape)
                                .border(1.dp, LuxuryGold, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.NightsStay, strings.ramadanCountdown, tint = LuxuryGold)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = strings.ramadanCountdown,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = LuxuryGold,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = if (isRamadan) "${strings.ramadanMubarakDay} $value" else "$value ${strings.daysLeft}",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    color = PureWhite,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }
                    Text(
                        text = "$value",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = PlusJakartaFontFamily,
                            color = LuxuryGold,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }

        // Month Navigator + Calendar Grid
        item {
            LuxuryIslamicCard {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = {
                                if (displayMonth == 1) {
                                    displayMonth = 12
                                    displayYear -= 1
                                } else {
                                    displayMonth -= 1
                                }
                                selectedCell = null
                            },
                            modifier = Modifier.testTag("calendar_prev_month")
                        ) {
                            Icon(Icons.Default.ChevronLeft, "Previous Month", tint = LuxuryGold)
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${monthHeader.monthName(settings.languageCode)} $displayYear",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = PureWhite
                                ),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = monthHeader.monthNameAr,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = AmiriFontFamily,
                                    color = LuxuryGoldSoft
                                ),
                                textAlign = TextAlign.Center
                            )
                        }

                        IconButton(
                            onClick = {
                                if (displayMonth == 12) {
                                    displayMonth = 1
                                    displayYear += 1
                                } else {
                                    displayMonth += 1
                                }
                                selectedCell = null
                            },
                            modifier = Modifier.testTag("calendar_next_month")
                        ) {
                            Icon(Icons.Default.ChevronRight, "Next Month", tint = LuxuryGold)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Weekday Headers (Sun..Sat) localized
                    val weekdays = when (settings.languageCode) {
                        "ur" -> listOf("اتوار", "پیر", "منگل", "بدھ", "جمعرات", "جمعہ", "ہفتہ")
                        "hi" -> listOf("रवि", "सोम", "मंगल", "बुध", "गुरु", "शुक्र", "शनि")
                        else -> listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
                    }
                    Row(modifier = Modifier.fillMaxWidth()) {
                        weekdays.forEachIndexed { idx, day ->
                            Text(
                                text = day,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (idx == 5) LuxuryGold else CreamMuted
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Calendar cells grid
                    val totalSlots = leadingEmpty + monthCells.size
                    val rowCount = (totalSlots + 6) / 7
                    for (r in 0 until rowCount) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (c in 0 until 7) {
                                val slotIdx = r * 7 + c
                                val cellIndex = slotIdx - leadingEmpty
                                val cell = monthCells.getOrNull(cellIndex)
                                if (cell == null) {
                                    Spacer(modifier = Modifier.weight(1f).height(50.dp))
                                } else {
                                    val isSelected = selectedCell?.hijriDay == cell.hijriDay
                                    val bgColor = when {
                                        cell.isToday -> LuxuryGold
                                        isSelected -> LuxuryGold.copy(alpha = 0.25f)
                                        cell.event != null -> EmeraldLightSurface
                                        else -> EmeraldMainBg.copy(alpha = 0.45f)
                                    }
                                    val borderColor = when {
                                        cell.isToday || isSelected -> LuxuryGold
                                        cell.event != null -> LuxuryGold.copy(alpha = 0.55f)
                                        else -> Color.Transparent
                                    }
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(52.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(bgColor)
                                            .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                                            .clickable { selectedCell = cell }
                                            .padding(2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = "${cell.hijriDay}",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                fontFamily = PlusJakartaFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                color = if (cell.isToday) EmeraldMainBg else PureWhite
                                            ),
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = "${cell.gregorianDay} ${cell.gregorianMonthShort}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = PlusJakartaFontFamily,
                                                fontSize = 9.sp,
                                                color = if (cell.isToday) EmeraldMainBg.copy(alpha = 0.85f) else CreamMuted
                                            ),
                                            textAlign = TextAlign.Center,
                                            maxLines = 1
                                        )
                                        if (cell.event != null) {
                                            Box(
                                                modifier = Modifier
                                                    .size(5.dp)
                                                    .background(
                                                        if (cell.isToday) EmeraldMainBg else LuxuryGold,
                                                        CircleShape
                                                    )
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Selected day detail panel
                    selectedCell?.let { cell ->
                        Spacer(modifier = Modifier.height(12.dp))
                        val gregFmt = fullDateFmt.format(Date(cell.gregorianTimeMillis))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(EmeraldMainBg.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                .border(1.dp, LuxuryGoldMuted, RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "${cell.hijriDay} ${monthHeader.monthName(settings.languageCode)} ${cell.hijriYear} • $gregFmt",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = LuxuryGoldSoft,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            cell.event?.let { ev ->
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = ev.title(settings.languageCode),
                                    style = MaterialTheme.typography.titleMedium.copy(color = PureWhite, fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = ev.description(settings.languageCode),
                                    style = MaterialTheme.typography.bodySmall.copy(color = SoftCream)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Upcoming Islamic Events List (Ramadan, Eid-ul-Fitr, Eid-ul-Adha, Ashura, Shab-e-Barat, etc.)
        item {
            Text(
                text = strings.upcomingEvents,
                style = MaterialTheme.typography.titleLarge.copy(
                    color = LuxuryGold,
                    fontWeight = FontWeight.Bold
                )
            )
        }

        items(upcomingEvents) { item ->
            val gregStr = shortDateFmt.format(Date(item.gregorianDateMillis))
            val hijriStr = "${item.event.hijriDay} ${HijriCalendarService.getMonthHeaderInfo(item.hijriYear, item.event.hijriMonth).monthName(settings.languageCode)} ${item.hijriYear}"
            LuxuryIslamicCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.event.title(settings.languageCode),
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "$hijriStr  •  $gregStr",
                            style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGoldSoft)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = item.event.description(settings.languageCode),
                            style = MaterialTheme.typography.bodySmall.copy(color = CreamMuted),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = LuxuryGold.copy(alpha = 0.16f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (item.daysRemaining == 0) strings.todayLabel else "${item.daysRemaining}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = LuxuryGold,
                                    fontWeight = FontWeight.Bold
                                ),
                                textAlign = TextAlign.Center
                            )
                            if (item.daysRemaining > 0) {
                                Text(
                                    text = when (settings.languageCode) {
                                        "ur" -> "دن"
                                        "hi" -> "दिन"
                                        else -> "days"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(color = SoftCream, fontSize = 10.sp),
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
