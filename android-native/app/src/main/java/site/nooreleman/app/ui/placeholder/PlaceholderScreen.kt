package site.nooreleman.app.ui.placeholder

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import site.nooreleman.app.ui.theme.MinTouchTarget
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
    /** لو موجودة، بتظهر هنا عشان «مصادر وتراخيص» متبقاش مدفونة. */
    onOpenLicenses: (() -> Unit)? = null,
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
                color = NoorColors.Ink,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(NoorRadius.card))
                    .background(NoorColors.Surface)
                    .border(1.dp, NoorColors.Border, RoundedCornerShape(NoorRadius.card))
                    .padding(NoorSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
            ) {
                Text(
                    text = "قيد البناء",
                    style = MaterialTheme.typography.labelSmall,
                    color = NoorColors.Gold700,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = NoorColors.InkMuted,
                )
                if (onOpenLicenses != null) {
                    Text(
                        text = "مصادر وتراخيص",
                        style = MaterialTheme.typography.labelMedium,
                        color = NoorColors.Emerald500,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = MinTouchTarget)
                            .clickable(onClick = onOpenLicenses)
                            .testTag("open-licenses"),
                    )
                }
            }
        }
    }
}
