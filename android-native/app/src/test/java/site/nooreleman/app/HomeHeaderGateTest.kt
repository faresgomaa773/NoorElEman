package site.nooreleman.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.ui.home.HomeHeader
import site.nooreleman.app.ui.theme.NoorTheme
import java.time.LocalDate

/**
 * سطر التاريخ في الرئيسية كان بيتقص عند ٣٦٠dp: الشريحة كانت في Row واحد مع
 * عنوان «نور الإيمان» بـSpaceBetween، فالعنوان كان بياكل العرض والنص بيتقص
 * (كانت «هـ» بتختفي). البوابة دي بتفشل لو نص التاريخ اتحسب أكبر من المساحة
 * المتاحة له، على أضيق شاشة في السوق.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HomeHeaderGateTest {

    @get:Rule
    val rule = createComposeRule()

    private fun layoutsFor(tag: String): List<TextLayoutResult> {
        val results = mutableListOf<TextLayoutResult>()
        val node = rule.onNodeWithTag(tag).fetchSemanticsNode()
        val action = node.config[SemanticsActions.GetTextLayoutResult]
        action.action?.invoke(results)
        return results
    }

    private fun assertDateFits(widthDp: Int) {
        rule.setContent {
            NoorTheme {
                Box(modifier = Modifier.width(widthDp.dp).fillMaxWidth()) {
                    HomeHeader(today = LocalDate.of(2026, 12, 21))
                }
            }
        }
        rule.waitForIdle()

        val layouts = layoutsFor("home-hijri-text")
        assertTrue("نص التاريخ لازم يكون موجود في الشجرة", layouts.isNotEmpty())
        val layout = layouts.first()
        assertFalse(
            "سطر التاريخ اتقص عند ${widthDp}dp: النص محتاج ${layout.size.width}px " +
                "والمتاح أقل من كده (didOverflowWidth=${layout.didOverflowWidth})",
            layout.didOverflowWidth,
        )
        assertTrue("سطر التاريخ طلع صفر عرض", layout.size.width > 0)
    }

    @Test
    fun dateLineFitsAt360() = assertDateFits(360)

    @Test
    fun dateLineFitsAt390() = assertDateFits(390)

    @Test
    fun dateLineFitsAt320() = assertDateFits(320)
}
