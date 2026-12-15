package site.nooreleman.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import site.nooreleman.app.prayer.Prayer
import site.nooreleman.app.prayer.PrayerCalculator
import site.nooreleman.app.prayer.PrayerCities
import site.nooreleman.app.prayer.PrayerSchedule
import java.time.Instant
import java.time.LocalDate

/** «الصلاة القادمة» والعدّاد: الاختيار الصح قبل الفجر، وسط اليوم، وبعد العشاء. */
class PrayerScheduleTest {

    private val dammam = PrayerCities.byId("dammam")!!
    private val today = LocalDate.parse("2026-12-15")
    private val days = PrayerCalculator.days(dammam, today.minusDays(1), 3)

    @Test
    fun beforeFajrTheNextPrayerIsTodayFajr() {
        val next = PrayerSchedule.next(days, Instant.parse("2026-12-15T00:30:00Z"))!!
        assertEquals(Prayer.Fajr, next.prayer)
        assertEquals(days.first { it.date == today }[Prayer.Fajr], next.at)
        assertEquals(Prayer.Isha, next.previousPrayer)
    }

    @Test
    fun midDayTheNextPrayerIsAsr() {
        val next = PrayerSchedule.next(days, Instant.parse("2026-12-15T10:00:00Z"))!!
        assertEquals(Prayer.Asr, next.prayer)
        assertEquals(Prayer.Dhuhr, next.previousPrayer)
        assertEquals(90L * 60, next.remaining.seconds)
        assertTrue("التقدّم بين الظهر والعصر: ${next.progress}", next.progress in 0.4f..0.55f)
    }

    @Test
    fun afterIshaTheNextPrayerIsTomorrowFajr() {
        val next = PrayerSchedule.next(days, Instant.parse("2026-12-15T17:00:00Z"))!!
        assertEquals(Prayer.Fajr, next.prayer)
        assertEquals(Prayer.Isha, next.previousPrayer)
        assertTrue(next.at.isAfter(Instant.parse("2026-12-15T17:00:00Z")))
    }

    @Test
    fun sunriseIsNeverTheNextPrayer() {
        val start = Instant.parse("2026-12-14T21:00:00Z")
        (0..(24 * 60) step 7).forEach { minute ->
            val next = PrayerSchedule.next(days, start.plusSeconds(minute * 60L))
            assertNotNull("لازم تبقى فيه صلاة قادمة عند الدقيقة $minute", next)
            assertNotEquals(Prayer.Sunrise, next!!.prayer)
        }
    }

    @Test
    fun progressAndRemainingStayInRange() {
        val start = Instant.parse("2026-12-14T21:00:00Z")
        (0..(24 * 60) step 11).forEach { minute ->
            val next = PrayerSchedule.next(days, start.plusSeconds(minute * 60L))!!
            assertTrue("تقدّم بره المدى: ${next.progress}", next.progress in 0f..1f)
            assertTrue("باقي سالب: ${next.remaining}", !next.remaining.isNegative)
        }
    }
}
