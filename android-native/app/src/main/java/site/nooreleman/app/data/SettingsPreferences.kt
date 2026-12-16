package site.nooreleman.app.data

import android.content.Context
import android.content.SharedPreferences
import site.nooreleman.app.prayer.CalculationMethodId

/**
 * إعدادات المستخدم اللي بتأثر على الحساب والعرض، محفوظة على الجهاز.
 *
 * كل حاجة ليها افتراضي واضح: طريقة أم القرى، وإزاحة صفر. أي قيمة محفوظة
 * بره المدى (نسخة قديمة أو ملف تالف) بترجع للافتراضي بدل ما تتطبق.
 */
class SettingsPreferences(private val prefs: SharedPreferences) {

    /** طريقة الحساب اللي المستخدم اختارها، والافتراضي أم القرى. */
    var calculationMethod: CalculationMethodId
        get() = CalculationMethodId.fromId(prefs.getString(KEY_METHOD, null))
        set(value) {
            prefs.edit().putString(KEY_METHOD, value.id).apply()
        }

    /**
     * إزاحة الأذان بالدقائق: سالب يعني أذان قبل الوقت المحسوب، وموجب بعده.
     * صفر = الوقت المحسوب زي ما هو.
     */
    var adhanOffsetMinutes: Int
        get() = prefs.getInt(KEY_OFFSET, 0).coerceIn(MIN_OFFSET, MAX_OFFSET)
        set(value) {
            prefs.edit().putInt(KEY_OFFSET, value.coerceIn(MIN_OFFSET, MAX_OFFSET)).apply()
        }

    companion object {
        /** من دقيقتين قبل الوقت لحد ربع ساعة بعده — أكتر من كده بيبقى غلط مش إعداد. */
        const val MIN_OFFSET = -5
        const val MAX_OFFSET = 15

        private const val KEY_METHOD = "calculation_method"
        private const val KEY_OFFSET = "adhan_offset_minutes"

        fun open(context: Context): SettingsPreferences =
            SettingsPreferences(context.getSharedPreferences("settings", Context.MODE_PRIVATE))
    }
}
