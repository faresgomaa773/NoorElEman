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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import site.nooreleman.app.data.Ayah
import site.nooreleman.app.data.Surah
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorColors
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorSpacing
import site.nooreleman.app.ui.theme.QuranTextStyle

/** قراءة سورة: النص من قاعدة البيانات المحلية بخط أميري. */
@Composable
fun ReadingScreen(surahNumber: Int, onBack: () -> Unit) {
    val context = LocalContext.current
    val surah = rememberLoaded("surah-$surahNumber") { QuranData.surah(context, surahNumber) }
    val ayahs = rememberLoaded("ayahs-$surahNumber") { QuranData.ayahs(context, surahNumber) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("screen-reading-$surahNumber")
                .statusBarsPadding(),
        ) {
            ReadingHeader(
                surah = (surah as? LoadState.Ready)?.value,
                onBack = onBack,
            )
            when (val state = ayahs) {
                is LoadState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "بنفتح السورة…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NoorColors.InkMuted,
                    )
                }

                is LoadState.Ready -> AyahList(state.value)
            }
        }
    }
}

@Composable
private fun ReadingHeader(surah: Surah?, onBack: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = NoorSpacing.screen, vertical = NoorSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NoorSpacing.md),
    ) {
        Box(
            modifier = Modifier
                .size(MinTouchTarget)
                .clip(RoundedCornerShape(NoorRadius.button))
                .background(NoorColors.Surface)
                .border(1.dp, NoorColors.Border, RoundedCornerShape(NoorRadius.button))
                .testTag("reading-back")
                .clickable(onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Filled.ArrowBack,
                contentDescription = "رجوع",
                tint = NoorColors.InkSoft,
                modifier = Modifier.size(18.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (surah != null) "سورة ${surah.name}" else "سورة",
                style = MaterialTheme.typography.headlineSmall,
                color = NoorColors.Ink,
            )
            if (surah != null) {
                Text(
                    text = "${surah.ayahCount} آية",
                    style = MaterialTheme.typography.bodySmall,
                    color = NoorColors.InkMuted,
                )
            }
        }
    }
}

@Composable
private fun AyahList(ayahs: List<Ayah>) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("ayah-list"),
        contentPadding = PaddingValues(
            start = NoorSpacing.screen,
            end = NoorSpacing.screen,
            bottom = NoorSpacing.xxl,
        ),
    ) {
        items(ayahs, key = { "${it.surah}-${it.numberInSurah}" }) { ayah ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = NoorSpacing.md)
                    .testTag("ayah-${ayah.numberInSurah}"),
                verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
            ) {
                Text(
                    text = ayah.text,
                    style = QuranTextStyle,
                    color = NoorColors.Ink,
                )
                Row(
                    modifier = Modifier.heightIn(min = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(NoorColors.Emerald50)
                            .border(1.dp, NoorColors.Emerald500.copy(alpha = 0.15f), RoundedCornerShape(999.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = ayah.numberInSurah.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = NoorColors.Emerald500,
                        )
                    }
                    Text(
                        text = "الجزء ${ayah.juz} · صفحة ${ayah.page}",
                        style = MaterialTheme.typography.labelSmall,
                        color = NoorColors.InkMuted,
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 1.dp)
                        .background(NoorColors.Border.copy(alpha = 0.6f)),
                )
            }
        }
    }
}
