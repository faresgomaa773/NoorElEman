package site.nooreleman.app.ui.prayer

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import site.nooreleman.app.data.PrayerPreferences
import site.nooreleman.app.prayer.HijriDates
import site.nooreleman.app.prayer.NextPrayer
import site.nooreleman.app.prayer.Prayer
import site.nooreleman.app.prayer.PrayerCalculator
import site.nooreleman.app.data.SettingsPreferences
import site.nooreleman.app.prayer.CalculationMethodId
import site.nooreleman.app.prayer.CalculationMethods
import site.nooreleman.app.prayer.PrayerCities
import site.nooreleman.app.prayer.PrayerDay
import site.nooreleman.app.prayer.PrayerLocation
import site.nooreleman.app.prayer.PrayerParams
import site.nooreleman.app.prayer.PrayerSchedule
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorElevation
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorSpacing
import site.nooreleman.app.ui.theme.NoorTheme
import site.nooreleman.app.ui.theme.arabicDigits
import java.time.Instant
import java.time.ZoneId

/** الملاحظة اللي بتقول إن الهجري تقويم أم القرى المنشور، مش رؤية. */
internal const val HijriSourceNote = "حسب تقويم أم القرى"

/**
 * سطر التاريخ الهجري ومعه الملاحظة بأقواس صغيرة على نفس السطر:
 * «الثلاثاء · ٦ رجب ١٤٤٨ (حسب تقويم أم القرى)». الملاحظة أصغر من التاريخ
 * (10sp مقابل 12sp) وأطموس، عشان تفضل ملاحظة مش جزء من التاريخ.
 */
internal fun hijriLine(state: PrayerUiState): AnnotatedString = buildAnnotatedString {
    append(state.dateLine)
    if (state.hijri != null) {
        append(" (")
        withStyle(SpanStyle(fontSize = HijriSourceNoteSize)) { append(HijriSourceNote) }
        append(")")
    }
}

/** حجم الملاحظة: أصغر من سطر التاريخ (12sp) بدرجة. */
internal val HijriSourceNoteSize = 10.sp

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

/** إزاحة دقائق على كل مواقيت اليوم — نفس اللي المستخدم شايفه. */
private fun PrayerDay.shifted(minutes: Int): PrayerDay =
    if (minutes == 0) {
        this
    } else {
        copy(times = times.mapValues { (_, at) -> at.plusSeconds(minutes * 60L) })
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
    fun state(
        location: PrayerLocation,
        now: Instant,
        params: PrayerParams = PrayerParams.UmmAlQura,
        adhanOffsetMinutes: Int = 0,
    ): PrayerUiState? {
        val today = now.atZone(location.zone).toLocalDate()
        // الإزاحة بتتطبق قبل حساب «الصلاة القادمة» والعدّاد، عشان اللي بيتعرض
        // في الجدول هو نفسه اللي العدّاد بيعدّ له.
        val days = PrayerCalculator.days(location, today.minusDays(1), 3, params)
            .map { it.shifted(adhanOffsetMinutes) }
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
    onOpenQibla: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
) {
    val context = LocalContext.current
    // القيمة الافتراضية بتتحسب مع كل recomposition، والمسار ده بيعيد الرسم كل
    // ثانية — فلو فتحنا التفضيلات جوه توقيع الدالة، الحالة بتتبني من جديد كل
    // ثانية. بنفتحها مرة واحدة وبنحتفظ بيها.
    val store = remember(preferences, context) { preferences ?: openPreferences(context) }
    val settings = remember(context) { SettingsPreferences.open(context) }
    val deviceZone = remember { ZoneId.systemDefault() }
    var location by remember(store) { mutableStateOf(store.location(deviceZone)) }
    var now by remember { mutableStateOf(clock()) }
    // الطريقة والإزاحة من التخزين — الحالة بتتغيّر فورًا مع أي تعديل.
    var method by remember(settings) { mutableStateOf(settings.calculationMethod) }
    var offsetMinutes by remember(settings) { mutableIntStateOf(settings.adhanOffsetMinutes) }

    if (tickMillis > 0L) {
        LaunchedEffect(tickMillis) {
            while (true) {
                delay(tickMillis)
                now = clock()
            }
        }
    }

    PrayerScreen(
        state = PrayerUi.state(
            location = location,
            now = now,
            params = CalculationMethods.byId(method),
            adhanOffsetMinutes = offsetMinutes,
        ),
        selected = location,
        onSelectCity = { city ->
            location = city
            store.select(city)
        },
        method = method,
        onMethodChange = { next ->
            method = next
            settings.calculationMethod = next
        },
        offsetMinutes = offsetMinutes,
        onOffsetChange = { next ->
            val clamped = next.coerceIn(SettingsPreferences.MIN_OFFSET, SettingsPreferences.MAX_OFFSET)
            offsetMinutes = clamped
            settings.adhanOffsetMinutes = clamped
        },
        onOpenQibla = onOpenQibla,
        onOpenNotifications = onOpenNotifications,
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
    method: CalculationMethodId = CalculationMethodId.UmmAlQura,
    onMethodChange: (CalculationMethodId) -> Unit = {},
    offsetMinutes: Int = 0,
    onOffsetChange: (Int) -> Unit = {},
    onOpenQibla: () -> Unit = {},
    onOpenNotifications: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = NoorSpacing.screen, vertical = NoorSpacing.sm)
            // حشو سفلي زيادة: عند آخر مدى السكرول بيفضل تحت الكارت فراغ أكبر
            // من ٥٠ بكسل، فآخر ٥٠ بكسل فوق شريط التنقّل بتبقى سادة.
            .padding(bottom = NoorSpacing.lg + NoorSpacing.xs)
            .testTag("screen-prayer"),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
    ) {
        if (state == null) {
            UnavailableCard(selected)
        } else {
            NextPrayerCard(
                state = state,
                onSelectCity = onSelectCity,
                onOpenQibla = onOpenQibla,
                onOpenNotifications = onOpenNotifications,
            )
            PrayerRowsCard(state)
            PrayerSettingsCard(
                method = method,
                onMethodChange = onMethodChange,
                offsetMinutes = offsetMinutes,
                onOffsetChange = onOffsetChange,
            )
        }
    }
}

@Composable
private fun NextPrayerCard(
    state: PrayerUiState,
    onSelectCity: (PrayerLocation) -> Unit,
    onOpenQibla: () -> Unit,
    onOpenNotifications: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NoorRadius.card))
            .background(
                androidx.compose.ui.graphics.Brush.linearGradient(
                    listOf(NoorTheme.palette.HeroStart, NoorTheme.palette.HeroEnd),
                ),
            )
            .padding(NoorSpacing.md),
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
                    color = NoorTheme.palette.OnPanel,
                )
                Spacer(Modifier.height(NoorSpacing.xs))
                // التاريخ الهجري تقويم منشور (أم القرى) مش رؤية، والملاحظة دي
                // جنبه في نفس السطر بأقواس صغيرة ومطموسة: التاريخين بيفضلوا
                // ملزوقين، والملاحظة مش بتفصل بينهم.
                Text(
                    text = hijriLine(state),
                    style = MaterialTheme.typography.bodySmall,
                    color = NoorTheme.palette.OnPanel.copy(alpha = 0.75f),
                    modifier = Modifier.testTag("prayer-hijri"),
                )
                Text(
                    text = state.gregorian,
                    style = MaterialTheme.typography.bodySmall,
                    color = NoorTheme.palette.OnPanel.copy(alpha = 0.6f),
                    modifier = Modifier.testTag("prayer-gregorian"),
                )
            }
            CityPicker(selected = state.location, onSelectCity = onSelectCity)
        }

        val next = state.next
        if (next != null) {
            Spacer(Modifier.height(NoorSpacing.md))
            // نفس ترتيب هيرو الرئيسية: اسم الصلاة هو نقطة التركيز على اليمين،
            // والوقت والعدّاد في عمود واحد على الشمال. قبل كده كان العنوان
            // والاسم والوقت والعدّاد أربع سطور في النص، فالشاشة كانت بتطول
            // عن قدّها وآخر كارت بيتقطع.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                // نفس ترتيب هيرو الرئيسية: اسم الصلاة وموعد الأذان جنب بعض،
                // والعدّاد تحته ملصق «الوقت المتبقي».
                Column(verticalArrangement = Arrangement.spacedBy(NoorSpacing.xs)) {
                    Text(
                        text = "الصلاة القادمة",
                        style = MaterialTheme.typography.labelSmall,
                        color = NoorTheme.palette.OnPanel.copy(alpha = 0.75f),
                    )
                    Text(
                        text = PrayerFormat.name(next.prayer),
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Bold,
                        color = NoorTheme.palette.OnPanel,
                        modifier = Modifier.testTag("prayer-next-name"),
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
                    ) {
                        Text(
                            text = "الأذان",
                            style = MaterialTheme.typography.labelMedium,
                            color = NoorTheme.palette.OnPanel.copy(alpha = 0.75f),
                        )
                        Text(
                            text = PrayerFormat.clock(
                                (state.nextDay ?: state.day).localTime(next.prayer, state.location.zone),
                            ),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = NoorTheme.palette.AccentOnEmerald,
                            modifier = Modifier.testTag("prayer-next-time"),
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(NoorSpacing.xs)) {
                    Text(
                        text = "الوقت المتبقي",
                        style = MaterialTheme.typography.labelMedium,
                        color = NoorTheme.palette.OnPanel.copy(alpha = 0.75f),
                    )
                    Text(
                        text = PrayerFormat.countdown(next.remaining),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = NoorTheme.palette.OnPanel,
                        modifier = Modifier.testTag("prayer-countdown"),
                    )
                }
            }
            Spacer(Modifier.height(NoorSpacing.sm))
            ProgressBar(progress = next.progress)
            Spacer(Modifier.height(NoorSpacing.sm))
            // القبلة والإشعارات جوه الهيرو: كانوا تحت آخر الشاشة، يعني مش ظاهرين
            // غير بعد سكرول، وكانوا هما اللي بيطلّعوا الشاشة عن قدّها.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
            ) {
                HeroAction(
                    label = "اتجاه القبلة",
                    onClick = onOpenQibla,
                    tag = "open-qibla",
                    modifier = Modifier.weight(1f),
                )
                HeroAction(
                    label = "إشعارات الصلاة",
                    onClick = onOpenNotifications,
                    tag = "open-notifications",
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** ١٢٪ أبيض فوق الهيرو: سطح الشريحة، واحد في الفاتح والداكن. */
private const val HERO_ACTION_OVERLAY = 0.12f

/** شريحة صغيرة جوه هيرو المواقيت: نفس لون المدينة الشفاف فوق الأخضر. */
@Composable
private fun HeroAction(
    label: String,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .heightIn(min = MinTouchTarget)
            .clip(RoundedCornerShape(NoorRadius.chip))
            // سطح الشريحة لازم يبان زرار في الوضعين. `PrimaryForeground` في
            // الداكن لونه غامق (0xFF0E1B16)، ف١٤٪ منه فوق الهيرو الغامق كانت
            // بتطلع تباين ١٫٠٤:١ — الشريحة بتختفي. أبيض ١٢٪ بيدي ١٫٤٣:١ في
            // الداكن و١٫٣٧:١ في الفاتح، والنص ٩٫٤:١.
            .background(Color.White.copy(alpha = HERO_ACTION_OVERLAY))
            .clickable(onClick = onClick)
            .padding(horizontal = NoorSpacing.md)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = NoorTheme.palette.OnPanel,
        )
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
            .background(NoorTheme.palette.OnPanel.copy(alpha = 0.2f))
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
            // نفس ظل بطاقات الموقع (NoorElevation.soft = --shadow-1).
            .shadow(NoorElevation.soft, RoundedCornerShape(NoorRadius.card))
            .clip(RoundedCornerShape(NoorRadius.card))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(NoorRadius.card))
            .padding(NoorSpacing.xs),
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
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val clockColor = when {
        active -> MaterialTheme.colorScheme.onPrimaryContainer
        isPrayer -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget)
            .clip(RoundedCornerShape(NoorRadius.chip))
            .background(if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
            // الحشو الرأسي مش محتاج يزيد على ٤٨dp: الصف نفسه حد أدنى للمس،
            // والحشو الزيادة كان بيطلّع الشاشة أطول من قد الشاشة فيتقطع آخر كارت.
            .padding(horizontal = NoorSpacing.md)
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

/**
 * إعدادات الحساب اللي بتأثر على المواقيت نفسها: الطريقة والإزاحة.
 *
 * الطريقة بتتغيّر بالضغط على السطر (بيلف على الطرق الخمسة)، والإزاحة بزرار
 * − و + بحدود `SettingsPreferences` (−٥ لـ+١٥ دقيقة). الاتنين بيتحفظوا فورًا.
 */
@Composable
private fun PrayerSettingsCard(
    method: CalculationMethodId,
    onMethodChange: (CalculationMethodId) -> Unit,
    offsetMinutes: Int,
    onOffsetChange: (Int) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            // نفس ظل بطاقات الموقع (NoorElevation.soft = --shadow-1).
            .shadow(NoorElevation.soft, RoundedCornerShape(NoorRadius.card))
            .clip(RoundedCornerShape(NoorRadius.card))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = NoorSpacing.lg, vertical = NoorSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = MinTouchTarget)
                .clickable {
                    val next = CalculationMethodId.entries[
                        (CalculationMethodId.entries.indexOf(method) + 1) % CalculationMethodId.entries.size,
                    ]
                    onMethodChange(next)
                }
                .testTag("prayer-method"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "طريقة الحساب",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = method.label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("prayer-method-value"),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = MinTouchTarget),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "إزاحة الأذان",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(
                    onClick = { onOffsetChange(offsetMinutes - 1) },
                    enabled = offsetMinutes > SettingsPreferences.MIN_OFFSET,
                    modifier = Modifier
                        .heightIn(min = MinTouchTarget)
                        .testTag("prayer-offset-down"),
                ) { Text("−") }
                Text(
                    text = offsetLabel(offsetMinutes),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("prayer-offset-value"),
                )
                TextButton(
                    onClick = { onOffsetChange(offsetMinutes + 1) },
                    enabled = offsetMinutes < SettingsPreferences.MAX_OFFSET,
                    modifier = Modifier
                        .heightIn(min = MinTouchTarget)
                        .testTag("prayer-offset-up"),
                ) { Text("+") }
            }
        }
        Text(
            text = "المواقيت محسوبة على الجهاز بدون نت، وبتتغيّر فورًا مع أي تعديل هنا.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("prayer-footnote"),
        )
        // فراغ آخر القايمة. التزوّح للعنصر الأخير بيوقف عند حد الشاشة السفلي،
        // فالحشو اللي جوه السطر نفسه مش مضمون يبان. الصندوق ده هو آخر عنصر
        // وليه علامة، والاختبار بيتزوّح ليه: آخر السطر بيبقى فوق شريط التنقّل
        // بـ٨٤ بكسل (٢٨dp)، فالـ٥٠ بكسل اللي فوق الشريط بتبقى سادة.
        Box(
            Modifier
                .fillMaxWidth()
                .height(NoorSpacing.lg + NoorSpacing.md)
                .testTag("prayer-end"),
        )
    }
}

/** «بدون إزاحة» بدل «٠ دقيقة» عشان المستخدم يفهم إن مفيش تعديل. */
internal fun offsetLabel(minutes: Int): String = when {
    minutes == 0 -> "بدون إزاحة"
    minutes > 0 -> "${arabicDigits(minutes.toString())} دقيقة بعد الوقت"
    else -> "${arabicDigits((-minutes).toString())} دقيقة قبل الوقت"
}

@Composable
private fun CityPicker(selected: PrayerLocation, onSelectCity: (PrayerLocation) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Text(
            text = selected.name,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = NoorTheme.palette.OnPanel,
            modifier = Modifier
                .heightIn(min = MinTouchTarget)
                .clip(RoundedCornerShape(NoorRadius.chip))
                .background(NoorTheme.palette.OnPanel.copy(alpha = 0.12f))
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
            // نفس ظل بطاقات الموقع (NoorElevation.soft = --shadow-1).
            .shadow(NoorElevation.soft, RoundedCornerShape(NoorRadius.card))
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
