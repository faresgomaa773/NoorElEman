package site.nooreleman.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import site.nooreleman.app.prayer.HijriDates
import java.time.DateTimeException
import java.time.LocalDate
import java.time.chrono.HijrahChronology
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/**
 * مدى تقويم أم القرى في الـJDK: ١٣٠٠ ← ١٦٠٠ هجري.
 *
 * ليه الاختبار ده موجود: `HijrahDate.from` برّه المدى بيرمي
 * `DateTimeException`. من غير حماية، ساعة جهاز مظبوطة على ٢١٧٥ بتسقّط شاشة
 * المواقيت بدل ما تعرض تاريخ. الاختبار بيثبت الحاجتين: إن الـJDK فعلًا بيرمي
 * على الحد، وإن `HijriDates` بيثبّت على أقرب يوم مدعوم بدل ما يرمي.
 *
 * الأرقام دي مش من الذاكرة: مقروءة من `HijrahChronology.INSTANCE.range(...)`
 * ومطبوعة من `java` نفسها على الحدّين.
 */
class HijriRangeTest {

    private val firstSupported = LocalDate.parse("1882-11-12") // ١ محرم ١٣٠٠
    private val lastSupported = LocalDate.parse("2174-11-25") // ٣٠ ذو الحجة ١٦٠٠

    @Test
    fun theJdkRangeIs1300To1600Hijri() {
        val years = HijrahChronology.INSTANCE.range(ChronoField.YEAR)
        assertEquals("أول سنة هجرية في الـJDK", 1300, years.minimum)
        assertEquals("آخر سنة هجرية في الـJDK", 1600, years.maximum)
        assertEquals("نوع التقويم", "islamic-umalqura", HijrahChronology.INSTANCE.calendarType)
    }

    @Test
    fun theBoundariesAreTheFirstDayOf1300AndTheLastDayOf1600() {
        assertEquals("أول يوم مدعوم", firstSupported, HijriDates.supportedFrom)
        assertEquals("آخر يوم مدعوم", lastSupported, HijriDates.supportedTo)

        val first = HijriDates.of(firstSupported)!!
        assertEquals(1300, first.get(ChronoField.YEAR))
        assertEquals(1, first.get(ChronoField.MONTH_OF_YEAR))
        assertEquals(1, first.get(ChronoField.DAY_OF_MONTH))

        val last = HijriDates.of(lastSupported)!!
        assertEquals(1600, last.get(ChronoField.YEAR))
        assertEquals(12, last.get(ChronoField.MONTH_OF_YEAR))
        assertEquals(30, last.get(ChronoField.DAY_OF_MONTH))
    }

    /** ده اللي كان بيسقّط الشاشة قبل الحماية — بنقيسه على الـJDK نفسه. */
    @Test
    fun theJdkThrowsOneDayOutsideEachBoundary() {
        assertThrows(DateTimeException::class.java) {
            HijrahDate.from(firstSupported.minusDays(1))
        }
        assertThrows(DateTimeException::class.java) {
            HijrahDate.from(lastSupported.plusDays(1))
        }
    }

    @Test
    fun aDateBeforeTheRangeFallsBackToTheFirstSupportedDay() {
        val before = firstSupported.minusDays(1)
        assertTrue("لازم يتعرف إنه برّه المدى", HijriDates.isOutsideCalendar(before))
        assertNotNull("مش بيرجع null", HijriDates.of(before))
        assertEquals("مثبّت على ١ محرم ١٣٠٠", "1 محرم 1300", HijriDates.label(before))
        // واسم اليوم بيتحسب من الميلادي نفسه، مش من الهجري المثبّت:
        // ١١ نوفمبر ١٨٨٢ سبت، و١٢ نوفمبر (أول يوم مدعوم) أحد.
        assertEquals("السبت", HijriDates.weekday(before))
    }

    @Test
    fun aDateAfterTheRangeFallsBackToTheLastSupportedDay() {
        val after = lastSupported.plusDays(1)
        assertTrue("لازم يتعرف إنه برّه المدى", HijriDates.isOutsideCalendar(after))
        assertNotNull("مش بيرجع null", HijriDates.of(after))
        assertEquals("مثبّت على ٣٠ ذو الحجة ١٦٠٠", "30 ذو الحجة 1600", HijriDates.label(after))
    }

    @Test
    fun aFarFutureDeviceClockStillRendersADateInsteadOfCrashing() {
        // ساعة جهاز مظبوطة على ٢٥٠٠ — الحالة اللي الحماية عشانها.
        listOf("2174-11-26", "2200-01-01", "2500-06-15").forEach { iso ->
            val date = LocalDate.parse(iso)
            assertNotNull("$iso لازم يرجع تاريخ بدل ما يرمي", HijriDates.of(date))
            assertEquals("$iso مثبّت على آخر يوم مدعوم", "30 ذو الحجة 1600", HijriDates.label(date))
            assertFalse("$iso مش رمضان بعد التثبيت", HijriDates.isRamadan(date))
        }
        // وأول المدى من الناحية التانية.
        assertEquals("1800-01-01 مثبّت على أول يوم مدعوم", "1 محرم 1300", HijriDates.label(LocalDate.parse("1800-01-01")))
    }

    @Test
    fun aNormalDateIsNotClamped() {
        assertFalse(HijriDates.isOutsideCalendar(LocalDate.parse("2026-12-17")))
        // ١٠ ديسمبر ٢٠٢٦ = ١ رجب ١٤٤٨، ف١٧ ديسمبر = ٨ رجب، و٨ ديسمبر = ٢٨ جمادى الآخرة.
        assertEquals("8 رجب 1448", HijriDates.label(LocalDate.parse("2026-12-17")))
        assertEquals("28 جمادى الآخرة 1448", HijriDates.label(LocalDate.parse("2026-12-08")))
    }
}
