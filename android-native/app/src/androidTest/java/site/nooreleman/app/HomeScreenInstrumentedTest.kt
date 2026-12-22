package site.nooreleman.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import site.nooreleman.app.ui.home.HomeScreen
import site.nooreleman.app.ui.theme.NoorTheme

/**
 * Regression coverage for the home layout at the required compact and wide widths.
 *
 * الـrule `createComposeRule()` مش `createAndroidComposeRule<MainActivity>()`:
 * MainActivity بتنادي setContent في onCreate، فالـrule التاني بيعمل setContent
 * تاني ويرمي قبل ما يقيس أي حاجة.
 *
 * والتحقق مقسوم نصين، لأن الرئيسية أطول من الشاشة وبتتسكرول:
 *  - اللي فوق الطية لازم يكون ظاهر، وكله لازم يبقى جوه عرض الشاشة (تجاوز أفقي = فشل).
 *  - اللي تحت الطية (المواقيت + أزرار الأقسام) لازم يوصل له السكرول ويبقى جوه العرض.
 * قبل كده كان `assertIsDisplayed()` على أزرار تحت الطية، فكان بيفشل دايمًا
 * (run 50877859283 و50880116366: ٣ اختبارات، ٣ فشل) وده عيب في الاختبار مش في الشاشة.
 */
@RunWith(AndroidJUnit4::class)
class HomeScreenInstrumentedTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun homeScreenFits360DpWidth() = assertHomeFits(360)

    @Test
    fun homeScreenFits390DpWidth() = assertHomeFits(390)

    @Test
    fun homeScreenFits428DpWidth() = assertHomeFits(428)

    private fun assertHomeFits(widthDp: Int) {
        rule.setContent {
            NoorTheme {
                Box(modifier = Modifier.width(widthDp.dp).height(844.dp)) {
                    HomeScreen()
                }
            }
        }
        val widthPx = with(rule.density) { widthDp.dp.toPx() }
        for (tag in listOf("screen-home", "home-title", "home-verse", "home-prayer-card")) {
            rule.onNodeWithTag(tag).assertIsDisplayed()
            assertInsideWidth(tag, widthDp, widthPx)
        }
        for (tag in listOf("home-times", "home-pill-quran", "home-pill-adhkar/morning")) {
            rule.onNodeWithTag("screen-home").performScrollToNode(hasTestTag(tag))
            rule.waitForIdle()
            rule.onNodeWithTag(tag).assertIsDisplayed()
            assertInsideWidth(tag, widthDp, widthPx)
        }
    }

    private fun assertInsideWidth(tag: String, widthDp: Int, widthPx: Float) {
        val bounds = rule.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
        assertTrue(
            "$tag بيتعدى عرض الشاشة عند ${widthDp}dp: left=${bounds.left} right=${bounds.right} عرض الشاشة=$widthPx",
            bounds.left >= -0.5f && bounds.right <= widthPx + 0.5f
        )
    }
}
