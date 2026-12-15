package site.nooreleman.app

import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import site.nooreleman.app.data.PrayerPreferences
import site.nooreleman.app.prayer.PrayerCities

/**
 * مش اختبار منطق: بيفتح شاشة المواقيت على الجهاز ويسيبها مفتوحة مدة كافية
 * عشان الـCI ياخد لقطة شاشة حقيقية بـ`adb exec-out screencap -p` من بره
 * التطبيق. المدينة بتيجي كوسيط للـinstrumentation (`-e city cairo`)، فبنقدر
 * ناخد لقطتين من نفس الاختبار: مكة والقاهرة.
 *
 * الاختبار ده مستثنى من تشغيل gradle العادي
 * (`notClass` في الـworkflow) وبيتشغّل لوحده من السكربت.
 */
@RunWith(AndroidJUnit4::class)
class PrayerScreenshotHoldTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun holdThePrayerScreenOpen() {
        val cityId = InstrumentationRegistry.getArguments().getString("city") ?: "makkah"
        val city = PrayerCities.byId(cityId) ?: error("مدينة مش معروفة: $cityId")

        PrayerPreferences.open(rule.activity).select(city)
        rule.activityRule.scenario.recreate()
        rule.waitForIdle()
        rule.onNodeWithTag("tab-prayer").performClick()
        rule.waitUntil(timeoutMillis = 20_000) {
            rule.onAllNodesWithTag("prayer-next-name").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithTag("prayer-city").assertTextEquals(city.name)

        Thread.sleep(HOLD_MILLIS)
    }

    private companion object {
        /** مدة الإمساك: الـCI بياخد اللقطة بعد ٢٠ ثانية من بدء التشغيل. */
        const val HOLD_MILLIS = 45_000L
    }
}
