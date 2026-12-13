package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.NoorStaticData
import com.example.data.QuranAudioCatalog
import com.example.data.QuranReciter
import com.example.data.SurahHeader
import com.example.service.QuranAudioErrorType
import com.example.service.QuranAudioPlayer
import com.example.service.QuranPlaybackState
import com.example.ui.theme.*

@Composable
fun QuranScreen(viewModel: NoorViewModel) {
    val activeSurah = viewModel.selectedSurahHeader
    val strings by viewModel.strings.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val playbackState by viewModel.quranPlaybackState.collectAsStateWithLifecycle()
    val activeVerses by viewModel.activeSurahVerses.collectAsStateWithLifecycle()
    val isLoadingSurah by viewModel.isLoadingSurah.collectAsStateWithLifecycle()
    var showReciterDialog by remember { mutableStateOf(false) }

    if (activeSurah != null) {
        BackHandler { viewModel.selectSurah(null) }
    }

    if (showReciterDialog) {
        QuranReciterPickerDialog(
            selectedReciter = playbackState.reciter,
            langCode = settings.languageCode,
            onSelectReciter = { reciter ->
                viewModel.selectQuranReciter(reciter)
                showReciterDialog = false
            },
            onDismiss = { showReciterDialog = false }
        )
    }

    AnimatedContent(
        targetState = activeSurah,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "QuranPanelAnimation"
    ) { targetSurah ->
        if (targetSurah == null) {
            SurahIndexView(
                viewModel = viewModel,
                langCode = settings.languageCode,
                quranTitle = strings.qaQuran,
                selectedReciter = playbackState.reciter,
                onOpenReciterPicker = { showReciterDialog = true }
            )
        } else {
            SurahReaderView(
                viewModel = viewModel,
                targetSurah = targetSurah,
                verses = activeVerses,
                isLoading = isLoadingSurah,
                langCode = settings.languageCode,
                playbackState = playbackState,
                onOpenReciterPicker = { showReciterDialog = true }
            )
        }
    }
}

@Composable
private fun SurahIndexView(
    viewModel: NoorViewModel,
    langCode: String,
    quranTitle: String,
    selectedReciter: QuranReciter,
    onOpenReciterPicker: () -> Unit
) {
    val query = viewModel.quranQuery.trim()
    val filteredSurahs = remember(query) {
        if (query.isEmpty()) {
            NoorStaticData.surahsList
        } else {
            NoorStaticData.surahsList.filter { surah ->
                surah.number.toString() == query ||
                    surah.nameUrdu.contains(query, ignoreCase = true) ||
                    surah.nameEnglish.contains(query, ignoreCase = true) ||
                    surah.nameArabic.contains(query)
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LuxuryIslamicCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            cornerRadius = 20.dp
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$quranTitle • القرآن الكريم",
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = AmiriFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = LuxuryGold
                            )
                        )
                        Text(
                            text = when (langCode) {
                                "ur" -> "مکمل 114 سورتیں • 6,236 آیاتِ مبارکہ"
                                "hi" -> "संपूर्ण 114 सूरतें • 6,236 आयतें"
                                else -> "Complete 114 Surahs • 6,236 Ayahs"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = LuxuryGoldSoft
                            )
                        )
                    }

                    Surface(
                        onClick = onOpenReciterPicker,
                        shape = RoundedCornerShape(50.dp),
                        color = EmeraldMainBg.copy(alpha = 0.75f),
                        border = BorderStroke(1.dp, LuxuryGoldMuted),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("index_reciter_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.RecordVoiceOver,
                                contentDescription = "Select Reciter",
                                tint = LuxuryGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = selectedReciter.nameEnglish.substringBefore(" "),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = viewModel.quranQuery,
                    onValueChange = { viewModel.quranQuery = it },
                    placeholder = {
                        Text(
                            text = when (langCode) {
                                "ur" -> "سورۃ تلاش کریں (نام یا نمبر 1-114)..."
                                "hi" -> "सूरह खोजें (नाम या नंबर 1-114)..."
                                else -> "Search Surah (Name or 1-114)..."
                            },
                            color = CreamMuted
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quran_search_bar"),
                    leadingIcon = { Icon(Icons.Default.Search, "Search", tint = LuxuryGold) },
                    trailingIcon = if (viewModel.quranQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { viewModel.quranQuery = "" }) {
                                Icon(Icons.Default.Clear, "Clear search", tint = CreamMuted)
                            }
                        }
                    } else null,
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = PureWhite,
                        unfocusedTextColor = PureWhite,
                        focusedContainerColor = EmeraldMainBg.copy(alpha = 0.65f),
                        unfocusedContainerColor = EmeraldMainBg.copy(alpha = 0.45f),
                        focusedBorderColor = LuxuryGold,
                        unfocusedBorderColor = LuxuryGoldMuted
                    )
                )
            }
        }

        if (filteredSurahs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = when (langCode) {
                        "ur" -> "کوئی سورۃ نہیں ملی"
                        "hi" -> "कोई सूरह नहीं मिली"
                        else -> "No Surah found"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = SoftCream,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredSurahs, key = { it.number }) { surah ->
                    LuxuryIslamicCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.selectSurah(surah) }
                            .testTag("surah_card_${surah.number}"),
                        cornerRadius = 16.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(LuxuryGold.copy(alpha = 0.16f), CircleShape)
                                        .border(1.dp, LuxuryGold.copy(alpha = 0.5f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = surah.number.toString(),
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = PlusJakartaFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            color = LuxuryGold
                                        ),
                                        textAlign = TextAlign.Center
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = surah.nameEnglish,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = PureWhite
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${surah.revelationType} • ${surah.verseCount} آیات",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CreamMuted
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = surah.nameArabic,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontFamily = AmiriFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 20.sp,
                                            textDirection = TextDirection.Rtl,
                                            color = LuxuryGoldSoft
                                        )
                                    )
                                    Text(
                                        text = surah.nameUrdu,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = NotoNastaliqUrduFontFamily,
                                            textDirection = TextDirection.Rtl
                                        ),
                                        color = SoftCream
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                IconButton(
                                    onClick = { viewModel.playSurahFromIndex(surah) },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("surah_quick_play_${surah.number}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayCircleFilled,
                                        contentDescription = "Play ${surah.nameEnglish}",
                                        tint = LuxuryGold,
                                        modifier = Modifier.size(30.dp)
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

@Composable
private fun SurahReaderView(
    viewModel: NoorViewModel,
    targetSurah: SurahHeader,
    verses: List<com.example.data.Verse>,
    isLoading: Boolean,
    langCode: String,
    playbackState: QuranPlaybackState,
    onOpenReciterPicker: () -> Unit
) {
    val bookmarkList by viewModel.allBookmarks.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val showBismillahHeader = targetSurah.number !in setOf(1, 9)

    // Scroll when bookmark deep-link requests a specific Ayah
    val pendingScrollAyah = viewModel.pendingScrollAyah
    LaunchedEffect(pendingScrollAyah, verses.size, targetSurah.number) {
        if (pendingScrollAyah != null && verses.isNotEmpty()) {
            val offset = if (showBismillahHeader) 1 else 0
            val idx = (pendingScrollAyah - 1 + offset).coerceIn(0, verses.lastIndex + offset)
            listState.animateScrollToItem(idx)
            viewModel.consumePendingScrollAyah()
        }
    }

    // Auto-scroll smoothly to keep the currently reciting Ayah visible
    LaunchedEffect(playbackState.activeSurahNumber, playbackState.activeAyahNumber, playbackState.isPlaying, verses.size) {
        if (playbackState.activeSurahNumber == targetSurah.number &&
            (playbackState.isPlaying || playbackState.isBuffering) &&
            verses.isNotEmpty()
        ) {
            val offset = if (showBismillahHeader) 1 else 0
            val targetIndex = (playbackState.activeAyahNumber - 1 + offset).coerceIn(0, verses.lastIndex + offset)
            listState.animateScrollToItem(targetIndex)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Liquid Glass Surah Reader Header Bar with Prev / Next Surah Navigation
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            shape = RoundedCornerShape(18.dp),
            color = GlassFloatingNavBg,
            border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { viewModel.selectSurah(null) },
                        modifier = Modifier.testTag("quran_back_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back to Surahs", tint = LuxuryGold)
                    }
                    IconButton(
                        onClick = { viewModel.previousSurah() },
                        enabled = targetSurah.number > 1,
                        modifier = Modifier.testTag("quran_top_prev_surah")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = "Previous Surah",
                            tint = if (targetSurah.number > 1) LuxuryGold else CreamMuted.copy(alpha = 0.35f)
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "${targetSurah.nameArabic} • ${targetSurah.nameUrdu}",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = AmiriFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite
                        ),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${targetSurah.nameEnglish} • ${targetSurah.verseCount} Ayahs",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = PlusJakartaFontFamily
                        ),
                        color = LuxuryGoldSoft,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { viewModel.nextSurah() },
                        enabled = targetSurah.number < 114,
                        modifier = Modifier.testTag("quran_top_next_surah")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Next Surah",
                            tint = if (targetSurah.number < 114) LuxuryGold else CreamMuted.copy(alpha = 0.35f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(32.dp)
                            .background(LuxuryGold, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = targetSurah.number.toString(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = EmeraldMainBg,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Complete Ayah List
        if (isLoading && verses.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = LuxuryGold)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = when (langCode) {
                            "ur" -> "${targetSurah.nameUrdu} لوڈ ہو رہی ہے..."
                            "hi" -> "${targetSurah.nameEnglish} लोड हो रही है..."
                            else -> "Loading ${targetSurah.nameEnglish}..."
                        },
                        color = SoftCream,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (showBismillahHeader) {
                    item(key = "bismillah_${targetSurah.number}") {
                        LuxuryIslamicCard(
                            cornerRadius = 16.dp,
                            containerColor = EmeraldSecondaryBg.copy(alpha = 0.85f),
                            borderColor = LuxuryGold.copy(alpha = 0.35f)
                        ) {
                            Text(
                                text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontFamily = AmiriFontFamily,
                                    color = LuxuryGold,
                                    fontSize = 24.sp
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp, horizontal = 16.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                items(verses, key = { "${targetSurah.number}:${it.number}" }) { verse ->
                    val isBookmarked = bookmarkList.any {
                        it.surahNumber == targetSurah.number && it.verseNumber == verse.number
                    }
                    val isCurrentAyah = playbackState.activeSurahNumber == targetSurah.number &&
                        playbackState.activeAyahNumber == verse.number &&
                        (playbackState.isPlaying || playbackState.isBuffering || playbackState.currentPositionMs > 0L)
                    val isPlayingThisAyah = isCurrentAyah && playbackState.isPlaying

                    LuxuryIslamicCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ayah_card_${verse.number}"),
                        cornerRadius = 16.dp,
                        containerColor = if (isCurrentAyah) EmeraldLightSurface else EmeraldCardSurface,
                        borderColor = if (isCurrentAyah) LuxuryGold else LuxuryGold.copy(alpha = 0.22f)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isCurrentAyah) LuxuryGold else LuxuryGold.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "${targetSurah.number}:${verse.number}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = PlusJakartaFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = if (isCurrentAyah) EmeraldMainBg else LuxuryGold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }

                                    if (isCurrentAyah) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = LuxuryGold.copy(alpha = 0.18f),
                                            border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.5f))
                                        ) {
                                            Text(
                                                text = when {
                                                    playbackState.isBuffering -> when (langCode) {
                                                        "ur" -> "لوڈ ہو رہا ہے..."
                                                        "hi" -> "लोड हो रहा है..."
                                                        else -> "Buffering..."
                                                    }
                                                    isPlayingThisAyah -> when (langCode) {
                                                        "ur" -> "تلاوت جاری"
                                                        "hi" -> "तिलावत जारी"
                                                        else -> "Playing"
                                                    }
                                                    else -> when (langCode) {
                                                        "ur" -> "رکا ہوا"
                                                        "hi" -> "रुका हुआ"
                                                        else -> "Paused"
                                                    }
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = LuxuryGoldSoft,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isPlayingThisAyah) {
                                        IconButton(
                                            onClick = { viewModel.toggleQuranAudio() },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("pause_ayah_${verse.number}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PauseCircleFilled,
                                                contentDescription = "Pause Ayah ${verse.number}",
                                                tint = LuxuryGold,
                                                modifier = Modifier.size(26.dp)
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = { viewModel.playQuranAyah(verse.number) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("play_ayah_${verse.number}")
                                    ) {
                                        Icon(
                                            imageVector = if (isPlayingThisAyah) Icons.Filled.Replay else Icons.Filled.PlayArrow,
                                            contentDescription = if (isPlayingThisAyah) "Replay Ayah ${verse.number}" else "Play Ayah ${verse.number}",
                                            tint = LuxuryGold,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            viewModel.toggleBookmark(
                                                surahNumber = targetSurah.number,
                                                verseNumber = verse.number,
                                                arabic = verse.textArabic,
                                                urdu = verse.textUrdu,
                                                nameUrdu = targetSurah.nameUrdu
                                            )
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("bookmark_ayah_${verse.number}")
                                    ) {
                                        Icon(
                                            imageVector = if (isBookmarked) Icons.Filled.Star else Icons.Outlined.Star,
                                            contentDescription = "Bookmark",
                                            tint = if (isBookmarked) LuxuryGold else CreamMuted
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = verse.textArabic,
                                style = MaterialTheme.typography.displayMedium.copy(
                                    fontFamily = AmiriFontFamily,
                                    fontSize = 25.sp,
                                    color = PureWhite,
                                    textAlign = TextAlign.Right,
                                    textDirection = TextDirection.Rtl,
                                    lineHeight = 46.sp
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Text(
                                text = verse.textUrdu,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = NotoNastaliqUrduFontFamily,
                                    color = SoftCream,
                                    textAlign = TextAlign.Right,
                                    textDirection = TextDirection.Rtl,
                                    lineHeight = 30.sp
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        // Authentic Synchronized Quran Audio Player Controller
        QuranAudioControllerCard(
            targetSurah = targetSurah,
            playbackState = playbackState,
            langCode = langCode,
            onOpenReciterPicker = onOpenReciterPicker,
            onTogglePlayPause = { viewModel.toggleQuranAudio() },
            onStop = { viewModel.stopQuranAudio() },
            onReplayAyah = { viewModel.replayCurrentAyah() },
            onPreviousAyah = { viewModel.previousQuranAyah() },
            onNextAyah = { viewModel.nextQuranAyah() },
            onPreviousSurah = { viewModel.previousSurah() },
            onNextSurah = { viewModel.nextSurah() },
            onSeekTo = { posMs -> viewModel.seekQuranAudio(posMs) },
            onCycleSpeed = {
                val nextSpeed = when (playbackState.playbackSpeed) {
                    0.75f -> 1.0f
                    1.0f -> 1.25f
                    1.25f -> 1.5f
                    else -> 0.75f
                }
                viewModel.setQuranPlaybackSpeed(nextSpeed)
            },
            onToggleContinuous = { viewModel.toggleContinuousSurahPlay() },
            onRetry = { viewModel.retryQuranAudio() }
        )
    }
}

@Composable
private fun QuranAudioControllerCard(
    targetSurah: SurahHeader,
    playbackState: QuranPlaybackState,
    langCode: String,
    onOpenReciterPicker: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onStop: () -> Unit,
    onReplayAyah: () -> Unit,
    onPreviousAyah: () -> Unit,
    onNextAyah: () -> Unit,
    onPreviousSurah: () -> Unit,
    onNextSurah: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onCycleSpeed: () -> Unit,
    onToggleContinuous: () -> Unit,
    onRetry: () -> Unit
) {
    var isDraggingSlider by remember { mutableStateOf(false) }
    var sliderDragFraction by remember { mutableFloatStateOf(0f) }

    val displayedProgress = if (isDraggingSlider) sliderDragFraction else playbackState.progressFraction
    val activeAyah = if (playbackState.activeSurahNumber == targetSurah.number) {
        playbackState.activeAyahNumber.coerceIn(1, targetSurah.verseCount.coerceAtLeast(1))
    } else 1

    LuxuryIslamicCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .testTag("quran_audio_player_card"),
        containerColor = GlassFloatingNavBg,
        borderColor = LuxuryGold.copy(alpha = 0.55f),
        cornerRadius = 22.dp,
        elevation = 12.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Visible Error Banner with Explicit Retry
            AnimatedVisibility(visible = playbackState.errorType != QuranAudioErrorType.NONE) {
                Surface(
                    color = Color(0xFF5A1A1A),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFE57373)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .testTag("quran_audio_error_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ErrorOutline,
                                contentDescription = "Audio Error",
                                tint = Color(0xFFFFCDD2),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = when (playbackState.errorType) {
                                    QuranAudioErrorType.NO_INTERNET -> when (langCode) {
                                        "ur" -> "انٹرنیٹ کنکشن دستیاب نہیں ہے۔ تلاوت سننے کے لیے انٹرنیٹ آن کریں۔"
                                        "hi" -> "इंटरनेट कनेक्शन उपलब्ध नहीं है। तिलावत सुनने के लिए इंटरनेट चालू करें।"
                                        else -> "No internet connection. Please connect to stream Quran audio."
                                    }
                                    QuranAudioErrorType.STREAM_LOAD_FAILED -> when (langCode) {
                                        "ur" -> "آڈیو لوڈ نہیں ہو سکی۔ براہِ کرم دوبارہ کوشش کریں۔"
                                        "hi" -> "ऑडियो लोड नहीं हो सका। कृपया पुनः प्रयास करें।"
                                        else -> "Unable to load recitation audio stream. Please retry."
                                    }
                                    QuranAudioErrorType.NONE -> ""
                                },
                                style = MaterialTheme.typography.labelSmall.copy(color = Color(0xFFFFEBEE)),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(
                            onClick = onRetry,
                            modifier = Modifier.testTag("quran_audio_retry_btn")
                        ) {
                            Text(
                                text = when (langCode) {
                                    "ur" -> "دوبارہ"
                                    "hi" -> "पुनः"
                                    else -> "Retry"
                                },
                                color = LuxuryGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Top Bar: Speed | Qari Selector & Active Ayah | Auto-Next Surah
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onCycleSpeed,
                    shape = RoundedCornerShape(10.dp),
                    color = EmeraldMainBg.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, LuxuryGoldMuted),
                    modifier = Modifier.testTag("quran_speed_btn")
                ) {
                    Text(
                        text = "${playbackState.playbackSpeed}x",
                        color = LuxuryGold,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = PlusJakartaFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                Surface(
                    onClick = onOpenReciterPicker,
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldMainBg.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, LuxuryGold.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp)
                        .testTag("quran_reciter_selector")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (playbackState.isBuffering) {
                            CircularProgressIndicator(
                                color = LuxuryGold,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(14.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.RecordVoiceOver,
                                contentDescription = "Select Qari",
                                tint = LuxuryGold,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (langCode == "ur") playbackState.reciter.nameUrdu else playbackState.reciter.nameEnglish,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Surah ${targetSurah.number} • Ayah $activeAyah / ${targetSurah.verseCount}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = PlusJakartaFontFamily,
                                    color = LuxuryGoldSoft,
                                    fontSize = 10.sp
                                ),
                                maxLines = 1
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = "Change Qari",
                            tint = LuxuryGold,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Surface(
                    onClick = onToggleContinuous,
                    shape = RoundedCornerShape(10.dp),
                    color = if (playbackState.continuousSurahPlay) LuxuryGold.copy(alpha = 0.18f) else EmeraldMainBg.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, if (playbackState.continuousSurahPlay) LuxuryGold else LuxuryGoldMuted),
                    modifier = Modifier.testTag("quran_continuous_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Repeat,
                        contentDescription = "Continuous Surah Playback",
                        tint = if (playbackState.continuousSurahPlay) LuxuryGold else CreamMuted,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp).size(18.dp)
                    )
                }
            }

            // Interactive Seekbar + Duration Readout
            Slider(
                value = displayedProgress,
                onValueChange = { fraction ->
                    isDraggingSlider = true
                    sliderDragFraction = fraction
                },
                onValueChangeFinished = {
                    if (playbackState.durationMs > 0L) {
                        onSeekTo((sliderDragFraction * playbackState.durationMs).toLong())
                    }
                    isDraggingSlider = false
                },
                enabled = playbackState.durationMs > 0L,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .testTag("quran_audio_slider"),
                colors = SliderDefaults.colors(
                    thumbColor = LuxuryGold,
                    activeTrackColor = LuxuryGold,
                    inactiveTrackColor = EmeraldMainBg,
                    disabledThumbColor = LuxuryGoldMuted,
                    disabledActiveTrackColor = LuxuryGoldMuted,
                    disabledInactiveTrackColor = EmeraldMainBg
                )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val shownPosMs = if (isDraggingSlider && playbackState.durationMs > 0L) {
                    (sliderDragFraction * playbackState.durationMs).toLong()
                } else {
                    playbackState.currentPositionMs
                }
                Text(
                    text = QuranAudioPlayer.formatDuration(shownPosMs),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = PlusJakartaFontFamily,
                        color = SoftCream
                    ),
                    modifier = Modifier.testTag("quran_audio_time_label")
                )
                Text(
                    text = QuranAudioPlayer.formatDuration(playbackState.durationMs),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = PlusJakartaFontFamily,
                        color = CreamMuted
                    )
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Transport Controls: Prev Surah | Prev Ayah | Stop | Play/Pause | Replay Ayah | Next Ayah | Next Surah
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onPreviousSurah,
                    enabled = targetSurah.number > 1,
                    modifier = Modifier.testTag("quran_prev_surah_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.FastRewind,
                        contentDescription = "Previous Surah",
                        tint = if (targetSurah.number > 1) SoftCream else CreamMuted.copy(alpha = 0.35f)
                    )
                }

                IconButton(
                    onClick = onPreviousAyah,
                    modifier = Modifier.testTag("quran_prev_ayah_btn")
                ) {
                    Icon(Icons.Default.SkipPrevious, "Previous Ayah", tint = PureWhite)
                }

                IconButton(
                    onClick = onStop,
                    modifier = Modifier.testTag("quran_stop_btn")
                ) {
                    Icon(Icons.Default.Stop, "Stop", tint = SoftCream)
                }

                IconButton(
                    onClick = onTogglePlayPause,
                    modifier = Modifier
                        .size(50.dp)
                        .background(LuxuryGold, CircleShape)
                        .testTag("quran_play_pause_btn")
                ) {
                    if (playbackState.isBuffering && !playbackState.isPlaying) {
                        CircularProgressIndicator(
                            color = EmeraldMainBg,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Icon(
                            imageVector = if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (playbackState.isPlaying) "Pause" else "Play",
                            tint = EmeraldMainBg,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onReplayAyah,
                    modifier = Modifier.testTag("quran_replay_ayah_btn")
                ) {
                    Icon(Icons.Default.Replay, "Replay Ayah", tint = SoftCream)
                }

                IconButton(
                    onClick = onNextAyah,
                    modifier = Modifier.testTag("quran_next_ayah_btn")
                ) {
                    Icon(Icons.Default.SkipNext, "Next Ayah", tint = PureWhite)
                }

                IconButton(
                    onClick = onNextSurah,
                    enabled = targetSurah.number < 114,
                    modifier = Modifier.testTag("quran_next_surah_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.FastForward,
                        contentDescription = "Next Surah",
                        tint = if (targetSurah.number < 114) SoftCream else CreamMuted.copy(alpha = 0.35f)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuranReciterPickerDialog(
    selectedReciter: QuranReciter,
    langCode: String,
    onSelectReciter: (QuranReciter) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        LuxuryIslamicCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("quran_reciter_dialog"),
            cornerRadius = 22.dp,
            borderColor = LuxuryGold
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when (langCode) {
                            "ur" -> "قاری منتخب کریں (Select Qari)"
                            "hi" -> "क़ारी चुनें (Select Reciter)"
                            else -> "Select Quran Reciter (Qari)"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = LuxuryGold,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, "Close", tint = CreamMuted)
                    }
                }

                QuranAudioCatalog.reciters.forEach { reciter ->
                    val isSelected = reciter.id == selectedReciter.id
                    Surface(
                        onClick = { onSelectReciter(reciter) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) LuxuryGold.copy(alpha = 0.18f) else EmeraldMainBg.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, if (isSelected) LuxuryGold else LuxuryGoldMuted.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reciter_option_${reciter.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = reciter.nameEnglish,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = if (isSelected) LuxuryGoldSoft else PureWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    text = "${reciter.nameUrdu} • ${reciter.style}",
                                    style = MaterialTheme.typography.labelSmall.copy(color = CreamMuted)
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = LuxuryGold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
