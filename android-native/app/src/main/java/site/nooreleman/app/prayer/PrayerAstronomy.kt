package site.nooreleman.app.prayer

import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.tan
import kotlin.math.truncate

/**
 * الجزء الفلكي من حساب المواقيت: موقع الشمس، معادلة الزمن، وزوايا الساعة.
 *
 * الخوارزمية منقولة من مكتبة Adhan (Batoul Apps، رخصة MIT) بنفس الخطوات
 * والأرقام، عشان التطبيق والموقع يطلعوا نفس الدقيقة على نفس المدينة.
 * المصدر والترخيص مكتوبين في NOTICE وفي شاشة «مصادر وتراخيص».
 *
 * كل الزوايا بالدرجات، والأوقات اللي بترجع من هنا بالساعات من منتصف ليل UTC
 * لليوم المطلوب — التحويل لتوقيت المدينة بيحصل في [PrayerCalculator].
 */
internal object PrayerAstronomy {

    /** ارتفاع حافة الشمس لحظة الشروق والغروب: ٥٠ دقيقة قوس تحت الأفق. */
    const val HORIZON = -50.0 / 60.0

    fun degreesToRadians(degrees: Double): Double = degrees * PI / 180.0

    fun radiansToDegrees(radians: Double): Double = radians * 180.0 / PI

    fun normalizeToScale(num: Double, max: Double): Double = num - max * floor(num / max)

    fun unwindAngle(angle: Double): Double = normalizeToScale(angle, 360.0)

    fun quadrantShiftAngle(angle: Double): Double =
        if (angle >= -180 && angle <= 180) angle else angle - 360 * round(angle / 360)

    /** اليوم اليولياني لتاريخ ميلادي، زي معادلة صفحة ٦٠ في Astronomical Algorithms. */
    fun julianDay(year: Int, month: Int, day: Int, hours: Double = 0.0): Double {
        val y = if (month > 2) year else year - 1
        val m = if (month > 2) month else month + 12
        val d = day + hours / 24.0
        val a = truncate(y / 100.0)
        val b = truncate(2 - a + truncate(a / 4.0))
        val i0 = truncate(365.25 * (y + 4716))
        val i1 = truncate(30.6001 * (m + 1))
        return i0 + i1 + d + b - 1524.5
    }

    fun julianCentury(julianDay: Double): Double = (julianDay - 2451545.0) / 36525.0

    fun meanSolarLongitude(t: Double): Double =
        unwindAngle(280.4664567 + 36000.76983 * t + 0.0003032 * t * t)

    fun meanLunarLongitude(t: Double): Double = unwindAngle(218.3165 + 481267.8813 * t)

    fun ascendingLunarNodeLongitude(t: Double): Double =
        unwindAngle(125.04452 - 1934.136261 * t + 0.0020708 * t * t + t * t * t / 450000.0)

    fun meanSolarAnomaly(t: Double): Double =
        unwindAngle(357.52911 + 35999.05029 * t - 0.0001537 * t * t)

    fun solarEquationOfTheCenter(t: Double, meanAnomaly: Double): Double {
        val m = degreesToRadians(meanAnomaly)
        val term1 = (1.914602 - 0.004817 * t - 0.000014 * t * t) * sin(m)
        val term2 = (0.019993 - 0.000101 * t) * sin(2 * m)
        val term3 = 0.000289 * sin(3 * m)
        return term1 + term2 + term3
    }

    fun apparentSolarLongitude(t: Double, meanLongitude: Double): Double {
        val longitude = meanLongitude + solarEquationOfTheCenter(t, meanSolarAnomaly(t))
        val omega = 125.04 - 1934.136 * t
        return unwindAngle(longitude - 0.00569 - 0.00478 * sin(degreesToRadians(omega)))
    }

    fun meanObliquityOfTheEcliptic(t: Double): Double =
        23.439291 - 0.013004167 * t - 0.0000001639 * t * t + 0.0000005036 * t * t * t

    fun apparentObliquityOfTheEcliptic(t: Double, meanObliquity: Double): Double {
        val omega = 125.04 - 1934.136 * t
        return meanObliquity + 0.00256 * cos(degreesToRadians(omega))
    }

    fun meanSiderealTime(t: Double): Double {
        val jd = t * 36525 + 2451545.0
        val term1 = 280.46061837
        val term2 = 360.98564736629 * (jd - 2451545)
        val term3 = 0.000387933 * t * t
        val term4 = t * t * t / 38710000.0
        return unwindAngle(term1 + term2 + term3 - term4)
    }

    fun nutationInLongitude(solarLongitude: Double, lunarLongitude: Double, ascendingNode: Double): Double {
        val term1 = -17.2 / 3600 * sin(degreesToRadians(ascendingNode))
        val term2 = 1.32 / 3600 * sin(2 * degreesToRadians(solarLongitude))
        val term3 = 0.23 / 3600 * sin(2 * degreesToRadians(lunarLongitude))
        val term4 = 0.21 / 3600 * sin(2 * degreesToRadians(ascendingNode))
        return term1 - term2 - term3 + term4
    }

    fun nutationInObliquity(solarLongitude: Double, lunarLongitude: Double, ascendingNode: Double): Double {
        val term1 = 9.2 / 3600 * cos(degreesToRadians(ascendingNode))
        val term2 = 0.57 / 3600 * cos(2 * degreesToRadians(solarLongitude))
        val term3 = 0.1 / 3600 * cos(2 * degreesToRadians(lunarLongitude))
        val term4 = 0.09 / 3600 * cos(2 * degreesToRadians(ascendingNode))
        return term1 + term2 + term3 - term4
    }

    fun altitudeOfCelestialBody(latitude: Double, declination: Double, localHourAngle: Double): Double {
        val term1 = sin(degreesToRadians(latitude)) * sin(degreesToRadians(declination))
        val term2 = cos(degreesToRadians(latitude)) * cos(degreesToRadians(declination)) *
            cos(degreesToRadians(localHourAngle))
        return radiansToDegrees(asin(term1 + term2))
    }

    /** وقت العبور التقريبي (الزوال) بالساعات. */
    fun approximateTransit(longitude: Double, siderealTime: Double, rightAscension: Double): Double {
        val m0 = normalizeToScale((rightAscension - longitude - siderealTime) / 360.0, 1.0)
        // قرب خط تغيير التاريخ: m0 ممكن يقع على اليوم الغلط، فبنقارنه بوقت زوال
        // تقريبي مبني على خط الطول ونصلّحه بدورة يوم كاملة.
        val expectedTransit = normalizeToScale((12.0 - longitude / 15.0) / 24.0, 1.0)
        return when {
            m0 - expectedTransit > 0.5 -> m0 - 1.0
            expectedTransit - m0 > 0.5 -> m0 + 1.0
            else -> m0
        }
    }

    fun correctedTransit(
        approximateTransit: Double,
        longitude: Double,
        siderealTime: Double,
        rightAscension: Double,
        previousRightAscension: Double,
        nextRightAscension: Double,
    ): Double {
        val theta = unwindAngle(siderealTime + 360.985647 * approximateTransit)
        val a = unwindAngle(interpolateAngles(rightAscension, previousRightAscension, nextRightAscension, approximateTransit))
        val h = quadrantShiftAngle(theta - (-longitude) - a)
        val dm = h / -360.0
        return (approximateTransit + dm) * 24
    }

    fun correctedHourAngle(
        approximateTransit: Double,
        angle: Double,
        latitude: Double,
        longitude: Double,
        afterTransit: Boolean,
        siderealTime: Double,
        rightAscension: Double,
        previousRightAscension: Double,
        nextRightAscension: Double,
        declination: Double,
        previousDeclination: Double,
        nextDeclination: Double,
    ): Double {
        val term1 = sin(degreesToRadians(angle)) - sin(degreesToRadians(latitude)) * sin(degreesToRadians(declination))
        val term2 = cos(degreesToRadians(latitude)) * cos(degreesToRadians(declination))
        val h0 = radiansToDegrees(acos(term1 / term2))
        val m = if (afterTransit) approximateTransit + h0 / 360.0 else approximateTransit - h0 / 360.0
        val theta = unwindAngle(siderealTime + 360.985647 * m)
        val a = unwindAngle(interpolateAngles(rightAscension, previousRightAscension, nextRightAscension, m))
        val delta = interpolate(declination, previousDeclination, nextDeclination, m)
        val h = theta - (-longitude) - a
        val altitude = altitudeOfCelestialBody(latitude, delta, h)
        val term3 = altitude - angle
        val term4 = 360 * cos(degreesToRadians(delta)) * cos(degreesToRadians(latitude)) * sin(degreesToRadians(h))
        val dm = term3 / term4
        return (m + dm) * 24
    }

    /** استقراء خطي بين قيمتين متساويتي البعد. */
    fun interpolate(y2: Double, y1: Double, y3: Double, n: Double): Double {
        val a = y2 - y1
        val b = y3 - y2
        val c = b - a
        return y2 + n / 2 * (a + b + n * c)
    }

    /** نفس الاستقراء لكن بزوايا ملفوفة، عشان العبور من ٣٦٠ لصفر ما يقلبش الناتج. */
    fun interpolateAngles(y2: Double, y1: Double, y3: Double, n: Double): Double {
        val a = unwindAngle(y2 - y1)
        val b = unwindAngle(y3 - y2)
        val c = b - a
        return y2 + n / 2 * (a + b + n * c)
    }
}

/** موقع الشمس في لحظة معيّنة: الميل، المطلع المستقيم، والزمن النجمي الظاهري. */
internal class SolarCoordinates(julianDay: Double) {

    val declination: Double
    val rightAscension: Double
    val apparentSiderealTime: Double

    init {
        val t = PrayerAstronomy.julianCentury(julianDay)
        val meanLongitude = PrayerAstronomy.meanSolarLongitude(t)
        val lunarLongitude = PrayerAstronomy.meanLunarLongitude(t)
        val ascendingNode = PrayerAstronomy.ascendingLunarNodeLongitude(t)
        val lambda = PrayerAstronomy.degreesToRadians(PrayerAstronomy.apparentSolarLongitude(t, meanLongitude))
        val sidereal = PrayerAstronomy.meanSiderealTime(t)
        val dPsi = PrayerAstronomy.nutationInLongitude(meanLongitude, lunarLongitude, ascendingNode)
        val dEpsilon = PrayerAstronomy.nutationInObliquity(meanLongitude, lunarLongitude, ascendingNode)
        val meanObliquity = PrayerAstronomy.meanObliquityOfTheEcliptic(t)
        val apparentObliquity = PrayerAstronomy.degreesToRadians(
            PrayerAstronomy.apparentObliquityOfTheEcliptic(t, meanObliquity),
        )

        declination = PrayerAstronomy.radiansToDegrees(asin(sin(apparentObliquity) * sin(lambda)))
        rightAscension = PrayerAstronomy.unwindAngle(
            PrayerAstronomy.radiansToDegrees(atan2(cos(apparentObliquity) * sin(lambda), cos(lambda))),
        )
        apparentSiderealTime = sidereal +
            dPsi * 3600 * cos(PrayerAstronomy.degreesToRadians(meanObliquity + dEpsilon)) / 3600
    }
}

/**
 * أوقات الشمس ليوم واحد في موقع واحد، بالساعات من منتصف ليل UTC.
 * الزوال والشروق والغروب بيتحسبوا مرة واحدة، وزوايا الصلوات بتبني عليهم.
 */
internal class SolarTime(date: LocalDate, private val latitude: Double, private val longitude: Double) {

    private val solar = SolarCoordinates(
        PrayerAstronomy.julianDay(date.year, date.monthValue, date.dayOfMonth),
    )
    private val previousSolar = SolarCoordinates(
        PrayerAstronomy.julianDay(date.year, date.monthValue, date.dayOfMonth) - 1,
    )
    private val nextSolar = SolarCoordinates(
        PrayerAstronomy.julianDay(date.year, date.monthValue, date.dayOfMonth) + 1,
    )
    private val approximateTransit = PrayerAstronomy.approximateTransit(
        longitude,
        solar.apparentSiderealTime,
        solar.rightAscension,
    )

    val transit: Double = PrayerAstronomy.correctedTransit(
        approximateTransit,
        longitude,
        solar.apparentSiderealTime,
        solar.rightAscension,
        previousSolar.rightAscension,
        nextSolar.rightAscension,
    )

    val sunrise: Double get() = hourAngle(PrayerAstronomy.HORIZON, afterTransit = false)

    val sunset: Double get() = hourAngle(PrayerAstronomy.HORIZON, afterTransit = true)

    val declination: Double get() = solar.declination

    /** الوقت اللي تكون فيه الشمس تحت الأفق بزاوية معيّنة، بالساعات. */
    fun hourAngle(angle: Double, afterTransit: Boolean): Double = PrayerAstronomy.correctedHourAngle(
        approximateTransit = approximateTransit,
        angle = angle,
        latitude = latitude,
        longitude = longitude,
        afterTransit = afterTransit,
        siderealTime = solar.apparentSiderealTime,
        rightAscension = solar.rightAscension,
        previousRightAscension = previousSolar.rightAscension,
        nextRightAscension = nextSolar.rightAscension,
        declination = solar.declination,
        previousDeclination = previousSolar.declination,
        nextDeclination = nextSolar.declination,
    )

    /**
     * وقت العصر: لما ظل الشيء يبقى بطول معيّن (١ للشافعي، ٢ للحنفي)
     * بعد ظل الزوال.
     */
    fun afternoon(shadowLength: Double): Double {
        val tangent = abs(latitude - solar.declination)
        val inverse = shadowLength + tan(PrayerAstronomy.degreesToRadians(tangent))
        val angle = PrayerAstronomy.radiansToDegrees(atan(1.0 / inverse))
        return hourAngle(angle, afterTransit = true)
    }
}
