package site.nooreleman.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import site.nooreleman.app.data.AdhkarData
import site.nooreleman.app.data.DuasHadithData
import site.nooreleman.app.data.SearchKind
import site.nooreleman.app.data.SearchResult
import site.nooreleman.app.data.Surah
import site.nooreleman.app.data.UnifiedSearch

/**
 * قواعد البحث الموحّد: نفس قواعد الموقع (`src/lib/unified-search.ts`).
 *
 * المهم هنا إن الترتيب مفهوم ومتوقّع (عنوان مطابق ← عنوان فيه العبارة ←
 * نص)، وإن كل كلمة في الاستعلام لازم تتحقق، وإن التشكيل والهمزات مش
 * بيفرقوا.
 */
class UnifiedSearchTest {

    private fun result(id: String, title: String, text: String = "", keywords: String = "") =
        SearchResult(id = id, kind = SearchKind.Dua, title = title, text = text, route = "duas", keywords = keywords)

    private val items = listOf(
        result("exact", "دعاء الرزق"),
        result("title", "دعاء طلب الرزق والتوفيق"),
        result("text", "دعاء آخر", text = "اللهم ارزقني الرزق الحلال"),
        result("none", "دعاء السفر", text = "سبحان الذي سخر لنا هذا"),
    )

    @Test
    fun exactTitleBeatsTitleContainingBeatsBodyMatch() {
        val hits = UnifiedSearch.section(items, "دعاء الرزق")
        assertEquals(listOf("exact", "title", "text"), hits.map { it.id })
    }

    @Test
    fun everyWordMustMatch() {
        // «رزق» موجودة في تلاتة، بس «حلال» مش موجودة غير في واحدة.
        val hits = UnifiedSearch.section(items, "رزق حلال")
        assertEquals(listOf("text"), hits.map { it.id })
    }

    @Test
    fun tashkeelAndHamzaDoNotChangeTheMatch() {
        val withTashkeel = listOf(result("a", "دُعَاءُ الرِّزْق"))
        assertEquals(listOf("a"), UnifiedSearch.section(withTashkeel, "دعاء الرزق").map { it.id })
        // «أ» و«ا» نفس الحرف بعد التطبيع.
        val alef = listOf(result("b", "أذكار الصباح"))
        assertEquals(listOf("b"), UnifiedSearch.section(alef, "اذكار الصباح").map { it.id })
    }

    @Test
    fun keywordsMatchButAreNotShown() {
        val withKeywords = listOf(result("k", "حديث النية", keywords = "عمر بن الخطاب متفق عليه"))
        assertEquals(listOf("k"), UnifiedSearch.section(withKeywords, "عمر بن الخطاب").map { it.id })
        assertTrue(withKeywords.first().keywords.isNotEmpty())
    }

    @Test
    fun blankQueryAndNoMatchReturnNothing() {
        assertTrue(UnifiedSearch.section(items, "").isEmpty())
        assertTrue(UnifiedSearch.section(items, "   ").isEmpty())
        assertTrue(UnifiedSearch.section(items, "ززززز").isEmpty())
    }

    @Test
    fun atMostSixResultsPerSection() {
        val many = (1..20).map { result("i$it", "دعاء الرزق $it") }
        assertEquals(6, UnifiedSearch.section(many, "دعاء الرزق").size)
    }

    @Test
    fun knownAyahNamesResolveToTheirAyah() {
        assertEquals(2 to 255, UnifiedSearch.aliasAyah("آية الكرسي"))
        assertEquals(2 to 255, UnifiedSearch.aliasAyah("ايه الكرسي"))
        assertEquals(2 to 282, UnifiedSearch.aliasAyah("آية الدين"))
        assertEquals(null, UnifiedSearch.aliasAyah("دعاء الرزق"))
    }

    @Test
    fun staticSectionsCarryEverySourceItemAndAWorkingRoute() {
        val surahs = listOf(
            Surah(number = 1, name = "الفاتحة", englishName = "Al-Fatihah", ayahCount = 7, revelationType = "مكية", slug = "al-fatihah"),
            Surah(number = 2, name = "البقرة", englishName = "Al-Baqarah", ayahCount = 286, revelationType = "مدنية", slug = "al-baqarah"),
        )
        val all = UnifiedSearch.staticResults(surahs)
        assertEquals(2, all.count { it.kind == SearchKind.Surah })
        assertEquals(AdhkarData.all.size, all.count { it.kind == SearchKind.Adhkar })
        assertEquals(DuasHadithData.duas.size, all.count { it.kind == SearchKind.Dua })
        assertEquals(DuasHadithData.hadiths.size, all.count { it.kind == SearchKind.Hadith })
        assertTrue("كل نتيجة لازم يكون ليها مسار", all.all { it.route.isNotBlank() })
        assertTrue("المعرّفات مكررة", all.map { it.id }.distinct().size == all.size)
        // سورة الفاتحة بتوصل لصفحة القراءة.
        assertEquals("quran/1", all.first { it.kind == SearchKind.Surah && it.title == "سورة الفاتحة" }.route)
    }
}
