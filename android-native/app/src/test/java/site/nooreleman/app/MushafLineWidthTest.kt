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
import site.nooreleman.app.ui.theme.NoorTypography

/**
 * مقاس خط المصحف: رقم واحد لكل الصفحات، محسوب من أوسع سطر في الـ٦٠٤ صفحة.
 *
 * الاختبار بيقيس بالخط الحقيقي (Amiri Quran) كل كلمة في المصحف، وبعدها:
 *  - يتأكد إن الرقم المخزّن في [MushafTypography.Metrics] مطابق للقياس.
 *  - يتأكد إن كل سطر في كل صفحة بيدخل الإطار عند ٣٦٠ و٣٩٠ و٤٢٨.
 *
 * لو الخط أو بيانات التخطيط اتغيّروا، الاختبار الأول بيفشل ويطبع الرقم
 * الجديد — مفيش رقم قديم بيفضل شغّال بالغلط.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class MushafLineWidthTest {

    private val density = 3f

    /** مقاس القياس المرجعي: كبير شوية عشان تقريب البكسل يبقى أصغر. */
    private val referenceSp = 40f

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

    /** عرض الكلمة بوحدة em: عرضها بالـdp ÷ مقاس الخط. */
    private val emCache = HashMap<String, Float>()

    private fun wordEm(word: String): Float = emCache.getOrPut(word) {
        val style = MushafTypography.wordStyle(referenceSp)
        val px = measurer.measure(word, style, maxLines = 1).size.width
        px / density / referenceSp
    }

    private fun lineEm(words: List<String>): Float = words.sumOf { wordEm(it).toDouble() }.toFloat()

    /** أعلى صندوق سطر بين كل كلمات المصحف، بوحدة em. */
    private val maxLineBoxEm: Float by lazy {
        val style = MushafTypography.wordStyle(referenceSp)
        var best = 0f
        for (page in pages) for (word in page.words) {
            val h = measurer.measure(word.text, style, maxLines = 1).size.height / density / referenceSp
            if (h > best) best = h
        }
        best
    }

    private data class Widest(val em: Float, val words: Int, val page: Int, val line: Int)

    private val pages by lazy {
        MushafTestData.allPages(ApplicationProvider.getApplicationContext())
    }

    private val widest: Widest by lazy {
        var best = Widest(0f, 0, 0, 0)
        for (page in pages) {
            for ((line, words) in page.lines) {
                val em = lineEm(words)
                if (em > best.em) best = Widest(em, words.size, page.page, line)
            }
        }
        best
    }

    /** عرض مساحة النص بالـdp على عرض شاشة معيّن. */
    private fun geometry(screenWidthDp: Float, heightDp: Float = 800f) =
        MushafGeometryCalc.compute(
            widthPx = screenWidthDp * density,
            heightPx = heightDp * density,
            density = density,
            playerBarVisible = true,
        )

    private fun textWidthDp(screenWidthDp: Float): Float = geometry(screenWidthDp).text.width / density

    private fun fontSizeAt(screenWidthDp: Float): Float {
        val g = geometry(screenWidthDp)
        return MushafTypography.fontSizeFor(g.text.width / density, g.lineHeight / density)
    }

    @Test
    fun theStoredWidestLineIsStillTheWidestLine() {
        val measured = widest
        val storedEm = MushafTypography.Metrics.widestLineEm
        val storedWords = MushafTypography.Metrics.widestLineWords
        println(
            "أوسع سطر مقاس: صفحة ${measured.page} سطر ${measured.line} — " +
                "${measured.words} كلمة، ${measured.em} em | " +
                "المخزّن: $storedWords كلمة، $storedEm em | كلمات مقاسة: ${emCache.size}",
        )
        assertTrue("أوسع سطر طلع بعرض صفر — القياس ما اشتغلش", measured.em > 0f)
        assertEquals(
            "أعلى صندوق سطر اتغيّر: القياس $maxLineBoxEm em والمخزّن ${MushafTypography.Metrics.lineBoxEm} em",
            maxLineBoxEm.toDouble(),
            MushafTypography.Metrics.lineBoxEm.toDouble(),
            0.01,
        )
        assertEquals(
            "عدد كلمات أوسع سطر اتغيّر: القياس ${measured.words} والمخزّن $storedWords",
            measured.words,
            storedWords,
        )
        assertEquals(
            "عرض أوسع سطر اتغيّر: القياس ${measured.em} em والمخزّن $storedEm em",
            measured.em.toDouble(),
            storedEm.toDouble(),
            measured.em * 0.005,
        )
    }

    @Test
    fun everyLineOnEveryPageFitsTheFrame() {
        val m = MushafTypography.Metrics
        for (width in widths) {
            val textWidth = textWidthDp(width)
            val size = fontSizeAt(width)
            var worstSlack = Float.MAX_VALUE
            var worstWhere = ""
            var lines = 0
            for (page in pages) {
                for ((line, words) in page.lines) {
                    lines += 1
                    val chrome = 2f * m.wordPadding.value * words.size +
                        m.minWordGap.value * (words.size - 1)
                    val required = lineEm(words) * size + chrome
                    val slack = textWidth - required
                    if (slack < worstSlack) {
                        worstSlack = slack
                        worstWhere = "صفحة ${page.page} سطر $line (${words.size} كلمة، ${required}dp)"
                    }
                    assertTrue(
                        "سطر ما بيدخلش الإطار عند $width: $worstWhere — العرض المتاح $textWidth",
                        slack >= 0f,
                    )
                }
            }
            println(
                "عرض $width: عرض النص ${textWidth}dp، مقاس الخط ${size}sp، " +
                    "أقل فايض ${worstSlack}dp في $worstWhere، سطور مقاسة $lines",
            )
            assertTrue("مقاس الخط عند $width طلع صفر", size > 0f)
        }
    }

    /**
     * حجم العيب المقاس قبل الإصلاح: مقاس ١٨sp الثابت كان بيخلي كام سطر
     * وكام صفحة يعدّوا الإطار. الرقم ده هو اللي بيبرّر المقاس المحسوب، ولو
     * حد رجّع ١٨sp ثابت تاني الاختبار ده هو اللي بيوريه الحجم.
     */
    @Test
    fun theOldFixedEighteenSpWouldClipLinesOnManyPages() {
        val m = MushafTypography.Metrics
        val oldSize = m.fontSize.value
        for (width in widths) {
            val textWidth = textWidthDp(width)
            var lines = 0
            val pagesHit = mutableSetOf<Int>()
            var worst = 0f
            var worstWhere = ""
            for (page in pages) {
                for ((line, words) in page.lines) {
                    val chrome = 2f * m.wordPadding.value * words.size +
                        m.minWordGap.value * (words.size - 1)
                    val required = lineEm(words) * oldSize + chrome
                    if (required > textWidth) {
                        lines += 1
                        pagesHit += page.page
                        if (required - textWidth > worst) {
                            worst = required - textWidth
                            worstWhere = "صفحة ${page.page} سطر $line (${required}dp)"
                        }
                    }
                }
            }
            println(
                "بمقاس ${oldSize}sp عند $width: $lines سطر في ${pagesHit.size} صفحة بيعدّوا الإطار، " +
                    "أسوأ زيادة ${worst}dp في $worstWhere",
            )
            assertTrue("المقاس القديم ما كانش بيقطع حاجة — القياس مش مظبوط", lines > 0)
        }
    }

    /**
     * التكبير ما بيقصّش: عند أي مقاس (الاتساع · ١٨sp · ٢٤sp) عرض المحتوى
     * بيبقى = عرض أوسع سطر عند المقاس ده، فكل سطر في الـ٦٠٤ صفحة بيدخل فيه.
     * ده الفحص الهندسي الكامل؛ الترسيم على عيّنة في `MushafTruncationTest`.
     */
    @Test
    fun everyLineFitsAtAnyUserSizeOnEveryPage() {
        val m = MushafTypography.Metrics
        for (width in widths) {
            val g = geometry(width)
            val textWidth = g.text.width / density
            val fit = MushafTypography.fontSizeFor(textWidth, g.lineHeight / density)
            val base = MushafTypography.defaultSizeSp(fit)
            val sizes = mapOf(
                "افتراضي" to MushafTypography.pageSizeSp(fit, 1f),
                "18sp" to MushafTypography.pageSizeSp(fit, 18f / base),
                "24sp" to MushafTypography.pageSizeSp(fit, 24f / base),
                "أقصى تكبير (١٫٦)" to MushafTypography.pageSizeSp(fit, 1.6f),
            )
            for ((label, size) in sizes) {
                val contentWidth = maxOf(textWidth, MushafTypography.requiredWidthDp(size))
                var worst = Float.MAX_VALUE
                var where = ""
                for (page in pages) for ((line, words) in page.lines) {
                    val chrome = 2f * m.wordPadding.value * words.size +
                        m.minWordGap.value * (words.size - 1)
                    val required = lineEm(words) * size + chrome
                    if (contentWidth - required < worst) {
                        worst = contentWidth - required
                        where = "صفحة ${page.page} سطر $line"
                    }
                    assertTrue(
                        "عرض $width · $label (${size}sp): سطر ما بيدخلش — $where يحتاج ${required}dp والمتاح $contentWidth",
                        required <= contentWidth + 0.01f,
                    )
                }
                println(
                    "عرض $width · $label: ${size}sp، عرض المحتوى ${contentWidth}dp " +
                        "(المتاح ${textWidth}dp)، أقل فايض ${worst}dp في $where",
                )
            }
        }
    }

    /**
     * المقاس الافتراضي: الاتساع، وإلا الحد المقروء — والتكبير ما ينزلش تحت
     * الاتساع أبدًا (بيزوّد سحب، مش قصّ).
     */
    @Test
    fun theDefaultSizeIsReadableAndScalingNeverGoesBelowTheFit() {
        val m = MushafTypography.Metrics
        val small = 12.07f
        assertEquals(
            "الاتساع تحت الحد المقروء لازم يبدأ من ${m.readableStartSp}sp",
            m.readableStartSp.toDouble(),
            MushafTypography.defaultSizeSp(small).toDouble(),
            0.001,
        )
        val big = 16.4f
        assertEquals(
            "الاتساع فوق الحد المقروء يفضل زي ما هو",
            big.toDouble(),
            MushafTypography.defaultSizeSp(big).toDouble(),
            0.001,
        )
        for (scale in listOf(1f, 1.15f, 1.3f, 1.6f)) {
            assertTrue(
                "التكبير $scale نزّل المقاس تحت الاتساع",
                MushafTypography.pageSizeSp(small, scale) >= small,
            )
        }
        assertEquals(
            "التكبير ١٫٦ لازم يوصل ٢٢٫٤sp من ١٤sp",
            22.4,
            MushafTypography.pageSizeSp(small, 1.6f).toDouble(),
            0.01,
        )
    }

    /**
     * ليه عمود الهامش بيعرض أرقام بدل أسماء الجزء والحزب.
     *
     * أطول كلمة في الأسماء بتتقاس هنا بالمقاس الحقيقي؛ لو عرضها أكبر من
     * العمود، الكلمة بتتلف حرف حرف — ونص متلفلف حرف حرف مش مقروء.
     */
    @Test
    fun theMarginShowsNumbersBecauseTheLongestNameWouldNotFit() {
        val label = NoorTypography.labelSmall
        val words = listOf("الجزء", "الحزب", "الأول", "العاشر", "والعاشر", "العشرون", "الثلاثون", "الستون")
        var widest = 0f
        var widestWord = ""
        for (word in words) {
            val px = measurer.measure(word, label, maxLines = 1).size.width
            val dp = px / density
            println("عمود الهامش: «$word» = ${dp}dp")
            if (dp > widest) {
                widest = dp
                widestWord = word
            }
        }
        val column = MushafTypography.Metrics.marginColumn.value
        println("أوسع كلمة «$widestWord» = ${widest}dp، وعرض العمود $column dp")
        val g = geometry(360f, 780f)
        val widenedColumn = kotlin.math.ceil(widest)
        val widenedFit = MushafTypography.fontSizeFor(
            g.text.width / density - (widenedColumn - column), g.lineHeight / density,
        )
        println("زيادة عرض العمود من $column إلى $widenedColumn dp تجعل مقاس الاتساع $widenedFit sp على 360dp")
        assertTrue(widenedFit < 14f)
        assertTrue(
            "أوسع كلمة «$widestWord» بقت تدخل العمود ($widest ≤ $column) — راجع قرار الأرقام",
            widest > column,
        )
    }

    @Test
    fun theFontSizeIsOneNumberForTheWholeMushaf() {
        // المقاس مش بيعتمد على الصفحة، بس بنتأكد إنه ما بيكبرش عن سقف التصميم
        // وما بينزلش تحت حد مقروء على أضيق شاشة.
        val sizes = widths.associateWith { fontSizeAt(it) }
        println("المقاس على العروض: $sizes | أعلى صندوق سطر: $maxLineBoxEm em")
        println("أعلى صندوق سطر عند كل مقاس: " + sizes.mapValues { it.value * maxLineBoxEm })
        assertTrue(
            "المقاس أكبر من سقف التصميم ${MushafTypography.Metrics.fontSize}",
            sizes.values.all { it <= MushafTypography.Metrics.fontSize.value + 0.001f },
        )
        val smallest = sizes[widths.min()] ?: 0f
        assertTrue("المقاس على ٣٦٠ بقى غير مقروء: $smallest sp", smallest >= 12f)
    }
}
