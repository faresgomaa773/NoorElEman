package site.nooreleman.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import site.nooreleman.app.adhan.AdhanSchedule
import site.nooreleman.app.prayer.Prayer
import site.nooreleman.app.prayer.PrayerCalculator
import site.nooreleman.app.prayer.PrayerCities
import java.time.Instant
import java.time.LocalDate

/**
 * لحظات إطلاق الأذان: الشروق مش صلاة فمش بياخد أذان، والترتيب زمني، وبعد
 * العشاء الأذان الجاي هو فجر بكرة.
 */
class AdhanScheduleTest {

    private val makkah = PrayerCities.byId("makkah")!!
    private val days = PrayerCalculator.days(makkah, LocalDate.parse("2026-12-15"), 2)

    @Test
    fun sunriseNeverGetsAnAdhan() {
        val triggers = AdhanSchedule.triggers(days)
        assertTrue(triggers.isNotEmpty())
        assertTrue(triggers.none { it.prayer == Prayer.Sunrise })
        assertEquals(triggers.sortedBy { it.at }, triggers)
    }

    @Test
    fun theNextTriggerIsTheFirstPrayerAfterNow() {
        // ١٣:٠٧:٤٢ بتوقيت مكة = ١٠:٠٧:٤٢ UTC، فالجاي هو عصر النهارده.
        val next = AdhanSchedule.next(days, Instant.parse("2026-12-15T10:07:42Z"))!!
        assertEquals(Prayer.Asr, next.prayer)
        assertEquals(days[0][Prayer.Asr], next.at)
    }

    @Test
    fun afterIshaTheNextTriggerIsTomorrowFajr() {
        // ٢١:٠٠ بتوقيت مكة = ١٨:٠٠ UTC، أي بعد العشاء.
        val next = AdhanSchedule.next(days, Instant.parse("2026-12-15T18:00:00Z"))!!
        assertEquals(Prayer.Fajr, next.prayer)
        assertEquals(days[1][Prayer.Fajr], next.at)
    }

    @Test
    fun upcomingKeepsTheOrderAndTheLimit() {
        val list = AdhanSchedule.upcoming(days, Instant.parse("2026-12-15T10:07:42Z"), limit = 3)
        assertEquals(listOf(Prayer.Asr, Prayer.Maghrib, Prayer.Isha), list.map { it.prayer })
        assertTrue(AdhanSchedule.upcoming(days, Instant.parse("2026-12-15T10:07:42Z"), limit = 0).isEmpty())
    }

    @Test
    fun noTriggersAfterTheLastDayReturnsNull() {
        val last = AdhanSchedule.triggers(days).last().at
        assertNull(AdhanSchedule.next(days, last.plusSeconds(1)))
    }
}
