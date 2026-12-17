package site.nooreleman.app.data

import android.content.Context
import site.nooreleman.app.ui.quran.QuranData

/**
 * تحميل نتايج الآيات للبحث الموحّد.
 *
 * الترتيب: نتايج القاعدة (صارم، وبعده فضفاض) + الآية اللي ليها اسم معروف
 * («آية الكرسي» مثلًا) لو الاستعلام طابق الاسم ده. الأسماء في
 * [UnifiedSearch.ayahAliases] ومفيش فيها نص قرآني — أسماء بس.
 */
object SearchLoader {

    suspend fun ayahs(context: Context, query: String): List<SearchResult> {
        val hits = QuranData.search(context, query).map { UnifiedSearch.ayahResult(it) }
        val alias = UnifiedSearch.aliasAyah(query) ?: return hits
        val route = "quran/${alias.first}?ayah=${alias.second}"
        if (hits.any { it.route == route }) return hits
        val named = QuranData.ayahHit(context, alias.first, alias.second) ?: return hits
        return listOf(UnifiedSearch.ayahResult(named)) + hits
    }
}
