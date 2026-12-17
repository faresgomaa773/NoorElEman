package site.nooreleman.app

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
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
import site.nooreleman.app.ui.mushaf.pageWords
import site.nooreleman.app.ui.theme.NoorTheme
import java.io.File

/**
 * لقطات صفحة مصحف كاملة على ٣٩٠×٨٤٤ بالخط الجديد (KFGQPC HAFS)، من نفس
 * الكود اللي بيشتغل على الجهاز ومن نفس البيانات: كلمات `page_lines` الحقيقية.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w390dp-h844dp-xxhdpi")
class MushafPageShotTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun firstPage() = shot("mushaf-page-001", page = 1, surahName = "الفاتحة", juz = 1)

    @Test
    fun surahStartMidMushaf() = shot("mushaf-page-050", page = 50, surahName = "آل عمران", juz = 3)

    @Test
    fun widestLinePage() = shot("mushaf-page-507", page = 507, surahName = "الملك", juz = 29)

    @Test
    fun lastPage() = shot("mushaf-page-604", page = 604, surahName = "الإخلاص", juz = 30)

    private fun shot(name: String, page: Int, surahName: String, juz: Int) {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val database = QuranDatabase.open(context)
        val words = database.pageWords(page)
        val names = database.surahs().associate { it.number to it.name }
        database.close()
        require(words.isNotEmpty()) { "الصفحة $page مفيهاش كلمات في page_lines" }
        rule.setContent {
            NoorTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    MushafPage(
                        page = page,
                        surahName = surahName,
                        juzNumber = juz,
                        hizbNumber = null,
                        words = words,
                        playingAyah = null,
                        palette = MushafPalette.Light,
                        onAyahTap = null,
                        modifier = Modifier.fillMaxSize(),
                        surahNameOf = { names[it] ?: surahName },
                    )
                }
            }
        }
        rule.waitForIdle()
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val outDir = File("../../ci-results").absoluteFile.apply { mkdirs() }
        File(outDir, "shots390-$name.png").outputStream().use { stream ->
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)
        }
    }
}
