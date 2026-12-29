package site.nooreleman.app.ui.duas

import site.nooreleman.app.ui.daily.ReadButton
import site.nooreleman.app.ui.daily.ReadingFilter
import site.nooreleman.app.ui.daily.rememberWird
import site.nooreleman.app.ui.daily.deviceDay
import site.nooreleman.app.data.DailyGoal
import site.nooreleman.app.data.ArabicText
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import site.nooreleman.app.data.BookmarkType
import site.nooreleman.app.data.Bookmarks
import site.nooreleman.app.data.DuaItem
import site.nooreleman.app.ui.favorites.FavoriteButton
import site.nooreleman.app.data.DuasHadithData
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorSpacing
import site.nooreleman.app.ui.theme.ContentTextSize
import site.nooreleman.app.ui.theme.arabicDigits

/**
 * شاشة الأدعية: التصنيفات شرائح فوق، وكل دعاء في كارت فيه النص والمصدر.
 *
 * النص كله جاي من [DuasHadithData] المولّد من `DEFAULT_DUAS` في مصدر
 * الموقع — الشاشة مش بتضيف ولا بتصيغ نص ديني.
 */
@Composable
fun DuasScreen(onBack: () -> Unit = {}) {
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    val store = rememberWird()
    val day = deviceDay()
    var read by remember(day) { mutableStateOf(store.readings(DailyGoal.Dua, day)) }
    var query by rememberSaveable { mutableStateOf("") }
    var unread by rememberSaveable { mutableStateOf(false) }
    val items = remember(category, query, unread, read) {
        val needle = ArabicText.normalize(query)
        val source = category?.let { DuasHadithData.duasIn(it) } ?: DuasHadithData.duas
        source.filter {
            (!unread || it.id !in read) && (needle.isEmpty() ||
                ArabicText.normalize(listOf(it.title, it.text, it.source.orEmpty()).joinToString(" ")).contains(needle))
        }
    }

    val context = LocalContext.current
    val bookmarks = remember(context) { Bookmarks.open(context) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("screen-duas")
                .statusBarsPadding()
                .padding(horizontal = NoorSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
            contentPadding = PaddingValues(top = NoorSpacing.lg, bottom = NoorSpacing.lg),
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = "الأدعية",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.testTag("duas-title"),
                            )
                            Text(
                                text = "${arabicDigits(items.size.toString())} من " +
                                    "${arabicDigits(DuasHadithData.duas.size.toString())} دعاء",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("duas-count"),
                            )
                        }
                        TextButton(
                            onClick = { onBack() },
                            modifier = Modifier
                                .heightIn(min = MinTouchTarget)
                                .testTag("duas-back"),
                        ) { Text("رجوع") }
                    }
                    ReadingFilter(query, { query = it }, unread) { unread = !unread }
                    Text(arabicDigits("قرأت اليوم ${read.size}"), color = MaterialTheme.colorScheme.primary)
                }
            }

            item(key = "chips") {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
                ) {
                    CategoryChip(
                        label = "الكل",
                        selected = category == null,
                        tag = "duas-chip-all",
                        onClick = { category = null },
                    )
                    DuasHadithData.duaCategories.forEach { name ->
                        CategoryChip(
                            label = name,
                            selected = category == name,
                            tag = "duas-chip-$name",
                            onClick = { category = if (category == name) null else name },
                        )
                    }
                }
            }

            if (items.isEmpty()) {
                item(key = "duas-empty") {
                    Text(
                        text = "لا توجد نتائج. جرّب تغيير البحث أو التصنيف.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(vertical = NoorSpacing.lg).testTag("duas-empty"),
                    )
                }
            }

            items(items, key = { it.id }) { dua ->
                DuaCard(dua, bookmarks, dua.id in read) {
                    val today = java.time.LocalDate.now()
                    store.toggle(DailyGoal.Dua, dua.id, today)
                    read = store.readings(DailyGoal.Dua, today)
                }
            }
        }
    }
}

@Composable
private fun CategoryChip(
    label: String,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .heightIn(min = MinTouchTarget)
            .clip(RoundedCornerShape(NoorRadius.chip))
            .background(
                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            )
            .clickable { onClick() }
            .padding(horizontal = NoorSpacing.sm, vertical = NoorSpacing.sm)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun DuaCard(dua: DuaItem, bookmarks: Bookmarks, read: Boolean, onRead: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NoorRadius.card))
            .background(MaterialTheme.colorScheme.surface)
            .padding(NoorSpacing.lg)
            .testTag("dua-card-${dua.id}"),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
    ) {
        Text(
            text = dua.title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.testTag("dua-title-${dua.id}"),
        )
        Text(
            text = dua.text,
            style = ContentTextSize.L,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dua-text-${dua.id}"),
        )
        dua.source?.let { source ->
            Text(
                text = source,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("dua-source-${dua.id}"),
            )
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            FavoriteButton(
                bookmarks = bookmarks,
                type = BookmarkType.DUA,
                refId = dua.id,
                tag = "dua-favorite-${dua.id}",
            )
            ReadButton(read, dua.id, onRead)
        }
    }
}
