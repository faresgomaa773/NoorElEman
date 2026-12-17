package site.nooreleman.app

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import site.nooreleman.app.data.AdhkarCategory
import site.nooreleman.app.data.AdhkarData
import site.nooreleman.app.data.AdhkarProgress
import site.nooreleman.app.data.TasbihCounter
import site.nooreleman.app.ui.adhkar.AdhkarScreen
import site.nooreleman.app.ui.tasbih.TasbihScreen
import site.nooreleman.app.ui.theme.NoorTheme
import java.io.File

/**
 * لقطات شاشتَي الأذكار والسبحة (خطوة ١٤) + تأكيد إن الضغط على العدّاد
 * بيتحفظ فعلًا في التخزين، مش في الحالة بس.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w411dp-h891dp-xxhdpi")
class AdhkarTasbihRenderTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val context: Context get() = rule.activity

    private fun progress(): AdhkarProgress {
        context.getSharedPreferences(AdhkarProgress.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
        return AdhkarProgress.open(context)
    }

    @Test
    fun adhkarMorning() {
        val progress = progress()
        render("ux-adhkar-morning.png") {
            AdhkarScreen(category = AdhkarCategory.Morning, progress = progress)
        }
        rule.onNodeWithTag("adhkar-title").assertExists()
        // العدّاد بيتحفظ: الضغط مرتين على أول ذكر لازم يبان في التخزين.
        val first = AdhkarData.forCategory(AdhkarCategory.Morning).first { it.repeatCount >= 3 }
        rule.onNodeWithTag("adhkar-tap-${first.id}").performClick()
        rule.onNodeWithTag("adhkar-tap-${first.id}").performClick()
        assertEquals(2, AdhkarProgress.open(context).countOf(first.id))
    }

    @Test
    fun adhkarEvening() {
        render("ux-adhkar-evening.png") {
            AdhkarScreen(category = AdhkarCategory.Evening, progress = progress())
        }
    }

    @Test
    fun tasbih() {
        val prefs = context.getSharedPreferences("tasbih", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val counter = TasbihCounter(prefs)
        render("ux-tasbih-screen.png") { TasbihScreen(counter = counter) }
        // النص المرسوم رقم عربي-هندي، مش جليف ناقص: ٠ قبل الضغط و٢ بعده.
        rule.onNodeWithTag("tasbih-count", useUnmergedTree = true)
            .assertTextEquals(site.nooreleman.app.ui.theme.arabicDigits("0"))
        rule.onNodeWithTag("tasbih-tap").performClick()
        rule.onNodeWithTag("tasbih-tap").performClick()
        rule.onNodeWithTag("tasbih-count", useUnmergedTree = true)
            .assertTextEquals(site.nooreleman.app.ui.theme.arabicDigits("2"))
        assertEquals(2, TasbihCounter(prefs).count)
    }

    /**
     * هل صندوق نص العنوان بيتعدى حدود الشاشة؟ لو أيوه يبقى overflow حقيقي،
     * ولو لأ يبقى اللي بيبان «مقصوص» هو شكل الجليف مش قص.
     */
    @Test
    fun titleBoxStaysInsideItsParent() {
        render("ux-adhkar-titlebox.png") {
            AdhkarScreen(category = AdhkarCategory.Morning, progress = progress())
        }
        val title = rule.onNodeWithTag("adhkar-title", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val root = rule.onNodeWithTag("screen-adhkar", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        println("UX-BOUNDS title=$title root=$root")
        assertTrue("صندوق العنوان فوق حرف الشاشة: $title", title.top.value >= root.top.value)
        assertTrue("صندوق العنوان تحت حرف الشاشة: $title", title.bottom.value <= root.bottom.value)
        assertTrue("صندوق العنوان أوسع من الشاشة: $title", title.left.value >= root.left.value && title.right.value <= root.right.value)
    }

    private fun render(fileName: String, content: @Composable () -> Unit) {
        rule.setContent {
            NoorTheme {
                Surface(modifier = Modifier.fillMaxSize()) { content() }
            }
        }
        rule.waitForIdle()
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val outDir = File("../../ci-results").absoluteFile.apply { mkdirs() }
        require(outDir.name == "ci-results" && outDir.isDirectory) { "مسار اللقطات غلط: $outDir" }
        File(outDir, fileName).outputStream().use { stream ->
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)
        }
    }
}
