package site.nooreleman.app.data

import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * ترحيل بيانات المستخدم بين إصدارات التطبيق.
 *
 * كل ملف تفضيلات بيحمل رقم إصدار في schema_version. لو الرقم أقدم من الحالي،
 * بنرقّي البيانات خطوة خطوة بدل ما نمسحها. ممنوع أي ترحيل يمسح بيانات المستخدم.
 *
 * النسخة ٢: المحفوظات بقت سجلات {type, refId, savedAt, deletedAt} في مفتاح
 * [Bookmarks.ENTRIES_KEY] بدل مجموعة "سورة:آية" في [Bookmarks.KEY].
 * الترقية بتنسخ القديم للجديد وبسيب القديم مكانه: بيانات قبل الترقية موجودة
 * بعدها، والمفتاح القديم بيبقى دليل على كده.
 */
object PrefsSchema {

    const val CURRENT_VERSION = 2
    const val KEY_VERSION = "schema_version"

    fun migrate(
        prefs: SharedPreferences,
        now: () -> Long = { System.currentTimeMillis() },
    ): Int {
        // مستخدم عنده بيانات من إصدار قبل ما نضيف الرقم: بياناته بالشكل
        // الحالي، فبنسجّل نسخة 1 بدل ما نعامله كملف فاضي.
        // ملف قديم من غير رقم إصدار = نسخة 0، عشان خطوات الترقية تشتغل عليه
        // وتصلّح قيمه (مفاتيح محفوظات قديمة، خطوات خط بره المدى). الترقية
        // مش بتمسح حاجة، فتشغيلها على بيانات قديمة آمن.
        var version = prefs.getInt(KEY_VERSION, 0)
        if (version >= CURRENT_VERSION) {
            if (!prefs.contains(KEY_VERSION)) prefs.edit().putInt(KEY_VERSION, version).commit()
            return version
        }

        val editor = prefs.edit()
        if (version < 1) {
            migrateToV1(prefs, editor)
            version = 1
        }
        if (version < 2) {
            migrateToV2(prefs, editor, now)
            version = 2
        }
        editor.putInt(KEY_VERSION, version)
        editor.commit()
        return version
    }

    private fun migrateToV1(prefs: SharedPreferences, editor: SharedPreferences.Editor) {
        prefs.getStringSet(Bookmarks.KEY, null)?.let { stored ->
            val normalised = stored.mapNotNull { normaliseBookmarkKey(it) }.toSet()
            if (normalised != stored) editor.putStringSet(Bookmarks.KEY, normalised)
        }
        val fontStep = prefs.getInt("font_step", ReadingPreferences.DEFAULT_FONT_STEP)
        if (fontStep !in ReadingPreferences.FONT_STEPS.indices) {
            editor.putInt("font_step", fontStep.coerceIn(0, ReadingPreferences.FONT_STEPS.lastIndex))
        }
        val lineStep = prefs.getInt("line_step", 0)
        if (lineStep !in ReadingPreferences.LINE_STEPS.indices) {
            editor.putInt("line_step", lineStep.coerceIn(0, ReadingPreferences.LINE_STEPS.lastIndex))
        }
    }

    private fun migrateToV2(
        prefs: SharedPreferences,
        editor: SharedPreferences.Editor,
        now: () -> Long,
    ) {
        // لو السجلات الجديدة موجودة بالفعل، مفيش حاجة نعملها.
        if (prefs.contains(Bookmarks.ENTRIES_KEY)) return
        val legacy = prefs.getStringSet(Bookmarks.KEY, null) ?: return

        val stamp = now()
        val entries = JSONArray()
        legacy
            .mapNotNull { normaliseBookmarkKey(it) }
            .sortedWith(compareBy({ it.substringBefore(":").toInt() }, { it.substringAfter(":").toInt() }))
            .forEach { refId ->
                entries.put(
                    JSONObject()
                        .put("type", BookmarkType.AYAH.wire)
                        .put("refId", refId)
                        .put("savedAt", stamp)
                )
            }

        editor.putString(Bookmarks.ENTRIES_KEY, entries.toString())
        // مفتاح bookmarks القديم بيفضل زي ما هو، ومش بيتقرا بعد الترقية.
    }

    /** "2-255" أو "2:255" بيبقوا "2:255"، وأي شكل تاني بيترمى. */
    fun normaliseBookmarkKey(raw: String): String? {
        val parts = raw.trim().split(':', '-', '_')
        if (parts.size != 2) return null
        val surah = parts[0].trim().toIntOrNull() ?: return null
        val ayah = parts[1].trim().toIntOrNull() ?: return null
        if (surah !in 1..114 || ayah < 1) return null
        return "$surah:$ayah"
    }
}
