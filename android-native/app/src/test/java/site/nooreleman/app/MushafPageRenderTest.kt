package site.nooreleman.app

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ApplicationProvider
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import site.nooreleman.app.ui.mushaf.MushafPage
import site.nooreleman.app.ui.mushaf.MushafPalette
import site.nooreleman.app.data.QuranDatabase
import java.io.File

/**
 * ترسيم صفحة المصحف من الكود نفسه، مش موك-أب.
 *
 * كل اختبار بيرسم الصفحة على مقاس معيّن (٣٦٠/٣٩٠/٤٢٨) في وضع نهار أو ليل،
 * وبيحفظ صورة PNG للمراجعة بالعين — والقياس نفسه متغطي في MushafGeometryTest.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MushafPageRenderTest {

    @get:Rule
    val rule = createComposeRule()

    private fun render(name: String, palette: MushafPalette, page: Int = 100) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val data = MushafTestData.load(context, listOf(page)).single()
        val first = data.words.first { !it.isOpeningBasmala }
        val juz = QuranDatabase.open(context).use { requireNotNull(it.ayah(first.surah, first.ayah)).juz }
        rule.setContent {
            Box(Modifier.fillMaxSize()) {
                MushafPage(
                    page = page,
                    surahName = data.surahName,
                    juzNumber = juz,
                    hizbNumber = null,
                    words = data.words,
                    playingAyah = null,
                    palette = palette,
                    onAyahTap = {},
                )
            }
        }
        rule.waitForIdle()
        capture(name)
    }

    private fun capture(name: String) {
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val dir = File("/tmp/mushaf-render").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    @Test
    @Config(qualifiers = "w320dp-h780dp-xxhdpi")
    fun light320() {
        render("light-320", MushafPalette.Light)
        rule.onNodeWithTag("mushaf-viewport").performTouchInput { swipeRight() }
        capture("light-320-panned")
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-xxhdpi")
    fun light360WidestLine() = render("light-360-page507", MushafPalette.Light, page = 507)

    @Test
    @Config(qualifiers = "w360dp-h780dp-xxhdpi")
    fun light360() = render("light-360", MushafPalette.Light)

    @Test
    @Config(qualifiers = "w390dp-h844dp-xxhdpi")
    fun light390() = render("light-390", MushafPalette.Light)

    @Test
    @Config(qualifiers = "w428dp-h926dp-xxhdpi")
    fun light428() = render("light-428", MushafPalette.Light)

    @Test
    @Config(qualifiers = "w360dp-h780dp-xxhdpi")
    fun dark360() = render("dark-360", MushafPalette.Dark)

    @Test
    @Config(qualifiers = "w390dp-h844dp-xxhdpi")
    fun dark390() = render("dark-390", MushafPalette.Dark)

    @Test
    @Config(qualifiers = "w428dp-h926dp-xxhdpi")
    fun dark428() = render("dark-428", MushafPalette.Dark)
}
