package site.nooreleman.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import site.nooreleman.app.notifications.AlarmKind
import site.nooreleman.app.notifications.AlarmPreferences
import site.nooreleman.app.notifications.PrayerAlarms
import site.nooreleman.app.prayer.Prayer
import site.nooreleman.app.prayer.PrayerCalculator
import site.nooreleman.app.prayer.PrayerCities
import site.nooreleman.app.prayer.PrayerParams
import java.time.Instant
import java.time.LocalDate

/**
 * المنبّهات بتتحسب من نفس المواقيت اللي الشاشة بتعرضها: نفس الحساب، نفس
 * الإزاحة، ونفس ترتيب الوقت. الاختبار بيقارن أوقات المنبّهات بأوقات المواقيت
 * المحسوبة نفسها (مش بأرقام مكتوبة).
 */
class PrayerAlarmsTest {

    private val riyadh = PrayerCities.byId("riyadh")!!
    private val noon = Instant.parse("2026-12-15T10:00:00Z") // ١٣:٠٠ الرياض

    @Test
    fun theNextAlarmsAreTheRealPrayerTimesInOrder() {
        val alarms = PrayerAlarms.upcoming(riyadh, noon, PrayerParams.UmmAlQura, limit = 6)
        assertEquals(6, alarms.size)
        // مرتبة بالوقت
        assertEquals(alarms.sortedBy { it.atMillis }, alarms)
        // كلهم في المستقبل
        assertTrue(alarms.all { it.atMillis > noon.toEpochMilli() })
        // أول منبّه = العصر النهارده (الشروق مش صلاة)
        assertEquals(Prayer.Asr, alarms.first().prayer)
        assertEquals(AlarmKind.Adhan, alarms.first().kind)
        val asrDay = PrayerCalculator.days(riyadh, LocalDate.parse("2026-12-15"), 1, PrayerParams.UmmAlQura).first()
        val asr = asrDay.localTime(Prayer.Asr, riyadh.zone)
            .atDate(asrDay.date)
            .atZone(riyadh.zone)
            .toInstant()
        assertEquals("أول منبّه = وقت العصر المحسوب", asr.toEpochMilli(), alarms.first().atMillis)
    }

    @Test
    fun theOffsetMovesTheAlarmsWithTheScreenTimes() {
        val base = PrayerAlarms.upcoming(riyadh, noon, PrayerParams.UmmAlQura, limit = 1)
        val shifted = PrayerAlarms.upcoming(riyadh, noon, PrayerParams.UmmAlQura, adhanOffsetMinutes = 5, limit = 1)
        assertEquals(5 * 60_000L, shifted.first().atMillis - base.first().atMillis)
    }

    @Test
    fun aReminderComesBeforeTheAdhanByTheChosenMinutes() {
        val alarms = PrayerAlarms.upcoming(
            riyadh,
            noon,
            PrayerParams.UmmAlQura,
            preferences = AlarmPreferences(reminderMinutes = 10),
            limit = 2,
        )
        assertEquals(AlarmKind.Reminder, alarms[0].kind)
        assertEquals(AlarmKind.Adhan, alarms[1].kind)
        assertEquals(alarms[0].prayer, alarms[1].prayer)
        assertEquals(10 * 60_000L, alarms[1].atMillis - alarms[0].atMillis)
    }

    @Test
    fun turningNotificationsOffSchedulesNothing() {
        val alarms = PrayerAlarms.upcoming(
            riyadh,
            noon,
            preferences = AlarmPreferences(enabled = false),
        )
        assertTrue(alarms.isEmpty())
    }

    @Test
    fun sunriseIsNotAnAlarm() {
        val alarms = PrayerAlarms.upcoming(riyadh, noon, limit = 6)
        assertFalse("الشروق مش صلاة، مفيش منبّه ليه", alarms.any { it.prayer == Prayer.Sunrise })
    }

    @Test
    fun eachPrayerAndKindHasItsOwnRequestCode() {
        val codes = Prayer.entries.filter { it.isPrayer }
            .flatMap { p -> AlarmKind.entries.map { k -> PrayerAlarms.requestCode(p, k) } }
        assertEquals("كل (صلاة، نوع) ليها كود مختلف", codes.size, codes.distinct().size)
    }
}
