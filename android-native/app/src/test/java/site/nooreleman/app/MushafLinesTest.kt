package site.nooreleman.app

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.data.QuranDatabase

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
    fun everyAyahHasAPlaceOnAPage() {
        db().use { database ->
            assertEquals(6236, database.pageLineAyahCount())
            assertEquals(77445, database.pageLineCount())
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
            assertEquals(77445, database.pageLineCount())
        }
    }

    @Test
    fun theFirstAyahOfAlBaqarahStartsWithItsOwnWordNotTheBasmala() {
        db().use { database ->
            // البسملة جوّه نصّنا في أول كل سورة، والتخطيط ما بيحسبهاش. الاعتماد
            // على تقسيم النصّ وقت العرض كان بيعرض «بِسْمِ» مكان «الٓمٓ».
            val words = database.wordsOnPage(2).filter { it.surah == 2 && it.ayah == 1 }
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
