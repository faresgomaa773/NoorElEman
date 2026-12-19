package site.nooreleman.app

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextLayoutResult
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import site.nooreleman.app.data.TasbihCounter
import site.nooreleman.app.prayer.PrayerCities
import site.nooreleman.app.ui.home.HomeScreen
import site.nooreleman.app.ui.licenses.LicensesScreen
import site.nooreleman.app.ui.navigation.NoorBottomBar
import site.nooreleman.app.ui.navigation.NoorDestination
import site.nooreleman.app.ui.placeholder.PlaceholderScreen
import site.nooreleman.app.ui.prayer.PrayerScreen
import site.nooreleman.app.ui.prayer.PrayerUi
import site.nooreleman.app.ui.tasbih.TasbihCounterCard
import site.nooreleman.app.ui.theme.NoorColors
import site.nooreleman.app.ui.theme.NoorTheme
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * تدقيق قابل للقياس على الشاشات: مساحة كل هدف لمس، وأصغر حجم خط فعلي،
 * ونِسَب تباين ألوان الثيم — كله بأرقام مكتوبة في ملف، مش بانطباع عن لقطة.
 *
 * المخرجات: `ci-results/ux-audit/<screen>.tsv` و`contrast.tsv`.
 * كل اختبار شاشة هو بوابته بنفسه: بيفشل لو أي هدف لمس أصغر من 48dp أو أي نص
 * أصغر من 11sp، و[textContrastMeetsWcagAA] بوابتة التباين.
 *
 * حدود القياس (لازم تتقال مع أي رقم):
 *  - المساحة مقاسة من `boundsInRoot` في شجرة الدلالات (layout bounds)،
 *    وMaterial بيوسّع منطقة اللمس نفسها لـ48dp في بعض المكوّنات، فمكوّن
 *    مرسوم أصغر من 48dp مش شرط إنه مش بيتلمس — بس الشكل المرئي يفضل أصغر.
 *  - تباين النص فوق التدرجات (gradients) مش داخل الحساب: الأزواج هنا لون
 *    مسطّح على لون مسطّح بس.
 *  - العناصر اللي بره الشاشة المرسومة بترجع 0×0، وبتتعلّم `offscreen`
 *    وبتتستبعد من البوابة — مش عيب في الهدف نفسه.
 *  - الشاشات اللي محتاجة قاعدة بيانات (الفهرس، القراءة) مش هنا؛ محتاجة هارنس
 *    بيانات منفصل.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w411dp-h891dp-xxhdpi")
class UxAuditTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val density: Float get() = rule.activity.resources.displayMetrics.density
    private val outDir: File
        get() = File("../../ci-results/ux-audit").absoluteFile.apply { mkdirs() }

    // ---------- الشاشات ----------

    @Test
    fun home() = audit("home", scrollToTag = LAST_PILL) {
        HomeScreen(
            today = LocalDate.parse("2026-12-15"),
            now = Instant.parse("2026-12-15T10:07:42Z"),
            city = PrayerCities.byId("makkah")!!,
        )
    }

    /**
     * آخر حبّة لازم تنزل كاملة للشاشة بعد التمرير: البوابة بتقيس المقاس الحقيقي
     * والمقاس الظاهر، والاختبار ده يضمن إن اللي مقصوص بالسكرول بيتفتح كامل.
     */
    @Test
    fun homeScrollsTheLastPillFullyIntoView() {
        rule.setContent {
            NoorTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    HomeScreen(
                        today = LocalDate.parse("2026-12-15"),
                        now = Instant.parse("2026-12-15T10:07:42Z"),
                        city = PrayerCities.byId("makkah")!!,
                    )
                }
            }
        }
        rule.waitForIdle()
        rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasTestTag(LAST_PILL))
        rule.waitForIdle()

        val visible = rule.onNodeWithTag(LAST_PILL).fetchSemanticsNode().boundsInRoot
        val w = visible.width / density
        val h = visible.height / density
        println("آخر حبّة بعد التمرير: ${fmt(w)}x${fmt(h)}dp")
        assertTrue("آخر حبّة لازم تبان كاملة (>=48dp): ${fmt(w)}x${fmt(h)}dp", h >= 48f && w >= 48f)
        assertTrue(
            "آخر حبّة لازم تكون جوه الشاشة بالكامل: bottom=${fmt(visible.bottom / density)}",
            visible.bottom <= rule.onRoot().fetchSemanticsNode().size.height,
        )

        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val dir = File("../../ci-results").absoluteFile.apply { mkdirs() }
        File(dir, "home-bottom.png").outputStream().use {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    @Test
    // التراخيص ليست طويلة: من غير تمريرة تانية لآخر كارت، الروابط اللي تحت
    // الطيّة بتتحسب «مش قابلة للوصول» وهي بس مقصوصة بالسكرول.
    fun licenses() = audit("licenses", scrollToTag = "license-Adhan") { LicensesScreen() }

    @Test
    fun profile() = audit("profile") {
        PlaceholderScreen(
            tag = "screen-profile",
            title = "حسابي",
            description = "تسجيل الدخول ومزامنة الورد في الخطوة الجاية.",
        )
    }

    @Test
    fun prayer() = audit("prayer") {
        val city = PrayerCities.byId("makkah")!!
        val state = PrayerUi.state(city, CLOCK)!!
        PrayerScreen(state = state, selected = city, onSelectCity = {})
    }

    @Test
    fun tasbih() = audit("tasbih") {
        val prefs = rule.activity.getSharedPreferences("ux-audit", Context.MODE_PRIVATE)
        TasbihCounterCard(counter = TasbihCounter(prefs))
    }

    @Test
    fun bottomBar() = audit("bottom-bar") {
        NoorBottomBar(current = NoorDestination.Home, onSelect = {})
    }

    // ---------- بوابة التباين ----------

    @Test
    fun textContrastMeetsWcagAA() {
        val rows = StringBuilder("pair\tforeground\tbackground\tratio\tthreshold\tverdict\n")
        var failures = 0
        for (pair in CONTRAST_PAIRS + CONTRAST_INFO) {
            val r = contrast(pair.fg, pair.bg)
            val gated = pair in CONTRAST_PAIRS
            val ok = !gated || r >= pair.threshold
            if (!ok) failures++
            rows.append(
                "${pair.name}\t${hex(pair.fg)}\t${hex(pair.bg)}\t${String.format(Locale.ROOT, "%.2f", r)}\t" +
                    "${pair.threshold}\t${if (ok) "pass" else "FAIL"}\n",
            )
        }
        File(outDir, "contrast.tsv").writeText(rows.toString())
        assertTrue("أزواج ألوان نصية تحت حد WCAG AA: $failures من ${CONTRAST_PAIRS.size}", failures == 0)
    }

    // ---------- الهارنس ----------

    private class Row(
        val label: String,
        val w: Float,
        val h: Float,
        /** المقاس اللي المستخدم بيلمسه فعلًا (boundsInRoot، مقصوص عند حدود الشاشة). */
        val visibleW: Float,
        val visibleH: Float,
        val fontSizeSp: Float?,
        val target: Boolean,
        val text: String,
        /** صفر في الاتجاهين = العنصر خارج الشاشة المرسومة، مش هدف لمس بايظ. */
        val offscreen: Boolean = false,
    )

    private fun audit(
        screen: String,
        scrollToTag: String? = null,
        content: @Composable () -> Unit,
    ) {
        rule.setContent {
            NoorTheme {
                Surface(modifier = Modifier.fillMaxSize()) { content() }
            }
        }
        rule.waitForIdle()
        val topRows = collect(rule.onRoot().fetchSemanticsNode())

        // تمريرة تانية بعد التمرير لآخر المحتوى: العنصر اللي مقصوص فوق/تحت لازم
        // يبان كامل في واحدة من التمريرتين، وإلا يبقى مش قابل للوصول.
        // تمريرة لكل موضع في القايمة: عنصر في النص الطويل (زي كارت ترخيص في
        // وسط القايمة) مش بيبان كامل في أول الشاشة ولا في آخرها، فبدل ما نعدّي
        // عليه بنمرّ على كل العناصر ونجمع اللي بيبان في أي وضع تمرير.
        val scrolled = mutableListOf<Row>()
        if (scrollToTag != null) {
            val listNode = rule.onAllNodes(hasScrollAction()).onFirst()
            val count = listNode.fetchSemanticsNode().config
                .getOrNull(SemanticsProperties.CollectionInfo)?.rowCount ?: 0
            for (index in 0 until count) {
                runCatching {
                    listNode.performSemanticsAction(SemanticsActions.ScrollToIndex) { scrollTo -> scrollTo(index) }
                }
                rule.waitForIdle()
                scrolled += collect(rule.onRoot().fetchSemanticsNode())
            }
            if (count == 0) {
                listNode.performScrollToNode(hasTestTag(scrollToTag))
                rule.waitForIdle()
                scrolled += collect(rule.onRoot().fetchSemanticsNode())
            }
        }
        val rows = topRows + scrolled

        val tsv = StringBuilder("label\tkind\tw_dp\th_dp\tvisible_w\tvisible_h\tfont_sp\ttext\n")
        for (row in topRows) {
            val kind = when {
                row.offscreen -> "offscreen"
                row.target && row.text.isNotEmpty() -> "target+text"
                row.target -> "target"
                row.text.isNotEmpty() -> "text"
                else -> "container"
            }
            tsv.append(
                "${row.label}\t$kind\t${fmt(row.w)}\t${fmt(row.h)}\t${fmt(row.visibleW)}\t" +
                    "${fmt(row.visibleH)}\t${row.fontSizeSp?.let { fmt(it) } ?: ""}\t" +
                    "${row.text.replace('\t', ' ')}\n",
            )
        }
        File(outDir, "$screen.tsv").writeText(tsv.toString())

        val targets = rows.filter { it.target }
        // بوابة ١: المقاس الحقيقي للعقدة ≥ ٤٨ (هدف لمس صغير فعلًا).
        val small = targets.filter { it.w < 48f || it.h < 48f }
        // بوابة ٢: كل هدف لازم يبان كامل (٤٨dp ظاهرة على الأقل) في تمريرة من
        // الاتنين — فالمقصوص بالسكرول لازم يكون قابل للوصول كامل، ومش بنرخّي.
        val visibleTargets = targets
            .filter { !it.offscreen && minOf(it.visibleW, it.visibleH) >= 48f }
            .map { it.label }
            .toSet()
        val unreachable = targets.filter { it.label !in visibleTargets }.distinctBy { it.label }
        val smallestTarget = targets.minOfOrNull { min(it.w, it.h) } ?: 0f
        val fontSizes = rows.filterNot { it.offscreen }.mapNotNull { it.fontSizeSp }
        val minFont = fontSizes.minOrNull()
        val below12 = fontSizes.count { it < 12f }
        val tiny = rows.filterNot { it.offscreen }.filter { it.fontSizeSp != null && it.fontSizeSp < 11f }

        File(outDir, "$screen-gate.tsv").writeText(
            buildString {
                append("screen\ttargets\tbelow48\tunreachable\tmin_target_dp\tmin_font_sp\tbelow12sp\n")
                append(
                    "$screen\t${targets.size}\t${small.size}\t${unreachable.size}\t${fmt(smallestTarget)}\t" +
                        "${minFont?.let { fmt(it) } ?: ""}\t$below12\n",
                )
                for (row in small) append("SMALL\t${row.label}\t${fmt(row.w)}x${fmt(row.h)}dp\n")
                for (row in unreachable) {
                    append("UNREACHABLE\t${row.label}\t${fmt(row.visibleW)}x${fmt(row.visibleH)}dp\n")
                }
                for (row in tiny) append("TINY\t${row.label}\t${fmt(row.fontSizeSp!!)}sp\t${row.text.take(30)}\n")
            },
        )

        assertTrue(
            "$screen: أهداف لمس مقاسها الحقيقي أصغر من 48dp (${small.size}): " +
                small.joinToString { "${it.label} ${fmt(it.w)}x${fmt(it.h)}dp" },
            small.isEmpty(),
        )
        assertTrue(
            "$screen: أهداف مش بتبان كاملة في أي وضع تمرير (${unreachable.size}): " +
                unreachable.joinToString { "${it.label} ${fmt(it.visibleW)}x${fmt(it.visibleH)}dp" },
            unreachable.isEmpty(),
        )
        assertTrue(
            "$screen: نص أصغر من 11sp (${tiny.size}): " +
                tiny.joinToString { "${it.label} ${fmt(it.fontSizeSp!!)}sp" },
            tiny.isEmpty(),
        )
    }

    private fun collect(root: SemanticsNode): List<Row> {
        val rows = mutableListOf<Row>()
        fun walk(node: SemanticsNode) {
            val config = node.config
            val text = config.getOrNull(SemanticsProperties.Text)
                ?.joinToString(" | ") { it.text }
                .orEmpty()
            val target = config.getOrNull(SemanticsActions.OnClick) != null ||
                config.getOrNull(SemanticsActions.OnLongClick) != null ||
                config.getOrNull(SemanticsProperties.ToggleableState) != null
            val layouts = mutableListOf<TextLayoutResult>()
            config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts)
            val fontSp = layouts.firstOrNull()?.layoutInput?.style?.fontSize?.value
            // المقاس الحقيقي للعقدة (node.size) مش boundsInRoot: المقاس المقصوص
            // بيقل لما جزء من العنصر يطلع بره الشاشة، وكان بيخلي البوابة تفشل
            // لمجرد إن المحتوى أطول من الشاشة — وده مش عيب هدف لمس.
            val bounds = node.boundsInRoot
            val rawW = node.size.width / density
            val rawH = node.size.height / density
            if (target || text.isNotEmpty()) {
                val label = config.getOrNull(SemanticsProperties.TestTag)
                    ?: config.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull()
                    ?: text.take(28)
                rows.add(
                    Row(
                        label = label.ifEmpty { "(بلا وسم)" },
                        w = rawW,
                        h = rawH,
                        visibleW = bounds.width / density,
                        visibleH = bounds.height / density,
                        fontSizeSp = fontSp,
                        target = target,
                        text = text,
                        offscreen = bounds.width <= 0f || bounds.height <= 0f,
                    ),
                )
            }
            node.children.forEach(::walk)
        }
        walk(root)
        return rows
    }

    private class Pair(val name: String, val fg: Color, val bg: Color, val threshold: Double)

    private fun contrast(fg: Color, bg: Color): Double {
        val a = luminance(fg)
        val b = luminance(bg)
        return (max(a, b) + 0.05) / (min(a, b) + 0.05)
    }

    private fun luminance(c: Color): Double {
        fun channel(v: Float): Double {
            val s = v.toDouble()
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)
    }

    private fun hex(c: Color): String =
        String.format(
            Locale.ROOT,
            "#%02X%02X%02X",
            (c.red * 255).toInt(),
            (c.green * 255).toInt(),
            (c.blue * 255).toInt(),
        )

    private fun fmt(v: Float): String = String.format(Locale.ROOT, "%.1f", v)

    private companion object {
        /** آخر حبّة في قائمة الاختصارات — آخر عنصر قابل للمس في الرئيسية. */
        // التصميم الجديد بيسمّي الحبّة بمسارها بس (home-pill-<route>) بدل
        // route+label. المفضلة لسه آخر حبّة ولسه بتروح لنفس الشاشة.
        const val LAST_PILL = "home-pill-bookmarks"

        val CLOCK: Instant = Instant.parse("2026-12-15T10:07:42Z")

        /** 4.5 لنص عادي، 3.0 لنص كبير (≥18.66sp عريض أو ≥24sp). */
        val CONTRAST_PAIRS = listOf(
            Pair("Ink على Background", NoorColors.Ink, NoorColors.Background, 4.5),
            Pair("Ink على Surface", NoorColors.Ink, NoorColors.Surface, 4.5),
            Pair("Ink على SurfaceMuted", NoorColors.Ink, NoorColors.SurfaceMuted, 4.5),
            Pair("InkSoft على Surface", NoorColors.InkSoft, NoorColors.Surface, 4.5),
            Pair("InkSoft على Background", NoorColors.InkSoft, NoorColors.Background, 4.5),
            Pair("InkMuted على Surface", NoorColors.InkMuted, NoorColors.Surface, 4.5),
            Pair("InkMuted على Background", NoorColors.InkMuted, NoorColors.Background, 4.5),
            Pair("InkMuted على SurfaceMuted", NoorColors.InkMuted, NoorColors.SurfaceMuted, 4.5),
            Pair("PrimaryForeground على Emerald500", NoorColors.PrimaryForeground, NoorColors.Emerald500, 4.5),
            Pair("AccentOnEmerald على Emerald500", NoorColors.AccentOnEmerald, NoorColors.Emerald500, 4.5),
            Pair("Emerald500 على Surface", NoorColors.Emerald500, NoorColors.Surface, 4.5),
            Pair("Emerald600 على Emerald50", NoorColors.Emerald600, NoorColors.Emerald50, 4.5),
            Pair("Gold700 على Gold50", NoorColors.Gold700, NoorColors.Gold50, 4.5),
            Pair("Gold700 على Surface", NoorColors.Gold700, NoorColors.Surface, 4.5),
            Pair("AccentInk على Gold50", NoorColors.AccentInk, NoorColors.Gold50, 4.5),
            Pair("Error على Surface", NoorColors.Error, NoorColors.Surface, 4.5),
        )

        /**
         * مقاسة وبتتكتب في التقرير، بس مش بوابة: خط الشعرة حوالين البطاقة ديكوري،
         * وWCAG 1.4.11 بيسري على حدود المكوّنات اللي بلاها مش معروف مكانها، مش على أي خط.
         */
        val CONTRAST_INFO = listOf(
            Pair("Border على Surface (ديكوري)", NoorColors.Border, NoorColors.Surface, 1.0),
        )
    }
}
