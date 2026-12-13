package com.example.ui

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import com.example.service.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.*

class NoorViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val database = NoorDatabase.getDatabase(application)
    private val repository = NoorRepository(database)
    private val prefsRepo = NoorPreferencesRepository(application)
    private val qiblaSensor = QiblaCompassSensor(application)
    private val quranRepository = QuranRepository(application)
    private val quranAudioPlayer = QuranAudioPlayer(application) { completedSurah ->
        handleSurahCompleted(completedSurah)
    }

    // Quran Data & Audio Playback StateFlows
    val quranPlaybackState: StateFlow<QuranPlaybackState> = quranAudioPlayer.state

    private val _activeSurahVerses = MutableStateFlow<List<Verse>>(emptyList())
    val activeSurahVerses: StateFlow<List<Verse>> = _activeSurahVerses.asStateFlow()

    private val _isLoadingSurah = MutableStateFlow(false)
    val isLoadingSurah: StateFlow<Boolean> = _isLoadingSurah.asStateFlow()

    // Room Persistence Flows (Preserved)
    val allBookmarks: StateFlow<List<BookmarkedVerse>> = repository.allBookmarks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTasbeehs: StateFlow<List<TasbeehLog>> = repository.allTasbeehs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val quizHistory: StateFlow<List<QuizRecord>> = repository.quizHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val topScores: StateFlow<List<QuizRecord>> = repository.topScores
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Persisted Settings Flow
    val settings: StateFlow<NoorUserSettings> = prefsRepo.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, NoorUserSettings())

    val strings: StateFlow<LocalizedStrings> = settings
        .map { AppStrings.forCode(it.languageCode) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppStrings.forCode("en"))

    // Real-time Prayer, Hijri, and Countdown Flows
    private val _prayerTimesDay = MutableStateFlow(computePrayerTimes(NoorUserSettings()))
    val prayerTimesDay: StateFlow<PrayerTimesDay> = _prayerTimesDay.asStateFlow()

    private val _countdownText = MutableStateFlow("00:00:00")
    val countdownText: StateFlow<String> = _countdownText.asStateFlow()

    private val _hijriToday = MutableStateFlow(HijriCalendarService.getHijriDate(Calendar.getInstance(PrayerTimeCalculator.ASIA_KOLKATA)))
    val hijriToday: StateFlow<HijriDateInfo> = _hijriToday.asStateFlow()

    private val _gregorianToday = MutableStateFlow(PrayerTimeCalculator.formatGregorianDate(Calendar.getInstance(PrayerTimeCalculator.ASIA_KOLKATA), "en"))
    val gregorianToday: StateFlow<String> = _gregorianToday.asStateFlow()

    private val _ramadanStatus = MutableStateFlow(HijriCalendarService.getRamadanStatus(0))
    val ramadanStatus: StateFlow<Pair<Boolean, Int>> = _ramadanStatus.asStateFlow()

    private val _upcomingEvents = MutableStateFlow(HijriCalendarService.getUpcomingEvents(0))
    val upcomingEvents: StateFlow<List<UpcomingIslamicEvent>> = _upcomingEvents.asStateFlow()

    // Qibla Compass & GPS State
    val compassReading: StateFlow<CompassReading> = qiblaSensor.reading

    private val _isFetchingGps = MutableStateFlow(false)
    val isFetchingGps: StateFlow<Boolean> = _isFetchingGps.asStateFlow()

    private val _gpsMessage = MutableStateFlow<String?>(null)
    val gpsMessage: StateFlow<String?> = _gpsMessage.asStateFlow()

    // Navigation & Sub-Tab State
    var activeRoute by mutableStateOf("home") // home, quran, tasbeeh, namaz, calendar, quiz, knowledge, settings
    var namazSubTab by mutableStateOf(0) // 0 = Timings, 1 = Qibla, 2 = Guide
    var knowledgeSubTab by mutableStateOf("names") // names, prophets, duas, guides

    // Home screen daily content
    var dailyQuote by mutableStateOf("")
    var dailyVerse by mutableStateOf(NoorStaticData.ayatulKursi)
    var dailyHadith by mutableStateOf(NoorStaticData.hadithsList.first())

    var prayerTrackerStateByDay = mutableStateOf(
        mapOf(
            "Fajr" to false,
            "Dhuhr" to false,
            "Asr" to false,
            "Maghrib" to false,
            "Isha" to false
        )
    )

    // Quran Section States
    var selectedSurahHeader by mutableStateOf<SurahHeader?>(null)
    var quranQuery by mutableStateOf("")
    var pendingScrollAyah by mutableStateOf<Int?>(null)

    // Quiz Mode States (Preserved)
    var quizCategory by mutableStateOf("قرآن پاک")
    var quizLevel by mutableStateOf("Easy")
    var isQuizActive by mutableStateOf(false)
    var currentQuestionIndex by mutableStateOf(0)
    var activeQuizQuestions by mutableStateOf<List<QuizQuestion>>(emptyList())
    var selectedOptionIndex by mutableStateOf<Int?>(null)
    var isAnswered by mutableStateOf(false)
    var quizScore by mutableStateOf(0)
    var recentSavedScore by mutableStateOf(0)
    var activeCorrectOptionIndex by mutableStateOf<Int?>(null)

    // Digital Tasbeeh Counter States (Preserved)
    var activeZikrName by mutableStateOf("سبحان اللہ")
    var currentTasbeehCount by mutableStateOf(0)
    var customZikrInput by mutableStateOf("")
    var tasbeehTarget by mutableStateOf(33)
    var showTasbeehCelebration by mutableStateOf(false)

    // Knowledge Hub States (Preserved)
    var selectedAllahNameId by mutableStateOf<Int?>(null)
    var selectedDuaCategory by mutableStateOf("روزمرہ")
    var selectedProphetName by mutableStateOf("حضرت محمد مصطفیٰ ﷺ")

    init {
        generateDailyContent()

        viewModelScope.launch {
            quranRepository.ensureLoaded()
        }

        viewModelScope.launch {
            settings.collect { current ->
                recalculateAllDateAndPrayerData(current)
                qiblaSensor.updateCoordinates(
                    _prayerTimesDay.value.location.latitude,
                    _prayerTimesDay.value.location.longitude
                )
                PrayerAlarmScheduler.scheduleAllPrayerAlarms(appContext, current)
            }
        }

        // Live 1-second countdown and midnight auto-rollover loop in Asia/Kolkata (or resolved location timezone)
        viewModelScope.launch {
            var lastDateKey = PrayerAlarmScheduler.formatDateKey(
                Calendar.getInstance(PrayerTimeCalculator.resolveTimeZone(_prayerTimesDay.value.location))
            )
            while (isActive) {
                val currentSettings = settings.value
                val currentDayTimes = _prayerTimesDay.value
                val targetTz = PrayerTimeCalculator.resolveTimeZone(currentDayTimes.location)
                val now = Calendar.getInstance(targetTz)
                val currentDateKey = PrayerAlarmScheduler.formatDateKey(now)

                if (currentDateKey != lastDateKey || now.timeInMillis >= currentDayTimes.nextPrayerTriggerMillis) {
                    if (currentDateKey != lastDateKey) {
                        prayerTrackerStateByDay.value = mapOf(
                            "Fajr" to false,
                            "Dhuhr" to false,
                            "Asr" to false,
                            "Maghrib" to false,
                            "Isha" to false
                        )
                    }
                    lastDateKey = currentDateKey
                    recalculateAllDateAndPrayerData(currentSettings)
                }

                val remaining = _prayerTimesDay.value.nextPrayerTriggerMillis - System.currentTimeMillis()
                _countdownText.value = PrayerTimeCalculator.formatCountdown(remaining)
                delay(1000L)
            }
        }
    }

    private fun computePrayerTimes(current: NoorUserSettings): PrayerTimesDay {
        val location = PrayerAlarmScheduler.resolveLocation(current)
        val targetTz = PrayerTimeCalculator.resolveTimeZone(location)
        val method = CalculationMethod.fromId(current.calculationMethodId)
        val juristic = AsrJuristicMethod.fromId(current.juristicMethodId)
        return PrayerTimeCalculator.calculateForDate(location, Calendar.getInstance(targetTz), method, juristic)
    }

    private fun recalculateAllDateAndPrayerData(current: NoorUserSettings) {
        val calculated = computePrayerTimes(current)
        _prayerTimesDay.value = calculated
        val targetTz = PrayerTimeCalculator.resolveTimeZone(calculated.location)
        val now = Calendar.getInstance(targetTz)
        _hijriToday.value = HijriCalendarService.getHijriDate(now, current.hijriAdjustmentDays)
        _gregorianToday.value = PrayerTimeCalculator.formatGregorianDate(now, current.languageCode)
        _ramadanStatus.value = HijriCalendarService.getRamadanStatus(current.hijriAdjustmentDays, targetTz)
        _upcomingEvents.value = HijriCalendarService.getUpcomingEvents(current.hijriAdjustmentDays, targetTz)
        val remaining = calculated.nextPrayerTriggerMillis - System.currentTimeMillis()
        _countdownText.value = PrayerTimeCalculator.formatCountdown(remaining)
    }

    private fun generateDailyContent() {
        dailyQuote = NoorStaticData.dailyQuotes.random()
        val randomSurahId = listOf(1, 103, 108, 109, 112, 113, 114).random()
        val verses = NoorStaticData.surahVerses[randomSurahId]
        dailyVerse = if (!verses.isNullOrEmpty()) verses.random() else NoorStaticData.ayatulKursi
        dailyHadith = NoorStaticData.hadithsList.random()
    }

    fun nextHadith() {
        val idx = NoorStaticData.hadithsList.indexOf(dailyHadith)
        dailyHadith = NoorStaticData.hadithsList[(idx + 1) % NoorStaticData.hadithsList.size]
        hapticFeedback()
    }

    // Compass lifecycle
    fun startCompass() {
        qiblaSensor.updateCoordinates(
            _prayerTimesDay.value.location.latitude,
            _prayerTimesDay.value.location.longitude
        )
        qiblaSensor.start()
    }

    fun stopCompass() {
        qiblaSensor.stop()
    }

    // GPS Location
    fun refreshGpsLocation() {
        if (!LocationHelper.hasLocationPermission(appContext)) return
        viewModelScope.launch {
            _isFetchingGps.value = true
            _gpsMessage.value = null
            val res = LocationHelper.fetchCurrentLocation(appContext)
            if (res != null) {
                prefsRepo.setGpsLocation(res.latitude, res.longitude, res.displayLabel)
                _gpsMessage.value = res.displayLabel
            } else {
                _gpsMessage.value = "Unable to acquire GPS fix. Using selected Rajasthan city."
            }
            _isFetchingGps.value = false
        }
    }

    fun clearGpsMessage() {
        _gpsMessage.value = null
    }

    // Settings Mutators (Persisted in DataStore)
    fun setLanguage(code: String) = viewModelScope.launch { prefsRepo.setLanguage(code) }
    fun setDarkMode(enabled: Boolean) = viewModelScope.launch { prefsRepo.setDarkMode(enabled) }
    fun selectCity(cityId: String) = viewModelScope.launch { prefsRepo.setSelectedCity(cityId) }
    fun setUseGps(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setUseGps(enabled)
        if (enabled && LocationHelper.hasLocationPermission(appContext)) {
            refreshGpsLocation()
        }
    }
    fun setCalculationMethod(methodId: String) = viewModelScope.launch { prefsRepo.setCalculationMethod(methodId) }
    fun setJuristicMethod(methodId: String) = viewModelScope.launch { prefsRepo.setJuristicMethod(methodId) }
    fun setHijriAdjustment(days: Int) = viewModelScope.launch { prefsRepo.setHijriAdjustment(days) }
    fun togglePrayerNotify(prayerKey: String) = viewModelScope.launch {
        val current = settings.value.isPrayerNotifyEnabled(prayerKey)
        prefsRepo.setPrayerNotify(prayerKey, !current)
        hapticFeedback()
    }
    fun setNotificationSound(enabled: Boolean) = viewModelScope.launch { prefsRepo.setNotificationSound(enabled) }
    fun setAdhanAudio(enabled: Boolean) = viewModelScope.launch { prefsRepo.setAdhanAudio(enabled) }
    fun setNotificationVibration(enabled: Boolean) = viewModelScope.launch { prefsRepo.setNotificationVibration(enabled) }
    fun setTasbeehVibration(enabled: Boolean) = viewModelScope.launch { prefsRepo.setTasbeehVibration(enabled) }
    fun setTasbeehSound(enabled: Boolean) = viewModelScope.launch { prefsRepo.setTasbeehSound(enabled) }

    fun sendTestPrayerNotification() {
        val current = settings.value
        val nextKey = _prayerTimesDay.value.nextPrayerKey
        PrayerNotificationHelper.showPrayerNotification(
            context = appContext,
            prayerKey = nextKey,
            settings = current,
            isTest = true
        )
    }

    fun previewNotificationSound() {
        PrayerNotificationHelper.previewSound(appContext, settings.value.adhanAudioEnabled)
    }

    // Daily Prayer Check List
    fun togglePrayerChecked(prayerName: String) {
        val currentTracker = prayerTrackerStateByDay.value.toMutableMap()
        currentTracker[prayerName] = !(currentTracker[prayerName] ?: false)
        prayerTrackerStateByDay.value = currentTracker
        hapticFeedback()
    }

    // Quran Audio & Surah Navigation Controls (Real ExoPlayer + Complete 114 Surahs)
    fun toggleQuranAudio() {
        val surah = selectedSurahHeader ?: return
        quranAudioPlayer.togglePlayPause(surah.number, surah.verseCount)
    }

    fun playQuranAyah(ayahNumber: Int) {
        val surah = selectedSurahHeader ?: return
        quranAudioPlayer.playSurahAyah(surah.number, ayahNumber, surah.verseCount)
    }

    fun playSurahFromIndex(header: SurahHeader) {
        selectSurah(header, autoPlay = true)
    }

    fun stopQuranAudio() {
        quranAudioPlayer.stop()
    }

    fun seekQuranAudio(positionMs: Long) {
        quranAudioPlayer.seekTo(positionMs)
    }

    fun replayCurrentAyah() {
        val surah = selectedSurahHeader ?: return
        quranAudioPlayer.replayCurrentAyah(surah.number, surah.verseCount)
    }

    fun nextQuranAyah() {
        val surah = selectedSurahHeader ?: return
        val moved = quranAudioPlayer.nextAyah(surah.number, surah.verseCount)
        if (!moved && surah.number < 114) {
            nextSurah(autoPlay = quranPlaybackState.value.isPlaying)
        }
    }

    fun previousQuranAyah() {
        val surah = selectedSurahHeader ?: return
        val moved = quranAudioPlayer.previousAyah(surah.number, surah.verseCount)
        if (!moved && surah.number > 1) {
            previousSurah(autoPlay = quranPlaybackState.value.isPlaying)
        }
    }

    fun nextSurah(autoPlay: Boolean = quranPlaybackState.value.isPlaying) {
        val current = selectedSurahHeader ?: return
        val nextHeader = NoorStaticData.surahsList.getOrNull(current.number) ?: return
        selectSurah(nextHeader, autoPlay = autoPlay)
    }

    fun previousSurah(autoPlay: Boolean = quranPlaybackState.value.isPlaying) {
        val current = selectedSurahHeader ?: return
        val prevHeader = NoorStaticData.surahsList.getOrNull(current.number - 2) ?: return
        selectSurah(prevHeader, autoPlay = autoPlay)
    }

    fun selectQuranReciter(reciter: QuranReciter) {
        val current = selectedSurahHeader
        quranAudioPlayer.selectReciter(
            reciter = reciter,
            currentSurahNumber = current?.number,
            totalAyahs = current?.verseCount
        )
    }

    fun setQuranPlaybackSpeed(speed: Float) {
        quranAudioPlayer.setPlaybackSpeed(speed)
    }

    fun toggleContinuousSurahPlay() {
        quranAudioPlayer.setContinuousSurahPlay(!quranPlaybackState.value.continuousSurahPlay)
    }

    fun retryQuranAudio() {
        val surah = selectedSurahHeader ?: return
        quranAudioPlayer.retry(surah.number, surah.verseCount)
    }

    private fun handleSurahCompleted(completedSurahNumber: Int) {
        val playback = quranPlaybackState.value
        if (playback.continuousSurahPlay && completedSurahNumber in 1..113) {
            val nextHeader = NoorStaticData.surahsList.getOrNull(completedSurahNumber) ?: return
            selectSurah(nextHeader, autoPlay = true)
        }
    }

    fun selectSurah(header: SurahHeader?, initialAyah: Int = 1, autoPlay: Boolean = false) {
        selectedSurahHeader = header
        if (header == null) {
            _activeSurahVerses.value = emptyList()
            _isLoadingSurah.value = false
            pendingScrollAyah = null
            quranAudioPlayer.stop()
            return
        }

        pendingScrollAyah = initialAyah.takeIf { it > 1 }
        val cached = quranRepository.getCachedSurahVerses(header.number)
        if (cached != null && cached.size == header.verseCount) {
            _activeSurahVerses.value = cached
            _isLoadingSurah.value = false
        } else {
            _isLoadingSurah.value = true
            viewModelScope.launch {
                val loaded = quranRepository.getSurahVerses(header.number)
                if (selectedSurahHeader?.number == header.number) {
                    _activeSurahVerses.value = loaded
                    _isLoadingSurah.value = false
                }
            }
        }

        quranAudioPlayer.onSurahOpened(header.number, header.verseCount)
        if (autoPlay) {
            quranAudioPlayer.playSurahAyah(header.number, initialAyah, header.verseCount)
        }
    }

    fun consumePendingScrollAyah() {
        pendingScrollAyah = null
    }

    fun toggleBookmark(surahNumber: Int, verseNumber: Int, arabic: String, urdu: String, nameUrdu: String) {
        viewModelScope.launch {
            val list = allBookmarks.value
            val alreadyBookmarked = list.any { it.surahNumber == surahNumber && it.verseNumber == verseNumber }
            if (alreadyBookmarked) {
                repository.deleteBookmark(surahNumber, verseNumber)
            } else {
                repository.insertBookmark(
                    BookmarkedVerse(
                        surahNumber = surahNumber,
                        verseNumber = verseNumber,
                        surahNameUrdu = nameUrdu,
                        arabicText = arabic,
                        urduTranslation = urdu
                    )
                )
            }
            hapticFeedback()
        }
    }

    // Quiz Mode Flow (Preserved)
    fun startQuiz(category: String, level: String) {
        quizCategory = category
        quizLevel = level
        val pool = NoorStaticData.quizQuestions.filter {
            it.level.equals(level, ignoreCase = true) && it.category == category
        }
        activeQuizQuestions = if (pool.isNotEmpty()) pool.shuffled() else NoorStaticData.quizQuestions.shuffled().take(5)
        currentQuestionIndex = 0
        quizScore = 0
        selectedOptionIndex = null
        isAnswered = false
        isQuizActive = true
    }

    fun submitAnswer(optionIndex: Int) {
        if (isAnswered) return
        selectedOptionIndex = optionIndex
        val currentQuestion = activeQuizQuestions.getOrNull(currentQuestionIndex) ?: return
        isAnswered = true
        activeCorrectOptionIndex = currentQuestion.correctIndex
        if (optionIndex == currentQuestion.correctIndex) quizScore++
        hapticFeedback()
    }

    fun nextQuizStep() {
        if (currentQuestionIndex < activeQuizQuestions.lastIndex) {
            currentQuestionIndex++
            selectedOptionIndex = null
            isAnswered = false
            activeCorrectOptionIndex = null
        } else {
            viewModelScope.launch {
                val record = QuizRecord(
                    category = quizCategory,
                    level = quizLevel,
                    score = quizScore,
                    totalQuestions = activeQuizQuestions.size
                )
                repository.insertQuizRecord(record)
                recentSavedScore = quizScore
                isQuizActive = false
            }
        }
    }

    // Tasbeeh Controls (Preserved)
    fun incrementTasbeeh() {
        currentTasbeehCount++
        hapticFeedback()
        val completedTarget = tasbeehTarget
        if (currentTasbeehCount >= completedTarget) {
            hapticFeedbackLong()
            currentTasbeehCount = 0
            showTasbeehCelebration = true
            val zikr = activeZikrName
            viewModelScope.launch {
                val existingLog = allTasbeehs.value.find { it.zikrName == zikr }
                if (existingLog != null) {
                    repository.updateTasbeeh(
                        existingLog.copy(
                            currentCount = 0,
                            targetCount = completedTarget,
                            totalDone = existingLog.totalDone + completedTarget,
                            timestamp = System.currentTimeMillis()
                        )
                    )
                } else {
                    repository.insertTasbeeh(
                        TasbeehLog(
                            zikrName = zikr,
                            currentCount = 0,
                            targetCount = completedTarget,
                            totalDone = completedTarget
                        )
                    )
                }
            }
        }
    }

    fun dismissTasbeehCelebration() {
        showTasbeehCelebration = false
    }

    fun resetTasbeeh() {
        currentTasbeehCount = 0
        hapticFeedback()
    }

    fun saveTasbeehLog() {
        val countToSave = currentTasbeehCount
        if (countToSave > 0) {
            val zikr = activeZikrName
            val target = tasbeehTarget
            currentTasbeehCount = 0
            hapticFeedbackLong()
            viewModelScope.launch {
                val existingLog = allTasbeehs.value.find { it.zikrName == zikr }
                if (existingLog != null) {
                    repository.updateTasbeeh(
                        existingLog.copy(
                            totalDone = existingLog.totalDone + countToSave,
                            targetCount = target,
                            currentCount = 0,
                            timestamp = System.currentTimeMillis()
                        )
                    )
                } else {
                    repository.insertTasbeeh(
                        TasbeehLog(
                            zikrName = zikr,
                            currentCount = 0,
                            targetCount = target,
                            totalDone = countToSave
                        )
                    )
                }
            }
        }
    }

    fun addCustomZikr() {
        if (customZikrInput.isNotBlank()) {
            activeZikrName = customZikrInput.trim()
            currentTasbeehCount = 0
            customZikrInput = ""
            hapticFeedback()
        }
    }

    fun selectZikr(name: String) {
        activeZikrName = name
        currentTasbeehCount = 0
        hapticFeedback()
    }

    fun deleteTasbeehLog(id: Int) {
        viewModelScope.launch {
            repository.deleteTasbeeh(id)
            hapticFeedback()
        }
    }

    private fun vibrateOnce(durationMs: Long) {
        if (!settings.value.tasbeehVibrationEnabled) return
        try {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator?.let {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    it.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    it.vibrate(durationMs)
                }
            }
        } catch (_: Exception) {
            // Safe fallback on devices/emulators without vibrator hardware or permission
        }
    }

    private fun hapticFeedback() = vibrateOnce(45L)

    private fun hapticFeedbackLong() = vibrateOnce(180L)

    override fun onCleared() {
        super.onCleared()
        qiblaSensor.stop()
        quranAudioPlayer.release()
        PrayerNotificationHelper.stopPreview()
    }
}
