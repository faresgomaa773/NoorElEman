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
        private const val KEY_HAPTICS = "tasbih_haptics"

        fun open(context: Context): TasbihCounter {
            val prefs = context.getSharedPreferences("tasbih", Context.MODE_PRIVATE)
            PrefsSchema.migrate(prefs)
            return TasbihCounter(prefs)
        }
    }
}
