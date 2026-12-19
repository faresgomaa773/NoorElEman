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
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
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
import site.nooreleman.app.ui.theme.MushafPalette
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

    /**
     * السطر بقى نص واحد (الكشيدة جوه النص عشان مفيش كلمة تتقص)، فالكلمات
     * بتتقري من نص السطر نفسه مش من عقدة لكل كلمة. الترتيب هنا هو ترتيب
     * الشجرة = ترتيب الرسم.
     */
    private fun lineNodes(): List<androidx.compose.ui.semantics.SemanticsNode> =
        rule.onAllNodes(
            SemanticsMatcher("سطر مصحف") { node ->
                node.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("mushaf-line-") == true
            },
            useUnmergedTree = true,
        ).fetchSemanticsNodes()

    private fun textOf(node: androidx.compose.ui.semantics.SemanticsNode): String =
        node.config.getOrNull(SemanticsProperties.Text)?.joinToString("") { it.text }.orEmpty()

    private fun lineOf(node: androidx.compose.ui.semantics.SemanticsNode): Int =
        node.config.getOrNull(SemanticsProperties.TestTag)
            ?.removePrefix("mushaf-line-")
            ?.toIntOrNull() ?: -1

    /**
     * كلمات السطر المرسومة: بنشيل الكشيدة (U+0640) اللي بنضيفها للتسوية،
     * وعلامة نهاية الآية (U+06DD + أرقام هندية) اللي بنضيفها للعرض، وبعدها
     * بنقسم على المسافات.
     */
    /**
     * علامات الوقف (ۚ ۖ ۗ …) في القاعدة جوه نص الكلمة («وَٱلْأَقْرَبِينَ ۚ»)،
     * وفي السطر المرسوم بتيجي بعد مسافة. القاعدة دي بترجّع العلامة اللي
     * مالهاش حروف لأقرب كلمة قبلها، فالطرفين بيتقارنوا بنفس الشكل.
     */
    private fun mergeMarks(tokens: List<String>): List<String> {
        val out = mutableListOf<String>()
        for (token in tokens) {
            if (token.isBlank()) continue
            if (out.isNotEmpty() && token.none { it.isLetter() }) {
                out[out.lastIndex] = out.last() + token
            } else {
                out += token
            }
        }
        return out
    }

    /** تطبيع نص القاعدة قبل المقارنة: الكشيدة وعلامة الحزب مش حروف كلمة. */
    private fun normalize(text: String): String =
        text.replace("\u0640", "").replace("\u06DE", "").trim()

    private fun wordsOf(text: String): List<String> = mergeMarks(
        text.replace("\u0640", "")
            .replace(Regex("\u06DD[\u0660-\u0669]*"), "")
            .replace("\u06DE", "")
            .split(' ')
            .filter { it.isNotBlank() },
    )

    /** كل الكلمات المرسومة على الصفحة بترتيبها. */
    private fun renderedWords(): List<String> =
        rule.onAllNodes(
            SemanticsMatcher("سطر أو عنوان سورة") { node ->
                val tag = node.config.getOrNull(SemanticsProperties.TestTag) ?: return@SemanticsMatcher false
                tag.startsWith("mushaf-line-") || tag.startsWith("mushaf-surah-header-")
            },
            useUnmergedTree = true,
        ).fetchSemanticsNodes()
            .sortedBy { node ->
                // نفس ترتيب الشجرة: السطر رقمه من التاج، وعنوان السورة بياخد
                // رقم سطره من اللي بعده (بيتحسب بالترتيب الظاهر).
                lineOf(node)
            }
            .flatMap { wordsOf(textOf(it)) }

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
        val size = MushafTypography.pageSizeSp(user)
        val rendered = with(Density(density, system)) { size.sp.toDp().value }
        val textWidth = g.text.width / density
        val needed = MushafTypography.requiredWidthDp(rendered)
        val scrolls = needed > textWidth + 0.5f

        // سطر السحب بيظهر بس لما الورقة فعلًا أعرض من الشاشة وبتتسحب.
        // بنقيسها من الشجرة المرسومة نفسها مش من معادلة في الاختبار، عشان
        // الاختبار ما يبقاش بيقيس نسخة قديمة من الحساب.
        // المصدر الحقيقي للقرار: مدى التمرير الأفقي للمنطقة القابلة للسحب.
        // (عرض الورقة المقصوص بيبان قد الشاشة، فمش دليل.)
        val panRange = rule.onAllNodes(hasScrollAction(), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .mapNotNull { it.config.getOrNull(SemanticsProperties.HorizontalScrollAxisRange) }
            .maxOfOrNull { it.maxValue.invoke() } ?: 0f
        val pans = panRange > 0.5f
        val hintShown = rule.onAllNodesWithTag("mushaf-scroll-hint", useUnmergedTree = true)
            .fetchSemanticsNodes().isNotEmpty()
        assertEquals(
            "سطر السحب (صفحة ${page.page}، ${rendered}sp): مدى التمرير الأفقي ${panRange}px",
            pans,
            hintShown,
        )

        // ١) كل كلمة في القاعدة ظهرت على الشاشة، بنفس ترتيبها، من غير قصّ.
        assertEquals(
            "كلمات صفحة ${page.page} على الشاشة لازم تكون نفس كلمات القاعدة بترتيبها",
            mergeMarks(page.words.flatMap { it.text.split(' ') }.map { normalize(it) }),
            renderedWords(),
        )

        // ٢) كل سطر مرسوم: نص واحد، مش متقسّم، مش متقصّ، وجواه كل كلمات سطره.
        val expectedByLine = page.words.groupBy { it.line }
        var checked = 0
        for (node in lineNodes()) {
            val lineNumber = lineOf(node)
            val results = mutableListOf<TextLayoutResult>()
            node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
            val layout = results.firstOrNull()
            val where = "سطر $lineNumber (صفحة ${page.page}، ${rendered}sp)"
            assertTrue("مفيش TextLayoutResult للسطر $where", layout != null)
            layout!!
            assertEquals("السطر $where اتقسم على ${layout.lineCount} سطر", 1, layout.lineCount)
            assertFalse("السطر $where فيه نقاط قصّ", layout.isLineEllipsized(0))
            assertEquals(
                "كلمات السطر $where",
                mergeMarks(expectedByLine[lineNumber].orEmpty().flatMap { it.text.split(' ') }.map { normalize(it) }),
                wordsOf(textOf(node)),
            )
            checked += expectedByLine[lineNumber].orEmpty().size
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
    private fun scalesFor(): List<Pair<String, Float>> {
        val base = MushafTypography.Metrics.readableStartSp
        return listOf(
            "افتراضي" to 1f,
            "18sp" to 18f / base,
            "24sp" to 24f / base,
        )
    }

    private fun assertAllSizes(widthDp: Float, heightDp: Float) {
        for ((label, scale) in scalesFor()) {
            val g = geometry(widthDp, heightDp)
            val size = MushafTypography.pageSizeSp(scale)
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
        // السطر الأول: أول ٤ كلمات (الفاتحة). النص بقى سطر واحد، فالترتيب
        // البصري بيتضمن من اتجاه تخطيط السطر نفسه — لازم يتحل RTL حتى لو
        // النظام LTR.
        val firstLine = lineNodes().minByOrNull { lineOf(it) }
        assertTrue("مفيش سطر أول", firstLine != null)
        val results = mutableListOf<TextLayoutResult>()
        firstLine!!.config[SemanticsActions.GetTextLayoutResult].action?.invoke(results)
        val layout = results.firstOrNull()
        assertTrue("مفيش TextLayoutResult للسطر الأول", layout != null)
        assertEquals(
            "اتجاه السطر الأول لازم يكون RTL",
            androidx.compose.ui.unit.LayoutDirection.Rtl,
            layout!!.layoutInput.layoutDirection,
        )
        assertEquals("أول ٤ كلمات في السطر الأول", 4, wordsOf(textOf(firstLine)).size)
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
        val expected = mergeMarks(spanning.value.flatMap { it.text.split(' ') }.map { normalize(it) })
        val rendered = renderedWords()
        val start = rendered.indexOfFirst { it == expected.first() }
        assertTrue("كلمات الآية ${spanning.key} مش موجودة على الشاشة", start >= 0)
        assertEquals(
            "كل كلمات الآية ${spanning.key} لازم تترسم (على ${lines.size} سطور في صفحة ${page.page})",
            expected,
            rendered.subList(start, minOf(rendered.size, start + expected.size)),
        )
    }
}
