package site.nooreleman.app

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.ui.mushaf.MushafIndexScreen
import site.nooreleman.app.ui.mushaf.MushafIndexTab

/**
 * فهرس صفحات المصحف: رقم صفحة ١–٦٠٤، والـ٣٠ جزء والـ١١٤ سورة، وكل اختيار
 * بيفتح الصفحة الحقيقية اللي `MushafIndexGateTest` بتثبتها من قاعدة البيانات.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w360dp-h780dp-xxhdpi")
class MushafIndexScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val opened = mutableListOf<Int>()

    private fun start(tab: MushafIndexTab) {
        rule.setContent {
            MushafIndexScreen(onBack = {}, onOpenPage = { opened.add(it) }, initialTab = tab)
        }
        rule.waitForIdle()
        Thread.sleep(600)
        rule.waitForIdle()
    }

    @Test
    fun everyJuzRowIsThereAndOpensItsRealPage() {
        start(MushafIndexTab.Juz)
        rule.onNodeWithTag("screen-mushaf-index").assertIsDisplayed()
        // أول جزء وآخر جزء لازم يكونوا في القايمة
        rule.onNodeWithTag("mushaf-index-list").performScrollToNode(hasTestTag("mushaf-index-juz-1"))
        rule.onNodeWithTag("mushaf-index-juz-1").assertIsDisplayed()
        rule.onNodeWithTag("mushaf-index-juz-1").performClick()
        assertEquals("الجزء ١ لازم يفتح صفحة ١", 1, opened.last())
        rule.onNodeWithTag("mushaf-index-list").performScrollToNode(hasTestTag("mushaf-index-juz-30"))
        rule.onNodeWithTag("mushaf-index-juz-30").performClick()
        assertEquals("الجزء ٣٠ لازم يفتح صفحة ٥٨٢", 582, opened.last())
    }

    @Test
    fun everySurahRowOpensItsRealPage() {
        start(MushafIndexTab.Surahs)
        rule.onNodeWithTag("mushaf-index-list").performScrollToNode(hasTestTag("mushaf-index-surah-1"))
        rule.onNodeWithTag("mushaf-index-surah-1").performClick()
        assertEquals("الفاتحة صفحة ١", 1, opened.last())
        rule.onNodeWithTag("mushaf-index-list").performScrollToNode(hasTestTag("mushaf-index-surah-2"))
        rule.onNodeWithTag("mushaf-index-surah-2").performClick()
        assertEquals("البقرة صفحة ٢", 2, opened.last())
        rule.onNodeWithTag("mushaf-index-list").performScrollToNode(hasTestTag("mushaf-index-surah-114"))
        rule.onNodeWithTag("mushaf-index-surah-114").performClick()
        assertEquals("الناس صفحة ٦٠٤", 604, opened.last())
    }

    @Test
    fun pageInputAcceptsArabicDigitsAndRejectsOutOfRange() {
        start(MushafIndexTab.Juz)
        rule.onNodeWithTag("mushaf-index-page-input").performTextInput("٦٠٤")
        rule.onNodeWithTag("mushaf-index-open").performClick()
        assertEquals("٦٠٤ لازم تفتح صفحة ٦٠٤", 604, opened.last())

        rule.onNodeWithTag("mushaf-index-page-input").performTextInput("٥")
        // صار «٦٠٤٥» → بره المدى
        rule.onNodeWithTag("mushaf-index-open").performClick()
        rule.onNodeWithTag("mushaf-index-page-error").assertIsDisplayed()
        assertEquals("مدخل بره المدى ما يفتحش صفحة", 604, opened.last())
        assertTrue("مفيش صفحة اتفتحت بره المدى", opened.none { it > 604 || it < 1 })
    }
}
