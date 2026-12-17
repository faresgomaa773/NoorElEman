package site.nooreleman.app.ui.mushaf

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import site.nooreleman.app.ui.theme.NoorColors
import site.nooreleman.app.ui.theme.arabicDigits
import site.nooreleman.app.data.QuranDatabase

/** بالِت صفحة المصحف: نهار وليل. الوضع الليلي متصمّم مش معكوس. */
data class MushafPalette(
    val canvas: Color,
    val page: Color,
    val ink: Color,
    val inkSoft: Color,
    val gold: Color,
    val frame: Color,
    val band: Color,
    val rosetteFill: Color,
    val highlight: Color,
) {
    companion object {
        val Light = MushafPalette(
            canvas = NoorColors.Background,
            page = NoorColors.Surface,
            ink = NoorColors.Ink,
            inkSoft = NoorColors.InkSoft,
            gold = Color(0xFFB08D3F),
            frame = Color(0xFF8C6F32),
            band = Color(0xFFF7F1E4),
            rosetteFill = Color(0xFFFCF8ED),
            highlight = Color(0xFFF8F0D8),
        )

        /** غامق مخضر مش أسود، ونص كريمي مش أبيض، وذهب مطفي عشان ما يلمعش. */
        val Dark = MushafPalette(
            canvas = Color(0xFF0B1411),
            page = Color(0xFF13221C),
            ink = Color(0xFFE9E2D2),
            inkSoft = Color(0xFFA9A292),
            gold = Color(0xFFA98A3E),
            frame = Color(0xFF6E5A2A),
            band = Color(0xFF182A22),
            rosetteFill = Color(0xFF1B2C24),
            highlight = Color(0xFF1F3329),
        )
    }
}

/** كلمة في الصفحة جاهزة للعرض: نصّها من قاعدتنا، ومكانها من جدول التخطيط. */
data class PageWord(
    val text: String,
    val surah: Int,
    val ayah: Int,
    val line: Int,
    val position: Int,
    /** آخر كلمة في الآية: بعدها بتتحط وردة رقم الآية. */
    val isAyahEnd: Boolean = false,
) {
    val isOpeningBasmala: Boolean get() = position == 0
}

internal fun QuranDatabase.pageWords(page: Int): List<PageWord> = wordsOnPage(page).map {
    PageWord(it.word, it.surah, it.ayah, it.line, it.position, it.isAyahEnd)
}

/**
 * صفحة المصحف المدني: إطار مزدوج، شريط سورة، ١٥ سطر، رقم كل آية في دايرة،
 * عمود هامش للجزء والحزب، وفوتر برقم الصفحة.
 *
 * المسافات كلها من [MushafGeometryCalc] — نفس الدالة اللي بيختبرها الاختبار،
 * فالصورة والقياس من مصدر واحد.
 */
@Composable
fun MushafPage(
    page: Int,
    surahName: String,
    juzNumber: Int,
    hizbNumber: Int?,
    words: List<PageWord>,
    playingAyah: Int?,
    palette: MushafPalette,
    onAyahTap: ((Int) -> Unit)?,
    modifier: Modifier = Modifier,
    playerBar: (@Composable () -> Unit)? = null,
    /**
     * تكبير المستخدم من تحكم حجم الخط في التطبيق (١٫٠ = الحجم الافتراضي).
     * التكبير بيوسّع الصفحة وتتسحب أفقيًا — ما بيقصّش كلمة.
     */
    userFontScale: Float = 1f,
    /**
     * اسم أي سورة برقمها — للصفحات اللي فيها أكتر من سورة (٥٤ صفحة).
     * الافتراضي بيرجع اسم شريط الصفحة، فالسلوك القديم ما بيتغيّرش.
     */
    surahNameOf: (Int) -> String = { surahName },
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas)
            .testTag("mushaf-page"),
        contentAlignment = AbsoluteAlignment.TopLeft,
    ) {
        val densityObject = LocalDensity.current
        val density = densityObject.density
        val metrics = MushafTypography.Metrics
        val measurer = rememberTextMeasurer()
        val viewportWidth = maxWidth.value
        val viewportHeight = (maxHeight.value - if (playerBar != null) metrics.playerBarHeight.value else 0f)
            .coerceAtLeast(1f)
        fun geometry(width: Float, height: Float) = MushafGeometryCalc.compute(
            widthPx = width * density, heightPx = height * density, density = density, playerBarVisible = false,
        )
        val viewport = geometry(viewportWidth, viewportHeight)
        val textWidthDp = viewport.text.width / density
        // صفوف الصفحة: سطور كلمات، وأشرطة سور تبدأ في وسط الصفحة. السطر الفاضي
        // اللي هو عنوان أول سورة مش بيتحجز، لأن شريط الصفحة فوق بيقول اسمها.
        val rows = remember(words) {
            mushafPageRows(words, words.firstOrNull()?.surah ?: 0)
        }
        val rowCount = rows.size.coerceAtLeast(1)
        // السطور بتتقسم على ارتفاع النص كله، مش بارتفاع ثابت ٤٠dp — عشان
        // الصفحة تملا الإطار زي المطبوع ومايفضلش فراغ تحت.
        val lineHeightDp = viewport.availableLineHeight / density
        // المقاس من مقاس الشاشة: أكبر حجم يدخل الـ١٥ سطر في العرض **والطول**
        // مع بعض، بحد أدنى ١٣٫٥sp (اللي بيدخل على ٣٦٠) وبحد أقصى ١٨sp.
        val fittedSp = minOf(
            MushafTypography.fontSizeFor(textWidthDp, lineHeightDp),
            // احتياطي بعرض الوردة: أوسع سطر لازم يدخل ومعاه وردة رقم آية لو كان
            // هو نفسه آخر سطر في الآية.
            MushafTypography.fontSizeFor(textWidthDp - MushafTypography.Metrics.rosetteSize.value, lineHeightDp),
        ).coerceIn(MushafTypography.Metrics.minPageSizeSp, MushafTypography.Metrics.maxPageSizeSp)
        val fontSizeSp = fittedSp * userFontScale.coerceAtLeast(1f)
        val renderedSizeDp = with(densityObject) { fontSizeSp.sp.toDp().value }
        val rowHeightDp = maxOf(lineHeightDp * MushafLineBreaker.LINES_PER_PAGE / rowCount, MushafTypography.lineBoxDp(renderedSizeDp))
        val paperWidth = viewportWidth + (MushafTypography.requiredWidthDp(renderedSizeDp) - textWidthDp)
            .coerceAtLeast(0f)
        val paperHeight = viewportHeight +
            (rowHeightDp * rowCount - viewport.text.height / density).coerceAtLeast(0f)
        val geometry = geometry(paperWidth, paperHeight)
        val scrollsHorizontally = paperWidth > viewportWidth + 0.5f

        // A single scroll surface for both frame and text. There is no clipped
        // text window inside a fixed frame, even when the page is zoomed in.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            val horizontal = rememberScrollState()
            val vertical = rememberScrollState()
            LaunchedEffect(page) {
                horizontal.scrollTo(0)
                vertical.scrollTo(0)
            }
            Box(
                modifier = Modifier.width(viewportWidth.dp).height(viewportHeight.dp)
                    .horizontalScroll(horizontal).verticalScroll(vertical)
                    .testTag("mushaf-viewport"),
                contentAlignment = AbsoluteAlignment.TopLeft,
            ) {
                Box(
                    modifier = Modifier.width(paperWidth.dp).height(paperHeight.dp).testTag("mushaf-paper"),
                    contentAlignment = AbsoluteAlignment.TopLeft,
                ) {
                    // الإطار المزدوج: خط خارجي وخيط داخلي.
                    Box(
                        modifier = Modifier
                            .absoluteOffset(
                                x = (geometry.frame.left / density).dp,
                                y = (geometry.frame.top / density).dp,
                            )
                            .width((geometry.frame.width / density).dp)
                            .height((geometry.frame.height / density).dp)
                            .border(metrics.frameStroke, palette.frame, RoundedCornerShape(4.dp))
                            .testTag("mushaf-frame"),
                    )
                    Box(
                        modifier = Modifier
                            .absoluteOffset(
                                x = ((geometry.frame.left + metrics.frameStroke.toPx(density) + metrics.frameGap.toPx(density)) / density).dp,
                                y = ((geometry.frame.top + metrics.frameStroke.toPx(density) + metrics.frameGap.toPx(density)) / density).dp,
                            )
                            .width(((geometry.frame.width - 2 * (metrics.frameStroke.toPx(density) + metrics.frameGap.toPx(density))) / density).dp)
                            .height(((geometry.frame.height - 2 * (metrics.frameStroke.toPx(density) + metrics.frameGap.toPx(density))) / density).dp)
                            .border(0.5.dp, palette.gold.copy(alpha = 0.5f), RoundedCornerShape(2.dp)),
                    )

                    // شريط السورة المسطّح.
                    Column(
                        modifier = Modifier
                            .absoluteOffset(
                                x = (geometry.text.left / density).dp,
                                y = (geometry.margin.top / density).dp,
                            )
                            .width((geometry.text.width / density).dp)
                            .height(metrics.bandHeight)
                            .testTag("mushaf-band"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "سُورَةُ $surahName",
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MushafTypography.family),
                            color = palette.ink,
                        )
                    }

                    Column(
                        modifier = Modifier
                            .absoluteOffset(x = (geometry.text.left / density).dp, y = (geometry.text.top / density).dp)
                            .width((geometry.text.width / density).dp)
                            .testTag("mushaf-lines"),
                    ) {
                        rows.forEachIndexed { index, row ->
                            when (row) {
                                is MushafRow.SurahHeader -> Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(rowHeightDp.dp)
                                        .testTag("mushaf-surah-header-${row.surah}"),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "سُورَةُ ${surahNameOf(row.surah)}",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = MushafTypography.family,
                                        ),
                                        color = palette.ink,
                                        maxLines = 1,
                                    )
                                }

                                is MushafRow.Words -> {
                                    val basmala = row.words.singleOrNull()?.isOpeningBasmala == true
                                    // آخر سطر في السورة أو في الصفحة بيتوسّط زي المطبوع،
                                    // مش بيتشدّ لآخر العرض.
                                    val lastOfSurah = index == rows.lastIndex || rows[index + 1] is MushafRow.SurahHeader
                                    val centred = basmala || lastOfSurah
                                    // الضبط بالكشيدة: نقص عرض السطر بيتوزّع حروف كشيدة
                                    // جوه الكلمات. الباقي بعد الكشيدة بيتوزّع مسافات بحد
                                    // أقصى صغير ([MAX_WORD_GAP_DP]).
                                    val justified = remember(row.line, fontSizeSp, textWidthDp) {
                                        if (centred) {
                                            JustifiedLine(row.words.map { it.text }, 0f, Arrangement.Center)
                                        } else {
                                            justifyRow(row.words, fontSizeSp, textWidthDp, measurer, density)
                                        }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(rowHeightDp.dp)
                                            .testTag("mushaf-line-${row.line}"),
                                        horizontalArrangement = justified.arrangement,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        row.words.forEachIndexed { wordIndex, word ->
                                            // الكلمة ووردة رقمها مجموعة واحدة، عشان الوردة
                                            // تفضل ملا زقة لآخر كلمة في الآية وما تتقذفش للطرف التاني.
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                WordBox(
                                                    word = word.copy(text = justified.texts[wordIndex]),
                                                    palette = palette,
                                                    fontSizeSp = fontSizeSp,
                                                    highlighted = !word.isOpeningBasmala && playingAyah != null && word.ayah == playingAyah,
                                                    onTap = onAyahTap?.let { callback -> { callback(word.ayah) } },
                                                )
                                                // وردة رقم الآية بعد آخر كلمة في الآية، من نفس بيانات
                                                // page_lines: آخر كلمة = position يساوي عدد كلمات الآية.
                                                if (word.isAyahEnd) {
                                                    // مسافة صغيرة بين الكلمة والوردة، عشان علامات
                                                    // التشكيل اللي بتطلع بره صندوق الكلمة ما تتغطّاش.
                                                    AyahRosette(
                                                        number = word.ayah.toString(),
                                                        palette = palette,
                                                        modifier = Modifier.padding(start = 3.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Keep the medallions in the title band so the body is centered.
                    Row(
                        modifier = Modifier
                            .absoluteOffset(
                                x = (geometry.margin.left / density).dp,
                                y = (geometry.margin.top / density).dp,
                            )
                            .width((geometry.margin.width / density).dp)
                            .height(metrics.bandHeight)
                            .testTag("mushaf-margin"),
                        horizontalArrangement = Arrangement.spacedBy(metrics.marginGap / 2),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MarginMedallion(juzNumber, "الجزء", palette, "mushaf-margin-juz")
                        if (hizbNumber != null) MarginMedallion(hizbNumber, "الحزب", palette, "mushaf-margin-hizb")
                    }

                    // الفوتر: رقم الصفحة.
                    Row(
                        modifier = Modifier
                            .absoluteOffset(
                                x = (geometry.footer.left / density).dp,
                                y = (geometry.footer.top / density).dp,
                            )
                            .width((geometry.footer.width / density).dp)
                            .height(metrics.footerHeight)
                            .testTag("mushaf-footer"),
                        horizontalArrangement = if (scrollsHorizontally) Arrangement.SpaceBetween else Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // سطر صغير مرة واحدة: لما الخط يتكبّر عن عرض الشاشة الصفحة بتتسحب
                        // أفقيًا، مش بتتقص.
                        if (scrollsHorizontally) {
                            Text(
                                text = "اسحب الصفحة أفقيًا",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.inkSoft,
                                maxLines = 1,
                                modifier = Modifier.testTag("mushaf-scroll-hint"),
                            )
                        }
                        Text(
                            // رقم الصفحة لوحده في نص الفوتر، من غير كلمة «صفحة»
                            // ومن غير كبسولة — زي المصحف المطبوع.
                            text = arabicDigits(page.toString()),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.inkSoft,
                            modifier = Modifier.testTag("mushaf-page-number-$page"),
                        )
                    }

                }
            }
        }

        if (playerBar != null) {
            Box(modifier = Modifier.align(Alignment.BottomCenter).testTag("mushaf-player")) {
                playerBar()
            }
        }
    }
}

/** سطر بعد الضبط: نصوص الكلمات، والفراغ بينها، وترتيب الـRow. */
private data class JustifiedLine(
    val texts: List<String>,
    val gapDp: Float,
    val arrangement: Arrangement.Horizontal,
)

/** أقصى فراغ مسموح بين كلمتين بعد الكشيدة — الباقي بيفضل فاضي ومش بيتشد. */
private const val MaxWordGapDp = 4f

/**
 * ضبط سطر واحد: قياس الكلمات بالخط الحقيقي، توزيع النقص كشيدة، والباقي
 * مسافات بحد أقصى [MaxWordGapDp]. القياس والرسم من نفس الستايل.
 */
private fun justifyRow(
    words: List<PageWord>,
    fontSizeSp: Float,
    textWidthDp: Float,
    measurer: androidx.compose.ui.text.TextMeasurer,
    density: Float,
): JustifiedLine {
    val style = MushafTypography.wordStyle(fontSizeSp)
    fun widthDp(text: String): Float = measurer.measure(text, style, maxLines = 1).size.width / density
    val padding = 2f * MushafTypography.Metrics.wordPadding.value
    val rosette = if (words.lastOrNull()?.isAyahEnd == true) MushafTypography.Metrics.rosetteSize.value else 0f
    val natural = words.sumOf { (widthDp(it.text) + padding).toDouble() }.toFloat() + rosette
    val kashidaWidth = widthDp(MushafKashida.TATWEEL.toString())
    val stretched = MushafKashida.justifyLine(words.map { it.text }, natural, textWidthDp, kashidaWidth)
    val added = stretched.sumOf { text -> text.count { it == MushafKashida.TATWEEL } }
    val stretchedWidth = natural + added * kashidaWidth
    val gap = if (words.size > 1) {
        ((textWidthDp - stretchedWidth) / (words.size - 1)).coerceIn(0f, MaxWordGapDp)
    } else {
        0f
    }
    return JustifiedLine(
        texts = stretched,
        gapDp = gap,
        arrangement = if (gap > 0f) Arrangement.spacedBy(gap.dp) else Arrangement.Start,
    )
}

@Composable
private fun WordBox(
    word: PageWord,
    palette: MushafPalette,
    fontSizeSp: Float,
    highlighted: Boolean,
    onTap: (() -> Unit)?,
) {
    val action = if (word.isOpeningBasmala || onTap == null) Modifier
    else Modifier.clickable(onClickLabel = "الآية ${word.ayah}", onClick = onTap)
    Text(
        text = word.text,
        // نفس الدالة اللي بتقيس عرض السطر — اللي بيترسم هو اللي بيتقاس.
        style = MushafTypography.wordStyle(fontSizeSp),
        color = palette.ink,
        modifier = Modifier
            .background(if (highlighted) palette.highlight else Color.Transparent, RoundedCornerShape(4.dp))
            .then(action)
            .padding(horizontal = MushafTypography.Metrics.wordPadding)
            .testTag("mushaf-word-${word.ayah}"),
    )
}

/** رقم الجزء/الحزب في ميدالية صغيرة في عمود الهامش — سطر واحد دايمًا. */
@Composable
private fun MarginMedallion(number: Int, label: String, palette: MushafPalette, tag: String) {
    val digits = arabicDigits(number.toString())
    val fontSize = with(LocalDensity.current) { 9.dp.toSp() }
    Box(
        modifier = Modifier
            .size(MushafTypography.Metrics.marginMedallion)
            .border(0.5.dp, palette.gold.copy(alpha = 0.6f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = digits,
            modifier = Modifier.testTag(tag).semantics { contentDescription = "$label $digits" },
            fontSize = fontSize,
            color = palette.inkSoft,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** رقم الآية في دايرة ذهبية — بيتحط بعد آخر كلمة في الآية. */
@Composable
fun AyahRosette(number: String, palette: MushafPalette, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(MushafTypography.Metrics.rosetteSize)
            .clip(CircleShape)
            .background(palette.rosetteFill)
            .border(1.dp, palette.gold, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(arabicDigits(number), fontSize = 9.sp, color = palette.gold)
    }
}

private fun androidx.compose.ui.unit.Dp.toPx(density: Float): Float = value * density
