package site.nooreleman.app.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

internal enum class Appearance(
    val title: String, val start: Color, val end: Color,
    val accent: Color, val wash: Color, val paper: Color,
    val nightAccent: Color, val nightWash: Color, val nightPaper: Color,
) {
    Emerald("زمرد وذهب", Color(0xFF185044), Color(0xFF0C302A),
        NoorColors.Emerald500, NoorColors.Emerald50, NoorColors.Background,
        NoorDarkColors.Emerald500, NoorDarkColors.Emerald50, NoorDarkColors.Background),
    Indigo("ليل المدينة", Color(0xFF293F69), Color(0xFF101D39),
        Color(0xFF315486), Color(0xFFE3ECFB), Color(0xFFF1F5FB),
        Color(0xFFA4C5FF), Color(0xFF233552), Color(0xFF0C1422)),
    Clay("رمال الحجاز", Color(0xFF763F30), Color(0xFF3E211E),
        Color(0xFF873F2B), Color(0xFFF8E7DC), Color(0xFFFBF3EA),
        Color(0xFFFFBA9B), Color(0xFF462E28), Color(0xFF1F1614));

    fun palette(dark: Boolean): NoorPalette {
        val base = if (dark) NoorDarkColors else NoorColors
        if (this == Emerald) return base
        return object : NoorPalette by base {
            override val Background = if (dark) nightPaper else paper
            override val Surface = if (dark) androidx.compose.ui.graphics.lerp(nightPaper, nightWash, 0.45f) else base.Surface
            override val SurfaceMuted = if (dark) nightWash else wash
            override val Panel = end
            override val PanelRaised = start
            override val HeroStart = start
            override val HeroEnd = end
            override val Emerald50 = SurfaceMuted
            override val Emerald100 = SurfaceMuted
            override val Emerald500 = if (dark) nightAccent else accent
            override val Emerald600 = Emerald500
            override val Emerald700 = if (dark) base.Ink else accent
        }
    }
}

internal val LocalAppearance = staticCompositionLocalOf { Appearance.Emerald }
internal val LocalSelectAppearance = staticCompositionLocalOf<(Appearance) -> Unit> { {} }
