package site.nooreleman.app.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp

/**
 * ملف مولّد من design/tokens.json. متعدّلوش بإيد.
 * سلّم مقاسات نص القرآن في شاشات المحتوى. نفس القيم اللي كانت في كل شاشة،
 * بس في مكان واحد بدل أرقام مكتوبة بإيد.
 */
object QuranTextSize {
    val S = QuranTextStyle.copy(
        fontSize = 16.sp,
        lineHeight = 30.sp,
    )
    val M = QuranTextStyle.copy(
        fontSize = 18.sp,
        lineHeight = 36.sp,
    )
    val L = QuranTextStyle.copy(
        fontSize = 20.sp,
        lineHeight = 44.sp,
    )
}
