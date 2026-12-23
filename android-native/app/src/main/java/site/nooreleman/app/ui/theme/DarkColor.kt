package site.nooreleman.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * ملف مولّد من design/tokens.json. متعدّلوش بإيد.
 * أعِد التوليد بـ: node scripts/generate-design-tokens.mjs
 *
 * ألوان الوضع الداكن: نفس أسماء الوضع الفاتح، والقيم من قسم
 * `darkMode.colors` اللي الموقع بيستخدمه في `:root.dark`.
 */
object NoorDarkColors : NoorPalette {
    override val Background = Color(0xFF0E1613) // background
    override val Surface = Color(0xFF17211D) // surface
    override val SurfaceMuted = Color(0xFF1E2925) // surface-muted
    override val SurfaceSunken = Color(0xFF25312D) // surface-sunken
    override val Border = Color(0xFF2D3935) // border
    override val Ink = Color(0xFFEAE3D7) // ink
    override val InkSoft = Color(0xFFBCB6A9) // ink-soft
    override val InkMuted = Color(0xFFA8A194) // muted-foreground
    override val Emerald50 = Color(0xFF232F2A) // muted
    override val Emerald100 = Color(0xFF25312D) // surface-sunken
    override val Emerald300 = Color(0xFF3A4A44) // border-strong
    override val Emerald400 = Color(0xFF478566) // primary-glow
    override val Emerald500 = Color(0xFF54AB80) // primary
    override val Emerald600 = Color(0xFF54AB80) // primary
    override val Emerald700 = Color(0xFFEAE3D7) // ink
    override val Emerald800 = Color(0xFF0E1613) // background
    override val Gold50 = Color(0xFF232F2A) // muted
    override val Gold100 = Color(0xFF232F2A) // muted
    override val Gold200 = Color(0xFF383224) // accent-soft
    override val Gold300 = Color(0xFF383224) // accent-soft
    override val Gold400 = Color(0xFFB5954A) // accent
    override val Gold500 = Color(0xFFB5954A) // accent
    override val Gold700 = Color(0xFFBFA569) // accent-ink
    override val AccentOnEmerald = Color(0xFFDBC694) // accent-on-emerald
    override val AccentInk = Color(0xFFBFA569) // accent-ink
    override val PrimaryForeground = Color(0xFF0E1B16) // primary-foreground
    override val Error = Color(0xFFE06052) // destructive
    // لوحة الهيرو في الوضع الداكن: توكنز panel/panel-raised من نفس الملف،
    // عشان الكارت ما يبقاش أخضر ساطع في وسط واجهة غامقة.
    override val Panel = Color(0xFF091511) // panel
    override val PanelRaised = Color(0xFF143329) // panel-raised
    override val HeroStart = PanelRaised
    override val HeroEnd = Panel
    override val OnPanel = Ink
}
