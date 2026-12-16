package site.nooreleman.app.data

import android.content.Context
import android.content.SharedPreferences

/**
 * عدّاد التسبيح: العدد والاهتزاز في SharedPreferences، فالعدد بيفضل صح
 * بعد قتل العملية أو إعادة فتح التطبيق.
 */
class TasbihCounter(private val prefs: SharedPreferences) {

    var count: Int
        get() = prefs.getInt(KEY_COUNT, 0).coerceAtLeast(0)
        set(value) {
            prefs.edit().putInt(KEY_COUNT, value.coerceAtLeast(0)).apply()
        }

    /** الاهتزاز مقفول افتراضيًا، والمستخدم بيفتحه من الإعدادات. */
    var hapticsEnabled: Boolean
        get() = prefs.getBoolean(KEY_HAPTICS, false)
        set(value) {
            prefs.edit().putBoolean(KEY_HAPTICS, value).apply()
        }

    /** الذكر المختار: معرّف من أذكار المصدر (AdhkarData)، مش نص مكتوب هنا. */
    var dhikrId: String
        get() = prefs.getString(KEY_DHIKR, DEFAULT_DHIKR) ?: DEFAULT_DHIKR
        set(value) {
            prefs.edit().putString(KEY_DHIKR, value).apply()
        }

    /** الهدف: عدد التكرار، أو 0 يعني «حر» من غير سقف. */
    var target: Int
        get() = prefs.getInt(KEY_TARGET, 0)
        set(value) {
            prefs.edit().putInt(KEY_TARGET, value.coerceAtLeast(0)).apply()
        }

    fun increment(): Int {
        val next = count + 1
        prefs.edit().putInt(KEY_COUNT, next).commit()
        return next
    }

    fun reset() {
        prefs.edit().putInt(KEY_COUNT, 0).commit()
    }

    companion object {
        private const val KEY_COUNT = "tasbih_count"
        private const val KEY_DHIKR = "tasbih_dhikr"
        private const val KEY_TARGET = "tasbih_target"

        /** «سبحان الله وبحمده» (azkar-m-21) هو الافتراضي. */
        const val DEFAULT_DHIKR = "azkar-m-21"
        private const val KEY_HAPTICS = "tasbih_haptics"

        fun open(context: Context): TasbihCounter {
            val prefs = context.getSharedPreferences("tasbih", Context.MODE_PRIVATE)
            PrefsSchema.migrate(prefs)
            return TasbihCounter(prefs)
        }
    }
}
