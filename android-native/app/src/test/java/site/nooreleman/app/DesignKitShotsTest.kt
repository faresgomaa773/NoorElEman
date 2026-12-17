package site.nooreleman.app

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import site.nooreleman.app.ui.notifications.NotificationUiState
import site.nooreleman.app.notifications.SoundMode
import site.nooreleman.app.qibla.CompassReading
import site.nooreleman.app.qibla.CompassState
import site.nooreleman.app.prayer.PrayerCities
import site.nooreleman.app.ui.downloads.DownloadsScreen
import site.nooreleman.app.ui.notifications.NotificationSettingsScreen
import site.nooreleman.app.ui.placeholder.PlaceholderScreen
import site.nooreleman.app.ui.prayer.PrayerScreen
import site.nooreleman.app.ui.prayer.PrayerUi
import site.nooreleman.app.ui.qibla.QiblaScreen
import site.nooreleman.app.ui.qibla.QiblaUi
import site.nooreleman.app.ui.tasbih.TasbihCounterCard
import site.nooreleman.app.ui.theme.NoorTheme
import java.io.File

/**
 * لقطات بقية الشاشات على ٣٩٠×٨٤٤ عربي RTL لطقم التصميم: المواقيت، القبلة،
 * الإشعارات، التنزيلات، حسابي، السبحة. الشاشات التانية بتترسم في
 * `UxShots390Test` بنفس المقاس.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w390dp-h844dp-xxhdpi")
class DesignKitShotsTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val makkah get() = PrayerCities.byId("makkah")!!
    private val riyadh get() = PrayerCities.byId("riyadh")!!
    private val now = java.time.Instant.parse("2026-12-15T10:07:42Z")

    @Test
    fun prayer() {
        shot("prayer") {
            PrayerScreen(
                state = PrayerUi.state(makkah, now),
                selected = makkah,
                onSelectCity = {},
            )
        }
    }

    @Test
    fun qibla() {
        shot("qibla") {
            QiblaScreen(
                state = QiblaUi.state(riyadh, CompassReading(200f, CompassState.Reliable)),
                onBack = {},
                onCalibrate = {},
            )
        }
    }

    @Test
    fun qiblaCalibration() {
        shot("qibla-calibration") {
            QiblaScreen(
                state = QiblaUi.state(riyadh, CompassReading(0f, CompassState.NeedsCalibration)),
                onBack = {},
                onCalibrate = {},
            )
        }
    }

    @Test
    fun notifications() {
        shot("notifications") {
            NotificationSettingsScreen(
                state = NotificationUiState(
                    enabled = true,
                    soundMode = SoundMode.Alert,
                    reminderMinutes = 10,
                    degraded = false,
                    notificationsAllowed = true,
                    showBatteryHint = false,
                ),
            )
        }
    }

    @Test
    fun downloads() {
        shot("downloads") { DownloadsScreen(onBack = {}) }
    }

    @Test
    fun profile() {
        shot("profile") {
            PlaceholderScreen(
                tag = "screen-profile",
                title = "حسابي",
                description = "تسجيل الدخول ومزامنة الورد في الخطوة الجاية.",
            )
        }
    }

    @Test
    fun tasbih() {
        shot("tasbih") {
            val prefs = rule.activity.getSharedPreferences("design-kit", android.content.Context.MODE_PRIVATE)
            TasbihCounterCard(counter = site.nooreleman.app.data.TasbihCounter(prefs))
        }
    }

    private fun shot(fileName: String, content: @Composable () -> Unit) {
        rule.setContent {
            NoorTheme {
                Surface(modifier = Modifier.fillMaxSize()) { content() }
            }
        }
        rule.waitForIdle()
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val outDir = File("../../ci-results").absoluteFile.apply { mkdirs() }
        File(outDir, "shots390-$fileName.png").outputStream().use { stream ->
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)
        }
    }
}
