package site.nooreleman.app

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import site.nooreleman.app.offline.AudioFetcher
import site.nooreleman.app.offline.AyahStore
import site.nooreleman.app.offline.DownloadError
import site.nooreleman.app.offline.DownloadItem
import site.nooreleman.app.offline.DownloadManager
import site.nooreleman.app.offline.DownloadPlanner
import site.nooreleman.app.offline.DownloadStatus
import site.nooreleman.app.offline.DownloadUnit
import site.nooreleman.app.offline.SurahSpan
import java.io.File

/**
 * التحميل للأوفلاين على الـJVM: القرص حقيقي (مجلد مؤقت)، والتنزيل نفسه
 * بديل مزيّف، فالاختبار بيتحكم في الشبكة والمساحة والتوقيت بدقة.
 *
 * الحالات اللي الفحص اليدوي مش هيلاقيها كلها بتتجرّب هنا: التخزين خلص،
 * التحميل اتقطع في النص، التطبيق اتقفل وسبق ملف ناقص، وإلغاء من المستخدم.
 */
class DownloadManagerTest {

    @get:Rule
    val temp = TemporaryFolder()

    private val unit = DownloadUnit.Surah(2)

    private fun items(count: Int = 5): List<DownloadItem> =
        DownloadPlanner.forSurah(SurahSpan(surah = 2, ayahCount = count, globalStart = 8), "ar.husary")

    private fun store(): AyahStore = AyahStore(temp.newFolder("audio"), "ar.husary")

    private fun okFetcher(bytes: Long = 1_000L) = AudioFetcher { _, target ->
        target.writeBytes(ByteArray(bytes.toInt()))
        bytes
    }

    @Test
    fun downloadsEveryAyahAndSaysItIsDone() = runBlocking {
        val store = store()
        val manager = DownloadManager(store, okFetcher())
        val list = items(5)

        val result = manager.download(unit, list)

        assertEquals(DownloadStatus.Done, result.status)
        assertEquals(5, result.completed)
        assertEquals(5, result.total)
        assertTrue(manager.isComplete(list))
        assertEquals(5 * 1_000L, manager.bytesOnDisk(list))
    }

    @Test
    fun resumesWithoutDownloadingWhatIsAlreadyThere() = runBlocking {
        val store = store()
        val list = items(4)
        // آيتين نزلوا في محاولة سابقة.
        list.take(2).forEach { item ->
            store.file(item).apply { parentFile?.mkdirs() }.writeBytes(ByteArray(1_000))
        }
        var calls = 0
        val manager = DownloadManager(store, AudioFetcher { _, target ->
            calls += 1
            target.writeBytes(ByteArray(1_000))
            1_000L
        })

        val result = manager.download(unit, list)

        assertEquals(DownloadStatus.Done, result.status)
        assertEquals(2, calls)
        assertTrue(manager.isComplete(list))
    }

    @Test
    fun aBrokenDownloadLeavesTheFinishedFilesAndNoHalfFile() = runBlocking {
        val store = store()
        val list = items(4)
        var calls = 0
        val manager = DownloadManager(store, AudioFetcher { _, target ->
            calls += 1
            if (calls == 3) {
                target.writeBytes(ByteArray(500)) // نص الملف
                throw java.io.IOException("انقطع الاتصال")
            }
            target.writeBytes(ByteArray(1_000))
            1_000L
        })

        val result = manager.download(unit, list)

        assertEquals(DownloadStatus.Failed, result.status)
        assertTrue(result.error is DownloadError.Network)
        assertEquals(2, result.completed)
        assertTrue(store.has(list[0]) && store.has(list[1]))
        assertFalse(store.has(list[2]))
        // مفيش ملف نصّه ناقص على القرص، لا بالاسم النهائي ولا `.part`.
        assertFalse(store.partFile(list[2]).exists())
        assertEquals(2, store.count())
    }

    @Test
    fun aLeftoverPartFileFromAKilledAppIsThrownAwayAndTheAyahIsRedownloaded() = runBlocking {
        val store = store()
        val list = items(3)
        // تطبيق اتقفل في نص تنزيل الآية التانية.
        store.partFile(list[1]).apply { parentFile?.mkdirs() }.writeBytes(ByteArray(700))
        assertTrue(store.partFile(list[1]).exists())

        val manager = DownloadManager(store, okFetcher())
        val result = manager.download(unit, list)

        assertEquals(DownloadStatus.Done, result.status)
        assertTrue(manager.isComplete(list))
        assertFalse(store.partFile(list[1]).exists())
    }

    @Test
    fun aFullDiskStopsWithAClearReasonAndKeepsWhatWasDownloaded() = runBlocking {
        val store = store()
        val list = items(3)
        var downloads = 0
        // مساحة كافية للملف الأول بس.
        val manager = DownloadManager(
            store = store,
            fetcher = AudioFetcher { _, target ->
                downloads += 1
                target.writeBytes(ByteArray(1_000))
                1_000L
            },
            spaceAvailable = { if (downloads >= 1) 1_000L else Long.MAX_VALUE },
        )

        val result = manager.download(unit, list)

        assertEquals(DownloadStatus.Failed, result.status)
        val error = result.error as DownloadError.NoSpace
        assertEquals(DownloadPlanner.AVERAGE_AYAH_BYTES + DownloadPlanner.SPACE_MARGIN_BYTES, error.needed)
        assertEquals(1_000L, error.available)
        assertEquals(1, result.completed)
        assertTrue(store.has(list[0]))
        assertEquals(1, store.count())
    }

    @Test
    fun cancellingStopsTheRestAndKeepsTheFinishedFiles() = runBlocking {
        val store = store()
        val list = items(4)
        lateinit var manager: DownloadManager
        var calls = 0
        manager = DownloadManager(store, AudioFetcher { _, target ->
            calls += 1
            target.writeBytes(ByteArray(1_000))
            if (calls == 2) manager.cancel(unit)
            1_000L
        })

        val result = manager.download(unit, list)

        assertEquals(DownloadStatus.Cancelled, result.status)
        assertEquals(2, calls)
        assertEquals(2, store.count())
    }

    @Test
    fun deletingFreesTheSpaceItReported() = runBlocking {
        val store = store()
        val manager = DownloadManager(store, okFetcher())
        val list = items(3)
        manager.download(unit, list)
        val before = manager.bytesOnDisk(list)
        assertEquals(3_000L, before)

        val freed = manager.delete(list)

        assertEquals(3_000L, freed)
        assertEquals(0L, manager.bytesOnDisk(list))
        assertEquals(0, store.count())
        assertFalse(manager.isComplete(list))
    }

    @Test
    fun twoUnitsAtTheSameTimeDoNotTripOverEachOther() = runBlocking {
        val store = store()
        val manager = DownloadManager(store, okFetcher(bytes = 500))
        val surah = items(4)
        val juz = DownloadPlanner.forJuz(
            juzNumber = 1,
            startSurah = 1,
            startAyah = 1,
            ayahCount = 10,
            spans = listOf(SurahSpan(1, 7, 1), SurahSpan(2, 286, 8)),
            reciterId = "ar.husary",
        )

        val results = listOf(
            async { manager.download(DownloadUnit.Surah(2), surah) },
            async { manager.download(DownloadUnit.Juz(1), juz) },
        ).awaitAll()

        assertEquals(listOf(DownloadStatus.Done, DownloadStatus.Done), results.map { it.status })
        assertTrue(manager.isComplete(surah))
        assertTrue(manager.isComplete(juz))
        // السورة والجزء بيتشاركوا في آيات (٢:١..٢:٣)، فالملف بيتنزّل مرة واحدة
        // ومحدش بيكتب على التاني — ده بالظبط اللي بنتأكد منه.
        val distinct = (surah + juz).map { it.globalAyahNumber }.distinct().size
        assertEquals(11, distinct)
        assertEquals(distinct, store.count())
    }

    @Test
    fun aFileThatWritesNothingCountsAsCorruptNotDone() = runBlocking {
        val store = store()
        val list = items(2)
        val manager = DownloadManager(store, AudioFetcher { _, _ -> 0L })

        val result = manager.download(unit, list)

        assertEquals(DownloadStatus.Failed, result.status)
        assertTrue(result.error is DownloadError.Corrupt)
        assertEquals(0, store.count())
    }
}
