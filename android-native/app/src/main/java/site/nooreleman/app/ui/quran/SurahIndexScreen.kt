package site.nooreleman.app.ui.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import site.nooreleman.app.data.Juz
import site.nooreleman.app.data.SearchHit
import site.nooreleman.app.data.SavedAyah
import site.nooreleman.app.data.Surah
import site.nooreleman.app.ui.theme.QuranTextStyle
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorTheme
import site.nooreleman.app.ui.theme.arabicDigits
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorSpacing

/** أقل عدد حروف قبل ما البحث يشتغل، عشان ما نبحثش بحرف واحد. */
private const val MIN_QUERY = 2

enum class IndexTab(val label: String) {
    Surahs("السور"),
    Juz("الأجزاء"),
    Bookmarks("المحفوظات"),
}

/** فهرس القرآن: السور والأجزاء، من قاعدة البيانات المحلية. */
@Composable
fun SurahIndexScreen(
    onOpenSurah: (Int) -> Unit,
    onOpenAyah: (Int, Int) -> Unit = { surah, _ -> onOpenSurah(surah) },
    onOpenDownloads: (() -> Unit)? = null,
    onOpenMushafIndex: (() -> Unit)? = null,
    initialTab: IndexTab = IndexTab.Surahs,
    onOpenPage: ((Int) -> Unit)? = null,
) {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(initialTab) }
    var query by remember { mutableStateOf("") }
    val surahs = rememberLoaded("surahs") { QuranData.surahs(context) }
    val juz = rememberLoaded("juz") { QuranData.juz(context) }
    var bookmarksLoad by remember { mutableIntStateOf(0) }
    LaunchedEffect(tab) {
        // بنعيد التحميل كل مرة يرجع للتبويب، عشان اللي حفظه في شاشة القراءة يبان.
        if (tab == IndexTab.Bookmarks) bookmarksLoad += 1
    }
    val saved = rememberLoaded("bookmarks-$bookmarksLoad") {
        if (tab == IndexTab.Bookmarks) QuranData.bookmarks(context) else emptyList()
    }
    val trimmed = query.trim()
    val results = rememberLoaded("search-$trimmed") {
        if (trimmed.length < MIN_QUERY) emptyList() else QuranData.search(context, trimmed)
    }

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
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(NoorRadius.card))
                    .background(NoorTheme.palette.SurfaceMuted).padding(horizontal = NoorSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "القرآن الكريم",
                        style = MaterialTheme.typography.titleLarge,
                        color = NoorTheme.palette.Ink,
                        modifier = Modifier.weight(1f),
                    )
                    if (onOpenMushafIndex != null) {
                        Text(
                            text = "فهرس الصفحات",
                            style = MaterialTheme.typography.labelMedium,
                            color = NoorTheme.palette.Emerald500,
                            modifier = Modifier
                                .heightIn(min = MinTouchTarget)
                                .clickable(onClick = onOpenMushafIndex)
                                .padding(horizontal = NoorSpacing.sm)
                                .testTag("quran-open-mushaf-index"),
                        )
                    }
                    if (onOpenDownloads != null) {
                        Text(
                            text = "التحميلات",
                            style = MaterialTheme.typography.labelMedium,
                            color = NoorTheme.palette.Emerald500,
                            modifier = Modifier
                                .heightIn(min = MinTouchTarget)
                                .clickable(onClick = onOpenDownloads)
                                .padding(horizontal = NoorSpacing.sm)
                                .testTag("open-downloads"),
                        )
                    }
                }
                if (onOpenPage != null) {
                    val page = remember(context) {
                        site.nooreleman.app.data.JournalStore(context).current().page.coerceIn(1, 604)
                    }
                    Text(
                        text = arabicDigits("فتح المصحف · صفحة $page"),
                        style = MaterialTheme.typography.titleMedium,
                        color = NoorTheme.palette.Ink,
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(NoorRadius.button))
                            .background(NoorTheme.palette.Gold100)
                            .clickable(role = androidx.compose.ui.semantics.Role.Button) { onOpenPage(page) }
                            .heightIn(min = MinTouchTarget)
                            .padding(NoorSpacing.sm)
                            .testTag("quran-open-page"),
                    )
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quran-search"),
                    singleLine = true,
                    placeholder = {
                        Text(text = "ابحث في النص", style = MaterialTheme.typography.bodyMedium)
                    },
                )
                if (trimmed.length < MIN_QUERY) {
                    IndexTabs(selected = tab, onSelect = { tab = it })
                }
            }

            if (trimmed.length >= MIN_QUERY) {
                SearchResults(results, onOpenAyah)
            } else {
                when (tab) {
                    IndexTab.Surahs -> when (val state = surahs) {
                        is LoadState.Loading -> LoadingRow()
                        is LoadState.Failed -> FailedRow()
                        is LoadState.Ready -> SurahList(state.value, onOpenSurah)
                    }

                    IndexTab.Juz -> when (val state = juz) {
                        is LoadState.Loading -> LoadingRow()
                        is LoadState.Failed -> FailedRow()
                        is LoadState.Ready -> JuzList(state.value, onOpenSurah)
                    }

                    IndexTab.Bookmarks -> when (val state = saved) {
                        is LoadState.Loading -> LoadingRow()
                        is LoadState.Failed -> FailedRow()
                        is LoadState.Ready -> BookmarkList(state.value, onOpenAyah)
                    }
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
            .background(NoorTheme.palette.SurfaceMuted)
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
                    .background(if (active) NoorTheme.palette.Surface else NoorTheme.palette.SurfaceMuted)
                    .testTag("tab-${entry.name.lowercase()}")
                    .selectable(selected = active, onClick = { onSelect(entry) }, role = Role.Tab),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = entry.label,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (active) NoorTheme.palette.Emerald500 else NoorTheme.palette.InkMuted,
                )
            }
        }
    }
}

@Composable
private fun SurahList(surahs: List<Surah>, onOpenSurah: (Int) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("surah-list"),
        contentPadding = PaddingValues(
            start = NoorSpacing.screen,
            end = NoorSpacing.screen,
            top = NoorSpacing.xs,
            bottom = NoorSpacing.lg,
        ),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
    ) {
        items(surahs, key = { it.number }) { surah ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(NoorRadius.card))
                    .background(NoorTheme.palette.Surface)
                    .border(1.dp, NoorTheme.palette.Border, RoundedCornerShape(NoorRadius.card))
                    .clickable { onOpenSurah(surah.number) }
                    .heightIn(min = 64.dp)
                    .testTag("surah-${surah.number}")
                    .padding(horizontal = NoorSpacing.md, vertical = NoorSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(NoorSpacing.md),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(NoorRadius.chip))
                        .background(NoorTheme.palette.Emerald50)
                        .border(1.dp, NoorTheme.palette.Emerald500.copy(alpha = 0.12f), RoundedCornerShape(NoorRadius.chip)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = arabicDigits(surah.number.toString()),
                        style = MaterialTheme.typography.labelSmall,
                        color = NoorTheme.palette.Emerald500,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "سورة ${surah.name}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = NoorTheme.palette.Ink,
                    )
                    Text(
                        text = "${arabicDigits(surah.ayahCount.toString())} آية · ${if (surah.revelationType == "Meccan") "مكية" else "مدنية"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = NoorTheme.palette.InkMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun JuzList(juz: List<Juz>, onOpenSurah: (Int) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("juz-list"),
        contentPadding = PaddingValues(
            start = NoorSpacing.screen,
            end = NoorSpacing.screen,
            top = NoorSpacing.xs,
            bottom = NoorSpacing.lg,
        ),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
    ) {
        items(juz, key = { it.number }) { item ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(NoorRadius.card))
                    .background(NoorTheme.palette.Surface)
                    .border(1.dp, NoorTheme.palette.Border, RoundedCornerShape(NoorRadius.card))
                    .clickable { onOpenSurah(item.startSurah) }
                    .heightIn(min = 64.dp)
                    .testTag("juz-${item.number}")
                    .padding(horizontal = NoorSpacing.md, vertical = NoorSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(NoorSpacing.md),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(NoorRadius.chip))
                        .background(NoorTheme.palette.Gold50)
                        .border(1.dp, NoorTheme.palette.Gold500.copy(alpha = 0.2f), RoundedCornerShape(NoorRadius.chip)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = arabicDigits(item.number.toString()),
                        style = MaterialTheme.typography.labelSmall,
                        color = NoorTheme.palette.Gold700,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "الجزء ${item.number}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = NoorTheme.palette.Ink,
                    )
                    Text(
                        text = "يبدأ من سورة ${arabicDigits(item.startSurah.toString())} · آية ${arabicDigits(item.startAyah.toString())}",
                        style = MaterialTheme.typography.bodySmall,
                        color = NoorTheme.palette.InkMuted,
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
            color = NoorTheme.palette.InkMuted,
        )
    }
}

/** نتايج البحث: الآية، واسم السورة ورقمها، والضغط بيفتح السورة على الآية دي. */
@Composable
private fun SearchResults(state: LoadState<List<SearchHit>>, onOpenAyah: (Int, Int) -> Unit) {
    when (state) {
        is LoadState.Loading -> LoadingRow()
        is LoadState.Failed -> FailedRow()
        is LoadState.Ready -> if (state.value.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("search-empty"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "مفيش آية فيها الكلمة دي.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NoorTheme.palette.InkMuted,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("search-results"),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = NoorSpacing.screen,
                    end = NoorSpacing.screen,
                    bottom = NoorSpacing.xxl,
                ),
            ) {
                items(state.value, key = { "${it.surah}-${it.numberInSurah}" }) { hit ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenAyah(hit.surah, hit.numberInSurah) }
                            .testTag("search-hit-${hit.surah}-${hit.numberInSurah}")
                            .padding(vertical = NoorSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
                    ) {
                        Text(
                            text = hit.text,
                            style = QuranTextStyle,
                            color = NoorTheme.palette.Ink,
                        )
                        Text(
                            text = "${hit.surahName} · آية ${arabicDigits(hit.numberInSurah.toString())}",
                            style = MaterialTheme.typography.labelSmall,
                            color = NoorTheme.palette.InkMuted,
                        )
                    }
                }
            }
        }
    }
}

/** المحفوظات: الآيات اللي علّم عليها، بترتيب السورة والآية. */
@Composable
private fun BookmarkList(saved: List<SavedAyah>, onOpenAyah: (Int, Int) -> Unit) {
    if (saved.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("bookmarks-empty"),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "لسه مفيش آيات محفوظة. اضغط النجمة جنب أي آية.",
                style = MaterialTheme.typography.bodyMedium,
                color = NoorTheme.palette.InkMuted,
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("bookmarks-list"),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            start = NoorSpacing.screen,
            end = NoorSpacing.screen,
            bottom = NoorSpacing.xxl,
        ),
    ) {
        items(saved, key = { "${it.surah}-${it.numberInSurah}" }) { ayah ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenAyah(ayah.surah, ayah.numberInSurah) }
                    .testTag("saved-hit-${ayah.surah}-${ayah.numberInSurah}")
                    .padding(vertical = NoorSpacing.md),
                verticalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
            ) {
                Text(
                    text = ayah.text,
                    style = QuranTextStyle,
                    color = NoorTheme.palette.Ink,
                )
                Text(
                    text = "${ayah.surahName} · آية ${arabicDigits(ayah.numberInSurah.toString())}",
                    style = MaterialTheme.typography.labelSmall,
                    color = NoorTheme.palette.InkMuted,
                )
            }
        }
    }
}

/** رسالة الفشل بدل تحميل أبدي لو القاعدة ما اتفتحتش. */
@Composable
private fun FailedRow() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("index-failed"),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "مش قادرين نفتح الفهرس دلوقتي. اقفل التطبيق وافتحه تاني.",
            style = MaterialTheme.typography.bodyMedium,
            color = NoorTheme.palette.InkMuted,
        )
    }
}
