package site.nooreleman.app

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import site.nooreleman.app.data.PrayerPreferences
import site.nooreleman.app.notifications.BootReceiver
import site.nooreleman.app.notifications.NotificationSettings
import site.nooreleman.app.prayer.PrayerCities

/**
 * إعادة الجدولة بعد إعادة تشغيل التليفون: من غير كده التطبيق بيفضل صامت بعد
 * أي ريستارت، وده أشهر عيب في تطبيقات المواقيت.
 *
 * الاختبار بيدّي الـreceiver الـintent مباشرة، وبيتحقق كمان إن الـreceiver
 * متسجّل في المانيفست لـBOOT_COMPLETED — الاتنين مطلوبين: منطق شغّال +
 * تسجيل موجود.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BootReceiverTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val manager: AlarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private fun fire(action: String) {
        BootReceiver().onReceive(context, Intent(action))
    }

    @Test
    fun bootCompletedReschedulesTheAlarms() {
        PrayerPreferences.open(context).select(PrayerCities.byId("riyadh")!!)
        NotificationSettings.open(context).enabled = true

        fire(Intent.ACTION_BOOT_COMPLETED)

        val scheduled = shadowOf(manager).scheduledAlarms
        assertTrue("بعد الريستارت لازم يكون فيه منبّهات، العدد=${scheduled.size}", scheduled.isNotEmpty())
    }

    @Test
    fun aTimezoneChangeReschedulesToo() {
        PrayerPreferences.open(context).select(PrayerCities.byId("cairo")!!)
        fire(Intent.ACTION_TIMEZONE_CHANGED)
        assertTrue(shadowOf(manager).scheduledAlarms.isNotEmpty())
    }

    @Test
    fun thePermissionChangeBroadcastReschedules() {
        PrayerPreferences.open(context).select(PrayerCities.byId("riyadh")!!)
        fire(AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED)
        assertTrue(shadowOf(manager).scheduledAlarms.isNotEmpty())
    }

    /** التسجيل نفسه: من غيره الـreceiver عمره ما هيتنده في تليفون حقيقي. */
    @Test
    fun theReceiverIsRegisteredForBootInTheManifest() {
        val query = Intent(Intent.ACTION_BOOT_COMPLETED).setPackage(context.packageName)
        val receivers = context.packageManager.queryBroadcastReceivers(query, 0).map { it.activityInfo.name }
        assertTrue(
            "BootReceiver مش متسجّل لـBOOT_COMPLETED في المانيفست: $receivers",
            receivers.any { it.endsWith("notifications.BootReceiver") },
        )
    }
}
