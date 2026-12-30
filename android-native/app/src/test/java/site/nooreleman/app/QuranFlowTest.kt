package site.nooreleman.app

import androidx.activity.ComponentActivity
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import site.nooreleman.app.data.ReadingPreferences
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

    // v2 queues coroutine continuations on the test scheduler instead of
    // resuming composition inline on the database I/O worker during layout.
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun openQuran(forceLtr: Boolean = false) {
        rule.setContent {
            NoorTheme {
                if (forceLtr) CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) { NoorApp() }
                else NoorApp()
            }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("tab-quran").performClick()
        rule.waitForIdle()
        awaitTag("surah-1")
    }

    /**
     * التحميل من قاعدة البيانات على IO، والـCompose test ما بيستناش غير
     * الـmain thread، فالضغط بييجي قبل ما القائمة تظهر لو استنينا waitForIdle بس.
     */
    private fun awaitTag(tag: String) {
        val deadline = System.nanoTime() + 10_000_000_000L
        do {
            rule.waitForIdle()
            if (rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()) return
        } while (System.nanoTime() < deadline)
        error("Compose node did not appear: $tag")
    }

    @Test
    @Config(qualifiers = "en-rUS-ldltr-w360dp-h780dp-xxhdpi")
    fun readingOpensMushafChangesPagesAndSharesTheFontControl() {
        openQuran(forceLtr = true)
        rule.onNodeWithTag("surah-1").performClick()
        awaitTag("ayah-1")
        rule.onNodeWithTag("reading-open-mushaf").performClick()
        awaitTag("mushaf-page-number-1")
        val toolbarEdges = listOf("mushaf-close", "mushaf-previous", "mushaf-next", "reading-font-value",
            "reading-font-down", "reading-font-up").map { tag ->
            rule.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        }
        assertTrue("Mushaf tools must run right to left even in an LTR host: $toolbarEdges",
            toolbarEdges.zipWithNext().all { (right, left) -> right.left >= left.right })
        val viewport = rule.onNodeWithTag("mushaf-viewport", useUnmergedTree = true).fetchSemanticsNode()
        assertEquals(0f, viewport.config[SemanticsProperties.HorizontalScrollAxisRange].maxValue(), 0.1f)
        assertEquals(0f, viewport.config[SemanticsProperties.VerticalScrollAxisRange].maxValue(), 0.1f)
        rule.onNodeWithTag("reading-font-up").performClick()
        rule.onNodeWithTag("reading-font-value").assertTextContains("١١٥٪", substring = true)
        rule.onNodeWithTag("mushaf-next").performClick()
        awaitTag("mushaf-page-number-2")
        rule.onNodeWithTag("mushaf-page-number-2").assertTextEquals("٢")
        rule.onNodeWithTag("mushaf-close").performClick()
        awaitTag("ayah-1")
        rule.onNodeWithTag("reading-font-value").assertTextContains("١١٥٪", substring = true)
    }

    @Test
    fun pageFocusRestoresToolsWithoutLosingThePage() {
        openQuran()
        rule.onNodeWithTag("surah-1").performClick()
        awaitTag("reading-open-mushaf")
        rule.onNodeWithTag("reading-open-mushaf").performClick()
        awaitTag("mushaf-page-number-1")
        rule.onNodeWithTag("mushaf-swipe").performClick()
        rule.onNodeWithTag("mushaf-toolbar").assertDoesNotExist()
        rule.onNodeWithTag("mushaf-page-number-1").assertIsDisplayed()
        rule.onNodeWithTag("mushaf-swipe").performClick()
        rule.onNodeWithTag("mushaf-toolbar").assertIsDisplayed()
        rule.onNodeWithTag("mushaf-next").performClick()
        awaitTag("mushaf-page-number-2")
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
        awaitTag("screen-reading-1")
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
        awaitTag("reading-back")
        rule.onNodeWithTag("reading-back").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("screen-quran").assertIsDisplayed()
    }

    @Test
    fun theSurahOpensWhereHeLeftIt() {
        ReadingPreferences.open(ApplicationProvider.getApplicationContext<Context>()).savePosition(1, 5)
        openQuran()
        rule.onNodeWithTag("surah-1").performClick()
        rule.waitForIdle()
        awaitTag("ayah-5")
        rule.onNodeWithTag("ayah-5").assertIsDisplayed()
        rule.onNodeWithTag("ayah-1").assertDoesNotExist()
    }

    @Test
    fun scrollingSavesThePosition() {
        openQuran()
        rule.onNodeWithTag("surah-1").performClick()
        rule.waitForIdle()
        awaitTag("ayah-list")
        rule.onNodeWithTag("ayah-list").performScrollToIndex(3)
        rule.waitForIdle()
        val saved = ReadingPreferences.open(ApplicationProvider.getApplicationContext()).lastAyah(1)
        assertTrue("الموضع المحفوظ: $saved", saved in 3..5)
    }

    @Test
    fun theFontButtonsChangeTheSizeAndRememberIt() {
        openQuran()
        rule.onNodeWithTag("surah-1").performClick()
        rule.waitForIdle()
        awaitTag("reading-font-value")
        rule.onNodeWithTag("reading-font-value").assertTextEquals("١٠٠٪ · تباعد ١٠٠٪")
        rule.onNodeWithTag("reading-font-up").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("reading-font-value").assertTextEquals("١١٥٪ · تباعد ١٠٠٪")
        rule.onNodeWithTag("reading-font-down").performClick()
        rule.onNodeWithTag("reading-font-down").performClick()
        rule.waitForIdle()
        awaitTag("reading-font-value")
        rule.onNodeWithTag("reading-font-value").assertTextEquals("١٠٠٪ · تباعد ١٠٠٪")
        assertEquals(0, ReadingPreferences.open(ApplicationProvider.getApplicationContext()).fontStep)
    }

    @Test
    fun theLineSpacingButtonsDoNotTouchTheFontSize() {
        openQuran()
        rule.onNodeWithTag("surah-1").performClick()
        rule.waitForIdle()
        awaitTag("reading-font-value")
        rule.onNodeWithTag("reading-line-up").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("reading-font-value").assertTextEquals("١٠٠٪ · تباعد ١١٥٪")
        rule.onNodeWithTag("reading-line-down").performClick()
        rule.onNodeWithTag("reading-line-down").performClick()
        rule.waitForIdle()
        awaitTag("reading-font-value")
        rule.onNodeWithTag("reading-font-value").assertTextEquals("١٠٠٪ · تباعد ١٠٠٪")
        assertEquals(0, ReadingPreferences.open(ApplicationProvider.getApplicationContext()).fontStep)
        assertEquals(0, ReadingPreferences.open(ApplicationProvider.getApplicationContext()).lineStep)
    }

    @Test
    fun searchingTheTextOpensTheAyahHePicked() {
        openQuran()
        rule.onNodeWithTag("quran-search").performTextInput("الرحمن")
        awaitTag("search-results")
        rule.onNodeWithTag("search-hit-1-1").performClick()
        rule.waitForIdle()
        awaitTag("screen-reading-1")
        rule.onNodeWithTag("ayah-1").assertIsDisplayed()
    }

    @Test
    fun oneLetterKeepsTheIndexInsteadOfSearching() {
        openQuran()
        rule.onNodeWithTag("quran-search").performTextInput("ا")
        rule.waitForIdle()
        rule.onNodeWithTag("surah-list").assertIsDisplayed()
    }

    @Test
    fun theBookmarksTabStartsWithAnEmptyState() {
        openQuran()
        rule.onNodeWithTag("tab-bookmarks").performClick()
        awaitTag("bookmarks-empty")
        rule.onNodeWithTag("bookmarks-empty").assertIsDisplayed()
    }

    @Test
    fun savingAnAyahShowsItInTheBookmarksTab() {
        openQuran()
        rule.onNodeWithTag("surah-1").performClick()
        rule.waitForIdle()
        awaitTag("bookmark-1")
        rule.onNodeWithTag("bookmark-1").performClick()
        rule.waitForIdle()
        rule.onNodeWithTag("reading-back").performClick()
        rule.waitForIdle()
        awaitTag("tab-bookmarks")
        rule.onNodeWithTag("tab-bookmarks").performClick()
        awaitTag("saved-hit-1-1")
        rule.onNodeWithTag("saved-hit-1-1").assertIsDisplayed()
    }

    @Test
    fun aWordWrittenTheModernWayStillFindsTheUthmaniSpelling() {
        // «الصلاة» مكتوبة «الصلوة» في الرسم العثماني: البحث الصارم ما بيلاقيهاش،
        // فالخطة التانية (من غير همزة وحروف مد) هي اللي بتلاقيها.
        openQuran()
        rule.onNodeWithTag("quran-search").performTextInput("الصلاة")
        awaitTag("search-results")
        assertTrue(rule.onAllNodesWithTag("search-results").fetchSemanticsNodes().isNotEmpty())
    }
}
