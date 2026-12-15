package site.nooreleman.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import site.nooreleman.app.prayer.HijriDates
import site.nooreleman.app.prayer.PrayerCities
import site.nooreleman.app.ui.prayer.PrayerFormat
import site.nooreleman.app.ui.prayer.PrayerUi
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

/** نصوص الشاشة: ساعة ١٢ عربي، عدّاد، تواريخ، وأرقام عربية هندية. */
class PrayerFormatTest {

    @Test
    fun clockUsesTwelveHoursWithArabicSuffix() {
        assertEquals("١٢:٠٥ ص", PrayerFormat.clock(LocalTime.of(0, 5)))
        assertEquals("٤:٥٥ ص", PrayerFormat.clock(LocalTime.of(4, 55)))
        assertEquals("١١:٣٥ ص", PrayerFormat.clock(LocalTime.of(11, 35)))
        assertEquals("١٢:٣٠ م", PrayerFormat.clock(LocalTime.of(12, 30)))
        assertEquals("٢:٣٠ م", PrayerFormat.clock(LocalTime.of(14, 30)))
    }

    @Test
    fun countdownIsZeroPaddedArabicDigits() {
        assertEquals("٠١:٣٠:٠٠", PrayerFormat.countdown(Duration.ofSeconds(5400)))
        assertEquals("٠٠:٠٠:٠٥", PrayerFormat.countdown(Duration.ofSeconds(5)))
        assertEquals("٠٠:٠٠:٠٠", PrayerFormat.countdown(Duration.ofSeconds(-30)))
    }

    @Test
    fun gregorianDateIsArabicMonthAndDigits() {
        assertEquals("١٥ ديسمبر ٢٠٢٦", PrayerFormat.gregorian(LocalDate.parse("2026-12-15")))
        assertEquals("١ يناير ٢٠٢٧", PrayerFormat.gregorian(LocalDate.parse("2027-01-01")))
    }

    @Test
    fun hijriLabelUsesUmmAlQuraMonths() {
        assertEquals("6 رجب 1448", HijriDates.label(LocalDate.parse("2026-12-15")))
        assertEquals("١٢ رمضان ١٤٤٨", PrayerFormat.hijri(HijriDates.label(LocalDate.parse("2027-02-19"))))
    }

    @Test
    fun ramadanDetectionFollowsTheHijriMonth() {
        assertFalse(HijriDates.isRamadan(LocalDate.parse("2027-02-07")))
        assertTrue(HijriDates.isRamadan(LocalDate.parse("2027-02-08")))
        assertFalse(HijriDates.isRamadan(LocalDate.parse("2027-03-10")))
    }

    @Test
    fun everyWeekdayNameMatchesItsDate() {
        // أسبوع كامل من الأحد ٢٠٢٦-١٢-١٣ للسبت ٢٠٢٦-١٢-١٩، وأيام بره الأسبوع ده.
        val known = linkedMapOf(
            "2026-12-13" to "الأحد",
            "2026-12-14" to "الاثنين",
            "2026-12-15" to "الثلاثاء",
            "2026-12-16" to "الأربعاء",
            "2026-12-17" to "الخميس",
            "2026-12-18" to "الجمعة",
            "2026-12-19" to "السبت",
            // ١٠ ديسمبر ٢٠٢٦ خميس، ١ ديسمبر ٢٠٢٦ ثلاثاء، ١ يناير ٢٠٢٧ جمعة.
            "2026-12-10" to "الخميس",
            "2026-12-01" to "الثلاثاء",
            "2027-01-01" to "الجمعة",
        )
        known.forEach { (date, name) ->
            val parsed = LocalDate.parse(date)
            assertEquals("$date (${parsed.dayOfWeek})", name, HijriDates.weekday(parsed))
        }
    }

    /**
     * ٤٠٠ يوم متتاليين، والاسم العربي متطابق مع `java.time.DayOfWeek` من غير أي
     * حساب فهارس في الاختبار — أي زحزحة في فهرس أسماء الأيام بتفشل هنا فورًا.
     */
    @Test
    fun weekdayNameAgreesWithTheJdkCalendarEveryDay() {
        val expected = mapOf(
            DayOfWeek.MONDAY to "الاثنين",
            DayOfWeek.TUESDAY to "الثلاثاء",
            DayOfWeek.WEDNESDAY to "الأربعاء",
            DayOfWeek.THURSDAY to "الخميس",
            DayOfWeek.FRIDAY to "الجمعة",
            DayOfWeek.SATURDAY to "السبت",
            DayOfWeek.SUNDAY to "الأحد",
        )
        val start = LocalDate.parse("2026-01-01")
        (0 until 400).forEach { offset ->
            val date = start.plusDays(offset.toLong())
            assertEquals("$date (${date.dayOfWeek})", expected.getValue(date.dayOfWeek), HijriDates.weekday(date))
        }
    }

    @Test
    fun hijriLineOnTheScreenUsesArabicDigitsAndTheSameClock() {
        val dammam = PrayerCities.byId("dammam")!!
        // ٢٠٢٦-١٢-١٥ ١٣:٠٠ بتوقيت الدمام.
        val state = PrayerUi.state(dammam, Instant.parse("2026-12-15T10:00:00Z"))!!
        assertEquals("الثلاثاء · ٦ رجب ١٤٤٨", state.dateLine)
        assertEquals("١٥ ديسمبر ٢٠٢٦", state.gregorian)
        assertEquals("2026-12-15", state.day.date.toString())
    }

    @Test
    fun theThreeDateFieldsStayOnOneDayWhenUtcAndLocalDatesDiffer() {
        // ٢٢:٣٠ UTC يوم ١٥ ديسمبر = ٠١:٣٠ يوم ١٦ ديسمبر في مكة.
        val makkah = PrayerCities.byId("makkah")!!
        val state = PrayerUi.state(makkah, Instant.parse("2026-12-15T22:30:00Z"))!!
        assertEquals("2026-12-16", state.day.date.toString())
        assertEquals("الأربعاء · ٧ رجب ١٤٤٨", state.dateLine)
        assertEquals("١٦ ديسمبر ٢٠٢٦", state.gregorian)
    }

    @Test
    fun hijriTextIsNullWhenThereIsNoLabel() {
        assertNull(PrayerFormat.hijri(null))
    }
}
