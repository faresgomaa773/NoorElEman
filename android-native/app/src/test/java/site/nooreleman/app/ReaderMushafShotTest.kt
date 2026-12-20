package site.nooreleman.app

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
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
import site.nooreleman.app.ui.quran.ReadingScreen
import site.nooreleman.app.ui.theme.NoorTheme
import java.io.File

/**
 * لقطة وضع صفحة المصحف كامل (بالشريط اللي فيه عدّاد الصفحات وأزرار التقليب)
 * على ٣٩٠×٨٤٤ — من نفس الشاشة اللي بتشتغل على الجهاز.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w390dp-h844dp-xxhdpi")
class ReaderMushafShotTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun pageModeWithToolbar() {
        shot("reader-mushaf-page-001") { ReadingScreen(surahNumber = 1, onBack = {}) }
    }

    private fun shot(name: String, content: @Composable () -> Unit) {
        rule.setContent {
            NoorTheme { Surface(modifier = Modifier.fillMaxSize()) { content() } }
        }
        rule.waitForIdle()
        rule.waitUntil(timeoutMillis = 20_000) {
            rule.onAllNodes(hasTestTag("reading-open-mushaf")).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithTag("reading-open-mushaf").performClick()
        // قراءة الصفحة بتحصل على خيط IO حقيقي: بنسيب وقت حقيقي بدل ما نعتمد
        // على ساعة الاختبار الافتراضية.
        val deadline = System.currentTimeMillis() + 20_000
        while (System.currentTimeMillis() < deadline &&
            rule.onAllNodes(hasTestTag("mushaf-page-number-1")).fetchSemanticsNodes().isEmpty()
        ) {
            rule.waitForIdle()
            Thread.sleep(100)
        }
        rule.waitForIdle()
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val outDir = File("../../ci-results").absoluteFile.apply { mkdirs() }
        File(outDir, "shots390-$name.png").outputStream().use { stream ->
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)
        }
    }
}
