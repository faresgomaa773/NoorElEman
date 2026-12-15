package site.nooreleman.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import site.nooreleman.app.ui.mushaf.MushafGeometryCalc
import site.nooreleman.app.ui.mushaf.MushafTypography

/**
 * «مفيش تداخل» كحقيقة مقاسة.
 *
 * المستطيلات كلها محسوبة بدالة نقيّة من عرض الشاشة وارتفاعها، فالاختبار
 * بيتأكد من الأرقام نفسها على ٣٦٠ و٣٩٠ و٤٢٨ نهار وليل (الوضع الليلي مش
 * بيغيّر الهندسة، بس بنعيد التأكيد عشان ما يبقاش فيه فرعين).
 */
class MushafGeometryTest {

    private val widths = listOf(360f, 390f, 428f)
    private val density = 2.75f // كثافة جهاز حقيقي (xxhdpi)

    private fun geo(width: Float, withBar: Boolean = true) =
        MushafGeometryCalc.compute(
            widthPx = width * density,
            heightPx = 800f * density,
            density = density,
            playerBarVisible = withBar,
        )

    @Test
    fun thePageMarginIsTheSameOnAllFourSides() {
        widths.forEach { width ->
            val g = geo(width)
            val w = width * density
            val h = 800f * density
            assertEquals(g.pageMargin, g.frame.left, 0.01f)
            assertEquals(g.pageMargin, g.frame.top, 0.01f)
            assertEquals(w - g.pageMargin, g.frame.right, 0.01f)
            assertEquals(h - g.pageMargin, g.frame.bottom, 0.01f)
        }
    }

    @Test
    fun everyLineHasRoomForItsAyahRosette() {
        widths.forEach { width ->
            val g = geo(width)
            assertTrue(
                "السطر أقصر من رقم الآية: ${g.lineHeight} < ${g.minLineHeight} عند $width",
                g.lineHeight >= g.minLineHeight,
            )
            // ارتفاع السطر الفعلي ما يعديش المساحة المتاحة لكل سطر.
            assertTrue(g.lineHeight <= g.availableLineHeight + 0.01f)
        }
    }

    @Test
    fun theMarginColumnNeverTouchesTheFrameOrTheText() {
        widths.forEach { width ->
            val g = geo(width)
            // عمود الهامش جوه الصفحة، بس مفصول عن خط الإطار بمسافة حقيقية.
            // المسافة من الحد الداخلي لخط الإطار لحد عمود الهامش = frameGap بالظبط.
            val frameInner = g.frame.right - MushafTypography.Metrics.frameStroke.value * density
            val gapFromFrame = frameInner - g.margin.right
            assertTrue(
                "الهامش بيلامس الإطار عند $width (فاصل $gapFromFrame)",
                gapFromFrame >= MushafTypography.Metrics.frameGap.value * density - 0.01f,
            )
            // فيه فاصل حقيقي بين النص وعمود الهامش.
            assertTrue("مفيش فاصل بين النص والهامش عند $width", g.margin.left > g.text.right)
            assertFalse("الهامش بيدخل على النص عند $width", g.margin.intersects(g.text))
        }
    }

    @Test
    fun footerIsInsideTheInnerBorderEvenWithoutAPlayer() {
        for (width in widths) for (withPlayer in listOf(false, true)) {
            val g = geo(width, withPlayer)
            val inset = (MushafTypography.Metrics.frameStroke.value + MushafTypography.Metrics.frameGap.value) * density
            assertTrue(g.footer.bottom <= g.frame.bottom - inset)
            assertTrue(g.text.bottom <= g.footer.top)
        }
    }

    @Test
    fun theFooterNeverTouchesThePlayerBar() {
        widths.forEach { width ->
            val g = geo(width, withBar = true)
            val bar = requireNotNull(g.playerBar)
            assertFalse("الفوتر بيدخل على شريط المشغّل عند $width", g.footer.intersects(bar))
            assertTrue("الفوتر مش فوق الشريط عند $width", g.footer.bottom <= bar.top)
            assertTrue("مفيش مسافة بين الفوتر والشريط عند $width", bar.top - g.footer.bottom > 0f)
        }
    }

    @Test
    fun theFooterAndMarginDoNotOverlapEachOther() {
        widths.forEach { width ->
            val g = geo(width)
            assertFalse("الهامش بيدخل على الفوتر عند $width", g.margin.intersects(g.footer))
        }
    }

    @Test
    fun withoutThePlayerBarThePageUsesTheExtraRoomButKeepsItsMargins() {
        widths.forEach { width ->
            val withBar = geo(width, withBar = true)
            val without = geo(width, withBar = false)
            assertTrue(without.footer.bottom > withBar.footer.bottom)
            assertEquals(withBar.pageMargin, without.pageMargin, 0.01f)
            assertTrue(without.lineHeight >= withBar.lineHeight)
        }
    }
}
