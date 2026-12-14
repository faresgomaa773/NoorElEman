package site.nooreleman.app

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.audio.PlaybackOptions
import site.nooreleman.app.audio.PlayerState
import site.nooreleman.app.audio.RecitationController
import site.nooreleman.app.audio.RepeatMode
import site.nooreleman.app.audio.Track
import site.nooreleman.app.ui.quran.ReadingScreen
import site.nooreleman.app.ui.theme.NoorTheme

/**
 * شريط المشغّل من غير ExoPlayer: بنمرّر بديل مزيف بيعرض نفس الحالة،
 * فالاختبار بيتأكد إن الواجهة بتظهر وتتفاعل صح.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-xxhdpi")
class PlayerBarTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private class FakeController : RecitationController {
        override var state by mutableStateOf(PlayerState())
        override fun play(queue: List<Track>, startIndex: Int) {
            val track = queue.getOrNull(startIndex) ?: return
            state = state.copy(surah = track.surah, ayah = track.ayah, isPlaying = true)
        }

        override fun toggle() {
            state = state.copy(isPlaying = !state.isPlaying)
        }

        override fun next() {
            state = state.copy(ayah = (state.ayah ?: 1) + 1)
        }

        override fun cycleRepeat() {
            state = state.copy(options = state.options.copy(repeat = PlaybackOptions.nextRepeat(state.options.repeat)))
        }

        override fun cycleSpeed() {
            state = state.copy(options = state.options.copy(speed = PlaybackOptions.nextSpeed(state.options.speed)))
        }

        override fun release() = Unit
    }

    private fun awaitTag(tag: String) {
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun openReading(controller: RecitationController) {
        rule.setContent {
            NoorTheme {
                ReadingScreen(surahNumber = 1, onBack = {}, controller = controller)
            }
        }
        rule.waitForIdle()
        awaitTag("ayah-list")
    }

    @Test
    fun theBarIsHiddenUntilSomethingPlays() {
        openReading(FakeController())
        rule.onAllNodesWithTag("player-bar").assertCountEquals(0)
    }

    @Test
    fun playingAnAyahShowsTheBarWithWhatIsPlaying() {
        val controller = FakeController()
        openReading(controller)
        rule.onNodeWithTag("play-1").performClick()
        rule.waitForIdle()
        awaitTag("player-bar")
        rule.onNodeWithTag("player-bar").assertIsDisplayed()
        assertEquals(1, controller.state.ayah)
        assertEquals(true, controller.state.isPlaying)
    }

    @Test
    fun thePauseButtonSwitchesToPlay() {
        val controller = FakeController()
        openReading(controller)
        rule.onNodeWithTag("play-1").performClick()
        rule.waitForIdle()
        awaitTag("player-toggle")
        assertEquals(true, controller.state.isPlaying)
        rule.onNodeWithTag("player-toggle").performClick()
        rule.waitForIdle()
        assertEquals(false, controller.state.isPlaying)
        // الشريط لسه مكانه، والآية لسه مختارة
        rule.onNodeWithTag("player-bar").assertIsDisplayed()
        assertEquals(1, controller.state.ayah)
        rule.onNodeWithTag("player-toggle").performClick()
        rule.waitForIdle()
        assertEquals(true, controller.state.isPlaying)
    }

    @Test
    fun theRepeatButtonCyclesThroughTheModes() {
        val controller = FakeController()
        openReading(controller)
        rule.onNodeWithTag("play-1").performClick()
        rule.waitForIdle()
        awaitTag("player-repeat")
        rule.onNodeWithTag("player-repeat").performClick()
        assertEquals(RepeatMode.Ayah, controller.state.options.repeat)
        rule.onNodeWithTag("player-repeat").performClick()
        assertEquals(RepeatMode.Surah, controller.state.options.repeat)
    }

    @Test
    fun theSpeedButtonCyclesThroughTheSpeeds() {
        val controller = FakeController()
        openReading(controller)
        rule.onNodeWithTag("play-1").performClick()
        rule.waitForIdle()
        awaitTag("player-speed")
        rule.onNodeWithTag("player-speed").performClick()
        assertEquals(1.25f, controller.state.options.speed, 0.001f)
    }
}
