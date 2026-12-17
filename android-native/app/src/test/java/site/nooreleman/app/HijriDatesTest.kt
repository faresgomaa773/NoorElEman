package site.nooreleman.app

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.prayer.HijriDates
import site.nooreleman.app.prayer.PrayerCities
import site.nooreleman.app.ui.prayer.PrayerUi
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoField

/**
 * التقويم الهجري وسطور التاريخ: بالأرقام، مش بالعين.
 *
 * الخوارزمية: `java.time.HijrahDate` — نوعه في الـJDK هو `islamic-umalqura`
 * (تقويم أم القرى، محسوب على الجهاز بدون نت). المرجع هنا مولّد من
 * `Intl.DateTimeFormat` بتاعة Node بنفس التقويم على **٧٣٠ يوم** (١ يناير ٢٠٢٦
 * ← ٣١ ديسمبر ٢٠٢٧)، فالاختبار بيقيس الفرق الفعلي على حدود الشهور والسنين.
 *
 * ليه الاختبار ده موجود: لقطة شاشة قريت «١٠ ديسمبر» بدل «١٥ ديسمبر» و«٦ رجب»
 * واتظن إنها تناقض. الحقيقة إن الرقم كان ١٥ (والـ٥ العربي-هندي بيشبه الصفر)،
 * واليوم كان الثلاثاء وده صح لـ١٥ ديسمبر ٢٠٢٦. الاختبار ده بيثبت التلات سطور
 * مع بعض بساعة مثبّتة.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HijriDatesTest {

    private data class Reference(val date: LocalDate, val year: Int, val month: Int, val day: Int)

    private fun reference(): List<Reference> {
        val stream = javaClass.getResourceAsStream("/hijri-umalqura.tsv")
            ?: error("hijri-umalqura.tsv مش موجود في test/resources")
        return stream.bufferedReader().useLines { lines ->
            lines.filter { it.isNotBlank() && !it.startsWith("#") }
                .map { line ->
                    val cells = line.split("\t")
                    Reference(
                        date = LocalDate.parse(cells[0]),
                        year = cells[1].trim().toInt(),
                        month = cells[2].trim().toInt(),
                        day = cells[3].trim().toInt(),
                    )
                }.toList()
        }
    }

    @Test
    fun everyDayMatchesUmmAlQuraAcrossTwoYears() {
        val rows = reference()
        assertEquals("عدد الأيام في المرجع", 730, rows.size)
        assertEquals("المرجع لازم يغطي سنتين", 2, rows.map { it.date.year }.distinct().size)

        val mismatches = rows.filter { row ->
            val hijri = HijriDates.of(row.date) ?: return@filter true
            hijri.get(ChronoField.YEAR) != row.year ||
                hijri.get(ChronoField.MONTH_OF_YEAR) != row.month ||
                hijri.get(ChronoField.DAY_OF_MONTH) != row.day
        }
        assertTrue(
            "أيام مختلفة عن أم القرى (${mismatches.size}): " +
                mismatches.take(5).joinToString { it.date.toString() },
            mismatches.isEmpty(),
        )
    }

    @Test
    fun monthBoundariesAndLeapYearsAreCovered() {
        val rows = reference()
        // كل شهر هجري في المرجع لازم يظهر، وكل شهر لازم يبدأ من ١.
        val months = rows.map { it.year to it.month }.distinct()
        // ٢٤ شهر كامل + شهر ناقص في الأول (رجب ١٤٤٧ من ١٢) + شهر ناقص في
        // الآخر (جمادى الآخرة ١٤٤٩ لحد ٣١ ديسمبر) = ٢٦.
        assertEquals("عدد الشهور الهجرية اللي المرجع بيغطيها", 26, months.size)
        val complete = mutableListOf<Pair<Int, Int>>()
        for (month in months) {
            val days = rows.filter { it.year == month.first && it.month == month.second }
            if (days.minOf { it.day } == 1 && days.maxOf { it.day } >= 29) complete += month
            // أطوال الشهور في أم القرى ٢٩ أو ٣٠ بس.
            assertTrue("شهر $month فيه ${days.size} يوم مسجّل", days.size <= 30)
        }
        assertTrue("لازم يكون فيه ٢٤ شهر كامل على الأقل", complete.size >= 24)
        // ١٤٤٨ سنة كبيسة عند أم القرى في المرجع ده: ذو الحجة ٣٠ يوم.
        val dhulHijjah1448 = rows.filter { it.year == 1448 && it.month == 12 }
        assertEquals("ذو الحجة ١٤٤٨", 30, dhulHijjah1448.size)
    }

    @Test
    fun theThreeDateLinesComeFromTheSameFixedClock() {
        // الساعة مثبّتة على ١٠ ديسمبر ٢٠٢٦، ١٣:٠٠ الرياض (١٠:٠٠ UTC).
        val riyadh = PrayerCities.all.first { it.id == "riyadh" }
        val state = PrayerUi.state(riyadh, Instant.parse("2026-12-10T10:00:00Z"))!!
        // التلاتة محسوبة من نفس اللحظة ونفس المنطقة الزمنية:
        assertEquals("اسم اليوم", "الخميس", state.weekday)
        assertEquals("الميلادي", "١٠ ديسمبر ٢٠٢٦", state.gregorian)
        // أم القرى: ١٠ ديسمبر ٢٠٢٦ = ١ رجب ١٤٤٨ (مش ٢ رجب زي التقويم الحسابي).
        assertEquals("الهجري", "١ رجب ١٤٤٨", state.hijri)
        assertEquals("سطر التاريخ", "الخميس · ١ رجب ١٤٤٨", state.dateLine)
    }

    @Test
    fun theFifteenthOfDecemberIsTuesdayAndSixRajab() {
        // ده اليوم اللي كان في اللقطة: ١٥ ديسمبر ٢٠٢٦.
        val riyadh = PrayerCities.all.first { it.id == "riyadh" }
        val state = PrayerUi.state(riyadh, Instant.parse("2026-12-15T10:00:00Z"))!!
        assertEquals("اسم اليوم", "الثلاثاء", state.weekday)
        assertEquals("الميلادي", "١٥ ديسمبر ٢٠٢٦", state.gregorian)
        assertEquals("الهجري", "٦ رجب ١٤٤٨", state.hijri)
        // و«١٥» مش «١٠»: الرقمين مختلفين فعلًا.
        assertTrue("الميلادي لازم يبدأ بـ١٥", state.gregorian.startsWith("١٥"))
    }

    @Test
    fun theWeekdayNamesCoverAllSevenDays() {
        val start = LocalDate.parse("2026-12-13") // الأحد
        val names = (0..6).map { HijriDates.weekday(start.plusDays(it.toLong())) }
        assertEquals(
            listOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت"),
            names,
        )
        assertNotNull(HijriDates.label(LocalDate.parse("2026-12-10")))
    }
}
