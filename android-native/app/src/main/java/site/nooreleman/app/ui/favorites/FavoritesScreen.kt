package site.nooreleman.app.ui.favorites

import site.nooreleman.app.ui.theme.SectionBanner

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.sp
import site.nooreleman.app.data.BookmarkType
import site.nooreleman.app.data.Bookmarks
import site.nooreleman.app.ui.quran.LoadState
import site.nooreleman.app.ui.quran.rememberLoaded
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorSpacing
import site.nooreleman.app.ui.theme.QuranTextSize
import site.nooreleman.app.ui.theme.arabicDigits

/**
 * المفضلة في التطبيق: أربع أنواع (آية/ذكر/دعاء/حديث) في قائمة واحدة،
 * الأحدث حفظًا الأول، ومنها تقدر تشيل أي عنصر.
 *
 * النص بيتحل من مصدره وقت العرض ([FavoritesData])، فالمفضلة بتخزّن مرجع
 * بس، ومفيش نص ديني بيتكتب أو بيتخزّن هنا.
 */
@Composable
fun FavoritesScreen(onBack: () -> Unit = {}) {
    var filter by remember { mutableStateOf<BookmarkType?>(null) }
    val context = LocalContext.current
    val bookmarks = remember(context) { Bookmarks.open(context) }
    var version by remember { mutableIntStateOf(0) }
    val state = rememberLoaded("favorites-$version") {
        FavoritesData.rows(context, bookmarks.entries())
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("screen-favorites")
                .statusBarsPadding()
                .padding(horizontal = NoorSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(NoorSpacing.md),
            contentPadding = PaddingValues(top = NoorSpacing.xxl, bottom = NoorSpacing.lg),
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm)) {
                    val count = (state as? LoadState.Ready)?.value?.size ?: 0
                    SectionBanner("المفضلة","favorites",{ onBack() },arabicDigits("$count عنصر محفوظ"))
                }
            }

            when (state) {
                is LoadState.Loading -> item(key = "loading") {
                    Text(
                        text = "بنفتح المفضلة…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("favorites-loading"),
                    )
                }

                is LoadState.Failed -> item(key = "failed") {
                    Text(
                        text = "تعذّر فتح المفضلة: ${state.reason}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.testTag("favorites-failed"),
                    )
                }

                is LoadState.Ready -> {
                    if (state.value.isEmpty()) {
                        item(key = "empty") {
                            Text(
                                text = "مفضلتك فاضية. احفظ آية أو ذكر أو دعاء أو حديث وهيظهر هنا.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("favorites-empty"),
                            )
                        }
                    } else {
                        item(key = "list-anchor") {
                            Box(modifier = Modifier.testTag("favorites-list"))
                        }
                        val types = state.value.map { it.type }.distinct()
                        val active = filter?.takeIf { it in types && types.size > 1 }
                        if (types.size > 1) item(key = "filters") {
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm)) {
                                FilterChip(active == null, { filter = null }, { Text("الكل") })
                                types.forEach { type ->
                                    FilterChip(active == type, { filter = type }, { Text(typeLabel(type)) })
                                }
                            }
                        }
                        items(state.value.filter { active == null || it.type == active }, key = { it.id }) { row ->
                            FavoriteCard(
                                row = row,
                                onRemove = {
                                    bookmarks.remove(row.type, row.entry.refId)
                                    version += 1
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FavoriteCard(row: FavoriteRow, onRemove: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NoorRadius.card))
            .background(MaterialTheme.colorScheme.surface)
            .padding(NoorSpacing.lg)
            .testTag("favorite-row-${row.id}"),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = typeLabel(row.type),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .clip(RoundedCornerShape(NoorRadius.chip))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = NoorSpacing.sm, vertical = NoorSpacing.xs)
                    .testTag("favorite-type-${row.id}"),
            )
            Text(
                text = row.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("favorite-title-${row.id}"),
            )
        }
        Text(
            text = row.text,
            style = QuranTextSize.L,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("favorite-text-${row.id}"),
        )
        row.source?.let { source ->
            Text(
                text = source,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("favorite-source-${row.id}"),
            )
        }
        TextButton(
            onClick = { onRemove() },
            modifier = Modifier
                .heightIn(min = MinTouchTarget)
                .testTag("favorite-remove-${row.id}"),
        ) { Text("إزالة") }
    }
}

private fun typeLabel(type: BookmarkType): String = when (type) {
    BookmarkType.AYAH -> "آية"
    BookmarkType.AZKAR -> "ذكر"
    BookmarkType.DUA -> "دعاء"
    BookmarkType.HADITH -> "حديث"
}
