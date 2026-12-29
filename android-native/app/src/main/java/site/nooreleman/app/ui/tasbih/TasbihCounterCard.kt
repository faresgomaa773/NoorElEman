package site.nooreleman.app.ui.tasbih

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import site.nooreleman.app.data.AdhkarData
import site.nooreleman.app.data.AdhkarItem
import site.nooreleman.app.data.TasbihCounter
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorTheme
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorSpacing
import site.nooreleman.app.ui.theme.QuranTextSize
import site.nooreleman.app.ui.theme.arabicDigits

/**
 * أذكار السبحة: معرّفات من أذكار المصدر (AdhkarData) — مفيش نص ديني مكتوب هنا.
 * النص والعدد بيتقروا من المصدر نفسه.
 */
private val TASBIH_DHIKR_IDS = listOf("azkar-m-21", "azkar-m-22", "azkar-m-11")

/**
 * ليبيل قصير للشريحة: أول كلمات من الذكر نفسه لحد ما يبقى مقروء.
 * (مش نص جديد — مجرد اقتطاع على حدود الكلمات.)
 */
private fun shortLabel(text: String): String {
    val words = text.trim().split(" ")
    val out = StringBuilder()
    for (word in words) {
        if (out.isNotEmpty() && out.length + word.length > 12) break
        if (out.isNotEmpty()) out.append(' ')
        out.append(word)
    }
    return out.toString()
}

/**
 * عدّاد التسبيح: اختيار الذكر، هدف (أو حر)، والنص الحالي فوق الدائرة.
 * الضغطة بتزوّد في الحالة وفي الذاكرة فورًا، فالعدد ما بيضيعش لو العملية اتقتلت.
 */
@Composable
fun TasbihCounterCard(
    counter: TasbihCounter,
    modifier: Modifier = Modifier,
) {
    val options: List<AdhkarItem> = remember {
        TASBIH_DHIKR_IDS.mapNotNull { id -> AdhkarData.all.firstOrNull { it.id == id } }
    }
    var selected by remember { mutableStateOf(options.firstOrNull { it.id == counter.dhikrId } ?: options.first()) }
    var target by remember { mutableIntStateOf(counter.target) }
    var count by remember { mutableIntStateOf(counter.count) }
    var resetCount by remember(counter) { mutableIntStateOf(0) }
    val haptics = LocalHapticFeedback.current
    val free = target <= 0
    val done = !free && count >= target

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NoorRadius.card))
            .background(NoorTheme.palette.Surface)
            .border(1.dp, NoorTheme.palette.Border, RoundedCornerShape(NoorRadius.card))
            .padding(NoorSpacing.lg)
            .testTag("tasbih-card"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
    ) {
        Text(
            text = "عدّاد التسبيح",
            style = MaterialTheme.typography.labelSmall,
            color = NoorTheme.palette.InkMuted,
        )

        // الذكر الحالي فوق الدائرة، بخط المصحف.
        Text(
            text = selected.text,
            style = QuranTextSize.S,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("tasbih-dhikr"),
        )

        Box(
            modifier = Modifier
                .size(168.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(NoorTheme.palette.HeroStart, NoorTheme.palette.HeroEnd)))
                .clickable {
                    if (counter.hapticsEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    resetCount = 0
                    count = counter.increment()
                }
                .semantics { contentDescription = "عدّاد التسبيح، اضغط للتسبيح. العدد الحالي $count" }
                .testTag("tasbih-tap"),
            contentAlignment = Alignment.Center,
        ) {
            val accent = NoorTheme.palette.AccentOnEmerald
            Canvas(Modifier.matchParentSize().padding(NoorSpacing.sm)) {
                val stroke = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(accent.copy(alpha = 0.24f), style = stroke)
                if (!free && count > 0) {
                    drawArc(accent, -90f, 360f * (count.toFloat() / target).coerceIn(0f, 1f), false, style = stroke)
                }
            }
            Text(
                text = arabicDigits(count.toString()),
                style = MaterialTheme.typography.displayLarge,
                color = NoorTheme.palette.OnPanel,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("tasbih-count"),
            )
        }

        // تلميح أول مرة: الصفر العربي في Fustat شكله نقطة، فبنقول للمستخدم
        // يعمل إيه. بيختفي أول ما العد يبدأ.
        if (count == 0) {
            Text(
                text = "اضغط للتسبيح",
                style = MaterialTheme.typography.labelSmall,
                color = NoorTheme.palette.InkMuted,
                modifier = Modifier.testTag("tasbih-hint"),
            )
        }

        Text(
            text = when {
                done -> "تم ✓"
                free -> "حر — من غير هدف"
                else -> "${arabicDigits(count.toString())} من ${arabicDigits(target.toString())}"
            },
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("tasbih-progress"),
        )

        // اختيار الهدف
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
        ) {
            listOf(0, 33, 99, selected.repeatCount).distinct().forEach { value ->
                val active = value == target
                val label = if (value == 0) "حر" else arabicDigits(value.toString())
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = MinTouchTarget)
                        .clip(RoundedCornerShape(NoorRadius.chip))
                        .background(
                            if (active) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.surface
                        )
                        .border(1.dp, NoorTheme.palette.Border, RoundedCornerShape(NoorRadius.chip))
                        .clickable {
                            target = value
                            counter.target = value
                        }
                        .padding(vertical = NoorSpacing.xs)
                        .testTag("tasbih-target-$value"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(
                onClick = {
                    resetCount = count
                    counter.reset()
                    count = 0
                },
                enabled = count > 0,
                modifier = Modifier.heightIn(min = MinTouchTarget).testTag("tasbih-reset"),
            ) { Text("تصفير العدّاد") }
            if (resetCount > 0) {
                TextButton(
                    onClick = {
                        counter.count = resetCount
                        count = resetCount
                        resetCount = 0
                    },
                    modifier = Modifier.heightIn(min = MinTouchTarget).testTag("tasbih-undo"),
                ) { Text("تراجع") }
            }
        }
        // اختيار الذكر: صف كامل لكل ذكر عشان النص ما يتقصّش.
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
        ) {
            options.forEach { option ->
                val active = option.id == selected.id
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = MinTouchTarget)
                        .clip(RoundedCornerShape(NoorRadius.chip))
                        .background(
                            if (active) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.primaryContainer
                        )
                        .clickable {
                            if (active) return@clickable
                            resetCount = 0
                            selected = option
                            counter.dhikrId = option.id
                            counter.reset()
                            count = 0
                        }
                        .padding(horizontal = NoorSpacing.lg, vertical = NoorSpacing.sm)
                        .testTag("tasbih-pick-${option.id}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = option.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (active) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onPrimaryContainer,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}
