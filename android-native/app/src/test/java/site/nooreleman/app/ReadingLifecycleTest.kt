package site.nooreleman.app

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import site.nooreleman.app.data.ReadingPreferences
import site.nooreleman.app.ui.quran.ReadingScreen
import site.nooreleman.app.ui.theme.NoorTheme

/**
 * دورة حياة شاشة القراءة: إعادة بناء الشاشة (زي ما النظام بيعمل لما يقتل
 * العملية ويرجّعها)، الخروج للخلفية والرجوع، والوضع الأفقي.
 * المطلوب: ما تقعش، وما تضيّعش الموضع ولا حجم الخط.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-xxhdpi")
class ReadingLifecycleTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun awaitTag(tag: String) {
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun openReading(surah: Int = 1) {
        rule.setContent {
            NoorTheme {
                ReadingScreen(surahNumber = surah, onBack = {})
            }
        }
        rule.waitForIdle()
        awaitTag("ayah-list")
    }

    @Test
    fun thePositionSurvivesTheScreenBeingRebuilt() {
        val tester = StateRestorationTester(rule)
        tester.setContent {
            NoorTheme {
                ReadingScreen(surahNumber = 1, onBack = {})
            }
        }
        rule.waitForIdle()
        awaitTag("ayah-list")
        rule.onNodeWithTag("ayah-list").performScrollToIndex(3)
        rule.waitForIdle()

        tester.emulateSavedInstanceStateRestore()
        rule.waitForIdle()
        awaitTag("screen-reading-1")

        val saved = ReadingPreferences.open(ApplicationProvider.getApplicationContext()).lastAyah(1)
        assertTrue("الموضع بعد إعادة البناء: $saved", saved in 3..5)
    }

    @Test
    // مقاس تليفون حقيقي: الاختبار بيشترط إن صف حجم الخط يبقى ظاهر على الشاشة،
    // والمقاس الافتراضي للاختبار (٣٢٠×٤٧٠dp) أصغر من أي جهاز فعلي.
    @Config(qualifiers = "ar-rSA-ldrtl-w411dp-h891dp-xxhdpi")
    fun theFontSizeSurvivesTheScreenBeingRebuilt() {
        val tester = StateRestorationTester(rule)
        tester.setContent {
            NoorTheme {
                ReadingScreen(surahNumber = 1, onBack = {})
            }
        }
        rule.waitForIdle()
        awaitTag("reading-font-value")
        rule.onNodeWithTag("reading-font-up").performClick()
        rule.waitForIdle()

        tester.emulateSavedInstanceStateRestore()
        rule.waitForIdle()
        awaitTag("reading-font-value")
        // الاختبار متثبّت على مقاس تليفون حقيقي (٤١١×٨٩١dp) في @Config،
        // فبنشترط الاتنين: القيمة اتستعادت، والصف ظاهر على الشاشة.
        // لو ظهر إنه مش ظاهر على المقاس ده، تبقى مشكلة تخطيط في الشاشة نفسها.
        rule.onNodeWithTag("reading-font-value")
            .assertTextContains("١١٥٪", substring = true)
            .assertIsDisplayed()
        assertEquals(1, ReadingPreferences.open(ApplicationProvider.getApplicationContext()).fontStep)
    }

    @Test
    fun goingToTheBackgroundAndBackKeepsTheScreen() {
        openReading()
        rule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        rule.waitForIdle()
        awaitTag("screen-reading-1")
        rule.onNodeWithTag("screen-reading-1").assertIsDisplayed()
    }

    @Test
    fun theScreenRendersInLandscape() {
        RuntimeEnvironment.setQualifiers("+land")
        openReading()
        rule.onNodeWithTag("screen-reading-1").assertIsDisplayed()
        rule.onNodeWithTag("ayah-1").assertIsDisplayed()
    }
}
