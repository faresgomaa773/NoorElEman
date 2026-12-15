package site.nooreleman.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import site.nooreleman.app.prayer.Prayer
import site.nooreleman.app.prayer.PrayerAstronomy
import site.nooreleman.app.prayer.PrayerCalculator
import site.nooreleman.app.prayer.PrayerCities
import site.nooreleman.app.prayer.SolarCoordinates
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.floor
import kotlin.math.tan

/**
 * بوابة على الفرق المعروف في العصر.
 *
 * المكتبة (adhan 4.4.6) بتحسب ظل الزوال بميل الشمس عند ٠٠:٠٠ UT، مش عند الزوال،
 * وفيها تعليق `TODO source shadow angle calculation` على السطر ده. إحنا بنطابق
 * المكتبة بالظبط (الاختبار ده بيثبت كده سطر بسطر)، والموقع بيستخدم نفس المكتبة،
 * فالتطبيق والموقع لازم يقولوا نفس الدقيقة.
 *
 * الاختبار ده بيقيس الفرق بين اللي بنحسبه والنسخة اللي بتستخدم ميل الشمس عند
 * الزوال، ويتأكد إنه ما يتعداش دقيقة واحدة في أي مدينة من مدن التطبيق على مدار
 * سنة كاملة. لو المكتبة عدّلت حساباتها، أو حد غيّر ميل الشمس عندنا، الرقم بيتحرك
 * والاختبار بيفشل — وده وقته نتكلم.
 */
class AsrDeclinationBoundTest {

    /** العصر كأرقام ثواني UTC، بنفس تقريب الدقيقة اللي في المحرك. */
    private fun asrEpoch(date: LocalDate, lat: Double, lon: Double, transitDeclination: Boolean): Long {
        val jd = PrayerAstronomy.julianDay(date.year, date.monthValue, date.dayOfMonth)
        val solar = SolarCoordinates(jd)
        val previous = SolarCoordinates(jd - 1)
        val next = SolarCoordinates(jd + 1)
        val transit = PrayerAstronomy.approximateTransit(lon, solar.apparentSiderealTime, solar.rightAscension)
        val declination = if (transitDeclination) {
            PrayerAstronomy.interpolate(solar.declination, previous.declination, next.declination, transit)
        } else {
            solar.declination
        }
        val tangent = abs(lat - declination)
        val inverse = 1.0 + tan(PrayerAstronomy.degreesToRadians(tangent))
        val angle = PrayerAstronomy.radiansToDegrees(atan(1.0 / inverse))
        val hours = PrayerAstronomy.correctedHourAngle(
            transit, angle, lat, lon, true,
            solar.apparentSiderealTime, solar.rightAscension,
            previous.rightAscension, next.rightAscension,
            solar.declination, previous.declination, next.declination,
        )
        val wholeHours = floor(hours)
        val minutes = floor((hours - wholeHours) * 60)
        val seconds = floor((hours - (wholeHours + minutes / 60)) * 60 * 60)
        val epoch = date.atStartOfDay().toInstant(ZoneOffset.UTC).epochSecond +
            (wholeHours * 3600 + minutes * 60 + seconds).toLong()
        val rest = Math.floorMod(epoch, 60L)
        return if (rest >= 30) epoch + (60 - rest) else epoch - rest
    }

    @Test
    fun asrStaysWithinOneMinuteOfTheTransitDeclinationVariantAtEveryCity() {
        val start = LocalDate.parse("2027-01-01")
        var worst = 0L
        var worstWhere = ""
        val lines = mutableListOf<String>()
        PrayerCities.all.forEach { city ->
            var cityWorst = 0L
            var early = 0
            var late = 0
            var same = 0
            for (day in 0 until 365) {
                val date = start.plusDays(day.toLong())
                val ours = asrEpoch(date, city.latitude, city.longitude, transitDeclination = false)
                val transitVariant = asrEpoch(date, city.latitude, city.longitude, transitDeclination = true)
                // صدق أداة القياس: نسخة ٠٠:٠٠ UT لازم تساوي مخرج المحرك بالظبط،
                // وإلا الرقم اللي بنقيس بيه مش هو الرقم اللي بيتعرض.
                assertEquals(
                    "${city.id} $date: أداة القياس مش مطابقة للمحرك",
                    PrayerCalculator.day(city, date)!![Prayer.Asr].epochSecond,
                    ours,
                )
                val diff = transitVariant - ours
                when {
                    diff > 0 -> early++
                    diff < 0 -> late++
                    else -> same++
                }
                if (abs(diff) > cityWorst) cityWorst = abs(diff)
            }
            assertTrue(
                "${city.id}: فرق العصر ${cityWorst}ث أكبر من دقيقة (بدري $early يوم، متأخر $late يوم)",
                cityWorst <= 60,
            )
            if (cityWorst > worst) {
                worst = cityWorst
                worstWhere = city.id
            }
            lines += "${city.id}: أقصى ${cityWorst}ث، بدري $early، متأخر $late، مطابق $same"
        }
        // الفرق مش صفر: المكتبة فعلًا بتحسب بميل ٠٠:٠٠ UT. لو بقى صفر يبقى المكتبة
        // عدّلت حساباتها وشرحنا في PRAYER.md بقى قديم.
        assertTrue("الفرق المتوقع مش ظاهر (أقصى $worst على $worstWhere) — راجع الشرح في PRAYER.md", worst >= 30)
        println(lines.joinToString("\n"))
        println("أقصى فرق في مدن التطبيق: ${worst}ث على $worstWhere")
    }
}
