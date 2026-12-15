package site.nooreleman.app.ui.tasbih

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import site.nooreleman.app.data.TasbihCounter
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorColors
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorSpacing

/**
 * مكوّن عدّاد التسبيح، جاهز للتركيب في شاشة الأذكار لما تتبني.
 * الضغطة بتزوّد في الحالة وفي الذاكرة فورًا، فالعدد ما بيضيعش لو العملية اتقتلت.
 */
@Composable
fun TasbihCounterCard(
    counter: TasbihCounter,
    modifier: Modifier = Modifier,
) {
    var count by remember { mutableIntStateOf(counter.count) }
    val haptics = LocalHapticFeedback.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NoorRadius.card))
            .background(NoorColors.Surface)
            .border(1.dp, NoorColors.Border, RoundedCornerShape(NoorRadius.card))
            .padding(NoorSpacing.lg)
            .testTag("tasbih-card"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.md),
    ) {
        Text(
            text = "عدّاد التسبيح",
            style = MaterialTheme.typography.labelSmall,
            color = NoorColors.InkMuted,
        )
        Box(
            modifier = Modifier
                .size(180.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.primaryContainer)
                .border(2.dp, MaterialTheme.colorScheme.secondary, RoundedCornerShape(999.dp))
                .clickable {
                    if (counter.hapticsEnabled) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                    count = counter.increment()
                }
                .semantics { contentDescription = "عدّاد التسبيح، اضغط للتسبيح. العدد الحالي $count" }
                .testTag("tasbih-tap"),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("tasbih-count"),
            )
        }
        TextButton(
            onClick = {
                counter.reset()
                count = 0
            },
            modifier = Modifier
                .heightIn(min = MinTouchTarget)
                .testTag("tasbih-reset"),
        ) {
            Text("تصفير العدّاد")
        }
    }
}
