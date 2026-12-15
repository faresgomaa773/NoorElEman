package site.nooreleman.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import site.nooreleman.app.ui.mushaf.MushafGeometryCalc
import site.nooreleman.app.ui.mushaf.MushafPage
import site.nooreleman.app.ui.mushaf.MushafPalette
import site.nooreleman.app.ui.mushaf.MushafTypography
import kotlin.math.ceil

/**
 * نص المصحف ما بيتقطعش — لا حروف ولا كلمات ولا آية — في أي مقاس خط.
 *
 * البند ده عند صاحب المشروع «عيب كبير»، والاختبار بيقيسه من الـlayout نفسه:
 * الكلمة لازم تكون على سطر واحد، وكل حروفها مُرتَّبة، وعرضها اللي أخدته
 * مش أقل من عرضها الطبيعي، وارتفاعها مش أكبر من ارتفاع سطرها.
 *
 * التغطية الكاملة لكل الـ٦٠٤ صفحة على ٣ عروض موجودة في `MushafLineWidthTest`
 * (قياس، من غير رندر). هنا بنترسم عيّنة: أول صفحة، والصفحة ١٠٠ اللي فيها
 * العيب الأصلي، وصفحة ٥٠٧ اللي فيها أوسع سطر، والأخيرة.
 *
 * ومقاسات الخط: الافتراضي (الاتساع) · ١٨sp · ٢٤sp — والتكبير بيوسّع الصفحة
 * وتتسحب، ما بيقصّش.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-xxhdpi")
class MushafTruncationTest {

    @get:Rule
    val rule = createComposeRule()

    private val density = 3f

    private val pages by lazy {
        MushafTestData.load(ApplicationProvider.getApplicationContext(), MushafTestData.samplePages)
    }

    private var shown by mutableStateOf<TestPage?>(null)
    private var systemScale by mutableFloatStateOf(1f)
    private var userScale by mutableFloatStateOf(1f)
    private var started = false

    private fun show(page: TestPage, user: Float = 1f, system: Float = 1f) {
        if (!started) {
            started = true
            rule.setContent {
                val density = LocalDensity.current.density
                CompositionLocalProvider(
                    LocalDensity provides Density(density = density, fontScale = systemScale),
                ) {
                    Box(Modifier.fillMaxSize()) {
                        val current = shown
                        if (current != null) {
                            MushafPage(
                                page = current.page,
                                surahName = current.surahName,
                                juzNumber = 5,
                                hizbNumber = 10,
                                words = current.words,
                                playingAyah = null,
                                palette = MushafPalette.Light,
                                onAyahTap = {},
                                userFontScale = userScale,
                            )
                        }
                    }
                }
            }
        }
        systemScale = system
        userScale = user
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

    private fun geometry(widthDp: Float, heightDp: Float) = MushafGeometryCalc.compute(
        widthPx = widthDp * density,
        heightPx = heightDp * density,
        density = density,
        playerBarVisible = false,
    )

    private fun assertPageIsWhole(
        page: TestPage,
        widthDp: Float,
        heightDp: Float,
        user: Float = 1f,
        system: Float = 1f,
    ) {
        show(page, user = user, system = system)

        // المقاس اللي الصفحة استقرت عليه، والعرض اللي المفروض تتسحب عليه.
        val g = geometry(widthDp, heightDp)
        val fit = MushafTypography.fontSizeFor(g.text.width / density, g.lineHeight / density) / system
        val size = MushafTypography.pageSizeSp(fit, user)
        val rendered = size * system
        val textWidth = g.text.width / density
        val needed = MushafTypography.requiredWidthDp(rendered)
        val scrolls = needed > textWidth + 0.5f

        // السطر الصغير بيظهر بس لما الصفحة بتتسحب فعلًا.
        if (scrolls) {
            rule.onNodeWithTag("mushaf-scroll-hint", useUnmergedTree = true).assertExists()
        } else {
            assertTrue(
                "سطر السحب ظهر من غير داعي (صفحة ${page.page}، ${rendered}sp)",
                rule.onAllNodesWithTag("mushaf-scroll-hint", useUnmergedTree = true)
                    .fetchSemanticsNodes().isEmpty(),
            )
        }

        val nodes = wordNodes()
        assertEquals(
            "كلمات صفحة ${page.page} على الشاشة لازم تكون نفس كلمات القاعدة بترتيبها",
            page.words.map { it.ayah to it.text },
            nodes.map { ayahOf(it) to textOf(it) },
        )

        val rowHeightPx = maxOf(g.lineHeight / density, MushafTypography.lineBoxDp(rendered)) * density
        var checked = 0
        for (node in nodes) {
            val results = mutableListOf<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
            val layout = results.firstOrNull()
            val word = textOf(node)
            val where = "«$word» (الآية ${ayahOf(node)}، صفحة ${page.page}، ${rendered}sp)"
            assertTrue("مفيش TextLayoutResult للكلمة $where", layout != null)
            layout!!

            // ١) الكلمة اتقسمت على أكتر من سطر = جزء منها مخفي.
            assertEquals("الكلمة $where اتقسمت على ${layout.lineCount} سطر", 1, layout.lineCount)
            // ٢) كل حروف الكلمة مُرتَّبة، مفيش قصّ ولا نقاط.
            assertEquals(
                "الكلمة $where مش كاملة على السطر",
                word.length,
                layout.getLineEnd(0, visibleEnd = false),
            )
            assertFalse("الكلمة $where فيها نقاط قصّ", layout.isLineEllipsized(0))
            // ٣) العرض اللي أخدته كفاية لعرضها الطبيعي (الزنقة بتقصّ الحروف).
            val neededPx = ceil(layout.multiParagraph.maxIntrinsicWidth).toInt()
            assertTrue(
                "الكلمة $where مضغوطة: عرضها ${layout.size.width}px ومحتاجة ${neededPx}px",
                layout.size.width >= neededPx,
            )
            // ٤) ارتفاع صندوق النص مش أكبر من ارتفاع السطر (علامات التشكيل).
            assertTrue(
                "الكلمة $where أطول من سطرها: ${layout.size.height}px > ${rowHeightPx}px",
                layout.size.height <= rowHeightPx + 0.5f,
            )
            checked += 1
        }
        assertEquals("عدد الكلمات المرسومة في صفحة ${page.page}", page.words.size, checked)

        // عمود الهامش: ميداليتين بأرقام، كل واحدة على سطر واحد من غير نقاط.
        for (tag in listOf("mushaf-margin-juz", "mushaf-margin-hizb")) {
            val results = mutableListOf<TextLayoutResult>()
            rule.onNodeWithTag(tag, useUnmergedTree = true)
                .fetchSemanticsNode()
                .config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
            val layout = results.firstOrNull()
            assertTrue("مفيش TextLayoutResult في $tag", layout != null)
            assertEquals("رقم $tag اتقسم على ${layout!!.lineCount} سطر", 1, layout.lineCount)
            assertFalse("رقم $tag فيه نقاط قصّ", layout.isLineEllipsized(0))
            val neededPx = ceil(layout.multiParagraph.maxIntrinsicWidth).toInt()
            assertTrue(
                "رقم $tag مضغوط: عرضه ${layout.size.width}px ومحتاج ${neededPx}px",
                layout.size.width >= neededPx,
            )
        }
    }

    /** المقاسات التلاتة: الافتراضي، ١٨sp، ٢٤sp — بتحويلها لنسبة تكبير. */
    private fun scalesFor(widthDp: Float, heightDp: Float): List<Pair<String, Float>> {
        val g = geometry(widthDp, heightDp)
        val fit = MushafTypography.fontSizeFor(g.text.width / density, g.lineHeight / density)
        val base = MushafTypography.defaultSizeSp(fit)
        return listOf(
            "افتراضي" to 1f,
            "18sp" to 18f / base,
            "24sp" to 24f / base,
        )
    }

    private fun assertAllSizes(widthDp: Float, heightDp: Float) {
        for ((label, scale) in scalesFor(widthDp, heightDp)) {
            val g = geometry(widthDp, heightDp)
            val fit = MushafTypography.fontSizeFor(g.text.width / density, g.lineHeight / density)
            val size = MushafTypography.pageSizeSp(fit, scale)
            println(
                "عرض $widthDp · $label: مقاس ${size}sp، عرض المحتوى " +
                    "${maxOf(g.text.width / density, MushafTypography.requiredWidthDp(size))}dp " +
                    "(المتاح ${g.text.width / density}dp)",
            )
            pages.forEach { assertPageIsWhole(it, widthDp, heightDp, user = scale) }
        }
    }

    @Test
    @Config(qualifiers = "en-rUS-ldltr-w390dp-h844dp-xxhdpi")
    fun wordsReadRightToLeftEvenWhenTheSystemIsLeftToRight() {
        val page = pages.first { it.page == 1 }
        show(page)
        val firstLine = wordNodes().filter { ayahOf(it) == 1 }
        assertEquals(4, firstLine.size)
        assertTrue(firstLine.zipWithNext().all { (a, b) -> a.boundsInRoot.left >= b.boundsInRoot.right })
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-xxhdpi")
    fun noWordIsCutAtAnyUserSizeOnThreeHundredSixty() = assertAllSizes(360f, 780f)

    @Test
    @Config(qualifiers = "w390dp-h844dp-xxhdpi")
    fun noWordIsCutAtAnyUserSizeOnThreeHundredNinety() = assertAllSizes(390f, 844f)

    @Test
    @Config(qualifiers = "w428dp-h926dp-xxhdpi")
    fun noWordIsCutAtAnyUserSizeOnFourHundredTwentyEight() = assertAllSizes(428f, 926f)

    /** حجم خط النظام مكبّر ١٫٣: الصفحة ما تتكسرش بسببه. */
    @Test
    @Config(qualifiers = "w360dp-h780dp-xxhdpi")
    fun aLargerSystemFontDoesNotCutThePage() =
        pages.forEach { assertPageIsWhole(it, 360f, 780f, system = 1.3f) }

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
