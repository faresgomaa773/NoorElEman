package site.nooreleman.app.data

import android.content.Context
import android.content.SharedPreferences

/**
 * المحفوظات: آيات بيعلّم عليها القارئ عشان يرجع لها.
 *
 * بتتحفظ على الجهاز كمجموعة مفاتيح «سورة:آية»، والترتيب بيتحسب وقت
 * العرض (سورة ثم آية) عشان القائمة تبقى مفهومة مش بترتيب الضغط.
 */
class Bookmarks(private val prefs: SharedPreferences) {

    fun keys(): Set<String> = prefs.getStringSet(KEY, emptySet())?.toSet() ?: emptySet()

    fun isBookmarked(surah: Int, ayah: Int): Boolean = key(surah, ayah) in keys()

    /** بترجّع الحالة بعد التغيير: true لو بقت محفوظة. */
    fun toggle(surah: Int, ayah: Int): Boolean {
        val current = keys().toMutableSet()
        val key = key(surah, ayah)
        val added = if (current.contains(key)) {
            current.remove(key)
            false
        } else {
            current.add(key)
            true
        }
        prefs.edit().putStringSet(KEY, current).apply()
        return added
    }

    fun remove(surah: Int, ayah: Int) {
        val current = keys().toMutableSet()
        if (current.remove(key(surah, ayah))) {
            prefs.edit().putStringSet(KEY, current).apply()
        }
    }

    fun clear() {
        prefs.edit().remove(KEY).apply()
    }

    /** المحفوظات مرتبة: السورة الأول، وبعدين رقم الآية. */
    fun ordered(): List<Pair<Int, Int>> = keys()
        .mapNotNull { entry ->
            val parts = entry.split(":")
            val surah = parts.getOrNull(0)?.toIntOrNull()
            val ayah = parts.getOrNull(1)?.toIntOrNull()
            if (surah != null && ayah != null) surah to ayah else null
        }
        .sortedWith(compareBy({ it.first }, { it.second }))

    companion object {
        const val KEY = "bookmarks"

        fun key(surah: Int, ayah: Int): String = "$surah:$ayah"

        fun open(context: Context): Bookmarks {
            val prefs = context.getSharedPreferences("bookmarks", Context.MODE_PRIVATE)
            PrefsSchema.migrate(prefs)
            return Bookmarks(prefs)
        }
    }
}
