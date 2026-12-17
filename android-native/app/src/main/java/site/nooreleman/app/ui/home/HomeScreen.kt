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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WbSunny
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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

private val EmeraldNight = Color(0xFF113125)
private val EmeraldMid = Color(0xFF235842)
private val GoldLight = Color(0xFFF5E2A3)

/** الرئيسية: واجهة ترحيب هادئة، بطاقة صلاة بارزة، مواقيت اليوم، واختصارات واضحة. */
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
            verticalArrangement = Arrangement.spacedBy(NoorSpacing.lg),
        ) {
            HomeHeader(today)
            VerseLine()
            val prayerState = remember(city, now) { PrayerUi.state(city, now) }
            PrayerHeroCard(state = prayerState, city = city)
            TodayTimesCard(state = prayerState, city = city)
            QuickPills(onNavigate)
            Spacer(Modifier.height(NoorSpacing.lg))
        }
    }
}

@Composable
private fun VerseLine() {
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("home-verse"),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(NoorRadius.card),
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = NoorSpacing.lg, vertical = NoorSpacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("وَرْدُ الْقَلْبِ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold)
            Text(
                text = "﴿ وَذَكِّرْ فَإِنَّ الذِّكْرَىٰ تَنفَعُ الْمُؤْمِنِينَ ﴾",
                style = QuranTextStyle.copy(fontSize = 17.sp, lineHeight = 32.sp),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun HomeHeader(today: LocalDate) {
    val hijri = remember(today) { hijriLine(today) }
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = MinTouchTarget),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm)) {
            Box(
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(16.dp))
                    .background(Brush.linearGradient(listOf(EmeraldNight, MaterialTheme.colorScheme.primary))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Star, contentDescription = null, tint = GoldLight, modifier = Modifier.size(23.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text("نور الإيمان", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold, modifier = Modifier.testTag("home-title"))
                Text("طمأنينةٌ تبدأ بذكر الله", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (hijri.isNotEmpty()) {
            Row(
                modifier = Modifier.clip(RoundedCornerShape(999.dp)).background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(999.dp))
                    .padding(horizontal = NoorSpacing.md, vertical = NoorSpacing.sm).testTag("home-hijri"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Filled.DateRange, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary, modifier = Modifier.size(14.dp))
                Text(hijri, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun PrayerHeroCard(state: site.nooreleman.app.ui.prayer.PrayerUiState?, city: PrayerLocation) {
    Box(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(NoorRadius.banner))
            .background(Brush.linearGradient(listOf(EmeraldNight, EmeraldMid, Color(0xFF2D6C51))))
            .testTag("home-prayer-card"),
    ) {
        Box(
            modifier = Modifier.align(Alignment.TopEnd).padding(top = 18.dp, end = 18.dp).size(112.dp)
                .clip(CircleShape).background(Color.White.copy(alpha = 0.045f)),
        )
        Column(modifier = Modifier.padding(NoorSpacing.lg), verticalArrangement = Arrangement.spacedBy(NoorSpacing.md)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Icon(Icons.Filled.DateRange, contentDescription = null, tint = GoldLight, modifier = Modifier.size(17.dp))
                    Text(city.name, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.88f), modifier = Modifier.testTag("home-city"))
                }
                Text("الصلاة القادمة", style = MaterialTheme.typography.labelMedium, color = GoldLight)
            }
            if (state?.next == null) {
                Text("المواقيت مش متاحة في المدينة دي النهاردة.", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.9f), modifier = Modifier.testTag("home-no-times"))
                return@Column
            }
            val next = state.next!!
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(PrayerFormat.name(next.prayer), style = MaterialTheme.typography.displayLarge, color = Color.White, modifier = Modifier.testTag("home-next-name"))
                    Text("متبقي على الأذان", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.75f))
                }
                Text(
                    PrayerFormat.clock(next.at.atZone(city.zone).toLocalTime()),
                    style = MaterialTheme.typography.headlineSmall,
                    color = GoldLight,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 4.dp).testTag("home-next-time"),
                )
            }
            Text(PrayerFormat.countdown(next.remaining), style = MaterialTheme.typography.headlineMedium, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.testTag("home-countdown"))
            LinearProgressIndicator(
                progress = { next.progress },
                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp)),
                color = GoldLight,
                trackColor = Color.White.copy(alpha = 0.18f),
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text("حافظ على صلاتك، تطمئن روحك", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
            }
        }
    }
}

@Composable
private fun TodayTimesCard(state: site.nooreleman.app.ui.prayer.PrayerUiState?, city: PrayerLocation) {
    if (state == null) return
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(NoorRadius.card))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(NoorRadius.card))
            .padding(horizontal = NoorSpacing.lg, vertical = NoorSpacing.md).testTag("home-times"),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("مواقيت اليوم", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text("حسب توقيت ${city.name}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        site.nooreleman.app.prayer.Prayer.entries.chunked(3).forEach { rowPrayers ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm)) {
                rowPrayers.forEach { prayer ->
                    val active = state.next?.prayer == prayer
                    Column(
                        modifier = Modifier.weight(1f).clip(RoundedCornerShape(NoorRadius.button))
                            .background(if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f))
                            .padding(horizontal = NoorSpacing.xs, vertical = NoorSpacing.md)
                            .testTag("home-times-${prayer.name.lowercase()}"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(PrayerFormat.name(prayer), style = MaterialTheme.typography.labelMedium, color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            PrayerFormat.clock(state.day.localTime(prayer, city.zone)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickPills(onNavigate: (String) -> Unit) {
    val actions = listOf(
        QuickAction("أذكار الصباح", "adhkar/morning", Icons.Filled.WbSunny),
        QuickAction("أذكار المساء", "adhkar/evening", Icons.Filled.NightsStay),
        QuickAction("القرآن الكريم", "quran", Icons.Filled.Book),
        QuickAction("السبحة", "tasbih", Icons.Filled.SelfImprovement),
        QuickAction("البحث", "search", Icons.Filled.Search),
        QuickAction("الأدعية والأحاديث", "duas", Icons.Filled.Favorite),
        QuickAction("المفضلة", "bookmarks", Icons.Filled.Star),
    )
    Column(verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("مساحتك الإيمانية", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text("وصول سريع", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        actions.chunked(2).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm)) {
                row.forEach { action ->
                    QuickActionTile(action = action, onClick = { onNavigate(action.route) }, modifier = Modifier.weight(1f))
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

private data class QuickAction(val label: String, val route: String, val icon: ImageVector)

@Composable
private fun QuickActionTile(action: QuickAction, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.heightIn(min = 68.dp).clip(RoundedCornerShape(NoorRadius.button))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(NoorRadius.button))
            .clickable(onClick = onClick)
            .padding(horizontal = NoorSpacing.md, vertical = NoorSpacing.sm)
            .testTag("home-pill-${action.route}-${action.label}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
    ) {
        Box(modifier = Modifier.size(38.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.primaryContainer), contentAlignment = Alignment.Center) {
            Icon(action.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
        }
        Text(action.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
    }
}

internal fun hijriLine(today: LocalDate): String {
    val label = HijriDates.label(today) ?: return ""
    return "${HijriDates.weekday(today)}، ${arabicDigits(label)} هـ"
}
