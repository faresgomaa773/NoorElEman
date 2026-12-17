package site.nooreleman.app.prayer

import java.time.DateTimeException
import java.time.LocalDate
import java.time.temporal.ChronoField
import java.time.chrono.HijrahChronology
import java.time.chrono.HijrahDate

/**
 * التاريخ الهجري بتقويم أم القرى، زي ما بيتكتب في الشاشة.
 *
 * المصدر هو تقويم جاوا نفسه (`HijrahDate` بنسخة أم القرى)، يعني الحساب على
 * الجهاز ومن غير شبكة. لو التقويم مش موجود على الجهاز لأي سبب بترجع null،
 * والشاشة بتعرض التاريخ الميلادي لوحده بدل ما تعرض تاريخ غلط.
 *
 * المدى: تقويم أم القرى في الـJDK بيغطي ١٣٠٠ ← ١٦٠٠ هجري بس. برّه المدى
 * `HijrahDate.from` بيرمي `DateTimeException`، فبنسيب ساعة الجهاز الغلط ما
 * تسقّطش الشاشة: بنثبّت على أقرب يوم مدعوم (أول يوم أو آخر يوم). الحدود نفسها
 * مقروءة من الـJDK مش مكتوبة بإيد، فلو الجداول اتحدّثت في نسخة جاوا جاية
 * الحدود بتتحرك معاها لوحدها.
 */
object HijriDates {

    // مدى السنين في الـJDK. لازم يتقرا قبل supportedFrom/supportedTo، لأن
    // خصائص الكائن بتتهيّأ بترتيب كتابتها.
    private val FIRST_YEAR: Int = HijrahChronology.INSTANCE.range(ChronoField.YEAR).minimum.toInt()
    private val LAST_YEAR: Int = HijrahChronology.INSTANCE.range(ChronoField.YEAR).maximum.toInt()

    /** أول يوم ميلادي بيغطيه تقويم أم القرى في الـJDK (١ محرم ١٣٠٠). */
    val supportedFrom: LocalDate = LocalDate.from(HijrahChronology.INSTANCE.date(FIRST_YEAR, 1, 1))

    /** آخر يوم ميلادي بيغطيه التقويم (آخر يوم في ذي الحجة ١٦٠٠). */
    val supportedTo: LocalDate = LocalDate.from(
        HijrahChronology.INSTANCE.date(
            LAST_YEAR,
            12,
            HijrahChronology.INSTANCE.date(LAST_YEAR, 12, 1).lengthOfMonth(),
        ),
    )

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

    /** هل اليوم برّه مدى التقويم؟ ساعتها العرض مثبّت على أقرب حد. */
    fun isOutsideCalendar(date: LocalDate): Boolean =
        date.isBefore(supportedFrom) || date.isAfter(supportedTo)

    fun of(date: LocalDate): HijrahDate? = try {
        HijrahDate.from(date)
    } catch (e: DateTimeException) {
        // ساعة جهاز مظبوطة غلط (سنة ٢١٧٥ مثلًا) ما تسقّطش الشاشة: بنعرض أقرب
        // يوم مدعوم. لو حتى ده فشل لأي سبب، بنرجع null والشاشة بتعرض الميلادي.
        val clamped = when {
            date.isBefore(supportedFrom) -> supportedFrom
            date.isAfter(supportedTo) -> supportedTo
            else -> null
        }
        clamped?.let { runCatching { HijrahDate.from(it) }.getOrNull() }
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
