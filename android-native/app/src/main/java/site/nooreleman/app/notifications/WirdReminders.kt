package site.nooreleman.app.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import site.nooreleman.app.MainActivity
import site.nooreleman.app.R
import site.nooreleman.app.data.DailyGoal
import site.nooreleman.app.data.DailyWird
import java.time.ZonedDateTime

object WirdReminders {
    const val CHANNEL = "daily_wird"
    const val ENABLED = "wird-reminders"
    const val OPEN = "site.nooreleman.app.OPEN_WIRD"
    private const val ID = 7024
    val schedules = listOf(7 to 18, 8 to 19, 9 to 20)

    fun hours(store: DailyWird) = schedules.getOrNull(store.prefs.getInt("wird-hours", 1)) ?: schedules[1]

    fun next(now: ZonedDateTime, hours: Pair<Int, Int>): ZonedDateTime =
        listOf(hours.first, hours.second).map { now.toLocalDate().atTime(it, 0).atZone(now.zone) }
            .firstOrNull { it.isAfter(now) }
            ?: now.toLocalDate().plusDays(1).atTime(hours.first, 0).atZone(now.zone)

    fun pending(store: DailyWird, now: ZonedDateTime, hour: Int): List<DailyGoal> {
        val (morning, evening) = hours(store)
        if (hour != morning && hour != evening || now.hour !in hour..(hour + 1)) return emptyList()
        val goals = if (hour == morning) listOf(DailyGoal.Morning)
            else listOf(DailyGoal.Evening, DailyGoal.Dua, DailyGoal.Hadith)
        return goals.filterNot { store.isDone(it, now.toLocalDate()) }
    }

    fun allowed(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        return manager.areNotificationsEnabled() &&
            manager.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun schedule(context: Context, now: ZonedDateTime = ZonedDateTime.now()) {
        val store = DailyWird.open(context)
        val alarm = context.getSystemService(AlarmManager::class.java) ?: return
        val time = next(now, hours(store))
        val intent = Intent(context, WirdReceiver::class.java).putExtra("at", time.toInstant().toEpochMilli())
        val token = PendingIntent.getBroadcast(context, ID, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        alarm.cancel(token)
        if (!store.prefs.getBoolean(ENABLED, false)) {
            context.getSystemService(NotificationManager::class.java)?.cancel(ID)
            return
        }
        // An approximate reminder tolerates Doze and requires no exact-alarm permission.
        alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, time.toInstant().toEpochMilli(), token)
    }

    fun deliver(context: Context, at: Long, now: ZonedDateTime) {
        val store = DailyWird.open(context)
        if (!store.prefs.getBoolean(ENABLED, false) || !allowed(context)) return
        if (at <= 0L || at > now.toInstant().toEpochMilli()) return
        val expected = java.time.Instant.ofEpochMilli(at).atZone(now.zone)
        if (expected.toLocalDate() != now.toLocalDate()) return
        val remaining = pending(store, now, expected.hour)
        val slot = "${expected.toLocalDate()}-${expected.hour < 12}"
        if (remaining.isEmpty() || store.prefs.getString("last-reminder", null) == slot) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED) return
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "تذكير الورد اليومي", NotificationManager.IMPORTANCE_LOW))
        val open = PendingIntent.getActivity(context, ID, Intent(context, MainActivity::class.java)
            .setAction(OPEN).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification).setContentTitle("باقي ورد اليوم")
            .setContentText(remaining.joinToString("، ") { it.title })
            .setContentIntent(open).setAutoCancel(true).setSilent(true).build()
        manager.notify(ID, notification)
        store.prefs.edit().putString("last-reminder", slot).apply()
    }
}

class WirdReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val now = ZonedDateTime.now()
        val at = intent.getLongExtra("at", 0L)
        WirdReminders.schedule(context, now)
        WirdReminders.deliver(context, at, now)
    }
}
