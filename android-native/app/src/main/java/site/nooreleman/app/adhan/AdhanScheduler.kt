package site.nooreleman.app.adhan

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import site.nooreleman.app.data.AdhanPreferences
import site.nooreleman.app.data.PrayerPreferences
import site.nooreleman.app.prayer.PrayerCalculator
import site.nooreleman.app.prayer.PrayerLocation
import site.nooreleman.app.prayer.PrayerSchedule
import java.time.Instant
import java.time.ZoneId

/**
 * حالة أذونات الجهاز كما هي الآن. مفصولة عن [AdhanPermissions] النقي عشان
 * المنطق يتختبر من غير أندرويد، والقراءة الحقيقية تبقى هنا بس.
 */
object AdhanDevice {

    fun state(context: Context): AdhanPermissionState {
        val notifications = context.getSystemService(NotificationManager::class.java)
            ?.areNotificationsEnabled() ?: false
        val alarms = context.getSystemService(AlarmManager::class.java)
        val power = context.getSystemService(PowerManager::class.java)
        return AdhanPermissionState(
            sdkInt = Build.VERSION.SDK_INT,
            notificationsGranted = notifications,
            canScheduleExactAlarms = alarms != null && AdhanAlarms.canScheduleExact(alarms),
            ignoringBatteryOptimizations = power?.isIgnoringBatteryOptimizations(context.packageName) == true,
        )
    }

    fun readiness(context: Context): AdhanReadiness = AdhanPermissions.assess(state(context))
}

/**
 * الجدولة الفعلية: بيقرا المدينة المختارة، بيحسب أقرب صلاة جاية، وبيثبّت منبّه
 * واحد عليها. بيتنادى من الشاشة، ومن مستقبل المنبّه بعد ما يضرب، ومن مستقبل
 * الإقلاع بعد ريستارت الجهاز.
 */
object AdhanScheduler {

    /** المواقيت اللي بنحسب عليها: أمس والنهارده وبكرة، عشان الأذان الجاي يبقى موجود دايمًا. */
    private const val DAYS_BEFORE = 1
    private const val DAYS_COUNT = 3

    fun nextTrigger(context: Context, location: PrayerLocation, now: Instant): AdhanSchedule.Trigger? {
        val today = now.atZone(location.zone).toLocalDate()
        val days = PrayerCalculator.days(location, today.minusDays(DAYS_BEFORE.toLong()), DAYS_COUNT)
        return AdhanSchedule.next(days, now)
    }

    /**
     * بيثبّت المنبّه الجاي. بيرجع اللحظة اللي اتثبتت، أو null لو مفيش مواقيت
     * متاحة (جوه الدائرة القطبية) أو النظام رفض الجدولة.
     */
    fun scheduleNext(context: Context, now: Instant): AdhanSchedule.Trigger? {
        val location = PrayerPreferences.open(context).location(ZoneId.systemDefault())
        val trigger = nextTrigger(context, location, now) ?: return null
        val mode = AdhanDevice.readiness(context).alarmMode
        return if (AdhanAlarms.schedule(context, trigger, mode)) trigger else null
    }

    /** إلغاء المنبّه الجاي — لما المستخدم يطفي الأذان أو يغيّر المدينة. */
    fun cancel(context: Context, now: Instant) {
        val location = PrayerPreferences.open(context).location(ZoneId.systemDefault())
        nextTrigger(context, location, now)?.let { AdhanAlarms.cancel(context, it.prayer) }
    }

    /** الصوت اللي هيشتغل فعلًا للصلاة الجاية، ومعاه سبب أي رجوع لـ«تنبيه». */
    fun playback(context: Context, fileExists: (String) -> Boolean): AdhanPlayback {
        val prefs = AdhanPreferences.open(context)
        val catalog = AdhanCatalog.load(context)
        val selected = AdhanCatalog.resolve(catalog.sounds, prefs.selectedSoundId)
        return AdhanPlaybackPlan.plan(selected, prefs.selection, fileExists)
    }
}
