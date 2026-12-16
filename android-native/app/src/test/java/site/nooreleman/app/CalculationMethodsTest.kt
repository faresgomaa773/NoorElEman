package site.nooreleman.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import site.nooreleman.app.prayer.CalculationMethodId
import site.nooreleman.app.prayer.CalculationMethods
import site.nooreleman.app.prayer.Prayer
import site.nooreleman.app.prayer.PrayerCalculator
import site.nooreleman.app.prayer.PrayerCities
import site.nooreleman.app.prayer.PrayerParams
import java.time.LocalDate

/**
 * بوابات طرق الحساب اللي المستخدم بيختارها من الإعدادات.
 *
 * المرجع `test/resources/calculation-methods.tsv` مولّد من adhan-js — نفس
 * المكتبة اللي الموقع بيستخدمها — عشان رقم التطبيق ورقم الموقع يفضلوا واحد
 * لما حد يغيّر الطريقة. التواريخ بعيدة عن رمضان: قاعدة الـ١٢٠ دقيقة خاصة
 * بالتطبيق، والمكتبة مش عارفاها، فمقارنتها في رمضان هتفشل لسبب مش خطأ.
 */
class CalculationMethodsTest {

    private data class Row(
        val method: String,
        val city: String,
        val date: LocalDate,
        val instants: List<Long>,
    )

    private fun rows(): List<Row> {
        val stream = javaClass.getResourceAsStream("/calculation-methods.tsv")
            ?: error("ملف مرجع طرق الحساب مش موجود في الاختبارات")
        return stream.bufferedReader().use { it.readLines() }
            .map { it.trimEnd() }
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .map { line ->
                val cells = line.split('\t')
                Row(
                    method = cells[0],
                    city = cells[1],
                    date = LocalDate.parse(cells[2]),
                    instants = cells.subList(3, 9).map { it.toLong() },
                )
            }
    }

    @Test
    fun everyMethodMatchesTheLibraryOnEveryRow() {
        val rows = rows()
        assertEquals("عدد صفوف المرجع", 5 * 3 * 30, rows.size)
        val failures = mutableListOf<String>()
        rows.forEach { row ->
            val location = PrayerCities.byId(row.city) ?: error("مدينة مش في التطبيق: ${row.city}")
            val params = CalculationMethods.byStoredId(row.method)
            assertEquals("الطريقة ${row.method} مش هي اللي اتقرأت", row.method, params.id.id)
            val day = PrayerCalculator.day(location, row.date, params)
                ?: error("مفيش مواقيت لـ${row.city} ${row.date}")
            Prayer.entries.forEachIndexed { index, prayer ->
                val actual = day[prayer].epochSecond
                val expected = row.instants[index]
                if (actual != expected) {
                    failures += "${row.method} ${row.city} ${row.date} ${prayer.name}: متوقع $expected وطلع $actual"
                }
            }
        }
        assertTrue(
            "فروق في ${failures.size} خانة، أولها:\n${failures.take(8).joinToString("\n")}",
            failures.isEmpty(),
        )
    }

    @Test
    fun changingTheMethodActuallyChangesTheTimes() {
        val makkah = PrayerCities.byId("makkah")!!
        val date = LocalDate.parse("2026-12-15")
        val ummAlQura = PrayerCalculator.day(makkah, date, CalculationMethods.byId(CalculationMethodId.UmmAlQura))!!
        val mwl = PrayerCalculator.day(makkah, date, CalculationMethods.byId(CalculationMethodId.MuslimWorldLeague))!!

        // رابطة العالم الإسلامي فجرها ١٨° وأم القرى ١٨٫٥°، فالفجر بيختلف.
        assertTrue(
            "الفجر ما اتغيّرش بين أم القرى ورابطة العالم الإسلامي",
            ummAlQura[Prayer.Fajr] != mwl[Prayer.Fajr],
        )
        // والظهر عند الرابطة +١ دقيقة، وده فرق دقيقة بالظبط.
        assertEquals(
            "زيادة الظهر لازم تكون ٦٠ ثانية",
            60L,
            mwl[Prayer.Dhuhr].epochSecond - ummAlQura[Prayer.Dhuhr].epochSecond,
        )
        // العشاء عند أم القرى ٩٠ دقيقة بعد المغرب، وعند الرابطة بزاوية.
        assertEquals(
            "عشاء أم القرى لازم يكون ٩٠ دقيقة بعد المغرب",
            90L * 60,
            ummAlQura[Prayer.Isha].epochSecond - ummAlQura[Prayer.Maghrib].epochSecond,
        )
    }

    @Test
    fun unknownStoredMethodFallsBackToUmmAlQura() {
        assertEquals(CalculationMethodId.UmmAlQura, CalculationMethodId.fromId(null))
        assertEquals(CalculationMethodId.UmmAlQura, CalculationMethodId.fromId(""))
        assertEquals(CalculationMethodId.UmmAlQura, CalculationMethodId.fromId("طريقة_قديمة"))
        assertEquals(PrayerParams.UmmAlQura, CalculationMethods.byStoredId("طريقة_قديمة"))
    }
}
