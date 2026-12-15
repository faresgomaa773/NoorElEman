package site.nooreleman.app.ui.mushaf

import androidx.compose.ui.unit.dp

/**
 * هندسة صفحة المصحف: كل مستطيل في الشاشة محسوب هنا بدالة نقيّة، عشان
 * «مفيش تداخل» تبقى حقيقة مقاسة باختبار، مش انطباع من صورة.
 *
 * المستطيلات: الإطار، مساحة النص، عمود الهامش، الفوتر، وشريط المشغّل.
 */
object MushafGeometryCalc {

    data class Box(val left: Float, val top: Float, val right: Float, val bottom: Float) {
        val width: Float get() = right - left
        val height: Float get() = bottom - top

        /** تقاطع حقيقي: أي مساحة مشتركة أكبر من صفر. */
        fun intersects(other: Box): Boolean =
            left < other.right && other.left < right && top < other.bottom && other.top < bottom

        /** المسافة بين حافتين أفقيتين (سالب لو متداخلين). */
        fun verticalGapTo(other: Box): Float = maxOf(top, other.top) - minOf(bottom, other.bottom)

        fun horizontalGapTo(other: Box): Float = maxOf(left, other.left) - minOf(right, other.right)
    }

    data class PageGeometry(
        val frame: Box,
        val text: Box,
        val margin: Box,
        val footer: Box,
        val playerBar: Box?,
        val lineHeight: Float,
        val linesPerPage: Int,
        /** أقل ارتفاع سطر يمنع أي تصادم مع أرقام الآيات. */
        val minLineHeight: Float,
        /** مساحة متاحة لكل سطر — لازم تكون ≥ [lineHeight]. */
        val availableLineHeight: Float,
        /** هامش الصفحة من الأربع جهات (قيمة واحدة بالتصميم). */
        val pageMargin: Float,
    )

    /**
     * @param widthPx عرض الشاشة بالبكسل.
     * @param heightPx ارتفاع الشاشة بالبكسل.
     * @param density كثافة الشاشة (بكسل لكل dp).
     * @param playerBarVisible هل شريط المشغّل ظاهر (بيحجز مساحته من تحت).
     */
    fun compute(
        widthPx: Float,
        heightPx: Float,
        density: Float,
        playerBarVisible: Boolean,
        linesPerPage: Int = MushafLineBreaker.LINES_PER_PAGE,
    ): PageGeometry {
        fun dp(value: Float) = value * density
        val m = MushafTypography.Metrics

        val marginPx = dp(m.pageMargin.value)
        val frameStroke = dp(m.frameStroke.value)
        val frameGap = dp(m.frameGap.value)
        val medalWidth = dp(2f * m.marginMedallion.value + m.marginGap.value / 2f)
        val textFrameClearance = dp(m.textFrameClearance.value)
        val band = dp(m.bandHeight.value)
        val footerHeight = dp(m.footerHeight.value)
        val footerGap = dp(m.footerGap.value)
        val playerBar = dp(m.playerBarHeight.value)
        val rosette = dp(m.rosetteSize.value)
        val clearance = dp(m.rosetteClearance.value)

        val frame = Box(marginPx, marginPx, widthPx - marginPx, heightPx - marginPx)

        // شريط المشغّل بياخد آخر الشاشة، والفوتر فوقه بمسافة.
        val playerBarBox = if (playerBarVisible) {
            Box(0f, heightPx - playerBar, widthPx, heightPx)
        } else {
            null
        }
        val frameContentBottom = frame.bottom - frameStroke - frameGap
        val contentBottom = minOf(frameContentBottom, playerBarBox?.let { it.top - footerGap } ?: frameContentBottom)

        // الفوتر جوه الإطار، من تحت.
        val footer = Box(
            frame.left + frameStroke + frameGap,
            contentBottom - footerHeight,
            frame.right - frameStroke - frameGap,
            contentBottom,
        )

        val innerLeft = frame.left + frameStroke + frameGap
        val innerRight = frame.right - frameStroke - frameGap
        val innerTop = frame.top + frameStroke + frameGap
        val titleBottom = innerTop + band
        val margin = Box(innerRight - medalWidth, innerTop, innerRight, titleBottom)
        // Identical physical gutters center the text independently of the
        // numeric medallions in the title band.
        val text = Box(
            innerLeft + textFrameClearance,
            titleBottom,
            innerRight - textFrameClearance,
            footer.top,
        )

        val available = text.height / linesPerPage
        val minLine = rosette + 2f * clearance

        return PageGeometry(
            frame = frame,
            text = text,
            margin = margin,
            footer = footer,
            playerBar = playerBarBox,
            lineHeight = available.coerceAtMost(dp(m.lineHeight.value)),
            linesPerPage = linesPerPage,
            minLineHeight = minLine,
            availableLineHeight = available,
            pageMargin = marginPx,
        )
    }
}
