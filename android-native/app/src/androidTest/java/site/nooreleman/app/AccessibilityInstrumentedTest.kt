package site.nooreleman.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * كل هدف تفاعلي في الشريط السفلي لازم يكون له اسم مقروء لقارئ الشاشة،
 * والتنقل بين الشاشات لازم يشتغل على جهاز حقيقي.
 */
@RunWith(AndroidJUnit4::class)
class AccessibilityInstrumentedTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun everyTabHasAccessibleLabel() {
        val routes = listOf("home", "quran", "adhkar", "prayer", "profile")
        routes.forEach { route ->
            val node = rule.onNodeWithTag("tab-$route")
            node.assertIsDisplayed()
            val config = node.fetchSemanticsNode().config
            assertTrue(
                "تبويب $route مالوش contentDescription",
                config.contains(androidx.compose.ui.semantics.SemanticsProperties.ContentDescription),
            )
        }
    }

    @Test
    fun navigatingToQuranShowsSurahList() {
        rule.onNodeWithTag("tab-quran").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("screen-quran").assertIsDisplayed()
        assertTrue(rule.onAllNodesWithText("سورة الفاتحة").fetchSemanticsNodes().isNotEmpty())
    }
}
