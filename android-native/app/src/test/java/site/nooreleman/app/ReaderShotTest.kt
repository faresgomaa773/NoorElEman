package site.nooreleman.app

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import site.nooreleman.app.ui.quran.ReadingScreen
import site.nooreleman.app.ui.theme.NoorTheme
import java.io.File

/** لقطة «بعد» لشاشة القراءة: خط المصحف + أيقونات الشريط. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w390dp-h844dp-xxhdpi")
class ReaderShotTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun readerAfterFix() {
        rule.setContent {
            NoorTheme {
                Surface(modifier = Modifier.fillMaxSize()) { ReadingScreen(surahNumber = 1, onBack = {}) }
            }
        }
        rule.waitForIdle()
        rule.waitUntil(timeoutMillis = 20_000) {
            rule.onAllNodes(hasTestTag("ayah-1")).fetchSemanticsNodes().isNotEmpty()
        }
        rule.waitForIdle()
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val outDir = File("../../ci-results").absoluteFile.apply { mkdirs() }
        File(outDir, "shots390-mushaf-fatiha-after.png").outputStream().use { stream ->
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)
        }
    }
}
