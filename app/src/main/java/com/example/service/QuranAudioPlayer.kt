package com.example.service

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.NoorStaticData
import com.example.data.QuranAudioCatalog
import com.example.data.QuranReciter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

enum class QuranAudioErrorType {
    NONE,
    NO_INTERNET,
    STREAM_LOAD_FAILED
}

data class QuranPlaybackState(
    val activeSurahNumber: Int = 0,
    val activeAyahNumber: Int = 1,
    val totalAyahsInSurah: Int = 0,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val reciter: QuranReciter = QuranAudioCatalog.defaultReciter,
    val playbackSpeed: Float = 1.0f,
    val continuousSurahPlay: Boolean = true,
    val usingFallbackCdn: Boolean = false,
    val errorType: QuranAudioErrorType = QuranAudioErrorType.NONE,
    val errorDetail: String? = null
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) {
            (currentPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f
}

class QuranAudioPlayer(
    context: Context,
    private val onSurahFinished: (completedSurahNumber: Int) -> Unit
) {
    private val appContext = context.applicationContext
    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(QuranPlaybackState())
    val state: StateFlow<QuranPlaybackState> = _state.asStateFlow()

    private var positionJob: Job? = null
    private var loadedPlaylistSurah: Int = 0
    private var loadedPlaylistReciterId: String = ""
    private var loadedUsingFallback: Boolean = false
    private var fallbackTriedForCurrentSurah: Boolean = false
    private var playerInitialized: Boolean = false

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) {
                startProgressTicker()
            } else {
                updateCurrentProgressOnce()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_BUFFERING -> {
                    _state.update {
                        it.copy(
                            isBuffering = true,
                            errorType = QuranAudioErrorType.NONE,
                            errorDetail = null
                        )
                    }
                    startProgressTicker()
                }
                Player.STATE_READY -> {
                    val dur = exoPlayer.duration.let { if (it != C.TIME_UNSET && it > 0L) it else 0L }
                    val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
                    _state.update {
                        it.copy(
                            isBuffering = false,
                            durationMs = dur,
                            currentPositionMs = pos,
                            errorType = QuranAudioErrorType.NONE,
                            errorDetail = null
                        )
                    }
                }
                Player.STATE_ENDED -> {
                    val finishedSurah = _state.value.activeSurahNumber
                    val dur = exoPlayer.duration.let { if (it != C.TIME_UNSET && it > 0L) it else itDurationFallback() }
                    _state.update {
                        it.copy(
                            isPlaying = false,
                            isBuffering = false,
                            currentPositionMs = dur,
                            durationMs = dur
                        )
                    }
                    if (finishedSurah in 1..114) {
                        onSurahFinished(finishedSurah)
                    }
                }
                Player.STATE_IDLE -> {
                    _state.update { it.copy(isBuffering = false) }
                }
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val id = mediaItem?.mediaId ?: return
            val parts = id.split(":")
            val surah = parts.getOrNull(0)?.toIntOrNull() ?: return
            val ayah = parts.getOrNull(1)?.toIntOrNull() ?: return
            fallbackTriedForCurrentSurah = false
            _state.update {
                it.copy(
                    activeSurahNumber = surah,
                    activeAyahNumber = ayah,
                    currentPositionMs = 0L,
                    durationMs = 0L,
                    errorType = QuranAudioErrorType.NONE,
                    errorDetail = null
                )
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            val snapshot = _state.value
            if (!isNetworkAvailable(appContext)) {
                _state.update {
                    it.copy(
                        isPlaying = false,
                        isBuffering = false,
                        errorType = QuranAudioErrorType.NO_INTERNET,
                        errorDetail = error.localizedMessage
                    )
                }
                return
            }

            // Automatic seamless failover to secondary Quran audio CDN mirror once
            val hasFallback = QuranAudioCatalog.buildFallbackAyahUrl(
                snapshot.reciter,
                snapshot.activeSurahNumber,
                snapshot.activeAyahNumber
            ) != null

            if (!fallbackTriedForCurrentSurah && hasFallback && snapshot.activeSurahNumber in 1..114) {
                fallbackTriedForCurrentSurah = true
                prepareAndPlayPlaylist(
                    surahNumber = snapshot.activeSurahNumber,
                    startAyah = snapshot.activeAyahNumber,
                    totalAyahs = snapshot.totalAyahsInSurah,
                    reciter = snapshot.reciter,
                    useFallback = true,
                    autoPlay = true
                )
                return
            }

            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorType = QuranAudioErrorType.STREAM_LOAD_FAILED,
                    errorDetail = error.localizedMessage ?: "Audio stream unavailable (${error.errorCodeName})"
                )
            }
        }
    }

    private val exoPlayer: ExoPlayer by lazy {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
            .build()

        playerInitialized = true
        ExoPlayer.Builder(appContext)
            .setLooper(Looper.getMainLooper())
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                addListener(playerListener)
            }
    }

    private fun itDurationFallback(): Long = _state.value.durationMs

    fun playSurahAyah(surahNumber: Int, ayahNumber: Int, totalAyahs: Int) {
        if (surahNumber !in 1..114) return
        val safeTotal = totalAyahs.coerceAtLeast(1)
        val safeAyah = ayahNumber.coerceIn(1, safeTotal)
        val current = _state.value

        if (!isNetworkAvailable(appContext)) {
            exoPlayer.stop()
            _state.update {
                it.copy(
                    activeSurahNumber = surahNumber,
                    activeAyahNumber = safeAyah,
                    totalAyahsInSurah = safeTotal,
                    isPlaying = false,
                    isBuffering = false,
                    errorType = QuranAudioErrorType.NO_INTERNET,
                    errorDetail = null
                )
            }
            return
        }

        // Fast path: if the same Surah + Reciter playlist is already loaded, seek directly to the Ayah index
        if (loadedPlaylistSurah == surahNumber &&
            loadedPlaylistReciterId == current.reciter.id &&
            !loadedUsingFallback &&
            exoPlayer.mediaItemCount == safeTotal &&
            current.errorType == QuranAudioErrorType.NONE
        ) {
            exoPlayer.seekTo(safeAyah - 1, 0L)
            exoPlayer.setPlaybackSpeed(current.playbackSpeed)
            exoPlayer.prepare()
            exoPlayer.play()
            _state.update {
                it.copy(
                    activeSurahNumber = surahNumber,
                    activeAyahNumber = safeAyah,
                    totalAyahsInSurah = safeTotal,
                    currentPositionMs = 0L,
                    errorType = QuranAudioErrorType.NONE,
                    errorDetail = null
                )
            }
            return
        }

        fallbackTriedForCurrentSurah = false
        prepareAndPlayPlaylist(
            surahNumber = surahNumber,
            startAyah = safeAyah,
            totalAyahs = safeTotal,
            reciter = current.reciter,
            useFallback = false,
            autoPlay = true
        )
    }

    private fun prepareAndPlayPlaylist(
        surahNumber: Int,
        startAyah: Int,
        totalAyahs: Int,
        reciter: QuranReciter,
        useFallback: Boolean,
        autoPlay: Boolean
    ) {
        val safeTotal = totalAyahs.coerceAtLeast(1)
        val safeAyah = startAyah.coerceIn(1, safeTotal)
        val surahHeader = NoorStaticData.surahsList.getOrNull(surahNumber - 1)
        val surahTitle = surahHeader?.nameEnglish ?: "Surah $surahNumber"

        val items = ArrayList<MediaItem>(safeTotal)
        for (ayah in 1..safeTotal) {
            val url = if (useFallback) {
                QuranAudioCatalog.buildFallbackAyahUrl(reciter, surahNumber, ayah)
                    ?: QuranAudioCatalog.buildPrimaryAyahUrl(reciter, surahNumber, ayah)
            } else {
                QuranAudioCatalog.buildPrimaryAyahUrl(reciter, surahNumber, ayah)
            }
            items.add(
                MediaItem.Builder()
                    .setUri(url)
                    .setMediaId("$surahNumber:$ayah")
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle("$surahTitle • Ayah $ayah")
                            .setArtist(reciter.nameEnglish)
                            .build()
                    )
                    .build()
            )
        }

        loadedPlaylistSurah = surahNumber
        loadedPlaylistReciterId = reciter.id
        loadedUsingFallback = useFallback

        _state.update {
            it.copy(
                activeSurahNumber = surahNumber,
                activeAyahNumber = safeAyah,
                totalAyahsInSurah = safeTotal,
                isBuffering = autoPlay,
                currentPositionMs = 0L,
                durationMs = 0L,
                usingFallbackCdn = useFallback,
                errorType = QuranAudioErrorType.NONE,
                errorDetail = null
            )
        }

        exoPlayer.setMediaItems(items, safeAyah - 1, 0L)
        exoPlayer.setPlaybackSpeed(_state.value.playbackSpeed)
        exoPlayer.prepare()
        if (autoPlay) {
            exoPlayer.play()
        }
    }

    fun togglePlayPause(surahNumber: Int, totalAyahs: Int) {
        val current = _state.value
        if (current.isPlaying) {
            exoPlayer.pause()
            return
        }

        val sameSurahLoaded = current.activeSurahNumber == surahNumber &&
            loadedPlaylistSurah == surahNumber &&
            loadedPlaylistReciterId == current.reciter.id &&
            exoPlayer.mediaItemCount > 0 &&
            current.errorType == QuranAudioErrorType.NONE

        if (sameSurahLoaded) {
            if (!isNetworkAvailable(appContext) && exoPlayer.playbackState == Player.STATE_IDLE) {
                _state.update { it.copy(errorType = QuranAudioErrorType.NO_INTERNET) }
                return
            }
            if (exoPlayer.playbackState == Player.STATE_ENDED) {
                exoPlayer.seekTo(0, 0L)
            } else if (exoPlayer.playbackState == Player.STATE_IDLE) {
                exoPlayer.prepare()
            }
            exoPlayer.setPlaybackSpeed(current.playbackSpeed)
            exoPlayer.play()
        } else {
            val startAyah = if (current.activeSurahNumber == surahNumber) {
                current.activeAyahNumber.coerceIn(1, totalAyahs.coerceAtLeast(1))
            } else {
                1
            }
            playSurahAyah(surahNumber, startAyah, totalAyahs)
        }
    }

    fun stop() {
        positionJob?.cancel()
        exoPlayer.stop()
        exoPlayer.clearMediaItems()
        loadedPlaylistSurah = 0
        _state.update {
            it.copy(
                isPlaying = false,
                isBuffering = false,
                activeAyahNumber = 1,
                currentPositionMs = 0L,
                durationMs = 0L,
                errorType = QuranAudioErrorType.NONE,
                errorDetail = null
            )
        }
    }

    fun seekTo(positionMs: Long) {
        val dur = _state.value.durationMs
        val clamped = if (dur > 0L) positionMs.coerceIn(0L, dur) else positionMs.coerceAtLeast(0L)
        exoPlayer.seekTo(clamped)
        _state.update { it.copy(currentPositionMs = clamped) }
    }

    fun replayCurrentAyah(surahNumber: Int, totalAyahs: Int) {
        val ayah = if (_state.value.activeSurahNumber == surahNumber) {
            _state.value.activeAyahNumber
        } else 1
        playSurahAyah(surahNumber, ayah, totalAyahs)
    }

    fun nextAyah(surahNumber: Int, totalAyahs: Int): Boolean {
        val current = _state.value
        if (current.activeSurahNumber == surahNumber &&
            loadedPlaylistSurah == surahNumber &&
            exoPlayer.hasNextMediaItem()
        ) {
            val nextIdx = exoPlayer.nextMediaItemIndex
            exoPlayer.seekTo(nextIdx, 0L)
            if (current.isPlaying) exoPlayer.play()
            _state.update {
                it.copy(
                    activeAyahNumber = nextIdx + 1,
                    currentPositionMs = 0L,
                    durationMs = 0L
                )
            }
            return true
        }
        val nextAyahNum = (if (current.activeSurahNumber == surahNumber) current.activeAyahNumber else 1) + 1
        return if (nextAyahNum <= totalAyahs) {
            playSurahAyah(surahNumber, nextAyahNum, totalAyahs)
            true
        } else {
            false
        }
    }

    fun previousAyah(surahNumber: Int, totalAyahs: Int): Boolean {
        val current = _state.value
        if (current.activeSurahNumber == surahNumber &&
            loadedPlaylistSurah == surahNumber &&
            exoPlayer.currentPosition > 2500L
        ) {
            exoPlayer.seekTo(0L)
            _state.update { it.copy(currentPositionMs = 0L) }
            return true
        }
        if (current.activeSurahNumber == surahNumber &&
            loadedPlaylistSurah == surahNumber &&
            exoPlayer.hasPreviousMediaItem()
        ) {
            val prevIdx = exoPlayer.previousMediaItemIndex
            exoPlayer.seekTo(prevIdx, 0L)
            if (current.isPlaying) exoPlayer.play()
            _state.update {
                it.copy(
                    activeAyahNumber = prevIdx + 1,
                    currentPositionMs = 0L,
                    durationMs = 0L
                )
            }
            return true
        }
        val prevAyahNum = (if (current.activeSurahNumber == surahNumber) current.activeAyahNumber else 1) - 1
        return if (prevAyahNum >= 1) {
            playSurahAyah(surahNumber, prevAyahNum, totalAyahs)
            true
        } else {
            false
        }
    }

    fun selectReciter(reciter: QuranReciter, currentSurahNumber: Int?, totalAyahs: Int?) {
        val wasPlaying = _state.value.isPlaying
        val currentAyah = _state.value.activeAyahNumber
        val activeSurah = currentSurahNumber ?: _state.value.activeSurahNumber
        val total = totalAyahs ?: _state.value.totalAyahsInSurah

        _state.update {
            it.copy(
                reciter = reciter,
                errorType = QuranAudioErrorType.NONE,
                errorDetail = null
            )
        }
        loadedPlaylistReciterId = ""

        if (wasPlaying && activeSurah in 1..114 && total > 0) {
            playSurahAyah(activeSurah, currentAyah.coerceIn(1, total), total)
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val safe = speed.coerceIn(0.5f, 2.0f)
        _state.update { it.copy(playbackSpeed = safe) }
        if (loadedPlaylistSurah != 0) {
            exoPlayer.setPlaybackSpeed(safe)
        }
    }

    fun setContinuousSurahPlay(enabled: Boolean) {
        _state.update { it.copy(continuousSurahPlay = enabled) }
    }

    fun onSurahOpened(surahNumber: Int, totalAyahs: Int) {
        val current = _state.value
        if (current.activeSurahNumber != surahNumber) {
            if (current.isPlaying || current.isBuffering || loadedPlaylistSurah != 0) {
                stop()
            }
            _state.update {
                it.copy(
                    activeSurahNumber = surahNumber,
                    activeAyahNumber = 1,
                    totalAyahsInSurah = totalAyahs,
                    currentPositionMs = 0L,
                    durationMs = 0L,
                    errorType = QuranAudioErrorType.NONE,
                    errorDetail = null
                )
            }
        }
    }

    fun retry(surahNumber: Int, totalAyahs: Int) {
        val ayah = _state.value.activeAyahNumber.coerceIn(1, totalAyahs.coerceAtLeast(1))
        loadedPlaylistSurah = 0
        playSurahAyah(surahNumber, ayah, totalAyahs)
    }

    private fun startProgressTicker() {
        if (positionJob?.isActive == true) return
        positionJob = mainScope.launch {
            while (isActive) {
                updateCurrentProgressOnce()
                if (!_state.value.isPlaying && !_state.value.isBuffering) break
                delay(200L)
            }
        }
    }

    private fun updateCurrentProgressOnce() {
        if (loadedPlaylistSurah == 0) return
        val pos = exoPlayer.currentPosition.coerceAtLeast(0L)
        val dur = exoPlayer.duration.let { if (it != C.TIME_UNSET && it > 0L) it else _state.value.durationMs }
        _state.update {
            it.copy(
                currentPositionMs = pos,
                durationMs = dur
            )
        }
    }

    fun release() {
        positionJob?.cancel()
        if (playerInitialized) {
            exoPlayer.release()
            playerInitialized = false
        }
        mainScope.cancel()
    }

    companion object {
        fun formatDuration(ms: Long): String {
            val totalSeconds = (ms.coerceAtLeast(0L) / 1000L).toInt()
            val minutes = totalSeconds / 60
            val seconds = totalSeconds % 60
            return String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }

        fun isNetworkAvailable(context: Context): Boolean {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }
    }
}
