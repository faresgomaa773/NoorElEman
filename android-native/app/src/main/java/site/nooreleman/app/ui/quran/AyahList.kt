package site.nooreleman.app.ui.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import site.nooreleman.app.audio.PlayerState
import site.nooreleman.app.data.Ayah
import site.nooreleman.app.data.Bookmarks
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorIconSize
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorSpacing
import site.nooreleman.app.ui.theme.NoorTheme
import site.nooreleman.app.ui.theme.arabicDigits

/**
 * قايمة الآيات وأزرار التشغيل والحفظ.
 *
 * مفصول من `ReadingScreen.kt` (C6) — نفس الكود منقول زي ما هو.
 */
@Composable
internal fun AyahList(
    ayahs: List<Ayah>,
    listState: LazyListState,
    ayahStyle: TextStyle,
    bookmarks: Bookmarks,
    playerState: PlayerState,
    canPlay: Boolean,
    reserveBottom: Boolean,
    onPlay: (Int) -> Unit,
) {
    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("ayah-list"),
        contentPadding = PaddingValues(
            start = NoorSpacing.screen,
            end = NoorSpacing.screen,
            bottom = NoorSpacing.xxl,
        ),
    ) {
        // مساحة شريط المشغّل موجودة دايمًا كعنصر واحد بارتفاع متغيّر:
        // لو ظهر واختفى كعنصر، عدد عناصر القائمة بيتغيّر أثناء القياس وده
        // بيرمي استثناء جوه LazyColumn على الأجهزة البطيئة.
        item(key = "player-space") {
            Box(Modifier.height(if (reserveBottom) PlayerBarHeight else 0.dp))
        }
        items(ayahs, key = { "${it.surah}-${it.numberInSurah}" }) { ayah ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = NoorSpacing.md)
                    .background(
                        if (playerState.surah == ayah.surah && playerState.ayah == ayah.numberInSurah) {
                            NoorTheme.palette.Gold50
                        } else {
                            Color.Transparent
                        },
                    )
                    .testTag("ayah-${ayah.numberInSurah}"),
                verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
            ) {
                Text(
                    text = ayah.text,
                    style = ayahStyle,
                    color = NoorTheme.palette.Ink,
                )
                Row(
                    modifier = Modifier.heightIn(min = MinTouchTarget),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(NoorRadius.chip))
                            .background(NoorTheme.palette.Emerald50)
                            .border(1.dp, NoorTheme.palette.Emerald500.copy(alpha = 0.15f), RoundedCornerShape(NoorRadius.chip)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = arabicDigits(ayah.numberInSurah.toString()),
                            style = MaterialTheme.typography.labelSmall,
                            color = NoorTheme.palette.Emerald500,
                        )
                    }
                    Text(
                        text = arabicDigits("الجزء ${ayah.juz} · صفحة ${ayah.page}"),
                        style = MaterialTheme.typography.labelSmall,
                        color = NoorTheme.palette.InkMuted,
                    )
                    Box(modifier = Modifier.weight(1f))
                    PlayButton(
                        ayah = ayah,
                        enabled = canPlay,
                        isPlaying = playerState.isPlaying && playerState.ayah == ayah.numberInSurah,
                        onPlay = onPlay,
                    )
                    BookmarkButton(ayah = ayah, bookmarks = bookmarks)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 1.dp)
                        .background(NoorTheme.palette.Border.copy(alpha = 0.6f)),
                )
            }
        }
    }
}

/** زر تشغيل الآية: معطّل لحد ما رقم الآية العام يوصل، عشان ما يشغّلش آية غلط. */
@Composable
private fun PlayButton(ayah: Ayah, enabled: Boolean, isPlaying: Boolean, onPlay: (Int) -> Unit) {
    Box(
        modifier = Modifier
            .size(MinTouchTarget)
            .clip(RoundedCornerShape(NoorRadius.chip))
            .alpha(if (enabled) 1f else 0.4f)
            .testTag("play-${ayah.numberInSurah}")
            .then(
                if (enabled) {
                    Modifier.clickable(onClickLabel = "شغّل الآية") { onPlay(ayah.numberInSurah) }
                } else {
                    Modifier.semantics { contentDescription = "لسه بيجهّز التلاوة" }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (isPlaying) {
            PauseGlyph(color = NoorTheme.palette.Emerald500, description = "إيقاف")
        } else {
            Icon(
                imageVector = Icons.Filled.PlayArrow,
                contentDescription = "تشغيل",
                tint = if (enabled) NoorTheme.palette.InkMuted else NoorTheme.palette.InkMuted.copy(alpha = 0.5f),
                modifier = Modifier.size(NoorIconSize.md),
            )
        }
    }
}

/** نجمة الحفظ: ذهبية لو الآية محفوظة، باهتة لو لأ. مساحة اللمس ٤٤. */
@Composable
private fun BookmarkButton(ayah: Ayah, bookmarks: Bookmarks) {
    var saved by remember(ayah.surah, ayah.numberInSurah) {
        mutableStateOf(bookmarks.isBookmarked(ayah.surah, ayah.numberInSurah))
    }
    Box(
        modifier = Modifier
            .size(MinTouchTarget)
            .clip(RoundedCornerShape(NoorRadius.chip))
            .testTag("bookmark-${ayah.numberInSurah}")
            .clickable(onClickLabel = if (saved) "شيلها من المحفوظات" else "احفظ الآية") {
                saved = bookmarks.toggle(ayah.surah, ayah.numberInSurah)
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Filled.Star,
            contentDescription = if (saved) "محفوظة" else "مش محفوظة",
            tint = if (saved) NoorTheme.palette.Gold500 else NoorTheme.palette.InkMuted.copy(alpha = 0.35f),
            modifier = Modifier.size(NoorIconSize.md),
        )
    }
}

/** شريط المشغّل: ملزوق تحت الشاشة، وفيه اسم السورة والآية والحالة. */
