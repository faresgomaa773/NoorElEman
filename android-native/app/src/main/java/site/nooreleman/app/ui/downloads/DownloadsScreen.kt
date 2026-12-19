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
import site.nooreleman.app.ui.theme.NoorColors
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

    LaunchedEffect(repositoryOverride) {
        val repo = repositoryOverride ?: withContext(Dispatchers.IO) { DownloadsRepository.open(context) }
        repository = repo
        totalBytes = withContext(Dispatchers.IO) { repo.totalBytes() }
        freeBytes = withContext(Dispatchers.IO) { repo.freeBytes() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(NoorColors.Surface)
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
                Text("رجوع", style = MaterialTheme.typography.labelMedium, color = NoorColors.Emerald500)
            }
            Text(
                text = "التحميلات",
                style = MaterialTheme.typography.titleMedium,
                color = NoorColors.Ink,
                modifier = Modifier.weight(1f),
            )
        }

        Text(
            text = "المحمّل: ${megabytes(totalBytes)} · المتاح: ${megabytes(freeBytes)}",
            style = MaterialTheme.typography.labelSmall,
            color = NoorColors.InkSoft,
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
                    color = if (active) NoorColors.Surface else NoorColors.Ink,
                    modifier = Modifier
                        .background(
                    if (active) NoorColors.Emerald500 else NoorColors.SurfaceMuted,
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
                Text("بيجهّز…", style = MaterialTheme.typography.bodyMedium, color = NoorColors.InkSoft)
            }
            return@Column
        }

        val rows = when (tab) {
            DownloadsTab.Surahs -> repo.surahLabels.map { DownloadRow(it.number, it.name, DownloadUnit.Surah(it.number)) }
            DownloadsTab.Juz -> repo.juzNumbers.map { DownloadRow(it, "الجزء $it", DownloadUnit.Juz(it)) }
        }

        LazyColumn(modifier = Modifier.fillMaxSize().testTag("downloads-list")) {
            items(rows, key = { it.unit.key }) { row ->
                DownloadRowView(
                    row = row,
                    progress = progress[row.unit.key],
                    bytes = repo.bytes(row.unit),
                    complete = repo.isComplete(row.unit),
                    onDownload = {
                        scope.launch {
                            repo.download(row.unit) { update ->
                                progress[row.unit.key] = update
                            }
                            totalBytes = withContext(Dispatchers.IO) { repo.totalBytes() }
                            freeBytes = withContext(Dispatchers.IO) { repo.freeBytes() }
                        }
                    },
                    onDelete = {
                        scope.launch {
                            withContext(Dispatchers.IO) { repo.delete(row.unit) }
                            progress.remove(row.unit.key)
                            totalBytes = withContext(Dispatchers.IO) { repo.totalBytes() }
                            freeBytes = withContext(Dispatchers.IO) { repo.freeBytes() }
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
            Text(row.label, style = MaterialTheme.typography.bodyMedium, color = NoorColors.Ink)
            Text(
                text = when {
                    progress?.status == DownloadStatus.Failed && progress.error != null -> errorText(progress)
                    busy -> "بيحمّل… ${(progress.fraction * 100).toInt()}%"
                    complete -> "متاح من غير نت · ${megabytes(bytes)}"
                    bytes > 0 -> "ناقص · ${megabytes(bytes)}"
                    else -> megabytes(0)
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (progress?.status == DownloadStatus.Failed) NoorColors.Gold700 else NoorColors.InkSoft,
                modifier = Modifier.testTag("download-status-${row.unit.key}"),
            )
        }
        if (busy) {
            Text("…", style = MaterialTheme.typography.labelMedium, color = NoorColors.InkSoft)
        } else if (complete) {
            ActionButton("حذف", "download-delete-${row.unit.key}", NoorColors.InkSoft, onDelete)
        } else {
            ActionButton("تحميل", "download-start-${row.unit.key}", NoorColors.Emerald500, onDownload)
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
