package site.nooreleman.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * ملف مولّد من design/tokens.json. متعدّلوش بإيد.
 * أعِد التوليد بـ: node scripts/generate-design-tokens.mjs
 */
object NoorColors {
    val Background = Color(0xFFF6F1EA) // خلفية الصفحة
    val Surface = Color(0xFFFEFDFB) // سطح البطاقة
    val SurfaceMuted = Color(0xFFF0ECE5) // سطح جوه البطاقة
    val SurfaceSunken = Color(0xFFE6E0D6) // سطح غاطس
    val Border = Color(0xFFE0DBD2) // خط شعرة
    val Ink = Color(0xFF172C24) // النص الأساسي
    val InkSoft = Color(0xFF3D5149) // نص ثانوي
    val InkMuted = Color(0xFF4A5E56) // نص خفيف
    val Emerald50 = Color(0xFFF1F9F5)
    val Emerald100 = Color(0xFFE0F0E8)
    val Emerald300 = Color(0xFF97C4AF)
    val Emerald400 = Color(0xFF509B79)
    val Emerald500 = Color(0xFF2D6C51) // الأساسي
    val Emerald600 = Color(0xFF235842)
    val Emerald700 = Color(0xFF194332)
    val Emerald800 = Color(0xFF113125)
    val Gold50 = Color(0xFFFCF8ED)
    val Gold100 = Color(0xFFF8F0D8)
    val Gold200 = Color(0xFFEFE0B3)
    val Gold300 = Color(0xFFE4CD86)
    val Gold400 = Color(0xFFDCBD56)
    val Gold500 = Color(0xFFD4AF35) // الذهبي الأساسي
    val Gold700 = Color(0xFF6E5212) // نص ذهبي على الكريمي
    val AccentOnEmerald = Color(0xFFF5E2A3) // نص ذهبي على الأخضر
    val AccentInk = Color(0xFF392C05)
    val PrimaryForeground = Color(0xFFFCF8F3)
    val Error = Color(0xFFCE2C31)
    val Panel = Color(0xFF0F2920) // سطح الهيرو الغامق
    val PanelRaised = Color(0xFF1B4B39) // آخر نقطة في تدرج الهيرو
    val PanelForeground = Color(0xFFF7F3E8)
}

/**
 * قيم الوضع الليلي، مولّدة من design/tokens.json قسم darkMode.cssVars.
 * نفس أسماء الأدوار، فالمخططين بيطلعوا من مصدر واحد.
 */
object NoorDarkColors {
    val Background = Color(0xFF0E1613)
    val Foreground = Color(0xFFEAE3D7)
    val Card = Color(0xFF17211D)
    val CardForeground = Color(0xFFEAE3D7)
    val Popover = Color(0xFF192420)
    val PopoverForeground = Color(0xFFEAE3D7)
    val Surface = Color(0xFF17211D)
    val SurfaceMuted = Color(0xFF1E2925)
    val SurfaceSunken = Color(0xFF25312D)
    val Ink = Color(0xFFEAE3D7)
    val InkSoft = Color(0xFFBCB6A9)
    val Emerald50 = Color(0xFF060E0A)
    val Emerald100 = Color(0xFF0F1F17)
    val Emerald200 = Color(0xFF203C2F)
    val Emerald300 = Color(0xFF3B6853)
    val Emerald400 = Color(0xFF64AF8D)
    val Emerald500 = Color(0xFF93D2B7)
    val Emerald600 = Color(0xFFA7DCC6)
    val Emerald700 = Color(0xFFBCE6D5)
    val Emerald800 = Color(0xFFCEEEE2)
    val Emerald900 = Color(0xFFDDF4EB)
    val Primary = Color(0xFF54AB80)
    val PrimaryForeground = Color(0xFF0E1B16)
    val Panel = Color(0xFF091511)
    val PanelRaised = Color(0xFF143329)
    val PanelForeground = Color(0xFFF7F3E8)
    val PrimaryGlow = Color(0xFF478566)
    val Secondary = Color(0xFF202C28)
    val SecondaryForeground = Color(0xFFE5DFD1)
    val Muted = Color(0xFF232F2A)
    val MutedForeground = Color(0xFFA8A194)
    val Gold50 = Color(0xFF120E03)
    val Gold100 = Color(0xFF271F07)
    val Gold200 = Color(0xFF4C3D10)
    val Gold300 = Color(0xFF79621B)
    val Gold400 = Color(0xFFA98A23)
    val Gold500 = Color(0xFFCAA52B)
    val Gold600 = Color(0xFFDCB447)
    val Gold700 = Color(0xFFEAC97B)
    val Gold800 = Color(0xFFEDD097)
    val GoldInk = Color(0xFFD6BE85)
    val Accent = Color(0xFFB5954A)
    val AccentForeground = Color(0xFF0E1B16)
    val AccentSoft = Color(0xFF383224)
    val AccentOnEmerald = Color(0xFFDBC694)
    val AccentInk = Color(0xFFBFA569)
    val Destructive = Color(0xFFE06052)
    val DestructiveForeground = Color(0xFFFAFAFA)
    val Success = Color(0xFF498D6B)
    val SuccessForeground = Color(0xFF0E1B16)
    val Border = Color(0xFF2D3935)
    val BorderStrong = Color(0xFF3A4A44)
    val Input = Color(0xFF313F3A)
    val Ring = Color(0xFFA18545)
    val SidebarBackground = Color(0xFF121C18)
    val SidebarForeground = Color(0xFFEAE3D7)
    val SidebarPrimary = Color(0xFFCAA52B)
    val SidebarPrimaryForeground = Color(0xFF0E1B16)
    val SidebarAccent = Color(0xFF1E2925)
    val SidebarAccentForeground = Color(0xFFEAE3D7)
    val SidebarBorder = Color(0xFF2D3935)
    val SidebarRing = Color(0xFFA18545)
    val ControlBorder = Color(0xFF7E9A8F)
}
