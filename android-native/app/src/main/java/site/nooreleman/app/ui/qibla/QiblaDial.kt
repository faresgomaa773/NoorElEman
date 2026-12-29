package site.nooreleman.app.ui.qibla

import android.provider.Settings
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import site.nooreleman.app.prayer.Qibla
import site.nooreleman.app.qibla.CompassSmoother
import site.nooreleman.app.qibla.QiblaDial
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * بوصلة مدرّجة حقيقية.
 *
 * الواجهة (العلامات والاتجاهات) بتلف مع اتجاه الجهاز، وعلامة الكعبة مرسومة
 * على الواجهة عند زاوية القبلة — فالمستخدم بيلف التليفون لحد ما العلامة تيجي
 * فوق. الحركة: تنعيم للقراءة + أقصر طريق + spring، وبتتحول لحركة فورية لو
 * المستخدم مفعّل «تقليل الحركة» في النظام.
 */
@Composable
fun QiblaDialView(
    state: QiblaUiState,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val reduceMotion = remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val measurer = rememberTextMeasurer()

    // اتجاه الواجهة: بنجمّع أقصر فرق كل قراءة، فالزاوية بتفضل متصلة (مش بتقفز
    // من ٣٥٩ لـ١) والأنيميشن بيمشي في أقصر طريق لوحده.
    var displayAzimuth by remember(state.showNeedle) { mutableFloatStateOf(if (state.showNeedle) state.azimuthDegrees ?: 0f else 0f) }
    androidx.compose.runtime.LaunchedEffect(state.showNeedle, state.azimuthDegrees) {
        val raw = state.azimuthDegrees?.takeIf { state.showNeedle } ?: return@LaunchedEffect
        displayAzimuth += Qibla.turn(displayAzimuth, raw.toDouble())
    }
    val animatedAzimuth by animateFloatAsState(
        targetValue = if (state.showNeedle) displayAzimuth else 0f,
        animationSpec = if (reduceMotion || !state.showNeedle) {
            snap()
        } else {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
        },
        label = "azimuth",
    )

    val aligned = state.showNeedle && abs(QiblaDial.markerScreenAngle(animatedAzimuth, state.bearingDegrees)) <=
        Qibla.ALIGN_TOLERANCE_DEGREES
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseValue",
    )

    val ringColor = MaterialTheme.colorScheme.outline
    val tickColor = MaterialTheme.colorScheme.onSurfaceVariant
    val kaabaColor = MaterialTheme.colorScheme.primary
    val alignedColor = MaterialTheme.colorScheme.secondary
    val needleColor = MaterialTheme.colorScheme.onSurface

    Box(modifier = modifier.fillMaxSize().testTag("qibla-dial")) {
        Canvas(modifier = Modifier.fillMaxSize().testTag("qibla-arrow")) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension / 2f - 10.dp.toPx()
            drawCircle(ringColor, radius, center, style = Stroke(2.dp.toPx()))
            if (aligned) {
                // نبضة خفيفة على الحلقة لما يبقى على القبلة (مش لون بس).
                drawCircle(
                    color = alignedColor.copy(alpha = 0.25f + 0.45f * pulse),
                    radius = radius - 2.dp.toPx() - 3.dp.toPx() * pulse,
                    center = center,
                    style = Stroke(3.dp.toPx()),
                )
            }
            drawTicks(center, radius, animatedAzimuth, tickColor)
            drawCardinals(center, radius, animatedAzimuth, tickColor, measurer)
            // إبرة الجهاز ثابتة لفوق: رأس مثلث + مؤخرة خط رفيع.
            if (state.showNeedle) drawNeedle(center, radius, needleColor)
            // علامة الكعبة على الواجهة عند زاوية القبلة.
            if (state.bearingDegrees >= 0) {
                drawKaaba(
                    center = center,
                    radius = radius,
                    screenAngle = QiblaDial.markerScreenAngle(animatedAzimuth, state.bearingDegrees),
                    color = if (aligned) alignedColor else kaabaColor,
                )
            }
        }
    }
}

/** نقطة على الحلقة: ٠° فوق، موجب مع عقارب الساعة. */
private fun pointOn(center: Offset, radius: Float, angleDegrees: Float): Offset {
    val rad = Math.toRadians((angleDegrees - 90f).toDouble())
    return Offset(
        x = center.x + radius * cos(rad).toFloat(),
        y = center.y + radius * sin(rad).toFloat(),
    )
}

private fun DrawScope.drawTicks(center: Offset, radius: Float, azimuth: Float, color: androidx.compose.ui.graphics.Color) {
    var dialAngle = 0
    while (dialAngle < 360) {
        val screenAngle = dialAngle - azimuth
        val major = dialAngle % QiblaDial.MAJOR_STEP_DEGREES == 0
        val length = if (major) 16.dp.toPx() else 8.dp.toPx()
        drawLine(
            color = color,
            start = pointOn(center, radius - length, screenAngle),
            end = pointOn(center, radius, screenAngle),
            strokeWidth = if (major) 2.5.dp.toPx() else 1.5.dp.toPx(),
        )
        dialAngle += QiblaDial.TICK_STEP_DEGREES
    }
}

private fun DrawScope.drawCardinals(
    center: Offset,
    radius: Float,
    azimuth: Float,
    color: androidx.compose.ui.graphics.Color,
    measurer: TextMeasurer,
) {
    QiblaDial.CARDINALS.forEach { (angle, label) ->
        val screenAngle = angle - azimuth
        val at = pointOn(center, radius - 30.dp.toPx(), screenAngle)
        val layout = measurer.measure(
            text = label,
            style = TextStyle(color = color, fontSize = 12.sp),
        )
        drawText(
            textLayoutResult = layout,
            topLeft = Offset(at.x - layout.size.width / 2f, at.y - layout.size.height / 2f),
        )
    }
}

private fun DrawScope.drawNeedle(center: Offset, radius: Float, color: androidx.compose.ui.graphics.Color) {
    // إبرة واحدة متصلة بتعدّي على المحور: رأس مثلث + ساق + قرص صغير في النص
    // يربطهم. (قبل كده كان الرأس والذيل منفصلين وكان فيه فراغ بينهم.)
    val tip = pointOn(center, radius * 0.72f, 0f)
    val baseLeft = pointOn(center, radius * 0.18f, -9f)
    val baseRight = pointOn(center, radius * 0.18f, 9f)
    val head = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(baseLeft.x, baseLeft.y)
        lineTo(baseRight.x, baseRight.y)
        close()
    }
    drawPath(head, color)
    // الساق: من قاعدة الرأس للمحور، ومن المحور للخلف — خط واحد متصل.
    drawLine(color = color, start = center, end = pointOn(center, radius * 0.20f, 0f), strokeWidth = 4.dp.toPx())
    drawLine(color = color, start = center, end = pointOn(center, radius * 0.42f, 180f), strokeWidth = 4.dp.toPx())
    // قرص المحور.
    drawCircle(color = color, radius = 5.dp.toPx(), center = center)
    drawCircle(color = androidx.compose.ui.graphics.Color.White, radius = 2.dp.toPx(), center = center)
}

/** أيقونة الكعبة: بيت بغطاء وباب — مش مربع. */
private fun DrawScope.drawKaaba(
    center: Offset,
    radius: Float,
    screenAngle: Float,
    color: androidx.compose.ui.graphics.Color,
) {
    val at = pointOn(center, radius * 0.80f, screenAngle)
    val size = 22.dp.toPx()
    // هالة فاتحة عشان العلامة تبان فوق أي حاجة تحتها (الإبرة مثلًا).
    drawCircle(
        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.9f),
        radius = size * 0.85f,
        center = at,
    )
    // الأيقونة بتتحرك مكانها بس، مش بتلف: بيت مايل بيبان غلط.
    run {
        // البيت: مستطيل.
        val bodyTop = at.y - size * 0.15f
        val bodyBottom = at.y + size * 0.45f
        drawRect(
            color = color,
            topLeft = Offset(at.x - size * 0.5f, bodyTop),
            size = Size(size, bodyBottom - bodyTop),
        )
        // الغطاء: مثلث فوق البيت.
        val roof = Path().apply {
            moveTo(at.x, at.y - size * 0.62f)
            lineTo(at.x + size * 0.6f, bodyTop)
            lineTo(at.x - size * 0.6f, bodyTop)
            close()
        }
        drawPath(roof, color)
        // الباب: شق فاتح في النص.
        drawRect(
            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.9f),
            topLeft = Offset(at.x - size * 0.12f, at.y + size * 0.12f),
            size = Size(size * 0.24f, size * 0.33f),
        )
    }
}
