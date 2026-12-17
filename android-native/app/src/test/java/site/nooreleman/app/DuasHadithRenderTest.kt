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
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import site.nooreleman.app.data.DuasHadithData
import site.nooreleman.app.ui.duas.DuasScreen
import site.nooreleman.app.ui.hadith.HadithScreen
import site.nooreleman.app.ui.theme.NoorTheme
import java.io.File

/**
 * رندر حقيقي لشاشتي الأدعية والحديث على مقاس تليفون (٤١١×٨٩١dp، عربي RTL)،
 * والنص اللي بيتأكد عليه هو نفس النص المولّد من مصدر الموقع — يعني الاختبار
 * بيثبت إن اللي معروض على الشاشة هو اللي في `DuasHadithData` بالحرف.
 *
 * اللقطات بتتحفظ في `ci-results/duas-screen.png` و`hadith-screen.png` عشان
 * تتراجع في كل جوب build من غير جهاز.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w411dp-h891dp-xxhdpi")
class DuasHadithRenderTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun duasScreenShowsTheGeneratedTextAndCapturesAScreenshot() {
        val first = DuasHadithData.duas.first()
        rule.setContent {
            NoorTheme {
                Surface(modifier = Modifier.fillMaxSize()) { DuasScreen() }
            }
        }
        rule.waitForIdle()

        rule.onNodeWithTag("screen-duas").assertIsDisplayed()
        rule.onNodeWithTag("duas-title").assertTextEquals("الأدعية")
        rule.onNodeWithTag("duas-count").assertTextEquals("٣٦ من ٣٦ دعاء")
        rule.onNodeWithTag("dua-title-${first.id}").assertTextEquals(first.title)
        rule.onNodeWithTag("dua-text-${first.id}").assertTextEquals(first.text)
        capture("duas-screen.png")
    }

    @Test
    fun duasScreenFiltersWhenACategoryChipIsTapped() {
        val category = DuasHadithData.duaCategories.first()
        val inCategory = DuasHadithData.duasIn(category).size
        rule.setContent {
            NoorTheme {
                Surface(modifier = Modifier.fillMaxSize()) { DuasScreen() }
            }
        }
        rule.waitForIdle()

        rule.onNodeWithTag("duas-chip-$category").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("duas-count")
            .assertTextEquals("${site.nooreleman.app.ui.theme.arabicDigits(inCategory.toString())} من ٣٦ دعاء")
        rule.onNodeWithTag("duas-chip-all").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("duas-count").assertTextEquals("٣٦ من ٣٦ دعاء")
    }

    @Test
    fun hadithScreenShowsTheGeneratedTextAndCapturesAScreenshot() {
        val first = DuasHadithData.hadiths.first()
        rule.setContent {
            NoorTheme {
                Surface(modifier = Modifier.fillMaxSize()) { HadithScreen() }
            }
        }
        rule.waitForIdle()

        rule.onNodeWithTag("screen-hadith").assertIsDisplayed()
        rule.onNodeWithTag("hadith-title").assertTextEquals("الحديث")
        rule.onNodeWithTag("hadith-count").assertTextEquals("٣٦ من ٣٦ حديث")
        rule.onNodeWithTag("hadith-heading-${first.id}").assertTextEquals(first.title)
        rule.onNodeWithTag("hadith-narrator-${first.id}").assertTextEquals(first.narrator)
        rule.onNodeWithTag("hadith-text-${first.id}").assertTextEquals(first.text)
        capture("hadith-screen.png")
    }

    @Test
    fun hadithExplanationOpensAndCloses() {
        val first = DuasHadithData.hadiths.first()
        rule.setContent {
            NoorTheme {
                Surface(modifier = Modifier.fillMaxSize()) { HadithScreen() }
            }
        }
        rule.waitForIdle()

        rule.onNodeWithTag("hadith-explanation-${first.id}").assertDoesNotExist()
        rule.onNodeWithTag("hadith-explanation-toggle-${first.id}").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("hadith-explanation-${first.id}").assertTextEquals(first.explanation)
        rule.onNodeWithTag("hadith-explanation-toggle-${first.id}").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("hadith-explanation-${first.id}").assertDoesNotExist()
    }

    private fun capture(fileName: String) {
        val bitmap: Bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        // اختبار الوحدة بيشتغل من android-native/app، فجذر الريبو بـ../../
        val outDir = File("../../ci-results").absoluteFile.apply { mkdirs() }
        require(outDir.name == "ci-results" && outDir.isDirectory) { "مسار اللقطات غلط: $outDir" }
        File(outDir, fileName).outputStream().use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
    }
}
