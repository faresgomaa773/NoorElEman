package site.nooreleman.app.ui.profile

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import site.nooreleman.app.ui.theme.*

@Composable
private fun Preference(title: String, value: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = MinTouchTarget), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f))
        Switch(checked = value, onCheckedChange = change)
    }
}

@Composable
internal fun SettingsScreen(back: () -> Unit, open: (String) -> Unit) {
    val options = LocalReaderOptions.current ?: return
    val selected = LocalAppearance.current
    val choose = LocalSelectAppearance.current
    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())
        .padding(NoorSpacing.lg).testTag("settings"), verticalArrangement = Arrangement.spacedBy(NoorSpacing.md)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("الإعدادات", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
            TextButton(onClick = back) { Text("رجوع") }
        }
        Panel("الهوية والألوان") {
            Appearance.entries.forEach { style ->
                Surface(onClick = { choose(style) }, shape = RoundedCornerShape(NoorSpacing.lg)) {
                    Row(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(style.end,style.start)))
                        .padding(NoorSpacing.lg), verticalAlignment = Alignment.CenterVertically) {
                        Text(style.title,Modifier.weight(1f),color = Color.White)
                        if (style == selected) Text("✓  الحالي",color = Color.White)
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                listOf("النظام","نهاري","ليلي").forEachIndexed { index, label ->
                    FilterChip(selected = options.light == index, onClick = { options.lighting(index) },
                        label = { Text(label) })
                }
            }
            Preference("حركة التنقل بين الصفحات", options.motion, options::animate)
        }
        Panel("المصحف") {
            Preference("إخفاء الأدوات عند فتح المصحف",options.focus,options::immersive)
            Preference("ورق عاجي في الوضع النهاري",options.cream,options::parchment)
            Text("المس الورقة لإظهار الأدوات أو إخفائها. اسحب لتقليب الصفحات، واضغط رقم الصفحة للانتقال.",style = MaterialTheme.typography.bodyMedium)
            Button({ open("mushaf-index") },Modifier.fillMaxWidth()) { Text("فتح فهرس المصحف") }
        }
        Panel("ويدجت الشاشة الرئيسية") {
            val context = LocalContext.current
            val manager = remember(context) { android.appwidget.AppWidgetManager.getInstance(context) }
            val widgets = listOf("الصلاة القادمة" to site.nooreleman.app.PrayerWidget::class.java,
                "تقدّم الورد" to site.nooreleman.app.WirdWidget::class.java)
            Text("اختر البطاقة ثم أكّد إضافتها من شاشة هاتفك.",style = MaterialTheme.typography.bodyMedium)
            widgets.forEach { (title, type) ->
                OutlinedButton({
                    val requested = runCatching {
                        manager.isRequestPinAppWidgetSupported && manager.requestPinAppWidget(
                            android.content.ComponentName(context,type),null,null)
                    }.getOrDefault(false)
                    if (!requested) android.widget.Toast.makeText(context,
                        "اضغط مطولًا على شاشة الهاتف واختر الأدوات ثم نور الإيمان",android.widget.Toast.LENGTH_LONG).show()
                },Modifier.fillMaxWidth()) { Text(title) }
            }
        }
        Panel("الخصوصية والصلاحيات") {
            Text("يُحفظ سجل القراءة على الجهاز. عند ربط Google تُزامن بيانات ملف القراءة في مجلد التطبيق على Drive. يمكنك فصل الحساب من حسابي.")
            val context = LocalContext.current
            OutlinedButton({
                val intent = android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.fromParts("package",context.packageName,null))
                if (intent.resolveActivity(context.packageManager) != null) context.startActivity(intent)
                else android.widget.Toast.makeText(context,"افتح إعدادات الهاتف ثم التطبيقات ثم نور الإيمان",android.widget.Toast.LENGTH_LONG).show()
            },Modifier.fillMaxWidth()) { Text("إدارة أذونات التطبيق") }
        }
        Panel("الخدمات") {
            listOf("الصلاة والموقع" to "prayer","الإشعارات" to "notifications",
                "الورد اليومي" to "wird","التنزيلات" to "downloads","المصادر والتراخيص" to "licenses").forEach { (label,route) ->
                OutlinedButton({ open(route) },Modifier.fillMaxWidth()) { Text(label) }
            }
        }
    }
}
