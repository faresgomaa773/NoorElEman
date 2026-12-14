package site.nooreleman.app

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.ui.navigation.NoorApp
import site.nooreleman.app.ui.theme.NoorTheme

/** رحلة القارئ: تبويب القرآن ← فهرس السور ← سورة ← رجوع. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-xxhdpi")
class QuranFlowTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun openQuran() {
        rule.setContent {
            NoorTheme {
                NoorApp()
            }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("tab-quran").performClick()
        rule.waitForIdle()
    }

    @Test
    fun quranTabOpensTheSurahIndex() {
        openQuran()
        rule.onNodeWithTag("screen-quran").assertIsDisplayed()
        rule.onNodeWithTag("surah-list").assertIsDisplayed()
        rule.onNodeWithTag("surah-1").assertIsDisplayed()
    }

    @Test
    fun openingASurahShowsItsAyahs() {
        openQuran()
        rule.onNodeWithTag("surah-1").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("screen-reading-1").assertIsDisplayed()
        rule.onNodeWithTag("ayah-1").assertIsDisplayed()
    }

    @Test
    fun juzTabListsTheJuzIndex() {
        openQuran()
        rule.onNodeWithTag("tab-juz").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("juz-list").assertIsDisplayed()
        rule.onNodeWithTag("juz-1").assertIsDisplayed()
    }

    @Test
    fun backFromReadingReturnsToTheIndex() {
        openQuran()
        rule.onNodeWithTag("surah-1").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("reading-back").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("screen-quran").assertIsDisplayed()
    }
}
