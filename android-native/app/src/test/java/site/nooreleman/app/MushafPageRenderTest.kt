package site.nooreleman.app

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import site.nooreleman.app.data.QuranDatabase
import site.nooreleman.app.ui.mushaf.MushafPage
import site.nooreleman.app.ui.mushaf.MushafPalette
import site.nooreleman.app.ui.mushaf.PageWord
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

    private val page = 100

    private fun words(): List<PageWord> {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val db = QuranDatabase.open(context)
        // use واحد لكل الاستخدامات: use بتقفل القاعدة في آخر البلوك، وفتحها
        // تاني على نفس الـinstance بيرمي «attempt to re-open an already-closed object».
        val (places, texts) = db.use { database ->
            val places = (1..15).flatMap { line -> database.wordsOnLine(page, line) }
            val texts = places.groupBy { it.second }.mapValues { (_, list) ->
                val ayah = database.ayah(4, list.first().second)
                ayah?.text?.replace("\ufeff", "")?.split(" ")?.filter { it.isNotBlank() }.orEmpty()
            }
            places to texts
        }
        return places.map { (line, ayah, position) ->
            PageWord(text = texts[ayah]?.getOrNull(position - 1) ?: "", ayah = ayah, line = line)
        }
    }

    private fun render(name: String, palette: MushafPalette) {
        val data = words()
        rule.setContent {
            Box(Modifier.fillMaxSize()) {
                MushafPage(
                    page = page,
                    surahName = "النِّسَاء",
                    juzLabel = "الجزء الخامس",
                    hizbLabel = "الحزب العاشر",
                    words = data,
                    playingAyah = 136,
                    palette = palette,
                    onAyahTap = {},
                    playerBar = {
                        Box(Modifier.fillMaxSize().testTagPlaceholder()) {
                            Text("شريط المشغّل")
                        }
                    },
                )
            }
        }
        rule.waitForIdle()
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val dir = File("/tmp/mushaf-render").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }

    private fun Modifier.testTagPlaceholder() = this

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
