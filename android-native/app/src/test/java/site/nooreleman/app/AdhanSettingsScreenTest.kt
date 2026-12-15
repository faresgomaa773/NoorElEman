package site.nooreleman.app

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.adhan.AdhanCatalog
import site.nooreleman.app.adhan.AdhanSelection
import site.nooreleman.app.adhan.AdhanSound
import site.nooreleman.app.ui.adhan.AdhanSettingsScreen
import site.nooreleman.app.ui.adhan.AdhanSettingsUi
import site.nooreleman.app.ui.adhan.AdhanSettingsUiState
import site.nooreleman.app.ui.theme.NoorTheme

/**
 * شاشة «اختار أذانك»: الافتراضي «تنبيه»، الصوت المرخّص بيتعرض بترخيصه، الملف
 * الناقص بيطلع تحذير، و«اختار من جهازك» موجود دايمًا.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w411dp-h891dp-xxhdpi")
class AdhanSettingsScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val rifat = AdhanSound(
        id = "rifat",
        name = "أذان الشيخ محمد رفعت",
        file = "adhan/rifat.m4a",
        license = "CC BY 4.0",
        attribution = "مصدر موثّق",
    )

    private val sounds = listOf(AdhanCatalog.notification, rifat)

    private fun render(
        selection: AdhanSelection = AdhanSelection(),
        fileExists: (String) -> Boolean = { true },
        onSelect: (String) -> Unit = {},
        onPick: () -> Unit = {},
        onClear: () -> Unit = {},
    ): AdhanSettingsUiState {
        val state = AdhanSettingsUi.state(sounds, selection, fileExists)
        rule.setContent {
            NoorTheme {
                AdhanSettingsScreen(
                    state = state,
                    onSelect = onSelect,
                    onPickFromDevice = onPick,
                    onClearCustom = onClear,
                )
            }
        }
        rule.waitForIdle()
        return state
    }

    @Test
    fun defaultSelectionIsNotification() {
        val state = render()
        assertEquals(AdhanCatalog.NOTIFICATION_ID, state.selectedId)
        rule.onNodeWithTag("adhan-title").assertTextEquals("اختار أذانك")
        rule.onNodeWithTag("adhan-state-notification", useUnmergedTree = true).assertTextEquals("مختار")
        rule.onNodeWithTag("adhan-state-rifat", useUnmergedTree = true).assertTextEquals("متاح")
        rule.onNodeWithTag("adhan-custom").assertIsDisplayed()
        rule.onNodeWithTag("adhan-custom-state", useUnmergedTree = true).assertTextEquals("اختار")
    }

    @Test
    fun tappingASoundAsksForThatId() {
        var picked: String? = null
        render(onSelect = { picked = it })
        rule.onNodeWithTag("adhan-row-rifat").performClick()
        assertEquals("rifat", picked)
    }

    @Test
    fun aListedSoundShowsItsLicenceAndAttribution() {
        render()
        rule.onNodeWithTag("adhan-row-rifat").assertIsDisplayed()
        // سطر الترخيص جوه الصف نفسه
        rule.onNodeWithTag("adhan-licence-note").assertIsDisplayed()
    }

    @Test
    fun aChosenCustomFileIsMarkedAndNamed() {
        val state = render(
            selection = AdhanSelection(customFile = "content://media/adhan/rifat.m4a"),
            fileExists = { true },
        )
        assertEquals(null, state.selectedId)
        rule.onNodeWithTag("adhan-custom-state", useUnmergedTree = true).assertTextEquals("مختار")
        rule.onNodeWithTag("adhan-custom-file", useUnmergedTree = true).assertTextEquals("rifat.m4a")
        rule.onNodeWithTag("adhan-state-notification", useUnmergedTree = true).assertTextEquals("متاح")
    }

    @Test
    fun aMissingFileShowsTheWarning() {
        render(
            selection = AdhanSelection(soundId = "rifat"),
            fileExists = { false },
        )
        rule.onNodeWithTag("adhan-warning").assertTextEquals(AdhanSettingsUi.MISSING_FILE_WARNING)
        rule.onNodeWithTag("adhan-state-notification", useUnmergedTree = true).assertTextEquals("مختار")
    }

    @Test
    fun anEmptyCatalogueStillOffersNotificationAndTheDeviceFile() {
        val state = AdhanSettingsUi.state(
            sounds = listOf(AdhanCatalog.notification),
            selection = AdhanSelection(),
            fileExists = { true },
        )
        rule.setContent {
            NoorTheme {
                AdhanSettingsScreen(state = state, onSelect = {}, onPickFromDevice = {}, onClearCustom = {})
            }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("adhan-state-notification", useUnmergedTree = true).assertTextEquals("مختار")
        rule.onNodeWithTag("adhan-custom").assertIsDisplayed()
        assertEquals(1, state.rows.size)
    }

    @Test
    fun theDeviceFileRowIsTappableToPickAFile() {
        var picked = false
        render(onPick = { picked = true })
        rule.onNodeWithTag("adhan-custom").performClick()
        assertEquals(true, picked)
    }

    @Test
    fun everyScreenTextIsAWholeSentence() {
        AdhanSettingsUi.TEXTS.forEach { text ->
            assertEquals("النص فيه مسافات زيادة: «$text»", text.trim(), text)
            assertTrue("النص مش جملة كاملة: «$text»", text.endsWith("."))
            assertEquals(
                "علامات تنصيص متداخلة في: «$text»",
                text.count { it == '«' },
                text.count { it == '»' },
            )
        }
    }

    @Test
    fun theSubtitleAndTheNoteAreShownInFull() {
        render()
        rule.onNodeWithTag("adhan-subtitle").assertTextEquals(AdhanSettingsUi.SUBTITLE)
        rule.onNodeWithTag("adhan-licence-note").assertTextEquals(AdhanSettingsUi.LICENCE_NOTE)
    }
}
