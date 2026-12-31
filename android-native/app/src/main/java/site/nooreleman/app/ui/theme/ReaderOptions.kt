package site.nooreleman.app.ui.theme

import android.content.SharedPreferences
import androidx.compose.runtime.*

internal class ReaderOptions(private val prefs: SharedPreferences) {
    var light by mutableIntStateOf(prefs.getInt("light", 0).coerceIn(0,2))
        private set
    var motion by mutableStateOf(prefs.getBoolean("motion", true))
        private set
    var focus by mutableStateOf(prefs.getBoolean("focus", false))
        private set
    var cream by mutableStateOf(prefs.getBoolean("cream", true))
        private set
    fun lighting(value: Int) { light = value; prefs.edit().putInt("light", value).apply() }
    fun animate(value: Boolean) { motion = value; prefs.edit().putBoolean("motion", value).apply() }
    fun initialFocus(directPage: Boolean) = prefs.getBoolean("focus", directPage)
    fun immersive(value: Boolean) { focus = value; prefs.edit().putBoolean("focus", value).apply() }
    fun parchment(value: Boolean) { cream = value; prefs.edit().putBoolean("cream", value).apply() }
}
internal val LocalReaderOptions = staticCompositionLocalOf<ReaderOptions?> { null }
