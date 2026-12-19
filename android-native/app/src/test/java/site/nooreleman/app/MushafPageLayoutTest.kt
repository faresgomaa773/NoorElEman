package site.nooreleman.app

import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import site.nooreleman.app.ui.mushaf.MushafGeometryCalc
import site.nooreleman.app.ui.mushaf.MushafTypography
import site.nooreleman.app.ui.mushaf.mushafPageRows

/**
 * تخطيط الصفحة: الإطار ثابت بارتفاع الشاشة، وحجم الخط والتباعد بيتحددوا لكل
 * صفحة من عدد سطورها وأوسع سطر فيها — زي المصحف المطبوع.
 *
 * البوابات: بلوك النص ≥ ٩٠٪ من ارتفاع الإطار في كل ٦٠٤ صفحة، حجم الخط بين
 * ١٣٫٥sp و٢٨sp، الحجم حتمي (نفس المدخل = نفس الحجم)، ومفيش سطر بيعدّي العرض.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class MushafPageLayoutTest {

    private val density = 3f
    private val referenceSp = 20f
    private val widths = listOf(360f, 390f, 428f)

    private val measurer: TextMeasurer by lazy {
        TextMeasurer(
            defaultFontFamilyResolver = createFontFamilyResolver(
                ApplicationProvider.getApplicationContext<android.content.Context>(),
            ),
            defaultDensity = Density(density = density, fontScale = 1f),
            defaultLayoutDirection = LayoutDirection.Rtl,
            cacheSize = 4096,
        )
    }

    private val emCache = HashMap<String, Float>()

    private fun wordEm(word: String): Float = emCache.getOrPut(word) {
        measurer.measure(word, MushafTypography.wordStyle(referenceSp), maxLines = 1).size.width /
            density / referenceSp
    }

    private data class PageLayout(
        val page: Int,
        val rows: Int,
        val widestEm: Float,
        val sizeSp: Float,
        val rowHeightDp: Float,
        val blockDp: Float,
    )

    private val pages by lazy {
        MushafTestData.allPages(ApplicationProvider.getApplicationContext()).associateBy { it.page }
    }

    private fun layoutOf(page: Int, textWidthDp: Float, textHeightDp: Float): PageLayout {
        val data = pages.getValue(page)
        val rows = mushafPageRows(data.words, data.words.firstOrNull()?.surah ?: 0).size.coerceAtLeast(1)
        val widest = data.lines.values
            .maxOfOrNull { line -> line.sumOf { wordEm(it).toDouble() }.toFloat() } ?: 0f
        val size = MushafTypography.pageSizeFor(widest, textWidthDp)
        val rowHeight = MushafTypography.rowHeightFor(textHeightDp, rows, size)
        return PageLayout(page, rows, widest, size, rowHeight, rows * rowHeight)
    }

    private fun geometry(widthDp: Float) = MushafGeometryCalc.compute(
        widthPx = widthDp * density,
        heightPx = 844f * density,
        density = density,
        playerBarVisible = false,
    )

    @Test
    fun everyPageFillsAtLeastNinetyPercentOfTheFrame() {
        for (width in widths) {
            val g = geometry(width)
            val textWidth = g.text.width / density
            val textHeight = g.text.height / density
            var worstRatio = 1f
            var worstPage = 0
            var worstRows = 0
            for (page in 1..604) {
                val layout = layoutOf(page, textWidth, textHeight)
                val ratio = layout.blockDp / textHeight
                if (ratio < worstRatio) {
                    worstRatio = ratio
                    worstPage = page
                    worstRows = layout.rows
                }
                assertTrue(
                    "صفحة $page: بلوك النص ${layout.blockDp}dp من $textHeight dp على $width " +
                        "(${layout.rows} صف، خط ${layout.sizeSp}sp)",
                    ratio >= 0.9f,
                )
            }
            println("عرض $width: أقل نسبة تعبئة ${worstRatio} في صفحة $worstPage ($worstRows صف)")
        }
    }

    @Test
    fun everyPageSizeIsWithinTheAllowedRange() {
        val m = MushafTypography.Metrics
        for (width in widths) {
            val g = geometry(width)
            val textWidth = g.text.width / density
            val textHeight = g.text.height / density
            for (page in 1..604) {
                val layout = layoutOf(page, textWidth, textHeight)
                assertTrue(
                    "صفحة $page على $width: حجم ${layout.sizeSp}sp خارج المدى",
                    layout.sizeSp >= m.minPageSizeSp - 0.01f && layout.sizeSp <= m.maxPageSizeSp + 0.01f,
                )
            }
        }
    }

    /** أرقام الصفحات اللي بتروح للأب: الحجم وعدد الصفوف ونسبة التعبئة. */
    @Test
    fun reportSamplePages() {
        for (width in widths) {
            val g = geometry(width)
            val textWidth = g.text.width / density
            val textHeight = g.text.height / density
            for (page in listOf(1, 2, 50, 507, 604)) {
                val layout = layoutOf(page, textWidth, textHeight)
                println(
                    "عرض $width صفحة $page: ${layout.rows} صف، أوسع سطر ${layout.widestEm} em، " +
                        "خط ${layout.sizeSp}sp، تباعد ${layout.rowHeightDp}dp، " +
                        "بلوك ${layout.blockDp}dp = ${layout.blockDp / textHeight} من الإطار",
                )
            }
        }
    }

    @Test
    fun thePageSizeIsDeterministic() {
        val g = geometry(390f)
        val textWidth = g.text.width / density
        val textHeight = g.text.height / density
        for (page in listOf(1, 2, 50, 604)) {
            val first = layoutOf(page, textWidth, textHeight)
            val second = layoutOf(page, textWidth, textHeight)
            assertEquals("حجم صفحة $page مش حتمي", first.sizeSp, second.sizeSp, 0f)
            assertEquals("تباعد صفحة $page مش حتمي", first.rowHeightDp, second.rowHeightDp, 0f)
        }
    }

    @Test
    fun aPageWithFewerLinesGetsABiggerFont() {
        val g = geometry(390f)
        val textWidth = g.text.width / density
        val textHeight = g.text.height / density
        val pageOne = layoutOf(1, textWidth, textHeight)
        val pageFifty = layoutOf(50, textWidth, textHeight)
        assertTrue(
            "صفحة ١ (${pageOne.rows} صف، ${pageOne.sizeSp}sp) المفروض خطها أكبر من صفحة ٥٠ " +
                "(${pageFifty.rows} صف، ${pageFifty.sizeSp}sp)",
            pageOne.sizeSp > pageFifty.sizeSp,
        )
    }

    @Test
    fun noLineIsWiderThanThePageAtTheChosenSize() {
        for (width in widths) {
            val g = geometry(width)
            val textWidth = g.text.width / density
            val textHeight = g.text.height / density
            for (page in 1..604) {
                val layout = layoutOf(page, textWidth, textHeight)
                val widestDp = layout.widestEm * layout.sizeSp
                assertTrue(
                    "صفحة $page على $width: أوسع سطر ${widestDp}dp أعرض من $textWidth dp",
                    widestDp <= textWidth + 0.01f,
                )
            }
        }
    }
}
