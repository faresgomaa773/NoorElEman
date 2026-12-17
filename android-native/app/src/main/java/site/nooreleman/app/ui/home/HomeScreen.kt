package site.nooreleman.app.ui.home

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import site.nooreleman.app.prayer.HijriDates
import site.nooreleman.app.prayer.PrayerCities
import site.nooreleman.app.prayer.PrayerLocation
import site.nooreleman.app.ui.prayer.PrayerFormat
import site.nooreleman.app.ui.prayer.PrayerUi
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorSpacing
import site.nooreleman.app.ui.theme.QuranTextStyle
import site.nooreleman.app.ui.theme.arabicDigits
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * الرئيسية، على نمط إسلام بوك: هيدر مسطّح، كارت المواقيت هو البطل، حبّات
 * اختصارات، وشبكة أقسام دائرية — بهويتنا (أخضر وذهبي، RTL).
 *
 * كل حاجة بتحتاج بيانات بتتاخد كباراميتر (`today`، `now`، `city`) عشان
 * الشاشة تتختبر بساعة ومدينة مثبتين، والتنقّل بيطلع كـcallback.
 */
@Composable
fun HomeScreen(
    today: LocalDate = LocalDate.now(),
    now: Instant = Instant.now(),
    city: PrayerLocation = PrayerCities.default(ZoneId.systemDefault()),
    onNavigate: (String) -> Unit = {},
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("screen-home")
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = NoorSpacing.lg, vertical = NoorSpacing.md),
            verticalArrangement = Arrangement.spacedBy(NoorSpacing.md),
        ) {
            HomeHeader(today)
            VerseLine()
            val prayerState = remember(city, now) { PrayerUi.state(city, now) }
            PrayerHeroCard(state = prayerState, city = city, now = now)
            TodayTimesCard(state = prayerState, city = city)
            QuickPills(onNavigate)
            Spacer(Modifier.height(NoorSpacing.lg))
        }
    }
}

/**
 * سطر آية واحد فوق كارت الصلاة: هوية من غير بانر.
 * بخط المصحف وبحجم هادي (١٦sp) عشان يفضل زينة مش عنوان.
 */
@Composable
private fun VerseLine() {
    Text(
        text = "﴿ وَذَكِّرْ فَإِنَّ الذِّكْرَىٰ تَنفَعُ الْمُؤْمِنِينَ ﴾",
        style = QuranTextStyle.copy(fontSize = 16.sp, lineHeight = 30.sp),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home-verse"),
    )
}

/** هيدر مسطّح: اسم التطبيق في النص، والتاريخ الهجري في حبّة على اليمين. */
@Composable
private fun HomeHeader(today: LocalDate) {
    val hijri = remember(today) { hijriLine(today) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "نور الإيمان",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.testTag("home-title"),
        )
        if (hijri.isNotEmpty()) {
            Text(
                text = hijri,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(999.dp),
                    )
                    .padding(horizontal = NoorSpacing.md, vertical = NoorSpacing.xs)
                    .testTag("home-hijri"),
            )
        }
    }
}

/**
 * كارت المواقيت: الصلاة الجاية باسمها، وقتها، العدّاد، وشريط تقدّم للوقت
 * اللي فات من الصلاة الحالية. لو المواقيت مش متاحة (الدائرة القطبية) بيقول
 * كده بصراحة بدل ما يعرض صفر.
 */
@Composable
private fun PrayerHeroCard(
    state: site.nooreleman.app.ui.prayer.PrayerUiState?,
    city: PrayerLocation,
    now: Instant,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NoorRadius.banner))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(NoorRadius.banner),
            )
            .padding(NoorSpacing.lg)
            .testTag("home-prayer-card"),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = city.name,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("home-city"),
            )
            Text(
                text = "الصلاة الجاية",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (state?.next == null) {
            Text(
                text = "المواقيت مش متاحة في المدينة دي النهاردة.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag("home-no-times"),
            )
            return@Column
        }
        val next = state.next!!
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = PrayerFormat.name(next.prayer),
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.testTag("home-next-name"),
            )
            Text(
                text = PrayerFormat.clock(next.at.atZone(city.zone).toLocalTime()),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("home-next-time"),
            )
        }
        Text(
            text = PrayerFormat.countdown(next.remaining),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.testTag("home-countdown"),
        )
        LinearProgressIndicator(
            progress = { next.progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
        )
    }
}

/** مواقيت اليوم كاملة: اسم الصلاة والوقت، والصلاة الجاية متلوّنة. */
@Composable
private fun TodayTimesCard(state: site.nooreleman.app.ui.prayer.PrayerUiState?, city: PrayerLocation) {
    if (state == null) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NoorRadius.banner))
            .background(MaterialTheme.colorScheme.surface)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = RoundedCornerShape(NoorRadius.banner),
            )
            .padding(horizontal = NoorSpacing.lg, vertical = NoorSpacing.md)
            .testTag("home-times"),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
    ) {
        site.nooreleman.app.prayer.Prayer.entries.forEach { prayer ->
            val active = state.next?.prayer == prayer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .testTag("home-times-${prayer.name.lowercase()}"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = PrayerFormat.name(prayer),
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = PrayerFormat.clock(state.day.localTime(prayer, city.zone)),
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** حبّات الاختصارات السريعة: صفّين، تلاتة في كل صف زي إسلام بوك. */
@Composable
private fun QuickPills(onNavigate: (String) -> Unit) {
    // أفعال مش وجهات: كل شريحة بتفتح حاجة الشريط السفلي مش بيفتحها.
    val pills = listOf(
        "أذكار الصباح" to "adhkar/morning",
        "أذكار المساء" to "adhkar/evening",
        "البحث" to "search",
        "الأدعية" to "duas",
        "الحديث" to "hadith",
        "السبحة" to "tasbih",
        "المفضلة" to "bookmarks",
    )
    Column(verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm)) {
        pills.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
            ) {
                row.forEach { (label, route) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = MinTouchTarget)
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .clickable { onNavigate(route) }
                            .padding(horizontal = NoorSpacing.md, vertical = NoorSpacing.sm)
                            .testTag("home-pill-$route-$label"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}


/**
 * سطر التاريخ الهجري: «الثلاثاء، ٦ رجب ١٤٤٨ هـ».
 *
 * قبل كده كان SimpleDateFormat بـar-SA مع IslamicCalendar، وده بيرجع لأسماء
 * الشهور الميلادية فيطبع «٦ يوليو ١٤٤٨». دلوقتي بنستخدم نفس أسماء الشهور
 * والأيام اللي شاشة المواقيت بتستخدمها، وهي متأكدة ضد مرجع خارجي.
 */
internal fun hijriLine(today: LocalDate): String {
    val label = HijriDates.label(today) ?: return ""
    return "${HijriDates.weekday(today)}، ${arabicDigits(label)} هـ"
}
