package site.nooreleman.app

import android.content.Context
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import site.nooreleman.app.data.TasbihCounter
import site.nooreleman.app.ui.tasbih.TasbihCounterCard
import site.nooreleman.app.ui.theme.NoorTheme

/** العدّاد: كل ضغطة تزوّد فورًا، والعدد المحفوظ بيتقري من كائن جديد. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w411dp-h891dp-xxhdpi")
class TasbihCounterTest {

    @get:Rule
    val rule = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun freshCounter(): TasbihCounter {
        val prefs = context.getSharedPreferences("tasbih-instrumented", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        return TasbihCounter(prefs)
    }

    @Test
    fun fiveTapsPersistAcrossReopen() {
        val counter = freshCounter()
        rule.setContent { NoorTheme { TasbihCounterCard(counter = counter) } }
        repeat(5) {
            rule.onNodeWithTag("tasbih-tap").performClick()
            rule.waitForIdle()
        }
        assertVisibleAndSpokenCount(5)
        val reopened = TasbihCounter(context.getSharedPreferences("tasbih-instrumented", Context.MODE_PRIVATE))
        assertEquals("العدد ضاع بعد إعادة الفتح", 5, reopened.count)
    }

    @Test
    fun resetBringsItBackToZero() {
        val counter = freshCounter()
        rule.setContent { NoorTheme { TasbihCounterCard(counter = counter) } }
        repeat(3) { rule.onNodeWithTag("tasbih-tap").performClick() }
        rule.waitForIdle()
        assertVisibleAndSpokenCount(3)
        rule.onNodeWithTag("tasbih-reset").performClick()
        rule.waitForIdle()
        assertVisibleAndSpokenCount(0)
        assertEquals(0, counter.count)
    }

    @Test
    fun undoRestoresThePersistedCount() {
        val counter = freshCounter()
        counter.count = 12
        rule.setContent { NoorTheme { TasbihCounterCard(counter = counter) } }
        rule.onNodeWithTag("tasbih-reset").performClick()
        rule.onNodeWithTag("tasbih-undo").performClick()
        assertVisibleAndSpokenCount(12)
        assertEquals(12, counter.count)
    }

    private fun assertVisibleAndSpokenCount(expected: Int) {
        // The clickable card merges its descendants for accessibility. The
        // visual counter's tag lives on the underlying Text node.
        // العدّاد بيعرض أرقام عربية-هندية زي باقي التطبيق (المواقيت مثلاً).
        rule.onNodeWithTag("tasbih-count", useUnmergedTree = true)
            .assertIsDisplayed().assertTextEquals(site.nooreleman.app.ui.theme.arabicDigits(expected.toString()))
        rule.onNodeWithTag("tasbih-tap")
            .assertContentDescriptionContains("العدد الحالي $expected", substring = true)
    }

    @Test
    fun hapticsAreOffByDefault() {
        assertEquals("الاهتزاز لازم يبقى مقفول افتراضيًا", false, freshCounter().hapticsEnabled)
    }
}
