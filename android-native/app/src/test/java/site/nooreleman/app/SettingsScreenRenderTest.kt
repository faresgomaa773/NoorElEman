package site.nooreleman.app

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import site.nooreleman.app.prayer.CalculationMethodId
import site.nooreleman.app.ui.settings.SettingsActions
import site.nooreleman.app.ui.settings.SettingsScreen
import site.nooreleman.app.ui.settings.SettingsUiState
import site.nooreleman.app.ui.theme.NoorTheme
import java.io.File

/**
 * شاشة الإعدادات: بتتحقق من النصوص اللي بتتعرض، ومن إن كل تغيير بيرجع
 * للـcallback الصح، وبتاخد اللقطة اللي تتراجع في جوب الـbuild.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w411dp-h891dp-xxhdpi")
class SettingsScreenRenderTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun settingsScreenShowsTheCurrentValuesAndReportsChanges() {
        var method by mutableStateOf(CalculationMethodId.UmmAlQura)
        var fontStep by mutableStateOf(1)
        var offset by mutableStateOf(0)
        val changes = mutableListOf<String>()

        rule.setContent {
            NoorTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    SettingsScreen(
                        state = SettingsUiState(
                            method = method,
                            cityName = "الدمام",
                            fontStep = fontStep,
                            fontStepCount = 4,
                            adhanOffsetMinutes = offset,
                        ),
                        actions = SettingsActions(
                            onMethodChange = { method = it; changes += "method=${it.id}" },
                            onCityClick = { changes += "city" },
                            onFontStepChange = { fontStep = it; changes += "font=$it" },
                            onOffsetChange = { offset = it; changes += "offset=$it" },
                        ),
                    )
                }
            }
        }
        rule.waitForIdle()

        // الصفوف القابلة للضغط بتدمج نصوصها، فالقيمة بتتقرأ من الشجرة غير المدمجة.
        fun value(tag: String) = rule.onNodeWithTag(tag, useUnmergedTree = true)

        rule.onNodeWithTag("settings-title").assertTextEquals("الإعدادات")
        value("settings-method-value").assertTextEquals("أم القرى")
        value("settings-city-value").assertTextEquals("الدمام")
        value("settings-font-value").assertTextEquals("٢ من ٤")
        value("settings-offset-value").assertTextEquals("بدون إزاحة")
        value("settings-notifications-value").assertTextEquals("مش متاحة في النسخة دي")

        capture("settings-screen.png")

        rule.onNodeWithTag("settings-method").performClick()
        rule.onNodeWithTag("settings-city").performClick()
        rule.onNodeWithTag("settings-font-plus").performClick()
        rule.onNodeWithTag("settings-offset-plus").performClick()
        rule.waitForIdle()

        assertEquals(
            listOf("method=mwl", "city", "font=2", "offset=1"),
            changes,
        )
        value("settings-method-value").assertTextEquals("رابطة العالم الإسلامي")
        value("settings-font-value").assertTextEquals("٣ من ٤")
        value("settings-offset-value").assertTextEquals("١ دقيقة بعد الوقت")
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
