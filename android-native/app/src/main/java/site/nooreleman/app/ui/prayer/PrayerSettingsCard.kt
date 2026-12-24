package site.nooreleman.app.ui.prayer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import site.nooreleman.app.data.SettingsPreferences
import site.nooreleman.app.prayer.CalculationMethodId
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorElevation
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorSpacing

/**
 * كارت طريقة الحساب وإزاحة الأذان وملاحظة المصدر.
 *
 * مفصول من `PrayerScreen.kt` (C6) — نفس الكود منقول زي ما هو.
 */
@Composable
internal fun PrayerSettingsCard(
    method: CalculationMethodId,
    onMethodChange: (CalculationMethodId) -> Unit,
    offsetMinutes: Int,
    onOffsetChange: (Int) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            // نفس ظل بطاقات الموقع (NoorElevation.soft = --shadow-1).
            .shadow(NoorElevation.soft, RoundedCornerShape(NoorRadius.card))
            .clip(RoundedCornerShape(NoorRadius.card))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = NoorSpacing.lg, vertical = NoorSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = MinTouchTarget)
                .clickable {
                    val next = CalculationMethodId.entries[
                        (CalculationMethodId.entries.indexOf(method) + 1) % CalculationMethodId.entries.size,
                    ]
                    onMethodChange(next)
                }
                .testTag("prayer-method"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "طريقة الحساب",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = method.label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("prayer-method-value"),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = MinTouchTarget),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "إزاحة الأذان",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = { onOffsetChange(offsetMinutes - 1) },
                    enabled = offsetMinutes > SettingsPreferences.MIN_OFFSET,
                    modifier = Modifier
                        .heightIn(min = MinTouchTarget)
                        .testTag("prayer-offset-down"),
                ) { Text("−") }
                Text(
                    text = offsetLabel(offsetMinutes),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("prayer-offset-value"),
                )
                TextButton(
                    onClick = { onOffsetChange(offsetMinutes + 1) },
                    enabled = offsetMinutes < SettingsPreferences.MAX_OFFSET,
                    modifier = Modifier
                        .heightIn(min = MinTouchTarget)
                        .testTag("prayer-offset-up"),
                ) { Text("+") }
            }
        }
        Text(
            text = "المواقيت محسوبة على الجهاز بدون نت، وبتتغيّر فورًا مع أي تعديل هنا.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("prayer-footnote"),
        )
        // فراغ آخر القايمة. التزوّح للعنصر الأخير بيوقف عند حد الشاشة السفلي،
        // فالحشو اللي جوه السطر نفسه مش مضمون يبان. الصندوق ده هو آخر عنصر
        // وليه علامة، والاختبار بيتزوّح ليه: آخر السطر بيبقى فوق شريط التنقّل
        // بـ٨٤ بكسل (٢٨dp)، فالـ٥٠ بكسل اللي فوق الشريط بتبقى سادة.
        Box(
            Modifier
                .fillMaxWidth()
                .height(NoorSpacing.lg + NoorSpacing.md)
                .testTag("prayer-end"),
        )
    }
}

/** «بدون إزاحة» بدل «٠ دقيقة» عشان المستخدم يفهم إن مفيش تعديل. */
