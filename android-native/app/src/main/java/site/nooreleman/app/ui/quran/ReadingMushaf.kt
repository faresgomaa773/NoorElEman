package site.nooreleman.app.ui.quran

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import site.nooreleman.app.ui.theme.LocalReaderOptions
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import site.nooreleman.app.data.QuranDatabase
import site.nooreleman.app.data.ReadingPreferences
import site.nooreleman.app.ui.mushaf.MushafPage
import site.nooreleman.app.ui.mushaf.PageWord
import site.nooreleman.app.ui.mushaf.pageWords
import site.nooreleman.app.ui.theme.MushafPalette
import site.nooreleman.app.ui.theme.NoorIconSize
import site.nooreleman.app.ui.theme.NoorIcons
import site.nooreleman.app.ui.theme.NoorSpacing
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.arabicDigits

/**
 * وضع المصحف في شاشة القراءة: صفحات المصحف وتكبير الخط.
 *
 * مفصول من `ReadingScreen.kt` (C6) — نفس الكود منقول زي ما هو.
 */
@Composable
internal fun ReaderMushaf(
    surahNumber: Int,
    ayah: Int,
    startPage: Int?,
    fontScale: Float,
    onClose: () -> Unit,
    onLargerFont: () -> Unit,
    onSmallerFont: () -> Unit,
    modifier: Modifier = Modifier,
    onFocus: (Boolean) -> Unit = {},
) {
    val options = LocalReaderOptions.current
    var focused by rememberSaveable { mutableStateOf(options?.initialFocus(startPage != null) == true) }
    var fit by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(focused) { onFocus(focused) }
    androidx.activity.compose.BackHandler(enabled = focused) { focused = false }
    val context = LocalContext.current
    var selectedPage by rememberSaveable(surahNumber, ayah, startPage) {
        mutableIntStateOf(startPage?.takeIf { it in 1..MUSHAF_PAGE_COUNT } ?: 0)
    }
    // A request for page zero resolves the reading position once. Do not write
    // the resulting page back into the request, which would load it again and
    // detach the page layout just as the first result becomes visible.
    var jumpOpen by rememberSaveable { mutableStateOf(false) }
    var pageInput by rememberSaveable { mutableStateOf("") }
    if (jumpOpen) {
        val destination = parseMushafPage(pageInput)
        AlertDialog(
            onDismissRequest = { jumpOpen = false },
            title = { Text("الانتقال إلى صفحة") },
            text = {
                OutlinedTextField(
                    value = pageInput,
                    onValueChange = { pageInput = it },
                    singleLine = true,
                    isError = pageInput.isNotEmpty() && destination == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text("رقم الصفحة من ١ إلى ٦٠٤") },
                    modifier = Modifier.testTag("mushaf-page-input"),
                )
            },
            confirmButton = {
                TextButton(enabled = destination != null, modifier = Modifier.testTag("mushaf-jump"),
                    onClick = { destination?.let { selectedPage = it }; jumpOpen = false }) { Text("انتقال") }
            },
            dismissButton = { TextButton(onClick = { jumpOpen = false }) { Text("إلغاء") } },
        )
    }
    val requested = selectedPage
    // الصفحة اللي بعدها واللي قبلها بيتحملوا في الخلفية، فالتقليب بالسحب بيعرض
    // صفحة جاهزة بدل ما يبان «بنفتح صفحة المصحف…».
    val cache = remember(surahNumber, ayah) { mutableStateMapOf<Int, ReaderMushafPage>() }
    val state = rememberLoaded(requested) {
        cache[requested] ?: withContext(Dispatchers.IO) {
            QuranDatabase.open(context).use { db ->
                val page = if (requested > 0) requested else requireNotNull(db.pageOf(surahNumber, ayah))
                readMushafPage(db, page).also { cache[page] = it }
            }
        }
    }
    val data = (state as? LoadState.Ready)?.value
    val currentPage = data?.page?.takeIf { requested == 0 || it == requested }
    val journal = remember { site.nooreleman.app.data.JournalStore(context) }
    var record by remember { mutableStateOf(journal.current()) }
    LaunchedEffect(currentPage) {
        val page = currentPage ?: return@LaunchedEffect
        record = journal.current().copy(page = page, visited = System.currentTimeMillis())
        journal.save(record)
        data?.words?.firstOrNull { !it.isOpeningBasmala }?.let {
            ReadingPreferences.open(context).savePosition(it.surah, it.ayah)
        }
        withContext(Dispatchers.IO) {
            QuranDatabase.open(context).use { db ->
                for (neighbour in listOf(page - 1, page + 1)) {
                    if (neighbour in 1..MUSHAF_PAGE_COUNT && cache[neighbour] == null) {
                        cache[neighbour] = readMushafPage(db, neighbour)
                    }
                }
            }
        }
    }
    Column(modifier.fillMaxWidth().navigationBarsPadding().testTag("screen-mushaf-reader")) {
        // The app can be hosted by an LTR activity. The toolbar still starts on
        // the right and the auto-mirrored Android icon must point right.
        if (!focused || currentPage == null) CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = NoorSpacing.sm).testTag("mushaf-toolbar"),
                horizontalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val closeLabel = if (startPage == null) "عرض الآيات" else "رجوع"
                RoundButton(tag = "mushaf-close", label = closeLabel, onClick = onClose) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = closeLabel, modifier = Modifier.size(NoorIconSize.sm))
                }
                RoundButton(
                    tag = "mushaf-previous", label = "الصفحة السابقة",
                    enabled = currentPage != null && currentPage > 1,
                    onClick = { currentPage?.let { selectedPage = it - 1 } },
                ) {
                    // في RTL السابق على اليمين واللي بعده على الشمال.
                    Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "الصفحة السابقة", modifier = Modifier.size(NoorIconSize.md))
                }
                RoundButton(
                    tag = "mushaf-next", label = "الصفحة التالية",
                    enabled = currentPage != null && currentPage < MUSHAF_PAGE_COUNT,
                    onClick = { currentPage?.let { selectedPage = it + 1 } },
                ) {
                    Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "الصفحة التالية", modifier = Modifier.size(NoorIconSize.md))
                }
                Text(
                    // «١ من ٦٠٤» بدل «١ / ٦٠٤»: الشرطة المايلة بتتلخبط في RTL.
                    text = currentPage?.let {
                        "${arabicDigits(it.toString())} من ${arabicDigits(MUSHAF_PAGE_COUNT.toString())}"
                    } ?: "",
                    modifier = Modifier.heightIn(min = 48.dp).testTag("mushaf-page-counter")
                        .clip(RoundedCornerShape(NoorRadius.chip)).background(MaterialTheme.colorScheme.primaryContainer)
                        .clickable(onClickLabel = "الانتقال إلى صفحة") { pageInput = ""; jumpOpen = true }
                        .wrapContentHeight().padding(horizontal = NoorSpacing.sm),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                )
                val read = currentPage != null && record.done(currentPage)
                TextButton(
                    onClick = {
                        currentPage?.let {
                            record = journal.current().mark(it, java.time.LocalDate.now().toEpochDay())
                            journal.save(record)
                        }
                    },
                    enabled = currentPage != null && !read,
                    modifier = Modifier.testTag("mark-page"),
                ) { Text(if (read) "تمّت القراءة" else "قرأت الصفحة") }
                Text(
                    text = arabicDigits(ReadingPreferences.label(if (fit) 1f else fontScale)),
                    modifier = Modifier.testTag("reading-font-value"),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                )
                // أيقونات vector مش حروف نص: «أ-» و«أ+» بتتلخبط في RTL وبتتحول
                // لـ«+f» و«→|» (نفس العيب اللي اتصلح في شريط قايمة الآيات).
                RoundButton(tag = "reading-font-down", label = "تصغير الخط", onClick = { fit = false; onSmallerFont() }) {
                    Icon(NoorIcons.TextSmaller, contentDescription = "تصغير الخط", modifier = Modifier.size(NoorIconSize.sm))
                }
                RoundButton(tag = "reading-font-up", label = "تكبير الخط", onClick = { fit = false; onLargerFont() }) {
                    Icon(NoorIcons.TextLarger, contentDescription = "تكبير الخط", modifier = Modifier.size(NoorIconSize.sm))
                }
                TextButton({ fit = true; focused = true }, Modifier.testTag("whole-page")) {
                    Text("صفحة كاملة")
                }
            }
        }
        when (state) {
            LoadState.Loading -> Text("بنفتح صفحة المصحف…")
            is LoadState.Failed -> Text("تعذّر فتح صفحة المصحف.", modifier = Modifier.testTag("mushaf-load-failed"))
            is LoadState.Ready -> {
                val page = state.value
                val motion = options?.motion != false
                var prior by remember { mutableIntStateOf(page.page) }
                val turn = remember { androidx.compose.animation.core.Animatable(0f) }
                LaunchedEffect(page.page, motion) {
                    val delta = page.page.compareTo(prior)
                    prior = page.page
                    turn.snapTo(if (motion) delta.toFloat() else 0f)
                    if (turn.value != 0f) turn.animateTo(0f, androidx.compose.animation.core.tween(205))
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth().testTag("mushaf-swipe")
                        .semantics {
                            onClick(if (focused) "إظهار الأدوات" else "إخفاء الأدوات") { focused = !focused; true }
                        }
                        .pointerInput(Unit) { detectTapGestures { focused = !focused } }
                        .pointerInput(page.page) {
                            var travelled = 0f
                            val threshold = 48.dp.toPx()
                            detectHorizontalDragGestures(
                                onDragStart = { travelled = 0f },
                                onDragEnd = {
                                    // في RTL السحب لليسار (إزاحة سالبة) = الصفحة اللي بعدها.
                                    if (travelled <= -threshold && page.page < MUSHAF_PAGE_COUNT) {
                                        selectedPage = page.page + 1
                                    } else if (travelled >= threshold && page.page > 1) {
                                        selectedPage = page.page - 1
                                    }
                                },
                                onHorizontalDrag = { _, amount -> travelled += amount },
                            )
                        },
                ) {
                val sheet: @Composable () -> Unit = {
                MushafPage(
                    page = page.page,
                    surahName = page.surahName,
                    juzNumber = page.juz,
                    hizbNumber = null,
                    words = page.words,
                    playingAyah = null,
                    palette = when {
                        MaterialTheme.colorScheme.background.luminance() < 0.4f -> MushafPalette.Dark
                        options?.cream == true -> MushafPalette.Light.copy(canvas = MushafPalette.Light.band, page = MushafPalette.Light.band)
                        else -> MushafPalette.Light
                    },
                    onAyahTap = null,
                    modifier = Modifier.fillMaxSize().graphicsLayer {
                        translationX = size.width * .035f * turn.value
                        alpha = 1f - .16f * kotlin.math.abs(turn.value)
                    },
                    fitSheet = fit,
                    userFontScale = if (fit) 1f else fontScale,
                    surahNameOf = { number ->
                        page.names[number] ?: page.surahName
                    },
                )
                }
                if (fit) WholePage(sheet) else sheet()
                }
            }
        }
    }
}

private data class ReaderMushafPage(
    val page: Int,
    val surahName: String,
    val juz: Int,
    val words: List<PageWord>,
    /** أسماء كل سورة في الصفحة — للصفحات اللي فيها أكتر من سورة. */
    val names: Map<Int, String> = emptyMap(),
)

/** عدد صفحات المصحف. */
private const val MUSHAF_PAGE_COUNT = 604

internal fun parseMushafPage(input: String): Int? =
    input.trim().takeIf { it.isNotEmpty() && it.all(Char::isDigit) }
        ?.toIntOrNull()?.takeIf { it in 1..MUSHAF_PAGE_COUNT }

/** صفحة مصحف كاملة من قاعدة البيانات: كلماتها واسم السورة والجزء وأسماء سورها. */
private fun readMushafPage(db: QuranDatabase, page: Int): ReaderMushafPage {
    val words = db.pageWords(page)
    val first = words.first { !it.isOpeningBasmala }
    val title = requireNotNull(db.surah(first.surah)).name
    val juz = requireNotNull(db.ayah(first.surah, first.ayah)).juz
    val names = words.map { it.surah }.distinct().associateWith { requireNotNull(db.surah(it)).name }
    return ReaderMushafPage(page, title, juz, words, names)
}

/** بيوسّع حجم النص وسطر السطر بنفس النسبة، عشان المسافات تفضل متناسبة. */
internal fun TextStyle.scaled(scale: Float): TextStyle =
    copy(fontSize = fontSize * scale, lineHeight = lineHeight * scale)
