package site.nooreleman.app.ui.qibla

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import site.nooreleman.app.data.PrayerPreferences
import site.nooreleman.app.prayer.PrayerLocation
import site.nooreleman.app.prayer.Qibla
import site.nooreleman.app.qibla.CompassReading
import site.nooreleman.app.qibla.CompassSource
import site.nooreleman.app.qibla.CompassState
import site.nooreleman.app.qibla.SensorCompassSource
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorSpacing
import kotlinx.coroutines.delay
import site.nooreleman.app.ui.theme.arabicDigits
import java.time.ZoneId
import java.util.Locale

/** نصوص شاشة القبلة: درجات بأرقام عربية-هندية وفاصلة عربية. */
object QiblaFormat {
    fun degrees(value: Double): String =
        arabicDigits(String.format(Locale.US, "%.1f", value)).replace('.', '٫') + "°"
}

/** كل اللي شاشة القبلة بتحتاجه لعرض لحظة معيّنة. */
data class QiblaUiState(
    val city: PrayerLocation,
    val bearingDegrees: Double,
    val azimuthDegrees: Float?,
    val compass: CompassState,
) {
    /** الفرق اللي السهم بيلف بيه. صفر لما مفيش قراءة. */
    val turnDegrees: Float
        get() = azimuthDegrees?.let { Qibla.turn(it, bearingDegrees) } ?: 0f

    val bearingText: String get() = QiblaFormat.degrees(bearingDegrees)

    /** الرقم بيتعرض بس لو القراءة موثوقة: رقم انحراف جنب «عايز معايرة» تناقض. */
    val turnText: String get() = if (compass == CompassState.Reliable) {
        QiblaFormat.degrees(turnDegrees.toDouble())
    } else {
        "—"
    }

    /** السهم بيتـرسم بس لو فيه اتجاه صالح. */
    val showNeedle: Boolean get() = compass == CompassState.Reliable && azimuthDegrees != null

    /** في اتجاه القبلة؟ الحالة لازم تكون موثوقة، مش مجرد رقم قريب. */
    val aligned: Boolean
        get() = compass == CompassState.Reliable &&
            azimuthDegrees != null &&
            Qibla.isAligned(azimuthDegrees, bearingDegrees)

    val status: String
        get() = when {
            compass == CompassState.Unavailable ->
                "مفيش بوصلة في الجهاز — القبلة على $bearingText من الشمال"

            compass == CompassState.NeedsCalibration ->
                "البوصلة عايزة معايرة — حرّك التليفون على شكل ٨"

            aligned -> "أنت في اتجاه القبلة"
            else -> "لف التليفون لحد ما السهم يبقى لفوق"
        }
}

object QiblaUi {

    /**
     * الحالة من مدينة المصدر + قراءة البوصلة: الزاوية بتتحسب من إحداثيات
     * المدينة نفسها، والقراءة بتحدد اتجاه الجهاز بس.
     */
    fun state(location: PrayerLocation, reading: CompassReading?): QiblaUiState = QiblaUiState(
        city = location,
        bearingDegrees = Qibla.bearing(location.latitude, location.longitude),
        azimuthDegrees = reading?.azimuthDegrees,
        compass = reading?.state ?: CompassState.Unavailable,
    )
}

/**
 * شاشة القبلة: سهم بيلف بالفرق بين اتجاه الجهاز وزاوية الكعبة، والدرجة مكتوبة
 * بالأرقام، والحالة (موثوقة / عايزة معايرة / مفيش بوصلة) ظاهرة للمستخدم.
 */
@Composable
fun QiblaScreen(
    state: QiblaUiState,
    onBack: () -> Unit = {},
    onCalibrate: () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(NoorSpacing.screen)
            .testTag("screen-qibla"),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "اتجاه القبلة",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            TextButton(
                onClick = onBack,
                modifier = Modifier.heightIn(min = MinTouchTarget).testTag("qibla-back"),
            ) { Text("رجوع") }
        }

        Text(
            text = state.city.name,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("qibla-city"),
        )

        // الدايرة بتاخد الفراغ اللي في النص: علامة الشمال ثابتة فوق، والسهم
        // بيلف بالنسبة لها بالفرق بين اتجاه الجهاز وزاوية القبلة.
        Box(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(1f)
                    .testTag("qibla-dial"),
            ) {
                val ringColor = MaterialTheme.colorScheme.outline
                val needleColor = MaterialTheme.colorScheme.primary
                Canvas(modifier = Modifier.fillMaxSize().testTag("qibla-arrow")) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val radius = size.minDimension / 2f - 6.dp.toPx()
                    drawCircle(
                        color = ringColor,
                        radius = radius,
                        center = center,
                        style = Stroke(width = 2.dp.toPx()),
                    )
                    // علامة الشمال: خط من المركز لفوق.
                    drawLine(
                        color = ringColor,
                        start = center,
                        end = Offset(center.x, center.y - radius),
                        strokeWidth = 3.dp.toPx(),
                    )
                    if (state.showNeedle) {
                        rotate(degrees = state.turnDegrees, pivot = center) {
                            val head = Offset(center.x, center.y - radius * 0.78f)
                            val tailLeft = Offset(center.x - radius * 0.14f, center.y + radius * 0.12f)
                            val tailRight = Offset(center.x + radius * 0.14f, center.y + radius * 0.12f)
                            val path = Path().apply {
                                moveTo(head.x, head.y)
                                lineTo(tailLeft.x, tailLeft.y)
                                lineTo(tailRight.x, tailRight.y)
                                close()
                            }
                            drawPath(path = path, color = needleColor)
                        }
                    }
                }
                Text(
                    text = "ش",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = NoorSpacing.xs)
                        .testTag("qibla-north"),
                )
            }
        }

        Text(
            text = "القبلة ${state.bearingText} من الشمال",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.testTag("qibla-bearing"),
        )
        Text(
            text = "انحراف السهم: ${state.turnText}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("qibla-turn"),
        )
        Text(
            text = state.status,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (state.aligned) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            textAlign = TextAlign.Start,
            modifier = Modifier.fillMaxWidth().testTag("qibla-status"),
        )
        TextButton(
            onClick = onCalibrate,
            modifier = Modifier.fillMaxWidth().heightIn(min = MinTouchTarget).testTag("qibla-calibrate"),
        ) { Text("معايرة البوصلة") }
    }
}

/**
 * المسار: بيقرا المدينة المحفوظة، بيشغّل البوصلة، وبيوقفها لما الشاشة تقفل.
 * زرار المعايرة بيعيد تشغيل المصدر من الأول (تسجيل جديد للحساس).
 */
@Composable
fun QiblaRoute(
    compass: CompassSource? = null,
    preferences: PrayerPreferences? = null,
    onBack: () -> Unit = {},
) {
    val context = LocalContext.current
    val store = remember(context) { preferences ?: PrayerPreferences.open(context) }
    val source = remember(context) { compass ?: SensorCompassSource(context) }
    val deviceZone = remember { ZoneId.systemDefault() }
    var city by remember(store) { mutableStateOf(store.location(deviceZone)) }
    var reading by remember { mutableStateOf<CompassReading?>(null) }
    var calibrateTick by remember { mutableIntStateOf(0) }

    // المدينة بتتقرا تاني كل ثانية: المستخدم بيغيّر المدينة في شاشة المواقيت
    // ويرجع، والقبلة لازم تتبع المدينة المختارة من غير ما يعيد تشغيل التطبيق.
    LaunchedEffect(store) {
        while (true) {
            delay(CITY_REFRESH_MILLIS)
            val fresh = store.location(deviceZone)
            if (fresh.id != city.id) city = fresh
        }
    }

    DisposableEffect(source, calibrateTick) {
        val stop = source.start { reading = it }
        onDispose { stop() }
    }

    QiblaScreen(
        state = QiblaUi.state(city, reading),
        onBack = onBack,
        onCalibrate = { calibrateTick++ },
    )
}

/** كل قد إيه بنقرا المدينة المختارة تاني (بالمللي ثانية). */
internal const val CITY_REFRESH_MILLIS = 1_000L
