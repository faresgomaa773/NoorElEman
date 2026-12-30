package site.nooreleman.app.ui.adhkar

import site.nooreleman.app.ui.daily.deviceDay
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import site.nooreleman.app.data.AdhkarCategory
import site.nooreleman.app.data.AdhkarData
import site.nooreleman.app.data.AdhkarItem
import site.nooreleman.app.data.AdhkarProgress
import site.nooreleman.app.ui.theme.MinTouchTarget
import androidx.compose.ui.platform.LocalContext
import site.nooreleman.app.data.BookmarkType
import site.nooreleman.app.data.Bookmarks
import site.nooreleman.app.ui.favorites.FavoriteButton
import site.nooreleman.app.ui.theme.NoorElevation
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorSpacing
import site.nooreleman.app.ui.theme.ContentTextSize
import site.nooreleman.app.ui.theme.arabicDigits

/**
 * شاشة الأذكار: صباح أو مساء، كل ذكر في كارت فيه النص والفضل والمصدر،
 * وعدّاد بيفضل محفوظ بين الجلسات.
 *
 * النص كله جاي من [AdhkarData] المولّد من مصدر الموقع — الشاشة مش بتضيف
 * ولا بتصيغ نص ديني.
 */
@Composable
fun AdhkarScreen(
    category: AdhkarCategory,
    progress: AdhkarProgress,
    onBack: () -> Unit = {},
) {
    val items = remember(category) { AdhkarData.forCategory(category) }
    val context = LocalContext.current
    val bookmarks = remember(context) { Bookmarks.open(context) }
    val day = deviceDay()
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var revision by remember(day, category) { mutableIntStateOf(0) }
    var completedCount by remember(day, category) { mutableIntStateOf(items.count { progress.isComplete(it) }) }
    val title = when (category) {
        AdhkarCategory.Morning -> "أذكار الصباح"
        AdhkarCategory.Evening -> "أذكار المساء"
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        LazyColumn(
            state = list,
            modifier = Modifier
                .fillMaxSize()
                .testTag("screen-adhkar")
                .statusBarsPadding()
                .padding(horizontal = NoorSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
            // حشو فوق أعلى من تحت: عنوان displayLarge ليه صعود فوق سطر الحروف،
            // ومن غير مساحة فوقه بيتقص عند حرف الشاشة.
            contentPadding = PaddingValues(top = NoorSpacing.lg, bottom = NoorSpacing.lg),
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.testTag("adhkar-title"),
                    )
                    Text(
                        text = "خلصت ${arabicDigits(completedCount.toString())} من ${arabicDigits(items.size.toString())}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("adhkar-progress"),
                    )
                    LinearProgressIndicator(
                        progress = { completedCount.toFloat() / items.size.coerceAtLeast(1) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
                    ) {
                        TextButton(
                            onClick = { onBack() },
                            modifier = Modifier
                                .heightIn(min = MinTouchTarget)
                                .testTag("adhkar-back"),
                        ) { Text("رجوع") }
                        TextButton(
                            onClick = {
                                progress.resetCategory(items)
                                revision++
                                completedCount = 0
                            },
                            modifier = Modifier
                                .heightIn(min = MinTouchTarget)
                                .testTag("adhkar-reset-all"),
                        ) { Text("تصفير الكل") }
                        TextButton(
                            enabled = completedCount < items.size,
                            onClick = {
                                val index = items.indexOfFirst { !progress.isComplete(it) }
                                if (index >= 0) scope.launch { list.scrollToItem(index + 1) }
                            },
                            modifier = Modifier.heightIn(min = MinTouchTarget).testTag("adhkar-continue"),
                        ) { Text("متابعة") }
                    }
                }
            }

            if (items.isEmpty()) {
                item(key = "adhkar-empty") {
                    Text(
                        text = "لا توجد أذكار متاحة",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(vertical = NoorSpacing.lg).testTag("adhkar-empty"),
                    )
                }
            }

            items(items, key = { it.id }) { item ->
                AdhkarCard(
                    item = item,
                    progress = progress,
                    revision = revision,
                    day = day,
                    bookmarks = bookmarks,
                    onChanged = {
                        completedCount = items.count { progress.isComplete(it) }
                    },
                )
            }
        }
    }
}

@Composable
private fun AdhkarCard(
    item: AdhkarItem,
    progress: AdhkarProgress,
    bookmarks: Bookmarks,
    revision: Int,
    day: java.time.LocalDate,
    onChanged: () -> Unit,
) {
    var count by remember(item.id, revision, day) { mutableIntStateOf(progress.countOf(item.id)) }
    val complete = count >= item.repeatCount.coerceAtLeast(1)
    val edge by androidx.compose.animation.animateColorAsState(
        if (complete) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        label = "dhikr completed")
    val meter = androidx.compose.animation.core.animateFloatAsState(
        (count.toFloat() / item.repeatCount.coerceAtLeast(1)).coerceIn(0f, 1f),
        androidx.compose.animation.core.tween(220), label = "dhikr count")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            // نفس ظل بطاقات الموقع (NoorElevation.soft = --shadow-1 في CSS).
            .shadow(NoorElevation.soft, RoundedCornerShape(NoorRadius.card))
            .clip(RoundedCornerShape(NoorRadius.card))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, edge, RoundedCornerShape(NoorRadius.card))
            .padding(NoorSpacing.lg)
            .testTag("adhkar-card-${item.id}"),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
    ) {
        Text(
            text = item.text,
            style = ContentTextSize.M,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("adhkar-text-${item.id}"),
        )
        item.virtue?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        item.source?.let {
            Text(
                text = it,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (item.repeatCount > 1) androidx.compose.material3.LinearProgressIndicator(
            progress = { meter.value }, modifier = Modifier.fillMaxWidth(),
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .heightIn(min = MinTouchTarget)
                    .clip(RoundedCornerShape(NoorRadius.chip))
                    .background(
                        if (complete) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.primaryContainer
                    )
                    .clickable {
                        count = progress.increment(item.id, item.repeatCount)
                        onChanged()
                    }
                    .padding(horizontal = NoorSpacing.lg, vertical = NoorSpacing.sm)
                    .testTag("adhkar-tap-${item.id}"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    // صيغة لفظية مش كسر: «٠/١» في سياق RTL بيتقلب بصريًا (bidi).
                    text = if (complete) "تم ✓" else "${arabicDigits(count.toString())} من ${arabicDigits(item.repeatCount.toString())}",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (complete) MaterialTheme.colorScheme.onPrimary
                    else MaterialTheme.colorScheme.onPrimaryContainer,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("adhkar-count-${item.id}"),
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FavoriteButton(
                    bookmarks = bookmarks,
                    type = BookmarkType.AZKAR,
                    refId = item.id,
                    tag = "adhkar-favorite-${item.id}",
                )
                TextButton(
                    onClick = {
                        progress.reset(item.id)
                        count = 0
                        onChanged()
                    },
                    modifier = Modifier
                        .heightIn(min = MinTouchTarget)
                        .testTag("adhkar-reset-${item.id}"),
                ) { Text("تصفير") }
            }
        }
    }
}
