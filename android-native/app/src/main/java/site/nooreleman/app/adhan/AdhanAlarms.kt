package site.nooreleman.app.adhan

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import site.nooreleman.app.prayer.Prayer

/**
 * جدولة المنبّهات. كل اللي هنا لفه حوالين [AlarmManager]؛ القرارات نفسها
 * (إمتى، ودقيق ولا لأ، ومين يستاهل أذان) في [AdhanSchedule] و[AdhanPermissions].
 *
 * منبّه واحد بس في أي لحظة: لما يضرب، المستقبل بيجدول اللي بعده. كده لو الجدولة
 * اتلغت أو التطبيق اتقفل، مفيش طابور منبّهات قديمة بتضرب في نفس الوقت.
 */
object AdhanAlarms {

    const val ACTION_FIRE = "site.nooreleman.app.adhan.FIRE"
    const val EXTRA_PRAYER = "prayer"

    private const val REQUEST_CODE = 1201

    fun fireIntent(context: Context, prayer: Prayer): Intent =
        Intent(context, AdhanAlarmReceiver::class.java)
            .setAction(ACTION_FIRE)
            .putExtra(EXTRA_PRAYER, prayer.name)

    fun pendingIntent(context: Context, prayer: Prayer): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            fireIntent(context, prayer),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    /**
     * بيجدول [trigger]. بيرجع false لو النظام رفض الجدولة (زي إذن المنبّهات
     * الدقيقة اللي اتلغى من المستخدم بعد ما حسبنا الحالة).
     */
    fun schedule(context: Context, trigger: AdhanSchedule.Trigger, mode: AlarmMode): Boolean {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return false
        val pending = pendingIntent(context, trigger.prayer)
        return try {
            if (mode == AlarmMode.Exact && canScheduleExact(alarms)) {
                // ميعاد الصلاة مش قابل للتأجيل، فالمنبّه بيصحّي الجهاز من Doze.
                alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger.at.toEpochMilli(), pending)
            } else {
                alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, trigger.at.toEpochMilli(), pending)
            }
            true
        } catch (e: SecurityException) {
            false
        }
    }

    fun cancel(context: Context, prayer: Prayer) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        alarms.cancel(pendingIntent(context, prayer))
    }

    fun canScheduleExact(alarms: AlarmManager): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()
}
