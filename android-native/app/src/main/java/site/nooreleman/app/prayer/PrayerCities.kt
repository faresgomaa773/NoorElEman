package site.nooreleman.app.prayer

import java.time.ZoneId

/**
 * المدن الجاهزة لاختيار المواقيت، نفس قائمة الموقع بنفس الإحداثيات والمناطق
 * الزمنية، عشان رقم التطبيق ورقم الموقع ما يختلفوش لنفس المدينة.
 *
 * الإحداثيات تقريبية لمركز المدينة، ودقة الدقيقة في المواقيت مش بتتأثر بفروق
 * كيلومترات. الافتراضي بييجي من منطقة الجهاز الزمنية.
 */
object PrayerCities {

    val all: List<PrayerLocation> = listOf(
        city("makkah", "مكة المكرمة", 21.4225, 39.8262, "Asia/Riyadh"),
        city("madinah", "المدينة المنورة", 24.4672, 39.6111, "Asia/Riyadh"),
        city("riyadh", "الرياض", 24.7136, 46.6753, "Asia/Riyadh"),
        city("jeddah", "جدة", 21.4858, 39.1925, "Asia/Riyadh"),
        city("dammam", "الدمام", 26.4207, 50.0888, "Asia/Riyadh"),
        city("abha", "أبها", 18.2164, 42.5053, "Asia/Riyadh"),
        city("tabuk", "تبوك", 28.3835, 36.5662, "Asia/Riyadh"),
        city("cairo", "القاهرة", 30.0444, 31.2357, "Africa/Cairo"),
        city("alexandria", "الإسكندرية", 31.2001, 29.9187, "Africa/Cairo"),
        city("khartoum", "الخرطوم", 15.5007, 32.5599, "Africa/Khartoum"),
        city("amman", "عمّان", 31.9539, 35.9106, "Asia/Amman"),
        city("dubai", "دبي", 25.2048, 55.2708, "Asia/Dubai"),
        city("doha", "الدوحة", 25.2854, 51.5310, "Asia/Qatar"),
        city("kuwait", "مدينة الكويت", 29.3759, 47.9774, "Asia/Kuwait"),
        city("beirut", "بيروت", 33.8938, 35.5018, "Asia/Beirut"),
        city("baghdad", "بغداد", 33.3152, 44.3661, "Asia/Baghdad"),
        city("casablanca", "الدار البيضاء", 33.5731, -7.5898, "Africa/Casablanca"),
        city("tunis", "تونس", 36.8065, 10.1815, "Africa/Tunis"),
        city("algiers", "الجزائر", 36.7538, 3.0588, "Africa/Algiers"),
        city("istanbul", "إسطنبول", 41.0082, 28.9784, "Europe/Istanbul"),
        city("london", "لندن", 51.5074, -0.1278, "Europe/London"),
    )

    fun byId(id: String): PrayerLocation? = all.firstOrNull { it.id == id }

    /**
     * المدينة الافتراضية: أول مدينة بنفس منطقة الجهاز الزمنية، وإلا مكة.
     * كده جهاز في السعودية بيفتح على مدينة سعودية، وجهاز في القاهرة على القاهرة.
     */
    fun default(deviceZone: ZoneId): PrayerLocation =
        all.firstOrNull { it.zone == deviceZone }
            ?: all.first { it.id == DEFAULT_ID }

    /** مكة هي الافتراضي الأخير لو منطقة الجهاز مش من مدن القائمة. */
    const val DEFAULT_ID = "makkah"

    private fun city(id: String, name: String, latitude: Double, longitude: Double, zone: String) =
        PrayerLocation(id = id, name = name, latitude = latitude, longitude = longitude, zone = ZoneId.of(zone))
}
