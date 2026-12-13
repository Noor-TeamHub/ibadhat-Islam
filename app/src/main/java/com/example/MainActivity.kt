package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.LocalizedStrings
import com.example.ui.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val initialRoute = intent?.getStringExtra("navigate_route")
        setContent {
            val viewModel: NoorViewModel = viewModel()
            var showSplash by rememberSaveable { mutableStateOf(true) }

            LaunchedEffect(Unit) {
                delay(750)
                showSplash = false
            }

            LaunchedEffect(initialRoute) {
                if (!initialRoute.isNullOrBlank()) {
                    viewModel.activeRoute = initialRoute
                    intent?.removeExtra("navigate_route")
                }
            }

            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val strings by viewModel.strings.collectAsStateWithLifecycle()

            if (viewModel.activeRoute != "home") {
                BackHandler { viewModel.activeRoute = "home" }
            }

            val isUrdu = settings.languageCode == "ur"

            MyApplicationTheme(darkTheme = settings.isDarkMode, isUrdu = isUrdu) {
                // Keep overall UI LayoutDirection strictly LTR even in Urdu so nav bar, icons & cards never mirror
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        IslamicGeometricBackground {
                            Scaffold(
                                modifier = Modifier.fillMaxSize(),
                                containerColor = Color.Transparent,
                                contentWindowInsets = WindowInsets.safeDrawing,
                                bottomBar = {
                                    NoorBottomNavigation(
                                        activeRoute = viewModel.activeRoute,
                                        strings = strings,
                                        onRouteSelected = { targetRoute ->
                                            viewModel.activeRoute = targetRoute
                                        }
                                    )
                                }
                            ) { innerPadding ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding)
                                ) {
                                    Crossfade(
                                        targetState = viewModel.activeRoute,
                                        animationSpec = tween(durationMillis = 220),
                                        label = "NoorMainRouteCrossfade"
                                    ) { route ->
                                        when (route) {
                                            "home" -> HomeScreen(viewModel = viewModel)
                                            "quran" -> QuranScreen(viewModel = viewModel)
                                            "tasbeeh" -> TasbeehScreen(viewModel = viewModel)
                                            "namaz" -> NamazAndQiblaScreen(viewModel = viewModel)
                                            "calendar" -> IslamicCalendarScreen(viewModel = viewModel)
                                            "quiz" -> QuizScreen(viewModel = viewModel)
                                            "knowledge" -> KnowledgeScreen(viewModel = viewModel)
                                            "settings" -> SettingsScreen(viewModel = viewModel)
                                            else -> HomeScreen(viewModel = viewModel)
                                        }
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(
                            visible = showSplash,
                            exit = fadeOut(animationSpec = tween(300))
                        ) {
                            IbadatSplashScreen(strings = strings)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IbadatSplashScreen(strings: LocalizedStrings) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(EmeraldMainBg, MidnightEmeraldBg)
                )
            )
            .testTag("ibadat_splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        LuxuryIslamicCard(
            modifier = Modifier
                .padding(32.dp)
                .widthIn(max = 340.dp),
            cornerRadius = 30.dp,
            borderColor = LuxuryGold.copy(alpha = 0.55f),
            elevation = 16.dp
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 28.dp, vertical = 34.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(116.dp)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(LuxuryGold.copy(alpha = 0.25f), Color.Transparent)
                            ),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_noor_logo_1796960066694),
                        contentDescription = "IBADAT ISLAM Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(102.dp)
                            .clip(CircleShape)
                            .border(2.5.dp, LuxuryGold, CircleShape)
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = strings.appName,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = AmiriFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = LuxuryGold,
                        letterSpacing = 1.6.sp
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = strings.arabicBranding,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = AmiriFontFamily,
                        color = SoftCream,
                        fontWeight = FontWeight.SemiBold
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Your Daily Islamic Companion",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = LuxuryGoldSoft
                    ),
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(24.dp))
                LinearProgressIndicator(
                    modifier = Modifier
                        .width(128.dp)
                        .height(3.5.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = LuxuryGold,
                    trackColor = EmeraldLightSurface
                )
            }
        }
    }
}

@Composable
fun NoorBottomNavigation(
    activeRoute: String,
    strings: LocalizedStrings,
    onRouteSelected: (String) -> Unit
) {
    val navItems = listOf(
        NavigationItem("home", strings.navHome, Icons.Default.Home),
        NavigationItem("quran", strings.navQuran, Icons.Default.MenuBook),
        NavigationItem("namaz", strings.navNamaz, Icons.Default.AccessTime),
        NavigationItem("tasbeeh", strings.navTasbeeh, Icons.Default.Fingerprint),
        NavigationItem("calendar", strings.navCalendar, Icons.Default.CalendarMonth),
        NavigationItem("settings", strings.navSettings, Icons.Default.Settings)
    )

    // Floating Translucent Liquid Glass Navigation Capsule (strictly LTR: Home left .. Settings right)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 620.dp)
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(28.dp),
                    ambientColor = Color.Black.copy(alpha = 0.55f),
                    spotColor = LuxuryGold.copy(alpha = 0.25f)
                )
                .testTag("app_bottom_nav"),
            shape = RoundedCornerShape(28.dp),
            color = GlassFloatingNavBg,
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        GlassSpecularWhite.copy(alpha = 0.42f),
                        LuxuryGold.copy(alpha = 0.36f),
                        GlassRimBottom
                    )
                )
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                GlassSurfaceHighlight.copy(alpha = 0.55f),
                                GlassFloatingNavBg
                            )
                        )
                    )
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                navItems.forEach { item ->
                    val isSelected = activeRoute == item.route
                    val capsuleColor by animateColorAsState(
                        targetValue = if (isSelected) LuxuryGold.copy(alpha = 0.22f) else Color.Transparent,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "nav_capsule_${item.route}"
                    )
                    val tintColor by animateColorAsState(
                        targetValue = if (isSelected) LuxuryGold else CreamMuted,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "nav_tint_${item.route}"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(capsuleColor)
                            .then(
                                if (isSelected) {
                                    Modifier.border(
                                        0.8.dp,
                                        LuxuryGold.copy(alpha = 0.55f),
                                        RoundedCornerShape(22.dp)
                                    )
                                } else Modifier
                            )
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onRouteSelected(item.route) }
                            .padding(vertical = 5.dp, horizontal = 2.dp)
                            .testTag("nav_item_${item.route}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = tintColor,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.label,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = tintColor
                        )
                    }
                }
            }
        }
    }
}

data class NavigationItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)
