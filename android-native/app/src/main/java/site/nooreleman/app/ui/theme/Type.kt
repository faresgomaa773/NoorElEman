package site.nooreleman.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import site.nooreleman.app.R

/** Fustat لواجهة التطبيق، Amiri لنص القرآن. نفس خطوط الويب. */
// فسطاط أساسي وأميري fallback: علامات زي U+06D6 وU+06E1 وU+06ED وU+0610
// وU+FDFA مش في فسطاط، وبدون fallback بتطلع مربع.
val Fustat = FontFamily(
    Font(R.font.fustat_variable, FontWeight.Normal),
    Font(R.font.amiri_regular, FontWeight.Normal),
)
val Amiri = FontFamily(Font(R.font.amiri_regular, FontWeight.Normal))

/**
 * ملف مولّد من design/tokens.json. متعدّلوش بإيد.
 * ارتفاعات السطر مظبوطة للعربي: 1.8 للنص، 2.1 لنص القرآن.
 */
val NoorTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = Fustat,
        fontWeight = FontWeight.Bold,
        fontSize = 34.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = Fustat,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = Fustat,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = Fustat,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 25.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = Fustat,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 20.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = Fustat,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 17.sp,
    ),
)

/** نص قرآني: أميري، سطر أوسع من العادي. */
val QuranTextStyle = TextStyle(
    fontFamily = Amiri,
    fontWeight = FontWeight.Normal,
    fontSize = 21.sp,
    lineHeight = 44.sp,
)
