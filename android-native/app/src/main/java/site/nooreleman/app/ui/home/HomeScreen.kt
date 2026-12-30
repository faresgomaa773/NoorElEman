package site.nooreleman.app.ui.home

import site.nooreleman.app.ui.daily.DailyCard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.filled.Palette
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import site.nooreleman.app.ui.theme.Appearance
import site.nooreleman.app.ui.theme.LocalAppearance
import site.nooreleman.app.ui.theme.LocalSelectAppearance
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import site.nooreleman.app.R
import site.nooreleman.app.data.PrayerPreferences
import site.nooreleman.app.data.ReadingPreferences
import site.nooreleman.app.data.SettingsPreferences
import site.nooreleman.app.prayer.CalculationMethods
import site.nooreleman.app.prayer.PrayerParams
import kotlinx.coroutines.withContext
import site.nooreleman.app.data.Ayah
import site.nooreleman.app.data.QuranDatabase
import site.nooreleman.app.prayer.HijriDates
import site.nooreleman.app.prayer.PrayerCities
import site.nooreleman.app.prayer.PrayerLocation
import site.nooreleman.app.ui.mushaf.MushafTypography
import site.nooreleman.app.ui.prayer.PrayerFormat
import site.nooreleman.app.ui.prayer.PrayerUi
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorCard
import site.nooreleman.app.ui.theme.NoorTheme
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorSpacing
import site.nooreleman.app.ui.theme.QuranTextStyle
import site.nooreleman.app.ui.theme.arabicDigits
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Reload the saved city and the reader position whenever Home re-enters composition. */
@Composable
fun HomeRoute(onNavigate: (String) -> Unit) {
    val context = LocalContext.current.applicationContext
    val city = remember(context) { PrayerPreferences.open(context).location(ZoneId.systemDefault()) }
    val settings = remember(context) { SettingsPreferences.open(context) }
    val reading = remember(context) { ReadingPreferences.open(context) }
    val surah = remember(reading) { reading.lastSurah() }
    val resume = remember(surah) {
        if (surah in 1..114) surah to reading.lastAyah(surah) else null
    }
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000L)
            now = Instant.now()
        }
    }
    HomeScreen(
        today = now.atZone(city.zone).toLocalDate(),
        now = now,
        city = city,
        params = remember(settings) { CalculationMethods.byId(settings.calculationMethod) },
        offsetMinutes = remember(settings) { settings.adhanOffsetMinutes },
        resume = resume,
        onNavigate = onNavigate,
    )
}

/** الرئيسية: مواقيت الصلاة ومحتوى القرآن من قاعدة بيانات التطبيق. */
@Composable
fun HomeScreen(
    today: LocalDate = LocalDate.now(),
    now: Instant = Instant.now(),
    city: PrayerLocation = PrayerCities.default(ZoneId.systemDefault()),
    params: PrayerParams = PrayerParams.UmmAlQura,
    offsetMinutes: Int = 0,
    resume: Pair<Int, Int>? = null,
    onNavigate: (String) -> Unit = {},
) {
    val context = LocalContext.current.applicationContext
    var verse by remember { mutableStateOf<HomeVerse?>(null) }
    var verseLoading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        verseLoading = true
        verse = withContext(Dispatchers.IO) {
            runCatching {
                QuranDatabase.open(context).use { database ->
                    val ayah = database.ayah(1, 1)
                    val surahName = ayah?.let { database.surah(it.surah)?.name }
                    if (ayah != null && surahName != null) HomeVerse(surahName, ayah) else null
                }
            }.getOrNull()
        }
        verseLoading = false
    }

    val prayerState = remember(city, now, params, offsetMinutes) {
        PrayerUi.state(city, now, params, offsetMinutes)
    }
    Surface(modifier = Modifier.fillMaxSize(), color = NoorTheme.palette.Background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("screen-home")
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = NoorSpacing.lg, vertical = NoorSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(NoorSpacing.lg),
        ) {
            HomeHeader(today) { onNavigate("search") }
            PrayerHeroCard(state = prayerState, city = city)
            resume?.let { (surah, ayah) ->
                QuickActionTile(
                    action = QuickAction(
                        arabicDigits("متابعة القراءة · السورة $surah، الآية $ayah"),
                        "resume",
                        Icons.Filled.MenuBook,
                    ),
                    onClick = { onNavigate("quran/$surah?ayah=$ayah") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (site.nooreleman.app.ui.theme.LocalReaderOptions.current != null) {
                val lastPage = remember(context) { site.nooreleman.app.data.JournalStore(context).current().page }
                QuickActionTile(
                    action = QuickAction(arabicDigits("المصحف كاملاً · صفحة $lastPage"), "whole-page", Icons.Filled.AutoStories),
                    onClick = { onNavigate("mushaf/$lastPage") },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            QuickPills(onNavigate, daily = true)
            QuranVerseCard(verse = verse, loading = verseLoading)
            QuickPills(onNavigate, daily = false)
            TodayTimesCard(state = prayerState, city = city)
            HomeClosingLine()
            Spacer(Modifier.height(NoorSpacing.lg))
        }
    }
}

private data class HomeVerse(val surahName: String, val ayah: Ayah)

@Composable
private fun QuranVerseCard(verse: HomeVerse?, loading: Boolean) {
    NoorCard(modifier = Modifier.fillMaxWidth().testTag("home-verse")) {
        Column(
            modifier = Modifier.padding(horizontal = NoorSpacing.lg, vertical = NoorSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
            ) {
                Icon(
                    Icons.Filled.MenuBook,
                    contentDescription = null,
                    tint = NoorTheme.palette.Gold700,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    "آية من القرآن",
                    style = MaterialTheme.typography.labelLarge,
                    color = NoorTheme.palette.Emerald700,
                    fontWeight = FontWeight.Bold,
                )
            }
            when {
                loading -> CircularProgressIndicator(
                    modifier = Modifier.size(MinTouchTarget),
                    color = NoorTheme.palette.Emerald500,
                    strokeWidth = 2.dp,
                )
                verse == null -> Text(
                    "لا توجد بيانات متاحة",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NoorTheme.palette.InkMuted,
                    modifier = Modifier.testTag("home-verse-empty"),
                )
                else -> {
                    Text(
                        text = verse.ayah.text,
                        // خط المصحف نفسه، مش خط الواجهة: النص العثماني فيه «ٱ»
                        // والمدّة (ٰ) والتشكيل، وخط الواجهة بيرصّ العلامات دي
                        // غلط فتطلع طايرة عن حروفها (شوف لقطة store-home).
                        // نفس الخط اللي صفحة المصحف بتستخدمه، فالكارت والمصحف
                        // بقوا بشكل واحد. المسافة بين السطور أوسع عشان العلامات.
                        style = QuranTextStyle.copy(
                            fontFamily = MushafTypography.family,
                            fontSize = 20.sp,
                            lineHeight = 44.sp,
                        ),
                        color = NoorTheme.palette.Ink,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "${verse.surahName} • الآية ${arabicDigits(verse.ayah.numberInSurah.toString())}",
                        style = MaterialTheme.typography.labelMedium,
                        color = NoorTheme.palette.InkMuted,
                    )
                }
            }
        }
    }
}

/**
 * الهيدر: سطر الهوية لوحده، وسطر التاريخ لوحده.
 *
 * قبل كده كانوا في Row واحد بـSpaceBetween، وعرض الشريحة كان بيدخل في منافسة
 * مع العنوان فالنص بيتقص عند ٣٦٠dp (كانت «هـ» بتتقص). دلوقتي الشريحة بتاخد
 * عرضها الكامل تحت العنوان، فالنص بيتعرض كامل على أضيق شاشة.
 */
@Composable
internal fun HomeHeader(today: LocalDate, onSearch: () -> Unit = {}) {
    var choosing by remember { mutableStateOf(false) }
    val selected = LocalAppearance.current
    val select = LocalSelectAppearance.current
    if (choosing) {
        AlertDialog(
            onDismissRequest = { choosing = false },
            title = { Text("مظهر التطبيق") },
            text = {
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Appearance.entries.forEach { style ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                                .background(Brush.linearGradient(listOf(style.start, style.end)))
                                .selectable(selected = style == selected, role = Role.RadioButton,
                                    onClick = { select(style); choosing = false })
                                .padding(16.dp).testTag("style-"+style.name),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(style.title, color = Color.White, modifier = Modifier.weight(1f))
                            if (selected == style) Icon(Icons.Filled.Star, null, tint = NoorTheme.palette.AccentOnEmerald)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { choosing = false }) { Text("إغلاق") } },
        )
    }
    val hijri = remember(today) { hijriLine(today) }
    Column(
        modifier = Modifier.fillMaxWidth().testTag("home-header"),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = MinTouchTarget),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
        ) {
            Box(
                modifier = Modifier.size(MinTouchTarget)
                    .clip(RoundedCornerShape(NoorRadius.button))
                    .background(Brush.linearGradient(listOf(NoorTheme.palette.HeroStart, NoorTheme.palette.HeroEnd))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Star, contentDescription = null, tint = NoorTheme.palette.AccentOnEmerald, modifier = Modifier.size(24.dp))
            }
            Text(
                "نور الإيمان",
                style = MaterialTheme.typography.titleLarge,
                color = NoorTheme.palette.Ink,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f).testTag("home-title"),
            )
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(24.dp)).clickable(role = Role.Button, onClick = onSearch), contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Search, "البحث في التطبيق", tint = NoorTheme.palette.Ink)
            }
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(24.dp)).testTag("appearance").clickable(role = Role.Button) { choosing = true }, contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Palette, "مظهر التطبيق", tint = NoorTheme.palette.Emerald700)
            }
        }
        if (hijri.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(NoorRadius.chip))
                    .background(NoorTheme.palette.Surface)
                    .border(1.dp, NoorTheme.palette.Border, RoundedCornerShape(NoorRadius.chip))
                    .padding(horizontal = NoorSpacing.md, vertical = NoorSpacing.sm)
                    .testTag("home-hijri"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
            ) {
                Icon(Icons.Filled.DateRange, contentDescription = null, tint = NoorTheme.palette.Gold700, modifier = Modifier.size(16.dp))
                Text(
                    hijri,
                    style = MaterialTheme.typography.labelMedium,
                    color = NoorTheme.palette.InkSoft,
                    modifier = Modifier.weight(1f).testTag("home-hijri-text"),
                )
            }
        }
    }
}

@Composable
private fun PrayerHeroCard(state: site.nooreleman.app.ui.prayer.PrayerUiState?, city: PrayerLocation) {
    Box(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(NoorRadius.banner))
            .background(Brush.linearGradient(listOf(NoorTheme.palette.HeroStart, NoorTheme.palette.HeroEnd)))
            .testTag("home-prayer-card"),
    ) {
        Image(
            painter = painterResource(R.drawable.prayer_ornament),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = AbsoluteAlignment.CenterLeft,
            alpha = 0.38f,
            modifier = Modifier.matchParentSize(),
        )
        Column(
            modifier = Modifier.padding(NoorSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(NoorSpacing.md),
        ) {
            // سطر علوي: المدينة على اليمين، ووسم «الصلاة القادمة» على الشمال.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(NoorRadius.chip))
                        .background(NoorTheme.palette.OnPanel.copy(alpha = 0.14f))
                        .padding(horizontal = NoorSpacing.md, vertical = NoorSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
                ) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = NoorTheme.palette.OnPanel, modifier = Modifier.size(16.dp))
                    Text(city.name, style = MaterialTheme.typography.labelMedium, color = NoorTheme.palette.OnPanel, modifier = Modifier.testTag("home-city"))
                }
                Text("الصلاة القادمة", style = MaterialTheme.typography.labelMedium, color = NoorTheme.palette.AccentOnEmerald)
            }
            if (state?.next == null) {
                Text(
                    "المواقيت غير متاحة حاليًا",
                    style = MaterialTheme.typography.bodyMedium,
                    color = NoorTheme.palette.OnPanel,
                    modifier = Modifier.testTag("home-no-times"),
                )
                return@Column
            }
            val next = state.next
            // الصلاة القادمة هي نقطة التركيز: اسمها كبير، ووقتها والعدّاد في عمود واحد.
            val stacked = LocalDensity.current.fontScale > 1.15f ||
                androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 360
            val clock: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(NoorSpacing.xs)) {
                    Text("الوقت المتبقي", style = MaterialTheme.typography.labelMedium, color = NoorTheme.palette.OnPanel)
                    Text(PrayerFormat.countdown(next.remaining), style = MaterialTheme.typography.headlineSmall,
                        color = NoorTheme.palette.OnPanel, fontWeight = FontWeight.Bold,
                        modifier = Modifier.testTag("home-countdown"))
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                // كل ملصق جنب قيمته: اسم الصلاة وفوقه/جنبه موعد الأذان،
                // والعدّاد تحته ملصق «الوقت المتبقي». مفيش ملصق بعيد عن قيمته.
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(NoorSpacing.xs)) {
                    Text(PrayerFormat.name(next.prayer), style = MaterialTheme.typography.displayLarge, color = NoorTheme.palette.OnPanel, modifier = Modifier.testTag("home-next-name"))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
                    ) {
                        Text("الأذان", style = MaterialTheme.typography.labelMedium, color = NoorTheme.palette.OnPanel.copy(alpha = 0.9f))
                        Text(
                            PrayerFormat.clock(next.at.atZone(city.zone).toLocalTime()),
                            style = MaterialTheme.typography.headlineSmall,
                            color = NoorTheme.palette.AccentOnEmerald,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("home-next-time"),
                        )
                    }
                }
                if (!stacked) clock()
            }
            if (stacked) clock()
            // شريط التقدّم بقى ليه معنى: من الصلاة اللي فاتت لحد الجاية.
            Column(verticalArrangement = Arrangement.spacedBy(NoorSpacing.xs)) {
                LinearProgressIndicator(
                    progress = { next.progress },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(NoorRadius.chip)),
                    color = NoorTheme.palette.AccentOnEmerald,
                    trackColor = NoorTheme.palette.OnPanel.copy(alpha = 0.2f),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    val previousName = next.previousPrayer?.let { PrayerFormat.name(it) }
                    val previousTime = next.previousAt?.let { PrayerFormat.clock(it.atZone(city.zone).toLocalTime()) }
                    Text(
                        if (previousName != null && previousTime != null) "$previousName $previousTime" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = NoorTheme.palette.OnPanel.copy(alpha = 0.9f),
                    )
                    Text(
                        "${PrayerFormat.name(next.prayer)} ${PrayerFormat.clock(next.at.atZone(city.zone).toLocalTime())}",
                        style = MaterialTheme.typography.labelSmall,
                        color = NoorTheme.palette.OnPanel.copy(alpha = 0.9f),
                    )
                }
            }
        }
    }
}

@Composable
private fun TodayTimesCard(state: site.nooreleman.app.ui.prayer.PrayerUiState?, city: PrayerLocation) {
    if (state == null) return
    Column(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(NoorRadius.card))
            .background(NoorTheme.palette.Surface)
            .border(1.dp, NoorTheme.palette.Border, RoundedCornerShape(NoorRadius.card))
            .padding(horizontal = NoorSpacing.lg, vertical = NoorSpacing.lg)
            .testTag("home-times"),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("مواقيت الصلاة", style = MaterialTheme.typography.titleMedium, color = NoorTheme.palette.Ink)
            Text(city.name, style = MaterialTheme.typography.labelSmall, color = NoorTheme.palette.InkMuted)
        }
        // صفوف مفصولة بخط شعرة، والصف الجاي بس هو اللي ليه خلفية ونقطة ذهبية.
        // قبل كده كان كل صف «حقل» رمادي، فالصف الجاي ما كانش باين غير بشويّة لون.
        site.nooreleman.app.prayer.Prayer.entries.forEachIndexed { index, prayer ->
            val active = state.next?.prayer == prayer
            if (index > 0) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(1.dp).background(NoorTheme.palette.Border),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth()
                    .heightIn(min = MinTouchTarget)
                    .clip(RoundedCornerShape(NoorRadius.button))
                    .background(if (active) NoorTheme.palette.Emerald100 else Color.Transparent)
                    .padding(
                        start = if (active) NoorSpacing.md else NoorSpacing.xs,
                        end = if (active) NoorSpacing.md else NoorSpacing.xs,
                        top = NoorSpacing.xs,
                        bottom = NoorSpacing.xs,
                    )
                    .testTag("home-times-${prayer.name.lowercase()}"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm)) {
                    if (active) {
                        Box(
                            modifier = Modifier.size(8.dp)
                                .clip(RoundedCornerShape(NoorRadius.chip))
                                .background(NoorTheme.palette.Gold500),
                        )
                    }
                    Text(
                        PrayerFormat.name(prayer),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (active) NoorTheme.palette.Emerald700 else NoorTheme.palette.InkSoft,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    )
                }
                Text(
                    PrayerFormat.clock(state.day.localTime(prayer, city.zone)),
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (active) NoorTheme.palette.Emerald700 else NoorTheme.palette.Ink,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                )
            }
        }
    }
}

/** سطر ختامي: الشاشة بتقفل بحاجة، مش بفراغ. */
@Composable
private fun HomeClosingLine() {
    Text(
        "صُنع لخدمة الإسلام والمسلمين",
        style = MaterialTheme.typography.labelMedium,
        color = NoorTheme.palette.InkMuted,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().testTag("home-closing"),
    )
}

@Composable
private fun QuickPills(onNavigate: (String) -> Unit, daily: Boolean) {
    // كل قسم بأيقونته المعبّرة بدل أيقونة عامة مكرّرة
    val actions = listOf(
        QuickAction("أذكار الصباح", "adhkar/morning", Icons.Filled.WbSunny),
        QuickAction("أذكار المساء", "adhkar/evening", Icons.Filled.NightsStay),
        QuickAction("القرآن الكريم", "quran", Icons.Filled.MenuBook),
        QuickAction("السبحة", "tasbih", Icons.Filled.Fingerprint),
        QuickAction("البحث", "search", Icons.Filled.Search),
        QuickAction("القبلة", "qibla", Icons.Filled.LocationOn),
        QuickAction("الأدعية", "duas", Icons.Filled.AutoStories),
        QuickAction("الأحاديث", "hadith", Icons.Filled.MenuBook),
        QuickAction("مسابقة السور", "quiz", Icons.Filled.Star),
        QuickAction("الإعدادات", "settings", Icons.Filled.Palette),
        QuickAction("المفضلة", "bookmarks", Icons.Filled.Favorite),
        QuickAction("مواقيت الصلاة", "prayer", Icons.Filled.Schedule),
    )
    val visible = if (daily) actions.take(4) else actions.drop(4)
    Column(verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm)) {
        if (daily) DailyCard { onNavigate("wird") }
        else Text("الأقسام", style = MaterialTheme.typography.titleMedium, color = NoorTheme.palette.Ink)
        val columns = if (LocalDensity.current.fontScale >= 1.4f) 1 else 2
        visible.chunked(columns).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm)) {
                row.forEach { action ->
                    QuickActionTile(
                        action = action,
                        onClick = { onNavigate(action.route) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (row.size < columns) Spacer(Modifier.weight(1f))
            }
        }
    }
}

private data class QuickAction(val label: String, val route: String, val icon: ImageVector)

@Composable
private fun QuickActionTile(action: QuickAction, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.heightIn(min = MinTouchTarget)
            .clip(RoundedCornerShape(NoorRadius.button))
            .background(NoorTheme.palette.Surface)
            .border(1.dp, NoorTheme.palette.Border, RoundedCornerShape(NoorRadius.button))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = NoorSpacing.sm, vertical = NoorSpacing.sm)
            .testTag("home-pill-${action.route}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
    ) {
        Box(
            modifier = Modifier.size(36.dp)
                .clip(RoundedCornerShape(NoorRadius.chip))
                .background(if (action.route == "adhkar/morning") NoorTheme.palette.Gold100 else NoorTheme.palette.Emerald50),
            contentAlignment = Alignment.Center,
        ) {
            Icon(action.icon, contentDescription = null, tint = if (action.route == "adhkar/morning") NoorTheme.palette.Gold700 else NoorTheme.palette.Emerald700, modifier = Modifier.size(21.dp))
        }
        Text(
            action.label,
            style = MaterialTheme.typography.labelMedium,
            color = NoorTheme.palette.Ink,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

internal fun hijriLine(today: LocalDate): String {
    val label = HijriDates.label(today) ?: return ""
    return "${HijriDates.weekday(today)}، ${arabicDigits(label)} هـ"
}
