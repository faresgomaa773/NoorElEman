package site.nooreleman.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import site.nooreleman.app.prayer.HijriDates
import site.nooreleman.app.ui.prayer.PrayerFormat
import java.time.Duration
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
    fun weekdayNamesAreArabic() {
        assertEquals("الثلاثاء", HijriDates.weekday(LocalDate.parse("2026-12-15")))
        assertEquals("الأحد", HijriDates.weekday(LocalDate.parse("2026-12-20")))
    }

    @Test
    fun hijriTextIsNullWhenThereIsNoLabel() {
        assertNull(PrayerFormat.hijri(null))
    }
}
