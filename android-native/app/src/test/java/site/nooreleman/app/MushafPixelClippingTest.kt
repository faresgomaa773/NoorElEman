package site.nooreleman.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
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
import site.nooreleman.app.ui.theme.MushafPalette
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

    @Test @Config(qualifiers = "ar-rSA-ldrtl-w390dp-h710dp-xxhdpi")
    fun fullPageReaderSheet() = checkPages(390, fitSheet = true)

    @Test @Config(qualifiers = "ar-rSA-ldrtl-w360dp-h780dp-xxhdpi")
    fun zoomPansFrameAndWordsTogether() = checkPages(width = 360, zoom = 1.15f)

    /** عدد كلمات سطر مرسوم: بعد شيل الكشيدة وعلامة الآية، والعلامات مع كلمتها. */
    private fun awaitLines(page: Int, expected: List<Int>, timeoutMs: Long = 20_000) {
        val want = expected.sorted()
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            rule.waitForIdle()
            if (lineTags() == want) return
            Thread.sleep(50)
        }
        rule.waitForIdle()
        assertEquals("سطور الصفحة $page المرسومة", want, lineTags())
    }

    private fun lineTags(): List<Int> = rule.onAllNodes(
        SemanticsMatcher("Mushaf line") { node ->
            node.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("mushaf-line-") == true
        }, useUnmergedTree = true,
    ).fetchSemanticsNodes()
        .map { it.config[SemanticsProperties.TestTag].removePrefix("mushaf-line-").toInt() }
        .sorted()

    private fun countWords(line: String): Int {
        val cleaned = line.replace("\u0640", "")
            .replace(Regex("\u06DD[\u0660-\u0669]*"), "")
            .replace("\u06DE", "")
        var count = 0
        var pendingMark = false
        for (token in cleaned.split(' ').filter { it.isNotBlank() }) {
            if (token.none { it.isLetter() }) {
                pendingMark = true
                continue
            }
            if (pendingMark) pendingMark = false
            count += 1
        }
        return count
    }

    private fun checkPages(width: Int, zoom: Float = 1f, fitSheet: Boolean = false) {
        val shard = System.getenv("MUSHAF_RENDER_SHARD")?.toInt()
        require(shard == null || shard in 0..7)
        val range = if (shard == null || zoom != 1f) 100..100 else shard * 76 + 1..minOf(shard * 76 + 76, 604)
        QuranDatabase.open(ApplicationProvider.getApplicationContext()).use { db ->
            var shown by mutableStateOf(Page(range.first, db.pageWords(range.first)))
            rule.setContent {
                val p = shown
                MushafPage(p.number, "", 1, null, p.words, null, MushafPalette.Light, null, userFontScale = zoom, fitSheet = fitSheet)
            }
            var checkedLines = 0
            val failures = mutableListOf<String>()
            for (page in range) {
                val words = db.pageWords(page)
                if (shown.number != page) rule.runOnIdle { shown = Page(page, words) }
                val expectedLines = words.map { it.line }.distinct()
                // الشجرة ممكن تكون لسه شايلة سطور الصفحة القديمة (نفس أرقام السطور،
                // فالتكرار بيزوّد عدد الكلمات المرسومة) — بنستنى سطور الصفحة الجديدة.
                awaitLines(page, expectedLines)
                val allVisible = mutableSetOf<Int>()
                // لما الصفحة تكون مكبّرة، السطر أطول من الشاشة بطبيعته: المطلوب
                // إنه يبقى **قابل للوصول** بالسحب (أي جزء منه يبان)، مش يبان
                // كامل في نفس اللحظة.
                val allReachable = mutableSetOf<Int>()
                val canvasWidth = width * 3
                fun frame() = rule.onNodeWithTag("mushaf-frame", useUnmergedTree = true).fetchSemanticsNode()
                val paper = rule.onNodeWithTag("mushaf-paper", useUnmergedTree = true).fetchSemanticsNode()
                // «بيتسحب» = الورقة أعرض من الـviewport فعلًا. قياس العرضين
                // مباشر ومستقر، مش استنتاج من مدى التمرير (المدى كان ممكن يتقرأ
                // من الصفحة اللي قبلها قبل ما الشجرة تستقر، فيطلع «بيتسحب» غلط).
                val viewportWidthPx = rule.onNodeWithTag("mushaf-viewport", useUnmergedTree = true)
                    .fetchSemanticsNode().size.width
                val panning = paper.size.width > viewportWidthPx + 1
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
                    // السطر نص واحد، فبنعدّ كلماته من نصه: العلامات (ۚ) بتتحسب
                    // مع كلمتها زي ما هي في القاعدة.
                    val lineTexts = rows.values.map { node ->
                        node.config.getOrNull(SemanticsProperties.Text)?.joinToString("") { it.text }.orEmpty()
                    }
                    val renderedWords = lineTexts.sumOf { line -> countWords(line) }
                    // صف الكلمة في `page_lines` ساعات بيشيل أكتر من كلمة (البسملة
                    // صف واحد فيه ٤ كلمات)، فالمقارنة بعدد الصفوف بتفشل. القياس
                    // من القاعدة: كلمات نص القاعدة مقابل كلمات النص المرسوم.
                    val expectedWords = words.sumOf { word -> countWords(word.text) }
                    assertEquals("Rendered word count on page $page", expectedWords, renderedWords)
                    rows.values.forEach { node ->
                        if (node.boundsInRoot.width >= node.size.width - 0.5f &&
                            node.boundsInRoot.height >= node.size.height - 0.5f
                        ) {
                            allVisible += node.id
                        }
                        if (node.boundsInRoot.width > 0.5f && node.boundsInRoot.height > 0.5f) {
                            allReachable += node.id
                        }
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
                    // السحب اللي بيمشي فعلًا بيعتمد على اتجاه الصفحة وعلى موضع
                    // التمرير اللي بدأنا منه، فمش بنفترض اتجاه واحد: بنسحب، ولو
                    // الورقة مامشيتش بنسحب في الاتجاه التاني. المهم إن الورقة
                    // والنص بيتحركوا مع بعض.
                    val frameBefore = frame().positionInRoot.x
                    val bodyBefore = rule.onNodeWithTag("mushaf-lines", useUnmergedTree = true)
                        .fetchSemanticsNode().positionInRoot.x
                    rule.onNodeWithTag("mushaf-viewport").performTouchInput { swipeLeft() }
                    rule.waitForIdle()
                    if (abs(frame().positionInRoot.x - frameBefore) <= 1f) {
                        rule.onNodeWithTag("mushaf-viewport").performTouchInput { swipeRight() }
                        rule.waitForIdle()
                    }
                    val frameDelta = frame().positionInRoot.x - frameBefore
                    val bodyDelta = rule.onNodeWithTag("mushaf-lines", useUnmergedTree = true)
                        .fetchSemanticsNode().positionInRoot.x - bodyBefore
                    assertTrue("Frame did not pan with text: page $page", abs(frameDelta) > 1f)
                    assertEquals(
                        "Frame and text must pan together: page $page",
                        bodyDelta,
                        frameDelta,
                        1.5f,
                    )
                    checkViewport()
                }
                assertTrue("A paper edge could not be revealed on page $page at ${width}dp", checkedLeft && checkedRight)
                // السطر نص واحد: بنتأكد إن كل سطر مرسوم بيبان كامل (مش مقصوص
                // على حواف الورقة)، وإن عدد الكلمات المرسومة = عدد كلمات القاعدة
                // (الفحص ده فوق).
                assertEquals(
                    if (panning) {
                        "سطر مش قابل للوصول بالسحب: صفحة $page عند ${width}dp (تكبير ${zoom})"
                    } else {
                        "سطر مقصوص جوه الورقة: صفحة $page عند ${width}dp"
                    },
                    expectedLines.size,
                    if (panning) allReachable.size else allVisible.size,
                )
                checkedLines += expectedLines.size
            }
            assertTrue("${failures.size} pixel failures:\n${failures.take(20).joinToString("\n")}", failures.isEmpty())
            println("Mushaf pixel check: ${width}dp zoom=$zoom pages ${range.first}..${range.last}, $checkedLines lines, 0 failures")
        }
    }
}
