package site.nooreleman.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import site.nooreleman.app.data.DuasHadithData

/**
 * حارس البيانات المولّدة: `DuasHadithData.kt` بيتولّد من
 * `DEFAULT_DUAS` و`DEFAULT_HADITHS` في مصدر الموقع. الاختبار ده بيثبّت
 * الأعداد اللي المصدر فيها دلوقتي، فلو التوليد اتشغّل على مصدر اتغيّر من
 * غير مراجعة، أو لو حد عدّل الملف المولّد بإيد، الأرقام دي هتختلف.
 *
 * المقارنة الحرفية مع المصدر نفسه بتتم في `scripts/export-duas-hadith-kotlin.mjs --check`
 * (بيتشغّل في جوب الويب)، وهنا الحراسة اللي جوه التطبيق.
 */
class DuasHadithDataTest {

    @Test
    fun theGeneratedDuasMatchTheSiteSource() {
        val duas = DuasHadithData.duas
        assertEquals("عدد الأدعية في المصدر", 36, duas.size)
        assertEquals("عدد تصنيفات الأدعية", 8, DuasHadithData.duaCategories.size)
        assertEquals("الترتيب لازم يكون تصاعدي", duas.map { it.order }, duas.map { it.order }.sorted())
        assertEquals("المعرّفات مكررة", duas.size, duas.map { it.id }.distinct().size)
        for (dua in duas) {
            assertTrue("دعاء ${dua.id} من غير عنوان", dua.title.isNotBlank())
            assertTrue("دعاء ${dua.id} نصه قصير أو فاضي", dua.text.length > 20)
            assertTrue("دعاء ${dua.id} من غير تصنيف", dua.category.isNotBlank())
            assertTrue("دعاء ${dua.id} من غير مصدر", !dua.source.isNullOrBlank())
        }
        // أول دعاء في المصدر معروف: خيري الدنيا والآخرة من سورة البقرة.
        assertEquals("dua-1", duas.first().id)
        assertEquals("دعاء خيري الدنيا والآخرة", duas.first().title)
        assertTrue(duas.first().source!!.contains("البقرة"))
    }

    @Test
    fun theGeneratedHadithsMatchTheSiteSource() {
        val hadiths = DuasHadithData.hadiths
        assertEquals("عدد الأحاديث في المصدر", 36, hadiths.size)
        assertEquals("عدد تصنيفات الأحاديث", 6, DuasHadithData.hadithCategories.size)
        assertEquals("المعرّفات مكررة", hadiths.size, hadiths.map { it.id }.distinct().size)
        assertEquals("الترقيم لازم يكون متسلسل", (1..36).toList(), hadiths.map { it.number })
        for (hadith in hadiths) {
            assertTrue("حديث ${hadith.id} من غير عنوان", hadith.title.isNotBlank())
            assertTrue("حديث ${hadith.id} من غير راوي", hadith.narrator.isNotBlank())
            assertTrue("حديث ${hadith.id} نصه قصير أو فاضي", hadith.text.length > 20)
            assertTrue("حديث ${hadith.id} من غير شرح", hadith.explanation.length > 20)
            assertTrue("حديث ${hadith.id} من غير درجة", hadith.grade.isNotBlank())
            assertTrue("حديث ${hadith.id} من غير مصدر", hadith.source.isNotBlank())
        }
        assertEquals("hadith-1", hadiths.first().id)
        assertEquals("الأعمال بالنيات", hadiths.first().title)
        assertTrue(hadiths.first().text.contains("إِنَّمَا الأَعْمَالُ بِالنِّيَّاتِ"))
    }

    @Test
    fun filteringByCategoryReturnsOnlyThatCategory() {
        for (category in DuasHadithData.duaCategories) {
            val subset = DuasHadithData.duasIn(category)
            assertTrue("تصنيف أدعية فاضي: $category", subset.isNotEmpty())
            assertTrue(subset.all { it.category == category })
        }
        for (category in DuasHadithData.hadithCategories) {
            val subset = DuasHadithData.hadithsIn(category)
            assertTrue("تصنيف أحاديث فاضي: $category", subset.isNotEmpty())
            assertTrue(subset.all { it.category == category })
        }
        val total = DuasHadithData.duaCategories.sumOf { DuasHadithData.duasIn(it).size }
        assertEquals(DuasHadithData.duas.size, total)
    }
}
