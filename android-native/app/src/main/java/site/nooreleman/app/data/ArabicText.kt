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

    /**
     * تطبيع فضفاض: زيادة على [normalize] بيشيل الهمزة وحروف المد (ا و ي).
     *
     * السبب: الرسم العثماني بيكتب «الصلوة» و«الحيوة» و«إبرهيم»، فاللي بيكتب
     * «الصلاة» أو «الحياة» أو «إبراهيم» ما كانش يلاقي حاجة. بعد شيل الحروف
     * دي الاتنين بيتقابلوا.
     *
     * مش أساس: شيل الحروف بيعمل ضجيج في الكلمات القصيرة («موسى» تبقى «مس»
     * وترجع ٥٣٤ نتيجة)، فبيتستخدم كخطة تانية بس، ولما المفتاح يبقى ٣ حروف
     * على الأقل ([LOOSE_MIN_LENGTH]).
     */
    fun normalizeLoose(input: String): String =
        normalize(input).filterNot { it in LOOSE_REMOVED }.replace(Regex("\\s+"), " ").trim()

    /** أقل طول لمفتاح البحث الفضفاض بعد شيل الحروف. */
    const val LOOSE_MIN_LENGTH = 3

    private val LOOSE_REMOVED: Set<Char> = setOf('\u0621', '\u0627', '\u0648', '\u064A')

    /** هل ينفع نستخدم البحث الفضفاض لكلمة المستخدم؟ */
    fun canSearchLoose(input: String): Boolean = normalizeLoose(input).length >= LOOSE_MIN_LENGTH
}
