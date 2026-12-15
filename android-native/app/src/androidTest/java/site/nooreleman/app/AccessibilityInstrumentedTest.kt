package site.nooreleman.app

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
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
                config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().any { it.isNotBlank() },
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
            awaitTag("screen-$route")
            if (route == "quran") awaitTag("surah-1")
            val clickables = rule.onAllNodes(
                SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick),
                // Accessibility labels can be supplied by a text/icon child. Test the
                // merged semantic node exposed by the actionable component.
                useUnmergedTree = false,
            )
            val nodes = clickables.fetchSemanticsNodes()
            assertTrue("No actionable nodes to audit on $route", nodes.isNotEmpty())
            nodes.forEachIndexed { index, node ->
                val config = node.config
                val hasText = config.contains(SemanticsProperties.Text) &&
                    config[SemanticsProperties.Text].any { it.text.isNotBlank() }
                val hasLabel = config.contains(SemanticsProperties.ContentDescription) &&
                    config[SemanticsProperties.ContentDescription].any { it.isNotBlank() }
                if (!hasText && !hasLabel) {
                    val tag = config.getOrNull(SemanticsProperties.TestTag) ?: "#$index"
                    unnamed += "$route/$tag"
                }
            }
        }

        assertTrue("عناصر قابلة للضغط بدون اسم: ${unnamed.joinToString(", ")}", unnamed.isEmpty())
    }

    @Test
    fun navigatingToQuranShowsSurahList() {
        rule.onNodeWithTag("tab-quran").performClick()
        awaitTag("surah-1")
        rule.onNodeWithTag("screen-quran").assertIsDisplayed()
        rule.onNodeWithTag("surah-list").assertIsDisplayed()
        rule.onNodeWithTag("surah-1").assertIsDisplayed().assertTextContains("سورة الفاتحة")
    }

    private fun awaitTag(tag: String) {
        val deadline = System.nanoTime() + 10_000_000_000L
        do {
            rule.mainClock.advanceTimeByFrame()
            rule.waitForIdle()
            if (rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()) return
        } while (System.nanoTime() < deadline)
        error("Expected screen content did not load: $tag")
    }
}
