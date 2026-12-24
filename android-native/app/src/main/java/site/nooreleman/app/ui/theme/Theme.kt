package site.nooreleman.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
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
 * الوضع الداكن: نفس أدوار الوضع الفاتح، والقيم من `darkMode.colors` في
 * `design/tokens.json` (نفس اللي الموقع بيستخدمه في `:root.dark`).
 * مفيش لون مكتوب بإيد هنا — كله من `NoorDarkColors` المولّد.
 */
private val NoorDarkColorScheme = darkColorScheme(
    primary = NoorDarkColors.Emerald500,
    onPrimary = NoorDarkColors.PrimaryForeground,
    primaryContainer = NoorDarkColors.SurfaceMuted,
    onPrimaryContainer = NoorDarkColors.Ink,
    secondary = NoorDarkColors.Gold500,
    onSecondary = NoorDarkColors.PrimaryForeground,
    secondaryContainer = NoorDarkColors.SurfaceMuted,
    onSecondaryContainer = NoorDarkColors.Ink,
    tertiary = NoorDarkColors.AccentOnEmerald,
    onTertiary = NoorDarkColors.Background,
    background = NoorDarkColors.Background,
    onBackground = NoorDarkColors.Ink,
    surface = NoorDarkColors.Surface,
    onSurface = NoorDarkColors.Ink,
    surfaceVariant = NoorDarkColors.SurfaceMuted,
    onSurfaceVariant = NoorDarkColors.InkMuted,
    surfaceTint = NoorDarkColors.Emerald500,
    outline = NoorDarkColors.Border,
    outlineVariant = NoorDarkColors.SurfaceSunken,
    error = NoorDarkColors.Error,
    onError = NoorDarkColors.PrimaryForeground,
)

/**
 * اللوحة الحالية (فاتح/داكن). الشاشات بتقرا منها بالاسم نفسه في الوضعين،
 * فمفيش لون مكتوب بإيد ولا شرط `if (dark)` جوه أي شاشة.
 */
private val LocalNoorPalette = staticCompositionLocalOf<NoorPalette> { NoorColors }

private val NoorShapes = Shapes(
    extraSmall = RoundedCornerShape(NoorRadius.chip),
    small = RoundedCornerShape(NoorRadius.button),
    medium = RoundedCornerShape(NoorRadius.button),
    large = RoundedCornerShape(NoorRadius.card),
    extraLarge = RoundedCornerShape(NoorRadius.banner),
)

/** الوصول للوحة الألوان الحالية من أي @Composable: `NoorTheme.palette.Ink`. */
object NoorTheme {
    val palette: NoorPalette
        @Composable @ReadOnlyComposable get() = LocalNoorPalette.current
}

/**
 * ثيم التطبيق: نفس هوية الويب، والاتجاه RTL على مستوى الشجرة كلها
 * عشان مفيش شاشة تنسى. الوضع الداكن بيتبع النظام.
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
        CompositionLocalProvider(
            LocalLayoutDirection provides LayoutDirection.Rtl,
            LocalNoorPalette provides if (darkTheme) NoorDarkColors else NoorColors,
        ) {
            content()
        }
    }
}
