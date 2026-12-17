package site.nooreleman.app

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import site.nooreleman.app.data.SearchLoader
import site.nooreleman.app.ui.quran.QuranData
import site.nooreleman.app.ui.quran.ReadingScreen
import site.nooreleman.app.ui.search.SearchScreen
import site.nooreleman.app.ui.theme.NoorTheme

/**
 * حالات التحميل الحقيقية في شاشات المحتوى: تحميل، فشل قراءة، وإعادة محاولة.
 *
 * البوابة بتشتغل بعيب مزروع: اللودر بيرمي استثناء أول مرة وبعد كده بينادي
 * المصدر الحقيقي (قاعدة `quran.db` نفسها). فلو زر «إعادة المحاولة» مش بيعيد
 * المحاولة فعلًا، المحتوى مش هيرجع والاختبار بيفشل. مفيش نتيجة مزروعة هنا:
 * النجاح في الحالتين جاي من القاعدة الحقيقية.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w411dp-h891dp-xxhdpi")
class ContentLoadStatesTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val context get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    private fun exists(tag: String): Boolean =
        rule.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun searchShowsLoadingWhileTheQueryIsRunning() {
        // اللودر بيستنى على خيط IO (مش على ساعة الاختبار) عشان المؤشر يبقى
        // مرئي فعلًا لحظة ما الاستعلام شغال، وبعدها بنكمّله بنتيجة حقيقية.
        val release = java.util.concurrent.CountDownLatch(1)
        rule.setContent {
            NoorTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    SearchScreen(
                        ayahLoader = { query, limit ->
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { release.await() }
                            runBlocking { SearchLoader.ayahs(context, query, limit) }
                        },
                    )
                }
            }
        }
        rule.onNodeWithTag("search-field").performTextInput("الرحمن")
        rule.waitUntil(timeoutMillis = 15_000) { exists("search-loading") }
        assertTrue("ظهرت حالة خطأ قبل ما يحصل خطأ", !exists("search-error"))
        assertTrue("ظهرت «مفيش نتايج» والاستعلام لسه شغال", !exists("search-empty"))

        release.countDown()
        rule.waitUntil(timeoutMillis = 15_000) { !exists("search-loading") }
        rule.waitUntil(timeoutMillis = 15_000) { exists("search-section-Ayah") }
    }

    @Test
    fun searchShowsTheReadFailureAndRetryBringsTheResultsBack() {
        var calls = 0
        rule.setContent {
            NoorTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    SearchScreen(
                        ayahLoader = { query, limit ->
                            calls++
                            if (calls == 1) throw IllegalStateException("quran.db مش مقروء")
                            runBlocking { SearchLoader.ayahs(context, query, limit) }
                        },
                    )
                }
            }
        }
        rule.onNodeWithTag("search-field").performTextInput("الرحمن")
        rule.mainClock.advanceTimeBy(600)
        rule.waitUntil(timeoutMillis = 15_000) { exists("search-error") }
        assertEquals("اللودر مش بيتنادى مرة واحدة بس", 1, calls)
        assertTrue("الشاشة عرضت «مفيش نتايج» بدل رسالة الفشل", !exists("search-empty"))

        rule.onNodeWithTag("search-retry").performClick()
        rule.mainClock.advanceTimeBy(600)
        rule.waitUntil(timeoutMillis = 15_000) { calls == 2 && !exists("search-error") }
        rule.waitUntil(timeoutMillis = 15_000) { exists("search-section-Ayah") }
    }

    @Test
    fun readingShowsTheDatabaseFailureAndRetryOpensTheSurah() {
        var calls = 0
        rule.setContent {
            NoorTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    ReadingScreen(
                        surahNumber = 1,
                        onBack = {},
                        ayahLoader = {
                            calls++
                            if (calls == 1) throw IllegalStateException("quran.db مش مقروء")
                            runBlocking { QuranData.ayahs(context, 1) }
                        },
                    )
                }
            }
        }
        rule.waitUntil(timeoutMillis = 15_000) { exists("reading-failed") }
        assertTrue("القايمة ظهرت رغم إن القراءة فشلت", !exists("ayah-list"))
        assertEquals("اللودر مش بيتنادى مرة واحدة بس", 1, calls)

        rule.onNodeWithTag("reading-retry").performClick()
        rule.waitForIdle()
        rule.waitUntil(timeoutMillis = 15_000) { calls == 2 }
        rule.waitUntil(timeoutMillis = 15_000) { !exists("reading-failed") }
        rule.waitUntil(timeoutMillis = 15_000) { exists("ayah-1") }
        rule.onNodeWithTag("ayah-list", useUnmergedTree = true)
            .assertExists()
    }
}
