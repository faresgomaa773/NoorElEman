package site.nooreleman.app

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
 * شريط المشغّل من غير ExoPlayer: بنمرّر بديل مزيف بيسجّل اللي بيوصله،
 * فالاختبار بيتأكد من الحالة ومن إن الآية الغلط مستحيل تتشغّل.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-xxhdpi")
class PlayerBarTest {

    // v2 queues coroutine continuations on the test scheduler instead of
    // resuming composition inline on the database I/O worker during layout.
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private class FakeController : RecitationController {
        override var state by mutableStateOf(PlayerState())
        var lastQueue: List<Track> = emptyList()
        var playCalls = 0
        var retryCalls = 0

        override fun play(queue: List<Track>, startIndex: Int) {
            playCalls += 1
            lastQueue = queue
            val track = queue.getOrNull(startIndex) ?: return
            state = state.copy(surah = track.surah, ayah = track.ayah, isPlaying = true, isLoading = true)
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

        override fun retry() {
            retryCalls += 1
            state = state.copy(hasError = false, isLoading = true)
        }

        override fun release() = Unit
    }

    // Semantics queries synchronize with Compose. Keep them outside waitUntil's
    // condition, which may run as Robolectric is processing a layout pass.
    private fun awaitNode(description: String, exists: () -> Boolean) {
        val deadline = System.nanoTime() + 10_000_000_000L
        do {
            rule.waitForIdle()
            if (exists()) return
        } while (System.nanoTime() < deadline)
        error("Compose node did not appear: $description")
    }

    private fun awaitTag(tag: String) = awaitNode(tag) {
        rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    }

    private fun openReading(
        controller: RecitationController,
        globalStart: Int = 1,
        ayahCount: Int? = null,
    ) {
        rule.setContent {
            NoorTheme {
                ReadingScreen(
                    surahNumber = 1,
                    onBack = {},
                    controller = controller,
                    globalStartOverride = globalStart,
                    ayahCountOverride = ayahCount,
                )
            }
        }
        rule.waitForIdle()
        awaitTag("ayah-list")
        // اسم السورة بيتحمّل من القاعدة بعد الآيات، وبنستناه عشان الاختبار ما يبقاش متذبذب.
        awaitNode("سورة الفاتحة") {
            rule.onAllNodesWithText("سورة الفاتحة").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun theBarIsHiddenUntilSomethingPlays() {
        openReading(FakeController())
        rule.onAllNodesWithTag("player-bar").assertCountEquals(0)
    }

    @Test
    fun thePlayButtonCannotStartAnythingBeforeTheGlobalNumberLoads() {
        val controller = FakeController()
        openReading(controller, globalStart = 0)
        rule.onNodeWithTag("play-1").performClick()
        rule.waitForIdle()
        assertEquals(0, controller.playCalls)
        assertEquals(false, controller.state.hasTrack)
        rule.onAllNodesWithTag("player-bar").assertCountEquals(0)
    }

    @Test
    fun thePlayButtonIsDisabledWhileTheSurahMetadataIsStillLoading() {
        // رقم الآية العام وصل، لكن عدد الآيات لسه بيتحمّل: الزر لازم يبقى معطّل
        // والضغط ما يعملش حاجة، مش ضغطة صامتة على الفاضي.
        val controller = FakeController()
        openReading(controller, globalStart = 8, ayahCount = 0)
        rule.onNodeWithTag("play-1").performClick()
        rule.waitForIdle()
        assertEquals(0, controller.playCalls)
        assertEquals(false, controller.state.hasTrack)
        rule.onAllNodesWithTag("player-bar").assertCountEquals(0)
    }

    @Test
    fun withTheGlobalNumberLoadedTheRightAyahPlays() {
        val controller = FakeController()
        openReading(controller, globalStart = 1)
        rule.onNodeWithTag("play-1").performClick()
        rule.waitForIdle()
        awaitTag("player-bar")
        assertEquals(1, controller.playCalls)
        assertEquals(1, controller.lastQueue.first().globalAyahNumber)
        assertEquals(1, controller.state.ayah)
    }

    @Test
    fun theBarShowsTheSurahNameAndTheAyah() {
        val controller = FakeController()
        openReading(controller, globalStart = 1)
        rule.onNodeWithTag("play-1").performClick()
        rule.waitForIdle()
        awaitTag("player-status")
        rule.onNodeWithTag("player-status").assertTextContains("سورة الفاتحة", substring = true)
        rule.onNodeWithTag("player-status").assertTextContains("آية ١", substring = true)
    }

    @Test
    fun theBarShowsALoadingStateWhileTheAyahPrepares() {
        val controller = FakeController()
        openReading(controller, globalStart = 1)
        rule.onNodeWithTag("play-1").performClick()
        rule.waitForIdle()
        awaitTag("player-status")
        rule.onNodeWithTag("player-status").assertTextContains("بيحمّل", substring = true)
    }

    @Test
    fun thePauseButtonSwitchesToPlay() {
        val controller = FakeController()
        openReading(controller, globalStart = 1)
        rule.onNodeWithTag("play-1").performClick()
        rule.waitForIdle()
        awaitTag("player-toggle")
        assertEquals(true, controller.state.isPlaying)
        rule.onNodeWithTag("player-toggle").performClick()
        rule.waitForIdle()
        assertEquals(false, controller.state.isPlaying)
        rule.onNodeWithTag("player-bar").assertIsDisplayed()
        assertEquals(1, controller.state.ayah)
        rule.onNodeWithTag("player-toggle").performClick()
        rule.waitForIdle()
        assertEquals(true, controller.state.isPlaying)
    }

    @Test
    fun theRepeatButtonCyclesThroughTheModes() {
        val controller = FakeController()
        openReading(controller, globalStart = 1)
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
        openReading(controller, globalStart = 1)
        rule.onNodeWithTag("play-1").performClick()
        awaitTag("player-speed")
        rule.onNodeWithTag("player-speed").performClick()
        rule.runOnIdle { assertEquals(1.25f, controller.state.options.speed, 0.001f) }
        rule.onNodeWithTag("player-speed").assertTextContains("١٫٢٥×", substring = true)
    }

    @Test
    fun anErrorIsSaidOutLoudAndCanBeRetried() {
        // خطأ شبكة: الشريط ما يفضلش «بيحمّل» للأبد ولا يدّعي إنه شغال.
        val controller = FakeController()
        openReading(controller, globalStart = 1)
        rule.onNodeWithTag("play-1").performClick()
        rule.waitForIdle()
        awaitTag("player-status")
        controller.state = controller.state.copy(hasError = true, isLoading = false, isPlaying = false)
        rule.waitForIdle()
        rule.onNodeWithTag("player-status").assertTextContains("تعذّر التشغيل", substring = true)
        rule.onNodeWithTag("player-retry").performClick()
        rule.waitForIdle()
        assertEquals(1, controller.retryCalls)
    }
}
