package site.nooreleman.app.ui.mushaf

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import site.nooreleman.app.data.MushafIndex
import site.nooreleman.app.data.QuranDatabase
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorTheme
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorSpacing
import site.nooreleman.app.ui.theme.arabicDigits

enum class MushafIndexTab(val label: String) {
    Juz("الأجزاء"),
    Surahs("السور"),
}

/**
 * فهرس صفحات المصحف: رقم صفحة مباشر (١–٦٠٤)، أو تصفّح بالجزء (٣٠) أو بالسورة (١١٤).
 * كل اختيار بيفتح **صفحة المصحف الحقيقية** من `page_lines` — نفس الأرقام اللي
 * `MushafIndexGateTest` بيتأكد منها.
 */
@Composable
fun MushafIndexScreen(
    onBack: () -> Unit,
    onOpenPage: (Int) -> Unit,
    initialTab: MushafIndexTab = MushafIndexTab.Juz,
) {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(initialTab) }
    var query by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var juzPages by remember { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var surahPages by remember { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var surahNames by remember { mutableStateOf<Map<Int, String>>(emptyMap()) }
    var juzAyahs by remember { mutableStateOf<Map<Int, Int>>(emptyMap()) }
    var surahAyahs by remember { mutableStateOf<Map<Int, Int>>(emptyMap()) }

    LaunchedEffect(Unit) {
        val loaded = withContext(Dispatchers.IO) {
            QuranDatabase.open(context).use { db ->
                Quad(
                    MushafIndex.juzPages(db),
                    MushafIndex.surahPages(db),
                    db.surahs().associate { it.number to it.name },
                    db.juz().associate { it.number to it.ayahCount } to db.surahs().associate { it.number to it.ayahCount },
                )
            }
        }
        juzPages = loaded.juzPages
        surahPages = loaded.surahPages
        surahNames = loaded.surahNames
        juzAyahs = loaded.counts.first
        surahAyahs = loaded.counts.second
    }

    Surface(modifier = Modifier.fillMaxSize(), color = NoorTheme.palette.Background) {
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().testTag("screen-mushaf-index")) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = NoorSpacing.sm, vertical = NoorSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("mushaf-index-back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = NoorTheme.palette.Ink)
                }
                Text(
                    "فهرس المصحف",
                    style = MaterialTheme.typography.titleLarge,
                    color = NoorTheme.palette.Ink,
                    modifier = Modifier.padding(start = NoorSpacing.xs),
                )
            }

            PageJumpCard(
                query = query,
                error = error,
                onQueryChange = {
                    query = it
                    error = null
                },
                onOpen = {
                    val page = MushafIndex.parsePage(query)
                    if (page == null) {
                        error = "اكتب رقم صفحة من ${arabicDigits("1")} إلى ${arabicDigits("604")}"
                    } else {
                        error = null
                        onOpenPage(page)
                    }
                },
            )

            TabRow(tab = tab, onSelect = { tab = it })

            LazyColumn(
                modifier = Modifier.fillMaxSize().testTag("mushaf-index-list"),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = NoorSpacing.lg,
                    end = NoorSpacing.lg,
                    bottom = NoorSpacing.xl,
                ),
                verticalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
            ) {
                when (tab) {
                    MushafIndexTab.Juz -> items((1..MushafIndex.JUZ_COUNT).toList()) { number ->
                        val page = juzPages[number]
                        IndexRow(
                            title = "الجزء ${arabicDigits(number.toString())}",
                            subtitle = if (page != null) "صفحة ${arabicDigits(page.toString())}" else "—",
                            trailing = juzAyahs[number]?.let { "${arabicDigits(it.toString())} آية" },
                            enabled = page != null,
                            tag = "mushaf-index-juz-$number",
                            onClick = { page?.let(onOpenPage) },
                        )
                    }

                    MushafIndexTab.Surahs -> items((1..MushafIndex.SURAH_COUNT).toList()) { number ->
                        val page = surahPages[number]
                        IndexRow(
                            title = surahNames[number]?.let { "سورة $it" } ?: "سورة ${arabicDigits(number.toString())}",
                            subtitle = if (page != null) "صفحة ${arabicDigits(page.toString())}" else "—",
                            trailing = surahAyahs[number]?.let { "${arabicDigits(it.toString())} آية" },
                            enabled = page != null,
                            tag = "mushaf-index-surah-$number",
                            onClick = { page?.let(onOpenPage) },
                        )
                    }
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(val juzPages: A, val surahPages: B, val surahNames: C, val counts: D)

@Composable
private fun PageJumpCard(
    query: String,
    error: String?,
    onQueryChange: (String) -> Unit,
    onOpen: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = NoorSpacing.lg, vertical = NoorSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
    ) {
        Text(
            "افتح صفحة برقمها (${arabicDigits("1")}–${arabicDigits("604")})",
            style = MaterialTheme.typography.labelLarge,
            color = NoorTheme.palette.InkSoft,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                isError = error != null,
                placeholder = { Text(arabicDigits("1")) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f).testTag("mushaf-index-page-input"),
            )
            Button(
                onClick = onOpen,
                modifier = Modifier.heightIn(min = MinTouchTarget).testTag("mushaf-index-open"),
            ) {
                Text("افتح")
            }
        }
        if (error != null) {
            Text(
                error,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.testTag("mushaf-index-page-error"),
            )
        }
    }
}

@Composable
private fun TabRow(tab: MushafIndexTab, onSelect: (MushafIndexTab) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = NoorSpacing.lg, vertical = NoorSpacing.xs)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
    ) {
        MushafIndexTab.entries.forEach { entry ->
            val selected = entry == tab
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = MinTouchTarget)
                    .clip(RoundedCornerShape(NoorRadius.chip))
                    .background(if (selected) NoorTheme.palette.Emerald700 else NoorTheme.palette.SurfaceMuted)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(entry) })
                    .testTag("mushaf-index-tab-${entry.name.lowercase()}"),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    entry.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) NoorTheme.palette.PrimaryForeground else NoorTheme.palette.InkSoft,
                )
            }
        }
    }
}

@Composable
private fun IndexRow(
    title: String,
    subtitle: String,
    trailing: String?,
    enabled: Boolean,
    tag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget)
            .clip(RoundedCornerShape(NoorRadius.button))
            .background(NoorTheme.palette.Surface)
            .border(1.dp, NoorTheme.palette.Border, RoundedCornerShape(NoorRadius.button))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = NoorSpacing.lg, vertical = NoorSpacing.sm)
            .testTag(tag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            style = MaterialTheme.typography.bodyLarge,
            color = NoorTheme.palette.Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
            if (trailing != null) {
                Text(trailing, style = MaterialTheme.typography.labelSmall, color = NoorTheme.palette.InkMuted)
            }
            Text(subtitle, style = MaterialTheme.typography.labelLarge, color = NoorTheme.palette.Emerald700)
        }
    }
}
