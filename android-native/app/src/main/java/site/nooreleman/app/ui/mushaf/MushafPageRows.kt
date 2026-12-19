package site.nooreleman.app.ui.mushaf

/**
 * صف في صفحة المصحف: إما سطر كلمات، أو شريط اسم سورة تبدأ في وسط الصفحة.
 *
 * التخطيط كله من `page_lines`: السطر اللي مفيهاش كلمات في البيانات هو سطر
 * عنوان سورة في المصحف المطبوع، مش سطر فاضي.
 */
sealed interface MushafRow {
    data class Words(val line: Int, val words: List<PageWord>) : MushafRow

    data class SurahHeader(val surah: Int) : MushafRow
}

/**
 * صفوف الصفحة بالترتيب من أعلى لتحت.
 *
 * - كل سطر فيه كلمات = صف كلمات.
 * - السطر الفاضي = بداية سورة؛ بيتحول لشريط اسم سورة **إلا** لو دي أول سورة
 *   في الصفحة، لأن شريط الصفحة فوق بيقول اسمها أصلًا، فمش بنكررها ولا
 *   بنحجز سطر فاضي بيخلي الصفحة مش مالية.
 *
 * @param firstSurah أول سورة في الصفحة (اللي اسمها في شريط الصفحة).
 */
fun mushafPageRows(
    words: List<PageWord>,
    firstSurah: Int,
    linesPerPage: Int = MushafLineBreaker.LINES_PER_PAGE,
): List<MushafRow> {
    val byLine = words.groupBy { it.line }
    val rows = ArrayList<MushafRow>(linesPerPage)
    for (line in 1..linesPerPage) {
        val lineWords = byLine[line].orEmpty()
        if (lineWords.isNotEmpty()) {
            rows += MushafRow.Words(line, lineWords)
            continue
        }
        val nextSurah = (line + 1..linesPerPage).firstNotNullOfOrNull { probe ->
            byLine[probe]?.firstOrNull()?.surah
        } ?: continue
        if (nextSurah == firstSurah) continue
        val alreadyShown = rows.any { it is MushafRow.SurahHeader && it.surah == nextSurah }
        if (!alreadyShown) rows += MushafRow.SurahHeader(nextSurah)
    }
    return rows
}
