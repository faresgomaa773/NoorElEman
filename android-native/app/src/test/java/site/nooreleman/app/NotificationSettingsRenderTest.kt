package site.nooreleman.app

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import site.nooreleman.app.notifications.SoundMode
import site.nooreleman.app.ui.notifications.NotificationSettingsScreen
import site.nooreleman.app.ui.notifications.NotificationUiState
import site.nooreleman.app.ui.theme.NoorTheme
import java.io.File

/**
 * شاشة إشعارات الصلاة: الحالة العادية وحالة «فيه حاجة ناقصة».
 * كل رقم/حالة بتتعرض من الحالة اللي بتتبعت، والاختبار بيتحقق من النص الظاهر.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w411dp-h891dp-xxhdpi")
class NotificationSettingsRenderTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun render(state: NotificationUiState, onSound: (SoundMode) -> Unit = {}) {
        rule.setContent {
            NoorTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    NotificationSettingsScreen(state = state, onSoundModeChange = onSound)
                }
            }
        }
        rule.waitForIdle()
    }

    @Test
    fun theNormalStateShowsTheChoicesAndNoWarnings() {
        render(
            NotificationUiState(
                enabled = true,
                soundMode = SoundMode.Alert,
                reminderMinutes = 10,
                degraded = false,
                notificationsAllowed = true,
                showBatteryHint = false,
            ),
        )
        rule.onNodeWithTag("screen-notifications").assertIsDisplayed()
        // إذن النظام موجود ⇒ المفتاح شغال
        rule.onNodeWithTag("notif-enabled").assertIsOn()
        // والسهم في آخر الصفوف اللي بتتغيّر
        rule.onNodeWithTag("notif-sound-chevron", useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithTag("notif-reminder-chevron", useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithTag("notif-sound-value", useUnmergedTree = true).assertTextEquals("تنبيه")
        rule.onNodeWithTag("notif-reminder-value", useUnmergedTree = true).assertTextEquals("قبلها ١٠ دقيقة")
        rule.onNodeWithTag("notif-degraded").assertDoesNotExist()
        rule.onNodeWithTag("notif-blocked").assertDoesNotExist()
        rule.onNodeWithTag("notif-battery-hint").assertDoesNotExist()
        capture("notifications-screen.png")
    }

    @Test
    fun theBrokenStateSaysExactlyWhatIsMissing() {
        render(
            NotificationUiState(
                enabled = true,
                soundMode = SoundMode.Silent,
                reminderMinutes = 0,
                degraded = true,
                notificationsAllowed = false,
                showBatteryHint = true,
            ),
        )
        // الإذن مرفوض ⇒ المفتاح مايبنش شغال حتى لو التفضيل مفتوح
        rule.onNodeWithTag("notif-enabled").assertIsOff()
        rule.onNodeWithTag("notif-sound-value", useUnmergedTree = true).assertTextEquals("صامت")
        rule.onNodeWithTag("notif-reminder-value", useUnmergedTree = true).assertTextEquals("بدون تذكير")
        // البانرات: تأخير المنبّه، والإشعارات المقفولة، وتوفير البطارية.
        rule.onNodeWithTag("notif-degraded").assertIsDisplayed()
        rule.onNodeWithTag("notif-fix-exact").assertIsDisplayed()
        rule.onNodeWithTag("notif-blocked").assertIsDisplayed()
        rule.onNodeWithTag("notif-fix-permission").assertIsDisplayed()
        rule.onNodeWithTag("notif-battery-hint").assertIsDisplayed()
        rule.onNodeWithTag("notif-battery-settings").assertIsDisplayed()
        capture("notifications-screen-broken.png")
    }

    @Test
    fun tappingTheSoundRowCyclesToTheNextMode() {
        var chosen: SoundMode? = null
        render(
            NotificationUiState(
                enabled = true,
                soundMode = SoundMode.Alert,
                reminderMinutes = 0,
                degraded = false,
                notificationsAllowed = true,
                showBatteryHint = false,
            ),
            onSound = { chosen = it },
        )
        rule.onNodeWithTag("notif-sound").performClick()
        rule.waitForIdle()
        assertEquals("تنبيه ← أذان", SoundMode.Adhan, chosen)
    }

    private fun capture(fileName: String) {
        val bitmap: Bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val outDir = File("../../ci-results").absoluteFile.apply { mkdirs() }
        require(outDir.name == "ci-results" && outDir.isDirectory) { "مسار اللقطات غلط: $outDir" }
        File(outDir, fileName).outputStream().use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
    }
}
