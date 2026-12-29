package site.nooreleman.app

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import site.nooreleman.app.prayer.PrayerCities
import site.nooreleman.app.prayer.Qibla
import site.nooreleman.app.qibla.CompassReading
import site.nooreleman.app.qibla.CompassState
import site.nooreleman.app.ui.qibla.QiblaScreen
import site.nooreleman.app.ui.qibla.QiblaUi
import site.nooreleman.app.ui.theme.NoorTheme
import java.io.File

/**
 * شاشة القبلة بالرندر الحقيقي. الزاوية محسوبة من إحداثيات المدينة الحقيقية
 * (مش رقم مزروع)، والقراءة اللي بتتغيّر هي مدخل الحساس بس.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w411dp-h891dp-xxhdpi")
class QiblaScreenRenderTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val riyadh = PrayerCities.byId("riyadh")!!

    private fun render(reading: CompassReading) {
        rule.mainClock.autoAdvance = false
        val state = QiblaUi.state(riyadh, reading)
        rule.setContent {
            NoorTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    QiblaScreen(state = state, onBack = {}, onCalibrate = {})
                }
            }
        }
        rule.mainClock.advanceTimeBy(600)
    }

    @Test
    fun showsTheCityTheBearingAndHowFarToTurn() {
        val bearing = Qibla.bearing(riyadh.latitude, riyadh.longitude)
        render(CompassReading((bearing - 40).toFloat(), CompassState.Reliable))

        rule.onNodeWithTag("screen-qibla").assertIsDisplayed()
        rule.onNodeWithTag("qibla-city").assertTextEquals(riyadh.name)
        rule.onNodeWithTag("qibla-dial").assertIsDisplayed()
        rule.onNodeWithTag("qibla-arrow").assertIsDisplayed()
        rule.onNodeWithTag("qibla-bearing").assertTextEquals("القبلة ٢٤٣٫٨° من الشمال")
        rule.onNodeWithTag("qibla-turn").assertTextEquals("انحراف السهم: ٤٠٫٠°")
        rule.onNodeWithTag("qibla-status").assertTextEquals("لف التليفون لحد ما علامة الكعبة تبقى فوق")
        rule.onNodeWithTag("qibla-calibrate").assertIsDisplayed()
        rule.onNodeWithTag("qibla-guidance").assertTextEquals("اتجه يمينًا")
        capture("qibla-screen.png")

        // البوابة على اتجاه السهم نفسه، بالبكسل: الانحراف +٤٠° (مع عقارب الساعة)
        // معناه إن كتلة السهم لازم تكون على يمين المركز. لو الإشارة اتقلبت،
        // الاختبار ده بيفشل.
        val dial = rule.onNodeWithTag("qibla-dial").captureToImage().asAndroidBitmap()
        var sumX = 0.0
        var count = 0
        for (y in 0 until dial.height) {
            for (x in 0 until dial.width) {
                val c = Color(dial.getPixel(x, y))
                val luma = 0.299f * c.red + 0.587f * c.green + 0.114f * c.blue
                if (luma < 0.45f) {
                    sumX += x
                    count++
                }
            }
        }
        assertTrue("لازم نلاقي بكسل السهم", count > 200)
        val centroidX = sumX / count
        val centerX = dial.width / 2.0
        assertTrue(
            "السهم لازم يميل يمين المركز عند +٤٠°: centroid=$centroidX center=$centerX",
            centroidX > centerX + 2.0,
        )
    }

    @Test
    fun whenFacingTheQiblaTheDialSaysSoAndPulses() {
        val bearing = Qibla.bearing(riyadh.latitude, riyadh.longitude)
        render(CompassReading(bearing.toFloat(), CompassState.Reliable))
        rule.onNodeWithTag("qibla-status").assertTextEquals("أنت في اتجاه القبلة")
        rule.onNodeWithTag("qibla-turn").assertTextEquals("انحراف السهم: ٠٫٠°")
        capture("qibla-screen-aligned.png")
    }

    @Test
    fun anUnreliableCompassShowsTheCalibrationMessageOnScreen() {
        val bearing = Qibla.bearing(riyadh.latitude, riyadh.longitude)
        render(CompassReading(bearing.toFloat(), CompassState.NeedsCalibration))
        rule.onNodeWithTag("qibla-status")
            .assertTextEquals("البوصلة عايزة معايرة — حرّك التليفون على شكل ٨")
        // رقم الانحراف مش صالح وقت المعايرة، فالسطر بيقول «—» مش «٠٫٠°».
        rule.onNodeWithTag("qibla-turn").assertTextEquals("انحراف السهم: —")
        capture("qibla-screen-calibration.png")
    }

    private fun capture(fileName: String) {
        val bitmap: Bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val outDir = File("../../ci-results").absoluteFile.apply { mkdirs() }
        require(outDir.name == "ci-results" && outDir.isDirectory) { "مسار اللقطات غلط: $outDir" }
        File(outDir, fileName).outputStream().use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
    }
}
