package site.nooreleman.app.ui.mushaf

import site.nooreleman.app.ui.theme.illuminatedBand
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
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import site.nooreleman.app.ui.theme.MushafPalette
import site.nooreleman.app.ui.theme.NoorColors
import site.nooreleman.app.ui.theme.arabicDigits
import site.nooreleman.app.data.QuranDatabase

/** بالِت صفحة المصحف (نهار/ليل) بقى في `ui/theme/Mushaf.kt` مولّد من design/tokens.json. */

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
    fitSheet: Boolean = false,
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
        val textHeightDp = viewport.text.height / density
        // حجم الخط بيتحدد من أوسع سطر في **الصفحة دي** مش من أوسع سطر في المصحف:
        // صفحة الفاتحة سطورها قصيرة فبتاخد خط أكبر، وصفحة ٥٠ بتاخد خط أصغر.
        val reference = 20f
        val referenceStyle = remember { MushafTypography.lineStyle(reference) }
        val widestRowText = remember(rows) {
            rows.filterIsInstance<MushafRow.Words>()
                .maxByOrNull { row ->
                    val plain = MushafLineText.build(row.words, IntArray(row.words.size)).text
                    measurer.measure(plain, referenceStyle, maxLines = 1).size.width
                }
                ?.let { row -> MushafLineText.build(row.words, IntArray(row.words.size)).text }
                .orEmpty()
        }
        val widestLineEm = remember(widestRowText) {
            if (widestRowText.isEmpty()) {
                0f
            } else {
                measurer.measure(widestRowText, referenceStyle, maxLines = 1).size.width / density / reference
            }
        }
        val fittedSp = MushafTypography.pageSizeFor(widestLineEm, textWidthDp)
        val rowBudget = kotlin.math.floor(viewport.text.height / rowCount) / density
        // Measure the complete run using the actual body face and system density.
        // Fold a long line into the sheet by sizing the text, never by omitting words.
        val lineBox = remember(widestRowText, measurer) {
            measurer.measure(widestRowText, referenceStyle, maxLines = 1).size.height / density / reference
        }
        val widthLimit = (textWidthDp - metrics.widthRoundingReserve.value) / widestLineEm.coerceAtLeast(1f)
        val fontSizeSp = if (fitSheet) minOf(fittedSp, widthLimit, (rowBudget - 1f) / lineBox.coerceAtLeast(1f))
            .coerceAtLeast(1f)
            else fittedSp * userFontScale.coerceAtLeast(1f)
        // التباعد = ارتفاع النص ÷ عدد السطور، بنسبة محصورة بين 1.6 و4.5 من حجم الخط.
        val rowHeightDp = MushafTypography.rowHeightFor(textHeightDp, rowCount, fontSizeSp)
            .coerceAtMost(if (fitSheet) rowBudget else Float.MAX_VALUE)
        val renderedSizeDp = with(densityObject) { fontSizeSp.sp.toDp().value }
        // عرض الورقة من أوسع سطر **في الصفحة دي**، مش من أوسع سطر في المصحف:
        // صفحة ١ بخط ٢٨sp سطورها بتدخل، فمفيش تمرير أفقي ولا رسالة سحب.
        val pageWidestDp = if (widestRowText.isEmpty()) {
            0f
        } else {
            measurer.measure(
                widestRowText,
                MushafTypography.lineStyle(renderedSizeDp),
                maxLines = 1,
            ).size.width / density + 2f
        }
        val paperWidth = viewportWidth + (pageWidestDp - textWidthDp).coerceAtLeast(0f)
        val paperHeight = if (userFontScale > 1f) {
            viewportHeight + (kotlin.math.ceil(rowHeightDp * density) * rowCount / density - textHeightDp).coerceAtLeast(0f)
        } else viewportHeight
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
                            .illuminatedBand(palette)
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
                                        .illuminatedBand(palette)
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
                                    // آخر سطر في السورة أو في الصفحة بيتوسّط زي المطبوع.
                                    val lastOfSurah = index < rows.lastIndex && rows[index + 1] is MushafRow.SurahHeader
                                    val centred = basmala || lastOfSurah
                                    // `page` جوه المفتاح: من غيرها السطر رقم ١ في الصفحة
                                    // الجديدة بيعيد استخدام السطر المحسوب للصفحة القديمة
                                    // (نفس رقم السطر ونفس المقاس)، فالتقليب كان ممكن
                                    // يعرض نص الصفحة اللي قبلها.
                                    val built = remember(page, row.line, fontSizeSp, textWidthDp, centred) {
                                        buildJustifiedLine(row.words, fontSizeSp, textWidthDp, measurer, density, centred)
                                    }
                                    LineText(
                                        built = built,
                                        palette = palette,
                                        fontSizeSp = fontSizeSp,
                                        playingAyah = playingAyah,
                                        onAyahTap = onAyahTap,
                                        centred = centred,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(rowHeightDp.dp)
                                            .testTag("mushaf-line-${row.line}"),
                                    )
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

/** أقصى كشيدة في الكلمة الواحدة — مد من غير ما الكلمة تبان مبالغة. */
private const val MaxKashidaPerWord = 8

/**
 * سطر مضبوط كنص واحد: نقص عرض السطر بيتوزع كشيدة جوه الكلمات، والعلامة
 * بتتحط بعد آخر كلمة في كل آية. القياس والرسم من نفس الستايل.
 */
private fun buildJustifiedLine(
    words: List<PageWord>,
    fontSizeSp: Float,
    textWidthDp: Float,
    measurer: androidx.compose.ui.text.TextMeasurer,
    density: Float,
    centred: Boolean,
): MushafLineText.BuiltLine {
    val plain = MushafLineText.build(words, IntArray(words.size))
    if (centred || words.size < 2) return plain
    val style = MushafTypography.lineStyle(fontSizeSp)
    fun widthDp(text: String): Float = measurer.measure(text, style, maxLines = 1).size.width / density
    val kashidaWidth = widthDp(MushafKashida.TATWEEL.toString())
    if (kashidaWidth <= 0f) return plain
    // الهدف هو عرض مساحة النص كله. عرض العلامة والكشيدة بيتقاسوا جوّه السطر
    // نفسه في حلقة الضبط، لأن قياسهم لوحدهم مش دقيق (التشكيل بيمتص جزء من العرض).
    val target = textWidthDp - 2f
    val natural = widthDp(plain.text)
    val deficit = target - natural
    if (deficit <= 0f) return plain
    // عرض الكشيدة جوّه الكلمة أقل بكتير من عرضها لوحدها (التشكيل بيمتص العرض)،
    // فبنقيس الزيادة الحقيقية من لفة للفة ونستخدمها في اللفة اللي بعدها.
    val counts = IntArray(words.size)
    var built = plain
    var width = natural
    var delta = kashidaWidth
    var guard = 0
    while (width < target - 1f && guard < 12) {
        val step = kotlin.math.round((target - width) / delta).toInt()
        if (step <= 0) break
        var left = step
        while (left > 0) {
            val index = counts.indices
                .filter { counts[it] < MaxKashidaPerWord && MushafKashida.positions(words[it].text).isNotEmpty() }
                .minByOrNull { counts[it] } ?: break
            counts[index] += 1
            left -= 1
        }
        if (left == step) break
        val previous = width
        built = MushafLineText.build(words, counts)
        width = widthDp(built.text)
        val added = step - left
        if (added > 0 && width > previous) delta = (width - previous) / added
        guard += 1
    }
    // الباقي بعد الكشيدة بيتسدّ بمسافات بحد أقصى ١٢dp (٣ مسافات تقريبًا).
    if (width < target - 1f && words.size > 1) {
        val spaceWidth = widthDp(" ")
        if (spaceWidth > 0f) {
            val gaps = words.size - 1
            var extra = kotlin.math.round((target - width) / spaceWidth / gaps).toInt().coerceIn(0, 3)
            // المسافات بتتزود واحدة واحدة لحد ما السطر يدخل الهدف — السطر اللي
            // بيعدّي العرض بيتقص أول كلمة منه، وده ممنوع.
            while (extra > 0) {
                val candidate = MushafLineText.build(words, counts, spacesBetween = 1 + extra)
                val candidateWidth = widthDp(candidate.text)
                if (candidateWidth <= target) {
                    built = candidate
                    width = candidateWidth
                    break
                }
                extra -= 1
            }
        }
    }
    return built
}

/** سطر واحد كنص واحد. النقر على أي حرف بيفتح خيارات الآية بتاعته. */
@Composable
private fun LineText(
    built: MushafLineText.BuiltLine,
    palette: MushafPalette,
    fontSizeSp: Float,
    playingAyah: Int?,
    onAyahTap: ((Int) -> Unit)?,
    centred: Boolean,
    modifier: Modifier = Modifier,
) {
    val layout = remember { androidx.compose.runtime.mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }
    val annotated = remember(built, playingAyah) {
        if (playingAyah == null) {
            androidx.compose.ui.text.AnnotatedString(built.text)
        } else {
            androidx.compose.ui.text.buildAnnotatedString {
                append(built.text)
                var index = 0
                while (index < built.ayahOfChar.size) {
                    if (built.ayahOfChar[index] == playingAyah) {
                        val from = index
                        while (index < built.ayahOfChar.size && built.ayahOfChar[index] == playingAyah) index += 1
                        addStyle(androidx.compose.ui.text.SpanStyle(background = palette.highlight), from, index)
                    } else {
                        index += 1
                    }
                }
            }
        }
    }
    Text(
        text = annotated,
        style = MushafTypography.lineStyle(fontSizeSp),
        color = palette.ink,
        maxLines = 1,
        softWrap = false,
        textAlign = if (centred) androidx.compose.ui.text.style.TextAlign.Center else androidx.compose.ui.text.style.TextAlign.Start,
        onTextLayout = { layout.value = it },
        modifier = modifier.pointerInput(built, onAyahTap) {
            if (onAyahTap != null) {
                detectTapGestures { position ->
                    val result = layout.value ?: return@detectTapGestures
                    val offset = result.getOffsetForPosition(position)
                    built.ayahAt(offset)?.let(onAyahTap)
                }
            }
        },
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
