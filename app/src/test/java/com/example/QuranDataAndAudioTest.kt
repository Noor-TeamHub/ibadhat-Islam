package com.example

import com.example.data.NoorStaticData
import com.example.data.QuranAudioCatalog
import com.example.data.QuranRepository
import com.example.service.QuranAudioPlayer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class QuranDataAndAudioTest {

    private fun locateQuranAsset(): File {
        val candidates = listOf(
            File("src/main/assets/quran_complete.json"),
            File("app/src/main/assets/quran_complete.json")
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Could not locate quran_complete.json from ${File(".").absolutePath}")
    }

    @Test
    fun surahs_list_contains_all_114_surahs_summing_to_6236_ayahs() {
        val surahs = NoorStaticData.surahsList
        assertEquals(114, surahs.size)
        for (i in 1..114) {
            val s = surahs[i - 1]
            assertEquals("Surah number mismatch at index $i", i, s.number)
            assertTrue("Arabic name missing for Surah $i", s.nameArabic.isNotBlank())
            assertTrue("Urdu name missing for Surah $i", s.nameUrdu.isNotBlank())
            assertTrue("English name missing for Surah $i", s.nameEnglish.isNotBlank())
            assertTrue("Verse count must be positive for Surah $i", s.verseCount > 0)
        }
        assertEquals(6236, surahs.sumOf { it.verseCount })
    }

    @Test
    fun complete_quran_json_contains_all_114_surahs_and_6236_sequential_ayahs() {
        val jsonText = locateQuranAsset().readText(Charsets.UTF_8)
        val parsed = QuranRepository.parseCompleteQuranJson(jsonText)

        assertEquals(114, parsed.size)
        var totalVerses = 0
        var expectedGlobal = 1

        for (header in NoorStaticData.surahsList) {
            val verses = parsed[header.number]
            assertNotNull("Missing Surah ${header.number}", verses)
            verses!!
            assertEquals(
                "Ayah count mismatch for Surah ${header.number} (${header.nameEnglish})",
                header.verseCount,
                verses.size
            )
            for (idx in verses.indices) {
                val verse = verses[idx]
                val expectedAyahNum = idx + 1
                assertEquals("Ayah numbering out of order in Surah ${header.number}", expectedAyahNum, verse.number)
                assertEquals("Global ayah mismatch at ${header.number}:$expectedAyahNum", expectedGlobal, verse.globalNumber)
                assertEquals(
                    "Catalog global ayah helper mismatch at ${header.number}:$expectedAyahNum",
                    expectedGlobal,
                    QuranAudioCatalog.getGlobalAyahNumber(header.number, expectedAyahNum)
                )
                assertTrue("Empty Arabic text at ${header.number}:$expectedAyahNum", verse.textArabic.isNotBlank())
                assertTrue("Empty Urdu text at ${header.number}:$expectedAyahNum", verse.textUrdu.isNotBlank())

                expectedGlobal++
                totalVerses++
            }
        }
        assertEquals(6236, totalVerses)

        // Spot checks: Surah 1 Ayah 1 is Bismillah; Surah 2 Ayah 1 starts cleanly with Alif-Lam-Meem; Surah 9 Ayah 1 has no Bismillah prefix
        assertTrue(parsed[1]!![0].textArabic.contains("بِسْمِ"))
        assertFalse(parsed[2]!![0].textArabic.startsWith("بِسْمِ"))
        assertFalse(parsed[9]!![0].textArabic.startsWith("بِسْمِ"))
        assertFalse(parsed[114]!![0].textArabic.startsWith("بِسْمِ"))
        assertEquals(6, parsed[114]!!.size)
    }

    @Test
    fun qari_audio_url_builders_cover_all_reciters_and_format_duration() {
        assertTrue(QuranAudioCatalog.reciters.size >= 5)
        for (reciter in QuranAudioCatalog.reciters) {
            val url1 = QuranAudioCatalog.buildPrimaryAyahUrl(reciter, 1, 1)
            val url2 = QuranAudioCatalog.buildPrimaryAyahUrl(reciter, 2, 286)
            val urlLast = QuranAudioCatalog.buildPrimaryAyahUrl(reciter, 114, 6)

            assertTrue(url1.startsWith("https://") && url1.endsWith("/001001.mp3"))
            assertTrue(url2.startsWith("https://") && url2.endsWith("/002286.mp3"))
            assertTrue(urlLast.startsWith("https://") && urlLast.endsWith("/114006.mp3"))
        }

        assertEquals(
            "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6236.mp3",
            QuranAudioCatalog.buildFallbackAyahUrl(QuranAudioCatalog.findById("alafasy"), 114, 6)
        )
        assertEquals("00:00", QuranAudioPlayer.formatDuration(0L))
        assertEquals("01:05", QuranAudioPlayer.formatDuration(65_000L))
    }
}
