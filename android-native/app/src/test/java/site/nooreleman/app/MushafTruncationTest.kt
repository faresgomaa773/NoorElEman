package site.nooreleman.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextLayoutResult
import site.nooreleman.app.ui.mushaf.MushafTypography
import kotlin.math.ceil
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import androidx.compose.runtime.CompositionLocalProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import site.nooreleman.app.ui.mushaf.MushafPage
import site.nooreleman.app.ui.mushaf.MushafPalette

/**
 * نص المصحف ما بيتقطعش — لا حروف ولا كلمات ولا آية.
 *
 * البند ده عند صاحب المشروع «عيب كبير»، والاختبار بيقيسه من الـTextLayoutResult
 * نفسه (`hasVisualOverflow`) مش من شكل الصورة: أي maxLines أو ellipsis أو قصّ
 * بيرجّع true.
 *
 * وكمان بيتأكد إن الكلمات اللي على الشاشة هي **نفس** كلمات القاعدة بترتيبها:
 * عددها ونصّها. عيّنة موزّعة على المصحف كله (مش صفحة واحدة) على ٣٦٠ و٣٩٠
 * و٤٢٨، وفي حالة حجم خط النظام مكبّر (fontScale ١.٣).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-xxhdpi")
class MushafTruncationTest {

    @get:Rule
    val rule = createComposeRule()

    private val pages by lazy {
        MushafTestData.load(ApplicationProvider.getApplicationContext(), MushafTestData.samplePages)
    }

    private var shown by mutableStateOf<TestPage?>(null)
    private var fontScale by mutableFloatStateOf(1f)
    private var started = false

    private fun show(page: TestPage, scale: Float = 1f) {
        if (!started) {
            started = true
            rule.setContent {
                val density = LocalDensity.current.density
                CompositionLocalProvider(
                    LocalDensity provides Density(density = density, fontScale = fontScale),
                ) {
                    Box(Modifier.fillMaxSize()) {
                        val current = shown
                        if (current != null) {
                            MushafPage(
                                page = current.page,
                                surahName = current.surahName,
                                juzLabel = "الجزء",
                                hizbLabel = "الحزب",
                                words = current.words,
                                playingAyah = null,
                                palette = MushafPalette.Light,
                                onAyahTap = {},
                            )
                        }
                    }
                }
            }
        }
        fontScale = scale
        shown = page
        rule.waitForIdle()
        rule.onNodeWithTag("mushaf-page").assertExists()
    }

    /** كل عناصر الكلمات على الصفحة، بترتيب الرسم. */
    private fun wordNodes(): List<androidx.compose.ui.semantics.SemanticsNode> =
        rule.onAllNodes(
            SemanticsMatcher("كلمة مصحف") { node ->
                node.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("mushaf-word-") == true
            },
            useUnmergedTree = true,
        ).fetchSemanticsNodes()

    private fun textOf(node: androidx.compose.ui.semantics.SemanticsNode): String =
        node.config.getOrNull(SemanticsProperties.Text)?.joinToString("") { it.text }.orEmpty()

    private fun ayahOf(node: androidx.compose.ui.semantics.SemanticsNode): Int =
        node.config.getOrNull(SemanticsProperties.TestTag)
            ?.removePrefix("mushaf-word-")
            ?.toIntOrNull() ?: -1

    private fun assertPageIsWhole(page: TestPage, scale: Float = 1f) {
        show(page, scale)
        val nodes = wordNodes()
        val expected = page.words.map { it.ayah to it.text }
        val actual = nodes.map { ayahOf(it) to textOf(it) }
        assertEquals(
            "كلمات صفحة ${page.page} على الشاشة لازم تكون نفس كلمات القاعدة بترتيبها",
            expected,
            actual,
        )

        var checked = 0
        val lineHeightPx = MushafTypography.Metrics.lineHeight.value * 3f
        for (node in nodes) {
            val results = mutableListOf<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
            val layout = results.firstOrNull()
            val word = textOf(node)
            val where = "«$word» (الآية ${ayahOf(node)}, صفحة ${page.page})"
            assertTrue("مفيش TextLayoutResult للكلمة $where", layout != null)
            layout!!

            // ١) الكلمة اتقسمت على أكتر من سطر = إخفاء جزء منها.
            assertEquals("الكلمة $where اتقسمت على ${layout.lineCount} سطر", 1, layout.lineCount)
            // ٢) نصّ الكلمة كله مُرتَّب، مفيش قصّ ولا نقاط.
            assertEquals(
                "الكلمة $where مش كاملة على السطر",
                word.length,
                layout.getLineEnd(0, visibleEnd = false),
            )
            assertFalse("الكلمة $where فيها نقاط قصّ", layout.isLineEllipsized(0))
            // ٣) العرض اللي أخدته الكلمة كفاية لعرضها الطبيعي — ده اللي بيكشف
            //    «الزنقة»: لما Row بيضغط الكلمة، عرضها بيبقى أقل من الطبيعي
            //    والحروف بتتقص.
            val needed = ceil(layout.multiParagraph.maxIntrinsicWidth).toInt()
            assertTrue(
                "الكلمة $where مضغوطة: عرضها ${layout.size.width}px ومحتاجة ${needed}px",
                layout.size.width >= needed,
            )
            // ٤) ارتفاع صندوق النص مش أكبر من ارتفاع السطر، وإلا علامات
            //    التشكيل فوق وتحت بتتقص.
            assertTrue(
                "الكلمة $where أطول من السطر: ${layout.size.height}px > ${lineHeightPx}px",
                layout.size.height <= lineHeightPx,
            )
            checked += 1
        }
        assertEquals(
            "عدد الكلمات المرسومة في صفحة ${page.page}",
            page.words.size,
            checked,
        )
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-xxhdpi")
    fun noWordIsCutOnThreeHundredSixty() = pages.forEach { assertPageIsWhole(it) }

    @Test
    @Config(qualifiers = "w390dp-h844dp-xxhdpi")
    fun noWordIsCutOnThreeHundredNinety() = pages.forEach { assertPageIsWhole(it) }

    @Test
    @Config(qualifiers = "w428dp-h926dp-xxhdpi")
    fun noWordIsCutOnFourHundredTwentyEight() = pages.forEach { assertPageIsWhole(it) }

    /** حجم خط النظام مكبّر ١.٣: الصفحة ما تتكسرش بسببه. */
    @Test
    @Config(qualifiers = "w360dp-h780dp-xxhdpi")
    fun aLargerSystemFontDoesNotCutThePage() = pages.forEach { assertPageIsWhole(it, scale = 1.3f) }

    @Test
    @Config(qualifiers = "w360dp-h780dp-xxhdpi")
    fun anAyahThatSpansSeveralLinesKeepsAllItsWords() {
        val page = pages.first { current ->
            current.words.groupBy { it.ayah }.any { (_, list) -> list.map { it.line }.distinct().size > 1 }
        }
        show(page)
        val spanning = page.words.groupBy { it.ayah }.entries
            .first { (_, list) -> list.map { it.line }.distinct().size > 1 }
        val lines = spanning.value.map { it.line }.distinct().sorted()
        assertTrue("الآية ${spanning.key} لازم تكون على أكتر من سطر", lines.size > 1)
        for (line in lines) {
            rule.onNodeWithTag("mushaf-line-$line", useUnmergedTree = true).assertExists()
        }
        val rendered = wordNodes().filter { ayahOf(it) == spanning.key }
        assertEquals(
            "كل كلمات الآية ${spanning.key} لازم تترسم (على ${lines.size} سطور في صفحة ${page.page})",
            spanning.value.size,
            rendered.size,
        )
    }
}
