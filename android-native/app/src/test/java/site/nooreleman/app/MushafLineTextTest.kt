package site.nooreleman.app

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.data.QuranDatabase
import site.nooreleman.app.ui.mushaf.MushafKashida
import site.nooreleman.app.ui.mushaf.MushafLineText
import site.nooreleman.app.ui.mushaf.mushafPageRows
import site.nooreleman.app.ui.mushaf.pageWords
import site.nooreleman.app.ui.theme.arabicDigits

/**
 * بوابتين على نص السطر المرسوم:
 *
 * ١) النص من المصدر: كلمات السطر من غير العلامات والأرقام اللي بنضيفها وقت
 *    الرسم بتساوي `ayahs.text` كود-بوينت بكود-بوينت.
 * ٢) الماركر من العدّ: عدد U+06DD في الصفحة = عدد الآيات اللي بتخلص فيها،
 *    وكل رقم جوّه العلامة = رقم الآية الحقيقي.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MushafLineTextTest {

    private val db: QuranDatabase by lazy {
        QuranDatabase.open(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun theMarkerGoesAfterTheLastWordOfTheAyahOnly() {
        val words = db.pageWords(112).ifEmpty { db.pageWords(1) }
        val built = MushafLineText.build(words, IntArray(words.size))
        assertEquals("عدد العلامات في صفحة", words.count { it.isAyahEnd }, built.markers)
        val stripped = built.textWithoutMarkers
        assertEquals("النص من غير العلامات لازم يكون كلمات السطر", words.joinToString(" ") { it.text }, stripped)
    }

    @Test
    fun theMarkerCarriesTheRealAyahNumber() {
        for (page in listOf(1, 2, 50, 100, 300, 604)) {
            val words = db.pageWords(page)
            val built = MushafLineText.build(words, IntArray(words.size))
            val expected = words.filter { it.isAyahEnd }.map { it.ayah }
            val found = Regex("\u06DD([\u0660-\u0669]+)").findAll(built.text).map { it.groupValues[1] }.toList()
            assertEquals("علامات صفحة $page", expected.size, found.size)
            assertEquals(
                "أرقام العلامات في صفحة $page",
                expected.map { arabicDigits(it.toString()) },
                found,
            )
        }
    }

    @Test
    fun everyPageTextMatchesTheSourceCodePointByCodePoint() {
        var pages = 0
        var markers = 0
        var ayahs = 0
        val problems = mutableListOf<String>()
        for (page in 1..604) {
            val words = db.pageWords(page)
            if (words.isEmpty()) continue
            pages += 1
            val rows = mushafPageRows(words, words.first().surah)
            val joined = LinkedHashMap<Pair<Int, Int>, StringBuilder>()
            var pageMarkers = 0
            for (row in rows) {
                if (row !is site.nooreleman.app.ui.mushaf.MushafRow.Words) continue
                val built = MushafLineText.build(row.words, IntArray(row.words.size))
                pageMarkers += built.markers
                row.words.forEach { word ->
                    val key = word.surah to word.ayah
                    val builder = joined.getOrPut(key) { StringBuilder() }
                    if (builder.isNotEmpty()) builder.append(' ')
                    builder.append(word.text)
                }
            }
            markers += pageMarkers
            val ending = words.count { it.isAyahEnd }
            if (pageMarkers != ending) problems += "صفحة $page: $pageMarkers علامة والمتوقع $ending"
            for ((key, builder) in joined) {
                ayahs += 1
                val source = db.ayah(key.first, key.second)?.text?.removePrefix("\uFEFF") ?: ""
                if (builder.toString() != source) problems += "صفحة $page آية ${key.first}:${key.second} مش مطابقة"
            }
        }
        assertEquals("صفحات اتفحصت", 604, pages)
        assertTrue("آيات اتفحصت: $ayahs", ayahs >= 6236)
        assertTrue("علامات: $markers", markers > 6000)
        assertTrue("مشاكل: ${problems.take(6)}", problems.isEmpty())
    }

    @Test
    fun kashidaNeverChangesTheWordsThemselves() {
        val words = db.pageWords(50).take(8)
        val counts = IntArray(words.size) { index -> if (index % 2 == 0) 3 else 0 }
        val built = MushafLineText.build(words, counts)
        assertEquals(
            "الكشيدة غيّرت نص الكلمات",
            words.joinToString(" ") { it.text },
            built.textWithoutMarkers.filter { it != MushafKashida.TATWEEL },
        )
        // الكلمات القصيرة زي «لَآ» ملهاش مواضع كشيدة كفاية، فالشرط إن فيه كشيدة
        // اتحطت فعلًا وإن الكلمات نفسها ما اتغيّرتش.
        assertTrue("الكشيدة ما اتحطتش", built.text.count { it == MushafKashida.TATWEEL } > 0)
    }
}
