package site.nooreleman.app.ui.mushaf

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import site.nooreleman.app.R

/**
 * خط صفحة المصحف — نقطة تبديل واحدة.
 *
 * المستخدم **KFGQPC HAFS Uthmanic Script** (الإصدار 2.2) من مجمع الملك فهد
 * لطباعة المصحف الشريف، بعد ما قُرئت اتفاقيته من جدول الأسماء جوه ملف الخط
 * نفسه: الاستخدام والنسخ والتوزيع مسموح مجانًا، وممنوع بيع الخط نفسه أو تعديله
 * أو فكّه. عشان كده الملف بيتشحن زي ما هو بدون subsetting، والاتفاقية بتتشحن
 * معاه في `assets/licenses/kfgqpc-hafs-EULA.txt` ومذكورة في `NOTICE`
 * وفي شاشة «مصادر وتراخيص».
 *
 * عشان تبديله بعدين يبقى تغيير واحد: غيّر [fontRes] وخلاص — مفيش أي مكان
 * تاني في الشاشة بيعرف اسم الخط.
 */
object MushafTypography {

    /** الملف الوحيد المسؤول عن شكل الحروف. */
    val fontRes: Int = R.font.kfgqpc_hafs

    val family: FontFamily = FontFamily(Font(fontRes, weight = FontWeight.Normal))

    /**
     * ستايل الكلمة الواحدة — **المصدر الواحد** للرسم وللقياس.
     *
     * المسافة بين الحروف مصفّرة عن قصد: في العربية بتفكّ اتصال الكلمة
     * وبتباعد الحروف اللي المفروض متصلة، وكمان بتزيد عرض السطر بلا داعي.
     * اللي بيترسم هو اللي بيتقاس، من نفس الدالة.
     */
    fun wordStyle(sizeSp: Float): TextStyle = TextStyle(
        fontFamily = family,
        fontWeight = FontWeight.Normal,
        fontSize = sizeSp.sp,
        letterSpacing = 0.sp,
    )

    // Keep the Hafs display face for headings. Amiri shapes U+06DD and its digits
    // into one rosette and supports the combining signs used in the stored verses.
    fun lineStyle(sizeSp: Float) = wordStyle(sizeSp).copy(fontFamily = site.nooreleman.app.ui.theme.Amiri)

    /**
     * مقاس خط واحد لكل صفحات المصحف على عرض نص معيّن.
     *
     * الشرط: أوسع سطر في المصحف كله (كلماته + حشوها + أقل فراغ بينها) لازم
     * يدخل في [textWidthDp]. عرض السطر بيكبر خطيًّا مع مقاس الخط، فالحل
     * مباشر: (العرض − الحشو) ÷ مجموع عروض أوسع سطر بالـem.
     *
     * النتيجة **واحدة لكل الصفحات** على نفس الجهاز: مفيش صفحة بمقاس وصفحة
     * بمقاس تاني، ومفيش سطر بيتصغّر لوحده.
     */
    fun fontSizeFor(textWidthDp: Float, lineHeightDp: Float): Float {
        val m = Metrics
        if (m.widestLineEm <= 0f || m.widestLineWords <= 0) return m.fontSize.value
        val words = m.widestLineWords
        val chrome = 2f * m.wordPadding.value * words + m.minWordGap.value * (words - 1)
        val horizontal = (textWidthDp - chrome - m.widthRoundingReserve.value) / m.widestLineEm
        // حد رأسي: صندوق النص أطول من السطر معناه علامات التشكيل فوق وتحت
        // بتتقص. المقاس لازم يدخل في ارتفاع السطر كمان، مش العرض بس.
        val vertical = if (m.lineBoxEm > 0f) (lineHeightDp - m.heightRoundingReserve.value) / m.lineBoxEm else Float.MAX_VALUE
        return minOf(horizontal, vertical, m.fontSize.value)
    }

    /**
     * العرض اللي أوسع سطر في المصحف محتاجه عند مقاس معيّن: كلماته + حشوها +
     * أقل فراغ بينها. لما المستخدم يكبّر الخط، ده العرض اللي بيتسحب عليه
     * بدل ما الكلمات تتزنق وتتقص.
     */
    fun requiredWidthDp(sizeSp: Float): Float {
        val m = Metrics
        if (m.widestLineEm <= 0f || m.widestLineWords <= 0) return 0f
        val words = m.widestLineWords
        val chrome = 2f * m.wordPadding.value * words + m.minWordGap.value * (words - 1)
        return m.widestLineEm * sizeSp + chrome + m.widthRoundingReserve.value
    }

    /** One 14sp baseline. Narrow displays pan the whole paper instead of shrinking its text. */
    fun pageSizeSp(userScale: Float): Float = Metrics.readableStartSp * userScale.coerceAtLeast(1f)

    /**
     * حجم خط الصفحة: أكبر حجم يخلّي **أوسع سطر في الصفحة نفسها** يدخل عرض
     * النص، بين [Metrics.minPageSizeSp] و[Metrics.maxPageSizeSp].
     *
     * صفحة الفاتحة سطورها قصيرة، فبتاخد خط أكبر؛ وصفحة فيها ١٥ سطر طويل
     * بتاخد خط أصغر. ده اللي المصحف المطبوع بيعمله: الإطار واحد والحجم
     * بيتغيّر مع الصفحة.
     */
    fun pageSizeFor(widestLineEm: Float, textWidthDp: Float): Float {
        val m = Metrics
        if (widestLineEm <= 0f || textWidthDp <= 0f) return m.minPageSizeSp
        val fit = (textWidthDp - m.widthRoundingReserve.value) / widestLineEm
        return fit.coerceIn(m.minPageSizeSp, m.maxPageSizeSp)
    }

    /**
     * ارتفاع السطر: ارتفاع النص المتاح ÷ عدد السطور، بحد أدنى [Metrics.minRowHeightEm]
     * وبحد أقصى [Metrics.maxRowHeightEm] من حجم الخط.
     */
    fun rowHeightFor(textHeightDp: Float, rowCount: Int, sizeSp: Float): Float {
        val m = Metrics
        if (rowCount <= 0) return sizeSp * m.minRowHeightEm
        val even = textHeightDp / rowCount
        return even.coerceIn(m.minRowHeightEm * sizeSp, m.maxRowHeightEm * sizeSp)
    }

    /** ارتفاع صندوق السطر عند مقاس معيّن — عشان علامات التشكيل ما تتقصش. */
    fun lineBoxDp(sizeSp: Float): Float = Metrics.lineBoxEm * sizeSp + Metrics.heightRoundingReserve.value

    /**
     * مقاسات الصفحة. كلها ثوابت واحدة عشان المسافات تبقى قابلة للقياس
     * والاختبار، مش مضبوطة بالعين.
     */
    object Metrics {
        /** هامش الصفحة من الأربع جهات — متساوي بالتصميم. */
        val pageMargin = 7.dp

        /** سمك الإطار المزدوج: خط خارجي وخيط داخلي وبينهم فاصل. */
        val frameStroke = 1.5.dp
        val frameGap = 3.dp
        val textFrameClearance = 13.dp

        /** ارتفاع سطر واحد. ثابت: ١٥ سطر لازم يمشوا في نفس المسافة. */
        val lineHeight = 40.dp

        /** قطر رقم الآية، والمسافة اللي لازم تفضل فوقه وتحت جوه السطر. */
        val rosetteSize = 22.dp
        val rosetteClearance = 3.dp

        /** Numeric medallions sit in the title band, never narrowing the body. */
        val marginColumn = 14.dp
        val marginGap = 6.dp
        val marginMedallion = 14.dp

        /** شريط السورة المسطّح. */
        val bandHeight = 34.dp

        /** الفوتر (رقم الصفحة) والمسافة بينه وبين شريط المشغّل. */
        val footerHeight = 28.dp
        val footerGap = 8.dp

        /** ارتفاع شريط المشغّل — الصفحة بتحجزه عشان الفوتر ما يلمسوش. */
        val playerBarHeight = 64.dp

        /** أقصى مقاس خط مسموح — الصفحة مش هتكبر عنه مهما كان عرض الشاشة. */
        val fontSize = 18.sp

        /** حشو الكلمة الأفقي على كل جانب (خلفية التظليل وقت التشغيل). */
        val wordPadding = 0.25.dp

        /** أقل فراغ مقبول بين كلمتين على السطر الواحد. */
        val minWordGap = 0.75.dp

        /** Pixel rounding of several individual Compose text boxes on one row. */
        val widthRoundingReserve = 2.5.dp
        val heightRoundingReserve = 1.dp

        /**
         * أوسع سطر في المصحف كله (٦٠٤ صفحة): مجموع عروض كلماته بوحدة «em»
         * (عرض الكلمة ÷ مقاس الخط)، وعدد كلماته.
         *
         * **رقم مقاس، مش محسوب:** بيقيسه `MushafLineWidthTest` على كل الصفحات
         * بالخط الحقيقي، والاختبار بيفشل لو الرقم مابقاش مطابق للبيانات،
         * وساعتها غيّره للرقم اللي الاختبار بيطبعه.
         */
        const val widestLineEm = 21.566666f
        const val widestLineWords = 12

        /**
         * أعلى صندوق سطر بين كل كلمات المصحف، بوحدة «em».
         * مقاس بنفس طريقة [widestLineEm] — الرقم ده بيحدد أقصى مقاس خط
         * مسموح قبل ما علامات التشكيل تتقص فوق أو تحت.
         */
        const val lineBoxEm = 1.7583334f

        /** المقاس الأساسي للقراءة على كل العروض بدون تصغير. */
        const val readableStartSp = 13.5f

        /**
         * حدود مقاس الصفحة: أقل مقاس هو اللي بيدخل على ٣٦٠، وأكبر مقاس مسموح
         * على أي شاشة. المقاس الفعلي بينهم بيتحدد من عرض وارتفاع الشاشة.
         */
        const val minPageSizeSp = 13.5f
        const val maxPageSizeSp = 28f

        /** أقل تباعد سطر نسبةً لحجم الخط (عشان العلامات ما تتداخلش). */
        const val minRowHeightEm = 1.6f

        /** أكبر تباعد سطر نسبةً لحجم الخط. */
        const val maxRowHeightEm = 4.5f
    }
}
