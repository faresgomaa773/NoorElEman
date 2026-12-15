package site.nooreleman.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import site.nooreleman.app.data.QuranDatabase
import site.nooreleman.app.ui.mushaf.MushafPage
import site.nooreleman.app.ui.mushaf.MushafPalette
import site.nooreleman.app.ui.mushaf.MushafTypography
import site.nooreleman.app.ui.mushaf.PageWord
import site.nooreleman.app.ui.mushaf.pageWords
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class MushafPixelClippingTest {
    @get:Rule val rule = createComposeRule()
    private data class Page(val number: Int, val words: List<PageWord>)

    @Test @Config(qualifiers = "ar-rSA-ldrtl-w320dp-h780dp-xxhdpi")
    fun inkStaysInsideTheFrameAt320Dp() = checkPages(320)

    @Test @Config(qualifiers = "ar-rSA-ldrtl-w360dp-h780dp-xxhdpi")
    fun inkStaysInsideTheFrameAt360Dp() = checkPages(360)

    @Test @Config(qualifiers = "ar-rSA-ldrtl-w412dp-h780dp-xxhdpi")
    fun inkStaysInsideTheFrameAt412Dp() = checkPages(412)

    @Test @Config(qualifiers = "ar-rSA-ldrtl-w360dp-h780dp-xxhdpi")
    fun zoomPansFrameAndWordsTogether() = checkPages(width = 360, zoom = 1.15f)

    private fun checkPages(width: Int, zoom: Float = 1f) {
        val shard = System.getenv("MUSHAF_RENDER_SHARD")?.toInt()
        require(shard == null || shard in 0..7)
        val range = if (shard == null || zoom != 1f) 100..100 else shard * 76 + 1..minOf(shard * 76 + 76, 604)
        QuranDatabase.open(ApplicationProvider.getApplicationContext()).use { db ->
            var shown by mutableStateOf(Page(range.first, db.pageWords(range.first)))
            rule.setContent {
                val p = shown
                MushafPage(p.number, "", 1, null, p.words, null, MushafPalette.Light, null, userFontScale = zoom)
            }
            var checkedLines = 0
            val failures = mutableListOf<String>()
            for (page in range) {
                val words = db.pageWords(page)
                if (shown.number != page) rule.runOnIdle { shown = Page(page, words) }
                val expectedLines = words.map { it.line }.distinct()
                val allVisible = mutableSetOf<Int>()
                val canvasWidth = width * 3
                fun frame() = rule.onNodeWithTag("mushaf-frame", useUnmergedTree = true).fetchSemanticsNode()
                val paper = rule.onNodeWithTag("mushaf-paper", useUnmergedTree = true).fetchSemanticsNode()
                val panning = paper.size.width > canvasWidth
                assertEquals("Pan needed only at 320dp or zoom on page $page", width == 320 || zoom > 1f, panning)
                val firstFrameX = frame().positionInRoot.x
                var checkedLeft = false
                var checkedRight = false
                fun checkViewport() {
                    val frame = frame()
                    val body = rule.onNodeWithTag("mushaf-lines", useUnmergedTree = true).fetchSemanticsNode()
                    val left = body.positionInRoot.x - frame.positionInRoot.x
                    val right = frame.size.width - body.size.width - left
                    assertEquals("Body must be centered at page $page (${width}dp)", left, right, 1.5f)
                    val rows = rule.onAllNodes(SemanticsMatcher("Mushaf lines") { node ->
                        node.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("mushaf-line-") == true
                    }, useUnmergedTree = true).fetchSemanticsNodes().associateBy {
                        it.config[SemanticsProperties.TestTag].substringAfterLast('-').toInt()
                    }
                    val nodes = rule.onAllNodes(SemanticsMatcher("Mushaf words") { node ->
                        node.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("mushaf-word-") == true
                    }, useUnmergedTree = true).fetchSemanticsNodes()
                    assertEquals("Rendered word count on page $page", words.size, nodes.size)
                    for (node in nodes) {
                        if (node.boundsInRoot.width >= node.size.width - 0.5f &&
                            node.boundsInRoot.height >= node.size.height - 0.5f) allVisible += node.id
                    }
                    val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
                    try {
                        val inset = (MushafTypography.Metrics.frameStroke.value + MushafTypography.Metrics.frameGap.value) * 3f
                        val safe = 6 // 2dp at these xxhdpi qualifiers
                        val leftEdge = ceil(frame.positionInRoot.x + inset).toInt()
                        val rightEdge = floor(frame.positionInRoot.x + frame.size.width - inset).toInt()
                        val leftVisible = leftEdge >= 0
                        val rightVisible = rightEdge <= bitmap.width
                        checkedLeft = checkedLeft || leftVisible
                        checkedRight = checkedRight || rightVisible
                        // Scan the full screen-width strip, including outside the frame.
                        // At an offscreen paper edge only the viewport clips, not the paper.
                        val bandWidth = bitmap.width
                        val pixels = IntArray(bandWidth * rows.values.maxOf { it.size.height })
                        for (line in expectedLines) {
                            val row = requireNotNull(rows[line]) { "Missing row: page $page line $line" }
                            val y0 = floor(row.positionInRoot.y).toInt()
                            val y1 = y0 + row.size.height
                            assertTrue("Row outside frame: page $page line $line", y0 >= 0 && y1 <= bitmap.height)
                            bitmap.getPixels(pixels, 0, bandWidth, 0, y0, bandWidth, row.size.height)
                            var min = bandWidth
                            var max = -1
                            for (i in 0 until bandWidth * row.size.height) {
                                val rgb = pixels[i]
                                val r = rgb shr 16 and 255
                                val g = rgb shr 8 and 255
                                val b = rgb and 255
                                if (abs(r - 23) + abs(g - 44) + abs(b - 36) <= 72) {
                                    val x = i % bandWidth
                                    if (x < min) min = x
                                    if (x > max) max = x
                                }
                            }
                            val first = min
                            val last = max
                            val allowedStart = leftEdge + safe
                            val allowedEnd = rightEdge - safe - 1
                            if ((leftVisible && first < allowedStart) || (rightVisible && last > allowedEnd) || max < 0) {
                                failures += "page $page line $line (${width}dp): fixed frame boundary, ink x=$first..$last; allowed $allowedStart..$allowedEnd"
                            }
                        }
                    } finally {
                        bitmap.recycle()
                    }
                }
                checkViewport()
                if (panning) {
                    rule.onNodeWithTag("mushaf-viewport").performTouchInput { swipeRight() }
                    assertTrue("Frame did not pan with text: page $page", frame().positionInRoot.x > firstFrameX + 1f)
                    checkViewport()
                }
                assertTrue("A paper edge could not be revealed on page $page at ${width}dp", checkedLeft && checkedRight)
                assertEquals("Word clipped inside the paper or unreachable by scrolling: page $page at ${width}dp", words.size, allVisible.size)
                checkedLines += expectedLines.size
            }
            assertTrue("${failures.size} pixel failures:\n${failures.take(20).joinToString("\n")}", failures.isEmpty())
            println("Mushaf pixel check: ${width}dp zoom=$zoom pages ${range.first}..${range.last}, $checkedLines lines, 0 failures")
        }
    }
}
