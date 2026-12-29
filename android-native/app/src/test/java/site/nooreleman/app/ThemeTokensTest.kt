package site.nooreleman.app

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorColors
import site.nooreleman.app.ui.theme.NoorSpacing
import site.nooreleman.app.ui.theme.NoorTypography
import site.nooreleman.app.ui.theme.QuranTextStyle

/**
 * حراسة توكنز التصميم: نفس شروط الويب في src/test/design-system.test.ts،
 * بس على توكنز كومبوز المولّدة من design/tokens.json.
 */
class ThemeTokensTest {

    private fun channel(value: Float): Double {
        val v = value.toDouble()
        return if (v <= 0.03928) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4)
    }

    private fun luminance(color: Color): Double =
        0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)

    private fun contrast(a: Color, b: Color): Double {
        val la = luminance(a)
        val lb = luminance(b)
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    @Test
    fun inkOnSurfaceIsReadable() {
        assertTrue(contrast(NoorColors.Ink, NoorColors.Surface) >= 7.0)
    }

    @Test
    fun mutedTextOnSurfacePassesAa() {
        assertTrue(contrast(NoorColors.InkMuted, NoorColors.Surface) >= 4.5)
    }

    @Test
    fun primaryOnSurfacePassesAa() {
        assertTrue(contrast(NoorColors.Emerald500, NoorColors.Surface) >= 4.5)
    }

    @Test
    fun goldTextOnEmeraldPassesAa() {
        assertTrue(contrast(NoorColors.AccentOnEmerald, NoorColors.Emerald500) >= 4.5)
    }

    @Test
    fun goldInkOnSurfacePassesAa() {
        assertTrue(contrast(NoorColors.Gold700, NoorColors.Surface) >= 4.5)
    }

    @Test
    fun creamOnDeepEmeraldIsStrong() {
        assertTrue(contrast(NoorColors.PrimaryForeground, NoorColors.Emerald800) >= 7.0)
    }

    @Test
    fun arabicLineHeightsAreRoomierThanLatin() {
        val display = NoorTypography.displayLarge
        val body = NoorTypography.bodyMedium
        val quran = QuranTextStyle

        val displayRatio = display.lineHeight.value / display.fontSize.value
        val bodyRatio = body.lineHeight.value / body.fontSize.value
        val quranRatio = quran.lineHeight.value / quran.fontSize.value

        assertTrue("display ratio $displayRatio", displayRatio in 1.15..1.35)
        assertTrue("body ratio $bodyRatio", bodyRatio in 1.70..1.90)
        assertTrue("quran ratio $quranRatio", quranRatio in 2.00..2.20)
    }

    @Test
    fun spacingScaleGrows() {
        val scale = listOf(
            NoorSpacing.xs, NoorSpacing.sm, NoorSpacing.md,
            NoorSpacing.lg, NoorSpacing.xl, NoorSpacing.xxl,
        ).map { it.value }
        assertTrue(scale.zipWithNext().all { (a, b) -> b > a })
    }

    @Test
    fun touchTargetIsAtLeast44dp() {
        assertTrue(MinTouchTarget.value >= 44f)
    }

    @Test
    fun allAppearancesKeepPrayerTextLegible() {
        for (style in site.nooreleman.app.ui.theme.Appearance.entries) {
            for (dark in listOf(false, true)) {
                val palette = style.palette(dark)
                for (surface in listOf(palette.HeroStart, palette.HeroEnd)) {
                    assertTrue("$style hero text", contrast(palette.OnPanel, surface) >= 4.5)
                    assertTrue("$style hero accent", contrast(palette.AccentOnEmerald, surface) >= 4.5)
                }
                assertTrue("$style body", contrast(palette.Ink, palette.Surface) >= 7.0)
            }
        }
    }
}
