package site.nooreleman.app.ui.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import site.nooreleman.app.data.Surah
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorIconSize
import site.nooreleman.app.ui.theme.NoorIcons
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorSpacing
import site.nooreleman.app.ui.theme.NoorTheme
import site.nooreleman.app.ui.theme.arabicDigits

/**
 * هيدر شاشة القراءة وأزراره الدائرية.
 *
 * مفصول من `ReadingScreen.kt` (C6) — نفس الكود منقول زي ما هو.
 */
@Composable
internal fun ReadingHeader(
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
            .background(NoorTheme.palette.Surface)
            .padding(horizontal = NoorSpacing.screen, vertical = NoorSpacing.sm),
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
            horizontalArrangement = Arrangement.SpaceEvenly,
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
internal fun RoundButton(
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
            .background(NoorTheme.palette.Emerald50)
            .border(1.dp, NoorTheme.palette.Border, RoundedCornerShape(NoorRadius.button))
            .testTag(tag)
            .clickable(enabled = enabled, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
