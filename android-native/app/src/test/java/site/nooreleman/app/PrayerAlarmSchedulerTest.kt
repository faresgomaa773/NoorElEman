package site.nooreleman.app

import android.app.AlarmManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import site.nooreleman.app.notifications.AlarmKind
import site.nooreleman.app.notifications.ExactnessMode
import site.nooreleman.app.notifications.PrayerAlarm
import site.nooreleman.app.notifications.ExactAlarmPermission
import site.nooreleman.app.notifications.PrayerAlarmScheduler
import site.nooreleman.app.prayer.Prayer

/**
 * الجدولة الفعلية على `AlarmManager`: مسار دقيق ومسار متدهور.
 *
 * العيب المزروع اللي البوابة دي بتمسكه: لو الكود اعتمد على وجود الصلاحية
 * (أو نسي فحص `canScheduleExactAlarms`) المسار المتدهور بيتكسر، والمستخدم
 * بيبقى فاكر إن عنده منبّهات دقيقة وهي مش كده.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PrayerAlarmSchedulerTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val manager: AlarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private class FakePermission(private val allowed: Boolean) : ExactAlarmPermission {
        override fun allowed(): Boolean = allowed
    }

    private fun scheduler(exact: Boolean) = PrayerAlarmScheduler(context, FakePermission(exact))

    private fun alarms(count: Int = 3): List<PrayerAlarm> =
        (0 until count).map { i ->
            PrayerAlarm(Prayer.entries[i + 1], AlarmKind.Adhan, 1_800_000_000_000L + i * 3_600_000L)
        }

    @Test
    fun withThePermissionEveryAlarmIsExact() {
        val report = scheduler(exact = true).schedule(alarms(3))
        assertEquals(ExactnessMode.Exact, report.mode)
        assertFalse(report.degraded)
        assertEquals(3, report.scheduled)
        assertEquals("لازم يكونوا مسجّلين فعلًا على AlarmManager", 3, shadowOf(manager).scheduledAlarms.size)
    }

    @Test
    fun withoutThePermissionItDegradesToAWindowAndSaysSo() {
        val scheduler = scheduler(exact = false)
        assertFalse("الصلاحية مش موجودة", scheduler.exactAllowed())
        val report = scheduler.schedule(alarms(3))
        assertEquals(ExactnessMode.Inexact, report.mode)
        assertTrue("لازم يقول إنه متدهور", report.degraded)
        assertEquals("ومايسيبش الصلاة تفوت بصمت: ٣ منبّهات برضه", 3, report.scheduled)
        assertEquals(3, shadowOf(manager).scheduledAlarms.size)
    }

    @Test
    fun reschedulingCancelsTheOldOnesFirst() {
        val scheduler = scheduler(exact = true)
        scheduler.schedule(alarms(3))
        scheduler.schedule(alarms(2))
        assertEquals("الجدولة الجديدة بتمسح القديمة", 2, shadowOf(manager).scheduledAlarms.size)
    }
}
