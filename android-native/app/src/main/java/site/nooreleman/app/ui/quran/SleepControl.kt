package site.nooreleman.app.ui.quran

import androidx.compose.runtime.*
import androidx.compose.material3.*
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import site.nooreleman.app.audio.SleepTimer
import site.nooreleman.app.ui.theme.*

@Composable
internal fun SleepControl() {
    val left by SleepTimer.seconds.collectAsState()
    var show by remember { mutableStateOf(false) }
    PlayerButton("player-sleep","مؤقت النوم",{ show = true }) {
        Text(if (left == 0) "مؤقت النوم" else arabicDigits("${left / 60}:" + (left % 60).toString().padStart(2,'0')),
            color = NoorTheme.palette.AccentOnEmerald, style = MaterialTheme.typography.labelMedium)
    }
    if (show) AlertDialog(onDismissRequest = { show = false }, title = { Text("إيقاف التلاوة بعد") },
        text = { Column {
            listOf(5,15,30,45,60).forEach { minutes ->
                OutlinedButton({ SleepTimer.start(minutes); show = false },Modifier.fillMaxWidth()) {
                    Text(arabicDigits("$minutes دقيقة"))
                }
            }
        } }, confirmButton = { TextButton({ show = false }) { Text("رجوع") } },
        dismissButton = { if (left > 0) TextButton({ SleepTimer.stop(); show = false }) { Text("إلغاء المؤقت") } })
}
