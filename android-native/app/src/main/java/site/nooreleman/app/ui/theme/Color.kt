package site.nooreleman.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * ملف مولّد من design/tokens.json. متعدّلوش بإيد.
 * أعِد التوليد بـ: node scripts/generate-design-tokens.mjs
 */
interface NoorPalette {
    val Background: Color
    val Surface: Color
    val SurfaceMuted: Color
    val SurfaceSunken: Color
    val Border: Color
    val Ink: Color
    val InkSoft: Color
    val InkMuted: Color
    val Emerald50: Color
    val Emerald100: Color
    val Emerald300: Color
    val Emerald400: Color
    val Emerald500: Color
    val Emerald600: Color
    val Emerald700: Color
    val Emerald800: Color
    val Gold50: Color
    val Gold100: Color
    val Gold200: Color
    val Gold300: Color
    val Gold400: Color
    val Gold500: Color
    val Gold700: Color
    val AccentOnEmerald: Color
    val AccentInk: Color
    val PrimaryForeground: Color
    val Error: Color
    /** لوحة الهيرو (كارت الصلاة القادمة): سطح أخضر غامق في الوضعين. */
    val Panel: Color
    val PanelRaised: Color
    val HeroStart: Color
    val HeroEnd: Color
    /** لون النص فوق لوحة الهيرو. */
    val OnPanel: Color
}

object NoorColors : NoorPalette {
    override val Background = Color(0xFFF6F1EA) // خلفية الصفحة
    override val Surface = Color(0xFFFEFDFB) // سطح البطاقة
    override val SurfaceMuted = Color(0xFFF0ECE5) // سطح جوه البطاقة
    override val SurfaceSunken = Color(0xFFE6E0D6) // سطح غاطس
    override val Border = Color(0xFFE0DBD2) // خط شعرة
    override val Ink = Color(0xFF172C24) // النص الأساسي
    override val InkSoft = Color(0xFF3D5149) // نص ثانوي
    override val InkMuted = Color(0xFF4A5E56) // نص خفيف
    override val Emerald50 = Color(0xFFF1F9F5)
    override val Emerald100 = Color(0xFFE0F0E8)
    override val Emerald300 = Color(0xFF97C4AF)
    override val Emerald400 = Color(0xFF509B79)
    override val Emerald500 = Color(0xFF2D6C51) // الأساسي
    override val Emerald600 = Color(0xFF235842)
    override val Emerald700 = Color(0xFF194332)
    override val Emerald800 = Color(0xFF113125)
    override val Gold50 = Color(0xFFFCF8ED)
    override val Gold100 = Color(0xFFF8F0D8)
    override val Gold200 = Color(0xFFEFE0B3)
    override val Gold300 = Color(0xFFE4CD86)
    override val Gold400 = Color(0xFFDCBD56)
    override val Gold500 = Color(0xFFD4AF35) // الذهبي الأساسي
    override val Gold700 = Color(0xFF846315) // نص ذهبي على الكريمي
    override val AccentOnEmerald = Color(0xFFF5E2A3) // نص ذهبي على الأخضر
    override val AccentInk = Color(0xFF755F15)
    override val PrimaryForeground = Color(0xFFFCF8F3)
    override val Error = Color(0xFFCE2C31)
    // لوحة الهيرو في الوضع الفاتح: نفس درجات الأخضر الغامق المستخدمة في التصميم.
    override val Panel = Emerald800
    override val PanelRaised = Emerald700
    override val HeroStart = Emerald800
    override val HeroEnd = Emerald500
    override val OnPanel = PrimaryForeground
}
