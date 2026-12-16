package site.nooreleman.app.data

import android.content.Context
import android.content.SharedPreferences

/**
 * تقدّم الأذكار: كام مرة اتقال كل ذكر، محفوظ في SharedPreferences.
 *
 * الحفظ بـ`commit()` مش `apply()` عشان العدد يبقى على القرص قبل ما الشاشة
 * تتقفل — نفس اختيار [TasbihCounter]، والسبب إن المستخدم ممكن يقفل التطبيق
 * في نفس اللحظة اللي بيخلص فيها ذكر.
 */
class AdhkarProgress(private val prefs: SharedPreferences) {

    fun countOf(id: String): Int = prefs.getInt(key(id), 0).coerceAtLeast(0)

    /** بيزوّد واحد وبيرجّع العدد الجديد، وبيكمّله عند سقف الذكر. */
    fun increment(id: String, repeatCount: Int): Int {
        val next = (countOf(id) + 1).coerceAtMost(repeatCount.coerceAtLeast(1))
        prefs.edit().putInt(key(id), next).commit()
        return next
    }

    fun reset(id: String) {
        prefs.edit().putInt(key(id), 0).commit()
    }

    fun resetCategory(items: List<AdhkarItem>) {
        val editor = prefs.edit()
        items.forEach { editor.putInt(key(it.id), 0) }
        editor.commit()
    }

    /** خلص الذكر لما العدد يوصل لعدد التكرار المطلوب. */
    fun isComplete(item: AdhkarItem): Boolean = countOf(item.id) >= item.repeatCount.coerceAtLeast(1)

    private fun key(id: String) = "adhkar_$id"

    companion object {
        const val PREFS_NAME = "adhkar_progress"

        fun open(context: Context): AdhkarProgress =
            AdhkarProgress(context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE))
    }
}
