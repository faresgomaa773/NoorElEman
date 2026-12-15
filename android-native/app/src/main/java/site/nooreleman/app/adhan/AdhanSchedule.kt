package site.nooreleman.app.adhan

import site.nooreleman.app.prayer.Prayer
import site.nooreleman.app.prayer.PrayerDay
import java.time.Instant

/**
 * المنبّهات: من المواقيت لحظات إطلاق الأذان.
 *
 * الشروق مش صلاة فمش بياخد أذان، زي ما هو مستبعد من العدّاد في خطوة ١٢-أ.
 * الترتيب دايمًا زمني، والمقارنة بـ[Instant] عشان مايتأثرش بمنطقة الجهاز.
 */
object AdhanSchedule {

    data class Trigger(val prayer: Prayer, val at: Instant)

    /** كل لحظات الأذان في الأيام المعطاة، مرتبة زمنيًا. */
    fun triggers(days: List<PrayerDay>): List<Trigger> =
        days.flatMap { day ->
            Prayer.entries.filter { it.isPrayer }.map { prayer -> Trigger(prayer, day[prayer]) }
        }.sortedBy { it.at }

    /** أقرب أذان بعد [now]، أو null لو مفيش أيام جاية. */
    fun next(days: List<PrayerDay>, now: Instant): Trigger? =
        triggers(days).firstOrNull { it.at.isAfter(now) }

    /**
     * الأذان اللي بعده بالترتيب (مش بس واحد) — بيستخدمه المجدول عشان يثبّت
     * المنبّه الجاي بعد ما واحد يضرب، من غير ما يعيد حساب المواقيت.
     */
    fun upcoming(days: List<PrayerDay>, now: Instant, limit: Int = 1): List<Trigger> {
        if (limit <= 0) return emptyList()
        return triggers(days).filter { it.at.isAfter(now) }.take(limit)
    }
}
