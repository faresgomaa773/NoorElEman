package site.nooreleman.app.ui.theme

import androidx.compose.ui.unit.dp

/**
 * ملف مولّد من design/tokens.json + src/index.css. متعدّلوش بإيد.
 *
 * كومبوز مش فيه box-shadow، فبنقرا قيم `--shadow-*` من نفس CSS الموقع
 * ونحوّلها لارتفاع (elevation):
 *   elevation = ceil( أقصى (إزاحة Y + نصف التمويه + الانتشار) )
 */
object NoorElevation {
    val soft = 3.dp // --shadow-1
    val medium = 14.dp // --shadow-2
    val strong = 32.dp // --shadow-3
    val glow = 20.dp // --shadow-emerald
    val gold = 11.dp // --shadow-gold
}
