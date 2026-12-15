package site.nooreleman.app.prayer

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/** الصلوات الست اللي بتتعرض في الشاشة، بترتيب اليوم. */
enum class Prayer {
    Fajr,
    Sunrise,
    Dhuhr,
    Asr,
    Maghrib,
    Isha,
    ;

    /** الشروق مش صلاة، فمش بيتحسب في «الصلاة القادمة» ولا في العدّاد. */
    val isPrayer: Boolean get() = this != Sunrise
}

/**
 * ثوابت طريقة الحساب. خطوة ١٢ بتستخدم أم القرى بس، والاختيار بين الطرق
 * بييجي في خطوة ١٣، فمفيش هنا طرق تانية غير متجرّبة.
 */
data class PrayerParams(
    val fajrAngle: Double,
    val ishaIntervalMinutes: Int,
    val asrShadowLength: Double,
) {
    companion object {
        /** أم القرى: الفجر ١٨٫٥°، العشاء ٩٠ دقيقة بعد المغرب، والعصر على مذهب الشافعي. */
        val UmmAlQura = PrayerParams(fajrAngle = 18.5, ishaIntervalMinutes = 90, asrShadowLength = 1.0)

        /** في رمضان أم القرى بتخلي العشاء ١٢٠ دقيقة بعد المغرب. */
        const val RAMADAN_ISHA_MINUTES = 120
    }
}

/** مكان حساب المواقيت: إحداثياته ومنطقته الزمنية عشان الوقت يظهر بتوقيت البلد مش توقيت الجهاز. */
data class PrayerLocation(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val zone: ZoneId,
)

/** مواقيت يوم واحد في مكان واحد، كل واحدة لحظة مطلقة. */
data class PrayerDay(
    val date: LocalDate,
    val times: Map<Prayer, Instant>,
) {
    operator fun get(prayer: Prayer): Instant = times.getValue(prayer)

    /** الساعة المحلية في المدينة، عشان العرض ما يتأثرش بتوقيت الجهاز. */
    fun localTime(prayer: Prayer, zone: ZoneId): LocalTime = times.getValue(prayer).atZone(zone).toLocalTime()
}
