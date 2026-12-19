package site.nooreleman.app

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.data.QuranDatabase
import site.nooreleman.app.ui.mushaf.MushafRow
import site.nooreleman.app.ui.mushaf.mushafPageRows
import site.nooreleman.app.ui.mushaf.pageWords

/**
 * صفوف الصفحة: السطر الفاضي في `page_lines` هو عنوان سورة، وأول سورة في
 * الصفحة اسمها في شريط الصفحة فوق فمش بتتكرر كصف.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MushafPageRowsTest {

    private val db: QuranDatabase by lazy {
        QuranDatabase.open(ApplicationProvider.getApplicationContext())
    }

    private fun rowsOf(page: Int): List<MushafRow> {
        val words = db.pageWords(page)
        return mushafPageRows(words, words.firstOrNull()?.surah ?: 0)
    }

    @Test
    fun theFirstSurahIsNotRepeatedAsAHeaderRow() {
        // صفحة ٥٠: سورة آل عمران بتبدأ في أول الصفحة، فالسطر ١ عنوانها في
        // البيانات — ومكانها شريط الصفحة، مش صف جوه النص.
        val rows = rowsOf(50)
        assertTrue("صفحة ٥٠ فيها صف عنوان لسورة أولى في الصفحة", rows.none { it is MushafRow.SurahHeader })
        assertEquals("سطور كلمات صفحة ٥٠", 14, rows.count { it is MushafRow.Words })
    }

    @Test
    fun aSurahStartingMidPageGetsItsOwnHeaderRow() {
        // صفحة ١٠٦: النساء بتخلص والمائدة بتبدأ في نفس الصفحة.
        val rows = rowsOf(106)
        val headers = rows.filterIsInstance<MushafRow.SurahHeader>().map { it.surah }
        assertEquals("أشرطة السور في صفحة ١٠٦", listOf(5), headers)
    }

    @Test
    fun theLastPageShowsAllThreeSurahHeaders() {
        // صفحة ٦٠٤: الإخلاص والفلق والناس.
        val rows = rowsOf(604)
        val headers = rows.filterIsInstance<MushafRow.SurahHeader>().map { it.surah }
        assertEquals("أشرطة السور في صفحة ٦٠٤", listOf(113, 114), headers)
    }

    @Test
    fun everySurahStartMidPageHasAHeaderOnItsPage() {
        val missing = mutableListOf<String>()
        var checked = 0
        for (page in 1..604) {
            val words = db.pageWords(page)
            if (words.isEmpty()) continue
            val firstSurah = words.first().surah
            val surahs = words.map { it.surah }.distinct()
            val rows = mushafPageRows(words, firstSurah)
            val headers = rows.filterIsInstance<MushafRow.SurahHeader>().map { it.surah }
            for (surah in surahs) {
                if (surah == firstSurah) continue
                checked += 1
                if (surah !in headers) missing += "صفحة $page: سورة $surah"
            }
            // مفيش صف فاضي: كل صف إما كلمات أو عنوان سورة.
            assertEquals("صفوف صفحة $page", rows.size, rows.count { it is MushafRow.Words || it is MushafRow.SurahHeader })
            assertTrue("صفوف صفحة $page أكتر من ١٥", rows.size <= 15)
        }
        assertTrue("سور بتبدأ في وسط صفحات: $checked", checked >= 54)
        assertTrue("سور بتبدأ في وسط صفحة وملهاش شريط: ${missing.take(8)}", missing.isEmpty())
    }
}
