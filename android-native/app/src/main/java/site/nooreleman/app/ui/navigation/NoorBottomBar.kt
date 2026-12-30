package site.nooreleman.app.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorTheme
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorIconSize
import site.nooreleman.app.ui.theme.NoorSpacing

/**
 * شريط التنقل السفلي: نفس شكل شريط الويب (سطح كريمي، مؤشر ذهبي للوجهة
 * الحالية)، وكل هدف لمس 44dp على الأقل.
 */
@Composable
fun NoorBottomBar(
    current: NoorDestination,
    onSelect: (NoorDestination) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(NoorTheme.palette.Surface)
            .testTag("bottom-nav"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 1.dp)
                .background(NoorTheme.palette.Border),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup()
                .navigationBarsPadding(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            NoorDestination.entries.forEach { destination ->
                NoorTab(
                    destination = destination,
                    selected = destination == current,
                    onClick = { onSelect(destination) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun NoorTab(
    destination: NoorDestination,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = NoorTheme.palette
    val tint = if (selected) palette.Emerald700 else palette.InkMuted
    val motion = site.nooreleman.app.ui.theme.LocalReaderOptions.current?.motion != false
    val emphasis = animateFloatAsState(if (selected) 1f else 0f, tween(if (motion) 220 else 0), label = "tab lift")
    val fill = animateColorAsState(if (selected) palette.HeroStart else palette.Surface, tween(if (motion) 180 else 0), label = "tab fill")
    val icon = animateColorAsState(if (selected) palette.AccentOnEmerald else tint, tween(if (motion) 180 else 0), label = "tab icon")

    Column(
        modifier = modifier
            .heightIn(min = MinTouchTarget + 12.dp)
            .testTag("tab-${destination.route}")
            .selectable(selected = selected, onClick = onClick, role = Role.Tab)
            .padding(vertical = NoorSpacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        // مؤشر واحد للنشاط: حبّة خلف الأيقونة. مفيش شرطة ذهبية فوقها كمان.
        Box(
            modifier = Modifier
                .size(width = 52.dp, height = 32.dp)
                .clip(RoundedCornerShape(NoorRadius.chip))
                .background(fill.value)
                .then(if (selected) Modifier.testTag("nav-active-indicator") else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = destination.icon,
                contentDescription = destination.label,
                tint = icon.value,
                // ٢٢dp جوّه حبّة ٣٦dp: أيقونة مقروءة من غير ما تزنق الحبّة.
                modifier = Modifier.size(NoorIconSize.lg).graphicsLayer {
                    val amount = emphasis.value
                    scaleX = 0.92f + 0.12f * amount
                    scaleY = scaleX
                    translationY = -amount * density
                },
            )
        }
        Text(
            text = destination.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = tint,
        )
    }
}
