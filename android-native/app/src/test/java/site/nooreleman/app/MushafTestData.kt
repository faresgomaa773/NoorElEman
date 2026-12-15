package site.nooreleman.app

import android.content.Context
import site.nooreleman.app.data.QuranDatabase
import site.nooreleman.app.ui.mushaf.PageWord
import site.nooreleman.app.ui.mushaf.pageWords

/**
 * بيانات صفحة كما بتقراها الشاشة: النصّ من عمود `page_lines.word` مباشرة.
 *
 * مفيش إعادة تقسيم لـ`ayahs.text` هنا عن قصد — التقسيم ده كان بيزحّ الكلمات
 * (البسملة جوّه أول آية) وبيعرض كلمة غلط. اللي بيتقاس واللي بيترسم هو نفس
 * العمود.
 */
data class TestPage(
    val page: Int,
    val surahName: String,
    val words: List<PageWord>,
    /** كلمات كل سطر بالترتيب، جاهزة للقياس. */
    val lines: Map<Int, List<String>>,
)

object MushafTestData {

    fun load(context: Context, pages: List<Int>): List<TestPage> =
        QuranDatabase.open(context).use { db ->
            pages.map { page ->
                val places = db.pageWords(page)
                val surah = places.firstOrNull()?.surah ?: 1
                TestPage(
                    page = page,
                    surahName = db.surah(surah)?.name.orEmpty(),
                    words = places,
                    lines = places.groupBy { it.line }
                        .mapValues { (_, list) -> list.map { it.text } },
                )
            }
        }

    /** المصحف كله، ١..٦٠٤. */
    fun allPages(context: Context): List<TestPage> = load(context, (1..604).toList())

    /**
     * عيّنة للترسيم: أول صفحة، وآخر صفحة، والصفحة اللي فيها أوسع سطر
     * (٥٠٧)، والصفحة ١٠٠ اللي فيها العيب الأصلي. التغطية الكاملة لكل الـ٦٠٤
     * صفحة في `MushafLineWidthTest` — الترسيم تقيل على بيئة الاختبار.
     */
    val samplePages: List<Int> = listOf(1, 100, 507, 604)
}
