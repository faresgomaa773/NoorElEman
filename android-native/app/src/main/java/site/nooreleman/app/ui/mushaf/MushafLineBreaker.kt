package site.nooreleman.app.ui.mushaf

import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp

/** كلمة في الصفحة، مربوطة برقم الآية اللي جاية منها. */
data class MushafWord(val text: String, val ayah: Int)

/** سطر في الصفحة: كلمات + آخر آية بتنتهي فيه (لو فيه آية بتنتهي في السطر ده). */
data class MushafLine(val words: List<MushafWord>) {
    /** الآية اللي رقمها بيتكتب آخر السطر، لو آية انتهت هنا. */
    val closingAyah: Int? get() = words.lastOrNull()?.let { last -> words.lastOrNull { it.ayah == last.ayah }?.ayah }
}

/**
 * تقسيم نص الصفحة على ١٥ سطر.
 *
 * بنقيس كل كلمة بالخط الحقيقي اللي هيتعرض، ونملا السطر لآخره، وبعدين نعدّ
 * السطور. لو طلعت أكتر من ١٥، بنصغّر الحرف درجة ونعيد — لحد ما تدخل في ١٥
 * أو نوصل لأصغر حجم مسموح.
 *
 * ده **مش** فواصل سطور المصحف المطبوع: دي فواصل محسوبة عندنا على نفس عرض
 * الصفحة. الشكل واحد، والانضباط في المسافات مضمون، لكن الحدود مش نسخة من
 * الورق. (المصدر المطبوع محتاج بيانات تخطيط، وده قرار رخصة لسه معلّق.)
 */
object MushafLineBreaker {

    /** أقصى عدد سطور في الصفحة — زي المصحف المدني. */
    const val LINES_PER_PAGE = 15

    data class Result(val lines: List<MushafLine>, val fontSizeSp: Float, val fits: Boolean)

    /**
     * @param width عرض مساحة النص بعد الهوامش والإطار.
     * @return السطور، وحجم الحرف اللي استقر عليه، وهل دخلت في ١٥ سطر فعلًا.
     */
    fun breakIntoLines(
        measurer: TextMeasurer,
        words: List<MushafWord>,
        width: Dp,
        baseStyle: TextStyle,
        startSizeSp: Float,
        minSizeSp: Float,
        maxLines: Int = LINES_PER_PAGE,
    ): Result {
        if (words.isEmpty()) return Result(emptyList(), startSizeSp, fits = true)

        var size = startSizeSp
        while (true) {
            val style = baseStyle.copy(fontSize = size.sp)
            val lines = pack(measurer, words, width, style)
            if (lines.size <= maxLines) return Result(lines, size, fits = true)
            if (size <= minSizeSp) return Result(lines, size, fits = false)
            size -= 1f
        }
    }

    private fun pack(
        measurer: TextMeasurer,
        words: List<MushafWord>,
        width: Dp,
        style: TextStyle,
    ): List<MushafLine> {
        val lines = mutableListOf<MushafLine>()
        var current = mutableListOf<MushafWord>()
        var currentWidth = 0f
        val limit = width.value

        for (word in words) {
            val wordWidth = measurer.measure(word.text, style, maxLines = 1).size.width / density
            val extra = if (current.isEmpty()) wordWidth else spaceWidth + wordWidth
            if (current.isNotEmpty() && currentWidth + extra > limit) {
                lines += MushafLine(current)
                current = mutableListOf(word)
                currentWidth = wordWidth
            } else {
                current += word
                currentWidth += extra
            }
        }
        if (current.isNotEmpty()) lines += MushafLine(current)
        return lines
    }

    /**
     * الكثافة بتتظبط من الشاشة وقت القياس؛ القيمة الافتراضية للاختبارات
     * والقياس المسبق. (القياس الفعلي بيتم في الكومبوزابل.)
     */
    var density: Float = 1f

    /** عرض مسافة واحدة تقريبًا بحجم الخط الحالي. */
    private const val spaceWidth = 4f
}
