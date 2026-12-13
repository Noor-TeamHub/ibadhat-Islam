package com.example.data

import android.content.Context
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.util.Locale

@JsonClass(generateAdapter = true)
data class QuranJsonRoot(
    val surahs: List<QuranJsonSurah>
)

@JsonClass(generateAdapter = true)
data class QuranJsonSurah(
    val n: Int,
    val ar: String,
    val en: String,
    val t: String,
    val c: Int,
    val v: List<QuranJsonVerse>
)

@JsonClass(generateAdapter = true)
data class QuranJsonVerse(
    val n: Int,
    val g: Int,
    val a: String,
    val u: String
)

data class QuranReciter(
    val id: String,
    val nameEnglish: String,
    val nameUrdu: String,
    val nameArabic: String,
    val style: String,
    val everyAyahFolder: String,
    val fallbackEveryAyahFolder: String? = null,
    val islamicNetworkEdition: String? = null,
    val islamicNetworkBitrate: Int = 128
)

object QuranAudioCatalog {
    val reciters: List<QuranReciter> = listOf(
        QuranReciter(
            id = "alafasy",
            nameEnglish = "Mishary Rashid Alafasy",
            nameUrdu = "قاری مشاری راشد العفاسی",
            nameArabic = "مشاري راشد العفاسي",
            style = "Murattal • 128 kbps",
            everyAyahFolder = "Alafasy_128kbps",
            islamicNetworkEdition = "ar.alafasy",
            islamicNetworkBitrate = 128
        ),
        QuranReciter(
            id = "sudais",
            nameEnglish = "Abdul Rahman Al-Sudais",
            nameUrdu = "قاری عبدالرحمن السدیس",
            nameArabic = "عبد الرحمن السديس",
            style = "Imam Al-Haram • 192 kbps",
            everyAyahFolder = "Abdurrahmaan_As-Sudais_192kbps",
            islamicNetworkEdition = "ar.abdurrahmaansudais",
            islamicNetworkBitrate = 192
        ),
        QuranReciter(
            id = "maher",
            nameEnglish = "Maher Al-Muaiqly",
            nameUrdu = "قاری ماہر المعیقلی",
            nameArabic = "ماهر المعيقلي",
            style = "Imam Al-Haram • 128 kbps",
            everyAyahFolder = "MaherAlMuaiqly128kbps",
            islamicNetworkEdition = "ar.mahermuaiqly",
            islamicNetworkBitrate = 128
        ),
        QuranReciter(
            id = "husary",
            nameEnglish = "Mahmoud Khalil Al-Husary",
            nameUrdu = "قاری محمود خلیل الحصری",
            nameArabic = "محمود خليل الحصري",
            style = "Classic Tajweed • 128 kbps",
            everyAyahFolder = "Husary_128kbps",
            islamicNetworkEdition = "ar.husary",
            islamicNetworkBitrate = 128
        ),
        QuranReciter(
            id = "abdul_basit",
            nameEnglish = "Abdul Basit Abdus Samad",
            nameUrdu = "قاری عبدالباسط عبدالصمد",
            nameArabic = "عبد الباسط عبد الصمد",
            style = "Murattal • 192 kbps",
            everyAyahFolder = "Abdul_Basit_Murattal_192kbps",
            fallbackEveryAyahFolder = "Abdul_Basit_Murattal_64kbps"
        ),
        QuranReciter(
            id = "ghamadi",
            nameEnglish = "Saad Al-Ghamdi",
            nameUrdu = "قاری سعد الغامدی",
            nameArabic = "سعد الغامدي",
            style = "Melodic Murattal • 40 kbps",
            everyAyahFolder = "Ghamadi_40kbps"
        )
    )

    val defaultReciter: QuranReciter = reciters.first()

    fun findById(id: String): QuranReciter = reciters.find { it.id == id } ?: defaultReciter

    // Prefix sum of verses before Surah index (1-based) so global Ayah numbers 1..6236 are exact
    private val surahStartOffset: IntArray by lazy {
        val offsets = IntArray(115)
        var running = 0
        for (surah in NoorStaticData.surahsList) {
            if (surah.number in 1..114) {
                offsets[surah.number] = running
                running += surah.verseCount
            }
        }
        offsets
    }

    fun getGlobalAyahNumber(surahNumber: Int, ayahNumber: Int): Int {
        if (surahNumber !in 1..114) return 1
        val maxAyah = NoorStaticData.surahsList.getOrNull(surahNumber - 1)?.verseCount ?: 1
        val safeAyah = ayahNumber.coerceIn(1, maxAyah)
        return surahStartOffset[surahNumber] + safeAyah
    }

    fun buildPrimaryAyahUrl(reciter: QuranReciter, surahNumber: Int, ayahNumber: Int): String {
        val code = String.format(Locale.US, "%03d%03d", surahNumber.coerceIn(1, 114), ayahNumber.coerceAtLeast(1))
        return "https://everyayah.com/data/${reciter.everyAyahFolder}/$code.mp3"
    }

    fun buildFallbackAyahUrl(reciter: QuranReciter, surahNumber: Int, ayahNumber: Int): String? {
        if (reciter.islamicNetworkEdition != null) {
            val globalAyah = getGlobalAyahNumber(surahNumber, ayahNumber)
            return "https://cdn.islamic.network/quran/audio/${reciter.islamicNetworkBitrate}/${reciter.islamicNetworkEdition}/$globalAyah.mp3"
        }
        if (reciter.fallbackEveryAyahFolder != null) {
            val code = String.format(Locale.US, "%03d%03d", surahNumber.coerceIn(1, 114), ayahNumber.coerceAtLeast(1))
            return "https://everyayah.com/data/${reciter.fallbackEveryAyahFolder}/$code.mp3"
        }
        return null
    }
}

class QuranRepository(private val appContext: Context) {

    private val loadMutex = Mutex()

    @Volatile
    private var cachedSurahs: Map<Int, List<Verse>>? = null

    suspend fun ensureLoaded(): Map<Int, List<Verse>> {
        cachedSurahs?.let { return it }
        return loadMutex.withLock {
            cachedSurahs?.let { return it }
            val loaded = withContext(Dispatchers.IO) {
                appContext.assets.open("quran_complete.json").use { stream ->
                    parseCompleteQuranStream(stream)
                }
            }
            cachedSurahs = loaded
            loaded
        }
    }

    suspend fun getSurahVerses(surahNumber: Int): List<Verse> {
        val all = ensureLoaded()
        return all[surahNumber] ?: NoorStaticData.surahVerses[surahNumber].orEmpty()
    }

    fun getCachedSurahVerses(surahNumber: Int): List<Verse>? {
        return cachedSurahs?.get(surahNumber) ?: NoorStaticData.surahVerses[surahNumber]
    }

    companion object {
        private val moshi: Moshi by lazy {
            Moshi.Builder()
                .add(KotlinJsonAdapterFactory())
                .build()
        }

        fun parseCompleteQuranStream(inputStream: InputStream): Map<Int, List<Verse>> {
            val jsonText = inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            return parseCompleteQuranJson(jsonText)
        }

        fun parseCompleteQuranJson(jsonText: String): Map<Int, List<Verse>> {
            val adapter = moshi.adapter(QuranJsonRoot::class.java)
            val root = adapter.fromJson(jsonText) ?: return emptyMap()
            val result = LinkedHashMap<Int, List<Verse>>(root.surahs.size)
            for (surah in root.surahs) {
                result[surah.n] = surah.v.map { v ->
                    Verse(
                        number = v.n,
                        textArabic = v.a,
                        textUrdu = v.u,
                        globalNumber = v.g
                    )
                }
            }
            return result
        }
    }
}
