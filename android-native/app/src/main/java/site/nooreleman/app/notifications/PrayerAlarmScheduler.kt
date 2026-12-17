package site.nooreleman.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import site.nooreleman.app.data.PrayerPreferences
import site.nooreleman.app.data.SettingsPreferences
import site.nooreleman.app.prayer.CalculationMethods
import site.nooreleman.app.prayer.Prayer
import java.time.Instant
import java.time.ZoneId

/** هل المنبّهات دقيقة ولا نافذة (تدهور)؟ */
enum class ExactnessMode { Exact, Inexact }

/** نتيجة الجدولة: الوضع وعدد المنبّهات. */
data class ScheduleReport(
    val mode: ExactnessMode,
    val scheduled: Int,
) {
    val degraded: Boolean get() = mode == ExactnessMode.Inexact
}

/**
 * جدولة منبّهات الصلاة.
 *
 * الأساس `setAlarmClock` (النظام مايعدّلش وقته وبيخرج من Doze لو لزم). لو
 * الصلاحية مش موجودة — أو المستخدم شالها — بننزل لـ`setWindow` بنافذة ١٥
 * دقيقة، وبنرجّع `degraded=true` عشان الشاشة تقول للمستخدم إن الإشعار ممكن
 * يتأخر، بدل ما الصلاة تفوت بصمت.
 */
class PrayerAlarmScheduler(
    private val context: Context,
    private val permission: ExactAlarmPermission = SystemExactAlarmPermission(context),
) {

    private val manager: AlarmManager? =
        context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    /** هل النظام بيسمح بمنبّهات دقيقة دلوقتي؟ (بيتفحص في كل جدولة، مش مرة واحدة) */
    fun exactAllowed(): Boolean = permission.allowed()

    fun schedule(alarms: List<PrayerAlarm>): ScheduleReport {
        val alarmManager = manager ?: return ScheduleReport(ExactnessMode.Inexact, 0)
        cancelAll()
        val exact = exactAllowed()
        alarms.forEach { alarm ->
            val operation = pendingIntent(alarm)
            if (exact) {
                alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(alarm.atMillis, operation), operation)
            } else {
                alarmManager.setWindow(
                    AlarmManager.RTC_WAKEUP,
                    alarm.atMillis,
                    INEXACT_WINDOW_MILLIS,
                    operation,
                )
            }
        }
        return ScheduleReport(
            mode = if (exact) ExactnessMode.Exact else ExactnessMode.Inexact,
            scheduled = alarms.size,
        )
    }

    fun cancelAll() {
        val alarmManager = manager ?: return
        Prayer.entries.forEach { prayer ->
            AlarmKind.entries.forEach { kind ->
                alarmManager.cancel(pendingIntent(PrayerAlarm(prayer, kind, 0L)))
            }
        }
    }

    private fun pendingIntent(alarm: PrayerAlarm): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java)
            .setAction(ACTION_ALARM)
            .putExtra(EXTRA_PRAYER, alarm.prayer.name)
            .putExtra(EXTRA_KIND, alarm.kind.name)
        return PendingIntent.getBroadcast(
            context,
            PrayerAlarms.requestCode(alarm.prayer, alarm.kind),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val ACTION_ALARM = "site.nooreleman.app.ACTION_PRAYER_ALARM"
        const val EXTRA_PRAYER = "prayer"
        const val EXTRA_KIND = "kind"

        /** نافذة التدهور: النظام ممكن يأخرها أكتر في Doze. */
        const val INEXACT_WINDOW_MILLIS = 15 * 60 * 1000L
    }
}

/** صلاحية المنبّهات الدقيقة، خلف واجهة عشان الاختبار يتحكم فيها. */
interface ExactAlarmPermission {
    fun allowed(): Boolean
}

/** الفحص الحقيقي: أندرويد ١٢+ محتاج صلاحية، و١٤+ مش ممنوحة افتراضيًا. */
class SystemExactAlarmPermission(private val context: Context) : ExactAlarmPermission {
    override fun allowed(): Boolean {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }
}

/**
 * إعادة الجدولة من التفضيلات المحفوظة. بتتنده من: فتح التطبيق، المنبّه نفسه
 * بعد ما يفوت (عشان السلسلة تكمّل)، وإعادة التشغيل/تغيير الوقت/المنطقة.
 */
object PrayerNotificationScheduler {

    fun refresh(context: Context, now: Instant = Instant.now()): ScheduleReport {
        val settings = NotificationSettings.open(context)
        val city = PrayerPreferences.open(context).location(ZoneId.systemDefault())
        val appSettings = SettingsPreferences.open(context)
        val alarms = PrayerAlarms.upcoming(
            location = city,
            now = now,
            params = CalculationMethods.byId(appSettings.calculationMethod),
            adhanOffsetMinutes = appSettings.adhanOffsetMinutes,
            preferences = settings.alarmPreferences(),
        )
        return PrayerAlarmScheduler(context).schedule(alarms)
    }
}
