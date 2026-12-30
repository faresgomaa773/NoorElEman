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
import androidx.compose.ui.unit.dp
import site.nooreleman.app.ui.theme.*

@Composable
private fun Preference(title: String, value: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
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
        .padding(16.dp).testTag("settings"), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("الإعدادات", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
            TextButton(onClick = back) { Text("رجوع") }
        }
        Panel("الهوية والألوان") {
            Appearance.entries.forEach { style ->
                Surface(onClick = { choose(style) }, shape = RoundedCornerShape(16.dp)) {
                    Row(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(style.end,style.start)))
                        .padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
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
        Panel("الخدمات") {
            listOf("الصلاة والموقع" to "prayer","الإشعارات" to "notifications",
                "الورد اليومي" to "wird","التنزيلات" to "downloads","المصادر والتراخيص" to "licenses").forEach { (label,route) ->
                OutlinedButton({ open(route) },Modifier.fillMaxWidth()) { Text(label) }
            }
        }
    }
}
