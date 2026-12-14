package site.nooreleman.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val NoorColorScheme = lightColorScheme(
    primary = NoorColors.Emerald500,
    onPrimary = NoorColors.PrimaryForeground,
    primaryContainer = NoorColors.Emerald50,
    onPrimaryContainer = NoorColors.Emerald700,
    secondary = NoorColors.Gold500,
    onSecondary = NoorColors.AccentInk,
    secondaryContainer = NoorColors.Gold100,
    onSecondaryContainer = NoorColors.Gold700,
    tertiary = NoorColors.Gold700,
    onTertiary = NoorColors.Gold50,
    background = NoorColors.Background,
    onBackground = NoorColors.Ink,
    surface = NoorColors.Surface,
    onSurface = NoorColors.Ink,
    surfaceVariant = NoorColors.SurfaceMuted,
    onSurfaceVariant = NoorColors.InkMuted,
    surfaceTint = NoorColors.Emerald500,
    outline = NoorColors.Border,
    outlineVariant = NoorColors.SurfaceSunken,
    error = NoorColors.Error,
    onError = Color.White,
)

private val NoorShapes = Shapes(
    extraSmall = RoundedCornerShape(NoorRadius.chip),
    small = RoundedCornerShape(NoorRadius.button),
    medium = RoundedCornerShape(NoorRadius.button),
    large = RoundedCornerShape(NoorRadius.card),
    extraLarge = RoundedCornerShape(NoorRadius.banner),
)

/**
 * ثيم التطبيق: نفس هوية الويب، والاتجاه RTL على مستوى الشجرة كلها
 * عشان مفيش شاشة تنسى.
 */
@Composable
fun NoorTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NoorColorScheme,
        typography = NoorTypography,
        shapes = NoorShapes,
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            content()
        }
    }
}
