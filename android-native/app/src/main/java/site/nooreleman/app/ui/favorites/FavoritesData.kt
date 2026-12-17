package site.nooreleman.app.ui.favorites

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import site.nooreleman.app.data.AdhkarData
import site.nooreleman.app.data.AdhkarCategory
import site.nooreleman.app.data.BookmarkEntry
import site.nooreleman.app.data.BookmarkType
import site.nooreleman.app.data.DuasHadithData
import site.nooreleman.app.data.QuranDatabase

/**
 * صف في قائمة المفضلة: المرجع + النص اللي بيتحل من مصدره وقت العرض.
 *
 * المفضلة نفسها مش بتخزّن نص: بتخزّن (type, refId, savedAt). وكل نص هنا
 * منقول حرف بحرف من `AdhkarData` / `DuasHadithData` / قاعدة القرآن المشحونة،
 * ومفيش أي صياغة من عندنا.
 */
data class FavoriteRow(
    val entry: BookmarkEntry,
    val title: String,
    val text: String,
    val source: String?,
) {
    val id: String get() = entry.id
    val type: BookmarkType get() = entry.type
}

object FavoritesData {

    /** كل المحفوظات الظاهرة، الأحدث حفظًا الأول، والنص محلول من مصدره. */
    suspend fun rows(context: Context, entries: List<BookmarkEntry>): List<FavoriteRow> =
        withContext(Dispatchers.IO) {
            val ordered = entries.filter { it.active }.sortedByDescending { it.savedAt }
            if (ordered.isEmpty()) return@withContext emptyList()

            val needsQuran = ordered.any { it.type == BookmarkType.AYAH }
            if (!needsQuran) {
                return@withContext ordered.mapNotNull { resolve(it, null) }
            }

            // قاعدة القرآن لو فشلت (ملف تالف أو مساحة) ما تفشّلش القائمة كلها:
            // الأذكار والأدعية والأحاديث بتفضل تتعرض، والآية بس هي اللي تغيب.
            try {
                QuranDatabase.open(context).use { db ->
                    ordered.mapNotNull { resolve(it, db) }
                }
            } catch (error: Throwable) {
                ordered.mapNotNull { entry ->
                    if (entry.type == BookmarkType.AYAH) null else resolve(entry, null)
                }
            }
        }

    private fun resolve(entry: BookmarkEntry, db: QuranDatabase?): FavoriteRow? = when (entry.type) {
        BookmarkType.AYAH -> resolveAyah(entry, db)
        BookmarkType.AZKAR -> AdhkarData.all.firstOrNull { it.id == entry.refId }?.let { item ->
            FavoriteRow(
                entry = entry,
                title = when (item.category) {
                    AdhkarCategory.Morning -> "أذكار الصباح"
                    AdhkarCategory.Evening -> "أذكار المساء"
                },
                text = item.text,
                source = item.source,
            )
        }
        BookmarkType.DUA -> DuasHadithData.duas.firstOrNull { it.id == entry.refId }?.let { item ->
            FavoriteRow(
                entry = entry,
                title = item.title,
                text = item.text,
                source = item.source,
            )
        }
        BookmarkType.HADITH -> DuasHadithData.hadiths.firstOrNull { it.id == entry.refId }?.let { item ->
            FavoriteRow(
                entry = entry,
                title = item.title,
                text = item.text,
                source = "الدرجة: ${item.grade} · المصدر: ${item.source}",
            )
        }
    }

    private fun resolveAyah(entry: BookmarkEntry, db: QuranDatabase?): FavoriteRow? {
        if (db == null) return null
        val parts = entry.refId.split(":")
        val surahNumber = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val ayahNumber = parts.getOrNull(1)?.toIntOrNull() ?: return null
        val ayah = db.ayah(surahNumber, ayahNumber) ?: return null
        val surahName = db.surah(surahNumber)?.name ?: "سورة $surahNumber"
        return FavoriteRow(
            entry = entry,
            title = surahName,
            text = ayah.text,
            source = "$surahName — الآية $ayahNumber",
        )
    }
}
