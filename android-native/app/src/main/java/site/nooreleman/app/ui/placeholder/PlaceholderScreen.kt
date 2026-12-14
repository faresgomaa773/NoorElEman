package site.nooreleman.app.ui.placeholder

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Alignment
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import site.nooreleman.app.ui.theme.NoorColors
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorSpacing

/** شاشة مؤقتة بنفس التوكنز، لحد ما الشاشة الحقيقية تتبني في خطوتها. */
@Composable
fun PlaceholderScreen(
    title: String,
    description: String,
    tag: String,
    themeMode: Int = 0,
    onThemeModeChange: (Int) -> Unit = {},
    showThemeSwitch: Boolean = false,
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag(tag)
                .statusBarsPadding()
                .padding(horizontal = NoorSpacing.screen, vertical = NoorSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(NoorSpacing.lg),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(NoorRadius.card))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(NoorRadius.card))
                    .padding(NoorSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
            ) {
                Text(
                    text = "قيد البناء",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (showThemeSwitch) {
                    ThemeModeRow(themeMode = themeMode, onThemeModeChange = onThemeModeChange)
                }
            }
        }
    }
}

/** اختيار الوضع: يتبع النظام، نهاري، ليلي. الاختيار بيتحفظ على الجهاز. */
@Composable
private fun ThemeModeRow(themeMode: Int, onThemeModeChange: (Int) -> Unit) {
    val options = listOf(0 to "النظام", 1 to "نهاري", 2 to "ليلي")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = NoorSpacing.sm)
            .testTag("theme-mode-row"),
        horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
    ) {
        options.forEach { (mode, label) ->
            val selected = themeMode == mode
            Surface(
                onClick = { onThemeModeChange(mode) },
                shape = RoundedCornerShape(NoorRadius.chip),
                color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (selected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .testTag("theme-mode-$mode"),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                    Text(text = label, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}
