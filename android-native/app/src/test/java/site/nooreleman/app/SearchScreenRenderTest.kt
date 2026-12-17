package site.nooreleman.app

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import site.nooreleman.app.data.AdhkarData
import site.nooreleman.app.data.DuasHadithData
import site.nooreleman.app.data.SearchKind
import site.nooreleman.app.data.SearchResult
import site.nooreleman.app.data.UnifiedSearch
import site.nooreleman.app.ui.search.SearchScreen
import site.nooreleman.app.ui.theme.NoorTheme
import java.io.File

/**
 * شاشة البحث الموحّد على مقاس تليفون حقيقي (٤١١×٨٩١dp، عربي RTL).
 *
 * التحميل محقون ببيانات حقيقية من المولّدات (أذكار/أدعية/أحاديث) + آية
 * ثابتة، فالاختبار بيقيس العرض والتنقّل مش القاعدة.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w411dp-h891dp-xxhdpi")
class SearchScreenRenderTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    /**
     * نتيجة آية **بتحتوي فعلًا** على كلمة الاستعلام اللي في الاختبار («الرحمن»).
     * الاختبار بيفلتر عليها، فأي نتيجة بتتعرض لازم يكون فيها الكلمة — نفس
     * القاعدة اللي في القاعدة الحقيقية.
     */
    private val ayah = SearchResult(
        id = "ayah-1-1",
        kind = SearchKind.Ayah,
        title = "الفاتحة · آية ١",
        text = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
        route = "quran/1?ayah=1",
    )

    private val statics: List<SearchResult> = UnifiedSearch.staticResults(
        listOf(
            site.nooreleman.app.data.Surah(
                number = 2, name = "البقرة", englishName = "Al-Baqarah",
                ayahCount = 286, revelationType = "مدنية", slug = "al-baqarah",
            ),
        ),
    )

    private fun render(onOpen: (String) -> Unit = {}) {
        rule.setContent {
            NoorTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    SearchScreen(
                        onOpen = onOpen,
                        staticLoader = { statics },
                        // زي القاعدة: النتيجة بترجع بس لو الاستعلام موجود في نصها
                        // بعد التطبيع (نفس `ArabicText.normalize` اللي القاعدة بتستخدمه).
                        ayahLoader = { query ->
                            val key = site.nooreleman.app.data.ArabicText.normalize(query)
                            listOf(ayah).filter { site.nooreleman.app.data.ArabicText.normalize(it.text).contains(key) }
                        },
                    )
                }
            }
        }
        rule.waitForIdle()
    }

    private fun type(text: String) {
        rule.onNodeWithTag("search-field").performTextInput(text)
        rule.mainClock.advanceTimeBy(400)
        rule.waitForIdle()
    }

    @Test
    fun searchShowsEverySectionAndCapturesAScreenshot() {
        render()
        rule.onNodeWithTag("search-hint").assertIsDisplayed()
        type("الرحمن")

        rule.onNodeWithTag("search-section-Ayah").assertIsDisplayed()
        rule.onNodeWithTag("search-result-ayah-1-1").assertIsDisplayed()
        capture("search-screen.png")
    }

    @Test
    fun tappingAResultOpensItsRoute() {
        var opened: String? = null
        render(onOpen = { opened = it })
        type("الرحمن")
        rule.onNodeWithTag("search-result-ayah-1-1").performClick()
        assertEquals("quran/1?ayah=1", opened)
    }

    @Test
    fun duasAndHadithsComeFromTheGeneratedSource() {
        render()
        type("الرزق")
        val dua = DuasHadithData.duas.first { it.title.contains("رزق") || it.text.contains("رزق") }
        rule.onNodeWithTag("search-result-dua-${dua.id}").assertIsDisplayed()
        rule.onNodeWithTag("search-section-Dua").assertIsDisplayed()
    }

    @Test
    fun aQueryWithNoMatchSaysSo() {
        render()
        type("زززززز")
        rule.onNodeWithTag("search-empty").assertIsDisplayed()
    }

    @Test
    fun adhkarSectionUsesTheGeneratedAdhkar() {
        render()
        type("الصبح")
        val adhkar = AdhkarData.all.first()
        rule.onNodeWithTag("search-result-adhkar-${adhkar.id}").assertIsDisplayed()
        rule.onNodeWithTag("search-section-Adhkar").assertIsDisplayed()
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
