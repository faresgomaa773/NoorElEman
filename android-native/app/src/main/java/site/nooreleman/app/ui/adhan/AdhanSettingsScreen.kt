package site.nooreleman.app.ui.adhan

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import site.nooreleman.app.adhan.AdhanSound
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorSpacing

/**
 * «اختار أذانك»: قائمة الأصوات المتاحة، كل واحد بحالته، وتحتها «اختار من
 * جهازك». الأصوات اللي مالها ترخيص مكتوب مش بتوصل للشاشة أصلًا (شوف
 * `AdhanCatalog`)، والترخيص والنسبة بيتكتبوا تحت كل صوت.
 */
@Composable
fun AdhanSettingsScreen(
    state: AdhanSettingsUiState,
    onSelect: (String) -> Unit,
    onPickFromDevice: () -> Unit,
    onClearCustom: () -> Unit,
    onOpenPermissions: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(NoorSpacing.screen)
            .testTag("screen-adhan"),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.md),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "اختار أذانك",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.testTag("adhan-title"),
            )
            Spacer(Modifier.height(NoorSpacing.xs))
            Text(
                text = AdhanSettingsUi.SUBTITLE,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("adhan-subtitle"),
            )
        }

        state.warning?.let { warning ->
            Text(
                text = warning,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(NoorRadius.card))
                    .background(MaterialTheme.colorScheme.errorContainer)
                    .padding(NoorSpacing.md)
                    .testTag("adhan-warning"),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(NoorRadius.card))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(NoorRadius.card))
                .padding(NoorSpacing.sm),
        ) {
            state.rows.forEach { row ->
                SoundRow(
                    sound = row.sound,
                    selected = row.selected,
                    stateLabel = row.stateLabel,
                    onClick = { onSelect(row.sound.id) },
                )
            }
            CustomRow(
                file = state.customFile,
                selected = state.customSelected,
                onPick = onPickFromDevice,
                onClear = onClearCustom,
            )
        }

        Text(
            text = "أذونات الأذان",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .heightIn(min = MinTouchTarget)
                .clickable(onClick = onOpenPermissions)
                .testTag("adhan-open-permissions"),
        )

        Text(
            text = AdhanSettingsUi.LICENCE_NOTE,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("adhan-licence-note"),
        )
    }
}

@Composable
private fun SoundRow(
    sound: AdhanSound,
    selected: Boolean,
    stateLabel: String,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget)
            .clip(RoundedCornerShape(NoorRadius.chip))
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = NoorSpacing.md, vertical = NoorSpacing.sm)
            .testTag("adhan-row-${sound.id}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline,
                        ),
                )
                Spacer(Modifier.width(NoorSpacing.sm))
                Text(
                    text = sound.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = stateLabel,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.testTag("adhan-state-${sound.id}"),
            )
        }
        val licence = sound.license
        if (!licence.isNullOrBlank()) {
            Text(
                text = listOfNotNull(licence, sound.attribution).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = NoorSpacing.lg, top = 2.dp),
            )
        }
    }
}

@Composable
private fun CustomRow(
    file: String?,
    selected: Boolean,
    onPick: () -> Unit,
    onClear: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget)
            .clip(RoundedCornerShape(NoorRadius.chip))
            .clickable(onClick = onPick)
            .padding(horizontal = NoorSpacing.md, vertical = NoorSpacing.sm)
            .testTag("adhan-custom"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (file == null) "اختار من جهازك" else "ملف من جهازك",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = when {
                    selected -> "مختار"
                    file == null -> "اختار"
                    else -> "موقوف"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("adhan-custom-state"),
            )
        }
        if (file != null) {
            Text(
                text = fileName(file),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("adhan-custom-file"),
            )
            Text(
                text = "شيل الملف",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .heightIn(min = MinTouchTarget)
                    .clickable(onClick = onClear)
                    .testTag("adhan-custom-clear"),
            )
        }
    }
}

/** آخر جزء من الـURI عشان يبان اسم الملف بدل المسار كله. */
internal fun fileName(uri: String): String {
    val tail = uri.substringAfterLast('/')
    return tail.substringAfterLast("%2F").ifBlank { uri }
}
