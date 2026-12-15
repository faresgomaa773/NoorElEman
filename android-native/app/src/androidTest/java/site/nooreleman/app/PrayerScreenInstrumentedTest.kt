package site.nooreleman.app

import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import site.nooreleman.app.data.PrayerPreferences
import site.nooreleman.app.prayer.Prayer
import site.nooreleman.app.prayer.PrayerCalculator
import site.nooreleman.app.prayer.PrayerCities
import site.nooreleman.app.prayer.PrayerLocation
import site.nooreleman.app.ui.prayer.PrayerFormat
import java.time.LocalDate

/**
 * شاشة المواقيت على إيموليتور حقيقي.
 *
 * الاختبارين بيفحصوا حاجتين مختلفتين: الأول بيقارن **كل وقت معروض** بحساب المحرك
 * ليوم الجهاز النهارده في منطقة المدينة، والتاني بيتأكد إن تغيير المدينة بيغيّر
 * الأرقام نفسها مش الاسم بس. قبل كده الاتنين كانوا بيفحصوا اسم المدينة، يعني رقم
 * غلط على الشاشة كان بيعدّي.
 */
@RunWith(AndroidJUnit4::class)
class PrayerScreenInstrumentedTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun prayerScreenShowsTodaysTimesForTheSavedCity() {
        val city = openPrayerScreen("makkah")
        val today = LocalDate.now(city.zone)
        val day = PrayerCalculator.day(city, today) ?: error("مفيش مواقيت لـ${city.id} في $today")
        Prayer.entries.forEach { prayer ->
            val expected = PrayerFormat.clock(day.localTime(prayer, city.zone))
            assertPrayerRowShows(prayer, expected, "${city.id} $today")
        }
    }

    @Test
    fun changingTheCityChangesTheNameAndTheTimes() {
        val makkah = openPrayerScreen("makkah")
        val makkahFajr = expectedClock(makkah, Prayer.Fajr)
        assertPrayerRowShows(Prayer.Fajr, makkahFajr, makkah.id)

        val cairo = openPrayerScreen("cairo")
        rule.onNodeWithTag("prayer-city").assertTextEquals("القاهرة")
        val cairoFajr = expectedClock(cairo, Prayer.Fajr)
        assertPrayerRowShows(Prayer.Fajr, cairoFajr, cairo.id)

        assertTrue(
            "فجر مكة ($makkahFajr) وفجر القاهرة ($cairoFajr) طلعوا نفس الحاجة، فالتغيير مش ظاهر",
            makkahFajr != cairoFajr,
        )
    }

    private fun expectedClock(city: PrayerLocation, prayer: Prayer): String {
        val today = LocalDate.now(city.zone)
        val day = PrayerCalculator.day(city, today) ?: error("مفيش مواقيت لـ${city.id} في $today")
        return PrayerFormat.clock(day.localTime(prayer, city.zone))
    }

    private fun assertPrayerRowShows(prayer: Prayer, expected: String, where: String) {
        rule.onNodeWithTag("prayer-row-${prayer.name.lowercase()}", useUnmergedTree = true)
            .assert(
                hasAnyDescendant(hasText(expected)),
                { "صف ${prayer.name} مش فيه الوقت المتوقع $expected ($where)" },
            )
    }

    private fun openPrayerScreen(cityId: String): PrayerLocation {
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
        return city
    }
}
