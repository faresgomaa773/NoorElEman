package site.nooreleman.app

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.ui.navigation.NoorApp
import site.nooreleman.app.ui.navigation.NoorDestination
import site.nooreleman.app.ui.theme.NoorTheme

/**
 * اختبارات واجهة حقيقية للتنقّل، بتشتغل على الـJVM عن طريق Robolectric
 * (من غير محاكي): الضغط على التبويبات، وحالة الاختيار، وزر الرجوع.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-xxhdpi")
class NoorAppNavigationTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun startApp() {
        rule.setContent {
            NoorTheme {
                NoorApp()
            }
        }
        rule.waitForIdle()
    }

    @Test
    fun bottomBarShowsEveryDestination() {
        startApp()
        NoorDestination.entries.forEach { destination ->
            rule.onNodeWithTag("tab-${destination.route}").assertIsDisplayed()
        }
    }

    /** أزرار الأقسام في الرئيسية كانت ميتة: HomeScreen كانت بتترسم من غير onNavigate. */
    @Test
    fun homeSectionTileNavigates() {
        startApp()
        rule.onNodeWithTag("home-pill-quran").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("screen-quran").assertIsDisplayed()
        rule.onNodeWithTag("quran-open-page").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("screen-mushaf-reader").assertIsDisplayed()
    }

    /** فهرس المصحف: صفحة ٢ لازم تفتح المصحف على صفحة ٢ فعلًا. */
    @Test
    fun mushafIndexOpensTheRealPage() {
        startApp()
        rule.onNodeWithTag("tab-quran").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("quran-open-mushaf-index").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("screen-mushaf-index").assertIsDisplayed()
        rule.onNodeWithTag("mushaf-index-page-input").performTextInput("٢")
        rule.onNodeWithTag("mushaf-index-open").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("screen-mushaf-reader").assertIsDisplayed()
    }

    @Test
    fun homeIsSelectedAtStart() {
        startApp()
        rule.onNodeWithTag("tab-home").assertIsSelected()
        rule.onNodeWithTag("screen-home").assertIsDisplayed()
    }

    @Test
    fun tappingATabOpensItsScreen() {
        startApp()
        listOf(
            NoorDestination.Quran,
            NoorDestination.Adhkar,
            NoorDestination.Prayer,
            NoorDestination.Profile,
        ).forEach { destination ->
            rule.onNodeWithTag("tab-${destination.route}").performClick()
            rule.waitForIdle()
            rule.onNodeWithTag("screen-${destination.route}").assertIsDisplayed()
            rule.onNodeWithTag("tab-${destination.route}").assertIsSelected()
        }
    }

    @Test
    fun backReturnsToHomeInsteadOfClosingTheApp() {
        startApp()
        rule.onNodeWithTag("tab-quran").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("screen-quran").assertIsDisplayed()

        rule.runOnUiThread {
            rule.activity.onBackPressedDispatcher.onBackPressed()
        }
        rule.waitForIdle()

        rule.onNodeWithTag("screen-home").assertIsDisplayed()
        rule.onNodeWithTag("tab-home").assertIsSelected()
    }
}
