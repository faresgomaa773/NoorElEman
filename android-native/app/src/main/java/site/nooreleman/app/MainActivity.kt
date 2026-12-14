package site.nooreleman.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import site.nooreleman.app.data.ReadingPreferences
import site.nooreleman.app.ui.navigation.NoorApp
import site.nooreleman.app.ui.theme.NoorTheme

class MainActivity : ComponentActivity() {

    private companion object {
        const val PREFS_NAME = "noor_prefs"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // الشاشة بتمتد ورا أشرطة النظام، والمساحات بتتعالج في الكومبوزبل.
        enableEdgeToEdge()
        val preferences = ReadingPreferences(getSharedPreferences(PREFS_NAME, MODE_PRIVATE))
        setContent {
            var themeMode by remember { mutableIntStateOf(preferences.themeMode) }
            val darkTheme = when (themeMode) {
                ReadingPreferences.THEME_DARK -> true
                ReadingPreferences.THEME_LIGHT -> false
                else -> isSystemInDarkTheme()
            }
            NoorTheme(darkTheme = darkTheme) {
                NoorApp(
                    themeMode = themeMode,
                    onThemeModeChange = { mode ->
                        preferences.themeMode = mode
                        themeMode = mode
                    },
                )
            }
        }
    }
}
