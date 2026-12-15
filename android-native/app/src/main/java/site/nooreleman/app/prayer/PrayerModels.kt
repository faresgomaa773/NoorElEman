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
 * ثوابت طريقة الحساب.
 *
 * الطرق منقولة من نفس المكتبة اللي الموقع بيستخدمها (adhan 4.4.6): زاوية
 * الفجر، وزاوية العشاء أو المدة بعد المغرب، وزيادات الدقائق اللي الطريقة
 * بتفرضها على صلاة معيّنة. الأرقام منقولة كما هي، مش مجتهدة.
 */
data class PrayerParams(
    val id: CalculationMethodId,
    val fajrAngle: Double,
    val ishaAngle: Double?,
    val ishaIntervalMinutes: Int,
    val asrShadowLength: Double,
    /** دقائق بتتضاف (أو تتطرح) بعد الحساب، زي ما الطريقة نفسها بتقول. */
    val adjustments: Map<Prayer, Int> = emptyMap(),
) {
    /** الطريقة بتحدد العشاء بزاوية، مش بمدة بعد المغرب. */
    val ishaByAngle: Boolean get() = ishaAngle != null

    companion object {
        /** أم القرى: الفجر ١٨٫٥°، العشاء ٩٠ دقيقة بعد المغرب، والعصر على مذهب الشافعي. */
        val UmmAlQura = PrayerParams(
            id = CalculationMethodId.UmmAlQura,
            fajrAngle = 18.5,
            ishaAngle = null,
            ishaIntervalMinutes = 90,
            asrShadowLength = 1.0,
        )

        /** في رمضان أم القرى بتخلي العشاء ١٢٠ دقيقة بعد المغرب. */
        const val RAMADAN_ISHA_MINUTES = 120
    }
}

/**
 * الطرق المتاحة للاختيار. أم القرى الأولى لأنها الافتراضي في السعودية والخليج.
 */
enum class CalculationMethodId(val id: String, val label: String) {
    UmmAlQura("umm_al_qura", "أم القرى"),
    MuslimWorldLeague("mwl", "رابطة العالم الإسلامي"),
    Egyptian("egyptian", "الهيئة المصرية العامة للمساحة"),
    Karachi("karachi", "جامعة العلوم الإسلامية بكراتشي"),
    NorthAmerica("isna", "الجمعية الإسلامية لأمريكا الشمالية"),
    ;

    companion object {
        /** طريقة محفوظة مش معروفة (نسخة قديمة أو بيانات تالفة) ترجع للافتراضي. */
        fun fromId(id: String?): CalculationMethodId =
            entries.firstOrNull { it.id == id } ?: UmmAlQura
    }
}

/**
 * إعدادات كل طريقة، منقولة حرفيًا من `CalculationMethod` في المكتبة.
 */
object CalculationMethods {

    val all: List<PrayerParams> = listOf(
        PrayerParams.UmmAlQura,
        // Muslim World League: فجر ١٨°، عشاء ١٧°، والظهر +١ دقيقة.
        PrayerParams(
            id = CalculationMethodId.MuslimWorldLeague,
            fajrAngle = 18.0,
            ishaAngle = 17.0,
            ishaIntervalMinutes = 0,
            asrShadowLength = 1.0,
            adjustments = mapOf(Prayer.Dhuhr to 1),
        ),
        // Egyptian General Authority of Survey: فجر ١٩٫٥°، عشاء ١٧٫٥°، والظهر +١.
        PrayerParams(
            id = CalculationMethodId.Egyptian,
            fajrAngle = 19.5,
            ishaAngle = 17.5,
            ishaIntervalMinutes = 0,
            asrShadowLength = 1.0,
            adjustments = mapOf(Prayer.Dhuhr to 1),
        ),
        // University of Islamic Sciences, Karachi: فجر ١٨°، عشاء ١٨°، والظهر +١.
        PrayerParams(
            id = CalculationMethodId.Karachi,
            fajrAngle = 18.0,
            ishaAngle = 18.0,
            ishaIntervalMinutes = 0,
            asrShadowLength = 1.0,
            adjustments = mapOf(Prayer.Dhuhr to 1),
        ),
        // ISNA: فجر ١٥°، عشاء ١٥°، والظهر +١.
        PrayerParams(
            id = CalculationMethodId.NorthAmerica,
            fajrAngle = 15.0,
            ishaAngle = 15.0,
            ishaIntervalMinutes = 0,
            asrShadowLength = 1.0,
            adjustments = mapOf(Prayer.Dhuhr to 1),
        ),
    )

    fun byId(id: CalculationMethodId): PrayerParams = all.first { it.id == id }

    fun byStoredId(raw: String?): PrayerParams = byId(CalculationMethodId.fromId(raw))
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
