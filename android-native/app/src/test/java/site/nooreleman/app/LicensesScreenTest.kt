package site.nooreleman.app

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.ui.licenses.LicensesScreen
import site.nooreleman.app.ui.theme.NoorTheme

/**
 * شاشة المصادر والتراخيص: الشروط اللي بتفرضها الرخص لازم تكون ظاهرة للنص،
 * مش في ملف في المستودع بس.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-xxhdpi")
class LicensesScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun open() {
        rule.setContent { NoorTheme { LicensesScreen(onBack = {}) } }
        rule.waitForIdle()
    }

    @Test
    fun theTanzilNoticeAndItsLinkAreShown() {
        open()
        rule.onNodeWithTag("license-tanzil").assertIsDisplayed()
        rule.onNodeWithTag("license-tanzil-body").assertTextContains("Tanzil Quran Text", substring = true)
        rule.onNodeWithTag("license-tanzil-body").assertTextContains("CHANGING IT IS NOT ALLOWED", substring = true)
        rule.onNodeWithTag("license-tanzil-body").assertTextContains("Creative Commons Attribution 3.0", substring = true)
        rule.onNodeWithTag("license-tanzil-link-tanzil.net").assertExists()
    }

    @Test
    fun theFontLicenceIsShown() {
        open()
        rule.onNodeWithTag("license-font-body").assertTextContains("Amiri Quran", substring = true)
        rule.onNodeWithTag("license-font-body").assertTextContains("SIL Open Font License", substring = true)
        rule.onNodeWithTag("license-font-link-SIL OFL 1.1").assertExists()
    }

    @Test
    fun thereIsAPlaceForEveryNewResource() {
        open()
        rule.onNodeWithTag("license-placeholder").assertExists()
        rule.onNodeWithTag("licenses-back").assertIsDisplayed()
    }
}
