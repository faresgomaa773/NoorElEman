package site.nooreleman.app.data

import android.content.Context
import android.content.SharedPreferences
import site.nooreleman.app.adhan.AdhanCatalog
import site.nooreleman.app.adhan.AdhanSelection

/**
 * اختيار صوت الأذان، محفوظ على الجهاز.
 *
 * مفيش اختيار = «تنبيه». الصوت المختار بيتخزّن بمعرّفه، والقائمة هي اللي
 * بتقرر هل المعرّف ده لسه موجود؛ لو اتشال (ترخيص اتسحب مثلًا) بترجع «تنبيه»
 * بدل ما الشاشة تعلّق على صوت مش موجود.
 *
 * ملف الجهاز بيتخزّن كـURI من منتقي الملفات، وبيغلب على الصوت المختار من
 * القائمة طول ما هو موجود.
 */
class AdhanPreferences(private val prefs: SharedPreferences) {

    /** معرّف الصوت المختار من القائمة، أو null لو «تنبيه». */
    val selectedSoundId: String?
        get() = prefs.getString(KEY_SOUND, null)

    /** ملف اختاره المستخدم من جهازه (URI)، أو null. */
    val customFile: String?
        get() = prefs.getString(KEY_CUSTOM, null)

    val selection: AdhanSelection
        get() = AdhanSelection(soundId = selectedSoundId, customFile = customFile)

    fun selectSound(id: String) {
        prefs.edit().putString(KEY_SOUND, id).apply()
    }

    fun selectCustomFile(uri: String) {
        prefs.edit().putString(KEY_CUSTOM, uri).apply()
    }

    /** إلغاء ملف الجهاز والرجوع لاختيار القائمة. */
    fun clearCustomFile() {
        prefs.edit().remove(KEY_CUSTOM).apply()
    }

    /** هل الصوت اللي المستخدم شايفه في القائمة هو فعلًا اللي هيتشغّل. */
    fun isStale(sounds: List<site.nooreleman.app.adhan.AdhanSound>): Boolean {
        val id = selectedSoundId ?: return false
        return sounds.none { it.id == id } && id != AdhanCatalog.NOTIFICATION_ID
    }

    companion object {
        private const val KEY_SOUND = "adhan_sound"
        private const val KEY_CUSTOM = "adhan_custom_file"

        fun open(context: Context): AdhanPreferences =
            AdhanPreferences(context.getSharedPreferences("adhan", Context.MODE_PRIVATE))
    }
}
