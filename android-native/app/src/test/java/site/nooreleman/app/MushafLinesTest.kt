package site.nooreleman.app

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.data.QuranDatabase
import site.nooreleman.app.ui.mushaf.pageWords

/**
 * جدول تخطيط الصفحات (`page_lines`) اللي اتبني من بيانات MIT.
 *
 * الاختبار ده بيحرس المطابقة: لو القاعدة اتولّدت تاني وقاعدة البسملة أو
 * «بَعْدَ مَا» اتكسرت، الأرقام دي هتختلف.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MushafLinesTest {

    private fun db() = QuranDatabase.open(ApplicationProvider.getApplicationContext())

    @Test
    fun renderedPageModelPreservesEveryVerseCharacter() {
        db().use { db ->
            val canon = db.surahs().flatMap { db.ayahs(it.number) }
            var verse = 0
            var basmalas = 0
            for (page in 1..604) {
                val words = db.pageWords(page)
                assertTrue("No renderable text on page $page", words.isNotEmpty())
                for (opening in words.filter { it.isOpeningBasmala }) {
                    assertEquals("Basmala must have its own line on page $page", 1, words.count { it.line == opening.line })
                    basmalas++
                }
                var start = 0
                while (start < words.size) {
                    val first = words[start]
                    val key = first.surah to first.ayah
                    var end = start + 1
                    while (end < words.size && words[end].surah == first.surah && words[end].ayah == first.ayah) end++
                    val rendered = words.subList(start, end)
                    start = end
                    val original = canon[verse++]
                    assertEquals("Wrong ayah order on page $page", original.surah to original.numberInSurah, key)
                    val expected = if (key == (1 to 1)) original.text.removePrefix("\uFEFF") else original.text
                    val actual = rendered.joinToString(" ") { it.text }
                    val at = (0 until minOf(actual.length, expected.length)).firstOrNull { actual[it] != expected[it] }
                        ?: minOf(actual.length, expected.length)
                    assertTrue(
                        "Page $page ayah ${key.first}:${key.second} char ${at + 1}, expected " +
                            "${expected.getOrNull(at)?.code}, got ${actual.getOrNull(at)?.code}",
                        expected == actual,
                    )
                }
            }
            assertEquals(canon.size, verse)
            assertEquals(112, basmalas)
        }
    }

    @Test
    fun aLineSharedByTwoAyahsDoesNotInterleaveTheirWords() {
        db().use { db ->
            val expected = listOf(3 to 1, 3 to 2, 4 to 1, 4 to 2, 4 to 3)
            assertEquals(expected, db.wordsOnPage(1).filter { it.line == 4 }.map { it.ayah to it.position })
            assertEquals(expected, db.wordsOnLine(1, 4).map { it.second to it.third })
        }
    }

    @Test
    fun everyAyahHasAPlaceOnAPage() {
        db().use { database ->
            assertEquals(6236, database.pageLineAyahCount())
            assertEquals(77557, database.pageLineCount())
            assertEquals(604, database.pageLinePageCount())
        }
    }

    @Test
    fun pageOneHundredIsFifteenLines() {
        db().use { database ->
            assertEquals(15, database.linesOnPage(100))
            assertEquals(100, database.pageOf(4, 135))
        }
    }

    @Test
    fun anAyahThatSpansSeveralLinesIsStillOnePlace() {
        db().use { database ->
            // النساء ١٣٥ على أربع سطور في صفحة ١٠٠، وكلها نفس الصفحة.
            val lines = database.linesOf(4, 135)
            assertEquals(listOf(1, 2, 3, 4), lines)
        }
    }

    @Test
    fun everyLayoutRowCarriesItsOwnWord() {
        db().use { database ->
            assertEquals(0, database.pageLineEmptyWordCount())
            assertEquals(77557, database.pageLineCount())
        }
    }

    @Test
    fun theFirstAyahOfAlBaqarahStartsWithItsOwnWordNotTheBasmala() {
        db().use { database ->
            // البسملة جوّه نصّنا في أول كل سورة، والتخطيط ما بيحسبهاش. الاعتماد
            // على تقسيم النصّ وقت العرض كان بيعرض «بِسْمِ» مكان «الٓمٓ».
            val words = database.wordsOnPage(2).filter { it.surah == 2 && it.ayah == 1 && it.position > 0 }
            assertEquals(listOf("الٓمٓ"), words.map { it.word })
        }
    }

    @Test
    fun everyPageIsBetweenOneAndSixHundredAndFour() {
        db().use { database ->
            assertTrue(database.pageLinePageCount() == 604)
            assertEquals(1, database.firstPage())
            assertEquals(604, database.lastPage())
        }
    }
}
