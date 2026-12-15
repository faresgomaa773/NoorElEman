package site.nooreleman.app.ui.prayer

import android.content.Context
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import site.nooreleman.app.data.PrayerPreferences
import site.nooreleman.app.prayer.HijriDates
import site.nooreleman.app.prayer.NextPrayer
import site.nooreleman.app.prayer.Prayer
import site.nooreleman.app.prayer.PrayerCalculator
import site.nooreleman.app.prayer.PrayerCities
import site.nooreleman.app.prayer.PrayerDay
import site.nooreleman.app.prayer.PrayerLocation
import site.nooreleman.app.prayer.PrayerSchedule
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorSpacing
import java.time.Instant
import java.time.ZoneId

/** كل اللي الشاشة بتحتاجه لعرض لحظة معيّنة. */
data class PrayerUiState(
    val location: PrayerLocation,
    val day: PrayerDay,
    /** اليوم اللي الصلاة القادمة بتقع فيه — ممكن يكون بكرة (بعد العشاء) أو النهارده. */
    val nextDay: PrayerDay?,
    val next: NextPrayer?,
    val hijri: String?,
    val gregorian: String,
    val weekday: String,
) {
    /**
     * سطر التاريخ في الكارت: اليوم والهجري. لو التقويم الهجري مش متاح على
     * الجهاز بيفضل اسم اليوم لوحده، والميلادي مطبوع في سطر تحته على أي حال.
     */
    val dateLine: String get() = hijri?.let { "$weekday · $it" } ?: weekday
}

object PrayerUi {

    /**
     * حالة الشاشة للحظة معيّنة. بترجع null لو الشمس مش بتشرق ولا تغرب في المكان
     * ده (جوه الدائرة القطبية)، عشان الشاشة تقول إن المواقيت مش متاحة بدل ما
     * تعرض أرقام غلط.
     *
     * كل حقول الحالة — اليوم الميلادي، التاريخ الهجري، اسم اليوم، والصلاة القادمة
     * والعدّاد — بتتكوّن من نفس `now` ومن نفس المنطقة الزمنية بتاعة المدينة.
     * مفيش حقل هنا بياخد وقته من ساعة تانية، عشان مايحصلش تناقض بين اليوم
     * الميلادي والهجري واسم اليوم.
     */
    fun state(location: PrayerLocation, now: Instant): PrayerUiState? {
        val today = now.atZone(location.zone).toLocalDate()
        val days = PrayerCalculator.days(location, today.minusDays(1), 3)
        val day = days.firstOrNull { it.date == today } ?: return null
        val next = PrayerSchedule.next(days, now)
        // اليوم بيتحدد من لحظة الصلاة نفسها، مش من «النهارده»: بعد العشاء الصلاة
        // القادمة فجر بكرة، ولو الليلة دي فيها تغيير توقيت فالساعة بتتغيّر معاها.
        val nextDay = next?.let { upcoming ->
            val date = upcoming.at.atZone(location.zone).toLocalDate()
            days.firstOrNull { it.date == date }
        }
        return PrayerUiState(
            location = location,
            day = day,
            nextDay = nextDay,
            next = next,
            hijri = PrayerFormat.hijri(HijriDates.label(today)),
            gregorian = PrayerFormat.gregorian(today),
            weekday = PrayerFormat.weekday(today),
        )
    }
}

/**
 * مسار الشاشة: بيقرا المدينة المحفوظة، بيحدّث الساعة كل ثانية، وبيحفظ أي
 * مدينة يختارها المستخدم.
 */
@Composable
fun PrayerRoute(
    clock: () -> Instant = { Instant.now() },
    tickMillis: Long = 1_000L,
    preferences: PrayerPreferences? = null,
    openPreferences: (Context) -> PrayerPreferences = { PrayerPreferences.open(it) },
) {
    val context = LocalContext.current
    // القيمة الافتراضية بتتحسب مع كل recomposition، والمسار ده بيعيد الرسم كل
    // ثانية — فلو فتحنا التفضيلات جوه توقيع الدالة، الحالة بتتبني من جديد كل
    // ثانية. بنفتحها مرة واحدة وبنحتفظ بيها.
    val store = remember(preferences, context) { preferences ?: openPreferences(context) }
    val deviceZone = remember { ZoneId.systemDefault() }
    var location by remember(store) { mutableStateOf(store.location(deviceZone)) }
    var now by remember { mutableStateOf(clock()) }

    if (tickMillis > 0L) {
        LaunchedEffect(tickMillis) {
            while (true) {
                delay(tickMillis)
                now = clock()
            }
        }
    }

    PrayerScreen(
        state = PrayerUi.state(location, now),
        selected = location,
        onSelectCity = { city ->
            location = city
            store.select(city)
        },
    )
}

/**
 * شاشة مواقيت الصلاة: كارت علوي فيه الصلاة القادمة والعدّاد، وبعده الصلوات الست
 * بمواقيتها، وسطر ثابت بيقول الطريقة والمصدر.
 */
@Composable
fun PrayerScreen(
    state: PrayerUiState?,
    selected: PrayerLocation,
    onSelectCity: (PrayerLocation) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(NoorSpacing.screen)
            .testTag("screen-prayer"),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.md),
    ) {
        if (state == null) {
            UnavailableCard(selected)
        } else {
            NextPrayerCard(state = state, onSelectCity = onSelectCity)
            PrayerRowsCard(state)
            MethodLine()
        }
    }
}

@Composable
private fun NextPrayerCard(state: PrayerUiState, onSelectCity: (PrayerLocation) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NoorRadius.card))
            .background(MaterialTheme.colorScheme.primary)
            .padding(NoorSpacing.lg),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "مواقيت الصلاة",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(Modifier.height(NoorSpacing.xs))
                Text(
                    text = state.dateLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f),
                    modifier = Modifier.testTag("prayer-hijri"),
                )
                Text(
                    text = state.gregorian,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.6f),
                    modifier = Modifier.testTag("prayer-gregorian"),
                )
            }
            CityPicker(selected = state.location, onSelectCity = onSelectCity)
        }

        val next = state.next
        if (next != null) {
            Spacer(Modifier.height(NoorSpacing.xl))
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "الصلاة القادمة",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f),
                )
                Text(
                    text = PrayerFormat.name(next.prayer),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("prayer-next-name"),
                )
                Text(
                    text = PrayerFormat.clock(
                        (state.nextDay ?: state.day).localTime(next.prayer, state.location.zone),
                    ),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("prayer-next-time"),
                )
                Spacer(Modifier.height(NoorSpacing.md))
                Text(
                    text = PrayerFormat.countdown(next.remaining),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("prayer-countdown"),
                )
                Spacer(Modifier.height(NoorSpacing.md))
                ProgressBar(progress = next.progress)
            }
        }
    }
}

@Composable
private fun ProgressBar(progress: Float) {
    val fraction = progress.coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f))
            .testTag("prayer-progress"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .height(4.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondary),
        )
    }
}

@Composable
private fun PrayerRowsCard(state: PrayerUiState) {
    val nextPrayer = state.next?.prayer
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NoorRadius.card))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(NoorRadius.card))
            .padding(NoorSpacing.sm),
    ) {
        Prayer.entries.forEach { prayer ->
            PrayerRow(
                prayer = prayer,
                clock = PrayerFormat.clock(state.day.localTime(prayer, state.location.zone)),
                active = prayer == nextPrayer,
            )
        }
    }
}

@Composable
private fun PrayerRow(prayer: Prayer, clock: String, active: Boolean) {
    val isPrayer = prayer.isPrayer
    // الشروق مش صلاة: أصغر وأهدى، ومن غير نقطة الصلاة.
    val nameColor = if (isPrayer) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
    }
    val clockColor = when {
        active -> MaterialTheme.colorScheme.onPrimaryContainer
        isPrayer -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget)
            .clip(RoundedCornerShape(NoorRadius.chip))
            .background(if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
            .padding(horizontal = NoorSpacing.md, vertical = NoorSpacing.sm)
            .testTag("prayer-row-${prayer.name.lowercase()}"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isPrayer) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(if (active) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline)
                        .testTag("prayer-dot-${prayer.name.lowercase()}"),
                )
                Spacer(Modifier.width(NoorSpacing.sm))
            }
            Text(
                text = PrayerFormat.name(prayer),
                style = if (isPrayer) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                color = nameColor,
            )
        }
        Text(
            text = clock,
            style = if (isPrayer) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.bodyMedium,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
            color = clockColor,
        )
    }
}

@Composable
private fun MethodLine() {
    Text(
        text = "طريقة الحساب: أم القرى · محسوبة على الجهاز بدون نت",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = NoorSpacing.sm)
            .testTag("prayer-method"),
    )
}

@Composable
private fun CityPicker(selected: PrayerLocation, onSelectCity: (PrayerLocation) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Text(
            text = selected.name,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .heightIn(min = MinTouchTarget)
                .clip(RoundedCornerShape(NoorRadius.chip))
                .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.12f))
                .clickable { expanded = true }
                .padding(horizontal = NoorSpacing.md, vertical = NoorSpacing.sm)
                .testTag("prayer-city"),
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            PrayerCities.all.forEach { city ->
                DropdownMenuItem(
                    text = { Text(city.name) },
                    onClick = {
                        expanded = false
                        onSelectCity(city)
                    },
                    modifier = Modifier.testTag("prayer-city-${city.id}"),
                )
            }
        }
    }
}

@Composable
private fun UnavailableCard(selected: PrayerLocation) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NoorRadius.card))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(NoorRadius.card))
            .padding(NoorSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "تعذّر حساب المواقيت لـ${selected.name}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("prayer-unavailable"),
        )
        Spacer(Modifier.height(NoorSpacing.sm))
        Text(
            text = "جرّب تختار مدينة تانية.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
