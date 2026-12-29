package site.nooreleman.app

import site.nooreleman.app.offline.DownloadUnit
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.offline.AudioFetcher
import site.nooreleman.app.offline.AyahStore
import site.nooreleman.app.offline.DownloadManager
import site.nooreleman.app.offline.DownloadsRepository
import site.nooreleman.app.offline.JuzRow
import site.nooreleman.app.offline.SurahLabel
import site.nooreleman.app.offline.SurahSpan
import site.nooreleman.app.ui.downloads.DownloadsScreen
import site.nooreleman.app.ui.theme.NoorTheme

/**
 * شاشة التحميلات: المستخدم بيشوف السور، بيحمّل، بيشوف الحجم، وبيحذف.
 * الملفات في مجلد مؤقت والتنزيل بديل مزيّف — الشاشة نفسها هي اللي بتتجرّب.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-xxhdpi")
class DownloadsScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @get:Rule
    val temp = TemporaryFolder()

    private val spans = listOf(SurahSpan(1, 3, 1), SurahSpan(2, 286, 4))

    private fun repository(): DownloadsRepository {
        val store = AyahStore(temp.newFolder("audio"), "ar.husary")
        return DownloadsRepository(
            store = store,
            manager = DownloadManager(store, AudioFetcher { _, target ->
                target.writeBytes(ByteArray(1_000_000))
                1_000_000L
            }),
            reciterId = "ar.husary",
            spanOf = { number -> spans.firstOrNull { it.surah == number } },
            allSpans = { spans },
            juzRow = { number -> if (number == 1) JuzRow(1, 1, 1, 148) else null },
            surahLabels = listOf(SurahLabel(1, "الفاتحة"), SurahLabel(2, "البقرة")),
            juzNumbers = listOf(1),
        )
    }

    private fun open(repo: DownloadsRepository) {
        rule.setContent {
            NoorTheme {
                DownloadsScreen(onBack = {}, repositoryOverride = repo)
            }
        }
        rule.waitForIdle()
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithTag("download-row-surah:1").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun offlineQueueNeverFallsBackToNetwork() = kotlinx.coroutines.runBlocking {
        val repo = repository()
        val unit = DownloadUnit.Surah(1)
        check(repo.offlineQueue(unit).isEmpty())
        repo.download(unit)
        val tracks = repo.offlineQueue(unit)
        check(tracks.size == 3 && tracks.all { it.url.startsWith("file:") })
        java.io.File(java.net.URI(tracks.last().url)).delete()
        check(repo.offlineQueue(unit).isEmpty())
    }

    @Test
    fun theSurahsAreListedWithTheStorageSummary() {
        open(repository())
        rule.onNodeWithTag("download-row-surah:1").assertIsDisplayed()
        rule.onNodeWithTag("download-status-surah:1").assertTextContains("٠ ميجا", substring = true)
        rule.onNodeWithTag("downloads-storage").assertTextContains("المحمّل", substring = true)
    }

    @Test
    fun downloadingShowsTheRealSizeAndSwitchesToDelete() {
        open(repository())
        rule.onNodeWithTag("download-start-surah:1").performClick()
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithTag("download-delete-surah:1").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithTag("download-status-surah:1").assertTextContains("متاح من غير نت", substring = true)
    }

    @Test
    fun deletingBringsBackTheDownloadButtonAndClearsTheSpace() {
        open(repository())
        rule.onNodeWithTag("download-start-surah:1").performClick()
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithTag("download-delete-surah:1").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithTag("download-delete-surah:1").performClick()
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithTag("download-start-surah:1").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithTag("download-status-surah:1").assertTextContains("٠ ميجا", substring = true)
    }

    @Test
    fun theJuzTabListsTheJuz() {
        open(repository())
        rule.onNodeWithTag("downloads-tab-Juz").performClick()
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithTag("download-row-juz:1").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithTag("download-row-juz:1").assertIsDisplayed()
    }
}
