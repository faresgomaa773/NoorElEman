package site.nooreleman.app.prayer

import java.time.Duration
import java.time.Instant

/**
 * الصلاة القادمة والعدّاد بتاعها.
 *
 * الشروق مش صلاة، فمش داخل في العدّاد: العدّاد بيمشي من صلاة لصلاة.
 * بناخد أيام قبل وبعد النهارده عشان الحالة تفضل صح بعد العشاء (الصلاة القادمة
 * بقت فجر بكرة) وقبل الفجر (الصلاة اللي فاتت كانت عشاء إمبارح).
 */
data class NextPrayer(
    val prayer: Prayer,
    val at: Instant,
    val previousPrayer: Prayer?,
    val previousAt: Instant?,
    val remaining: Duration,
    val progress: Float,
)

object PrayerSchedule {

    fun next(days: List<PrayerDay>, now: Instant): NextPrayer? {
        val moments = days
            .flatMap { day -> Prayer.entries.filter { it.isPrayer }.map { prayer -> prayer to day[prayer] } }
            .sortedBy { it.second }
        val index = moments.indexOfFirst { it.second.isAfter(now) }
        if (index < 0) return null

        val (prayer, at) = moments[index]
        val previous = moments.getOrNull(index - 1)
        val span = previous?.let { Duration.between(it.second, at).toMillis() } ?: 0L
        val progress = if (previous == null || span <= 0L) {
            0f
        } else {
            (Duration.between(previous.second, now).toMillis().toFloat() / span.toFloat()).coerceIn(0f, 1f)
        }
        return NextPrayer(
            prayer = prayer,
            at = at,
            previousPrayer = previous?.first,
            previousAt = previous?.second,
            remaining = Duration.between(now, at),
            progress = progress,
        )
    }
}
