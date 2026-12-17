package site.nooreleman.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import site.nooreleman.app.prayer.HijriDates
import java.time.LocalDate
import java.time.chrono.HijrahChronology

/**
 * مراسي حقيقية للتقويم: تواريخ منشورة برّه الكود، مش مقارنة الجدول بنفسه.
 *
 * ليه الاختبار ده موجود: مقارنة `java.time` بـ`Intl` بتاعة Node مش مستقلة —
 * الاتنين بيقروا جداول أم القرى نفسها، فصفر اختلاف بينهم مش دليل على إن
 * الجدول صح. الاختبار ده بيقارن بأرقام منشورة مستقلة بدل كده.
 *
 * المصادر (اتقرأت يوم ١٧ ديسمبر ٢٠٢٦):
 * - جدول «The Principal Islamic Days of Observance» بتقويم أم القرى،
 *   د. روبرت فان جنت، جامعة أوتريخت — صف ١٤٤٨:
 *   `16 Jun 2026 Tu | 25 Aug 2026 Tu | 8 Feb 2027 Mo | 9 Mar 2027 Tu | 16 May 2027 Su`
 *   (١ محرم · ١٢ ربيع أول · ١ رمضان · ١ شوال · ١٠ ذو الحجة)
 *   https://webspace.science.uu.nl/~gent0113/islam/ummalqura_principal.htm
 * - تقويم أم القرى ٢٠٢٧ شهر بشهر: `Eid al-Fitr | 1 Shawwal 1448 | March 9, 2027`
 *   و`Eid al-Adha | 10 Dhu al-Hijjah 1448 | May 16, 2027`
 *   https://ummalquracalendar.org/umm-al-qura-calendar-2027/
 * - بداية رمضان ١٤٤٨: `1 Ramadan 1448 AH — Monday, 8 February 2027`
 *   https://www.islamzoom.com/en/ramadan/date-ramadan/date-beginning-ramadan-saudi-arabia.php
 * - عيد الأضحى ١٤٤٨: «١٠ ذو الحجة ١٤٤٨ — الأحد ١٦ مايو ٢٠٢٧»
 *   https://thehijri.com/eid-al-adha/ · https://miyar.fyi/calendar/eid-al-adha/1448
 */
class HijriAnchorsTest {

    private fun gregorianOf(year: Int, month: Int, day: Int): LocalDate =
        LocalDate.from(HijrahChronology.INSTANCE.date(year, month, day))

    private fun assertAnchor(
        name: String,
        hijriYear: Int,
        hijriMonth: Int,
        hijriDay: Int,
        expectedDate: String,
        expectedWeekday: String,
        expectedLabel: String,
    ) {
        val expected = LocalDate.parse(expectedDate)
        assertEquals("$name — التاريخ الميلادي", expected, gregorianOf(hijriYear, hijriMonth, hijriDay))
        assertEquals("$name — اسم اليوم", expectedWeekday, HijriDates.weekday(expected))
        assertEquals("$name — السطر المعروض", expectedLabel, HijriDates.label(expected))
        // والعكس كمان: من الميلادي للهجري بنفس النتيجة.
        val back = HijriDates.of(expected)!!
        assertEquals("$name — رجوع للهجري", hijriYear, back.get(java.time.temporal.ChronoField.YEAR))
        assertEquals("$name — رجوع للشهر", hijriMonth, back.get(java.time.temporal.ChronoField.MONTH_OF_YEAR))
        assertEquals("$name — رجوع لليوم", hijriDay, back.get(java.time.temporal.ChronoField.DAY_OF_MONTH))
    }

    @Test
    fun oneRamadan1448IsMonday8February2027() {
        assertAnchor(
            name = "١ رمضان ١٤٤٨",
            hijriYear = 1448,
            hijriMonth = 9,
            hijriDay = 1,
            expectedDate = "2027-02-08",
            expectedWeekday = "الاثنين",
            expectedLabel = "1 رمضان 1448",
        )
    }

    @Test
    fun oneShawwal1448EidAlFitrIsTuesday9March2027() {
        assertAnchor(
            name = "١ شوال ١٤٤٨ (عيد الفطر)",
            hijriYear = 1448,
            hijriMonth = 10,
            hijriDay = 1,
            expectedDate = "2027-03-09",
            expectedWeekday = "الثلاثاء",
            expectedLabel = "1 شوال 1448",
        )
    }

    @Test
    fun tenDhulHijjah1448EidAlAdhaIsSunday16May2027() {
        assertAnchor(
            name = "١٠ ذو الحجة ١٤٤٨ (عيد الأضحى)",
            hijriYear = 1448,
            hijriMonth = 12,
            hijriDay = 10,
            expectedDate = "2027-05-16",
            expectedWeekday = "الأحد",
            expectedLabel = "10 ذو الحجة 1448",
        )
        // يوم عرفة قبله بيوم، وأول ذي الحجة ٧ مايو — كلهم من نفس الجدول.
        assertEquals("يوم عرفة ١٤٤٨", LocalDate.parse("2027-05-15"), gregorianOf(1448, 12, 9))
        assertEquals("غرة ذي الحجة ١٤٤٨", LocalDate.parse("2027-05-07"), gregorianOf(1448, 12, 1))
    }

    /**
     * السنة اللي فاتت مرساة أقوى من الجدول: دي إعلانات المحكمة العليا نفسها
     * (الديوان الملكي عبر وكالة الأنباء السعودية)، يعني رؤية اتحققت مش حساب.
     *
     * - غرة رمضان ١٤٤٧ = الأربعاء ١٨ فبراير ٢٠٢٦: https://www.spa.gov.sa/N2516791
     * - عيد الفطر ١٤٤٧ = الجمعة ٢٠ مارس ٢٠٢٦: https://www.spa.gov.sa/N2541035
     * - غرة ذي الحجة ١٤٤٧ = الاثنين ١٨ مايو ٢٠٢٦، وعرفة الثلاثاء ٢٦ مايو،
     *   والأضحى الأربعاء ٢٧ مايو: https://spa.gov.sa/N2587979
     */
    @Test
    fun theRoyalCourtAnnouncementsOf1447MatchTheTable() {
        assertAnchor(
            name = "١ رمضان ١٤٤٧",
            hijriYear = 1447,
            hijriMonth = 9,
            hijriDay = 1,
            expectedDate = "2026-02-18",
            expectedWeekday = "الأربعاء",
            expectedLabel = "1 رمضان 1447",
        )
        assertAnchor(
            name = "١ شوال ١٤٤٧ (عيد الفطر)",
            hijriYear = 1447,
            hijriMonth = 10,
            hijriDay = 1,
            expectedDate = "2026-03-20",
            expectedWeekday = "الجمعة",
            expectedLabel = "1 شوال 1447",
        )
        assertAnchor(
            name = "١ ذو الحجة ١٤٤٧",
            hijriYear = 1447,
            hijriMonth = 12,
            hijriDay = 1,
            expectedDate = "2026-05-18",
            expectedWeekday = "الاثنين",
            expectedLabel = "1 ذو الحجة 1447",
        )
        assertAnchor(
            name = "٩ ذو الحجة ١٤٤٧ (عرفة)",
            hijriYear = 1447,
            hijriMonth = 12,
            hijriDay = 9,
            expectedDate = "2026-05-26",
            expectedWeekday = "الثلاثاء",
            expectedLabel = "9 ذو الحجة 1447",
        )
        assertAnchor(
            name = "١٠ ذو الحجة ١٤٤٧ (عيد الأضحى)",
            hijriYear = 1447,
            hijriMonth = 12,
            hijriDay = 10,
            expectedDate = "2026-05-27",
            expectedWeekday = "الأربعاء",
            expectedLabel = "10 ذو الحجة 1447",
        )
    }

    /** الجدول اللي في المراسي هو أم القرى، مش الحسابي — الفرق يوم في ١٠ ديسمبر ٢٠٢٦. */
    @Test
    fun theCalendarIsUmmAlQuraNotTheTabularOne() {
        // `label` بترجع أرقام لاتينية، والشاشة بتحوّلها لعربية-هندية بعدين.
        assertEquals("1 رجب 1448", HijriDates.label(LocalDate.parse("2026-12-10")))
        assertFalse(HijriDates.isOutsideCalendar(LocalDate.parse("2026-12-10")))
        assertTrue(HijriDates.isRamadan(LocalDate.parse("2027-02-08")))
        assertFalse(HijriDates.isRamadan(LocalDate.parse("2027-02-07")))
    }
}
