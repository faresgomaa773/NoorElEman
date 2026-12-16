package site.nooreleman.app.prayer

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.floor

/**
 * حساب مواقيت يوم كامل على الجهاز، من غير نت.
 *
 * الطريقة: أم القرى (الفجر ١٨٫٥°، العشاء ٩٠ دقيقة بعد المغرب و١٢٠ في رمضان،
 * العصر على مذهب الشافعي)، ولو الزاوية مش متحققة في خطوط العرض العالية بنستخدم
 * قاعدة نصف الليل: الفجر قبل الشروق بنصف ما بين الغروب وشروق اليوم التالي،
 * والعشاء بعد المغرب بنصفه. لو الشمس نفسها مش بتشرق أو تغرب (جوه الدائرة
 * القطبية) بترجع null، والشاشة بتقول إن المواقيت مش متاحة بدل ما تعرض رقم غلط.
 */
object PrayerCalculator {

    fun day(
        location: PrayerLocation,
        date: LocalDate,
        params: PrayerParams = PrayerParams.UmmAlQura,
    ): PrayerDay? {
        val today = SolarTime(date, location.latitude, location.longitude)
        val tomorrow = SolarTime(date.plusDays(1), location.latitude, location.longitude)

        val transit = instantAt(date, today.transit) ?: return null
        val sunrise = instantAt(date, today.sunrise) ?: return null
        val sunset = instantAt(date, today.sunset) ?: return null
        val asr = instantAt(date, today.afternoon(params.asrShadowLength)) ?: return null
        val tomorrowSunrise = instantAt(date.plusDays(1), tomorrow.sunrise) ?: return null

        val nightMillis = Duration.between(sunset, tomorrowSunrise).toMillis()
        val angleFajr = instantAt(date, today.hourAngle(-params.fajrAngle, afterTransit = false))
        val safeFajr = sunrise.minusMillis(nightMillis / 2)
        val fajr = if (angleFajr == null || safeFajr.isAfter(angleFajr)) safeFajr else angleFajr

        // العشاء: طريقة بزاوية (زي رابطة العالم الإسلامي)، وطريقة بمدة بعد
        // المغرب (زي أم القرى، و١٢٠ دقيقة في رمضان). لو الطريقة بزاوية والزاوية
        // مش متحقة في خطوط العرض العالية، بنستخدم نفس قاعدة الفجر في الاتجاه
        // التاني: نص الليل بعد المغرب.
        val isha = if (params.ishaByAngle) {
            val byAngle = instantAt(date, today.hourAngle(-params.ishaAngle!!, afterTransit = true))
            val halfNight = sunset.plusMillis(nightMillis / 2)
            when {
                byAngle == null -> halfNight
                halfNight.isBefore(byAngle) -> halfNight
                else -> byAngle
            }
        } else {
            val ishaInterval = if (HijriDates.isRamadan(date)) {
                PrayerParams.RAMADAN_ISHA_MINUTES
            } else {
                params.ishaIntervalMinutes
            }
            sunset.plusSeconds(ishaInterval * 60L)
        }

        return PrayerDay(
            date = date,
            times = mapOf(
                Prayer.Fajr to adjusted(fajr, Prayer.Fajr, params),
                Prayer.Sunrise to adjusted(sunrise, Prayer.Sunrise, params),
                Prayer.Dhuhr to adjusted(transit, Prayer.Dhuhr, params),
                Prayer.Asr to adjusted(asr, Prayer.Asr, params),
                Prayer.Maghrib to adjusted(sunset, Prayer.Maghrib, params),
                Prayer.Isha to adjusted(isha, Prayer.Isha, params),
            ),
        )
    }

    /**
     * مواقيت كذا يوم متتالي، بترجع الأيام اللي اتحسبت بس. الواجهة بتطلب
     * إمبارح والنهارده وبكرة عشان «الصلاة القادمة» تفضل صح قبل الفجر وبعد العشاء.
     */
    fun days(
        location: PrayerLocation,
        from: LocalDate,
        count: Int,
        params: PrayerParams = PrayerParams.UmmAlQura,
    ): List<PrayerDay> = (0 until count).mapNotNull { offset -> day(location, from.plusDays(offset.toLong()), params) }

    /**
     * تحويل الساعات الفلكية لجزء من الثانية على اليوم، بنفس ترتيب المكتبة:
     * ساعة كاملة، ثم دقيقة، ثم ثانية — والطرح مش مجمّع.
     */
    private fun instantAt(date: LocalDate, hours: Double): Instant? {
        if (!hours.isFinite()) return null
        val wholeHours = floor(hours)
        val minutes = floor((hours - wholeHours) * 60)
        val seconds = floor((hours - (wholeHours + minutes / 60)) * 60 * 60)
        val dayStart = date.atStartOfDay().toInstant(ZoneOffset.UTC)
        return dayStart.plusSeconds((wholeHours * 3600 + minutes * 60 + seconds).toLong())
    }

    /**
     * زيادة الطريقة (زي +١ دقيقة للظهر عند رابطة العالم الإسلامي) بتتطبق قبل
     * التقريب، بنفس ترتيب المكتبة: roundedMinute(dateByAddingMinutes(raw, adj)).
     */
    private fun adjusted(instant: Instant, prayer: Prayer, params: PrayerParams): Instant {
        val minutes = params.adjustments[prayer] ?: 0
        return roundedMinute(if (minutes == 0) instant else instant.plusSeconds(minutes * 60L))
    }

    /** التقريب لأقرب دقيقة، زي المكتبة: ٣٠ ثانية أو أكتر تطلع لفوق. */
    private fun roundedMinute(instant: Instant): Instant {
        val seconds = Math.floorMod(instant.epochSecond, 60L)
        val offset = if (seconds >= 30) 60 - seconds else -seconds
        return instant.plusSeconds(offset)
    }
}
