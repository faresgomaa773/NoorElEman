package site.nooreleman.app

import android.content.Intent
import androidx.compose.runtime.mutableIntStateOf
import site.nooreleman.app.notifications.WirdReminders
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import site.nooreleman.app.ui.navigation.NoorApp
import site.nooreleman.app.ui.theme.NoorTheme

class MainActivity : ComponentActivity() {
    private val dailyRequest = mutableIntStateOf(0)

    private fun handleReminder(intent: Intent?) {
        if (intent?.action == PrayerWidget.OPEN) {
            dailyRequest.intValue = -1
            intent.action = null
        } else if (intent?.action == WirdReminders.OPEN) {
            dailyRequest.intValue = 1
            intent.action = null
        }
    }

    override fun onStop() {
        super.onStop()
        NoorWidget.refresh(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleReminder(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // الشاشة بتمتد ورا أشرطة النظام، والمساحات بتتعالج في الكومبوزبل.
        if (savedInstanceState == null) handleReminder(intent)
        enableEdgeToEdge()
        setContent {
            NoorTheme {
                NoorApp(openWird = dailyRequest.intValue, onOpened = { dailyRequest.intValue = 0 })
            }
        }
    }
}
