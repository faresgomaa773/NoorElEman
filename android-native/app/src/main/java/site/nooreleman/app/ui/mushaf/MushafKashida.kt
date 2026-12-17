package site.nooreleman.app.ui.mushaf

/**
 * ضبط السطر بالكشيدة (ـ) زي المصحف المطبوع، بدل تمديد المسافات بين الكلمات.
 *
 * الفكرة: نقص عرض السطر بيتوزّع كحروف كشيدة جوه الكلمات، في مواضع صحيحة
 * فقط: بعد حرف موصول (مش ا د ذ ر ز و ة ى ء) وقبل حرف، مش قبل حركة.
 * الكشيدة بتتحط في أطول الكلمات الأول، بالتساوي، عشان السطر ما يبقاش كلمة
 * ممدودة وكلمة لأ.
 *
 * الدالة نقيّة: القياس بيتاخد كـlambda، فبتتختبر من غير جهاز ومن غير خط.
 */
object MushafKashida {

    const val TATWEEL = '\u0640'

    /** حروف ما بتوصلش بالحرف اللي بعدها، فالكشيدة بعدها بتقطع الاتصال. */
    private val NON_CONNECTING = setOf(
        'ا', 'أ', 'إ', 'آ', 'ٱ', 'د', 'ذ', 'ر', 'ز', 'و', 'ؤ', 'ة', 'ى', 'ء',
    )

    /** حرف أساسي (مش حركة ولا علامة ضبط ولا كشيدة موجودة). */
    private fun isBaseLetter(c: Char): Boolean {
        if (c == TATWEEL || isMark(c)) return false
        return when (c.code) {
            in 0x0621..0x063F, in 0x0641..0x064A, in 0x066E..0x06D3, in 0x06FA..0x06FF -> true
            else -> false
        }
    }

    /** حركة أو علامة ضبط (بتتعلق بالحرف اللي قبلها). */
    private fun isMark(c: Char): Boolean = when (c.code) {
        in 0x0610..0x061A -> true
        in 0x064B..0x065F -> true
        in 0x06D6..0x06DC -> true
        in 0x06DF..0x06E8 -> true
        in 0x06EA..0x06ED -> true
        0x0670 -> true
        else -> false
    }

    /**
     * مواضع الكشيدة المسموحة في كلمة واحدة: فهارس الحرف اللي الكشيدة بتتحط
     * قبله. الموضع صحيح لو الحرف اللي قبله (بعد تخطي الحركات) حرف أساسي
     * موصول، والحرف نفسه حرف أساسي.
     */
    fun positions(word: String): List<Int> {
        if (word.length < 2) return emptyList()
        val out = ArrayList<Int>(word.length)
        for (i in 1 until word.length) {
            val next = word[i]
            if (isMark(next) || !isBaseLetter(next)) continue
            var j = i - 1
            while (j >= 0 && isMark(word[j])) j--
            if (j < 0) continue
            val previous = word[j]
            if (!isBaseLetter(previous)) continue
            if (previous in NON_CONNECTING) continue
            out += i
        }
        return out
    }

    /**
     * كلمة بعد إدخال [count] كشيدة في مواضعها: أول موضع، وبعده كل موضع تاني،
     * وبعدين الباقي بالتتابع — عشان التمدد يبان موزّع مش مكدّس في حتة واحدة.
     */
    fun stretch(word: String, count: Int): String {
        if (count <= 0) return word
        val spots = positions(word)
        if (spots.isEmpty()) return word
        val used = count.coerceAtMost(spots.size)
        // توزيع متساوي على المواضع المتاحة، مش مكدّس في أول الكلمة.
        val chosen = (0 until used).map { spots[it * spots.size / used] }.toSortedSet()
        val builder = StringBuilder(word.length + used)
        for (i in word.indices) {
            if (i in chosen) builder.append(TATWEEL)
            builder.append(word[i])
        }
        return builder.toString()
    }

    /**
     * كلمات السطر بعد الضبط بالكشيدة.
     *
     * @param naturalWidthDp عرض السطر بكلماته الحالية (بدون أي تمدد).
     * @param targetWidthDp عرض مساحة النص.
     * @param measureKashidaDp عرض كشيدة واحدة بالمقاس المستخدم.
     * @param maxStretchPerWord أقصى عدد كشيدة في الكلمة الواحدة، عشان كلمة
     *   واحدة ما تتمددش بلا نهاية.
     */
    fun justifyLine(
        words: List<String>,
        naturalWidthDp: Float,
        targetWidthDp: Float,
        measureKashidaDp: Float,
        maxStretchPerWord: Int = 4,
    ): List<String> {
        if (words.size < 2 || measureKashidaDp <= 0f) return words
        val deficit = targetWidthDp - naturalWidthDp
        if (deficit <= 0f) return words
        val needed = kotlin.math.ceil(deficit / measureKashidaDp).toInt()
        if (needed <= 0) return words

        val capacity = words.map { positions(it).size.coerceAtMost(maxStretchPerWord) }
        if (capacity.sum() <= 0) return words

        val counts = IntArray(words.size)
        var placed = 0
        // دورة بدورة: كل لفة بتحط كشيدة واحدة في كل كلمة لسه فيها سعة،
        // من أطول الكلمات للأقصر.
        val order = words.indices.sortedByDescending { words[it].length }
        while (placed < needed) {
            var placedThisRound = false
            for (index in order) {
                if (placed >= needed) break
                if (counts[index] >= capacity[index]) continue
                counts[index] += 1
                placed += 1
                placedThisRound = true
            }
            if (!placedThisRound) break
        }
        return words.mapIndexed { index, word -> stretch(word, counts[index]) }
    }
}
