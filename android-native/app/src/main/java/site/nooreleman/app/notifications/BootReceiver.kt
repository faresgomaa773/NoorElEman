package site.nooreleman.app.notifications

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * إعادة الجدولة بعد أي حاجة بتلغي المنبّهات: إعادة تشغيل التليفون، تغيير
 * الوقت أو المنطقة الزمنية، تحديث التطبيق، أو منح/سحب صلاحية المنبّهات
 * الدقيقة. من غير ده التليفون بيفضل صامت بعد الريستارت.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
            -> {
                WirdReminders.schedule(context)
                PrayerNotificationScheduler.refresh(context)
            }
        }
    }
}
