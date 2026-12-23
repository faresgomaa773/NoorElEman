package site.nooreleman.app.data

/**
 * فهرس صفحات المصحف: رقم صفحة مباشر (١–٦٠٤)، وتصفّح بالجزء (٣٠) وبالسورة (١١٤).
 *
 * كل رقم هنا مشتق من `page_lines` نفسها — نفس المصدر اللي المصحف بيترسم منه —
 * مش من عمود `ayahs.page` ولا من جدول محسوب بره القاعدة. البوابة
 * `MushafIndexGateTest` بتلف على الـ٣٠ جزء والـ١١٤ سورة وتقارن بالـDB.
 */
object MushafIndex {

    const val FIRST_PAGE = 1
    const val LAST_PAGE = 604
    const val JUZ_COUNT = 30
    const val SURAH_COUNT = 114

    /** رقم صفحة مقبول؟ (١–٦٠٤) */
    fun isValidPage(page: Int): Boolean = page in FIRST_PAGE..LAST_PAGE

    /**
     * بيحوّل اللي المستخدم كتبه لرقم صفحة صالح.
     * بيقبل الأرقام العربية-الهندية (٠١٢…) واللاتينية، وبيتجاهل المسافات.
     * بيرجّع null لو المدخل مش رقم أو بره المدى — مفيش «تقريب» لصفحة تانية.
     */
    fun parsePage(input: String): Int? {
        val normalized = input.trim().map { ch ->
            when (ch) {
                in '٠'..'٩' -> ('0' + (ch - '٠'))
                in '۰'..'۹' -> ('0' + (ch - '۰'))
                else -> ch
            }
        }.joinToString("").filter { !it.isWhitespace() }
        if (normalized.isEmpty() || normalized.any { it !in '0'..'9' }) return null
        val page = normalized.toIntOrNull() ?: return null
        return if (isValidPage(page)) page else null
    }

    /** أول صفحة لكل سورة (١١٤ مفتاح). */
    fun surahPages(db: QuranDatabase): Map<Int, Int> = db.firstPageOfSurah()

    /** أول صفحة لكل جزء (٣٠ مفتاح). */
    fun juzPages(db: QuranDatabase): Map<Int, Int> = db.firstPageOfJuz()

    /** الصفحة اللي سورة معيّنة بتبدأ فيها، أو null لو الرقم بره المدى. */
    fun pageOfSurah(db: QuranDatabase, surah: Int): Int? =
        if (surah in 1..SURAH_COUNT) db.firstPageOfSurah()[surah] else null

    /** الصفحة اللي جزء معيّن بيبدأ فيها، أو null لو الرقم بره المدى. */
    fun pageOfJuz(db: QuranDatabase, juz: Int): Int? =
        if (juz in 1..JUZ_COUNT) db.firstPageOfJuz()[juz] else null
}
