package site.nooreleman.app.ui.daily

import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import site.nooreleman.app.data.*
import site.nooreleman.app.notifications.WirdReminders
import site.nooreleman.app.ui.theme.*
import java.time.LocalDate

@Composable
internal fun deviceDay(): LocalDate {
    var day by remember { mutableStateOf(LocalDate.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000)
            day = LocalDate.now()
        }
    }
    return day
}

@Composable
internal fun rememberWird(): DailyWird {
    val context = LocalContext.current.applicationContext
    return remember(context) { DailyWird.open(context) }
}

@Composable
private fun observeWird(store: DailyWird): DailySummary {
    val day = deviceDay()
    var summary by remember(store, day) { mutableStateOf(store.summary(day)) }
    DisposableEffect(store, day) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key.startsWith("goal-") || key == "full-days") summary = store.summary(day)
        }
        store.prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { store.prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return summary
}

@Composable
internal fun DailyCard(open: (() -> Unit)? = null) {
    val summary = observeWird(rememberWird())
    val palette = NoorTheme.palette
    val n = summary.completed.size
    val total = DailyGoal.entries.size
    val meter = androidx.compose.animation.core.animateFloatAsState(
        n.toFloat() / total, androidx.compose.animation.core.tween(if (LocalReaderOptions.current?.motion == false) 0 else 400), label = "daily progress")
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(NoorRadius.card))
            .background(Brush.linearGradient(listOf(palette.HeroStart, palette.HeroEnd)))
            .noorHorizon(quiet = true)
            .then(if (open != null) Modifier.clickable(role = Role.Button, onClick = open) else Modifier)
            .padding(NoorSpacing.lg).testTag("wird-summary"),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NoorSpacing.md)) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(progress = { meter.value }, modifier = Modifier.size(MinTouchTarget),
                    color = palette.AccentOnEmerald, trackColor = palette.OnPanel.copy(alpha = 0.18f))
                Text(arabicDigits("$n/$total"), color = palette.OnPanel, style = MaterialTheme.typography.labelMedium)
            }
            Column(Modifier.weight(1f)) {
                Text(if (summary.complete) "اكتمل ورد اليوم ✓" else "ورد اليوم",
                    style = MaterialTheme.typography.titleMedium, color = palette.OnPanel)
                Text(arabicDigits("$n من $total  ·  أيام متتالية ${summary.streak}"),
                    color = palette.OnPanel, style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (open != null) Text("متابعة الورد والإنجازات ←", color = palette.AccentOnEmerald)
    }
}

@Composable
internal fun DailyScreen(onBack: () -> Unit, navigate: (String) -> Unit) {
    val store = rememberWird()
    val summary = observeWird(store)
    val palette = NoorTheme.palette
    Column(
        Modifier.fillMaxSize().background(palette.Background).statusBarsPadding()
            .verticalScroll(rememberScrollState()).padding(NoorSpacing.screen).testTag("screen-wird"),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("متابعة الورد", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
            TextButton(onClick = onBack) { Text("رجوع") }
        }
        DailyCard()
        Text("يبدأ يوم جديد عند منتصف الليل بتوقيت جهازك.", style = MaterialTheme.typography.bodySmall)
        DailyGoal.entries.forEach { goal ->
            val complete = goal in summary.completed
            val background by androidx.compose.animation.animateColorAsState(
                if (complete) palette.Emerald50 else palette.Surface, label = "goal background")
            val detail = when (goal) {
                DailyGoal.Morning, DailyGoal.Evening -> {
                    val category = if (goal == DailyGoal.Morning) AdhkarCategory.Morning else AdhkarCategory.Evening
                    val items = AdhkarData.forCategory(category)
                    val progress = AdhkarProgress(store.prefs)
                    arabicDigits("${items.count { progress.isComplete(it) }} من ${items.size}")
                }
                else -> arabicDigits("قرأت ${store.readings(goal, summary.date).size}")
            }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(NoorRadius.button))
                    .background(background)
                    .clickable(role = Role.Button) { navigate(goal.route) }.heightIn(min = MinTouchTarget)
                    .padding(NoorSpacing.md).testTag("goal-${goal.name}"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(goal.title, Modifier.weight(1f), fontWeight = FontWeight.Bold)
                Text(if (complete) "✓ $detail" else "$detail ←", color = palette.Emerald700)
            }
        }
        Text("آخر سبعة أيام", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
            for (i in 6 downTo 0) {
                val date = summary.date.minusDays(i.toLong())
                val done = date.toEpochDay() in summary.days
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(arabicDigits(date.dayOfMonth.toString()), style = MaterialTheme.typography.labelMedium)
                    Text(if (done) "✓" else "–", color = if (done) palette.Emerald700 else palette.InkMuted)
                }
            }
        }
        Text("إنجازاتي", style = MaterialTheme.typography.titleMedium)
        val best = summary.best
        Text(arabicDigits("أيام مكتملة ${summary.days.size}   ·   أطول سلسلة $best"))
        for ((target, title) in listOf(1 to "أول ورد مكتمل", 3 to "ثلاثة أيام متتالية", 7 to "أسبوع متواصل")) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(NoorRadius.card))
                .background(if (best >= target) palette.Emerald50 else palette.Surface).padding(NoorSpacing.md),
                verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm)) {
                Text(if (best >= target) "✓  $title" else "$title  ·  " + arabicDigits("$best من $target"),
                    color = if (best >= target) palette.Emerald700 else palette.InkMuted)
                androidx.compose.material3.LinearProgressIndicator(
                    progress = { (best.toFloat()/target).coerceIn(0f,1f) },modifier = Modifier.fillMaxWidth())
            }
        }
        ReminderPanel(store)
    }
}

@Composable
private fun ReminderPanel(store: DailyWird) {
    val context = LocalContext.current
    val prefs = store.prefs
    var enabled by remember { mutableStateOf(prefs.getBoolean(WirdReminders.ENABLED, false)) }
    var hours by remember { mutableStateOf(WirdReminders.hours(store)) }
    var allowed by remember { mutableStateOf(WirdReminders.allowed(context)) }
    fun update(value: Boolean) {
        enabled = value
        prefs.edit().putBoolean(WirdReminders.ENABLED, value).apply()
        WirdReminders.schedule(context)
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) allowed = WirdReminders.allowed(context)
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        allowed = WirdReminders.allowed(context)
    }
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(NoorRadius.card))
            .background(NoorTheme.palette.Surface).padding(NoorSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("تذكير الورد", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Switch(checked = enabled, modifier = Modifier.testTag("wird-reminders"), onCheckedChange = { checked ->
                update(checked)
                if (checked && Build.VERSION.SDK_INT >= 33 && !allowed) {
                    permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                }
            })
        }
        Text("تذكير هادئ بأذكار الصباح، ثم بالأذكار المسائية والدعاء والحديث المتبقية. المواعيد تقريبية.", style = MaterialTheme.typography.bodySmall)
        if (enabled) {
            if (!allowed) {
                Text("الإشعارات محظورة في إعدادات الجهاز.")
                TextButton(onClick = {
                    context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
                }) { Text("فتح إعدادات الإشعارات") }
            }
            WirdReminders.schedules.forEachIndexed { i, pair ->
                Row(Modifier.fillMaxWidth().heightIn(min = MinTouchTarget).clickable(role = Role.RadioButton) {
                    prefs.edit().putInt("wird-hours", i).apply()
                    hours = pair
                    WirdReminders.schedule(context)
                }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = hours == pair, onClick = null)
                    Text(arabicDigits("   ${pair.first} صباحًا  ·  ${pair.second - 12} مساءً"))
                }
            }
        }
    }
}

@Composable
internal fun ReadingFilter(query: String, setQuery: (String) -> Unit, unread: Boolean, toggle: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm)) {
        OutlinedTextField(
            value = query, onValueChange = setQuery, singleLine = true,
            label = { Text("بحث في القسم") },
            modifier = Modifier.weight(1f).testTag("section-search"),
        )
        FilterChip(selected = unread, onClick = toggle, label = { Text("غير المقروء") },
            modifier = Modifier.heightIn(min = MinTouchTarget).testTag("show-unread"))
    }
}

@Composable
internal fun ReadButton(read: Boolean, id: String, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick, modifier = Modifier.heightIn(min = MinTouchTarget).testTag("read-$id")) {
        Text(if (read) "✓ قرأت اليوم · تراجع" else "قرأت · سجّل في الورد")
    }
}
