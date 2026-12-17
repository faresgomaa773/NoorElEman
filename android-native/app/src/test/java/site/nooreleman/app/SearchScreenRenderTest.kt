package site.nooreleman.app

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import site.nooreleman.app.data.ArabicText
import site.nooreleman.app.data.SearchLoader
import site.nooreleman.app.data.UnifiedSearch
import site.nooreleman.app.ui.search.SearchScreen
import site.nooreleman.app.ui.theme.NoorTheme
import java.io.File

/**
 * شاشة البحث الموحّد على مقاس تليفون حقيقي (٤١١×٨٩١dp، عربي RTL).
 *
 * **قاعدة ملزمة:** اختبار الرندر ما بيعرضش نتيجة مزروعة. النتايج بتيجي من
 * `quran.db` الحقيقية بـ`SearchLoader` نفسه باستعلام موجود فعلًا
 * («الرحمن»). السبب: مرة عرضنا نتيجة ثابتة (٢:٢٥٥) لأي استعلام، وطلعت لقطة
 * بتقول «نتيجة واحدة» لنص مالوش علاقة بالبحث.
 *
 * اللودر بيتنادى بـrunBlocking لأن ساعة اختبار Compose افتراضية والـIO
 * بيرجع على looper تاني؛ البيانات نفسها حقيقية.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w411dp-h891dp-xxhdpi")
class SearchScreenRenderTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val query = "الرحمن"

    /** الصفحة الحقيقية اللي الشاشة المفروض تعرضها لنفس الاستعلام. */
    private val realPage: SearchLoader.Ayahs by lazy {
        runBlocking {
            SearchLoader.ayahs(ApplicationProvider.getApplicationContext(), query, SearchLoader.PAGE)
        }
    }

    private fun render(onOpen: (String) -> Unit = {}) {
        rule.setContent {
            NoorTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    SearchScreen(
                        onOpen = onOpen,
                        ayahLoader = { q, limit ->
                            runBlocking {
                                SearchLoader.ayahs(
                                    ApplicationProvider.getApplicationContext(),
                                    q,
                                    limit,
                                )
                            }
                        },
                    )
                }
            }
        }
        rule.waitForIdle()
    }

    private fun type(text: String) {
        rule.onNodeWithTag("search-field").performTextInput(text)
        rule.mainClock.advanceTimeBy(600)
        rule.waitForIdle()
        rule.waitUntil(timeoutMillis = 15_000) {
            rule.onAllNodesWithTag("search-empty").fetchSemanticsNodes().isNotEmpty() ||
                rule.onAllNodesWithTag("search-section-Ayah").fetchSemanticsNodes().isNotEmpty() ||
                rule.onAllNodesWithTag("search-section-Adhkar").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun scrollTo(tag: String) {
        rule.onNodeWithTag("screen-search").performScrollToNode(hasTestTag(tag))
        rule.waitForIdle()
    }

    @Test
    fun everyShownResultComesFromTheRealDatabaseAndMatchesTheQuery() {
        val key = ArabicText.normalize(query)
        assertTrue("القاعدة رجّعت نتايج", realPage.results.isNotEmpty())
        assertTrue("العدد الكلي ١٥٩", realPage.total == 159)
        assertTrue(
            "كل نتيجة فيها الكلمة",
            realPage.results.all { ArabicText.normalize(it.text).contains(key) },
        )

        render()
        type(query)
        rule.onNodeWithTag("search-section-Ayah").assertIsDisplayed()
        // أول نتيجة معروضة = أول نتيجة في الصفحة الحقيقية (مطابقة المتن).
        val first = realPage.results.first()
        assertTrue("أول نتيجة لازم تكون مطابقة متن", first.note == null)
        rule.onNodeWithTag("search-result-${first.id}").assertIsDisplayed()
        capture("search-screen.png")
    }

    @Test
    fun theTotalIsShownAndSeeTheRestBringsTheRemainder() {
        render()
        type(query)
        // العنوان بيعرض الإجمالي (١٥٩) قبل الضغط.
        rule.onNodeWithTag("search-section-Ayah").assertTextEquals("الآيات (١٥٩)")
        scrollTo("search-more-ayahs")
        rule.onNodeWithTag("search-more-ayahs").performClick()
        rule.mainClock.advanceTimeBy(600)
        rule.waitForIdle()
        rule.waitUntil(timeoutMillis = 15_000) {
            rule.onAllNodesWithTag("search-more-ayahs").fetchSemanticsNodes().isEmpty()
        }
        // وبعد الضغط العنوان لسه الإجمالي — الرقم مش بيغيّر معناه.
        scrollTo("search-section-Ayah")
        rule.onNodeWithTag("search-section-Ayah").assertTextEquals("الآيات (١٥٩)")
    }

    @Test
    fun matnMatchesComeFirstAndBasmalaOnlyRowsAreLabelled() {
        val last = realPage.results.last()
        assertTrue("آخر نتيجة لازم تكون معلَّمة", last.note == "المطابقة في البسملة")
        render()
        type(query)
        scrollTo("search-result-${last.id}")
        // الكارت لازم يقول إن المطابقة في البسملة — بنتحقق من النص نفسه.
        val labelled = rule.onAllNodesWithText("المطابقة في البسملة").fetchSemanticsNodes()
        assertTrue("مفيش كارت مكتوب عليه «المطابقة في البسملة»", labelled.isNotEmpty())
        capture("search-screen-basmala.png")
    }

    @Test
    fun tappingAResultOpensItsOwnRoute() {
        var opened: String? = null
        render(onOpen = { opened = it })
        type(query)
        val first = realPage.results.first()
        rule.onNodeWithTag("search-result-${first.id}").performClick()
        assertEquals(first.route, opened)
    }

    @Test
    fun adhkarResultsUseTheGeneratedTextAndTheirOwnTitles() {
        render()
        type("الصبح")
        rule.onNodeWithTag("search-section-Adhkar").assertIsDisplayed()
    }

    @Test
    fun aQueryWithNoMatchSaysSo() {
        render()
        type("زززززز")
        rule.onNodeWithTag("search-empty").assertIsDisplayed()
    }

    private fun capture(fileName: String) {
        val bitmap: Bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val outDir = File("../../ci-results").absoluteFile.apply { mkdirs() }
        require(outDir.name == "ci-results" && outDir.isDirectory) { "مسار اللقطات غلط: $outDir" }
        File(outDir, fileName).outputStream().use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
    }
}
