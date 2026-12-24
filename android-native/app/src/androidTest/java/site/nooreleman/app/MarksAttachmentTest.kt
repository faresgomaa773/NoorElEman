package site.nooreleman.app

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import site.nooreleman.app.ui.theme.ContentTextSize
import site.nooreleman.app.ui.theme.QuranTextSize
import kotlin.math.abs

/**
 * بوّابة رسم التشكيل: بتقيس **مكان** الحركات على الشاشة، مش الكود بوينت.
 *
 * السبب: اختبارات النص بتقارن الحروف والعلامات كأرقام، فبتعدّي وهي ساكتة
 * حتى لو الخط بيرسم الحركات طايرة عن حروفها (حصل فعلاً في الأذكار: العلامات
 * كانت مبعترة فوق وتحت السطر — شوف `store-adhkar` قبل `4870dc7`).
 *
 * الطريقة: بنرسم كلمة مرجعية بنفس ستايل المحتوى اللي في التطبيق، بناخد
 * الـbitmap، بنفصل الحبر لمكوّنات (connected components)، وبنصنّف المكوّن
 * إنه «حركة» لو مساحته صغيرة وطوله قصير. بعد كده كل حركة لازم يكون **حبر
 * حرف** على مسافة قريبة منها، فوقها أو تحتها.
 *
 * ليه المسافة مش «مكوّن كبير تحتها»: العربي بيتوصل، فالكلمة بتبقى مكوّن واحد
 * فيه حروف قصيرة وحروف طويلة. لو الحركة فوق حرف قصير جوه كلمة فيها لام،
 * المكوّن بيبدأ من فوق اللام، فالشرط القديم كان بيرفض الحركة وهي مظبوطة:
 * قاس النص السليم ٠٫٤٤ والنص المكسور ٠٫٦٣ — أي إنه كان بيكافئ العيب. المسافة
 * لأقرب حبر حرف بتفرّق فعلًا: السليم ١٫٠٠، المكسور ٠٫٧٥–٠٫٨١.
 *
 * الاختبار بيطبع الأرقام المقاسة عشان لو الحد اتغيّر يبان ليه.
 */
@RunWith(AndroidJUnit4::class)
class MarksAttachmentTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun contentStyleDrawsMarksOnTheirLetters() {
        assertMarksOnLetters(ContentTextSize.M, "content")
    }

    /**
     * الستايل القديم (Amiri) هو الحالة المكسورة اللي البوّابة لازم ترفضها.
     * الاختبار ده بيثبت إن البوّابة بتفرّق: نفس الكلمة بنفس المقاس، بس بالخط
     * اللي كان بيطلّع الحركات طايرة.
     */
    @Test
    fun oldStyleIsRejected() {
        val measured = measure(QuranTextSize.M)
        println("marks[old] $measured")
        check(measured.ratioValue < ATTACHMENT_MIN) {
            "البوّابة مش بتميّز: الرسم القديم عدّى ($measured)"
        }
    }

    private fun assertMarksOnLetters(style: TextStyle, label: String) {
        val measured = measure(style)
        println("marks[$label] $measured")
        check(measured.marks > 0) { "مفيش حركات اتلقطت في الرسم ($measured)" }
        check(measured.ratioValue >= ATTACHMENT_MIN) {
            "الحركات مش على حروفها: النسبة ${measured.attachmentRatio} أقل من $ATTACHMENT_MIN ($measured)"
        }
    }

    private fun measure(style: TextStyle): Marks {
        rule.setContent {
            Surface(color = Color.White) {
                Text(
                    text = REFERENCE,
                    style = style,
                    color = Color.Black,
                    modifier = Modifier.padding(16.dp).testTag(TAG),
                )
            }
        }
        rule.waitForIdle()
        val bitmap = rule.onNodeWithTag(TAG).captureToImage().asAndroidBitmap()
        val w = bitmap.width
        val h = bitmap.height
        val ink = Array(h) { y ->
            BooleanArray(w) { x ->
                val c = bitmap.getPixel(x, y)
                val lum = ((c shr 16 and 0xFF) * 299 + (c shr 8 and 0xFF) * 587 + (c and 0xFF) * 114) / 1000
                lum < 140
            }
        }

        val seen = Array(h) { BooleanArray(w) }
        val blobs = mutableListOf<Blob>()
        for (y in 0 until h) {
            for (x in 0 until w) {
                if (!ink[y][x] || seen[y][x]) continue
                var area = 0
                var minX = x
                var maxX = x
                var minY = y
                var maxY = y
                val stack = ArrayDeque<IntArray>()
                stack.addLast(intArrayOf(y, x))
                seen[y][x] = true
                while (stack.isNotEmpty()) {
                    val (cy, cx) = stack.removeLast()
                    area++
                    if (cx < minX) minX = cx
                    if (cx > maxX) maxX = cx
                    if (cy < minY) minY = cy
                    if (cy > maxY) maxY = cy
                    for (dy in -1..1) {
                        for (dx in -1..1) {
                            val ny = cy + dy
                            val nx = cx + dx
                            if (ny in 0 until h && nx in 0 until w && ink[ny][nx] && !seen[ny][nx]) {
                                seen[ny][nx] = true
                                stack.addLast(intArrayOf(ny, nx))
                            }
                        }
                    }
                }
                blobs += Blob(area, minX, maxX, minY, maxY)
            }
        }

        val totalInk = blobs.sumOf { it.area }
        val inkTop = blobs.minOf { it.minY }
        val inkBottom = blobs.maxOf { it.maxY }
        val inkHeight = (inkBottom - inkTop + 1).coerceAtLeast(1)
        // الحركة: مكوّن صغير وطويل بالعرض شوية، وفوق نص ارتفاع الحبر.
        val marks = blobs.filter { it.area * 40 < totalInk && it.height < inkHeight / 3 }
        val letters = blobs.filterNot { it in marks }

        // بكسلات الحروف بس: الحركة بتتقاس بالنسبة لأقرب حبر حرف، فوقها أو تحتها.
        // النقطة اللي تحت حرف بتتحسب «على حرفها» لأن حبرها فوقها فعلًا، والحركة
        // الطايرة بعيد عن أي حبر بتتحسب «مش على حرفها».
        val letterInk = Array(h) { BooleanArray(w) }
        for (b in letters) {
            for (y in b.minY..b.maxY) {
                for (x in b.minX..b.maxX) {
                    if (ink[y][x]) letterInk[y][x] = true
                }
            }
        }

        val sideWindow = (inkHeight * SIDE_WINDOW_FRAC).toInt().coerceAtLeast(1)
        val reach = (inkHeight * REACH_FRAC).toInt().coerceAtLeast(1)
        val gapLimit = (inkHeight * ATTACH_FRAC).toInt().coerceAtLeast(1)

        var attached = 0
        var worstGap = 0
        var noLetter = 0
        for (m in marks) {
            var gap = -1
            search@ for (d in 1..reach) {
                for (y in intArrayOf(m.maxY + d, m.minY - d)) {
                    if (y < 0 || y >= h) continue
                    val from = (m.minX - sideWindow).coerceAtLeast(0)
                    val to = (m.maxX + sideWindow).coerceAtMost(w - 1)
                    for (x in from..to) {
                        if (letterInk[y][x]) {
                            gap = d
                            break@search
                        }
                    }
                }
            }
            if (gap < 0) {
                noLetter++
                continue
            }
            if (gap > worstGap) worstGap = gap
            if (gap <= gapLimit) attached++
        }
        val ratio = if (marks.isEmpty()) 0.0 else attached.toDouble() / marks.size
        return Marks(marks.size, letters.size, "%.3f".format(ratio), worstGap, gapLimit, noLetter, inkHeight)
    }

    private data class Blob(val area: Int, val minX: Int, val maxX: Int, val minY: Int, val maxY: Int) {
        val height get() = maxY - minY + 1
    }

    private data class Marks(
        val marks: Int,
        val letters: Int,
        val attachmentRatio: String,
        val worstGap: Int,
        val gapLimit: Int,
        val noLetterUnder: Int,
        val inkHeight: Int,
    ) {
        val ratioValue get() = attachmentRatio.toDouble()
        override fun toString() =
            "marks=$marks letters=$letters attached=$attachmentRatio " +
                "worstGap=$worstGap limit=$gapLimit noLetter=$noLetterUnder inkHeight=$inkHeight"
    }

    private companion object {
        /** كلمة فيها شدة وفتحة وضمة وسكون وكسرة — كل أنواع الحركات. */
        const val REFERENCE = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ"
        const val TAG = "marks-ref"

        /**
         * أقصى مسافة مقبولة بين الحركة وأقرب حبر حرف، كنسبة من ارتفاع الحبر كله.
         * ٠٫٢٨ ≈ ٠٫٣em: الحركة السليمة بتقعد على ٠٫١–٠٫٢٣، والطايرة بتوصل ٠٫٣٥.
         */
        const val ATTACH_FRAC = 0.28f

        /** عرض الشريحة اللي بندوّر فيها أفقيًا حوالي الحركة، نسبةً لارتفاع الحبر. */
        const val SIDE_WINDOW_FRAC = 0.15f

        /** أقصى مدى بندوّر فيه فوق/تحت الحركة، نسبةً لارتفاع الحبر. */
        const val REACH_FRAC = 0.6f

        /** ٩٠٪ من الحركات لازم تكون على مسافة مقبولة من حرف. */
        const val ATTACHMENT_MIN = 0.9
    }
}
