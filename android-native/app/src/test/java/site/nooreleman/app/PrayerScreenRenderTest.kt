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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import site.nooreleman.app.prayer.PrayerCities
import site.nooreleman.app.prayer.PrayerLocation
import site.nooreleman.app.ui.prayer.PrayerScreen
import site.nooreleman.app.ui.prayer.PrayerUi
import site.nooreleman.app.ui.theme.NoorTheme
import java.io.File
import java.time.Instant

/**
 * render لشاشة المواقيت من الكومبوزبل نفسه (Robolectric NATIVE graphics)،
 * مش لقطة من جهاز: اللقطات بتتحفظ في ci-results/ عشان تتراجع في كل جوب build
 * من غير ما تكون مربوطة بإيموليتور.
 *
 * لقطتين في تركيب واحد: مكة، وبعدين القاهرة — عشان يبان إن اسم المدينة
 * والمواقيت بيتغيّروا مع بعض.
 *
 * الساعة مثبّتة على [CLOCK] وبتغذّي الحالة كلها: اليوم الميلادي والهجري واسم
 * اليوم والعدّاد. الاختبار بيتأكد من النصوص قبل ما ياخد اللقطة، فأي تناقض بين
 * الحقول (تاريخ من ساعة وتاريخ من ساعة تانية) بيفشل هنا مش في الصورة بس.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w411dp-h891dp-xxhdpi")
class PrayerScreenRenderTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun prayerScreenWithMakkahAndThenCairo() {
        var city by mutableStateOf(location("makkah"))
        rule.setContent {
            NoorTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val state = PrayerUi.state(city, CLOCK)
                    if (state != null) {
                        PrayerScreen(state = state, selected = city, onSelectCity = {})
                    }
                }
            }
        }
        rule.waitForIdle()

        // مكة: ١٣:٠٧:٤٢ محلي، والعصر ١٥:٢٠ → باقي ٢:١٢:١٨ بالظبط.
        rule.onNodeWithTag("prayer-city").assertTextEquals("مكة المكرمة")
        rule.onNodeWithTag("prayer-hijri").assertTextEquals("الثلاثاء · ٦ رجب ١٤٤٨ (حسب تقويم أم القرى)")
        rule.onNodeWithTag("prayer-gregorian").assertTextEquals("١٥ ديسمبر ٢٠٢٦")
        rule.onNodeWithTag("prayer-next-name").assertTextEquals("العصر")
        rule.onNodeWithTag("prayer-next-time").assertTextEquals("٣:٢٠ م")
        rule.onNodeWithTag("prayer-countdown").assertTextEquals("٠٢:١٢:١٨")
        capture("prayer-screen.png")

        rule.runOnUiThread { city = location("cairo") }
        rule.waitForIdle()

        // القاهرة: ١٢:٠٧:٤٢ محلي (نفس اللحظة، منطقة تانية)، والعصر ١٤:٣٨ → ٢:٣٠:١٨.
        rule.onNodeWithTag("prayer-city").assertTextEquals("القاهرة")
        rule.onNodeWithTag("prayer-hijri").assertTextEquals("الثلاثاء · ٦ رجب ١٤٤٨ (حسب تقويم أم القرى)")
        rule.onNodeWithTag("prayer-gregorian").assertTextEquals("١٥ ديسمبر ٢٠٢٦")
        rule.onNodeWithTag("prayer-next-time").assertTextEquals("٢:٣٨ م")
        rule.onNodeWithTag("prayer-countdown").assertTextEquals("٠٢:٣٠:١٨")
        capture("prayer-screen-city.png")
    }

    private fun capture(fileName: String) {
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        // اختبار الوحدة بيشتغل من android-native/app، فجذر الريبو بـ../../
        val outDir = File("../../ci-results").absoluteFile.apply { mkdirs() }
        require(outDir.name == "ci-results" && outDir.isDirectory) { "مسار اللقطات غلط: $outDir" }
        File(outDir, fileName).outputStream().use { stream ->
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)
        }
    }

    private fun location(id: String): PrayerLocation =
        PrayerCities.byId(id) ?: error("مدينة مش معروفة: $id")

    private companion object {
        /**
         * ٢٠٢٦-١٢-١٥ الساعة ١٣:٠٧:٤٢ بتوقيت مكة — وقت مش مدوّر عشان حدود
         * العدّاد تبان في اللقطة (مش ٢:٢٠:٠٠ بالظبط زي ١٣:٠٠).
         */
        val CLOCK: Instant = Instant.parse("2026-12-15T10:07:42Z")
    }
}
