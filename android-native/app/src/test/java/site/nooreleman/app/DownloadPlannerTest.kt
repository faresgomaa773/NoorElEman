package site.nooreleman.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import site.nooreleman.app.offline.AyahStore
import site.nooreleman.app.offline.DownloadPlanner
import site.nooreleman.app.offline.DownloadUnit
import site.nooreleman.app.offline.SurahSpan
import java.io.File

/**
 * تخطيط التحميل وحساب المساحة: سورة كاملة، وجزء بيمتد على أكتر من سورة.
 */
class DownloadPlannerTest {

    private val spans = listOf(
        SurahSpan(surah = 1, ayahCount = 7, globalStart = 1),
        SurahSpan(surah = 2, ayahCount = 286, globalStart = 8),
    )

    @Test
    fun aSurahPlansEveryAyahWithItsGlobalNumber() {
        val items = DownloadPlanner.forSurah(SurahSpan(2, 3, 8), "ar.husary")

        assertEquals(3, items.size)
        assertEquals(listOf(8, 9, 10), items.map { it.globalAyahNumber })
        assertEquals(listOf(1, 2, 3), items.map { it.ayah })
        assertTrue(items.all { it.url.endsWith("/8.mp3") || it.url.contains("/quran/audio/128/ar.husary/") })
        assertEquals("https://cdn.islamic.network/quran/audio/128/ar.husary/8.mp3", items.first().url)
    }

    @Test
    fun aSurahWithNoAyahsPlansNothing() {
        assertEquals(0, DownloadPlanner.forSurah(SurahSpan(2, 0, 8), "ar.husary").size)
    }

    @Test
    fun aJuzThatSpansTwoSurahsIsOrderedCorrectly() {
        // الجزء الأول: ٧ آيات الفاتحة + ١٤١ من البقرة = ١٤٨.
        val items = DownloadPlanner.forJuz(
            juzNumber = 1,
            startSurah = 1,
            startAyah = 1,
            ayahCount = 148,
            spans = spans,
            reciterId = "ar.husary",
        )

        assertEquals(148, items.size)
        assertEquals(1 to 1, items.first().surah to items.first().ayah)
        assertEquals(1, items.first().globalAyahNumber)
        assertEquals(2 to 1, items[7].surah to items[7].ayah)
        assertEquals(8, items[7].globalAyahNumber)
        assertEquals(2 to 141, items.last().surah to items.last().ayah)
        assertEquals(148, items.last().globalAyahNumber)
        // مفيش تكرار ولا فجوة في الترقيم.
        assertEquals(148, items.map { it.globalAyahNumber }.distinct().size)
    }

    @Test
    fun aJuzWithAMissingSurahPlanIsRejected() {
        // السورة ٣ مش في جدول السور اللي معانا: التخطيط بيرفض بدل ما يخمّن.
        val items = DownloadPlanner.forJuz(3, startSurah = 3, startAyah = 1, ayahCount = 5, spans = spans, reciterId = "ar.husary")
        assertEquals(0, items.size)
    }

    @Test
    fun theEstimateIsTheAverageTimesTheCount() {
        assertEquals(2_000_000L, DownloadPlanner.estimateBytes(5, averageAyahBytes = 400_000))
        assertEquals(0L, DownloadPlanner.estimateBytes(0))
        assertTrue(DownloadPlanner.SPACE_MARGIN_BYTES > 0)
    }

    @Test
    fun theFileIsNamedAfterTheGlobalAyahNumber() {
        val item = DownloadPlanner.forSurah(SurahSpan(2, 1, 8), "ar.husary").first()
        assertEquals("8.mp3", DownloadPlanner.fileName(item))
    }

    @Test
    fun unitKeysAreStable() {
        assertEquals("surah:2", DownloadUnit.Surah(2).key)
        assertEquals("juz:30", DownloadUnit.Juz(30).key)
    }

    @Test
    fun theStoreKeepsOnlyWholeFilesAndCleansLeftovers() {
        val root = File.createTempFile("store", "").apply { delete(); mkdirs() }
        val store = AyahStore(root)
        val items = DownloadPlanner.forSurah(SurahSpan(2, 3, 8), "ar.husary")

        store.file(items[0]).writeBytes(ByteArray(100))
        store.file(items[1]).writeBytes(ByteArray(200))
        store.partFile(items[2]).writeBytes(ByteArray(50))

        assertEquals(2, store.count())
        assertEquals(300L, store.sizeBytes())
        assertTrue(store.has(items[0]))
        assertEquals(1, store.clearPartials())
        assertEquals(0, store.clearPartials())

        assertEquals(300L, store.delete(items))
        assertEquals(0, store.count())
        root.deleteRecursively()
    }
}
