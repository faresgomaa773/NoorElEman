package site.nooreleman.app.ui.prayer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import site.nooreleman.app.data.SettingsPreferences
import site.nooreleman.app.prayer.Prayer
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorElevation
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorSpacing

/**
 * كارت الصلوات الست بمواعيدها.
 *
 * مفصول من `PrayerScreen.kt` (C6) — نفس الكود منقول زي ما هو.
 */
@Composable
internal fun PrayerRowsCard(state: PrayerUiState) {
    val nextPrayer = state.next?.prayer
    Column(
        modifier = Modifier
            .fillMaxWidth()
            // نفس ظل بطاقات الموقع (NoorElevation.soft = --shadow-1).
            .shadow(NoorElevation.soft, RoundedCornerShape(NoorRadius.card))
            .clip(RoundedCornerShape(NoorRadius.card))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(NoorRadius.card))
            .padding(NoorSpacing.xs),
    ) {
        Prayer.entries.forEach { prayer ->
            PrayerRow(
                prayer = prayer,
                clock = PrayerFormat.clock(state.day.localTime(prayer, state.location.zone)),
                active = prayer == nextPrayer,
            )
        }
    }
}

@Composable
private fun PrayerRow(prayer: Prayer, clock: String, active: Boolean) {
    val isPrayer = prayer.isPrayer
    // الشروق مش صلاة: أصغر وأهدى، ومن غير نقطة الصلاة.
    val nameColor = if (isPrayer) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val clockColor = when {
        active -> MaterialTheme.colorScheme.onPrimaryContainer
        isPrayer -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget)
            .clip(RoundedCornerShape(NoorRadius.chip))
            .background(if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
            // الحشو الرأسي مش محتاج يزيد على ٤٨dp: الصف نفسه حد أدنى للمس،
            // والحشو الزيادة كان بيطلّع الشاشة أطول من قد الشاشة فيتقطع آخر كارت.
            .padding(horizontal = NoorSpacing.md)
            .testTag("prayer-row-${prayer.name.lowercase()}"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isPrayer) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline)
                        .testTag("prayer-dot-${prayer.name.lowercase()}"),
                )
                Spacer(Modifier.width(NoorSpacing.sm))
            }
            Text(
                text = PrayerFormat.name(prayer),
                style = if (isPrayer) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                color = nameColor,
            )
        }
        Text(
            text = clock,
            style = if (isPrayer) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
            color = clockColor,
        )
    }
}

/**
 * إعدادات الحساب اللي بتأثر على المواقيت نفسها: الطريقة والإزاحة.
 *
 * الطريقة بتتغيّر بالضغط على السطر (بيلف على الطرق الخمسة)، والإزاحة بزرار
 * − و + بحدود `SettingsPreferences` (−٥ لـ+١٥ دقيقة). الاتنين بيتحفظوا فورًا.
 */
