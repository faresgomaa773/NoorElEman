package site.nooreleman.app.data

import android.content.Context
import site.nooreleman.app.ui.quran.QuranData

/**
 * تحميل نتايج الآيات للبحث الموحّد.
 *
 * ثلاث قواعد:
 * ١) نتايج القاعدة (صارم، وبعده فضفاض) + الآية اللي ليها اسم معروف
 *    («آية الكرسي» مثلًا) لو الاستعلام طابق الاسم — أسماء بس، من غير نص.
 * ٢) **المتن فوق البسملة**: البسملة جزء من نص أول آية في كل سورة في قاعدتنا،
 *    فكلمة زي «الرحمن» بتطابق ١١٣ آية من البسملة بس. المطابقات اللي في
 *    المتن بتتعرض الأول، واللي مطابقتها من البسملة بس بتاخد ملاحظة ظاهرة.
 * ٣) العدد الكلي بيتحسب من القاعدة، مش من الصفحة المعروضة.
 */
object SearchLoader {

    /** نتيجة البحث: الصفحة المطلوبة + العدد الكلي المطابق. */
    data class Ayahs(val results: List<SearchResult>, val total: Int)

    private val BASMALA = ArabicText.normalize("بسم الله الرحمن الرحيم")

    suspend fun ayahs(context: Context, query: String, limit: Int = PAGE): Ayahs {
        val key = ArabicText.normalize(query)
        if (key.isBlank()) return Ayahs(emptyList(), 0)
        val hits = QuranData.search(context, query, limit = limit).map { UnifiedSearch.ayahResult(it) }
        val total = QuranData.searchCount(context, query).coerceAtLeast(hits.size)
        val ranked = hits.map { result ->
            val normalized = ArabicText.normalize(result.text)
            val matnOnly = normalized.replace(BASMALA, "")
            if (matnOnly.contains(key)) {
                result
            } else {
                result.copy(note = "المطابقة في البسملة")
            }
        }.sortedBy { it.note != null } // false (المتن) قبل true (البسملة)
        val alias = UnifiedSearch.aliasAyah(query)
        if (alias == null) return Ayahs(ranked, total)
        val route = "quran/${alias.first}?ayah=${alias.second}"
        if (ranked.any { it.route == route }) return Ayahs(ranked, total)
        val named = QuranData.ayahHit(context, alias.first, alias.second) ?: return Ayahs(ranked, total)
        return Ayahs(listOf(UnifiedSearch.ayahResult(named)) + ranked, total)
    }

    /** حجم الصفحة الأولى، والزيادة كل ما المستخدم يدوس «شوف الباقي». */
    const val PAGE = 50
}
