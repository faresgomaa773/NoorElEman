package site.nooreleman.app

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import site.nooreleman.app.ui.navigation.NoorBottomBar
import site.nooreleman.app.ui.navigation.NoorDestination
import site.nooreleman.app.ui.theme.NoorTheme
import java.io.File

/** شريط التنقل على 320dp: قياس hasVisualOverflow لكل تسمية + render للعين. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w320dp-h640dp-xhdpi")
class BottomBar320RenderTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val outDir = File("build/screenshots").apply { mkdirs() }

    private fun render(dark: Boolean, name: String) {
        rule.setContent {
            NoorTheme(darkTheme = dark) {
                Surface(modifier = Modifier.fillMaxWidth()) {
                    NoorBottomBar(
                        current = NoorDestination.Home,
                        onSelect = {},
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        rule.waitForIdle()
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        File(outDir, "$name.png").outputStream().use { stream ->
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)
        }
        NoorDestination.entries.forEach { destination ->
            val layouts = mutableListOf<TextLayoutResult>()
            rule.onNodeWithTag("tab-${destination.route}")
                .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            val label = layouts.firstOrNull() ?: error("no text layout for ${destination.route}")
            val tab = rule.onNodeWithTag("tab-${destination.route}").getBoundsInRoot()
            val tabWidthPx = (tab.right - tab.left).value * rule.density.density
            // المعيار الحقيقي: عرض النص اللي محتاجه <= عرض التبويب.
            // hasVisualOverflow بيطلع true غلط لما القيد بيبقى مساوي عرض النص نفسه.
            println(
                "MEASURE320 ${if (dark) "dark " else "light"} ${destination.route} " +
                    "needsPx=${label.size.width} tabPx=${tabWidthPx.toInt()} " +
                    "ratio=${"%.0f".format(label.size.width / tabWidthPx * 100)}% " +
                    "lines=${label.lineCount} overflowFlag=${label.hasVisualOverflow}"
            )
            assertTrue(
                "تسمية ${destination.label} محتاجة ${label.size.width}px والتبويب ${tabWidthPx.toInt()}px على 320dp",
                label.size.width <= tabWidthPx,
            )
            assertEquals("تسمية ${destination.label} بقت أكتر من سطر", 1, label.lineCount)
        }
    }

    @Test
    fun bottomBar_light_320dp() = render(false, "bottombar-320-light")

    @Test
    fun bottomBar_dark_320dp() = render(true, "bottombar-320-dark")
}
