package site.nooreleman.app.ui.mushaf

import site.nooreleman.app.ui.theme.arabicDigits

/**
 * سطر صفحة المصحف كنص واحد.
 *
 * السطر بيتكوّن من كلمات `page_lines` + كشيدة جوه الكلمات + علامة نهاية الآية
 * (U+06DD ومعاها الأرقام الهندية) بعد آخر كلمة في كل آية. الرسم كنص واحد
 * معناه إن Compose هو اللي بيوزّع العرض، فمستحيل كلمة تتقص أو السطر يتلف.
 *
 * [BuiltLine.ayahOfChar] بيربط كل حرف في السطر برقم الآية بتاعته، عشان النقر
 * على أي حرف (أو على العلامة) يفتح خيارات الآية الصح.
 */
object MushafLineText {

    /** علامة نهاية الآية: U+06DD وبعدها رقم الآية بالأرقام الهندية. */
    const val AYAH_MARK: Char = '\u06DD'

    fun marker(number: Int): String = "$AYAH_MARK${arabicDigits(number.toString())}"

    data class BuiltLine(
        val text: String,
        /** رقم الآية لكل حرف؛ ٠ للمسافة بين الكلمات. */
        val ayahOfChar: IntArray,
        /** عدد العلامات في السطر. */
        val markers: Int,
    ) {
        fun ayahAt(charIndex: Int): Int? =
            if (charIndex in ayahOfChar.indices) ayahOfChar[charIndex].takeIf { it > 0 } else null

        /**
         * نص السطر من غير العلامات اللي بنضيفها وقت الرسم — ده اللي بيتقارن
         * بـ`ayahs.text` كود-بوينت بكود-بوينت.
         */
        val textWithoutMarkers: String
            get() {
                val builder = StringBuilder(text.length)
                var index = 0
                while (index < text.length) {
                    if (text[index] == AYAH_MARK) {
                        index += 1
                        while (index < text.length && text[index].isMarkerDigit()) index += 1
                        continue
                    }
                    builder.append(text[index])
                    index += 1
                }
                return builder.toString()
            }
    }

    private fun Char.isMarkerDigit(): Boolean = this in '\u0660'..'\u0669'

    /**
     * يبني السطر: كلمة بكلمة، مع [kashidaCounts] كشيدة في كل كلمة، وعلامة
     * رقم الآية بعد آخر كلمة فيها.
     */
    fun build(words: List<PageWord>, kashidaCounts: IntArray, spacesBetween: Int = 1): BuiltLine {
        val text = StringBuilder()
        val owners = ArrayList<Int>(64)
        var markers = 0
        words.forEachIndexed { index, word ->
            val count = kashidaCounts.getOrElse(index) { 0 }
            val stretched = MushafKashida.stretch(word.text, count)
            stretched.forEach { char ->
                text.append(char)
                owners += word.ayah
            }
            if (word.isAyahEnd) {
                val mark = marker(word.ayah)
                mark.forEach { char ->
                    text.append(char)
                    owners += word.ayah
                }
                markers += 1
            }
            if (index != words.lastIndex) {
                repeat(spacesBetween.coerceAtLeast(1)) {
                    text.append(' ')
                    owners += 0
                }
            }
        }
        return BuiltLine(text.toString(), owners.toIntArray(), markers)
    }
}
