package site.nooreleman.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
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

/**
 * نفس الأدوار، قيم ليلية من نفس التوكنز. مفيش لون مكتوب بالإيد هنا.
 */
private val NoorDarkColorScheme = darkColorScheme(
    primary = NoorDarkColors.Primary,
    onPrimary = NoorDarkColors.PrimaryForeground,
    primaryContainer = NoorDarkColors.Emerald200,
    onPrimaryContainer = NoorDarkColors.Emerald800,
    secondary = NoorDarkColors.Gold500,
    onSecondary = NoorDarkColors.AccentForeground,
    secondaryContainer = NoorDarkColors.Gold200,
    onSecondaryContainer = NoorDarkColors.Gold800,
    tertiary = NoorDarkColors.Gold700,
    onTertiary = NoorDarkColors.Gold50,
    background = NoorDarkColors.Background,
    onBackground = NoorDarkColors.Foreground,
    surface = NoorDarkColors.Surface,
    onSurface = NoorDarkColors.Foreground,
    surfaceVariant = NoorDarkColors.SurfaceMuted,
    onSurfaceVariant = NoorDarkColors.MutedForeground,
    surfaceTint = NoorDarkColors.Primary,
    outline = NoorDarkColors.Border,
    outlineVariant = NoorDarkColors.BorderStrong,
    error = NoorDarkColors.Destructive,
    onError = NoorDarkColors.DestructiveForeground,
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
fun NoorTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) NoorDarkColorScheme else NoorColorScheme,
        typography = NoorTypography,
        shapes = NoorShapes,
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            content()
        }
    }
}
