package site.nooreleman.app.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import site.nooreleman.app.ui.mushaf.MushafTypography

/**
 * نص المحتوى الديني (أذكار، أدعية، أحاديث): خط المصحف نفسه.
 *
 * الخط العادي (Amiri في `QuranTextStyle`) بيرصّ التشكيل غلط على الجهاز —
 * الحركات بتطلع طايرة عن حروفها، شوف لقطة `store-adhkar` قبل التغيير.
 * ده نفس اللي اتعمل في كارت الآية في الرئيسية (`1cd6a7a`).
 *
 * المسافة بين السطور أوسع من الخط العادي (٢٫٢× المقاس) عشان العلامات
 * تاخد مكانها فوق الحروف وما تتقصش.
 */
val ContentTextStyle: TextStyle = QuranTextStyle.copy(fontFamily = MushafTypography.family)

/** سلّم مقاسات نص المحتوى الديني، بنفس مقاسات `QuranTextSize` بس بخط المصحف. */
object ContentTextSize {
    val S = ContentTextStyle.copy(fontSize = 16.sp, lineHeight = 36.sp)
    val M = ContentTextStyle.copy(fontSize = 18.sp, lineHeight = 40.sp)
    val L = ContentTextStyle.copy(fontSize = 20.sp, lineHeight = 44.sp)
}
