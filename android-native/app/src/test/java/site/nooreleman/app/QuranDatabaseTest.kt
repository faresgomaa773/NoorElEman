package site.nooreleman.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.data.QuranDatabase
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * حراسة قاعدة بيانات القرآن المحلية: الأعداد الثابتة، والترتيب، وأول آية،
 * وبداية الأجزاء. أي انحراف في المولّد بيكسّر الاختبار ده.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class QuranDatabaseTest {

    private lateinit var db: QuranDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = QuranDatabase.open(context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun shipsAll114SurahsInOrder() {
        val surahs = db.surahs()
        assertEquals(114, surahs.size)
        assertEquals((1..114).toList(), surahs.map { it.number })
        assertEquals("الفاتحة", surahs.first().name)
        assertEquals("الناس", surahs.last().name)
    }

    @Test
    fun ships6236Ayahs() {
        assertEquals(6236, db.ayahCount())
    }

    @Test
    fun firstSurahHasSevenAyahsAndOpensWithBasmala() {
        val ayahs = db.ayahs(1)
        assertEquals(7, ayahs.size)
        assertTrue(ayahs.first().text.contains("بِسْمِ"))
        assertEquals((1..7).toList(), ayahs.map { it.numberInSurah })
    }

    @Test
    fun ayahCountsMatchTheSurahMetadata() {
        db.surahs().forEach { surah ->
            assertEquals("سورة ${surah.number}", surah.ayahCount, db.ayahs(surah.number).size)
        }
    }

    @Test
    fun shipsThirtyJuzWithKnownStarts() {
        val juz = db.juz()
        assertEquals(30, juz.size)
        assertEquals(1, juz.first().number)
        assertEquals(1, juz.first().startSurah)
        assertEquals(1, juz.first().startAyah)
        assertEquals(148, juz.first().ayahCount)
        assertEquals(2, juz[1].number)
        assertEquals(2, juz[1].startSurah)
        assertEquals(142, juz[1].startAyah)
        assertEquals(30, juz.last().number)
    }

    @Test
    fun surahLookupReturnsNullForUnknownNumber() {
        assertNotNull(db.surah(2))
        assertEquals("البقرة", db.surah(2)?.name)
        assertEquals(286, db.surah(2)?.ayahCount)
        assertEquals(null, db.surah(115))
    }

    @Test
    fun everyAyahCarriesJuzAndPage() {
        db.ayahs(2).forEach { ayah ->
            assertTrue("juz ${ayah.surah}:${ayah.numberInSurah}", ayah.juz in 1..30)
            assertTrue("page ${ayah.surah}:${ayah.numberInSurah}", ayah.page in 1..604)
            assertTrue(ayah.text.isNotBlank())
        }
    }

    /**
     * الفهرس والأجزاء بيتحملوا مع بعض في نفس الشاشة، فبيحصل أكتر من فتح
     * للقاعدة في نفس اللحظة وأول نسخ للـassets لسه ما خلصش. الاختبار ده
     * بيفتح 8 مرات متوازية من غير أي تحمية، وكلها لازم ترجع 114 سورة.
     */
    @Test
    fun parallelOpensDoNotRaceOnTheFirstCopy() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getDatabasePath("quran-mushaf-v2.db").delete()
        val pool = Executors.newFixedThreadPool(8)
        try {
            val tasks = (1..8).map {
                pool.submit(Callable { QuranDatabase.open(context).use { db -> db.surahs().size } })
            }
            tasks.forEach { task ->
                assertEquals(114, task.get(60, TimeUnit.SECONDS))
            }
        } finally {
            pool.shutdownNow()
        }
    }

    /**
     * نفس اللحظة اللي الملف فيها بيتنسخ من الـassets، فيه قراءات بتبدأ.
     * أي واحد منهم لازم يلاقي قاعدة كاملة، مش ملف نصه.
     */
    @Test
    fun readsWhileTheFirstCopyIsInFlightAreSafe() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getDatabasePath("quran-mushaf-v2.db").delete()
        val pool = Executors.newFixedThreadPool(9)
        try {
            val copier = pool.submit(Callable { QuranDatabase.open(context).use { it.ayahCount() } })
            val readers = (1..8).map { index ->
                pool.submit(Callable { QuranDatabase.open(context).use { it.surah(index + 1)?.number ?: -1 } })
            }
            assertEquals(6236, copier.get(60, TimeUnit.SECONDS))
            readers.forEachIndexed { index, task ->
                assertEquals(index + 2, task.get(60, TimeUnit.SECONDS))
            }
        } finally {
            pool.shutdownNow()
        }
    }

    @Test
    fun searchingFindsAyahsAcrossTheWholeQuran() {
        val hits = db.search("الرحمن")
        // البحث بيرجع أول ٥٠ نتيجة بالتصميم، مش كل القرآن.
        assertEquals(QuranDatabase.DEFAULT_SEARCH_LIMIT, hits.size)
        assertEquals(1, hits.first().surah)
        assertEquals(1, hits.first().numberInSurah)
        assertEquals("الفاتحة", hits.first().surahName)
        assertEquals(1, hits.first().juz)
        assertTrue(hits.first().text.isNotBlank())
    }

    @Test
    fun theBasmalaIsFoundInTheFirstThreeSurahs() {
        val hits = db.search("بسم الله الرحمن الرحيم")
        assertEquals(listOf(1, 2, 3), hits.take(3).map { it.surah })
    }

    @Test
    fun theSearchIgnoresTheDiacritics() {
        // نفس الكلمة بالتشكيل ومن غيره لازم ترجع نفس النتايج بالظبط.
        val withHarakat = db.search("الرَّحْمَٰنِ").map { it.surah to it.numberInSurah }
        val withoutHarakat = db.search("الرحمن").map { it.surah to it.numberInSurah }
        assertTrue(withHarakat.isNotEmpty())
        assertEquals(withHarakat, withoutHarakat)
    }

    @Test
    fun anEmptySearchReturnsNothing() {
        assertTrue(db.search("").isEmpty())
        assertTrue(db.search("   ").isEmpty())
    }

    @Test
    fun theSearchRespectsTheLimit() {
        assertEquals(5, db.search("الرحمن", limit = 5).size)
    }

    @Test
    fun aWordThatDoesNotExistReturnsNothing() {
        assertTrue(db.search("زقزاق بنقنق").isEmpty())
    }

    @Test
    fun aSingleAyahIsReadByItsNumber() {
        val ayah = db.ayah(1, 1)
        assertNotNull(ayah)
        assertEquals(1, ayah?.surah)
        assertEquals(1, ayah?.numberInSurah)
        assertTrue(ayah?.text?.isNotBlank() == true)
        assertEquals(1, ayah?.juz)
    }

    @Test
    fun anAyahThatDoesNotExistIsNull() {
        assertEquals(null, db.ayah(1, 99))
        assertEquals(null, db.ayah(115, 1))
    }

    @Test
    fun theGlobalAyahNumberCountsFromTheStartOfTheBook() {
        assertEquals(1, db.globalAyahNumber(1, 1))
        assertEquals(7, db.globalAyahNumber(1, 7))
        assertEquals(8, db.globalAyahNumber(2, 1))
        assertEquals(6236, db.globalAyahNumber(114, 6))
    }

    @Test
    fun theLooseColumnFindsTheUthmaniSpelling() {
        // «الصلاة» مش موجودة حرفيًا في الرسم العثماني (مكتوبة «الصلوة»).
        assertTrue(db.search("الصلاة").isEmpty())
        assertEquals(62, db.searchLoose("الصلاة", limit = 500).size)
        assertEquals(79, db.searchLoose("صلاة", limit = 500).size)
        assertEquals(29, db.searchLoose("الزكاة", limit = 500).size)
        assertEquals(73, db.searchLoose("إبراهيم", limit = 500).size)
    }

    @Test
    fun aShortQueryNeverUsesTheLooseColumn() {
        assertTrue(db.searchLoose("موسى").isEmpty())
        assertTrue(db.searchLoose("دم").isEmpty())
    }
}
