package site.nooreleman.app.ui.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import site.nooreleman.app.audio.PlayerState
import site.nooreleman.app.audio.RecitationController
import site.nooreleman.app.audio.RepeatMode
import site.nooreleman.app.data.Ayah
import site.nooreleman.app.data.Surah
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorIconSize
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorSpacing
import site.nooreleman.app.ui.theme.NoorTheme
import site.nooreleman.app.ui.theme.arabicDigits

/**
 * شريط المشغّل السفلي وأزراره.
 *
 * مفصول من `ReadingScreen.kt` (C6) — نفس الكود منقول زي ما هو.
 */
@Composable
internal fun PlayerBar(
    state: PlayerState,
    surahName: String?,
    controller: RecitationController,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(PlayerBarHeight)
            .testTag("player-bar"),
        color = NoorTheme.palette.SurfaceMuted,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = NoorSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
        ) {
            Text(
                text = buildString {
                    append(if (surahName != null) "سورة $surahName" else arabicDigits("سورة ${state.surah}"))
                    append(arabicDigits(" · آية ${state.ayah}"))
                    if (state.hasError) append(" · تعذّر التشغيل") else if (state.isLoading) append(" · بيحمّل…")
                },
                style = MaterialTheme.typography.labelSmall,
                color = NoorTheme.palette.Ink,
                modifier = Modifier
                    .weight(1f)
                    .testTag("player-status"),
            )
            PlayerButton(tag = "player-repeat", label = "غيّر التكرار", onClick = { controller.cycleRepeat() }) {
                Text(
                    text = when (state.options.repeat) {
                        RepeatMode.Off -> "تكرار"
                        RepeatMode.Ayah -> "آية"
                        RepeatMode.Surah -> "سورة"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = NoorTheme.palette.InkSoft,
                )
            }
            PlayerButton(tag = "player-speed", label = "غيّر السرعة", onClick = { controller.cycleSpeed() }) {
                Text(
                    text = arabicDigits("${state.options.speed}×"),
                    style = MaterialTheme.typography.labelSmall,
                    color = NoorTheme.palette.InkSoft,
                )
            }
            PlayerButton(tag = "player-next", label = "الآية اللي بعدها", onClick = { controller.next() }) {
                Text(text = "›", style = MaterialTheme.typography.titleMedium, color = NoorTheme.palette.InkSoft)
            }
            if (state.hasError) {
                PlayerButton(tag = "player-retry", label = "حاول تاني", onClick = { controller.retry() }) {
                    Text(text = "↻", style = MaterialTheme.typography.titleMedium, color = NoorTheme.palette.Emerald500)
                }
            }
            PlayerButton(
                tag = "player-toggle",
                label = if (state.isPlaying) "إيقاف مؤقت" else "تشغيل",
                onClick = { controller.toggle() },
            ) {
                if (state.isPlaying) {
                    PauseGlyph(color = NoorTheme.palette.Emerald500, description = "إيقاف مؤقت")
                } else {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "تشغيل",
                        tint = NoorTheme.palette.Emerald500,
                        modifier = Modifier.size(NoorIconSize.md),
                    )
                }
            }
        }
    }
}

@Composable
internal fun PlayerButton(tag: String, label: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(MinTouchTarget)
            .clip(RoundedCornerShape(NoorRadius.chip))
            .testTag(tag)
            .clickable(onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** أيقونة الإيقاف المؤقت مرسومة بإيدينا، لأن مجموعة أيقونات Compose الأساسية مفيهاش Pause. */
@Composable
internal fun PauseGlyph(color: Color, description: String) {
    Row(
        modifier = Modifier
            .size(NoorIconSize.md)
            .semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(2) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(14.dp)
                    .clip(RoundedCornerShape(NoorRadius.chip))
                    .background(color),
            )
        }
    }
}
