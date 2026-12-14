package site.nooreleman.app.ui.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import site.nooreleman.app.data.Juz
import site.nooreleman.app.data.Surah
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorColors
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorSpacing

private enum class IndexTab(val label: String) {
    Surahs("السور"),
    Juz("الأجزاء"),
}

/** فهرس القرآن: السور والأجزاء، من قاعدة البيانات المحلية. */
@Composable
fun SurahIndexScreen(onOpenSurah: (Int) -> Unit) {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(IndexTab.Surahs) }
    val surahs = rememberLoaded("surahs") { QuranData.surahs(context) }
    val juz = rememberLoaded("juz") { QuranData.juz(context) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("screen-quran")
                .statusBarsPadding(),
        ) {
            Column(
                modifier = Modifier.padding(
                    start = NoorSpacing.screen,
                    end = NoorSpacing.screen,
                    top = NoorSpacing.lg,
                    bottom = NoorSpacing.md,
                ),
                verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
            ) {
                Text(
                    text = "القرآن الكريم",
                    style = MaterialTheme.typography.displayLarge,
                    color = NoorColors.Ink,
                )
                IndexTabs(selected = tab, onSelect = { tab = it })
            }

            when (tab) {
                IndexTab.Surahs -> when (val state = surahs) {
                    is LoadState.Loading -> LoadingRow()
                    is LoadState.Ready -> SurahList(state.value, onOpenSurah)
                }

                IndexTab.Juz -> when (val state = juz) {
                    is LoadState.Loading -> LoadingRow()
                    is LoadState.Ready -> JuzList(state.value, onOpenSurah)
                }
            }
        }
    }
}

@Composable
private fun IndexTabs(selected: IndexTab, onSelect: (IndexTab) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NoorRadius.button))
            .background(NoorColors.SurfaceMuted)
            .padding(4.dp)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        IndexTab.entries.forEach { entry ->
            val active = entry == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = MinTouchTarget)
                    .clip(RoundedCornerShape(NoorRadius.chip))
                    .background(if (active) NoorColors.Surface else NoorColors.SurfaceMuted)
                    .testTag("tab-${entry.name.lowercase()}")
                    .selectable(selected = active, onClick = { onSelect(entry) }, role = Role.Tab),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = entry.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (active) NoorColors.Emerald500 else NoorColors.InkMuted,
                )
            }
        }
    }
}

@Composable
private fun SurahList(surahs: List<Surah>, onOpenSurah: (Int) -> Unit) {
    LazyColumn(modifier = Modifier.fillMaxSize().testTag("surah-list")) {
        items(surahs, key = { it.number }) { surah ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .testTag("surah-${surah.number}")
                    .clickable { onOpenSurah(surah.number) }
                    .padding(horizontal = NoorSpacing.screen, vertical = NoorSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(NoorSpacing.md),
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(NoorRadius.chip))
                        .background(NoorColors.Emerald50)
                        .border(1.dp, NoorColors.Emerald500.copy(alpha = 0.12f), RoundedCornerShape(NoorRadius.chip)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = surah.number.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = NoorColors.Emerald500,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "سورة ${surah.name}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = NoorColors.Ink,
                    )
                    Text(
                        text = "${surah.ayahCount} آية · ${if (surah.revelationType == "Meccan") "مكية" else "مدنية"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = NoorColors.InkMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun JuzList(juz: List<Juz>, onOpenSurah: (Int) -> Unit) {
    LazyColumn(modifier = Modifier.fillMaxSize().testTag("juz-list")) {
        items(juz, key = { it.number }) { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .testTag("juz-${item.number}")
                    .clickable { onOpenSurah(item.startSurah) }
                    .padding(horizontal = NoorSpacing.screen, vertical = NoorSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(NoorSpacing.md),
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(NoorRadius.chip))
                        .background(NoorColors.Gold50)
                        .border(1.dp, NoorColors.Gold500.copy(alpha = 0.2f), RoundedCornerShape(NoorRadius.chip)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = item.number.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = NoorColors.Gold700,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "الجزء ${item.number}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = NoorColors.Ink,
                    )
                    Text(
                        text = "يبدأ من سورة ${item.startSurah} · آية ${item.startAyah}",
                        style = MaterialTheme.typography.bodySmall,
                        color = NoorColors.InkMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadingRow() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = "بنجهّز الفهرس…",
            style = MaterialTheme.typography.bodyMedium,
            color = NoorColors.InkMuted,
        )
    }
}
