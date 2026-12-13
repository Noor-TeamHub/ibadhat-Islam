package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AllahName
import com.example.data.NoorStaticData
import com.example.ui.theme.*

// QuranScreen has been modularized into app/src/main/java/com/example/ui/QuranScreen.kt

// ---------------------------------------------------------------------
// 2. Digital Tasbeeh Counter Layout (Preserved & Upgraded)
// ---------------------------------------------------------------------

@Composable
fun TasbeehScreen(viewModel: NoorViewModel) {
    val logsList by viewModel.allTasbeehs.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val strings by viewModel.strings.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "${strings.qaTasbeeh} • ڈیجیٹل تسبیح",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = AmiriFontFamily,
                    color = LuxuryGold,
                    fontWeight = FontWeight.Bold
                )
            )
        }

        // Preset Zikrs
        item {
            val defaultZikrs = listOf("سبحان اللہ", "الحمد للہ", "اللہ اکبر", "استغفر اللہ", "لا إله إلا الله")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(defaultZikrs) { name ->
                    val isSelected = viewModel.activeZikrName == name
                    Surface(
                        onClick = { viewModel.selectZikr(name) },
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSelected) LuxuryGold else EmeraldSecondaryBg,
                        border = BorderStroke(1.dp, if (isSelected) LuxuryGold else LuxuryGoldMuted)
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = AmiriFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) EmeraldMainBg else PureWhite
                            ),
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        // Custom Zikr Input
        item {
            val lang = settings.languageCode
            LuxuryIslamicCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = viewModel.customZikrInput,
                        onValueChange = { viewModel.customZikrInput = it },
                        placeholder = {
                            Text(
                                text = when (lang) {
                                    "ur" -> "اپنا ذکر لکھیں..."
                                    "hi" -> "अपना ज़िक्र लिखें..."
                                    else -> "Custom Zikr..."
                                },
                                color = CreamMuted
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("custom_zikr_input"),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = PureWhite,
                            unfocusedTextColor = PureWhite,
                            focusedBorderColor = LuxuryGold,
                            unfocusedBorderColor = LuxuryGoldMuted
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { viewModel.addCustomZikr() },
                        colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = EmeraldMainBg)
                    ) {
                        Text(
                            text = when (lang) {
                                "ur" -> "شامل"
                                "hi" -> "जोड़ें"
                                else -> "Add"
                            },
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Central Tactile Dial
        item {
            if (viewModel.showTasbeehCelebration) {
                AlertDialog(
                    onDismissRequest = { viewModel.dismissTasbeehCelebration() },
                    containerColor = EmeraldSecondaryBg,
                    confirmButton = {
                        TextButton(onClick = { viewModel.dismissTasbeehCelebration() }) {
                            Text("الحمد لله", color = LuxuryGold, fontWeight = FontWeight.Bold)
                        }
                    },
                    title = {
                        Text(
                            text = when (settings.languageCode) {
                                "hi" -> "माशाअल्लाह! लक्ष्य पूरा हुआ"
                                "en" -> "MashaAllah! Target Completed"
                                else -> "ماشاء اللہ! ہدف مکمل ہوا"
                            },
                            color = LuxuryGold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    text = {
                        Text(
                            text = "${viewModel.activeZikrName} (${viewModel.tasbeehTarget})",
                            color = PureWhite,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                )
            }

            LuxuryIslamicCard(borderColor = LuxuryGold.copy(alpha = 0.45f)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Vibration, null, tint = LuxuryGold, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Switch(
                                checked = settings.tasbeehVibrationEnabled,
                                onCheckedChange = { viewModel.setTasbeehVibration(it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = EmeraldMainBg, checkedTrackColor = LuxuryGold)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.VolumeUp, null, tint = LuxuryGold, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Switch(
                                checked = settings.tasbeehSoundEnabled,
                                onCheckedChange = { viewModel.setTasbeehSound(it) },
                                colors = SwitchDefaults.colors(checkedThumbColor = EmeraldMainBg, checkedTrackColor = LuxuryGold)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = viewModel.activeZikrName,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = AmiriFontFamily,
                            color = LuxuryGold,
                            fontWeight = FontWeight.Bold
                        ),
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(18.dp))

                    val view = LocalView.current
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val dialScale by animateFloatAsState(
                        targetValue = if (isPressed) 0.92f else 1f,
                        animationSpec = spring(dampingRatio = 0.5f, stiffness = 400f),
                        label = "dial_spring"
                    )
                    val progress = (viewModel.currentTasbeehCount.toFloat() / viewModel.tasbeehTarget.toFloat()).coerceIn(0f, 1f)
                    val animatedProgress by animateFloatAsState(
                        targetValue = progress,
                        animationSpec = spring(stiffness = 300f),
                        label = "ring_progress"
                    )

                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(210.dp)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawCircle(
                                color = EmeraldMainBg,
                                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = LuxuryGold,
                                startAngle = -90f,
                                sweepAngle = 360f * animatedProgress,
                                useCenter = false,
                                style = Stroke(width = 10.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(172.dp)
                                .graphicsLayer {
                                    scaleX = dialScale
                                    scaleY = dialScale
                                }
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(EmeraldLightSurface, EmeraldMainBg)
                                    )
                                )
                                .border(3.dp, LuxuryGold.copy(alpha = 0.65f), CircleShape)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = {
                                        if (settings.tasbeehSoundEnabled) {
                                            view.playSoundEffect(android.view.SoundEffectConstants.CLICK)
                                        }
                                        viewModel.incrementTasbeeh()
                                    }
                                )
                                .testTag("tasbeeh_tap_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = viewModel.currentTasbeehCount.toString(),
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontFamily = PlusJakartaFontFamily,
                                        fontSize = 52.sp,
                                        color = PureWhite,
                                        fontWeight = FontWeight.Black
                                    ),
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "/${viewModel.tasbeehTarget}",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = PlusJakartaFontFamily
                                    ),
                                    color = LuxuryGold,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(33, 99, 100).forEach { preset ->
                            FilterChip(
                                selected = viewModel.tasbeehTarget == preset,
                                onClick = {
                                    viewModel.tasbeehTarget = preset
                                    viewModel.currentTasbeehCount = 0
                                },
                                label = {
                                    Text(
                                        preset.toString(),
                                        color = if (viewModel.tasbeehTarget == preset) EmeraldMainBg else PureWhite,
                                        fontFamily = PlusJakartaFontFamily,
                                        textAlign = TextAlign.Center
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = LuxuryGold,
                                    containerColor = EmeraldMainBg
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    val lang = settings.languageCode
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onClick = { viewModel.resetTasbeeh() },
                            border = BorderStroke(1.dp, LuxuryGoldMuted),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = SoftCream)
                        ) {
                            Icon(Icons.Default.Refresh, "Reset", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when (lang) {
                                    "ur" -> "ری سیٹ"
                                    "hi" -> "रीसेट"
                                    else -> "Reset"
                                },
                                textAlign = TextAlign.Center
                            )
                        }
                        Button(
                            onClick = { viewModel.saveTasbeehLog() },
                            colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = EmeraldMainBg),
                            modifier = Modifier.testTag("save_tasbeeh_btn")
                        ) {
                            Icon(Icons.Default.Save, "Save", modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when (lang) {
                                    "ur" -> "محفوظ"
                                    "hi" -> "सहेजें"
                                    else -> "Save"
                                },
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // Saved Logs History
        item {
            Text(
                text = when (settings.languageCode) {
                    "ur" -> "محفوظ شدہ ذکر"
                    "hi" -> "ज़िक्र इतिहास"
                    else -> "Zikr History"
                },
                style = MaterialTheme.typography.titleLarge.copy(color = LuxuryGold, fontWeight = FontWeight.Bold)
            )
        }

        if (logsList.isEmpty()) {
            item {
                Text(
                    text = when (settings.languageCode) {
                        "ur" -> "ابھی کوئی تسبیح محفوظ نہیں کی گئی۔"
                        "hi" -> "अभी तक कोई तस्बीह सहेजी नहीं गई है।"
                        else -> "No saved Tasbeeh logs yet."
                    },
                    color = CreamMuted,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            items(logsList, key = { it.id }) { log ->
                LuxuryIslamicCard(cornerRadius = 14.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                log.zikrName,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontFamily = AmiriFontFamily,
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = when (settings.languageCode) {
                                    "ur" -> "کل تعداد: ${log.totalDone}"
                                    "hi" -> "कुल: ${log.totalDone}"
                                    else -> "Total: ${log.totalDone}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = LuxuryGoldSoft
                            )
                        }
                        IconButton(onClick = { viewModel.deleteTasbeehLog(log.id) }) {
                            Icon(Icons.Default.Delete, "Delete", tint = Color(0xFFE57373))
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
// 3. Quiz Mode Layout (Preserved & Upgraded)
// ---------------------------------------------------------------------

@Composable
fun QuizScreen(viewModel: NoorViewModel) {
    val quizHistList by viewModel.quizHistory.collectAsStateWithLifecycle()
    val strings by viewModel.strings.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val lang = settings.languageCode

    if (viewModel.isQuizActive) {
        BackHandler { viewModel.isQuizActive = false }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "${strings.navQuiz} • اسلامی کوئز",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = AmiriFontFamily,
                    color = LuxuryGold,
                    fontWeight = FontWeight.Bold
                )
            )
        }

        if (!viewModel.isQuizActive) {
            item {
                val categoriesList = listOf(
                    "قرآن پاک" to Icons.Default.MenuBook,
                    "انبیاء کرام" to Icons.Default.AccountCircle,
                    "اسلامی تاریخ" to Icons.Default.Timeline
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    categoriesList.forEach { (cat, icon) ->
                        val selected = viewModel.quizCategory == cat
                        LuxuryIslamicCard(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { viewModel.quizCategory = cat },
                            containerColor = if (selected) GlassSurfaceHighlight else GlassSurfaceTranslucent,
                            borderColor = if (selected) LuxuryGold else LuxuryGoldMuted,
                            cornerRadius = 16.dp
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(icon, cat, tint = LuxuryGold, modifier = Modifier.size(26.dp))
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    cat,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = PureWhite,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Easy", "Medium", "Hard").forEach { lvl ->
                        val selected = viewModel.quizLevel == lvl
                        Button(
                            onClick = { viewModel.quizLevel = lvl },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selected) LuxuryGold else EmeraldSecondaryBg,
                                contentColor = if (selected) EmeraldMainBg else PureWhite
                            )
                        ) {
                            Text(lvl, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = { viewModel.startQuiz(viewModel.quizCategory, viewModel.quizLevel) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("start_quiz_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = EmeraldMainBg)
                ) {
                    Text(
                        text = when (lang) {
                            "ur" -> "کوئز شروع کریں"
                            "hi" -> "क्विज़ शुरू करें"
                            else -> "Start Quiz"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center
                    )
                }
            }

            items(quizHistList.take(5), key = { it.id }) { record ->
                LuxuryIslamicCard(cornerRadius = 14.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(record.category, color = PureWhite, fontWeight = FontWeight.Bold)
                            Text(record.level, color = CreamMuted, style = MaterialTheme.typography.labelSmall)
                        }
                        Text("${record.score}/${record.totalQuestions}", color = LuxuryGold, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        } else {
            val question = viewModel.activeQuizQuestions.getOrNull(viewModel.currentQuestionIndex)
            if (question != null) {
                item {
                    LuxuryIslamicCard {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Q ${viewModel.currentQuestionIndex + 1}/${viewModel.activeQuizQuestions.size}", color = LuxuryGold, fontWeight = FontWeight.Bold)
                                Text("Score: ${viewModel.quizScore}", color = LuxuryGoldSoft, fontWeight = FontWeight.Bold)
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = question.question,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFamily = NotoNastaliqUrduFontFamily,
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Right,
                                    textDirection = TextDirection.Rtl,
                                    lineHeight = 32.sp
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                items(question.options.size) { optIdx ->
                    val optionLabel = question.options[optIdx]
                    val hasAnswered = viewModel.isAnswered
                    val userSelected = viewModel.selectedOptionIndex == optIdx
                    val isCorrect = viewModel.activeCorrectOptionIndex == optIdx
                    val borderCol = when {
                        hasAnswered && isCorrect -> LuxuryGold
                        hasAnswered && userSelected && !isCorrect -> Color(0xFFE57373)
                        else -> LuxuryGoldMuted
                    }
                    LuxuryIslamicCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.submitAnswer(optIdx) }
                            .testTag("quiz_option_$optIdx"),
                        borderColor = borderCol,
                        cornerRadius = 14.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = optionLabel,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = NotoNastaliqUrduFontFamily,
                                    color = PureWhite,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Right,
                                    textDirection = TextDirection.Rtl
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            if (hasAnswered && isCorrect) {
                                Icon(Icons.Default.CheckCircle, "Correct", tint = LuxuryGold)
                            } else if (hasAnswered && userSelected) {
                                Icon(Icons.Default.Cancel, "Wrong", tint = Color(0xFFE57373))
                            } else {
                                Spacer(modifier = Modifier.size(20.dp))
                            }
                        }
                    }
                }

                if (viewModel.isAnswered) {
                    item {
                        Button(
                            onClick = { viewModel.nextQuizStep() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("quiz_next_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = EmeraldMainBg)
                        ) {
                            Text(
                                text = if (viewModel.currentQuestionIndex == viewModel.activeQuizQuestions.lastIndex) {
                                    when (lang) {
                                        "ur" -> "کوئز مکمل کریں"
                                        "hi" -> "क्विज़ समाप्त करें"
                                        else -> "Finish Quiz"
                                    }
                                } else {
                                    when (lang) {
                                        "ur" -> "اگلا سوال"
                                        "hi" -> "अगला प्रश्न"
                                        else -> "Next Question"
                                    }
                                },
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------
// 4. Islamic Knowledge Hub (99 Names, Prophets, Duas, Guides)
// ---------------------------------------------------------------------

@Composable
fun KnowledgeScreen(viewModel: NoorViewModel) {
    val activeTab = viewModel.knowledgeSubTab
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val lang = settings.languageCode

    val selectedIndex = when (activeTab) {
        "names" -> 0
        "prophets" -> 1
        "duas" -> 2
        else -> 3
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LiquidGlassTabBar(
            tabs = listOf(
                Triple(
                    when (lang) {
                        "ur" -> "99 اسماء"
                        "hi" -> "99 नाम"
                        else -> "99 Names"
                    },
                    "tab_knowledge_names"
                ) { viewModel.knowledgeSubTab = "names" },
                Triple(
                    when (lang) {
                        "ur" -> "انبیاء"
                        "hi" -> "पैग़म्बर"
                        else -> "Prophets"
                    },
                    "tab_knowledge_prophets"
                ) { viewModel.knowledgeSubTab = "prophets" },
                Triple(
                    when (lang) {
                        "ur" -> "دعائیں"
                        "hi" -> "दुआएं"
                        else -> "Duas"
                    },
                    "tab_knowledge_duas"
                ) { viewModel.knowledgeSubTab = "duas" },
                Triple(
                    when (lang) {
                        "ur" -> "رہنمائی"
                        "hi" -> "गाइड"
                        else -> "Guides"
                    },
                    "tab_knowledge_guides"
                ) { viewModel.knowledgeSubTab = "guides" }
            ),
            selectedIndex = selectedIndex
        )

        when (activeTab) {
            "names" -> AllahNamesGrid(langCode = lang)
            "prophets" -> ProphetsListView(viewModel)
            "duas" -> DuasListView(viewModel)
            else -> GuidesListView()
        }
    }
}

@Composable
private fun AllahNamesGrid(langCode: String) {
    var detailDialogName by remember { mutableStateOf<AllahName?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(NoorStaticData.allahNames, key = { it.id }) { name ->
                LuxuryIslamicCard(
                    modifier = Modifier
                        .aspectRatio(1f)
                        .clickable { detailDialogName = name },
                    cornerRadius = 16.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "${name.id}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = PlusJakartaFontFamily),
                            color = LuxuryGold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = name.nameArabic,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = AmiriFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = PureWhite
                            ),
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                        Text(
                            text = name.nameUrdu,
                            style = MaterialTheme.typography.labelSmall,
                            color = SoftCream,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        detailDialogName?.let { name ->
            Dialog(onDismissRequest = { detailDialogName = null }) {
                LuxuryIslamicCard(cornerRadius = 22.dp, borderColor = LuxuryGold) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = name.nameArabic,
                            style = MaterialTheme.typography.displayLarge.copy(fontFamily = AmiriFontFamily, fontSize = 44.sp),
                            color = LuxuryGold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            name.nameUrdu,
                            style = MaterialTheme.typography.titleLarge,
                            color = PureWhite,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            name.meaningUrdu,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontFamily = NotoNastaliqUrduFontFamily,
                                textDirection = TextDirection.Rtl
                            ),
                            color = SoftCream,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { detailDialogName = null },
                            colors = ButtonDefaults.buttonColors(containerColor = LuxuryGold, contentColor = EmeraldMainBg),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = when (langCode) {
                                    "ur" -> "بند کریں"
                                    "hi" -> "बंद करें"
                                    else -> "Close"
                                },
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProphetsListView(viewModel: NoorViewModel) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(NoorStaticData.prophetsList, key = { it.name }) { story ->
            val expanded = viewModel.selectedProphetName == story.name
            LuxuryIslamicCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.selectedProphetName = story.name }
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            story.name,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = NotoNastaliqUrduFontFamily,
                                color = LuxuryGold,
                                fontWeight = FontWeight.Bold,
                                textDirection = TextDirection.Rtl,
                                textAlign = TextAlign.Right
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore, null, tint = LuxuryGold)
                    }
                    if (expanded) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            story.summary,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = NotoNastaliqUrduFontFamily,
                                color = PureWhite,
                                textDirection = TextDirection.Rtl,
                                textAlign = TextAlign.Right,
                                lineHeight = 28.sp
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            story.keyLesson,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = NotoNastaliqUrduFontFamily,
                                color = LuxuryGoldSoft,
                                textDirection = TextDirection.Rtl,
                                textAlign = TextAlign.Right,
                                lineHeight = 24.sp
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DuasListView(viewModel: NoorViewModel) {
    val categories = listOf("روزمرہ", "قرآنی دعا", "علم و حکمت", "مغفرت", "مسجد")
    Column(modifier = Modifier.fillMaxSize()) {
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(categories) { category ->
                val isSelected = viewModel.selectedDuaCategory == category
                Surface(
                    onClick = { viewModel.selectedDuaCategory = category },
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSelected) LuxuryGold else GlassFloatingNavBg,
                    border = BorderStroke(1.dp, if (isSelected) LuxuryGold else LuxuryGoldMuted)
                ) {
                    Text(
                        text = category,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = NotoNastaliqUrduFontFamily,
                            textDirection = TextDirection.Rtl
                        ),
                        color = if (isSelected) EmeraldMainBg else PureWhite,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }

        val filtered = remember(viewModel.selectedDuaCategory) {
            NoorStaticData.duasList.filter { it.category == viewModel.selectedDuaCategory }
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filtered) { dua ->
                LuxuryIslamicCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = dua.title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = NotoNastaliqUrduFontFamily,
                                color = LuxuryGold,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Right,
                                textDirection = TextDirection.Rtl
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = dua.arabic,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = AmiriFontFamily,
                                fontSize = 22.sp,
                                color = PureWhite,
                                textAlign = TextAlign.Right,
                                textDirection = TextDirection.Rtl
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = dua.translation,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = NotoNastaliqUrduFontFamily,
                                color = SoftCream,
                                textAlign = TextAlign.Right,
                                textDirection = TextDirection.Rtl,
                                lineHeight = 28.sp
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GuidesListView() {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            LuxuryIslamicCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "عمرہ اور حج کا آسان طریقہ",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = NotoNastaliqUrduFontFamily,
                            color = LuxuryGold,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Right,
                            textDirection = TextDirection.Rtl
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    listOf(
                        "1. میقات سے احرام باندھنا اور تلبیہ کہنا۔",
                        "2. مسجد الحرام میں داخل ہونا اور کعبہ شریف کا طواف کرنا۔",
                        "3. مقامِ ابراہیم پر دو رکعت نماز طواف ادا کرنا۔",
                        "4. صفا اور مروہ پہاڑیوں کے درمیان سعی کرنا۔",
                        "5. حلق یا قصر کروانا۔"
                    ).forEach { step ->
                        Text(
                            step,
                            color = SoftCream,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = NotoNastaliqUrduFontFamily,
                                textAlign = TextAlign.Right,
                                textDirection = TextDirection.Rtl,
                                lineHeight = 26.sp
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                        )
                    }
                }
            }
        }
        item {
            LuxuryIslamicCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "رمضان المبارک کے بنیادی ارکان",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = NotoNastaliqUrduFontFamily,
                            color = LuxuryGold,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Right,
                            textDirection = TextDirection.Rtl
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    listOf(
                        "1. سحری کرنا اور روزے کی نیت کرنا۔",
                        "2. تمام لایعنی کاموں اور غیبت سے پرہیز کرنا۔",
                        "3. وقتِ افطار پر دعا پڑھ کر روزہ افطار کرنا۔",
                        "4. نمازِ تراویح اور شبِ قدر میں قیام کرنا۔",
                        "5. عید الفطر سے قبل صدقہ فطر ادا کرنا۔"
                    ).forEach { step ->
                        Text(
                            step,
                            color = SoftCream,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = NotoNastaliqUrduFontFamily,
                                textAlign = TextAlign.Right,
                                textDirection = TextDirection.Rtl,
                                lineHeight = 26.sp
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                        )
                    }
                }
            }
        }
    }
}
