package site.nooreleman.app.ui.prayer

import site.nooreleman.app.ui.theme.noorHorizon
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import site.nooreleman.app.prayer.PrayerCities
import site.nooreleman.app.prayer.PrayerLocation
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorSpacing
import site.nooreleman.app.ui.theme.NoorTheme

/**
 * كارت المواقيت العلوي: الصلاة القادمة والعدّاد وشريحتا القبلة والإشعارات.
 *
 * مفصول من `PrayerScreen.kt` (C6) — نفس الكود منقول زي ما هو.
 */
@Composable
internal fun NextPrayerCard(
    state: PrayerUiState,
    onSelectCity: (PrayerLocation) -> Unit,
    onOpenQibla: () -> Unit,
    onOpenNotifications: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NoorRadius.card))
            .background(
                androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(NoorTheme.palette.HeroStart, NoorTheme.palette.HeroEnd),
                ),
            )
            .noorHorizon(quiet = true)
            .padding(NoorSpacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "مواقيت الصلاة",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = NoorTheme.palette.OnPanel,
                )
                Spacer(Modifier.height(NoorSpacing.xs))
                // التاريخ الهجري تقويم منشور (أم القرى) مش رؤية، والملاحظة دي
                // جنبه في نفس السطر بأقواس صغيرة ومطموسة: التاريخين بيفضلوا
                // ملزوقين، والملاحظة مش بتفصل بينهم.
                Text(
                    text = hijriLine(state),
                    style = MaterialTheme.typography.bodySmall,
                    color = NoorTheme.palette.OnPanel.copy(alpha = 0.75f),
                    modifier = Modifier.testTag("prayer-hijri"),
                )
                Text(
                    text = state.gregorian,
                    style = MaterialTheme.typography.bodySmall,
                    color = NoorTheme.palette.OnPanel.copy(alpha = 0.6f),
                    modifier = Modifier.testTag("prayer-gregorian"),
                )
            }
            CityPicker(selected = state.location, onSelectCity = onSelectCity)
        }

        val next = state.next
        if (next != null) {
            Spacer(Modifier.height(NoorSpacing.md))
            // نفس ترتيب هيرو الرئيسية: اسم الصلاة هو نقطة التركيز على اليمين،
            // والوقت والعدّاد في عمود واحد على الشمال. قبل كده كان العنوان
            // والاسم والوقت والعدّاد أربع سطور في النص، فالشاشة كانت بتطول
            // عن قدّها وآخر كارت بيتقطع.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                // نفس ترتيب هيرو الرئيسية: اسم الصلاة وموعد الأذان جنب بعض،
                // والعدّاد تحته ملصق «الوقت المتبقي».
                Column(verticalArrangement = Arrangement.spacedBy(NoorSpacing.xs)) {
                    Text(
                        text = "الصلاة القادمة",
                        style = MaterialTheme.typography.labelSmall,
                        color = NoorTheme.palette.OnPanel.copy(alpha = 0.75f),
                    )
                    Text(
                        text = PrayerFormat.name(next.prayer),
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Bold,
                        color = NoorTheme.palette.OnPanel,
                        modifier = Modifier.testTag("prayer-next-name"),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
                    ) {
                        Text(
                            text = "الأذان",
                            style = MaterialTheme.typography.labelMedium,
                            color = NoorTheme.palette.OnPanel.copy(alpha = 0.75f),
                        )
                        Text(
                            text = PrayerFormat.clock(
                                (state.nextDay ?: state.day).localTime(next.prayer, state.location.zone),
                            ),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = NoorTheme.palette.AccentOnEmerald,
                            modifier = Modifier.testTag("prayer-next-time"),
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(NoorSpacing.xs)) {
                    Text(
                        text = "الوقت المتبقي",
                        style = MaterialTheme.typography.labelMedium,
                        color = NoorTheme.palette.OnPanel.copy(alpha = 0.75f),
                    )
                    Text(
                        text = PrayerFormat.countdown(next.remaining),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = NoorTheme.palette.OnPanel,
                        modifier = Modifier.testTag("prayer-countdown"),
                    )
                }
            }
            Spacer(Modifier.height(NoorSpacing.sm))
            ProgressBar(progress = next.progress)
            Spacer(Modifier.height(NoorSpacing.sm))
            // القبلة والإشعارات جوه الهيرو: كانوا تحت آخر الشاشة، يعني مش ظاهرين
            // غير بعد سكرول، وكانوا هما اللي بيطلّعوا الشاشة عن قدّها.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
            ) {
                HeroAction(
                    label = "اتجاه القبلة",
                    onClick = onOpenQibla,
                    tag = "open-qibla",
                    modifier = Modifier.weight(1f),
                )
                HeroAction(
                    label = "إشعارات الصلاة",
                    onClick = onOpenNotifications,
                    tag = "open-notifications",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** ١٢٪ أبيض فوق الهيرو: سطح الشريحة، واحد في الفاتح والداكن. */
private const val HERO_ACTION_OVERLAY = 0.12f

/** شريحة صغيرة جوه هيرو المواقيت: نفس لون المدينة الشفاف فوق الأخضر. */
@Composable
private fun HeroAction(
    label: String,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .heightIn(min = MinTouchTarget)
            .clip(RoundedCornerShape(NoorRadius.chip))
            // سطح الشريحة لازم يبان زرار في الوضعين. `PrimaryForeground` في
            // الداكن لونه غامق (0xFF0E1B16)، ف١٤٪ منه فوق الهيرو الغامق كانت
            // بتطلع تباين ١٫٠٤:١ — الشريحة بتختفي. أبيض ١٢٪ بيدي ١٫٤٣:١ في
            // الداكن و١٫٣٧:١ في الفاتح، والنص ٩٫٤:١.
            .background(Color.White.copy(alpha = HERO_ACTION_OVERLAY))
            .clickable(onClick = onClick)
            .padding(horizontal = NoorSpacing.md)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = NoorTheme.palette.OnPanel,
        )
    }
}

@Composable
private fun ProgressBar(progress: Float) {
    val fraction = progress.coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(CircleShape)
            .background(NoorTheme.palette.OnPanel.copy(alpha = 0.2f))
            .testTag("prayer-progress"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .height(4.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondary),
        )
    }
}

@Composable
internal fun CityPicker(selected: PrayerLocation, onSelectCity: (PrayerLocation) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Text(
            text = selected.name,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = NoorTheme.palette.OnPanel,
            modifier = Modifier
                .heightIn(min = MinTouchTarget)
                .clip(RoundedCornerShape(NoorRadius.chip))
                .background(NoorTheme.palette.OnPanel.copy(alpha = 0.12f))
                .clickable { expanded = true }
                .padding(horizontal = NoorSpacing.md, vertical = NoorSpacing.sm)
                .testTag("prayer-city"),
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            PrayerCities.all.forEach { city ->
                DropdownMenuItem(
                    text = { Text(city.name) },
                    onClick = {
                        expanded = false
                        onSelectCity(city)
                    },
                    modifier = Modifier.testTag("prayer-city-${city.id}"),
                )
            }
        }
    }
}
