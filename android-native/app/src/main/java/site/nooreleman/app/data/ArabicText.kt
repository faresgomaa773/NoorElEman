package site.nooreleman.app.data

/**
 * تطبيع النص العربي للبحث.
 *
 * بيشيل التشكيل والعلامات القرآنية، ويوحّد الألف (أ إ آ ٱ ← ا) والياء
 * (ى ئ ← ي) والواو (ؤ ← و) والتاء المربوطة (ة ← ه)، ويقصّر المسافات.
 * عشان البحث يلاقي «الرحمن» سواء كتبها بالتشكيل أو من غيره.
 *
 * نفس القواعد دي في scripts/build-quran-db.mjs (normalizeArabic)، والقاعدة
 * المشحونة بتتبني بيها، فأي فرق بين الاتنين بيتكشف في الـCI.
 */
object ArabicText {

    private val REMOVED: Set<Int> = listOf(
        0x0610..0x061A,
        0x064B..0x065F,
        0x0670..0x0670,
        0x06D6..0x06E4,
        0x06E7..0x06ED,
        0x0640..0x0640,
    ).flatMap { it.toList() }.toSet()

    fun normalize(input: String): String {
        val out = StringBuilder(input.length)
        for (char in input) {
            if (char.code in REMOVED) continue
            out.append(
                when (char) {
                    '\u0623', '\u0625', '\u0622', '\u0671' -> '\u0627'
                    '\u0649', '\u0626' -> '\u064A'
                    '\u0624' -> '\u0648'
                    '\u0629' -> '\u0647'
                    // الواو والياء الصغيرة (ۥ ۦ) حروف مش علامات، وفي الرسم
                    // العثماني بتحل محل الحرف: «إِبْرَٰهِۦمَ» يعني إبراهيم.
                    '\u06E5' -> '\u0648'
                    '\u06E6' -> '\u064A'
                    else -> char
                },
            )
        }
        return out.toString().replace(Regex("\\s+"), " ").trim()
    }
}
