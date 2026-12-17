package site.nooreleman.app

import android.graphics.Bitmap
import android.graphics.Color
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
import org.junit.Assert.assertTrue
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
        captureNode("dua-text-${first.id}", "dua-matn-text.png")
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
        captureNode("hadith-text-${first.id}", "hadith-matn-text.png")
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

    @Test
    fun theDuaLinesDoNotTouch() {
        // البوابة اللي بتمنع رجوع المشكلة: العلامات فوق السطر كانت بتلم اللي
        // تحته، فالفراغ بين حبر كل سطر واللي بعده كان ١–٢ بكسل عند عرض ١٢٣٣.
        // المطلوب ٦ بكسل على الأقل بمقياس ١٢٣٣ (اللي هو ٤١١dp × ٣).
        val dua = DuasHadithData.duas.first()
        rule.setContent {
            NoorTheme {
                Surface(modifier = Modifier.fillMaxSize()) { DuasScreen() }
            }
        }
        rule.waitForIdle()
        val gap = minLineGapPx(rule.onNodeWithTag("dua-text-${dua.id}").captureToImage().asAndroidBitmap())
        assertTrue("فراغ سطور الدعاء $gap بكسل — لازم ≥ ٦ عند عرض ١٢٣٣", gap >= 6.0)
    }

    @Test
    fun theHadithLinesDoNotTouch() {
        val hadith = DuasHadithData.hadiths.first()
        rule.setContent {
            NoorTheme {
                Surface(modifier = Modifier.fillMaxSize()) { HadithScreen() }
            }
        }
        rule.waitForIdle()
        val gap = minLineGapPx(rule.onNodeWithTag("hadith-text-${hadith.id}").captureToImage().asAndroidBitmap())
        assertTrue("فراغ سطور الحديث $gap بكسل — لازم ≥ ٦ عند عرض ١٢٣٣", gap >= 6.0)
    }

    /**
     * أقل فراغ بين حبر سطر وحبر اللي بعده، بمقياس عرض ١٢٣٣ بكسل.
     *
     * الخطوات: صف فيه حبر = فيه بكسل أغمق من العتبة؛ المجموعات المتتالية
     * اللي بينها أقل من ١٢ بكسل بتتلم (العلامة فوق الحرف بتاعها بتفصل عنه
     * بفراغ صغير)، والباقي هو فراغات السطور الحقيقية.
     */
    private fun minLineGapPx(bitmap: Bitmap): Double {
        val width = bitmap.width
        val height = bitmap.height
        val ink = BooleanArray(height)
        for (y in 0 until height) {
            for (x in 0 until width) {
                val pixel = bitmap.getPixel(x, y)
                val luminance = (Color.red(pixel) * 299 + Color.green(pixel) * 587 + Color.blue(pixel) * 114) / 1000
                if (luminance < 140) {
                    ink[y] = true
                    break
                }
            }
        }
        val bands = mutableListOf<IntArray>()
        var start = -1
        for (y in 0 until height) {
            if (ink[y] && start < 0) start = y
            if (!ink[y] && start >= 0) {
                bands.add(intArrayOf(start, y - 1))
                start = -1
            }
        }
        if (start >= 0) bands.add(intArrayOf(start, height - 1))
        val lines = mutableListOf<IntArray>()
        for (band in bands) {
            val last = lines.lastOrNull()
            if (last != null && band[0] - last[1] - 1 < 12) {
                last[1] = band[1]
            } else {
                lines.add(intArrayOf(band[0], band[1]))
            }
        }
        // لو كل الحبر التحم في مجموعة واحدة، يبقى السطور بتلم بعضها ومفيش
        // فراغ خالص — ده فشل، مش نجاح.
        if (lines.size < 2) return 0.0
        val gaps = (0 until lines.size - 1).map { lines[it + 1][0] - lines[it][1] - 1 }
        val worst = gaps.minOrNull() ?: 0
        return worst * 1233.0 / width
    }

    private fun capture(fileName: String) {
        val bitmap: Bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        write(bitmap, fileName)
    }

    /** لقطة لعقدة النص لوحدها — دي اللي بيتقاس عليها فراغ السطور. */
    private fun captureNode(tag: String, fileName: String) {
        val bitmap: Bitmap = rule.onNodeWithTag(tag).captureToImage().asAndroidBitmap()
        write(bitmap, fileName)
    }

    private fun write(bitmap: Bitmap, fileName: String) {
        // اختبار الوحدة بيشتغل من android-native/app، فجذر الريبو بـ../../
        val outDir = File("../../ci-results").absoluteFile.apply { mkdirs() }
        require(outDir.name == "ci-results" && outDir.isDirectory) { "مسار اللقطات غلط: $outDir" }
        File(outDir, fileName).outputStream().use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
    }
}
