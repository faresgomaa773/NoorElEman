package site.nooreleman.app.notifications

import site.nooreleman.app.prayer.Prayer
import site.nooreleman.app.prayer.PrayerCalculator
import site.nooreleman.app.prayer.PrayerLocation
import site.nooreleman.app.prayer.PrayerParams
import java.time.Instant

/** نوع التنبيه: الأذان نفسه، أو تذكير قبله. */
enum class AlarmKind { Adhan, Reminder }

/** منبّه واحد: صلاة + وقت + نوع. */
data class PrayerAlarm(
    val prayer: Prayer,
    val kind: AlarmKind,
    val atMillis: Long,
)

/** إعدادات الإشعارات اللي بتأثر على الجدولة. */
data class AlarmPreferences(
    val enabled: Boolean = true,
    val soundMode: SoundMode = SoundMode.Alert,
    val reminderMinutes: Int = 0,
) {
    companion object {
        /** التذكيرات المسموحة (دقايق قبل الصلاة). */
        val REMINDER_CHOICES = listOf(0, 5, 10, 15)
    }
}

/** صوت التنبيه: صامت / تنبيه قصير / أذان كامل. */
enum class SoundMode(val id: String) {
    Silent("silent"),
    Alert("alert"),
    Adhan("adhan"),
    ;

    companion object {
        fun fromId(id: String?): SoundMode = entries.firstOrNull { it.id == id } ?: Alert
    }
}

/**
 * حساب المنبّهات من المواقيت نفسها (نفس الحساب اللي الشاشة بتعرضه)، مش من
 * أرقام مخزّنة: الإزاحة والتذكير بيتطبقوا هنا، والترتيب بالوقت.
 */
object PrayerAlarms {

    /**
     * المنبّهات القادمة من `now`، مرتبة. بنحسب يومين لأن آخر منبّه في اليوم
     * ممكن يكون فجر بكرة.
     */
    fun upcoming(
        location: PrayerLocation,
        now: Instant,
        params: PrayerParams = PrayerParams.UmmAlQura,
        adhanOffsetMinutes: Int = 0,
        preferences: AlarmPreferences = AlarmPreferences(),
        limit: Int = 6,
    ): List<PrayerAlarm> {
        if (!preferences.enabled) return emptyList()
        val today = now.atZone(location.zone).toLocalDate()
        val alarms = mutableListOf<PrayerAlarm>()
        for (day in PrayerCalculator.days(location, today.minusDays(1), 4, params)) {
            for (prayer in Prayer.entries) {
                if (!prayer.isPrayer) continue
                val adhan = day.localTime(prayer, location.zone)
                    .plusMinutes(adhanOffsetMinutes.toLong())
                    .atDate(day.date)
                    .atZone(location.zone)
                    .toInstant()
                if (preferences.reminderMinutes > 0) {
                    val reminder = adhan.minusSeconds(preferences.reminderMinutes * 60L)
                    if (reminder.isAfter(now)) {
                        alarms += PrayerAlarm(
                            prayer = prayer,
                            kind = AlarmKind.Reminder,
                            atMillis = reminder.toEpochMilli(),
                        )
                    }
                }
                if (adhan.isAfter(now)) {
                    alarms += PrayerAlarm(
                        prayer = prayer,
                        kind = AlarmKind.Adhan,
                        atMillis = adhan.toEpochMilli(),
                    )
                }
            }
        }
        return alarms.sortedBy { it.atMillis }.take(limit)
    }

    /** معرّف ثابت لكل (صلاة، نوع) عشان الإلغاء يطابق الجدولة. */
    fun requestCode(prayer: Prayer, kind: AlarmKind): Int =
        prayer.ordinal * 2 + if (kind == AlarmKind.Adhan) 0 else 1
}
