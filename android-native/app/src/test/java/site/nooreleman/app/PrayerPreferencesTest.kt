package site.nooreleman.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.data.PrayerPreferences
import java.time.ZoneId

/** المدينة المختارة: الافتراضي من منطقة الجهاز، والحفظ على الجهاز. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PrayerPreferencesTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val preferences = PrayerPreferences.open(context)

    @Test
    fun withoutAChoiceTheCityComesFromTheDeviceZone() {
        assertNull(preferences.selectedCityId)
        assertEquals("makkah", preferences.location(ZoneId.of("Asia/Riyadh")).id)
        assertEquals("cairo", preferences.location(ZoneId.of("Africa/Cairo")).id)
        assertEquals("london", preferences.location(ZoneId.of("Europe/London")).id)
    }

    @Test
    fun unknownZoneFallsBackToMakkah() {
        assertEquals("makkah", preferences.location(ZoneId.of("Europe/Berlin")).id)
    }

    @Test
    fun choiceSurvivesANewInstance() {
        preferences.select(site.nooreleman.app.prayer.PrayerCities.byId("dammam")!!)
        assertEquals("dammam", preferences.selectedCityId)
        val reopened = PrayerPreferences.open(context)
        assertEquals("dammam", reopened.selectedCityId)
        assertEquals("الدمام", reopened.location(ZoneId.of("Asia/Riyadh")).name)
    }
}
