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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import site.nooreleman.app.ui.theme.NoorColors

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
data class PageWord(val text: String, val ayah: Int, val line: Int)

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
    juzLabel: String,
    hizbLabel: String,
    words: List<PageWord>,
    playingAyah: Int?,
    palette: MushafPalette,
    onAyahTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
    playerBar: (@Composable () -> Unit)? = null,
    /**
     * تكبير المستخدم من تحكم حجم الخط في التطبيق (١٫٠ = الحجم الافتراضي).
     * التكبير بيوسّع الصفحة وتتسحب أفقيًا — ما بيقصّش كلمة.
     */
    userFontScale: Float = 1f,
) {
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas)
            .testTag("mushaf-page"),
    ) {
        val densityObject = LocalDensity.current
        val density = densityObject.density
        val geometry = remember(maxWidth, maxHeight, density, playerBar != null) {
            MushafGeometryCalc.compute(
                widthPx = maxWidth.value * density,
                heightPx = maxHeight.value * density,
                density = density,
                playerBarVisible = playerBar != null,
            )
        }
        val metrics = MushafTypography.Metrics
        val byLine = remember(words) { words.groupBy { it.line } }

        // مقاس الاتساع: أكبر مقاس بيخلي أوسع سطر يدخل الشاشة من غير قص،
        // محسوب من أوسع سطر في الـ٦٠٤ صفحة. مقسوم على fontScale بتاع النظام
        // عشان إعداد حجم الخط في النظام ما يكسرش الصفحة.
        val systemFontScale = densityObject.fontScale.coerceIn(0.5f, 3f)
        val textWidthDp = geometry.text.width / density
        val lineHeightDp = geometry.lineHeight / density
        val fitSizeSp = MushafTypography.fontSizeFor(
            textWidthDp = textWidthDp,
            lineHeightDp = lineHeightDp,
        ) / systemFontScale

        // مقاس الصفحة = الافتراضي (الاتساع، أو الحد المقروء لو الاتساع صغير)
        // × تكبير المستخدم. ما بينزلش تحت الاتساع أبدًا.
        val fontSizeSp = MushafTypography.pageSizeSp(fitSizeSp, userFontScale)

        // الحجم الفعلي اللي هيتحسب بيه العرض والارتفاع (sp × fontScale النظام).
        val renderedSizeDp = fontSizeSp * systemFontScale
        val contentWidthDp = maxOf(textWidthDp, MushafTypography.requiredWidthDp(renderedSizeDp))
        val rowHeightDp = maxOf(lineHeightDp, MushafTypography.lineBoxDp(renderedSizeDp))
        val textHeightDp = (geometry.text.height / density) - metrics.bandHeight.value
        val scrollsHorizontally = contentWidthDp > textWidthDp + 0.5f

        // الإطار المزدوج: خط خارجي وخيط داخلي.
        Box(
            modifier = Modifier
                .offset(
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
                .offset(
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
                .offset(
                    x = (geometry.text.left / density).dp,
                    y = (geometry.text.top / density).dp,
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

        // السطور: ١٥ سطر. لو تكبير المستخدم خلّى أوسع سطر أعرض من الشاشة،
        // المحتوى بياخد عرضه الكامل والصفحة بتتسحب — مش بيتقص.
        Column(
            modifier = Modifier
                .offset(
                    x = (geometry.text.left / density).dp,
                    y = ((geometry.text.top + metrics.bandHeight.toPx(density)) / density).dp,
                )
                .width(textWidthDp.dp)
                .height(textHeightDp.dp)
                .horizontalScroll(rememberScrollState())
                .verticalScroll(rememberScrollState())
                .testTag("mushaf-lines"),
        ) {
            Column(modifier = Modifier.width(contentWidthDp.dp)) {
            (1..MushafLineBreaker.LINES_PER_PAGE).forEach { line ->
                val lineWords = byLine[line].orEmpty()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(rowHeightDp.dp)
                        .testTag("mushaf-line-$line"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    lineWords.forEach { word ->
                        WordBox(
                            word = word,
                            palette = palette,
                            fontSizeSp = fontSizeSp,
                            highlighted = playingAyah != null && word.ayah == playingAyah,
                            onTap = { onAyahTap(word.ayah) },
                        )
                    }
                }
            }
            }
        }

        // عمود الهامش: الجزء والحزب، مش بيلامس الإطار.
        Column(
            modifier = Modifier
                .offset(
                    x = (geometry.margin.left / density).dp,
                    y = (geometry.margin.top / density).dp,
                )
                .width((geometry.margin.width / density).dp)
                .testTag("mushaf-margin"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(juzLabel, style = MaterialTheme.typography.labelSmall, color = palette.inkSoft, textAlign = TextAlign.Center)
            Text(hizbLabel, style = MaterialTheme.typography.labelSmall, color = palette.inkSoft, textAlign = TextAlign.Center)
        }

        // الفوتر: رقم الصفحة.
        Row(
            modifier = Modifier
                .offset(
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
                text = "صفحة $page",
                style = MaterialTheme.typography.labelSmall,
                color = palette.inkSoft,
                modifier = Modifier
                    .border(0.5.dp, palette.gold.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 10.dp, vertical = 2.dp),
            )
        }

        if (playerBar != null) {
            Box(modifier = Modifier.align(Alignment.BottomCenter).testTag("mushaf-player")) {
                playerBar()
            }
        }
    }
}

@Composable
private fun WordBox(
    word: PageWord,
    palette: MushafPalette,
    fontSizeSp: Float,
    highlighted: Boolean,
    onTap: () -> Unit,
) {
    Text(
        text = word.text,
        // نفس الدالة اللي بتقيس عرض السطر — اللي بيترسم هو اللي بيتقاس.
        style = MushafTypography.wordStyle(fontSizeSp),
        color = palette.ink,
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(if (highlighted) palette.highlight else Color.Transparent)
            .clickable(onClickLabel = "الآية ${word.ayah}", onClick = onTap)
            .padding(horizontal = MushafTypography.Metrics.wordPadding)
            .testTag("mushaf-word-${word.ayah}"),
    )
}

/** رقم الآية في دايرة ذهبية — بيتحط بعد آخر كلمة في الآية. */
@Composable
fun AyahRosette(number: String, palette: MushafPalette) {
    Box(
        modifier = Modifier
            .size(MushafTypography.Metrics.rosetteSize)
            .clip(CircleShape)
            .background(palette.rosetteFill)
            .border(1.dp, palette.gold, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(number, fontSize = 9.sp, color = palette.gold)
    }
}

private fun androidx.compose.ui.unit.Dp.toPx(density: Float): Float = value * density
