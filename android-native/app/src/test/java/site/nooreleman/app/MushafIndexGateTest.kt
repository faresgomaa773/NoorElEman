package site.nooreleman.app

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.data.MushafIndex
import site.nooreleman.app.data.QuranDatabase

/**
 * بوابة فهرس صفحات المصحف.
 *
 * بتلف على **الـ٣٠ جزء والـ١١٤ سورة كلهم** — مش عينة — وبتتأكد إن كل رقم في
 * الفهرس بيفتح أول صفحة حقيقية من `page_lines`، وإن المدى ١–٦٠٤ كامل.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MushafIndexGateTest {

    private val db: QuranDatabase by lazy {
        QuranDatabase.open(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun everyPageFromOneToSixHundredAndFourExists() {
        val pages = db.pageNumbers()
        assertEquals("عدد الصفحات في page_lines", MushafIndex.LAST_PAGE, pages.size)
        assertEquals("أول صفحة", MushafIndex.FIRST_PAGE, pages.first())
        assertEquals("آخر صفحة", MushafIndex.LAST_PAGE, pages.last())
        assertEquals("الصفحات لازم تكون ١..٦٠٤ بلا فراغات", (1..604).toList(), pages)
    }

    @Test
    fun everySurahOpensItsRealFirstPage() {
        val pages = MushafIndex.surahPages(db)
        assertEquals("عدد السور", MushafIndex.SURAH_COUNT, pages.size)
        assertEquals("مفاتيح السور", (1..114).toSet(), pages.keys)

        // مصدرين مستقلين: MIN(page) من page_lines، و MIN(page) من ayahs.page
        val fromAyahs = db.firstPageOfSurahFromAyahs()
        for ((surah, page) in pages) {
            assertTrue("سورة $surah على صفحة $page بره المدى", MushafIndex.isValidPage(page))
            assertTrue("صفحة سورة $surah ($page) مفيهاش سطور ليها", db.pageHasSurah(page, surah))
            assertEquals("سورة $surah: page_lines و ayahs.page مش متفقين", fromAyahs[surah], page)
        }
    }

    @Test
    fun everyJuzOpensItsRealFirstPage() {
        val pages = MushafIndex.juzPages(db)
        assertEquals("عدد الأجزاء", MushafIndex.JUZ_COUNT, pages.size)
        assertEquals("مفاتيح الأجزاء", (1..30).toSet(), pages.keys)
        for ((juz, page) in pages) {
            assertTrue("جزء $juz على صفحة $page بره المدى", MushafIndex.isValidPage(page))
            assertTrue("جزء $juz لازم يبدأ في صفحة فيها سطور", db.linesOnPage(page) > 0)
        }
    }

    @Test
    fun juzStartAyahAgreesWithPageLines() {
        // مصدرين مستقلين: start_surah/start_ayah في جدول juz، وأول صفحة من page_lines
        val fromPageLines = MushafIndex.juzPages(db)
        for (juz in db.juz()) {
            val pageFromStart = db.pageOf(juz.startSurah, juz.startAyah)
            assertTrue("جزء ${juz.number}: صفحة البداية مش موجودة في page_lines", pageFromStart > 0)
            assertEquals(
                "جزء ${juz.number}: start_surah/start_ayah بيفتحوا صفحة غير اللي في page_lines",
                pageFromStart,
                fromPageLines[juz.number],
            )
        }
    }

    @Test
    fun knownAnchorsMatchTheMadaniMushaf() {
        val surahs = MushafIndex.surahPages(db)
        assertEquals("الفاتحة", 1, surahs[1])
        assertEquals("البقرة", 2, surahs[2])
        assertEquals("آل عمران", 50, surahs[3])
        assertEquals("الناس", 604, surahs[114])
        val juz = MushafIndex.juzPages(db)
        assertEquals("الجزء الأول", 1, juz[1])
        assertEquals("الجزء الأخير", 582, juz[30])
    }

    @Test
    fun pageInputAcceptsArabicDigitsAndRejectsOutOfRange() {
        assertEquals(1, MushafIndex.parsePage("١"))
        assertEquals(604, MushafIndex.parsePage("٦٠٤"))
        assertEquals(50, MushafIndex.parsePage(" 50 "))
        assertNull("صفر بره المدى", MushafIndex.parsePage("0"))
        assertNull("٦٠٥ بره المدى", MushafIndex.parsePage("٦٠٥"))
        assertNull("نص مش رقم", MushafIndex.parsePage("صفحة"))
        assertNull("فاضي", MushafIndex.parsePage(""))
    }

    @Test
    fun lookupByNumberIsBounded() {
        assertNull("سورة ٠", MushafIndex.pageOfSurah(db, 0))
        assertNull("سورة ١١٥", MushafIndex.pageOfSurah(db, 115))
        assertNull("جزء ٠", MushafIndex.pageOfJuz(db, 0))
        assertNull("جزء ٣١", MushafIndex.pageOfJuz(db, 31))
        assertEquals(1, MushafIndex.pageOfSurah(db, 1))
        assertEquals(1, MushafIndex.pageOfJuz(db, 1))
    }
}
