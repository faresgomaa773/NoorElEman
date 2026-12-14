package site.nooreleman.app.ui.mushaf

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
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

    val family: FontFamily = FontFamily(Font(fontRes, weight = androidx.compose.ui.text.font.FontWeight.Normal))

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

        /** عمود الهامش (الجزء/الحزب) وفصله عن الإطار. */
        val marginColumn = 14.dp
        val marginGap = 6.dp

        /** شريط السورة المسطّح. */
        val bandHeight = 34.dp

        /** الفوتر (رقم الصفحة) والمسافة بينه وبين شريط المشغّل. */
        val footerHeight = 28.dp
        val footerGap = 8.dp

        /** ارتفاع شريط المشغّل — الصفحة بتحجزه عشان الفوتر ما يلمسوش. */
        val playerBarHeight = 64.dp

        /** حجم الحرف الافتراضي، والحد الأدنى قبل ما نمنع التصغير. */
        val fontSize = 18.sp
        val minFontSize = 15.sp
    }
}
