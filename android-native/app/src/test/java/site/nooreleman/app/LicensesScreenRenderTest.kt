package site.nooreleman.app

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import site.nooreleman.app.ui.licenses.LicensesScreen
import site.nooreleman.app.ui.theme.NoorTheme
import java.io.File

/**
 * render لشاشة «مصادر وتراخيص» من الكومبوزبل نفسه.
 * ده render من Compose (Robolectric NATIVE graphics) مش لقطة من جهاز.
 * الوضع الليلي بيتصور من فرع الثيم، لأن NoorTheme على main لسه مش بياخد darkTheme.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w411dp-h891dp-xxhdpi")
class LicensesScreenRenderTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun licenses_light() {
        rule.setContent {
            NoorTheme {
                Surface(modifier = Modifier.fillMaxSize()) { LicensesScreen() }
            }
        }
        rule.waitForIdle()
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val outDir = File("build/screenshots").apply { mkdirs() }
        File(outDir, "licenses-light.png").outputStream().use { stream ->
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)
        }
    }
}
