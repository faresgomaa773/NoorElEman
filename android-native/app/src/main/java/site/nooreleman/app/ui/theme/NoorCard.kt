package site.nooreleman.app.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * البطاقة المشتركة: نفس شكل بطاقات الموقع.
 *
 * - السطح والحد والزوايا من التوكنز (`colorScheme.surface` / `outline` /
 *   `NoorRadius.card`) — مفيش قيمة مكتوبة بإيد.
 * - الظل من `NoorElevation.soft` اللي متولّد من `--shadow-1` في CSS الموقع.
 * - الحركة: عند الضغط بس (مفيش hover على اللمس)، بنفس مدة الموقع
 *   (`NoorMotion.durationMillis`) وبنفس الإحساس (تصغير خفيف + ظل أعلى).
 */
@Composable
fun NoorCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: Shape = RoundedCornerShape(NoorRadius.card),
    elevation: Dp = NoorElevation.soft,
    pressedElevation: Dp = NoorElevation.medium,
    content: @Composable ColumnScope.() -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val millis = if (LocalReaderOptions.current?.motion == false) 0 else NoorMotion.durationMillis
    val scale by animateFloatAsState(
        targetValue = if (pressed) PRESSED_SCALE else 1f,
        animationSpec = tween(durationMillis = millis, easing = FastOutSlowInEasing),
        label = "card-press-scale",
    )
    val shadow by animateFloatAsState(
        targetValue = (if (pressed) pressedElevation else elevation).value,
        animationSpec = tween(durationMillis = millis, easing = FastOutSlowInEasing),
        label = "card-press-elevation",
    )

    Surface(
        modifier = modifier.scale(scale),
        shape = shape,
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = shadow.dp,
        onClick = onClick ?: {},
        enabled = onClick != null,
        interactionSource = interaction,
    ) {
        Column(content = content)
    }
}

/**
 * تصغير بسيط عند الضغط. الموقع بيحرّك الكارت لأعلى ٤ بكسل عند الـhover؛
 * على اللمس مفيش hover، فبنستخدم تصغير ٠٫٩٩ كإحساس مقارب بدل حركة مش موجودة.
 */
private const val PRESSED_SCALE = 0.99f
