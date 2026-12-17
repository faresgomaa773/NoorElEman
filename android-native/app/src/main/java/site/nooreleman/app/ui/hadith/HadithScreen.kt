package site.nooreleman.app.ui.hadith

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import site.nooreleman.app.data.DuasHadithData
import androidx.compose.ui.platform.LocalContext
import site.nooreleman.app.data.BookmarkType
import site.nooreleman.app.data.Bookmarks
import site.nooreleman.app.data.HadithItem
import site.nooreleman.app.ui.favorites.FavoriteButton
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorSpacing
import site.nooreleman.app.ui.theme.QuranTextStyle
import site.nooreleman.app.ui.theme.arabicDigits

/**
 * شاشة الحديث: تصنيفات شرائح فوق، وكل حديث في كارت فيه الرقم والعنوان
 * والراوي والنص والدرجة والمصدر، والشرح يفتح ويقفل.
 *
 * النص كله جاي من [DuasHadithData] المولّد من `DEFAULT_HADITHS` في مصدر
 * الموقع — الشاشة مش بتضيف ولا بتصيغ نص ديني.
 */
@Composable
fun HadithScreen(onBack: () -> Unit = {}) {
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    val items = remember(category) {
        category?.let { DuasHadithData.hadithsIn(it) } ?: DuasHadithData.hadiths
    }

    val context = LocalContext.current
    val bookmarks = remember(context) { Bookmarks.open(context) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("screen-hadith")
                .statusBarsPadding()
                .padding(horizontal = NoorSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
            contentPadding = PaddingValues(top = NoorSpacing.lg, bottom = NoorSpacing.lg),
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm)) {
                    Text(
                        text = "الحديث",
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.testTag("hadith-title"),
                    )
                    Text(
                        text = "${arabicDigits(items.size.toString())} من " +
                            "${arabicDigits(DuasHadithData.hadiths.size.toString())} حديث",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("hadith-count"),
                    )
                    TextButton(
                        onClick = { onBack() },
                        modifier = Modifier
                            .heightIn(min = MinTouchTarget)
                            .testTag("hadith-back"),
                    ) { Text("رجوع") }
                }
            }

            item(key = "chips") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
                ) {
                    // داخل FlowRow إحنا مش في LazyListScope، فبنلف على التصنيفات
                    // عادي بدل item/items.
                    HadithChip(
                        label = "الكل",
                        selected = category == null,
                        tag = "hadith-chip-all",
                        onClick = { category = null },
                    )
                    DuasHadithData.hadithCategories.forEach { name ->
                        HadithChip(
                            label = name,
                            selected = category == name,
                            tag = "hadith-chip-$name",
                            onClick = { category = if (category == name) null else name },
                        )
                    }
                }
            }

            if (items.isEmpty()) {
                item(key = "hadith-empty") {
                    Text(
                        text = "لا توجد أحاديث متاحة",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(vertical = NoorSpacing.lg).testTag("hadith-empty"),
                    )
                }
            }

            items(items, key = { it.id }) { hadith ->
                HadithCard(hadith, bookmarks)
            }
        }
    }
}

@Composable
private fun HadithChip(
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
private fun HadithCard(hadith: HadithItem, bookmarks: Bookmarks) {
    var expanded by rememberSaveable(hadith.id) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NoorRadius.card))
            .background(MaterialTheme.colorScheme.surface)
            .padding(NoorSpacing.lg)
            .testTag("hadith-card-${hadith.id}"),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "حديث ${arabicDigits(hadith.number.toString())}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .clip(RoundedCornerShape(NoorRadius.chip))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = NoorSpacing.sm, vertical = NoorSpacing.sm)
                    .testTag("hadith-number-${hadith.id}"),
            )
            Text(
                text = hadith.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("hadith-heading-${hadith.id}"),
            )
        }
        Text(
            text = hadith.narrator,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("hadith-narrator-${hadith.id}"),
        )
        Text(
            text = hadith.text,
            style = QuranTextStyle.copy(fontSize = 20.sp, lineHeight = 44.sp),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hadith-text-${hadith.id}"),
        )
        // الدرجة والمصدر حقلين منفصلين في `DEFAULT_HADITHS`، وبعض الأحاديث
        // بتتكرر فيها كلمة زي «متفق عليه» في الاتنين. بنعرضهم بعنوانين
        // («الدرجة»/«المصدر») بدل ما نلزقهم بـ«•» من عندنا، فالتكرار يبان
        // إنه من المصدر مش مننا — والنص الديني نفسه ما اتلمسش.
        Text(
            text = "الدرجة: ${hadith.grade}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("hadith-grade-${hadith.id}"),
        )
        Text(
            text = "المصدر: ${hadith.source}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("hadith-source-${hadith.id}"),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FavoriteButton(
                bookmarks = bookmarks,
                type = BookmarkType.HADITH,
                refId = hadith.id,
                tag = "hadith-favorite-${hadith.id}",
            )
            TextButton(
                onClick = { expanded = !expanded },
                modifier = Modifier
                    .heightIn(min = MinTouchTarget)
                    .testTag("hadith-explanation-toggle-${hadith.id}"),
            ) {
                Text(if (expanded) "إخفاء الشرح" else "الشرح")
            }
        }
        if (expanded) {
            Text(
                text = hadith.explanation,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hadith-explanation-${hadith.id}"),
            )
        }
    }
}
