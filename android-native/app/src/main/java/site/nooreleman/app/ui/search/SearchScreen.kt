package site.nooreleman.app.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import site.nooreleman.app.data.SearchKind
import site.nooreleman.app.data.SearchLoader
import site.nooreleman.app.data.SearchResult
import site.nooreleman.app.data.UnifiedSearch
import site.nooreleman.app.ui.quran.QuranData
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorIconSize
import site.nooreleman.app.ui.theme.NoorSpacing
import site.nooreleman.app.ui.theme.arabicDigits

/** أقل عدد حروف قبل ما نبدأ نبحث — نفس حد فهرس القرآن. */
private const val MIN_QUERY = 2

/**
 * البحث الموحّد: آيات + سور + أذكار + أدعية + أحاديث في مكان واحد، وكل نتيجة
 * بتودّي لمكانها. النتائج كلها مولّدة من المصدر (قاعدة القرآن والملفات
 * المولّدة من مصدر الموقع) — الشاشة مش بتكتب نص ديني.
 *
 * [staticLoader] و[ayahLoader] بيتحقنوا في الاختبارات؛ في التطبيق بيروحوا
 * للقاعدة.
 */
@Composable
fun SearchScreen(
    onBack: () -> Unit = {},
    onOpen: (String) -> Unit = {},
    staticLoader: (suspend () -> List<SearchResult>)? = null,
    ayahLoader: (suspend (String, Int) -> SearchLoader.Ayahs)? = null,
) {
    val context = LocalContext.current
    val loadStatics: suspend () -> List<SearchResult> = staticLoader ?: { UnifiedSearch.staticResults(context) }
    val loadAyahs: suspend (String, Int) -> SearchLoader.Ayahs = ayahLoader ?: { query, limit ->
        SearchLoader.ayahs(context, query, limit)
    }
    var query by remember { mutableStateOf("") }
    var statics by remember { mutableStateOf<List<SearchResult>>(emptyList()) }
    var ayahs by remember { mutableStateOf<List<SearchResult>>(emptyList()) }
    var ayahTotal by remember { mutableStateOf(0) }
    var ayahLimit by remember { mutableStateOf(SearchLoader.PAGE) }
    var searching by remember { mutableStateOf(false) }
    // فشل قراءة النتايج: من غيره الاستثناء بيضيع والـsearching بيفضل true للأبد.
    var loadError by remember { mutableStateOf<String?>(null) }
    // كل ضغطة على «إعادة المحاولة» بتغيّر ده، فالـLaunchedEffect بيعيد نفس الاستعلام.
    var attempt by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) { statics = runCatching { loadStatics() }.getOrElse { emptyList() } }

    // «شوف الباقي» بتزوّد الحد وتعيد نفس الاستعلام؛ وأي حرف جديد في الخانة
    // بيرجّع الحد لأول صفحة (شوف onValueChange تحت).
    LaunchedEffect(query, ayahLimit, attempt) {
        val trimmed = query.trim()
        if (trimmed.length < MIN_QUERY) {
            ayahs = emptyList()
            ayahTotal = 0
            searching = false
            loadError = null
            return@LaunchedEffect
        }
        searching = true
        loadError = null
        delay(200)
        try {
            val page = loadAyahs(trimmed, ayahLimit)
            ayahs = page.results
            ayahTotal = page.total
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            ayahs = emptyList()
            ayahTotal = 0
            loadError = error::class.simpleName ?: "خطأ"
        }
        searching = false
    }

    val trimmed = query.trim()
    // ayahs مفتاح في remember: من غيره النتيجة بتتحسب مرة واحدة قبل ما
    // نتايج القاعدة توصل، وقسم الآيات يفضل فاضي.
    val sections = remember(trimmed, statics, ayahs) {
        if (trimmed.length < MIN_QUERY) emptyList()
        else listOf(
            SearchKind.Ayah to ayahs,
            SearchKind.Surah to UnifiedSearch.section(statics.filter { it.kind == SearchKind.Surah }, trimmed),
            SearchKind.Adhkar to UnifiedSearch.section(statics.filter { it.kind == SearchKind.Adhkar }, trimmed),
            SearchKind.Dua to UnifiedSearch.section(statics.filter { it.kind == SearchKind.Dua }, trimmed),
            SearchKind.Hadith to UnifiedSearch.section(statics.filter { it.kind == SearchKind.Hadith }, trimmed),
        ).filter { it.second.isNotEmpty() }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("screen-search")
                .statusBarsPadding()
                .padding(horizontal = NoorSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
            contentPadding = PaddingValues(top = NoorSpacing.xxl, bottom = NoorSpacing.lg),
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm)) {
                    Text(
                        text = "البحث",
                        style = MaterialTheme.typography.displayLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.testTag("search-title"),
                    )
                    OutlinedTextField(
                        value = query,
                        onValueChange = { typed ->
                            if (typed != query) {
                                query = typed
                                ayahLimit = SearchLoader.PAGE
                            }
                        },
                        singleLine = true,
                        label = { Text("دوّر في القرآن والأذكار والأدعية والأحاديث") },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Search,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search-field"),
                    )
                    TextButton(
                        onClick = { onBack() },
                        modifier = Modifier
                            .heightIn(min = MinTouchTarget)
                            .testTag("search-back"),
                    ) { Text("رجوع") }
                }
            }

            if (trimmed.length < MIN_QUERY) {
                item(key = "hint") {
                    Text(
                        text = "اكتب كلمتين على الأقل. البحث بيلاقي الآية والسورة والذكر والدعاء والحديث،" +
                            " وبيتجاهل التشكيل والهمزات.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("search-hint"),
                    )
                }
            } else if (searching) {
                item(key = "loading") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = NoorSpacing.md)
                            .testTag("search-loading"),
                        horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(NoorIconSize.md), strokeWidth = 2.dp)
                        Text(
                            text = "بندوّر في المصحف…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else if (loadError != null) {
                item(key = "error") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = NoorSpacing.md)
                            .testTag("search-error"),
                        verticalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
                    ) {
                        Text(
                            text = "مش قادرين نقرا نتايج البحث من الملف المحلي.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(
                            onClick = { attempt++ },
                            modifier = Modifier
                                .heightIn(min = MinTouchTarget)
                                .testTag("search-retry"),
                        ) { Text("إعادة المحاولة") }
                    }
                }
            } else if (sections.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = "مفيش نتايج لـ«$trimmed».",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.testTag("search-empty"),
                    )
                }
            }

            sections.forEach { (kind, results) ->
                val shownCount = if (kind == SearchKind.Ayah && ayahTotal > 0) ayahTotal else results.size
                item(key = "section-${kind.name}") {
                    Text(
                        text = "${kind.label} (${arabicDigits(shownCount.toString())})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(top = NoorSpacing.sm)
                            .testTag("search-section-${kind.name}"),
                    )
                }
                items(results, key = { it.id }) { result ->
                    ResultRow(result = result, onOpen = onOpen)
                }
                if (kind == SearchKind.Ayah && ayahTotal > results.size) {
                    item(key = "more-ayahs") {
                        TextButton(
                            onClick = { ayahLimit = ayahTotal },
                            modifier = Modifier
                                .heightIn(min = MinTouchTarget)
                                .testTag("search-more-ayahs"),
                        ) {
                            Text(
                                "شوف الباقي — ${arabicDigits((ayahTotal - results.size).toString())} آية",
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultRow(result: SearchResult, onOpen: (String) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NoorRadius.card))
            .background(MaterialTheme.colorScheme.surface)
            .clickable { onOpen(result.route) }
            .padding(NoorSpacing.md)
            .testTag("search-result-${result.id}"),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
    ) {
        Text(
            text = result.title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (result.text.isNotBlank()) {
            Text(
                text = result.text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        result.note?.let { note ->
            Text(
                text = note,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("search-note-${result.id}"),
            )
        }
    }
}
