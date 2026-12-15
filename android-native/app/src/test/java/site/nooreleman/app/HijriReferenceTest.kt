package site.nooreleman.app

import org.junit.Assert.assertEquals
import org.junit.Test
import site.nooreleman.app.prayer.HijriDates
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField

/**
 * التاريخ الهجري واسم اليوم مقارنين بمرجع خارجي محفوظ في
 * `test/resources/hijri-reference.tsv` (AlAdhan API، تقويم أم القرى)، وبحساب
 * جاوا نفسه — مش بقيم مكتوبة في الكود من غير مصدر.
 *
 * الغرض: لو تحويل الهجري اتغيّر أو اسم اليوم اتزحزح، الاختبار بيفشل هنا.
 */
class HijriReferenceTest {

    private data class Row(
        val date: LocalDate,
        val hijriDay: Int,
        val hijriMonth: Int,
        val hijriYear: Int,
        val weekday: DayOfWeek,
        val source: String,
    )

    /** أسماء الشهور والايام زي ما المفروض تطلع في الشاشة، مستقلة عن جداول الكود. */
    private val months = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة",
    )

    private val weekdays = mapOf(
        DayOfWeek.MONDAY to "الاثنين",
        DayOfWeek.TUESDAY to "الثلاثاء",
        DayOfWeek.WEDNESDAY to "الأربعاء",
        DayOfWeek.THURSDAY to "الخميس",
        DayOfWeek.FRIDAY to "الجمعة",
        DayOfWeek.SATURDAY to "السبت",
        DayOfWeek.SUNDAY to "الأحد",
    )

    private fun rows(): List<Row> {
        val stream = javaClass.getResourceAsStream("/hijri-reference.tsv")
            ?: error("ملف مرجع التاريخ الهجري مش موجود في الاختبارات")
        return stream.bufferedReader().use { it.readLines() }
            .map { it.trimEnd() }
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .map { line ->
                val cells = line.split('\t')
                val (day, month, year) = cells[1].split('-').map { it.toInt() }
                Row(
                    date = LocalDate.parse(cells[0]),
                    hijriDay = day,
                    hijriMonth = month,
                    hijriYear = year,
                    weekday = DayOfWeek.valueOf(cells[2].uppercase()),
                    source = cells[3],
                )
            }
    }

    @Test
    fun referenceFileHasRows() {
        val rows = rows()
        assertEquals(true, rows.size >= 9)
        rows.forEach { assertEquals(true, it.source.startsWith("https://api.aladhan.com/")) }
    }

    @Test
    fun hijriDateMatchesTheExternalReference() {
        rows().forEach { row ->
            val hijri = HijrahDate.from(row.date)
            val actual = "${row.date}: ${hijri.get(ChronoField.DAY_OF_MONTH)}-" +
                "${hijri.get(ChronoField.MONTH_OF_YEAR)}-${hijri.get(ChronoField.YEAR)}"
            val expected = "${row.date}: ${row.hijriDay}-${row.hijriMonth}-${row.hijriYear}"
            assertEquals("${row.source} | $actual", expected, actual)
        }
    }

    @Test
    fun hijriLabelMatchesTheExternalReference() {
        rows().forEach { row ->
            val expected = "${row.hijriDay} ${months[row.hijriMonth - 1]} ${row.hijriYear}"
            assertEquals(row.source, expected, HijriDates.label(row.date))
        }
    }

    @Test
    fun weekdayNameMatchesTheExternalReference() {
        rows().forEach { row ->
            assertEquals("${row.date} (${row.source})", weekdays.getValue(row.weekday), HijriDates.weekday(row.date))
        }
    }

    @Test
    fun ramadanBoundaryMatchesTheExternalReference() {
        // المرجع بيقول ٣٠ شعبان ١٤٤٨ = ٧ فبراير، و١ رمضان = ٨ فبراير.
        assertEquals(false, HijriDates.isRamadan(LocalDate.parse("2027-02-07")))
        assertEquals(true, HijriDates.isRamadan(LocalDate.parse("2027-02-08")))
    }
}
