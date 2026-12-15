package site.nooreleman.app.prayer

import java.time.DateTimeException
import java.time.LocalDate
import java.time.temporal.ChronoField
import java.time.chrono.HijrahDate

/**
 * التاريخ الهجري بتقويم أم القرى، زي ما بيتكتب في الشاشة.
 *
 * المصدر هو تقويم جاوا نفسه (`HijrahDate` بنسخة أم القرى)، يعني الحساب على
 * الجهاز ومن غير شبكة. لو التقويم مش موجود على الجهاز لأي سبب بترجع null،
 * والشاشة بتعرض التاريخ الميلادي لوحده بدل ما تعرض تاريخ غلط.
 */
object HijriDates {

    private val MONTHS = listOf(
        "محرم",
        "صفر",
        "ربيع الأول",
        "ربيع الآخر",
        "جمادى الأولى",
        "جمادى الآخرة",
        "رجب",
        "شعبان",
        "رمضان",
        "شوال",
        "ذو القعدة",
        "ذو الحجة",
    )

    private val WEEKDAYS = listOf(
        "الاثنين",
        "الثلاثاء",
        "الأربعاء",
        "الخميس",
        "الجمعة",
        "السبت",
        "الأحد",
    )

    fun of(date: LocalDate): HijrahDate? = try {
        HijrahDate.from(date)
    } catch (e: DateTimeException) {
        null
    }

    /** هل اليوم ده جوه رمضان؟ عليه بتتعلّق قاعدة العشاء ١٢٠ دقيقة. */
    fun isRamadan(date: LocalDate): Boolean = of(date)?.get(ChronoField.MONTH_OF_YEAR) == RAMADAN_MONTH

    /** اسم اليوم بالعربي. */
    fun weekday(date: LocalDate): String = WEEKDAYS[date.dayOfWeek.value - 1]

    /**
     * التاريخ الهجري بالأرقام اللاتينية («6 رجب 1448»)، والواجهة بتحوّلها
     * لأرقام عربية هندية زي باقي الشاشات.
     */
    fun label(date: LocalDate): String? {
        val hijri = of(date) ?: return null
        val month = MONTHS.getOrNull(hijri.get(ChronoField.MONTH_OF_YEAR) - 1) ?: return null
        return "${hijri.get(ChronoField.DAY_OF_MONTH)} $month ${hijri.get(ChronoField.YEAR)}"
    }

    private const val RAMADAN_MONTH = 9
}
