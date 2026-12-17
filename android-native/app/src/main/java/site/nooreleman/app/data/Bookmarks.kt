package site.nooreleman.app.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

/**
 * المحفوظات الموحّدة: نموذج واحد للموقع والتطبيق.
 *
 * بنحفظ مرجع العنصر (النوع + المعرّف) مش نسخته، عشان نفس الآية/الذكر/الدعاء/
 * الحديث يبقى هو نفس العنصر في المنصتين، والمزامنة بعدين متحتاجش ترحيل تاني.
 *
 * [BookmarkEntry.savedAt] وقت الحفظ، و[BookmarkEntry.deletedAt] موجود عشان
 * الحذف يتزامن: العنصر المحذوف بيفضل أثر (tombstone) في التخزين ومش بيظهر في
 * أي واجهة.
 */
enum class BookmarkType(val wire: String) {
    AYAH("ayah"),
    AZKAR("azkar"),
    DUA("dua"),
    HADITH("hadith"),
    ;

    companion object {
        fun fromWire(value: String?): BookmarkType? = entries.firstOrNull { it.wire == value }
    }
}

data class BookmarkEntry(
    val type: BookmarkType,
    val refId: String,
    val savedAt: Long,
    val deletedAt: Long? = null,
) {
    /** الهوية الواحدة المستخدمة في التخزين والواجهات: "ayah:2:255". */
    val id: String get() = "${type.wire}:$refId"

    val active: Boolean get() = deletedAt == null
}

class Bookmarks(
    private val prefs: SharedPreferences,
    private val now: () -> Long = { System.currentTimeMillis() },
) {

    /** كل السجلات، وفيها آثار الحذف، الأحدث حفظًا الأول. */
    fun entries(): List<BookmarkEntry> = read().sortedByDescending { it.savedAt }

    /** الظاهر للمستخدم: اللي لسه محفوظ. */
    fun active(): List<BookmarkEntry> = entries().filter { it.active }

    /** معرّفات العناصر المحفوظة، زي "ayah:2:255". */
    fun keys(): Set<String> = active().map { it.id }.toSet()

    fun isBookmarked(type: BookmarkType, refId: String): Boolean =
        read().any { it.type == type && it.refId == refId && it.active }

    fun isBookmarked(surah: Int, ayah: Int): Boolean = isBookmarked(BookmarkType.AYAH, ayahKey(surah, ayah))

    /** بترجّع الحالة بعد التغيير: true لو بقت محفوظة. */
    fun toggle(type: BookmarkType, refId: String): Boolean {
        val current = read()
        val stamp = now()
        val existing = current.firstOrNull { it.type == type && it.refId == refId }

        val next = when {
            existing == null -> current + BookmarkEntry(type, refId, stamp)
            !existing.active -> current.map {
                if (it.type == type && it.refId == refId) {
                    BookmarkEntry(type, refId, stamp)
                } else {
                    it
                }
            }
            else -> current.map {
                if (it.type == type && it.refId == refId) it.copy(deletedAt = stamp) else it
            }
        }

        write(next)
        return existing == null || !existing.active
    }

    fun toggle(surah: Int, ayah: Int): Boolean = toggle(BookmarkType.AYAH, ayahKey(surah, ayah))

    fun remove(type: BookmarkType, refId: String) {
        val stamp = now()
        val next = read().map {
            if (it.type == type && it.refId == refId && it.active) it.copy(deletedAt = stamp) else it
        }
        write(next)
    }

    fun remove(surah: Int, ayah: Int) = remove(BookmarkType.AYAH, ayahKey(surah, ayah))

    /** بيمسح الظاهر كله بآثار حذف، مش بيمسح السجلات. */
    fun clear() {
        val stamp = now()
        write(read().map { if (it.active) it.copy(deletedAt = stamp) else it })
    }

    /** الآيات المحفوظة مرتبة: السورة الأول، وبعدين رقم الآية. */
    fun ordered(): List<Pair<Int, Int>> = active()
        .filter { it.type == BookmarkType.AYAH }
        .mapNotNull { entry ->
            val parts = entry.refId.split(":")
            val surah = parts.getOrNull(0)?.toIntOrNull()
            val ayah = parts.getOrNull(1)?.toIntOrNull()
            if (surah != null && ayah != null) surah to ayah else null
        }
        .sortedWith(compareBy({ it.first }, { it.second }))

    private fun read(): List<BookmarkEntry> {
        val raw = prefs.getString(ENTRIES_KEY, null) ?: return emptyList()
        val parsed = try {
            JSONArray(raw)
        } catch (error: Throwable) {
            // ملف تالف: منخسّرش اللي فيه، بنقراه كأنه فاضي وبنستنى كتابة جديدة.
            return emptyList()
        }

        val entries = mutableListOf<BookmarkEntry>()
        val seen = mutableSetOf<String>()
        for (index in 0 until parsed.length()) {
            val item = parsed.optJSONObject(index) ?: continue
            val type = BookmarkType.fromWire(item.optString("type", "")) ?: continue
            val refId = item.optString("refId", "").trim()
            if (refId.isEmpty()) continue
            val entry = BookmarkEntry(
                type = type,
                refId = refId,
                savedAt = item.optLong("savedAt", 0L),
                deletedAt = if (item.has("deletedAt") && !item.isNull("deletedAt")) {
                    item.optLong("deletedAt", 0L)
                } else {
                    null
                },
            )
            if (!seen.add(entry.id)) continue
            entries.add(entry)
        }
        return entries
    }

    private fun write(entries: List<BookmarkEntry>) {
        val array = JSONArray()
        for (entry in entries) {
            val item = JSONObject()
                .put("type", entry.type.wire)
                .put("refId", entry.refId)
                .put("savedAt", entry.savedAt)
            entry.deletedAt?.let { item.put("deletedAt", it) }
            array.put(item)
        }
        prefs.edit().putString(ENTRIES_KEY, array.toString()).apply()
    }

    companion object {
        /** مفتاح النسخة القديمة (StringSet من "سورة:آية"). بيتقرا للترحيل بس. */
        const val KEY = "bookmarks"

        /** مفتاح السجلات الجديدة (JSON). */
        const val ENTRIES_KEY = "entries"

        fun ayahKey(surah: Int, ayah: Int): String = "$surah:$ayah"

        fun open(context: Context, now: () -> Long = { System.currentTimeMillis() }): Bookmarks {
            val prefs = context.getSharedPreferences("bookmarks", Context.MODE_PRIVATE)
            PrefsSchema.migrate(prefs, now)
            return Bookmarks(prefs, now)
        }
    }
}
