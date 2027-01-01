package site.nooreleman.app.ui.profile

import androidx.compose.ui.draw.clip
import android.content.Intent
import android.net.Uri
import site.nooreleman.app.data.DocumentWorker
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.*
import site.nooreleman.app.data.JournalStore
import site.nooreleman.app.data.JournalFile
import site.nooreleman.app.data.ReadingJournal
import site.nooreleman.app.ui.daily.deviceDay
import site.nooreleman.app.ui.theme.*

@Composable
internal fun Panel(title: String, body: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().background(NoorTheme.palette.Surface, RoundedCornerShape(NoorRadius.card))
        .border(1.dp, NoorTheme.palette.Border, RoundedCornerShape(NoorRadius.card))
        .padding(NoorSpacing.lg), verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = NoorTheme.palette.Ink)
        body()
    }
}

@Composable
internal fun ProfileScreen(navigate: (String) -> Unit) {
    val context = LocalContext.current
    val store = remember { JournalStore(context) }
    var j by remember { mutableStateOf(store.current()) }
    fun update(value: ReadingJournal) {
        store.save(value)
        j = value
    }
    val colors = NoorTheme.palette
    val day = deviceDay().toEpochDay()
    var draft by remember { mutableStateOf<String?>(null) }
    var duration by remember { mutableIntStateOf(0) }
    val history = remember(j) { j.marks.values.groupingBy { it }.eachCount() }
    val week = (6 downTo 0).map { history[day - it] ?: 0 }
    val done = j.count()
    val next = j.next()
    val progress = androidx.compose.animation.core.animateFloatAsState(done / 604f,
        androidx.compose.animation.core.tween(400), label = "reading progress")
    var profiles by remember(j) { mutableStateOf(store.profiles()) }
    DisposableEffect(store) {
        val prefs = context.getSharedPreferences("reading-v1",0)
        val observer = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _,_ ->
            profiles = store.profiles()
            j = store.current()
        }
        prefs.registerOnSharedPreferenceChangeListener(observer)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(observer) }
    }
    var busy by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(colors.Background).statusBarsPadding().testTag("screen-profile")
        .verticalScroll(rememberScrollState()).padding(NoorSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.md)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("حسابي", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, color = colors.Ink)
            FilledTonalButton({ navigate("settings") },Modifier.testTag("open-settings")) { Text("الإعدادات") }
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(NoorRadius.banner)).background(Brush.linearGradient(listOf(colors.HeroStart, colors.HeroEnd)),
            RoundedCornerShape(NoorRadius.banner)).noorHorizon(quiet = true).padding(NoorSpacing.xl)) {
            Text("ملف القراءة  ·  " + j.id.take(6), color = colors.AccentOnEmerald)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(j.name, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, color = colors.OnPanel)
                TextButton({ draft = j.name }, enabled = !busy, modifier = Modifier.testTag("edit-profile")) {
                    Text("تعديل", color = colors.OnPanel)
                }
            }
            FilledTonalButton({ navigate("mushaf/"+j.page) }, Modifier.fillMaxWidth(), enabled = !busy) {
                Text(arabicDigits("متابعة القراءة من صفحة "+j.page))
            }
        }
        if (profiles.size > 1) Panel("تبديل ملف القراءة") {
            profiles.filter { it.id != j.id }.forEach { p ->
                TextButton({ update(p) }, enabled = !busy) { Text(p.name+" · "+p.id.take(6)) }
            }
        }
        Panel("ختمتي") {
            Text(arabicDigits("$done من 604 صفحة  ·  "+(done * 100 / 604)+"٪"))
            LinearProgressIndicator(progress = { progress.value }, modifier = Modifier.fillMaxWidth())
            when {
                next == null -> Text("أتممت الختمة، تقبّل الله منك")
                j.duration == 0 -> Text("اختر مدة الختمة لتوزيع الصفحات على أيامها.")
                else -> {
                    val left = j.remainingToday(day)
                    Text(arabicDigits("خطة "+j.duration+" يومًا  ·  " +
                        if (left == 0) "أتممت ورد اليوم" else "المتبقي اليوم $left صفحة"))
                    Text(arabicDigits("موعد الختمة "+java.time.LocalDate.ofEpochDay(j.start+j.duration-1)),
                        style = MaterialTheme.typography.bodySmall)
                }
            }
            if (next != null) Button({ navigate("mushaf/$next") }, Modifier.fillMaxWidth().testTag("plan-next"), enabled = !busy) {
                Text(arabicDigits("قراءة الصفحة $next"))
            }
            Text(if (j.duration == 0 && next != null) "مدة الخطة بالأيام" else "بدء ختمة جديدة بالأيام",
                style = MaterialTheme.typography.labelMedium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(NoorSpacing.xs)) {
                listOf(15,30,60,90).forEach { days ->
                    OutlinedButton({ duration = days }, Modifier.weight(1f).testTag("plan-$days"), enabled = !busy,
                        contentPadding = PaddingValues(NoorSpacing.xs)) { Text(arabicDigits(days.toString())) }
                }
            }
        }
        Panel("إحصائيات القراءة") {
            Text(arabicDigits("اليوم "+week.last()+"  ·  آخر أسبوع "+week.sum()+"  ·  الإجمالي "+j.marks.size+" صفحة"))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                week.forEachIndexed { i, pages ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(arabicDigits(pages.toString()), style = MaterialTheme.typography.labelSmall)
                        Box(Modifier.width(NoorSpacing.lg).height(NoorSpacing.xs + MinTouchTarget * (pages.toFloat()/week.max().coerceAtLeast(1)))
                            .background(if (pages > 0) colors.Emerald500 else colors.Border, RoundedCornerShape(NoorRadius.chip)))
                        Text(if (i == 6) "اليوم" else arabicDigits(java.time.LocalDate.ofEpochDay(day-6+i).dayOfMonth.toString()),
                            style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Text("اضغط «قرأت الصفحة» في المصحف لتسجيلها مرة واحدة في كل ختمة.", style = MaterialTheme.typography.bodySmall)
        }
        Panel("حساب Google") { GooglePanel(j) }
        key(j.id) { SyncPanel(store,j,{ busy = it },busy,::update) }
        Panel("على هذا الجهاز") {
            Text("الورد والتنزيلات مشتركة بين ملفات القراءة على الجهاز.", style = MaterialTheme.typography.bodySmall)
            TextButton({ navigate("wird") }) { Text("الورد اليومي") }
            TextButton({ navigate("downloads") }) { Text("الاستماع دون إنترنت") }
            TextButton({ navigate("licenses") }, Modifier.testTag("open-licenses")) { Text("مصادر وتراخيص") }
        }
    }
    if (draft != null) AlertDialog(onDismissRequest = { draft = null }, title = { Text("اسم القارئ") },
        text = { OutlinedTextField(draft.orEmpty(), { draft = it.take(40) }, singleLine = true) },
        confirmButton = { TextButton({
            update(j.copy(name = draft.orEmpty().trim(), named = System.currentTimeMillis()))
            draft = null
        }, enabled = !draft.isNullOrBlank() && draft.orEmpty().none { it.isISOControl() }) { Text("حفظ") } })
    if (duration > 0) AlertDialog(onDismissRequest = { duration = 0 },
        title = { Text(arabicDigits("ختمة في $duration يومًا")) },
        text = { Text(if (j.duration == 0 && next != null) "سنحسب الصفحات المسجّلة ضمن خطتك." else
            "تبدأ الختمة من الصفحة الأولى. ستبقى قراءاتك السابقة في الإحصائيات.") },
        confirmButton = { TextButton({
            update(if (j.duration == 0 && next != null) j.copy(start = day, duration = duration, planned = System.currentTimeMillis())
                else j.begin(duration,day))
            duration = 0
        },Modifier.testTag("confirm-plan")) { Text("ابدأ") } },
        dismissButton = { TextButton({ duration = 0 }) { Text("إلغاء") } })
}

@Composable
private fun SyncPanel(store: JournalStore, j: ReadingJournal, setBusy: (Boolean) -> Unit,
                      busy: Boolean, update: (ReadingJournal) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var link by remember { mutableStateOf(store.linked(j.id)) }
    var automatic by remember(link) { mutableStateOf(DocumentWorker.enabled(context,j.id,link)) }
    var preview by remember { mutableStateOf<Pair<Uri,ReadingJournal>?>(null) }
    var message by remember { mutableStateOf("") }
    fun runFile(task: suspend () -> Unit) {
        setBusy(true)
        scope.launch {
            try {
                task()
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                update(store.current())
                message = "تعذّر التحقق من الملف. بياناتك المحلية محفوظة. راجع الاتصال والصلاحيات أو أنشئ نسخة جديدة."
            } finally { setBusy(false) }
        }
    }
    fun sync(uri: Uri, expected: ReadingJournal?) = runFile {
        val file = JournalFile(context, uri)
        val local = store.find(expected?.id ?: j.id)
        val merged = withContext(Dispatchers.IO) {
            if (expected == null) j else {
                check(file.read() == expected)
                local?.merge(expected) ?: expected
            }
        }
        withContext(Dispatchers.IO) {
            synchronized(DocumentWorker.documentLock) { if (merged != expected) {
                store.checkpoint(merged)
                if (expected != null) check(file.read() == expected)
                file.write(merged)
            } }
        }
        val persistent = runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION) }.isSuccess
        if (persistent) {
            if (store.linked(merged.id) != uri) DocumentWorker.set(context,merged.id,null)
            store.link(merged.id,uri)
        }
        link = store.linked(merged.id)
        message = if (persistent) "تمت المزامنة مع الملف." else "تم نقل البيانات. اختر الملف مجددًا للمزامنة."
        update(merged)
    }
    fun inspect(uri: Uri) = runFile {
        preview = uri to withContext(Dispatchers.IO) { JournalFile(context,uri).read() }
    }
    val create = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) {
        if (it != null) sync(it,null)
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { if (it != null) inspect(it) }
    Panel("مزامنة بملف") {
        Text("اختر ملفًا في مجلد خاص على Drive أو مزوّد سحابي آخر. يمكن تشغيل المزامنة بعد الربط. الملف المحلي يبقى على الجهاز.")
        Text("ملف غير مشفّر يشمل الاسم والختمة وسجل الصفحات وآخر موضع. زامن جهازًا واحدًا كل مرة.",
            style = MaterialTheme.typography.bodySmall)
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (message.isNotEmpty()) Text(message)
        if (link != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("مزامنة تلقائية عند الاتصال كل ٣٠ دقيقة تقريبًا", Modifier.weight(1f))
                Switch(checked = automatic, enabled = !busy, onCheckedChange = {
                    DocumentWorker.set(context,j.id,if (it) link else null)
                    automatic = it
                })
            }
            if (automatic) Text(context.getSharedPreferences("document-auto",0).getString("last-"+j.id,null)
                ?: "بانتظار المزامنة", style = MaterialTheme.typography.bodySmall)
            Button({ link?.let { inspect(it) } },enabled = !busy) { Text("مزامنة الآن") }
            TextButton({
                link?.let { runCatching { context.contentResolver.releasePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION) } }
                DocumentWorker.set(context,j.id,null)
                store.link(j.id,null)
                link = null
                message = "تم فصل الملف مع الاحتفاظ بالبيانات."
            },enabled = !busy) { Text("فصل الملف") }
        }
        OutlinedButton({ create.launch("Noor-"+j.id.take(6)+".json") },enabled = !busy) { Text("إنشاء ملف مزامنة") }
        TextButton({ open.launch(arrayOf("application/json","application/octet-stream","text/plain")) },enabled = !busy) {
            Text("ربط ملف موجود")
        }
    }
    preview?.let { (uri, other) ->
        val same = other.id == j.id
        AlertDialog(onDismissRequest = { preview = null },title = { Text(other.name+" · "+other.id.take(6)) },
            text = { Text(arabicDigits("صفحات الختمة بالملف "+other.count()+" من 604. ")+
                (if (same) "سندمج الصفحات ونعتمد أحدث خطة واسم وموضع قراءة." else "سيُفتح ملف مستقل مع الاحتفاظ بملفك الحالي.")) },
            confirmButton = { TextButton({ preview = null; sync(uri,other) }) { Text(if (same) "دمج ومزامنة" else "فتح ومزامنة") } },
            dismissButton = { TextButton({ preview = null }) { Text("إلغاء") } })
    }
}
