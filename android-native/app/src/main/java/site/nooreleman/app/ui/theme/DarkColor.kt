package site.nooreleman.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * ملف مولّد من design/tokens.json. متعدّلوش بإيد.
 * أعِد التوليد بـ: node scripts/generate-design-tokens.mjs
 *
 * ألوان الوضع الداكن: نفس أسماء الوضع الفاتح، والقيم من قسم
 * `darkMode.colors` اللي الموقع بيستخدمه في `:root.dark`.
 */
object NoorDarkColors {
    val Background = Color(0xFF0E1613) // background
    val Surface = Color(0xFF17211D) // surface
    val SurfaceMuted = Color(0xFF1E2925) // surface-muted
    val SurfaceSunken = Color(0xFF25312D) // surface-sunken
    val Border = Color(0xFF2D3935) // border
    val Ink = Color(0xFFEAE3D7) // ink
    val InkSoft = Color(0xFFBCB6A9) // ink-soft
    val InkMuted = Color(0xFFA8A194) // muted-foreground
    val Emerald50 = Color(0xFF232F2A) // muted
    val Emerald100 = Color(0xFF25312D) // surface-sunken
    val Emerald300 = Color(0xFF3A4A44) // border-strong
    val Emerald400 = Color(0xFF478566) // primary-glow
    val Emerald500 = Color(0xFF54AB80) // primary
    val Emerald600 = Color(0xFF54AB80) // primary
    val Emerald700 = Color(0xFFEAE3D7) // ink
    val Emerald800 = Color(0xFF0E1613) // background
    val Gold50 = Color(0xFF232F2A) // muted
    val Gold100 = Color(0xFF232F2A) // muted
    val Gold200 = Color(0xFF383224) // accent-soft
    val Gold300 = Color(0xFF383224) // accent-soft
    val Gold400 = Color(0xFFB5954A) // accent
    val Gold500 = Color(0xFFB5954A) // accent
    val Gold700 = Color(0xFFBFA569) // accent-ink
    val AccentOnEmerald = Color(0xFFDBC694) // accent-on-emerald
    val AccentInk = Color(0xFFBFA569) // accent-ink
    val PrimaryForeground = Color(0xFF0E1B16) // primary-foreground
    val Error = Color(0xFFE06052) // destructive
}
