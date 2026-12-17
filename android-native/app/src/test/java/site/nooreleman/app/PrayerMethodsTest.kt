package site.nooreleman.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import site.nooreleman.app.prayer.CalculationMethodId
import site.nooreleman.app.prayer.CalculationMethods
import site.nooreleman.app.prayer.Prayer
import site.nooreleman.app.prayer.PrayerCalculator
import site.nooreleman.app.prayer.PrayerCities
import java.time.Instant
import java.time.LocalDate

/**
 * بوابات الطرق الخمسة: كل طريقة في `CalculationMethods` لازم تطابق تعريفها في
 * مكتبة adhan-js، لحظة بلحظة.
 *
 * المرجع `prayer-times-methods.tsv` مولّد من نفس المكتبة اللي الموقع بيستخدمها
 * (٥ طرق × ٢١ مدينة × ٣٠ يوم = ٣١٥٠ صف). المقارنة على **لحظة UTC** (epoch
 * seconds) مش على ساعة محلية، فمش بتعتمد على نسخة tzdata.
 *
 * البوابة دي هي اللي بتخلي اختيار المستخدم للطريقة رقم موثوق مش تخمين: لو حد
 * عدّل زاوية أو إزاحة أو مذهب العصر بالغلط، الصفوف هتختلف.
 */
class PrayerMethodsTest {

    private data class Row(
        val method: String,
        val city: String,
        val date: String,
        val instants: List<Long>,
    )

    private fun rows(): List<Row> {
        val stream = javaClass.getResourceAsStream("/prayer-times-methods.tsv")
            ?: error("prayer-times-methods.tsv مش موجود في test/resources")
        return stream.bufferedReader().useLines { lines ->
            lines.filter { it.isNotBlank() && !it.startsWith("#") }
                .map { line ->
                    val cells = line.split("\t")
                    Row(
                        method = cells[0],
                        city = cells[1],
                        date = cells[2],
                        instants = cells.drop(3).map { it.trim().toLong() },
                    )
                }.toList()
        }
    }

    @Test
    fun everyMethodMatchesTheLibraryRowByRow() {
        val all = rows()
        assertEquals("عدد صفوف المرجع", 5 * 21 * 30, all.size)
        assertEquals("عدد الطرق في المرجع", 5, all.map { it.method }.distinct().size)

        val failures = mutableListOf<String>()
        all.forEach { row ->
            val location = PrayerCities.all.firstOrNull { it.id == row.city }
                ?: error("مدينة مش معروفة في التطبيق: ${row.city}")
            val params = CalculationMethods.byId(CalculationMethodId.fromId(row.method))
            val day = PrayerCalculator.day(location, LocalDate.parse(row.date), params)
            if (day == null) {
                failures += "${row.method} ${row.city} ${row.date}: مفيش مواقيت"
                return@forEach
            }
            Prayer.entries.forEachIndexed { index, prayer ->
                val expected = row.instants[index]
                val actual = day[prayer].epochSecond
                if (actual != expected) {
                    failures += "${row.method} ${row.city} ${row.date} ${prayer.name}: " +
                        "المكتبة $expected وعندنا $actual (فرق ${actual - expected} ثانية)"
                }
            }
        }
        assertTrue(
            "اختلافات عن المكتبة (${failures.size}):\n" + failures.take(10).joinToString("\n"),
            failures.isEmpty(),
        )
    }

    @Test
    fun eachMethodIsActuallyDifferentFromTheDefault() {
        // حارس ضد طريقة مكرّرة: لو نسخة من الإعدادات اتنقلت غلط، الطريقتين
        // هيبقوا نفس الأرقام وده مش المفروض.
        val location = PrayerCities.all.first { it.id == "riyadh" }
        val date = LocalDate.parse("2026-12-15")
        val byMethod = CalculationMethodId.entries.associateWith { id ->
            val day = PrayerCalculator.day(location, date, CalculationMethods.byId(id))!!
            Prayer.entries.map { day[it] }
        }
        val ummAlQura = byMethod.getValue(CalculationMethodId.UmmAlQura)
        for ((id, times) in byMethod) {
            if (id == CalculationMethodId.UmmAlQura) continue
            assertTrue("الطريقة $id طلعت نفس أم القرى بالظبط", times != ummAlQura)
        }
        // الفجر والعشاء هما اللي بيتغيّروا بزاوية الطريقة.
        val fajrUmm = ummAlQura[Prayer.Fajr.ordinal]
        val fajrIsna = byMethod.getValue(CalculationMethodId.NorthAmerica)[Prayer.Fajr.ordinal]
        assertTrue("فجر ISNA (١٥°) لازم يكون بعد فجر أم القرى (١٨٫٥°)", fajrIsna.isAfter(fajrUmm))
    }

    @Test
    fun storedMethodIdRoundTripsAndFallsBackToTheDefault() {
        for (id in CalculationMethodId.entries) {
            assertEquals(id, CalculationMethodId.fromId(id.id))
            assertEquals(id, CalculationMethods.byId(id).id)
        }
        assertEquals(CalculationMethodId.UmmAlQura, CalculationMethodId.fromId(null))
        assertEquals(CalculationMethodId.UmmAlQura, CalculationMethodId.fromId("طريقة_قديمة"))
        // اللحظات كلها UTC ومن غير كسور ثانية (المكتبة بتقرّب لأقرب دقيقة).
        val day = PrayerCalculator.day(
            PrayerCities.all.first { it.id == "cairo" },
            LocalDate.parse("2026-12-15"),
            CalculationMethods.byId(CalculationMethodId.Egyptian),
        )!!
        Prayer.entries.forEach { prayer ->
            val at: Instant = day[prayer]
            assertEquals("ثواني كسرية في $prayer", 0, at.nano)
        }
    }
}
