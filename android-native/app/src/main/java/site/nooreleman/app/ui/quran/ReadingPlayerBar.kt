package site.nooreleman.app.ui.quran

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
 * التقدّم يمثّل ترتيب الآية في السورة، وليس زمن التسجيل.
 */
@Composable
internal fun PlayerBar(
    state: PlayerState,
    surahName: String?,
    controller: RecitationController,
    modifier: Modifier = Modifier,
    ayahCount: Int = 0,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = NoorRadius.card, topEnd = NoorRadius.card))
            .testTag("player-bar"),
        color = NoorTheme.palette.HeroStart,
    ) {
        Column(Modifier.padding(horizontal = NoorSpacing.md, vertical = NoorSpacing.sm), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = buildString {
                    append(if (surahName != null) "سورة $surahName" else arabicDigits("سورة ${state.surah}"))
                    append(arabicDigits(" · آية ${state.ayah}"))
                    if (state.hasError) append(" · تعذّر التشغيل") else if (state.isLoading) append(" · بيحمّل…")
                },
                style = MaterialTheme.typography.labelSmall,
                color = NoorTheme.palette.OnPanel,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("player-status"),
            )
            if (ayahCount > 0 && state.ayah != null && state.ayah in 1..ayahCount) {
                val verseProgress = androidx.compose.animation.core.animateFloatAsState(
                    state.ayah.toFloat() / ayahCount, androidx.compose.animation.core.tween(260), label = "verse")
                LinearProgressIndicator(
                    progress = { verseProgress.value },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).testTag("player-verse-progress"),
                    color = NoorTheme.palette.AccentOnEmerald,
                    trackColor = NoorTheme.palette.OnPanel.copy(alpha = 0.2f),
                )
            }
            Row(
                Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlayerButton(tag = "player-repeat", label = "غيّر التكرار", onClick = { controller.cycleRepeat() }) {
                    Text(
                        text = when (state.options.repeat) {
                            RepeatMode.Off -> "تكرار"
                            RepeatMode.Ayah -> "آية"
                            RepeatMode.Surah -> "سورة"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = NoorTheme.palette.OnPanel,
                    )
                }
                PlayerButton(tag = "player-speed", label = "غيّر السرعة", onClick = { controller.cycleSpeed() }) {
                    Text(
                        text = arabicDigits("${state.options.speed}×"),
                        style = MaterialTheme.typography.labelSmall,
                        color = NoorTheme.palette.OnPanel,
                    )
                }
                PlayerButton(tag = "player-next", label = "الآية اللي بعدها", onClick = { controller.next() }) {
                    Icon(Icons.Filled.SkipPrevious, "الآية التالية", tint = NoorTheme.palette.OnPanel)
                }
                if (state.hasError) {
                    PlayerButton(tag = "player-retry", label = "حاول تاني", onClick = { controller.retry() }) {
                        Icon(Icons.Filled.Refresh, "إعادة المحاولة", tint = NoorTheme.palette.AccentOnEmerald)
                    }
                }
                PlayerButton(
                    tag = "player-toggle",
                    label = if (state.isPlaying) "إيقاف مؤقت" else "تشغيل",
                    onClick = { controller.toggle() },
                ) {
                    if (state.isPlaying) {
                        PauseGlyph(color = NoorTheme.palette.HeroStart, description = "إيقاف مؤقت")
                    } else {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = "تشغيل",
                            tint = NoorTheme.palette.HeroStart,
                            modifier = Modifier.size(NoorIconSize.md),
                        )
                    }
                }
                SleepControl()
            }
        }
    }
}

@Composable
internal fun PlayerButton(tag: String, label: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .sizeIn(minWidth = MinTouchTarget, minHeight = MinTouchTarget)
            .clip(RoundedCornerShape(NoorRadius.chip))
            .background(if (tag == "player-toggle") NoorTheme.palette.AccentOnEmerald else NoorTheme.palette.OnPanel.copy(alpha = 0.09f))
            .testTag(tag)
            .clickable(onClickLabel = label, onClick = onClick)
            .padding(horizontal = NoorSpacing.sm),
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
