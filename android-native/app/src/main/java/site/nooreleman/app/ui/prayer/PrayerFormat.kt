package site.nooreleman.app.ui.prayer

import site.nooreleman.app.prayer.HijriDates
import site.nooreleman.app.prayer.Prayer
import site.nooreleman.app.ui.theme.arabicDigits
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

/**
 * نصوص شاشة المواقيت: أسماء الصلوات، الساعات، والتواريخ.
 * كل الأرقام بتتحول لأرقام عربية هندية زي باقي شاشات التطبيق.
 */
object PrayerFormat {

    private val PRAYER_NAMES = mapOf(
        Prayer.Fajr to "الفجر",
        Prayer.Sunrise to "الشروق",
        Prayer.Dhuhr to "الظهر",
        Prayer.Asr to "العصر",
        Prayer.Maghrib to "المغرب",
        Prayer.Isha to "العشاء",
    )

    private val GREGORIAN_MONTHS = listOf(
        "يناير",
        "فبراير",
        "مارس",
        "أبريل",
        "مايو",
        "يونيو",
        "يوليو",
        "أغسطس",
        "سبتمبر",
        "أكتوبر",
        "نوفمبر",
        "ديسمبر",
    )

    fun name(prayer: Prayer): String = PRAYER_NAMES.getValue(prayer)

    /** ساعة ١٢ بالعربي: «٤:٥٥ ص». */
    fun clock(time: LocalTime): String {
        val hour = time.hour % 12
        val shown = if (hour == 0) 12 else hour
        val suffix = if (time.hour < 12) "ص" else "م"
        val minute = time.minute.toString().padStart(2, '0')
        return "${arabicDigits("$shown:$minute")} $suffix"
    }

    /** العدّاد التنازلي: «٠١:٢٣:٤٥». */
    fun countdown(remaining: Duration): String {
        val total = remaining.seconds.coerceAtLeast(0)
        val hours = total / 3600
        val minutes = (total % 3600) / 60
        val seconds = total % 60
        return arabicDigits(String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds))
    }

    fun gregorian(date: LocalDate): String =
        arabicDigits("${date.dayOfMonth} ${GREGORIAN_MONTHS[date.monthValue - 1]} ${date.year}")

    fun hijri(label: String?): String? = label?.let { arabicDigits(it) }

    fun weekday(date: LocalDate): String = HijriDates.weekday(date)
}
