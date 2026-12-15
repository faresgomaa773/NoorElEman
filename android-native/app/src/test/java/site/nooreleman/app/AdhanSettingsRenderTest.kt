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
import site.nooreleman.app.adhan.AdhanCatalog
import site.nooreleman.app.adhan.AdhanSelection
import site.nooreleman.app.ui.adhan.AdhanSettingsScreen
import site.nooreleman.app.ui.adhan.AdhanSettingsUi
import site.nooreleman.app.ui.theme.NoorTheme
import java.io.File

/**
 * لقطة شاشة «اختار أذانك» من الكومبوزبل نفسه (Robolectric NATIVE)، على القائمة
 * الحقيقية المشحونة: «تنبيه» بس، لأن مفيش صوت مرخّص في الريبو لسه.
 *
 * يعني اللي في الصورة هو اللي فارس هيشوفه فعلًا النهاردة، مش قائمة مزوّقة.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w411dp-h891dp-xxhdpi")
class AdhanSettingsRenderTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun adhanSettingsWithTheShippedCatalogue() {
        val shipped = AdhanCatalog.parse(File("src/main/assets/adhan/muezzins.json").readText()).sounds
        val state = AdhanSettingsUi.state(
            sounds = shipped,
            selection = AdhanSelection(),
            fileExists = { true },
        )
        rule.setContent {
            NoorTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AdhanSettingsScreen(
                        state = state,
                        onSelect = {},
                        onPickFromDevice = {},
                        onClearCustom = {},
                    )
                }
            }
        }
        rule.waitForIdle()
        capture("adhan-settings.png")
    }

    private fun capture(fileName: String) {
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val outDir = File("../../ci-results").absoluteFile.apply { mkdirs() }
        require(outDir.name == "ci-results" && outDir.isDirectory) { "مسار اللقطات غلط: $outDir" }
        File(outDir, fileName).outputStream().use { stream ->
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)
        }
    }
}
