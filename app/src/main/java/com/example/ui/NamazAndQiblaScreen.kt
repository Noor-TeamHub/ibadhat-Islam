package com.example.ui

import android.Manifest
import android.hardware.SensorManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.NoorStaticData
import com.example.service.*
import com.example.ui.theme.*
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun NamazAndQiblaScreen(viewModel: NoorViewModel) {
    val strings by viewModel.strings.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        LiquidGlassTabBar(
            tabs = listOf(
                Triple(strings.rajasthanTimings, "tab_namaz_timings") { viewModel.namazSubTab = 0 },
                Triple(strings.qaQibla, "tab_qibla_compass") { viewModel.namazSubTab = 1 },
                Triple(strings.qaNamazGuide, "tab_namaz_guide") { viewModel.namazSubTab = 2 }
            ),
            selectedIndex = viewModel.namazSubTab
        )

        when (viewModel.namazSubTab) {
            0 -> RajasthanNamazTimingsTab(viewModel)
            1 -> RealQiblaCompassTab(viewModel)
            else -> NamazGuideTab(viewModel)
        }
    }
}

@Composable
private fun RajasthanNamazTimingsTab(viewModel: NoorViewModel) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val strings by viewModel.strings.collectAsStateWithLifecycle()
    val prayerDay by viewModel.prayerTimesDay.collectAsStateWithLifecycle()
    val countdown by viewModel.countdownText.collectAsStateWithLifecycle()
    val isFetchingGps by viewModel.isFetchingGps.collectAsStateWithLifecycle()
    val gpsMessage by viewModel.gpsMessage.collectAsStateWithLifecycle()

    var showCityMenu by remember { mutableStateOf(false) }
    var showCalcMenu by remember { mutableStateOf(false) }
    var showJuristicMenu by remember { mutableStateOf(false) }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.refreshGpsLocation()
        }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Location Card (India -> Rajasthan -> Merta City default + GPS)
        item {
            LuxuryIslamicCard(borderColor = LuxuryGold.copy(alpha = 0.45f)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = strings.countryIndiaStateRaj,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = LuxuryGoldSoft,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(EmeraldMainBg.copy(alpha = 0.65f))
                                    .border(1.dp, LuxuryGoldMuted, RoundedCornerShape(12.dp))
                                    .clickable { showCityMenu = true }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("city_selector_btn"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Icons.Default.LocationOn, "Location", tint = LuxuryGold, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = prayerDay.location.displayName(settings.languageCode),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            color = PureWhite,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(Icons.Default.ArrowDropDown, "Select City", tint = LuxuryGold)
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
                                                color = if (!settings.useGpsLocation && settings.selectedCityId == city.id) LuxuryGold else PureWhite,
                                                fontWeight = if (city.id == "merta_city") FontWeight.Bold else FontWeight.Normal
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

                        Spacer(modifier = Modifier.width(10.dp))

                        FilledTonalButton(
                            onClick = {
                                if (LocationHelper.hasLocationPermission(context)) {
                                    viewModel.refreshGpsLocation()
                                } else {
                                    locationLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_COARSE_LOCATION,
                                            Manifest.permission.ACCESS_FINE_LOCATION
                                        )
                                    )
                                }
                            },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = if (settings.useGpsLocation) LuxuryGold else EmeraldLightSurface,
                                contentColor = if (settings.useGpsLocation) EmeraldMainBg else LuxuryGold
                            ),
                            modifier = Modifier.testTag("namaz_gps_btn")
                        ) {
                            if (isFetchingGps) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = LuxuryGold)
                            } else {
                                Icon(Icons.Default.MyLocation, "GPS", modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("GPS", fontWeight = FontWeight.Bold)
                        }
                    }

                    gpsMessage?.let { msg ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGoldSoft)
                        )
                    }
                }
            }
        }

        // Next Prayer Countdown Card
        item {
            LuxuryIslamicCard(
                containerColor = GlassSurfaceHighlight,
                borderColor = LuxuryGold.copy(alpha = 0.55f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = strings.nextPrayer.uppercase(),
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = CreamMuted,
                            letterSpacing = 0.8.sp
                        ),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.prayerName(prayerDay.nextPrayerKey),
                        style = MaterialTheme.typography.headlineMedium.copy(
                            color = PureWhite,
                            fontWeight = FontWeight.Bold
                        ),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = prayerDay.nextPrayerFormatted,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = PlusJakartaFontFamily,
                            color = LuxuryGoldSoft,
                            fontWeight = FontWeight.SemiBold
                        ),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = strings.timeRemaining.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = CreamMuted,
                            letterSpacing = 0.8.sp
                        ),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = countdown,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = PlusJakartaFontFamily,
                            color = LuxuryGold,
                            fontWeight = FontWeight.Bold
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("namaz_countdown")
                    )
                }
            }
        }

        // Calculation Method & Asr Juristic Method Quick Selectors
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { showCalcMenu = true },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, LuxuryGoldMuted),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SoftCream)
                    ) {
                        Text(
                            text = prayerDay.method.label(settings.languageCode),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    DropdownMenu(
                        expanded = showCalcMenu,
                        onDismissRequest = { showCalcMenu = false },
                        modifier = Modifier.background(EmeraldSecondaryBg)
                    ) {
                        CalculationMethod.entries.forEach { method ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        method.label(settings.languageCode),
                                        color = if (method == prayerDay.method) LuxuryGold else PureWhite
                                    )
                                },
                                onClick = {
                                    viewModel.setCalculationMethod(method.id)
                                    showCalcMenu = false
                                }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { showJuristicMenu = true },
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, LuxuryGoldMuted),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SoftCream)
                    ) {
                        Text(
                            text = prayerDay.juristic.label(settings.languageCode),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    DropdownMenu(
                        expanded = showJuristicMenu,
                        onDismissRequest = { showJuristicMenu = false },
                        modifier = Modifier.background(EmeraldSecondaryBg)
                    ) {
                        AsrJuristicMethod.entries.forEach { jur ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        jur.label(settings.languageCode),
                                        color = if (jur == prayerDay.juristic) LuxuryGold else PureWhite
                                    )
                                },
                                onClick = {
                                    viewModel.setJuristicMethod(jur.id)
                                    showJuristicMenu = false
                                }
                            )
                        }
                    }
                }
            }
        }

        // All Prayer Times with Per-Prayer Notification Toggle
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                prayerDay.slots.forEach { slot ->
                    val isNext = slot.key == prayerDay.nextPrayerKey
                    val isNotifyEnabled = settings.isPrayerNotifyEnabled(slot.key)
                    LuxuryIslamicCard(
                        containerColor = if (isNext) EmeraldLightSurface else EmeraldSecondaryBg,
                        borderColor = if (isNext) LuxuryGold else LuxuryGold.copy(alpha = 0.22f),
                        cornerRadius = 16.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(
                                            if (isNext) LuxuryGold else LuxuryGold.copy(alpha = 0.14f),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (slot.key == "Fajr" || slot.key == "Sunrise") Icons.Default.WbTwilight
                                        else if (slot.key == "Dhuhr" || slot.key == "Asr") Icons.Default.WbSunny
                                        else Icons.Default.NightsStay,
                                        contentDescription = strings.prayerName(slot.key),
                                        tint = if (isNext) EmeraldMainBg else LuxuryGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = strings.prayerName(slot.key),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            color = if (isNext) LuxuryGoldSoft else PureWhite,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    if (isNext) {
                                        Text(
                                            text = strings.nextPrayer,
                                            style = MaterialTheme.typography.labelSmall.copy(color = LuxuryGold)
                                        )
                                    }
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = slot.formattedTime,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontFamily = PlusJakartaFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isNext) LuxuryGold else PureWhite
                                    )
                                )
                                if (slot.isMandatoryPrayer) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    IconButton(
                                        onClick = {
                                            if (!isNotifyEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                                !PrayerNotificationHelper.hasNotificationPermission(context)
                                            ) {
                                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            }
                                            viewModel.togglePrayerNotify(slot.key)
                                        },
                                        modifier = Modifier.testTag("prayer_notify_toggle_${slot.key}")
                                    ) {
                                        Icon(
                                            imageVector = if (isNotifyEnabled) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                                            contentDescription = "Toggle ${slot.key} Notification",
                                            tint = if (isNotifyEnabled) LuxuryGold else CreamMuted.copy(alpha = 0.5f)
                                        )
                                    }
                                } else {
                                    Spacer(modifier = Modifier.width(48.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RealQiblaCompassTab(viewModel: NoorViewModel) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val strings by viewModel.strings.collectAsStateWithLifecycle()
    val prayerDay by viewModel.prayerTimesDay.collectAsStateWithLifecycle()
    val compassReading by viewModel.compassReading.collectAsStateWithLifecycle()
    val isFetchingGps by viewModel.isFetchingGps.collectAsStateWithLifecycle()

    var hasLocationPermission by remember { mutableStateOf(LocationHelper.hasLocationPermission(context)) }
    var showCalibrationHelp by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        if (granted) {
            viewModel.refreshGpsLocation()
        }
    }

    // Lifecycle-aware real magnetometer sensor registration
    DisposableEffect(Unit) {
        viewModel.startCompass()
        onDispose {
            viewModel.stopCompass()
        }
    }

    val qiblaBearing = prayerDay.qiblaBearingDegrees.toFloat()
    val azimuth = compassReading.azimuthTrueNorth
    // Angle of Kaaba relative to phone's current heading
    val relativeQiblaAngle = ((qiblaBearing - azimuth) % 360f + 360f) % 360f
    val angularDiff = minOf(relativeQiblaAngle, 360f - relativeQiblaAngle)
    val isAligned = compassReading.isReceivingLiveData && angularDiff <= 5f

    // Continuous angle unwrapping prevents 360->0 degree reverse spin when crossing North
    var continuousDialTarget by remember { mutableFloatStateOf(-azimuth) }
    var continuousQiblaTarget by remember { mutableFloatStateOf(qiblaBearing - azimuth) }
    SideEffect {
        continuousDialTarget = CompassMath.unwrapShortestAngle(continuousDialTarget, -azimuth)
        continuousQiblaTarget = CompassMath.unwrapShortestAngle(continuousQiblaTarget, qiblaBearing - azimuth)
    }

    val animatedDialRotation by animateFloatAsState(
        targetValue = continuousDialTarget,
        animationSpec = spring(stiffness = 220f, dampingRatio = 0.85f),
        label = "qibla_dial_rotation"
    )
    val animatedQiblaRotation by animateFloatAsState(
        targetValue = continuousQiblaTarget,
        animationSpec = spring(stiffness = 220f, dampingRatio = 0.85f),
        label = "qibla_needle_rotation"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Location & Permission Banner
        item {
            LuxuryIslamicCard(borderColor = LuxuryGold.copy(alpha = 0.45f)) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = prayerDay.location.displayName(settings.languageCode),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = String.format(
                                    "%.4f°N, %.4f°E",
                                    prayerDay.location.latitude,
                                    prayerDay.location.longitude
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(color = CreamMuted)
                            )
                        }

                        Button(
                            onClick = {
                                if (LocationHelper.hasLocationPermission(context)) {
                                    hasLocationPermission = true
                                    viewModel.refreshGpsLocation()
                                } else {
                                    permissionLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.ACCESS_COARSE_LOCATION,
                                            Manifest.permission.ACCESS_FINE_LOCATION
                                        )
                                    )
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = LuxuryGold,
                                contentColor = EmeraldMainBg
                            ),
                            modifier = Modifier.testTag("qibla_gps_btn")
                        ) {
                            if (isFetchingGps) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = EmeraldMainBg)
                            } else {
                                Icon(Icons.Default.MyLocation, "GPS", modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (hasLocationPermission) "GPS" else strings.grantLocationPermission,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Sensor Accuracy & Calibration Instructions Card
        item {
            val accuracyLabel = when (compassReading.accuracy) {
                SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> strings.accuracyHigh
                SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> strings.accuracyMedium
                else -> strings.accuracyLow
            }
            val needsCal = compassReading.needsCalibration

            LuxuryIslamicCard(
                borderColor = if (needsCal || !compassReading.hasSensor) Color(0xFFFFB74D) else LuxuryGoldMuted
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                imageVector = if (needsCal || !compassReading.hasSensor) Icons.Default.Warning else Icons.Default.Verified,
                                contentDescription = "Sensor Status",
                                tint = if (needsCal || !compassReading.hasSensor) Color(0xFFFFB74D) else LuxuryGold,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (compassReading.hasSensor) accuracyLabel else strings.sensorUnavailableMsg,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = PureWhite,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                        if (compassReading.hasSensor) {
                            TextButton(onClick = { showCalibrationHelp = !showCalibrationHelp }) {
                                Text(
                                    text = when (settings.languageCode) {
                                        "ur" -> "کیلیبریٹ"
                                        "hi" -> "कैलिब्रेट"
                                        else -> "Calibrate"
                                    },
                                    color = LuxuryGold
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = needsCal || showCalibrationHelp) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .background(EmeraldMainBg.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                                .padding(10.dp)
                        ) {
                            Text(
                                text = strings.compassCalibrationTitle,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = LuxuryGoldSoft,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = strings.compassCalibrationMsg,
                                style = MaterialTheme.typography.bodySmall.copy(color = SoftCream)
                            )
                        }
                    }
                }
            }
        }

        // Circular Luxury Qibla Compass
        item {
            LuxuryIslamicCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 26.dp,
                borderColor = if (isAligned) LuxuryGold else LuxuryGold.copy(alpha = 0.38f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = strings.qiblaDirection,
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = LuxuryGold,
                            fontWeight = FontWeight.Bold
                        ),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "${prayerDay.qiblaBearingDegrees}° ${strings.degreesFromNorth}",
                        style = MaterialTheme.typography.bodySmall.copy(color = SoftCream),
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Box(
                        modifier = Modifier.size(270.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val outerR = size.minDimension / 2f - 8.dp.toPx()

                            // Outer glowing bezel
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        EmeraldLightSurface,
                                        EmeraldSecondaryBg
                                    )
                                ),
                                radius = outerR
                            )
                            drawCircle(
                                color = if (isAligned) LuxuryGold else LuxuryGold.copy(alpha = 0.65f),
                                radius = outerR,
                                style = Stroke(width = if (isAligned) 4.dp.toPx() else 2.5.dp.toPx())
                            )

                            // Rotating Compass Dial (North = 0°)
                            rotate(animatedDialRotation, pivot = Offset(cx, cy)) {
                                for (deg in 0 until 360 step 10) {
                                    val rad = Math.toRadians(deg.toDouble() - 90.0)
                                    val isMajor = deg % 30 == 0
                                    val tickLen = if (isMajor) 14.dp.toPx() else 7.dp.toPx()
                                    val startR = outerR - tickLen
                                    drawLine(
                                        color = if (deg == 0) Color(0xFFE57373) else LuxuryGold.copy(alpha = if (isMajor) 0.9f else 0.4f),
                                        start = Offset(cx + (startR * cos(rad)).toFloat(), cy + (startR * sin(rad)).toFloat()),
                                        end = Offset(cx + ((outerR - 3.dp.toPx()) * cos(rad)).toFloat(), cy + ((outerR - 3.dp.toPx()) * sin(rad)).toFloat()),
                                        strokeWidth = if (isMajor) 2.2.dp.toPx() else 1.dp.toPx(),
                                        cap = StrokeCap.Round
                                    )
                                }
                                // True North indicator triangle at 0°
                                val northTip = cy - outerR + 18.dp.toPx()
                                val northPath = Path().apply {
                                    moveTo(cx, northTip)
                                    lineTo(cx - 7.dp.toPx(), northTip + 14.dp.toPx())
                                    lineTo(cx + 7.dp.toPx(), northTip + 14.dp.toPx())
                                    close()
                                }
                                drawPath(northPath, color = Color(0xFFE57373))
                            }

                            // Rotating Qibla Pointer Arrow + Kaaba marker
                            rotate(animatedQiblaRotation, pivot = Offset(cx, cy)) {
                                val pointerLen = outerR - 34.dp.toPx()
                                drawLine(
                                    color = LuxuryGold,
                                    start = Offset(cx, cy),
                                    end = Offset(cx, cy - pointerLen),
                                    strokeWidth = 4.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                                // Kaaba Square Emblem at Qibla tip
                                val kaabaSize = 24.dp.toPx()
                                val kaabaTop = cy - pointerLen - kaabaSize / 2f
                                drawRect(
                                    color = Color(0xFF111111),
                                    topLeft = Offset(cx - kaabaSize / 2f, kaabaTop),
                                    size = androidx.compose.ui.geometry.Size(kaabaSize, kaabaSize)
                                )
                                drawRect(
                                    color = LuxuryGold,
                                    topLeft = Offset(cx - kaabaSize / 2f, kaabaTop),
                                    size = androidx.compose.ui.geometry.Size(kaabaSize, kaabaSize),
                                    style = Stroke(width = 2.dp.toPx())
                                )
                                // Gold band on Kaaba
                                drawLine(
                                    color = LuxuryGold,
                                    start = Offset(cx - kaabaSize / 2f, kaabaTop + kaabaSize * 0.3f),
                                    end = Offset(cx + kaabaSize / 2f, kaabaTop + kaabaSize * 0.3f),
                                    strokeWidth = 2.5.dp.toPx()
                                )
                            }

                            // Center gold pivot
                            drawCircle(color = LuxuryGold, radius = 8.dp.toPx(), center = Offset(cx, cy))
                            drawCircle(color = EmeraldMainBg, radius = 4.dp.toPx(), center = Offset(cx, cy))
                        }

                        // Fixed top phone-heading marker
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Phone Heading",
                            tint = if (isAligned) LuxuryGold else PureWhite,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .offset(y = (-6).dp)
                                .size(30.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = if (isAligned) LuxuryGold else EmeraldMainBg,
                        border = BorderStroke(1.dp, LuxuryGold)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mosque,
                                contentDescription = strings.kaabaIndicator,
                                tint = if (isAligned) EmeraldMainBg else LuxuryGold,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isAligned) {
                                    "${strings.kaabaIndicator} ✓"
                                } else {
                                    "${strings.kaabaIndicator}: ${qiblaBearing.toInt()}° | Heading: ${azimuth.toInt()}°"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (isAligned) EmeraldMainBg else PureWhite
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NamazGuideTab(viewModel: NoorViewModel) {
    val strings by viewModel.strings.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var expandedSectionIndex by remember { mutableStateOf(0) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = strings.namazGuideTitle,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = AmiriFontFamily,
                    color = LuxuryGold,
                    fontWeight = FontWeight.Bold
                )
            )
        }

        // Daily Rakaat Table
        item {
            val lang = settings.languageCode
            LuxuryIslamicCard {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = when (lang) {
                                "ur" -> "نماز"
                                "hi" -> "नमाज़"
                                else -> "Namaz"
                            },
                            color = LuxuryGold,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1.2f)
                        )
                        Text(
                            text = when (lang) {
                                "ur" -> "سنت"
                                "hi" -> "सुन्नत"
                                else -> "Sunnah"
                            },
                            color = LuxuryGold,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = when (lang) {
                                "ur" -> "فرض"
                                "hi" -> "फ़र्ज़"
                                else -> "Fard"
                            },
                            color = LuxuryGold,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = when (lang) {
                                "ur" -> "سنت/وتر"
                                "hi" -> "सुन्नत/वित्र"
                                else -> "Sunnah/Witr"
                            },
                            color = LuxuryGold,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1.2f),
                            textAlign = TextAlign.Center
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = LuxuryGoldMuted)
                    NoorStaticData.namazRakaatChart.forEach { row ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.prayerName(row.prayerKey),
                                color = PureWhite,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1.2f)
                            )
                            Text(
                                text = if (row.sunnahBefore > 0) "${row.sunnahBefore}" else "—",
                                color = SoftCream,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "${row.fard}",
                                color = LuxuryGoldSoft,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = buildString {
                                    append(if (row.sunnahAfter > 0) "${row.sunnahAfter}" else "—")
                                    if (row.witr > 0) append(" + ${row.witr}W")
                                },
                                color = SoftCream,
                                modifier = Modifier.weight(1.2f),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // Step-by-step Wudu & Salah sections
        items(NoorStaticData.namazGuideSections.size) { index ->
            val section = NoorStaticData.namazGuideSections[index]
            val isExpanded = expandedSectionIndex == index
            val isUrdu = settings.languageCode == "ur"
            LuxuryIslamicCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expandedSectionIndex = if (isExpanded) -1 else index }
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = section.title(settings.languageCode),
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = LuxuryGold,
                                fontWeight = FontWeight.Bold,
                                textAlign = if (isUrdu) TextAlign.Right else TextAlign.Start
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Toggle Section",
                            tint = LuxuryGold
                        )
                    }
                    AnimatedVisibility(visible = isExpanded) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            section.steps.forEachIndexed { idx, step ->
                                Row(verticalAlignment = Alignment.Top) {
                                    Text(
                                        text = "${idx + 1}.",
                                        color = LuxuryGold,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.width(24.dp),
                                        textAlign = TextAlign.Start
                                    )
                                    Text(
                                        text = step,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = SoftCream,
                                            textAlign = TextAlign.Start
                                        ),
                                        modifier = Modifier.weight(1f)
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
