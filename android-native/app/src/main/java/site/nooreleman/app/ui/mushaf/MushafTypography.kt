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
 * المستخدم دلوقتي **Amiri Quran** برخصة SIL OFL 1.1، فالشحن مسموح حتى لو
 * التطبيق فيه فلوس. خط مجمع الملك فهد (KFGQPC) أقرب للمطبوع لكن رخصته
 * بتمنع البيع وسؤال الاشتراكات لسه مفتوح، فمش بنشحنه.
 *
 * عشان تبديله بعدين يبقى تغيير واحد: غيّر [fontRes] وخلاص — مفيش أي مكان
 * تاني في الشاشة بيعرف اسم الخط.
 */
object MushafTypography {

    /** الملف الوحيد المسؤول عن شكل الحروف. */
    val fontRes: Int = R.font.amiri_quran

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
        val horizontal = (textWidthDp - chrome) / m.widestLineEm
        // حد رأسي: صندوق النص أطول من السطر معناه علامات التشكيل فوق وتحت
        // بتتقص. المقاس لازم يدخل في ارتفاع السطر كمان، مش العرض بس.
        val vertical = if (m.lineBoxEm > 0f) lineHeightDp / m.lineBoxEm else Float.MAX_VALUE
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
        return m.widestLineEm * sizeSp + chrome
    }

    /**
     * المقاس الافتراضي للصفحة: مقاس الاتساع، وإلا الحد المقروء.
     *
     * الاتساع على ٣٦٠ بيطلع ١٢٫٠٧sp — مقاس صغير لقرآن بعلامات تشكيل. فلو
     * الاتساع نزل تحت [Metrics.readableFloorSp] بنبدأ من
     * [Metrics.readableStartSp] والصفحة بتتسحب أفقيًا، بدل ما نبدأ بخط
     * ما يتقريش.
     */
    fun defaultSizeSp(fitSizeSp: Float): Float =
        if (fitSizeSp < Metrics.readableFloorSp) Metrics.readableStartSp else fitSizeSp

    /**
     * المقاس النهائي بعد تكبير المستخدم.
     *
     * القاعدة: المقاس ما ينزلش تحت مقاس الاتساع أبدًا — التكبير بيزوّد سحب
     * أفقي، مش قصّ.
     */
    fun pageSizeSp(fitSizeSp: Float, userScale: Float): Float =
        maxOf(fitSizeSp, defaultSizeSp(fitSizeSp) * userScale.coerceAtLeast(1f))

    /** ارتفاع صندوق السطر عند مقاس معيّن — عشان علامات التشكيل ما تتقصش. */
    fun lineBoxDp(sizeSp: Float): Float = Metrics.lineBoxEm * sizeSp

    /**
     * مقاسات الصفحة. كلها ثوابت واحدة عشان المسافات تبقى قابلة للقياس
     * والاختبار، مش مضبوطة بالعين.
     */
    object Metrics {
        /** هامش الصفحة من الأربع جهات — متساوي بالتصميم. */
        val pageMargin = 16.dp

        /** سمك الإطار المزدوج: خط خارجي وخيط داخلي وبينهم فاصل. */
        val frameStroke = 1.5.dp
        val frameGap = 3.dp

        /** ارتفاع سطر واحد. ثابت: ١٥ سطر لازم يمشوا في نفس المسافة. */
        val lineHeight = 40.dp

        /** قطر رقم الآية، والمسافة اللي لازم تفضل فوقه وتحت جوه السطر. */
        val rosetteSize = 22.dp
        val rosetteClearance = 3.dp

        /**
         * عمود الهامش (الجزء/الحزب) وفصله عن الإطار.
         *
         * العمود بيعرض **أرقام** الجزء والحزب في ميدالية، مش أسمائهم: الكلمات
         * محتاجة عرض أكبر من العمود،
         * والعمود ضيّق بالتصميم فكانت الكلمة بتتلف حرف حرف — ونص متلفلف
         * حرف حرف مش مقروء. الأرقام قصيرة وما بتتلفّش، والتسمية مفهومة من
         * السياق (رقم الجزء فوق ورقم الحزب تحت).
         */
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
        val wordPadding = 1.dp

        /** أقل فراغ مقبول بين كلمتين على السطر الواحد. */
        val minWordGap = 2.dp

        /**
         * أوسع سطر في المصحف كله (٦٠٤ صفحة): مجموع عروض كلماته بوحدة «em»
         * (عرض الكلمة ÷ مقاس الخط)، وعدد كلماته.
         *
         * **رقم مقاس، مش محسوب:** بيقيسه `MushafLineWidthTest` على كل الصفحات
         * بالخط الحقيقي، والاختبار بيفشل لو الرقم مابقاش مطابق للبيانات،
         * وساعتها غيّره للرقم اللي الاختبار بيطبعه.
         */
        const val widestLineEm = 20.966667f
        const val widestLineWords = 12

        /**
         * أعلى صندوق سطر بين كل كلمات المصحف، بوحدة «em».
         * مقاس بنفس طريقة [widestLineEm] — الرقم ده بيحدد أقصى مقاس خط
         * مسموح قبل ما علامات التشكيل تتقص فوق أو تحت.
         */
        const val lineBoxEm = 2.45f

        /** أقل مقاس نقبله كبداية للقراءة؛ تحته بنبدأ أكبر ونسحب. */
        const val readableFloorSp = 13f

        /** المقاس اللي بنبدأ بيه الصفحة لما الاتساع يبقى أصغر من الحد المقروء. */
        const val readableStartSp = 14f
    }
}
