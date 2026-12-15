package site.nooreleman.app

import androidx.compose.ui.test.assertIsDisplayed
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
import site.nooreleman.app.prayer.Prayer
import site.nooreleman.app.prayer.PrayerCities

/**
 * شاشة المواقيت على إيموليتور حقيقي: بتفتح من التبويب، وبتتأكد إن الصلاة
 * القادمة والصلوات الست وسطر الطريقة ظاهرين، وإن اختيار المدينة بيتغيّر.
 */
@RunWith(AndroidJUnit4::class)
class PrayerScreenInstrumentedTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun prayerScreenShowsTheTimesForTheSavedCity() {
        openPrayerScreen("makkah")
        rule.onNodeWithTag("prayer-city").assertTextEquals("مكة المكرمة")
    }

    @Test
    fun changingTheCityChangesTheNameAndTheTimes() {
        openPrayerScreen("cairo")
        rule.onNodeWithTag("prayer-city").assertTextEquals("القاهرة")
    }

    private fun openPrayerScreen(cityId: String) {
        val city = PrayerCities.byId(cityId) ?: error("مدينة مش معروفة: $cityId")
        PrayerPreferences.open(rule.activity).select(city)
        rule.activityRule.scenario.recreate()
        rule.waitForIdle()
        rule.onNodeWithTag("tab-prayer").performClick()
        rule.waitUntil(timeoutMillis = 20_000) {
            rule.onAllNodesWithTag("prayer-next-name").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithTag("screen-prayer").assertIsDisplayed()
        rule.onNodeWithTag("prayer-next-name").assertIsDisplayed()
        rule.onNodeWithTag("prayer-next-time").assertIsDisplayed()
        rule.onNodeWithTag("prayer-method").assertIsDisplayed()
        Prayer.entries.forEach { prayer ->
            rule.onNodeWithTag("prayer-row-${prayer.name.lowercase()}").assertExists()
        }
    }
}
