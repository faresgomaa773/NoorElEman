package site.nooreleman.app

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import site.nooreleman.app.ui.home.HomeScreen
import site.nooreleman.app.ui.licenses.LicensesScreen
import site.nooreleman.app.ui.placeholder.PlaceholderScreen
import site.nooreleman.app.ui.theme.NoorTheme
import java.io.File

/**
 * لقطات مراجعة تجربة الاستخدام لكل شاشة تقدر تترسم من غير بيانات ولا شبكة.
 * الغرض: «قبل» موثّقة بالأرقام قبل أي تعديل، ومقارنة بعد كل تعديل.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w411dp-h891dp-xxhdpi")
class UxScreensRenderTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun homeScreen() {
        // ساعة مثبتة: ٢٠٢٦-١٢-١٥ = الثلاثاء ٦ رجب ١٤٤٨. قبل الإصلاح كان
        // السطر بيطبع «٦ يوليو ١٤٤٨» (شهر ميلادي مع يوم هجري).
        render("ux-home.png") {
            HomeScreen(
                today = java.time.LocalDate.parse("2026-12-15"),
                now = java.time.Instant.parse("2026-12-15T10:07:42Z"),
                city = site.nooreleman.app.prayer.PrayerCities.byId("makkah")!!,
            )
        }
        rule.onNodeWithText("الثلاثاء، ٦ رجب ١٤٤٨ هـ", substring = true).assertExists()
    }

    @Test
    fun licensesScreen() {
        render("ux-licenses.png") { LicensesScreen() }
    }

    @Test
    fun profilePlaceholder() {
        render("ux-profile.png") {
            PlaceholderScreen(
                tag = "screen-profile",
                title = "حسابي",
                description = "تسجيل الدخول ومزامنة الورد في الخطوة الجاية.",
            )
        }
    }

    @Test
    fun prayerScreen() {
        render("ux-prayer.png") {
            val city = site.nooreleman.app.prayer.PrayerCities.byId("makkah")!!
            site.nooreleman.app.ui.prayer.PrayerScreen(
                state = site.nooreleman.app.ui.prayer.PrayerUi.state(
                    city,
                    java.time.Instant.parse("2026-12-15T10:07:42Z"),
                )!!,
                selected = city,
                onSelectCity = {},
            )
        }
    }

    @Test
    fun tasbihCard() {
        render("ux-tasbih.png") {
            val prefs = rule.activity.getSharedPreferences("ux-shots", android.content.Context.MODE_PRIVATE)
            site.nooreleman.app.ui.tasbih.TasbihCounterCard(
                counter = site.nooreleman.app.data.TasbihCounter(prefs),
            )
        }
    }

    @Test
    fun bottomBar() {
        render("ux-bottom-bar.png") {
            site.nooreleman.app.ui.navigation.NoorBottomBar(
                current = site.nooreleman.app.ui.navigation.NoorDestination.Home,
                onSelect = {},
            )
        }
    }

    private fun render(fileName: String, content: @androidx.compose.runtime.Composable () -> Unit) {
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
