package site.nooreleman.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlin.math.roundToInt

/**
 * موضع القراءة وحجم الخط، على الجهاز نفسه.
 *
 * الموضع بيتحفظ لكل سورة لوحدها، عشان لما يرجع لسورة يفتح على الآية اللي
 * سابها. حجم الخط ٤ درجات بس: أكبر من كده السطر بيتكسر والأرقام تتداخل.
 */
class ReadingPreferences(private val prefs: SharedPreferences) {

    /** رقم الآية اللي وقف عندها في السورة دي، والافتراضي أول آية. */
    fun lastAyah(surah: Int): Int = prefs.getInt(keyPosition(surah), FIRST_AYAH).coerceAtLeast(FIRST_AYAH)

    /** آخر سورة اتفتحت، أو ٠ لو مفيش. */
    fun lastSurah(): Int = prefs.getInt(KEY_LAST_SURAH, 0)

    fun savePosition(surah: Int, ayah: Int) {
        prefs.edit()
            .putInt(keyPosition(surah), ayah.coerceAtLeast(FIRST_AYAH))
            .putInt(KEY_LAST_SURAH, surah)
            .apply()
    }

    /**
     * وضع الثيم: 0 يتبع النظام، 1 نهاري، 2 ليلي. الافتراضي يتبع النظام.
     */
    var themeMode: Int
        get() = prefs.getInt(KEY_THEME_MODE, THEME_SYSTEM).coerceIn(THEME_SYSTEM, THEME_DARK)
        set(value) {
            prefs.edit().putInt(KEY_THEME_MODE, value.coerceIn(THEME_SYSTEM, THEME_DARK)).apply()
        }

    /** درجة حجم الخط الحالية، من ٠ لآخر درجة. */
    var fontStep: Int
        get() = prefs.getInt(KEY_FONT_STEP, DEFAULT_FONT_STEP).coerceIn(0, FONT_STEPS.lastIndex)
        set(value) {
            prefs.edit().putInt(KEY_FONT_STEP, value.coerceIn(0, FONT_STEPS.lastIndex)).apply()
        }

    /** تباعد الأسطر مستقل عن حجم الخط: 0 مضبوط، 1 مريح، 2 واسع. */
    var lineStep: Int
        get() = prefs.getInt(KEY_LINE_STEP, DEFAULT_LINE_STEP).coerceIn(0, LINE_STEPS.lastIndex)
        set(value) {
            prefs.edit().putInt(KEY_LINE_STEP, value.coerceIn(0, LINE_STEPS.lastIndex)).apply()
        }

    fun widerLines(): Int {
        lineStep = lineStep + 1
        return lineStep
    }

    fun tighterLines(): Int {
        lineStep = lineStep - 1
        return lineStep
    }

    val lineSpacing: Float get() = LINE_STEPS[lineStep]

    fun largerFont(): Int {
        fontStep = fontStep + 1
        return fontStep
    }

    fun smallerFont(): Int {
        fontStep = fontStep - 1
        return fontStep
    }

    val fontScale: Float get() = FONT_STEPS[fontStep]

    companion object {
        /** ٤ درجات: ١٠٠٪ للحجم المعتاد، و١٦٠٪ للسقف. */
        val FONT_STEPS = listOf(1.0f, 1.15f, 1.3f, 1.6f)
        /** تباعد الأسطر: مضبوط، مريح، واسع — مستقل عن حجم الخط. */
        val LINE_STEPS = listOf(1.0f, 1.15f, 1.3f)
        private const val KEY_LINE_STEP = "line_step"
        private const val DEFAULT_LINE_STEP = 0
        const val DEFAULT_FONT_STEP = 0
        private const val FIRST_AYAH = 1
        private const val KEY_FONT_STEP = "font_step"
        private const val KEY_LAST_SURAH = "last_surah"
        const val THEME_SYSTEM = 0
        const val THEME_LIGHT = 1
        const val THEME_DARK = 2
        private const val KEY_THEME_MODE = "theme_mode"

        private fun keyPosition(surah: Int) = "position_$surah"

        /** النسبة اللي بتتعرض للمستخدم، زي ١١٥٪. */
        fun label(scale: Float): String = "${(scale * 100).roundToInt()}%"

        /** وصف تباعد الأسطر للعرض. */
        fun lineLabel(scale: Float): String = "تباعد ${(scale * 100).roundToInt()}%"

        fun open(context: Context): ReadingPreferences {
            val prefs = context.getSharedPreferences("reading", Context.MODE_PRIVATE)
            PrefsSchema.migrate(prefs)
            return ReadingPreferences(prefs)
        }
    }
}
