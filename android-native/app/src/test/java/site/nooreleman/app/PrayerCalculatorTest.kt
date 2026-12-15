package site.nooreleman.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import site.nooreleman.app.prayer.HijriDates
import site.nooreleman.app.prayer.Prayer
import site.nooreleman.app.prayer.PrayerCalculator
import site.nooreleman.app.prayer.PrayerCities
import site.nooreleman.app.prayer.PrayerDay
import site.nooreleman.app.prayer.PrayerLocation
import site.nooreleman.app.ui.prayer.PrayerFormat
import java.time.Duration
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

/**
 * بوابات المحرك. كل بوابة هنا لازم تتفشل بعيب مزروع قبل ما تتقبل، والدليل
 * مسجّل في android-native/PRAYER.md.
 */
class PrayerCalculatorTest {

    @Test
    fun everyReferenceRowMatchesTheLibrary() {
        val (cities, rows) = PrayerTestData.parse("prayer-times-reference.tsv")
        assertEquals("عدد صفوف المرجع", 21 * 365, rows.size)
        assertEquals("عدد مدن المرجع", 21, cities.size)
        // المرجع بيتخزن لحظات UTC، فلازم يغطي كل مدينة في التطبيق بلا زيادة ولا نقص:
        // مدينة تتضاف في التطبيق ومش في المرجع = خانة مش متغطاة.
        assertEquals(
            "قائمة مدن المرجع لازم تساوي قائمة مدن التطبيق",
            PrayerCities.all.map { listOf(it.id, it.name, it.latitude, it.longitude, it.zone.id) },
            cities.values.map { listOf(it.id, it.name, it.latitude, it.longitude, it.zone.id) },
        )

        val failures = mutableListOf<String>()
        rows.forEach { row ->
            val location = cities.getValue(row.city)
            val day = PrayerCalculator.day(location, LocalDate.parse(row.date))
            if (day == null) {
                failures += "${row.city} ${row.date}: مفيش مواقيت خالص"
                return@forEach
            }
            Prayer.entries.forEachIndexed { index, prayer ->
                val expected = row.instants[index]
                val actual = day[prayer].epochSecond
                if (actual != expected) {
                    failures += "${row.city} ${row.date} ${prayer.name}: متوقع $expected وطلع $actual " +
                        "(المكتبة ${PrayerTestData.clock(java.time.Instant.ofEpochSecond(expected), location.zone)}، " +
                        "عندنا ${PrayerTestData.clock(day[prayer], location.zone)})"
                }
            }
        }
        assertTrue(
            "فروق في ${failures.size} خانة، أولها:\n${failures.take(8).joinToString("\n")}",
            failures.isEmpty(),
        )
    }

    @Test
    fun externalAlAdhanRowsAgreeWithinAMinute() {
        val (cities, rows) = PrayerTestData.parse("prayer-times-external.tsv")
        assertEquals("عدد الصفوف الخارجية", 6, rows.size)
        val failures = mutableListOf<String>()
        var worst = 0L
        rows.forEach { row ->
            val location = PrayerCities.byId(row.city) ?: error("مدينة مش في القائمة: ${row.city}")
            val day = PrayerCalculator.day(location, LocalDate.parse(row.date))
            assertNotNull("مفيش مواقيت لـ${row.city} ${row.date}", day)
            Prayer.entries.forEachIndexed { index, prayer ->
                val actual = PrayerTestData.clock(day!![prayer], location.zone)
                val delta = kotlin.math.abs(minutes(actual) - minutes(row.times[index]))
                worst = maxOf(worst, delta.toLong())
                if (delta > 1) {
                    failures += "${row.city} ${row.date} ${prayer.name}: عندنا $actual وعند AlAdhan ${row.times[index]}"
                }
            }
        }
        assertTrue("أقصى فرق ${worst} دقيقة: ${failures.joinToString()}", failures.isEmpty())
        val externalCities = rows.map { it.city }.distinct()
        assertTrue("المرجع الخارجي لازم يغطي ٣ مدن على الأقل، وطلع ${externalCities.size}", externalCities.size >= 3)
        externalCities.forEach { id ->
            val city = PrayerCities.byId(id)
            assertNotNull("مدينة في المرجع الخارجي مش في قائمة التطبيق: $id", city)
            // الرابط نفسه فيه إحداثيات الطلب: لازم تكون إحداثيات المدينة اللي في التطبيق،
            // وإلا الصف مش بيقيس نفس المكان.
            rows.filter { it.city == id }.forEach { row ->
                val source = row.source ?: error("صف من غير رابط مصدر: $id ${row.date}")
                val query = source.substringAfter('?', "")
                val latitude = query.substringAfter("latitude=", "").substringBefore('&').toDoubleOrNull()
                val longitude = query.substringAfter("longitude=", "").substringBefore('&').toDoubleOrNull()
                assertNotNull("رابط من غير latitude: $source", latitude)
                assertNotNull("رابط من غير longitude: $source", longitude)
                assertEquals("خط عرض $id في $source", city!!.latitude, latitude!!, 0.0001)
                assertEquals("خط طول $id في $source", city.longitude, longitude!!, 0.0001)
            }
        }
    }

    @Test
    fun timesAreStrictlyIncreasingEveryDay() {
        val (cities, rows) = PrayerTestData.parse("prayer-times-reference.tsv")
        val failures = mutableListOf<String>()
        rows.forEach { row ->
            val day = PrayerCalculator.day(cities.getValue(row.city), LocalDate.parse(row.date)) ?: return@forEach
            Prayer.entries.zipWithNext().forEach { (first, second) ->
                if (!day[second].isAfter(day[first])) {
                    failures += "${row.city} ${row.date}: ${second.name} مش بعد ${first.name}"
                }
            }
        }
        assertTrue(failures.take(5).joinToString("\n"), failures.isEmpty())
    }

    @Test
    fun ramadanRuleIsOneHundredAndTwentyMinutesOnTheDayItself() {
        val dammam = PrayerCities.byId("dammam")!!
        val beforeRamadan = LocalDate.parse("2027-02-07")
        val firstOfRamadan = LocalDate.parse("2027-02-08")

        assertFalse("٧ فبراير مش رمضان", HijriDates.isRamadan(beforeRamadan))
        assertTrue("٨ فبراير أول رمضان ١٤٤٨", HijriDates.isRamadan(firstOfRamadan))

        val before = PrayerCalculator.day(dammam, beforeRamadan)!!
        val first = PrayerCalculator.day(dammam, firstOfRamadan)!!
        assertEquals(90L, minutesBetween(before[Prayer.Maghrib], before[Prayer.Isha]))
        assertEquals(120L, minutesBetween(first[Prayer.Maghrib], first[Prayer.Isha]))
    }

    @Test
    fun summerTimeSwitchFollowsTheCityZoneNotAFixedOffset() {
        val london = PrayerCities.byId("london")!!
        val winter = PrayerCalculator.day(london, LocalDate.parse("2027-03-27"))!!
        val summer = PrayerCalculator.day(london, LocalDate.parse("2027-03-28"))!!

        assertEquals(ZoneOffset.ofHours(0), winter[Prayer.Fajr].atZone(london.zone).offset)
        assertEquals(ZoneOffset.ofHours(1), summer[Prayer.Fajr].atZone(london.zone).offset)

        // الساعة اللي بتتعرض بتيجي من منطقة المدينة مش من إزاحة ثابتة: يوم
        // ٢٨ مارس ٢٠٢٧ الساعة اتقدّمت، فالفجر في الساعة المحلية بيتأخر ساعة
        // تقريبًا. القيم من مرجع المكتبة (prayer-times-reference.tsv).
        assertEquals("٣:٤٨ ص", PrayerFormat.clock(winter.localTime(Prayer.Fajr, london.zone)))
        assertEquals("٤:٤٦ ص", PrayerFormat.clock(summer.localTime(Prayer.Fajr, london.zone)))

        val cairo = PrayerCities.byId("cairo")!!
        val cairoBefore = PrayerCalculator.day(cairo, LocalDate.parse("2027-04-29"))!!
        val cairoAfter = PrayerCalculator.day(cairo, LocalDate.parse("2027-04-30"))!!
        assertEquals(ZoneOffset.ofHours(2), cairoBefore[Prayer.Fajr].atZone(cairo.zone).offset)
        assertEquals(ZoneOffset.ofHours(3), cairoAfter[Prayer.Fajr].atZone(cairo.zone).offset)
        assertEquals("٣:٤٥ ص", PrayerFormat.clock(cairoBefore.localTime(Prayer.Fajr, cairo.zone)))
        assertEquals("٤:٤٤ ص", PrayerFormat.clock(cairoAfter.localTime(Prayer.Fajr, cairo.zone)))
    }

    @Test
    fun polarNightAndMidnightSunHaveNoTimes() {
        val tromso = PrayerLocation("tromso", "ترومسو", 69.6492, 18.9553, ZoneId.of("Europe/Oslo"))
        assertNull("الشمس مش بتشرق في ديسمبر", PrayerCalculator.day(tromso, LocalDate.parse("2026-12-15")))
        assertNull("الشمس مش بتغرب في يونيو", PrayerCalculator.day(tromso, LocalDate.parse("2027-06-21")))
    }

    @Test
    fun highLatitudeFallsBackToHalfTheNightAndStaysOrdered() {
        val london = PrayerCities.byId("london")!!
        val maybeDay: PrayerDay? = PrayerCalculator.day(london, LocalDate.parse("2027-06-15"))
        assertNotNull("لندن في يونيو لازم تطلع مواقيت", maybeDay)
        val day = maybeDay!!
        Prayer.entries.zipWithNext().forEach { (first, second) ->
            assertTrue("${second.name} بعد ${first.name}", day[second].isAfter(day[first]))
        }
        // الفجر ١٨٫٥° مش متحقق في يونيو عند ٥١٫٥°، فبيتاخد نصف الليل.
        val fajrToSunrise = minutesBetween(day[Prayer.Fajr], day[Prayer.Sunrise])
        assertTrue("الفجر قبل الشروق بفترة معقولة: $fajrToSunrise دقيقة", fajrToSunrise in 60L..400L)
    }

    private fun minutes(value: String): Int {
        val parts = value.split(":")
        return parts[0].toInt() * 60 + parts[1].toInt()
    }

    private fun minutesBetween(from: java.time.Instant, to: java.time.Instant): Long =
        Duration.between(from, to).toMinutes()
}
