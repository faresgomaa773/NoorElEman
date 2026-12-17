package site.nooreleman.app.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import site.nooreleman.app.MainActivity
import site.nooreleman.app.R
import site.nooreleman.app.prayer.Prayer

/**
 * مستقبل المنبّه: بيعرض الإشعار (إلا لو المستخدم اختار صامت)، وبعدها بيعيد
 * جدولة الباقي — التطبيق ممكن يكون مقفول تمامًا وقتها، فالسلسلة لازم تكمّل
 * من هنا مش من الشاشة.
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != PrayerAlarmScheduler.ACTION_ALARM) return
        val prayerName = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER)
        val kindName = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_KIND)
        val prayer = Prayer.entries.firstOrNull { it.name == prayerName } ?: return
        val kind = AlarmKind.entries.firstOrNull { it.name == kindName } ?: AlarmKind.Adhan
        val settings = NotificationSettings.open(context)
        if (settings.enabled && settings.soundMode != SoundMode.Silent) {
            PrayerNotifications.show(context, prayer, kind, settings.soundMode)
        }
        PrayerNotificationScheduler.refresh(context)
    }
}

/** إنشاء القناة وعرض الإشعار. */
object PrayerNotifications {

    const val CHANNEL_ID = "prayer_times"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "مواقيت الصلاة",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "تنبيه بوقت الصلاة والتذكير قبلها"
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)
    }

    fun show(context: Context, prayer: Prayer, kind: AlarmKind, soundMode: SoundMode) {
        ensureChannel(context)
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val title = when (kind) {
            AlarmKind.Adhan -> "حان وقت ${prayer.arabicName}"
            AlarmKind.Reminder -> "باقي شوية على ${prayer.arabicName}"
        }
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText("مواقيت الصلاة — نور الإيمان")
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
        if (soundMode == SoundMode.Adhan) {
            builder.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))
            builder.setCategory(NotificationCompat.CATEGORY_ALARM)
        } else {
            builder.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
        }
        manager.notify(PrayerAlarms.requestCode(prayer, kind), builder.build())
    }
}

/** اسم الصلاة بالعربي للإشعار. */
internal val Prayer.arabicName: String
    get() = when (this) {
        Prayer.Fajr -> "الفجر"
        Prayer.Sunrise -> "الشروق"
        Prayer.Dhuhr -> "الظهر"
        Prayer.Asr -> "العصر"
        Prayer.Maghrib -> "المغرب"
        Prayer.Isha -> "العشاء"
    }
