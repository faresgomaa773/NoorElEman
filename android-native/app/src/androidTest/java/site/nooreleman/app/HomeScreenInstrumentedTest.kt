package site.nooreleman.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import site.nooreleman.app.ui.home.HomeScreen
import site.nooreleman.app.ui.theme.NoorTheme

/** Regression coverage for the home layout at the required compact and wide widths. */
@RunWith(AndroidJUnit4::class)
class HomeScreenInstrumentedTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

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

        rule.onNodeWithTag("screen-home").assertIsDisplayed()
        rule.onNodeWithTag("home-title").assertIsDisplayed()
        rule.onNodeWithTag("home-verse").assertIsDisplayed()
        rule.onNodeWithTag("home-prayer-card").assertIsDisplayed()
        rule.onNodeWithTag("home-times").assertIsDisplayed()
        rule.onNodeWithTag("home-pill-quran").assertIsDisplayed()
        rule.onNodeWithTag("home-pill-adhkar/morning").assertIsDisplayed()
    }
}
