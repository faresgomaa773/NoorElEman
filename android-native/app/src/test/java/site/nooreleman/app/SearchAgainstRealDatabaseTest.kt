package site.nooreleman.app

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.data.ArabicText
import site.nooreleman.app.data.QuranDatabase
import site.nooreleman.app.data.SearchHit

/**
 * البحث في القاعدة الحقيقية: كل نتيجة لازم يكون الاستعلام **موجود فعلًا**
 * في نصها، والعدد اللي بيوصل للشاشة لازم يطابق اللي في القاعدة.
 *
 * الرقم اللي بيتحرس هنا مقيس من `android-native/app/src/main/assets/quran.db`:
 * كلمة «الرحمن» موجودة في `ayahs.search_text` في ١٥٩ آية من ٦٢٣٦. منها ١١٣
 * المطابقة فيها جاية من **البسملة** بس (البسملة جزء من نص أول آية في كل
 * سورة)، و٤٦ في المتن نفسه. الرقمين متثبتين عشان لو التوليد اتغيّر يبان.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SearchAgainstRealDatabaseTest {

    private val query = "الرحمن"
    private val normalizedQuery = ArabicText.normalize(query)

    private fun db() = QuranDatabase.open(ApplicationProvider.getApplicationContext())

    private fun contains(hit: SearchHit): Boolean =
        ArabicText.normalize(hit.text).contains(normalizedQuery)

    @Test
    fun everyAyahResultActuallyContainsTheQuery() {
        db().use { database ->
            val hits = database.search(query, limit = 10_000)
            assertEquals("عدد آيات «الرحمن» في القاعدة اتغيّر", 159, hits.size)
            val notMatching = hits.filterNot { contains(it) }
            assertTrue(
                "نتايج مش فيها الاستعلام: " + notMatching.take(5).map { "${it.surah}:${it.numberInSurah}" },
                notMatching.isEmpty(),
            )
        }
    }

    @Test
    fun theScreenLimitCapsTheResultsAtFifty() {
        db().use { database ->
            val shown = database.search(query)
            assertEquals("الحد الافتراضي", 50, shown.size)
            assertTrue("كل المعروض لازم يطابق", shown.all { contains(it) })
            // أول نتيجة ١:١ — المطابقة جوّه البسملة.
            assertEquals(1, shown.first().surah)
            assertEquals(1, shown.first().numberInSurah)
        }
    }

    @Test
    fun aVerseWithoutTheWordIsNotAResult() {
        // ده بالظبط اللي كان بيبان في اللقطة غلط: البقرة ٢٥٥ مالهاش علاقة
        // بكلمة «الرحمن».
        db().use { database ->
            val hits = database.search(query, limit = 10_000)
            assertFalse(
                "٢:٢٥٥ ظهرت كنتيجة «الرحمن»",
                hits.any { it.surah == 2 && it.numberInSurah == 255 },
            )
        }
    }

    @Test
    fun mostHitsMatchThroughTheBasmalaOnly() {
        db().use { database ->
            val basmala = ArabicText.normalize("بسم الله الرحمن الرحيم")
            val hits = database.search(query, limit = 10_000)
            val onlyBasmala = hits.count { !ArabicText.normalize(it.text).replace(basmala, "").contains(normalizedQuery) }
            // مقيس: ١١٣ من ١٥٩ مطابقتهم من البسملة بس، و٤٦ في المتن.
            assertEquals("عدد المطابقات اللي من البسملة بس اتغيّر", 113, onlyBasmala)
            assertEquals("عدد المطابقات في المتن اتغيّر", 46, hits.size - onlyBasmala)
        }
    }

    @Test
    fun theLoaderRanksMatnMatchesBeforeBasmalaOnesAndLabelsThem() = kotlinx.coroutines.runBlocking {
        val page = site.nooreleman.app.data.SearchLoader.ayahs(
            ApplicationProvider.getApplicationContext(),
            query,
            limit = 50,
        )
        assertEquals("العدد الكلي", 159, page.total)
        assertEquals("حجم الصفحة", 50, page.results.size)
        val basmala = ArabicText.normalize("بسم الله الرحمن الرحيم")
        val flagged = page.results.filter { it.note == "المطابقة في البسملة" }
        val clean = page.results.filter { it.note == null }
        assertTrue("فيه نتايج متن", clean.isNotEmpty())
        assertTrue(
            "معلَّم مش من البسملة",
            flagged.all { !ArabicText.normalize(it.text).replace(basmala, "").contains(normalizedQuery) },
        )
        assertTrue(
            "غير معلَّم مطابقته من البسملة",
            clean.all { ArabicText.normalize(it.text).replace(basmala, "").contains(normalizedQuery) },
        )
        val firstFlagged = page.results.indexOfFirst { it.note != null }
        if (firstFlagged >= 0) {
            assertTrue("معلَّم قبل غير معلَّم", page.results.drop(firstFlagged).all { it.note != null })
        }
    }
}
