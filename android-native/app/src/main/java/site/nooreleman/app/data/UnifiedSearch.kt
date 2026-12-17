package site.nooreleman.app.data

import android.content.Context
import site.nooreleman.app.ui.theme.arabicDigits

/** نوع النتيجة — بيحدد عنوان القسم في شاشة البحث. */
enum class SearchKind(val label: String) {
    Ayah("الآيات"),
    Surah("السور"),
    Adhkar("الأذكار"),
    Dua("الأدعية"),
    Hadith("الأحاديث"),
}

/**
 * نتيجة بحث واحدة. [text] و[title] **مولّدين من المصدر** (الآيات من
 * `quran.db`، والأذكار/الأدعية/الأحاديث من ملفات مولّدة من مصدر الموقع) —
 * البحث مش بيكتب نص ديني، بس بيطابق ويعرض.
 */
data class SearchResult(
    val id: String,
    val kind: SearchKind,
    val title: String,
    val text: String,
    /** المسار اللي بيتفتح لما المستخدم يدوس على النتيجة. */
    val route: String,
    /** كلمات بتتطابق ومش بتتعرض: راوي، فضل، مصدر، أسماء بديلة. */
    val keywords: String = "",
    /** ملاحظة صغيرة تحت النتيجة، زي «المطابقة في البسملة». */
    val note: String? = null,
)

/**
 * البحث الموحّد: نفس قواعد الموقع (`src/lib/unified-search.ts`) —
 * تطبيع بـ[ArabicText.normalize]، وكل كلمة في الاستعلام لازم تكون موجودة،
 * والترتيب: عنوان مطابق تمامًا (٣) ← العنوان فيه العبارة (٢) ← باقي النص (١).
 */
object UnifiedSearch {

    /** أسماء شائعة لآيات معيّنة. أسماء بس — مفيش نص قرآني مكتوب هنا. */
    val ayahAliases: List<Triple<String, Int, Int>> = listOf(
        Triple("آية الكرسي", 2, 255),
        Triple("أعظم آية", 2, 255),
        Triple("آية الدين", 2, 282),
    )

    /**
     * أسماء يومية للأذكار: العنوان في التطبيق «أذكار الصباح»/«أذكار المساء»،
     * والناس بتكتب «الصبح» و«المسا».
     */
    private const val MORNING_KEYWORDS = "الصبح صباح الفجر أذكار الصباح"
    private const val EVENING_KEYWORDS = "المسا مساء المغرب أذكار المساء"

    private fun normalize(text: String): String = ArabicText.normalize(text).lowercase()

    /** أعلى نتيجة أولًا، وبعدين أول [limit] بس. */
    fun section(items: List<SearchResult>, query: String, limit: Int = 6): List<SearchResult> {
        val phrase = normalize(query)
        if (phrase.isBlank()) return emptyList()
        val words = phrase.split(' ').filter { it.isNotBlank() }
        if (words.isEmpty()) return emptyList()
        return items.mapNotNull { item ->
            val title = normalize(item.title)
            val full = "$title ${normalize(item.text)} ${normalize(item.keywords)}"
            if (!words.all { full.contains(it) }) return@mapNotNull null
            val score = when {
                title == phrase -> 3
                title.contains(phrase) -> 2
                else -> 1
            }
            item to score
        }.sortedByDescending { it.second }
            .take(limit)
            .map { it.first }
    }

    private const val BASMALA = "بسم الله الرحمن الرحيم"

    /**
     * أول ٤ كلمات من نص الذكر، من غير أي صياغة من عندنا.
     *
     * لو الذكر بيبدأ بالبسملة بنعدّيها: أغلب الأذكار بتبدأ بيها، فالعنوان
     * بيها بيخلي ست نتايج كلهم بنفس العنوان — اللي هو بالظبط اللي مش عايزينه.
     * بنعدّي كلمات، مش بنكتب كلمات.
     */
    private fun dhikrTitle(text: String): String {
        val words = text.trim().split(' ').filter { it.isNotBlank() }
        if (words.isEmpty()) return ""
        val startsWithBasmala = words.size > 4 &&
            ArabicText.normalize(words.take(4).joinToString(" ")) == ArabicText.normalize(BASMALA)
        val body = if (startsWithBasmala) words.drop(4) else words
        if (body.isEmpty()) return words.take(4).joinToString(" ")
        // من غير «…»: العنوان بيقف عند آخر كلمة كاملة، والباقي تحت في الكارت.
        return body.take(4).joinToString(" ")
    }

    /** الآية اللي اسمها كده، لو الاستعلام اسم معروف. */
    fun aliasAyah(query: String): Pair<Int, Int>? {
        val phrase = normalize(query)
        if (phrase.isBlank()) return null
        val hit = ayahAliases.firstOrNull { normalize(it.first) == phrase } ?: return null
        return hit.second to hit.third
    }

    /**
     * كل عناصر الأقسام اللي بتتحمّل مرة واحدة (السور والأذكار والأدعية
     * والأحاديث). الآيات مش هنا: بتتسأل من القاعدة بـFTS وقت الكتابة.
     */
    fun staticResults(surahs: List<Surah>): List<SearchResult> {
        val surahResults = surahs.map { surah ->
            SearchResult(
                id = "surah-${surah.number}",
                kind = SearchKind.Surah,
                title = "سورة ${surah.name}",
                text = "${surah.ayahCount} آية",
                route = "quran/${surah.number}",
                keywords = "${surah.englishName} ${surah.slug} ${surah.revelationType}",
            )
        }
        val adhkarResults = AdhkarData.all.map { item ->
            val morning = item.category == AdhkarCategory.Morning
            SearchResult(
                id = "adhkar-${item.id}",
                kind = SearchKind.Adhkar,
                // عنوان الذكر = أول كلماته من المصدر. اسم التصنيف («أذكار
                // الصباح») بيفضل في الكلمات المفتاحية للبحث، بس مش عنوان
                // كل نتيجة — وإلا ست نتايج بيبانوا كأنهم مكررين.
                title = dhikrTitle(item.text),
                text = item.text,
                route = if (morning) "adhkar/morning" else "adhkar/evening",
                keywords = listOfNotNull(
                    if (morning) "أذكار الصباح" else "أذكار المساء",
                    item.virtue,
                    item.source,
                    if (morning) MORNING_KEYWORDS else EVENING_KEYWORDS,
                ).joinToString(" "),
            )
        }
        val duaResults = DuasHadithData.duas.map { dua ->
            SearchResult(
                id = "dua-${dua.id}",
                kind = SearchKind.Dua,
                title = dua.title,
                text = dua.text,
                route = "duas",
                keywords = listOfNotNull(dua.category, dua.source).joinToString(" "),
            )
        }
        val hadithResults = DuasHadithData.hadiths.map { hadith ->
            SearchResult(
                id = "hadith-${hadith.id}",
                kind = SearchKind.Hadith,
                title = hadith.title,
                text = hadith.text,
                route = "hadith",
                keywords = listOf(hadith.narrator, hadith.category, hadith.source, hadith.grade, hadith.explanation)
                    .joinToString(" "),
            )
        }
        return surahResults + adhkarResults + duaResults + hadithResults
    }

    /** نتيجة الآية بشكل موحّد، عشان الآيات تتعرض زي باقي الأقسام. */
    fun ayahResult(hit: SearchHit): SearchResult = SearchResult(
        id = "ayah-${hit.surah}-${hit.numberInSurah}",
        kind = SearchKind.Ayah,
        // أرقام عربية-هندية زي باقي الشاشات — كانت لاتينية هنا وبس.
        title = "${hit.surahName} · آية ${arabicDigits(hit.numberInSurah.toString())}",
        text = hit.text,
        route = "quran/${hit.surah}?ayah=${hit.numberInSurah}",
        keywords = "الجزء ${hit.juz} الصفحة ${hit.page}",
    )

    /** حمولة الأقسام الثابتة، محمّلة مرة واحدة من القاعدة. */
    suspend fun staticResults(context: Context): List<SearchResult> =
        site.nooreleman.app.ui.quran.QuranData.surahs(context).let { staticResults(it) }
}
