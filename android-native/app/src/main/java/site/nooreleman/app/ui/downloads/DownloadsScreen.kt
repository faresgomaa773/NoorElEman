package site.nooreleman.app.ui.downloads

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import site.nooreleman.app.offline.DownloadProgress
import site.nooreleman.app.offline.DownloadStatus
import site.nooreleman.app.offline.DownloadUnit
import site.nooreleman.app.offline.DownloadsRepository
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorTheme
import androidx.compose.runtime.DisposableEffect
import site.nooreleman.app.audio.SessionRecitationController
import site.nooreleman.app.ui.quran.PlayerBar
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorSpacing
import site.nooreleman.app.ui.theme.arabicDigits

/** تبويب الشاشة: سور أو أجزاء. */
private enum class DownloadsTab(val label: String) {
    Surahs("السور"),
    Juz("الأجزاء"),
}

/**
 * شاشة التحميلات: المستخدم بيشوف المساحة اللي التحميلات واخداها، بيحمّل
 * سورة أو جزء، بيتابع التقدّم، وبيحذف.
 *
 * الصف بيعرض الحجم الفعلي على القرص مش تقدير، والحذف بيرجّع المساحة فورًا.
 */
@Composable
fun DownloadsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    repositoryOverride: DownloadsRepository? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var repository by remember { mutableStateOf(repositoryOverride) }
    var tab by remember { mutableStateOf(DownloadsTab.Surahs) }
    var totalBytes by remember { mutableStateOf(0L) }
    var freeBytes by remember { mutableStateOf(0L) }
    val progress = remember { mutableStateMapOf<String, DownloadProgress>() }

    var player by remember { mutableStateOf<SessionRecitationController?>(null) }
    DisposableEffect(Unit) { onDispose { player?.release() } }
    var working by remember { mutableStateOf<DownloadUnit?>(null) }
    var refresh by remember { mutableStateOf(0) }
    var notice by remember { mutableStateOf("") }
    LaunchedEffect(repositoryOverride) {
        val repo = repositoryOverride ?: withContext(Dispatchers.IO) { DownloadsRepository.open(context) }
        repository = repo
        totalBytes = withContext(Dispatchers.IO) { repo.totalBytes() }
        freeBytes = withContext(Dispatchers.IO) { repo.freeBytes() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NoorTheme.palette.Surface)
            .statusBarsPadding()
            .testTag("downloads-screen"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = NoorSpacing.md, vertical = NoorSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
        ) {
            Box(
                modifier = Modifier
                    .heightIn(min = MinTouchTarget)
                    .clickable(onClick = onBack)
                    .padding(horizontal = NoorSpacing.sm)
                    .testTag("downloads-back"),
                contentAlignment = Alignment.Center,
            ) {
                Text("رجوع", style = MaterialTheme.typography.labelMedium, color = NoorTheme.palette.Emerald500)
            }
            Text(
                text = "التحميلات",
                style = MaterialTheme.typography.titleMedium,
                color = NoorTheme.palette.Ink,
                modifier = Modifier.weight(1f),
            )
        }

        Text(
            text = "المحمّل: ${megabytes(totalBytes)} · المتاح: ${megabytes(freeBytes)}",
            style = MaterialTheme.typography.labelSmall,
            color = NoorTheme.palette.InkSoft,
            modifier = Modifier
                .padding(horizontal = NoorSpacing.md)
                .testTag("downloads-storage"),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = NoorSpacing.md, vertical = NoorSpacing.sm),
            horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
        ) {
            DownloadsTab.entries.forEach { entry ->
                val active = entry == tab
                Text(
                    text = entry.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (active) NoorTheme.palette.Surface else NoorTheme.palette.Ink,
                    modifier = Modifier
                        .background(
                    if (active) NoorTheme.palette.Emerald500 else NoorTheme.palette.SurfaceMuted,
                    RoundedCornerShape(NoorRadius.chip),
                )
                        .clickable { tab = entry }
                        .padding(horizontal = NoorSpacing.md, vertical = NoorSpacing.xs)
                        .testTag("downloads-tab-${entry.name}"),
                )
            }
        }

        val repo = repository
        if (repo == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("بيجهّز…", style = MaterialTheme.typography.bodyMedium, color = NoorTheme.palette.InkSoft)
            }
            return@Column
        }

        val rows = when (tab) {
            DownloadsTab.Surahs -> repo.surahLabels.map { DownloadRow(it.number, it.name, DownloadUnit.Surah(it.number)) }
            DownloadsTab.Juz -> repo.juzNumbers.map { DownloadRow(it, "الجزء $it", DownloadUnit.Juz(it)) }
        }

        player?.let { if (it.state.hasTrack) PlayerBar(it.state, null, it) }
        if (notice.isNotBlank()) Text(notice, Modifier.padding(NoorSpacing.md))
        var sizes by remember(tab) { mutableStateOf<Map<String,Pair<Long,Boolean>>>(emptyMap()) }
        LaunchedEffect(repo,tab,refresh) {
            sizes = withContext(Dispatchers.IO) {
                rows.associate { it.unit.key to (repo.bytes(it.unit) to repo.isComplete(it.unit)) }
            }
            totalBytes = withContext(Dispatchers.IO) { repo.totalBytes() }
            freeBytes = withContext(Dispatchers.IO) { repo.freeBytes() }
        }
        fun execute(unit: DownloadUnit, task: suspend () -> Unit) {
            if (working != null) return
            working = unit
            notice = ""
            scope.launch {
                try { task() }
                catch (e: kotlinx.coroutines.CancellationException) { throw e }
                catch (_: Exception) { notice = "تعذّرت العملية، حاول مرة أخرى." }
                finally {
                    working = null
                    refresh++
                }
            }
        }
        LazyColumn(modifier = Modifier.fillMaxSize().testTag("downloads-list")) {
            items(rows.filter { it.unit.key in sizes }, key = { it.unit.key }) { row ->
                val info = sizes.getValue(row.unit.key)
                DownloadRowView(
                    row = row,
                    progress = progress[row.unit.key],
                    bytes = info.first,
                    complete = info.second,
                    locked = working != null,
                    onCancel = { repo.cancel(row.unit) },
                    onPlay = {
                        execute(row.unit) {
                            val tracks = withContext(Dispatchers.IO) { repo.offlineQueue(row.unit) }
                            if (tracks.isEmpty()) notice = "التنزيل ناقص، استكمل التحميل أولًا."
                            else {
                                val controller = player ?: SessionRecitationController(context).also { player = it }
                                controller.play(tracks, 0)
                            }
                        }
                    },
                    onDownload = {
                        execute(row.unit) {
                            progress[row.unit.key] = withContext(Dispatchers.IO) {
                                repo.download(row.unit) { update ->
                                    scope.launch { progress[row.unit.key] = update }
                                }
                            }
                        }
                    },
                    onDelete = {
                        execute(row.unit) {
                            withContext(Dispatchers.IO) { repo.delete(row.unit) }
                            progress.remove(row.unit.key)
                        }
                    },
                )
            }
        }
    }
}

private data class DownloadRow(val number: Int, val label: String, val unit: DownloadUnit)

@Composable
private fun DownloadRowView(
    row: DownloadRow,
    progress: DownloadProgress?,
    bytes: Long,
    complete: Boolean,
    locked: Boolean,
    onPlay: () -> Unit,
    onCancel: () -> Unit,
    onDownload: () -> Unit,
    onDelete: () -> Unit,
) {
    val busy = progress?.isActive == true
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = NoorSpacing.md, vertical = NoorSpacing.sm)
            .testTag("download-row-${row.unit.key}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
    ) {
        Column(Modifier.weight(1f)) {
            Text(row.label, style = MaterialTheme.typography.bodyMedium, color = NoorTheme.palette.Ink)
            Text(
                text = when {
                    progress?.status == DownloadStatus.Failed && progress.error != null -> errorText(progress)
                    busy -> "بيحمّل… ${(progress.fraction * 100).toInt()}%"
                    complete -> "متاح من غير نت · ${megabytes(bytes)}"
                    bytes > 0 -> "ناقص · ${megabytes(bytes)}"
                    else -> megabytes(0)
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (progress?.status == DownloadStatus.Failed) NoorTheme.palette.Gold700 else NoorTheme.palette.InkSoft,
                modifier = Modifier.testTag("download-status-${row.unit.key}"),
            )
        }
        if (busy) {
            ActionButton("إيقاف", "download-cancel-${row.unit.key}", NoorTheme.palette.Ink, onCancel)
        } else if (locked) {
            Text("…", color = NoorTheme.palette.InkSoft)
        } else if (complete) {
            ActionButton("استمع", "download-play-${row.unit.key}", NoorTheme.palette.Emerald700, onPlay)
            ActionButton("حذف", "download-delete-${row.unit.key}", NoorTheme.palette.InkSoft, onDelete)
        } else {
            ActionButton(if (bytes > 0) "استكمال" else "تحميل", "download-start-${row.unit.key}", NoorTheme.palette.Emerald500, onDownload)
        }
    }
}

@Composable
private fun ActionButton(label: String, tag: String, color: androidx.compose.ui.graphics.Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .heightIn(min = MinTouchTarget)
            .clickable(onClick = onClick)
            .padding(horizontal = NoorSpacing.sm)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

private fun megabytes(bytes: Long): String = arabicDigits(
    when {
        bytes <= 0L -> "0 ميجا"
        bytes < 1024 * 1024 -> "${bytes / 1024} كيلو"
        else -> "${bytes / (1024 * 1024)} ميجا"
    },
)

private fun errorText(progress: DownloadProgress): String = when (val error = progress.error) {
    is site.nooreleman.app.offline.DownloadError.NoSpace ->
        "مفيش مساحة كفاية (محتاج ${megabytes(error.needed)})"
    is site.nooreleman.app.offline.DownloadError.Network -> "النت قطع — اضغط تحميل تكمل"
    is site.nooreleman.app.offline.DownloadError.Corrupt -> "الملف وصل ناقص — جرّب تاني"
    null -> "وقف"
}
