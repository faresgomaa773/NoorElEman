package site.nooreleman.app

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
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


    /** كل عنصر قابل للضغط في الشاشات الرئيسية لازم يكون له اسم: نص أو contentDescription. */
    @Test
    fun everyClickableNodeHasANameOnEveryMainScreen() {
        val routes = listOf("home", "quran", "adhkar", "prayer", "profile")
        val unnamed = mutableListOf<String>()

        routes.forEach { route ->
            rule.onNodeWithTag("tab-$route").performClick()
            rule.waitForIdle()
            val clickables = rule.onAllNodes(
                SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick),
                useUnmergedTree = true,
            )
            clickables.fetchSemanticsNodes().forEachIndexed { index, node ->
                val config = node.config
                val hasText = config.contains(SemanticsProperties.Text) &&
                    config[SemanticsProperties.Text].any { it.text.isNotBlank() }
                val hasLabel = config.contains(SemanticsProperties.ContentDescription) &&
                    config[SemanticsProperties.ContentDescription].any { it.isNotBlank() }
                if (!hasText && !hasLabel) unnamed += "$route#$index"
            }
        }

        assertTrue("عناصر قابلة للضغط بدون اسم: ${unnamed.joinToString(", ")}", unnamed.isEmpty())
    }

    @Test
    fun navigatingToQuranShowsSurahList() {
        rule.onNodeWithTag("tab-quran").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("screen-quran").assertIsDisplayed()
        assertTrue(rule.onAllNodesWithText("سورة الفاتحة").fetchSemanticsNodes().isNotEmpty())
    }
}
