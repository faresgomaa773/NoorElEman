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
internal val PlayerBarHeight = 64.dp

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
