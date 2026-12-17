package site.nooreleman.app.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * ملف مولّد من design/tokens.json. متعدّلوش بإيد.
 * بالِت ورق وحبر صفحة المصحف: نفس قيم التصميم المقاسة، مكان واحد مسمّى.
 */
data class MushafPalette(
    val canvas: Color,
    val page: Color,
    val ink: Color,
    val inkSoft: Color,
    val gold: Color,
    val frame: Color,
    val band: Color,
    val rosetteFill: Color,
    val highlight: Color,
) {
    companion object {
        val Light = MushafPalette(
            canvas = NoorColors.Background,
            page = NoorColors.Surface,
            ink = NoorColors.Ink,
            inkSoft = NoorColors.InkSoft,
            gold = Color(0xFFB08D3F),
            frame = Color(0xFF8C6F32),
            band = Color(0xFFF7F1E4),
            rosetteFill = Color(0xFFFCF8ED),
            highlight = Color(0xFFF8F0D8),
        )

        /** غامق مخضر مش أسود، ونص كريمي مش أبيض، وذهب مطفي عشان ما يلمعش. */
        val Dark = MushafPalette(
            canvas = Color(0xFF0B1411),
            page = Color(0xFF13221C),
            ink = Color(0xFFE9E2D2),
            inkSoft = Color(0xFFA9A292),
            gold = Color(0xFFA98A3E),
            frame = Color(0xFF6E5A2A),
            band = Color(0xFF182A22),
            rosetteFill = Color(0xFF1B2C24),
            highlight = Color(0xFF1F3329),
        )
    }
}
