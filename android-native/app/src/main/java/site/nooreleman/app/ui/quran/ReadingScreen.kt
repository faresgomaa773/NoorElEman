package site.nooreleman.app.ui.quran

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.withContext
import site.nooreleman.app.audio.AyahAudio
import site.nooreleman.app.audio.SessionRecitationController
import site.nooreleman.app.offline.OfflineAudio
import site.nooreleman.app.audio.PlaybackReadiness
import site.nooreleman.app.audio.RecitationController
import site.nooreleman.app.audio.RecitationStart
import site.nooreleman.app.data.Ayah
import site.nooreleman.app.data.Bookmarks
import site.nooreleman.app.data.QuranDatabase
import site.nooreleman.app.data.ReadingPreferences
import site.nooreleman.app.data.Surah
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorTheme
import site.nooreleman.app.ui.theme.NoorSpacing
import site.nooreleman.app.ui.theme.MushafTextStyle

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
        .copy(fontFamily = site.nooreleman.app.ui.theme.Amiri, lineHeight = MushafTextStyle.lineHeight * ReadingPreferences.LINE_STEPS[lineStep])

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
    var focus by rememberSaveable(surahNumber, startPage) {
        mutableStateOf(false)
    }
    val showingMushaf = mushafStartAyah > 0
    val closeMushaf: () -> Unit = { if (startPage != null) onBack() else mushafStartAyah = 0 }
    BackHandler(enabled = showingMushaf, onBack = closeMushaf)

    LaunchedEffect(surahNumber) {
        if (startPage == null) preferences.savePosition(surahNumber, startIndex + 1)
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("screen-reading-$surahNumber")
                .statusBarsPadding(),
        ) {
            Column(modifier = Modifier.fillMaxWidth().weight(1f)) {
                if (showingMushaf) {
                    ReaderMushaf(
                        surahNumber = surahNumber,
                        ayah = mushafStartAyah,
                        startPage = startPage,
                        fontScale = ReadingPreferences.FONT_STEPS[fontStep],
                        onFocus = { focus = it },
                        onClose = closeMushaf,
                        onLargerFont = { fontStep = preferences.largerFont() },
                        onSmallerFont = { fontStep = preferences.smallerFont() },
                        modifier = Modifier.weight(1f),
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
                        modifier = Modifier.fillMaxWidth().testTag("reading-open-mushaf"),
                        colors = androidx.compose.material3.ButtonDefaults.textButtonColors(
                            containerColor = NoorTheme.palette.Emerald50,
                            contentColor = NoorTheme.palette.Emerald700,
                        ),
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

            if (playerState.hasTrack && !(showingMushaf && focus)) {
                PlayerBar(
                    state = playerState,
                    surahName = (surah as? LoadState.Ready)?.value?.name?.takeIf { playerState.surah == surahNumber },
                    ayahCount = if (playerState.surah == surahNumber) ayahCount else 0,
                    controller = recitation,
                    modifier = Modifier
                        .navigationBarsPadding(),
                )
            }
        }
    }
}
