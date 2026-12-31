package site.nooreleman.app.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag

@Composable
internal fun SectionBanner(title: String, tag: String, back: (() -> Unit)? = null,
    detail: String? = null, detailTag: String = "$tag-count", fraction: Float? = null) {
    val p = NoorTheme.palette
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(NoorRadius.card))
        .background(Brush.horizontalGradient(listOf(p.HeroStart,p.HeroEnd))).noorHorizon(quiet = true)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = NoorSpacing.lg, vertical = NoorSpacing.sm),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm)) {
            Column(Modifier.weight(1f).heightIn(min = MinTouchTarget), verticalArrangement = Arrangement.Center) {
                Text(title, Modifier.testTag("$tag-title"), color = p.OnPanel, style = MaterialTheme.typography.titleLarge)
                if (detail != null) Text(detail,Modifier.testTag(detailTag),color = p.AccentOnEmerald,
                    style = MaterialTheme.typography.bodyMedium)
                if (fraction != null) LinearProgressIndicator(progress = { fraction.coerceIn(0f,1f) },
                    modifier = Modifier.fillMaxWidth().padding(vertical = NoorSpacing.sm),
                    color = p.AccentOnEmerald, trackColor = p.OnPanel.copy(alpha = 0.18f))
            }
            if (back != null) TextButton(onClick = back,
                modifier = Modifier.heightIn(min = MinTouchTarget).testTag("$tag-back"),
                colors = ButtonDefaults.textButtonColors(contentColor = p.OnPanel, containerColor = p.OnPanel.copy(alpha = 0.12f))) {
                Text("رجوع")
            }
        }
    }
}
