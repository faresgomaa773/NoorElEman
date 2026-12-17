package site.nooreleman.app

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.data.PrayerPreferences
import site.nooreleman.app.prayer.PrayerCities
import site.nooreleman.app.prayer.Qibla
import site.nooreleman.app.qibla.CompassReading
import site.nooreleman.app.qibla.CompassSource
import site.nooreleman.app.ui.qibla.QiblaRoute
import site.nooreleman.app.ui.theme.NoorTheme

/**
 * القبلة بتتحسب من المدينة المختارة: لو المستخدم غيّر المدينة في المواقيت
 * ورجع، الشاشة لازم تتبع المدينة الجديدة من غير إعادة تشغيل.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w411dp-h891dp-xxhdpi")
class QiblaRouteTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private class FakeCompass(private val reading: CompassReading) : CompassSource {
        override fun start(onReading: (CompassReading) -> Unit): () -> Unit {
            onReading(reading)
            return {}
        }
    }

    private fun textOf(tag: String): String =
        rule.onNodeWithTag(tag).fetchSemanticsNode()
            .config[SemanticsProperties.Text].joinToString("") { it.text }

    @Test
    fun changingTheCityChangesTheBearingWithoutRestarting() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val prefs = PrayerPreferences.open(context)
        val riyadh = PrayerCities.byId("riyadh")!!
        val cairo = PrayerCities.byId("cairo")!!
        prefs.select(riyadh)

        rule.setContent {
            NoorTheme {
                QiblaRoute(
                    compass = FakeCompass(CompassReading(Qibla.bearing(riyadh.latitude, riyadh.longitude).toFloat())),
                    preferences = prefs,
                )
            }
        }
        rule.waitForIdle()
        val cityBefore = textOf("qibla-city")
        val bearingBefore = textOf("qibla-bearing")
        org.junit.Assert.assertEquals("الرياض", cityBefore)

        // المستخدم بيغيّر المدينة في شاشة المواقيت، والشاشة دي مفتوحة.
        prefs.select(cairo)
        rule.mainClock.advanceTimeBy(2_500)
        rule.waitForIdle()

        val cityAfter = textOf("qibla-city")
        val bearingAfter = textOf("qibla-bearing")
        org.junit.Assert.assertEquals("القاهرة", cityAfter)
        assertNotEquals("الزاوية لازم تتغيّر مع المدينة", bearingBefore, bearingAfter)
    }
}
