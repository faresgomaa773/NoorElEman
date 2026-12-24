package site.nooreleman.app.ui.quran

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext
import site.nooreleman.app.audio.AyahAudio
import site.nooreleman.app.audio.SessionRecitationController
import site.nooreleman.app.offline.OfflineAudio
import site.nooreleman.app.audio.PlaybackReadiness
import site.nooreleman.app.audio.PlayerState
import site.nooreleman.app.audio.RecitationController
import site.nooreleman.app.audio.RecitationStart
import site.nooreleman.app.audio.RepeatMode
import site.nooreleman.app.data.Ayah
import site.nooreleman.app.data.Bookmarks
import site.nooreleman.app.data.QuranDatabase
import site.nooreleman.app.data.ReadingPreferences
import site.nooreleman.app.data.Surah
import site.nooreleman.app.ui.mushaf.MushafPage
import site.nooreleman.app.ui.theme.MushafPalette
import site.nooreleman.app.ui.mushaf.PageWord
import site.nooreleman.app.ui.mushaf.pageWords
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorTheme
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorIconSize
import site.nooreleman.app.ui.theme.NoorSpacing
import site.nooreleman.app.ui.theme.MushafTextStyle
import site.nooreleman.app.ui.theme.NoorIcons
import site.nooreleman.app.ui.theme.QuranTextStyle
import site.nooreleman.app.ui.theme.arabicDigits

/** ارتفاع شريط المشغّل، وبيتحجز من تحت القائمة عشان آخر آية ما تتخبّاش تحته. */
private val PlayerBarHeight = 64.dp

/**
 * قراءة سورة: النص من قاعدة البيانات المحلية بخط أميري، بتمرير أصلي،
 * ويفتح على الآية اللي وقف عندها، وحجم الخط بيتحفظ بعد ما يقفله،
 * والتلاوة بتشتغل من الآية اللي يختارها.
 */
@Composable
fun ReadingScreen(
    surahNumber: Int,
    onBack: () -> Unit,
    startAyah: Int? = null,
    /** يفتح المصحف على صفحة محددة (١–٦٠٤) بدل صفحة السورة/الآية. */
    startPage: Int? = null,
    controller: RecitationController? = null,
    globalStartOverride: Int? = null,
    ayahCountOverride: Int? = null,
    /** بدائل للاختبار بس: بتحقن قراءة فاشلة عشان نتأكد إن حالة الفشل وإعادة المحاولة شغالين. */
    surahLoader: (suspend () -> Surah?)? = null,
    ayahLoader: (suspend () -> List<Ayah>)? = null,
) {
    val context = LocalContext.current
    val preferences = remember(context) { ReadingPreferences.open(context) }
    val bookmarks = remember(context) { Bookmarks.open(context) }
    // كل ضغطة على «إعادة المحاولة» بتغيّر المفتاح، فبتعيد القراءة من الأول.
    var loadAttempt by remember(surahNumber) { mutableIntStateOf(0) }
    val surah = rememberLoaded("surah-$surahNumber-$loadAttempt") {
        surahLoader?.invoke() ?: QuranData.surah(context, surahNumber)
    }
    val ayahs = rememberLoaded("ayahs-$surahNumber-$loadAttempt") {
        ayahLoader?.invoke() ?: QuranData.ayahs(context, surahNumber)
    }

    // المشغّل: بنعمله مرة واحدة، وبنقفله لما الشاشة تقفل (إلا لو الاختبار مرّر بديل).
    val recitation = remember {
        controller ?: SessionRecitationController(
            context = context,
            localSource = { global -> OfflineAudio.localUri(context, global) },
        )
    }
    DisposableEffect(controller) {
        onDispose { if (controller == null) recitation.release() }
    }

    var globalStart by remember(surahNumber) { mutableIntStateOf(globalStartOverride ?: 0) }
    LaunchedEffect(surahNumber, globalStartOverride) {
        if (globalStartOverride == null) {
            globalStart = withContext(Dispatchers.IO) {
                QuranDatabase.open(context).use { it.globalAyahNumber(surahNumber, 1) }
            }
        }
    }
    // شرط جاهزية واحد: رقم الآية العام + بيانات السورة، الاتنين لازم يكونوا وصلوا.
    val ayahCount = ayahCountOverride ?: (surah as? LoadState.Ready)?.value?.ayahCount ?: 0
    val readiness = RecitationStart.readiness(globalStart = globalStart, ayahCount = ayahCount)
    val canPlay = readiness is PlaybackReadiness.Ready
    val playerState = recitation.state

    var fontStep by remember(surahNumber) { mutableIntStateOf(preferences.fontStep) }
    var lineStep by remember(surahNumber) { mutableIntStateOf(preferences.lineStep) }
    val ayahStyle = MushafTextStyle.scaled(ReadingPreferences.FONT_STEPS[fontStep])
        .copy(lineHeight = MushafTextStyle.lineHeight * ReadingPreferences.LINE_STEPS[lineStep])

    // الموضع اللي وقف عنده، بيتقرأ مرة واحدة عند الفتح.
    val startIndex = remember(surahNumber, startAyah) {
        ((startAyah ?: preferences.lastAyah(surahNumber)) - 1).coerceAtLeast(0)
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = startIndex)
    // لو جاي من فهرس الصفحات بصفحة محددة، بنفتح وضع المصحف على طول —
    // المستخدم طلب صفحة، مش نص السورة.
    var mushafStartAyah by rememberSaveable(surahNumber) {
        mutableIntStateOf(if (startPage != null) 1 else 0)
    }
    val showingMushaf = mushafStartAyah > 0
    val closeMushaf: () -> Unit = { mushafStartAyah = 0 }
    BackHandler(enabled = showingMushaf, onBack = closeMushaf)

    LaunchedEffect(surahNumber) {
        preferences.savePosition(surahNumber, startIndex + 1)
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("screen-reading-$surahNumber")
                .statusBarsPadding(),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                if (showingMushaf) {
                    ReaderMushaf(
                        surahNumber = surahNumber,
                        ayah = mushafStartAyah,
                        startPage = startPage,
                        fontScale = ReadingPreferences.FONT_STEPS[fontStep],
                        onClose = closeMushaf,
                        onLargerFont = { fontStep = preferences.largerFont() },
                        onSmallerFont = { fontStep = preferences.smallerFont() },
                        modifier = Modifier.weight(1f).padding(bottom = if (playerState.hasTrack) PlayerBarHeight else 0.dp),
                    )
                } else {
                    ReadingHeader(
                        surah = (surah as? LoadState.Ready)?.value,
                        fontLabel = ReadingPreferences.label(ReadingPreferences.FONT_STEPS[fontStep]),
                        onBack = onBack,
                        onLargerFont = { fontStep = preferences.largerFont() },
                        onSmallerFont = { fontStep = preferences.smallerFont() },
                        lineLabel = ReadingPreferences.lineLabel(ReadingPreferences.LINE_STEPS[lineStep]),
                        onWiderLines = { lineStep = preferences.widerLines() },
                        onTighterLines = { lineStep = preferences.tighterLines() },
                    )
                    TextButton(
                        onClick = { mushafStartAyah = listState.firstVisibleItemIndex + 1 },
                        enabled = ayahs is LoadState.Ready,
                        modifier = Modifier.testTag("reading-open-mushaf"),
                    ) { Text("عرض المصحف") }
                    when (val state = ayahs) {
                        is LoadState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "بنفتح السورة…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = NoorTheme.palette.InkMuted,
                                modifier = Modifier.testTag("reading-loading"),
                            )
                        }

                        is LoadState.Failed -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(
                                modifier = Modifier.padding(NoorSpacing.screen),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
                            ) {
                                Text(
                                    text = "مش قادرين نفتح السورة دلوقتي. الملف اللي فيه نص القرآن مش مقروء.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NoorTheme.palette.InkMuted,
                                    modifier = Modifier.testTag("reading-failed"),
                                )
                                TextButton(
                                    onClick = { loadAttempt++ },
                                    modifier = Modifier
                                        .heightIn(min = MinTouchTarget)
                                        .testTag("reading-retry"),
                                ) { Text("إعادة المحاولة") }
                            }
                        }

                        is LoadState.Ready -> {
                            // كل وقفة على آية بتتحفظ، فالرجوع بيفتح على نفس المكان.
                            LaunchedEffect(listState, state.value) {
                                snapshotFlow { listState.firstVisibleItemIndex }
                                    .distinctUntilChanged()
                                    .collect { index ->
                                        state.value.getOrNull(index)?.let { ayah ->
                                            preferences.savePosition(surahNumber, ayah.numberInSurah)
                                        }
                                    }
                            }
                            AyahList(
                                ayahs = state.value,
                                listState = listState,
                                ayahStyle = ayahStyle,
                                bookmarks = bookmarks,
                                playerState = playerState,
                                canPlay = canPlay,
                                reserveBottom = playerState.hasTrack,
                                onPlay = { ayahNumber ->
                                    // نفس شرط الجاهزية اللي الزر بيعتمد عليه.
                                    val queue = RecitationStart.queue(
                                        readiness = readiness,
                                        surah = surahNumber,
                                        startAyah = ayahNumber,
                                        reciterId = AyahAudio.DEFAULT_RECITER,
                                    )
                                    if (queue != null) recitation.play(queue, 0)
                                },
                            )
                        }
                    }
                }
            }

            if (playerState.hasTrack) {
                PlayerBar(
                    state = playerState,
                    surahName = (surah as? LoadState.Ready)?.value?.name,
                    controller = recitation,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding(),
                )
            }
        }
    }
}

@Composable
private fun ReaderMushaf(
    surahNumber: Int,
    ayah: Int,
    startPage: Int?,
    fontScale: Float,
    onClose: () -> Unit,
    onLargerFont: () -> Unit,
    onSmallerFont: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var selectedPage by rememberSaveable(surahNumber, ayah, startPage) {
        mutableIntStateOf(startPage?.takeIf { it in 1..MUSHAF_PAGE_COUNT } ?: 0)
    }
    // A request for page zero resolves the reading position once. Do not write
    // the resulting page back into the request, which would load it again and
    // detach the page layout just as the first result becomes visible.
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
    LaunchedEffect(currentPage) {
        val page = currentPage ?: return@LaunchedEffect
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
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = NoorSpacing.sm).testTag("mushaf-toolbar"),
                horizontalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoundButton(tag = "mushaf-close", label = "عرض الآيات", onClick = onClose) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "عرض الآيات", modifier = Modifier.size(NoorIconSize.sm))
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
                    modifier = Modifier.testTag("mushaf-page-counter"),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                )
                Text(
                    text = arabicDigits(ReadingPreferences.label(fontScale)),
                    modifier = Modifier.weight(1f).testTag("reading-font-value"),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                )
                // أيقونات vector مش حروف نص: «أ-» و«أ+» بتتلخبط في RTL وبتتحول
                // لـ«+f» و«→|» (نفس العيب اللي اتصلح في شريط قايمة الآيات).
                RoundButton(tag = "reading-font-down", label = "تصغير الخط", onClick = onSmallerFont) {
                    Icon(NoorIcons.TextSmaller, contentDescription = "تصغير الخط", modifier = Modifier.size(NoorIconSize.sm))
                }
                RoundButton(tag = "reading-font-up", label = "تكبير الخط", onClick = onLargerFont) {
                    Icon(NoorIcons.TextLarger, contentDescription = "تكبير الخط", modifier = Modifier.size(NoorIconSize.sm))
                }
            }
        }
        when (state) {
            LoadState.Loading -> Text("بنفتح صفحة المصحف…")
            is LoadState.Failed -> Text("تعذّر فتح صفحة المصحف.", modifier = Modifier.testTag("mushaf-load-failed"))
            is LoadState.Ready -> {
                val page = state.value
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .testTag("mushaf-swipe")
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
                MushafPage(
                    page = page.page,
                    surahName = page.surahName,
                    juzNumber = page.juz,
                    hizbNumber = null,
                    words = page.words,
                    playingAyah = null,
                    palette = if (isSystemInDarkTheme()) MushafPalette.Dark else MushafPalette.Light,
                    onAyahTap = null,
                    modifier = Modifier.fillMaxSize(),
                    userFontScale = fontScale,
                    surahNameOf = { number ->
                        page.names[number] ?: page.surahName
                    },
                )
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
private fun TextStyle.scaled(scale: Float): TextStyle =
    copy(fontSize = fontSize * scale, lineHeight = lineHeight * scale)

@Composable
private fun ReadingHeader(
    surah: Surah?,
    fontLabel: String,
    onBack: () -> Unit,
    onLargerFont: () -> Unit,
    onSmallerFont: () -> Unit,
    lineLabel: String,
    onWiderLines: () -> Unit,
    onTighterLines: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = NoorSpacing.screen, vertical = NoorSpacing.md),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
    ) {
        // سطر العنوان لوحده: زرار الرجوع + اسم السورة + المقاس. الأزرار الأربعة
        // في سطر تحته، لأن ٥ أزرار في نفس السطر بيسيبوا ~١٠٠dp للاسم فيتكسر.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NoorSpacing.md),
        ) {
            RoundButton(tag = "reading-back", label = "رجوع", onClick = onBack) {
                Icon(
                    imageVector = Icons.Filled.ArrowBack,
                    contentDescription = "رجوع",
                    tint = NoorTheme.palette.InkSoft,
                    modifier = Modifier.size(NoorIconSize.sm),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (surah != null) "سورة ${surah.name}" else "سورة",
                    style = MaterialTheme.typography.headlineSmall,
                    color = NoorTheme.palette.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                    modifier = Modifier.testTag("reading-surah-title"),
                )
                Text(
                    text = arabicDigits("$fontLabel · $lineLabel"),
                    style = MaterialTheme.typography.labelSmall,
                    color = NoorTheme.palette.InkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    softWrap = false,
                    modifier = Modifier.testTag("reading-font-value"),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(NoorSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RoundButton(tag = "reading-line-down", label = "تقليل تباعد الأسطر", onClick = onTighterLines) {
                Icon(
                    imageVector = NoorIcons.LineTighter,
                    contentDescription = "تقليل تباعد الأسطر",
                    tint = NoorTheme.palette.InkSoft,
                    modifier = Modifier.size(NoorIconSize.md),
                )
            }
            RoundButton(tag = "reading-line-up", label = "زيادة تباعد الأسطر", onClick = onWiderLines) {
                Icon(
                    imageVector = NoorIcons.LineWider,
                    contentDescription = "زيادة تباعد الأسطر",
                    tint = NoorTheme.palette.InkSoft,
                    modifier = Modifier.size(NoorIconSize.md),
                )
            }
            RoundButton(tag = "reading-font-down", label = "تصغير الخط", onClick = onSmallerFont) {
                Icon(NoorIcons.TextSmaller, contentDescription = "تصغير الخط", tint = NoorTheme.palette.InkSoft, modifier = Modifier.size(NoorIconSize.sm))
            }
            RoundButton(tag = "reading-font-up", label = "تكبير الخط", onClick = onLargerFont) {
                Icon(NoorIcons.TextLarger, contentDescription = "تكبير الخط", tint = NoorTheme.palette.InkSoft, modifier = Modifier.size(NoorIconSize.sm))
            }
        }
    }
}
@Composable
private fun RoundButton(
    tag: String,
    label: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(MinTouchTarget)
            .clip(RoundedCornerShape(NoorRadius.button))
            .background(NoorTheme.palette.Surface)
            .border(1.dp, NoorTheme.palette.Border, RoundedCornerShape(NoorRadius.button))
            .testTag(tag)
            .clickable(enabled = enabled, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun AyahList(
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
@Composable
private fun PlayerBar(
    state: PlayerState,
    surahName: String?,
    controller: RecitationController,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(PlayerBarHeight)
            .testTag("player-bar"),
        color = NoorTheme.palette.SurfaceMuted,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = NoorSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
        ) {
            Text(
                text = buildString {
                    append(if (surahName != null) "سورة $surahName" else arabicDigits("سورة ${state.surah}"))
                    append(arabicDigits(" · آية ${state.ayah}"))
                    if (state.hasError) append(" · تعذّر التشغيل") else if (state.isLoading) append(" · بيحمّل…")
                },
                style = MaterialTheme.typography.labelSmall,
                color = NoorTheme.palette.Ink,
                modifier = Modifier
                    .weight(1f)
                    .testTag("player-status"),
            )
            PlayerButton(tag = "player-repeat", label = "غيّر التكرار", onClick = { controller.cycleRepeat() }) {
                Text(
                    text = when (state.options.repeat) {
                        RepeatMode.Off -> "تكرار"
                        RepeatMode.Ayah -> "آية"
                        RepeatMode.Surah -> "سورة"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = NoorTheme.palette.InkSoft,
                )
            }
            PlayerButton(tag = "player-speed", label = "غيّر السرعة", onClick = { controller.cycleSpeed() }) {
                Text(
                    text = arabicDigits("${state.options.speed}×"),
                    style = MaterialTheme.typography.labelSmall,
                    color = NoorTheme.palette.InkSoft,
                )
            }
            PlayerButton(tag = "player-next", label = "الآية اللي بعدها", onClick = { controller.next() }) {
                Text(text = "›", style = MaterialTheme.typography.titleMedium, color = NoorTheme.palette.InkSoft)
            }
            if (state.hasError) {
                PlayerButton(tag = "player-retry", label = "حاول تاني", onClick = { controller.retry() }) {
                    Text(text = "↻", style = MaterialTheme.typography.titleMedium, color = NoorTheme.palette.Emerald500)
                }
            }
            PlayerButton(
                tag = "player-toggle",
                label = if (state.isPlaying) "إيقاف مؤقت" else "تشغيل",
                onClick = { controller.toggle() },
            ) {
                if (state.isPlaying) {
                    PauseGlyph(color = NoorTheme.palette.Emerald500, description = "إيقاف مؤقت")
                } else {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = "تشغيل",
                        tint = NoorTheme.palette.Emerald500,
                        modifier = Modifier.size(NoorIconSize.md),
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerButton(tag: String, label: String, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(MinTouchTarget)
            .clip(RoundedCornerShape(NoorRadius.chip))
            .testTag(tag)
            .clickable(onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** أيقونة الإيقاف المؤقت مرسومة بإيدينا، لأن مجموعة أيقونات Compose الأساسية مفيهاش Pause. */
@Composable
private fun PauseGlyph(color: Color, description: String) {
    Row(
        modifier = Modifier
            .size(NoorIconSize.md)
            .semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(2) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(14.dp)
                    .clip(RoundedCornerShape(NoorRadius.chip))
                    .background(color),
            )
        }
    }
}
