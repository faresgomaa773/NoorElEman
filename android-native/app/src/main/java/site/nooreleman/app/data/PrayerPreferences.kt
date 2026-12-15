package site.nooreleman.app.data

import android.content.Context
import android.content.SharedPreferences
import site.nooreleman.app.prayer.PrayerCities
import site.nooreleman.app.prayer.PrayerLocation
import java.time.ZoneId

/**
 * المدينة المختارة للمواقيت، محفوظة على الجهاز.
 *
 * مفيش مدينة محفوظة = المدينة الافتراضية حسب منطقة الجهاز الزمنية.
 * طريقة الحساب مش هنا: خطوة ١٢ بتستخدم أم القرى ثابتة.
 */
class PrayerPreferences(private val prefs: SharedPreferences) {

    /** المدينة المختارة، أو null لو المستخدم ما اختارش (يعني الافتراضي). */
    val selectedCityId: String?
        get() = prefs.getString(KEY_CITY, null)

    /** المدينة اللي الشاشة بتستخدمها دلوقتي. */
    fun location(deviceZone: ZoneId): PrayerLocation =
        selectedCityId?.let { PrayerCities.byId(it) } ?: PrayerCities.default(deviceZone)

    fun select(location: PrayerLocation) {
        prefs.edit().putString(KEY_CITY, location.id).apply()
    }

    companion object {
        private const val KEY_CITY = "prayer_city"

        fun open(context: Context): PrayerPreferences =
            PrayerPreferences(context.getSharedPreferences("prayer", Context.MODE_PRIVATE))
    }
}
