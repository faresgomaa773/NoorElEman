package site.nooreleman.app

import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.offline.AudioFetcher
import site.nooreleman.app.offline.AyahStore
import site.nooreleman.app.offline.DownloadManager
import site.nooreleman.app.offline.DownloadStatus
import site.nooreleman.app.offline.DownloadUnit
import site.nooreleman.app.offline.DownloadsRepository
import site.nooreleman.app.offline.JuzRow
import site.nooreleman.app.offline.OfflineAudio
import site.nooreleman.app.offline.SurahSpan

/**
 * الواجهة اللي الشاشة بتستخدمها: آيات الوحدة، الحجم، الحذف، والتشغيل من
 * القرص. الملفات في مجلد مؤقت والتنزيل بديل مزيّف.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DownloadsRepositoryTest {

    @get:Rule
    val temp = TemporaryFolder()

    private val spans = listOf(
        SurahSpan(1, 7, 1),
        SurahSpan(2, 286, 8),
    )

    private fun repository(fetcher: AudioFetcher = AudioFetcher { _, target ->
        target.writeBytes(ByteArray(1_000))
        1_000L
    }): DownloadsRepository {
        val store = AyahStore(temp.newFolder("audio"), "ar.husary")
        return DownloadsRepository(
            store = store,
            manager = DownloadManager(store, fetcher),
            reciterId = "ar.husary",
            spanOf = { number -> spans.firstOrNull { it.surah == number } },
            allSpans = { spans },
            juzRow = { number -> if (number == 1) JuzRow(1, 1, 1, 148) else null },
        )
    }

    @Test
    fun aSurahBecomesItsAyahs() {
        val items = repository().items(DownloadUnit.Surah(1))
        assertEquals(7, items.size)
        assertEquals(1, items.first().globalAyahNumber)
        assertEquals(7, items.last().globalAyahNumber)
    }

    @Test
    fun aJuzBecomesItsAyahsAcrossSurahs() {
        val items = repository().items(DownloadUnit.Juz(1))
        assertEquals(148, items.size)
        assertEquals(2, items[7].surah)
        assertEquals(148, items.last().globalAyahNumber)
    }

    @Test
    fun anUnknownUnitHasNoItemsAndCannotBeDownloaded() = runBlocking {
        val repo = repository()
        assertTrue(repo.items(DownloadUnit.Surah(50)).isEmpty())
        val result = repo.download(DownloadUnit.Juz(9))
        assertEquals(DownloadStatus.Done, result.status)
        assertEquals(0, result.total)
        assertFalse(repo.isComplete(DownloadUnit.Juz(9)))
    }

    @Test
    fun downloadingASurahMakesItPlayableFromDisk() = runBlocking {
        val repo = repository()
        val unit = DownloadUnit.Surah(1)
        assertNull(repo.localUri(1))

        val progress = repo.download(unit)

        assertEquals(DownloadStatus.Done, progress.status)
        assertEquals(7_000L, repo.bytes(unit))
        assertTrue(repo.isComplete(unit))
        assertEquals(7_000L, repo.totalBytes())
        val local = repo.localUri(1)
        assertNotNull(local)
        assertTrue(local!!.startsWith("file:"))
        assertEquals(7, repo.downloadedFiles())
    }

    @Test
    fun deletingASurahFreesItsSpaceAndItStopsBeingLocal() = runBlocking {
        val repo = repository()
        val unit = DownloadUnit.Surah(1)
        repo.download(unit)

        val freed = repo.delete(unit)

        assertEquals(7_000L, freed)
        assertEquals(0L, repo.totalBytes())
        assertFalse(repo.isComplete(unit))
        assertNull(repo.localUri(1))
    }

    @Test
    fun theEstimateIsReportedBeforeDownloading() {
        val repo = repository()
        assertEquals(148 * 400_000L, repo.estimatedBytes(DownloadUnit.Juz(1)))
        assertTrue(repo.freeBytes() > 0)
    }

    @Test
    fun theOfflineFolderIsUnderTheAppFilesDirectory() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val file = OfflineAudio.file(context, 42)
        assertTrue(file.absolutePath.contains("quran-audio"))
        assertEquals("42.mp3", file.name)
        assertNull(OfflineAudio.localUri(context, 42))
        file.parentFile?.mkdirs()
        file.writeBytes(ByteArray(10))
        assertNotNull(OfflineAudio.localUri(context, 42))
        file.delete()
    }
}
