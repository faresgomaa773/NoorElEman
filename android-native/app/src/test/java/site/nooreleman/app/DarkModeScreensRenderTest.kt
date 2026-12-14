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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import site.nooreleman.app.ui.home.HomeScreen
import site.nooreleman.app.ui.placeholder.PlaceholderScreen
import site.nooreleman.app.ui.quran.SurahIndexScreen
import site.nooreleman.app.ui.theme.NoorTheme
import java.io.File

/**
 * بيصوّر شاشات التطبيق PNG من الكومبوزبل نفسه، في الوضعين، من غير إيموليتور.
 * ده render من Compose (Robolectric NATIVE graphics) مش لقطة من جهاز.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w411dp-h891dp-xxhdpi")
class DarkModeScreensRenderTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val outDir = File("build/screenshots").apply { mkdirs() }

    private fun shoot(name: String, dark: Boolean, content: @Composable () -> Unit) {
        rule.setContent {
            NoorTheme(darkTheme = dark) {
                Surface(modifier = Modifier.fillMaxSize()) { content() }
            }
        }
        rule.waitForIdle()
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        File(outDir, "$name.png").outputStream().use { stream ->
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)
        }
    }

    @Test
    fun home_dark() = shoot("home-dark", true) { HomeScreen() }

    @Test
    fun home_light() = shoot("home-light", false) { HomeScreen() }

    @Test
    fun quran_dark() = shoot("quran-dark", true) { SurahIndexScreen(onOpenSurah = {}) }

    @Test
    fun quran_light() = shoot("quran-light", false) { SurahIndexScreen(onOpenSurah = {}) }

    @Test
    fun profile_light() = shoot("profile-light", false) {
        PlaceholderScreen("حسابي", "تسجيل الدخول ومزامنة الورد في الخطوة الجاية.", "screen-profile", 1, {}, true)
    }

    @Test
    fun profile_dark() = shoot("profile-dark", true) {
        PlaceholderScreen("حسابي", "تسجيل الدخول ومزامنة الورد في الخطوة الجاية.", "screen-profile", 2, {}, true)
    }

    @Test
    fun adhkar_light() = shoot("adhkar-light", false) {
        PlaceholderScreen("الأذكار", "أذكار الصباح والمساء بعدّادات محلية في الخطوة الجاية.", "screen-adhkar")
    }

    @Test
    fun adhkar_dark() = shoot("adhkar-dark", true) {
        PlaceholderScreen("الأذكار", "أذكار الصباح والمساء بعدّادات محلية في الخطوة الجاية.", "screen-adhkar")
    }
}
