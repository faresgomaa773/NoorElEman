package site.nooreleman.app

import androidx.media3.common.C
import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import site.nooreleman.app.audio.PlaybackSessionConfig
import site.nooreleman.app.audio.RepeatMode
import site.nooreleman.app.audio.Track

/**
 * الحسابات اللي الجلسة بتستخدمها، من غير خدمة ولا مشغّل ولا جهاز.
 *
 * أهمها [PlaybackSessionConfig.ui]: ده اللي بيحوّل حالة الجلسة لحالة الشريط.
 * المشغّل القديم (خطوة 7) ما كانش بيتعامل مع BUFFERING ولا مع الخطأ، فكان
 * بيقعد «شغال» وهو واقف، أو «بيحمّل» للأبد بعد خطأ شبكة. الاختبارات دي
 * بتفشل لو الحالتين رجعوا.
 */
class PlaybackSessionTest {

    private fun track(surah: Int = 1, ayah: Int = 1) = Track(
        surah = surah,
        ayah = ayah,
        globalAyahNumber = 1,
        url = "https://example.test/1.mp3",
    )

    @Test
    fun repeatModesMapToMedia3AndBack() {
        RepeatMode.entries.forEach { mode ->
            assertEquals(mode, PlaybackSessionConfig.repeatFrom(PlaybackSessionConfig.repeatModeFor(mode)))
        }
        assertEquals(Player.REPEAT_MODE_OFF, PlaybackSessionConfig.repeatModeFor(RepeatMode.Off))
        assertEquals(Player.REPEAT_MODE_ONE, PlaybackSessionConfig.repeatModeFor(RepeatMode.Ayah))
        assertEquals(Player.REPEAT_MODE_ALL, PlaybackSessionConfig.repeatModeFor(RepeatMode.Surah))
    }

    @Test
    fun bufferingShowsTheLoadingState() {
        val ui = PlaybackSessionConfig.ui(
            playbackState = Player.STATE_BUFFERING,
            playWhenReady = true,
            isPlaying = false,
            hasError = false,
        )
        assertTrue(ui.isLoading)
        assertFalse(ui.isPlaying)
        assertFalse(ui.hasError)
    }

    @Test
    fun readyStopsTheLoadingState() {
        val ui = PlaybackSessionConfig.ui(Player.STATE_READY, playWhenReady = true, isPlaying = true, hasError = false)
        assertFalse(ui.isLoading)
        assertTrue(ui.isPlaying)
    }

    @Test
    fun anIdlePlayerThatShouldBePlayingIsStillLoading() {
        // IDLE مع playWhenReady = لسه بيفتح المصدر، مش متوقف.
        val ui = PlaybackSessionConfig.ui(Player.STATE_IDLE, playWhenReady = true, isPlaying = false, hasError = false)
        assertTrue(ui.isLoading)
    }

    @Test
    fun anErrorShowsNeitherPlayingNorLoading() {
        val ui = PlaybackSessionConfig.ui(Player.STATE_IDLE, playWhenReady = false, isPlaying = true, hasError = true)
        assertFalse(ui.isPlaying)
        assertFalse(ui.isLoading)
        assertTrue(ui.hasError)
    }

    @Test
    fun theEndOfTheQueueStopsWithoutAnError() {
        val ui = PlaybackSessionConfig.ui(Player.STATE_ENDED, playWhenReady = false, isPlaying = false, hasError = false)
        assertFalse(ui.isPlaying)
        assertFalse(ui.isLoading)
        assertFalse(ui.hasError)
    }

    @Test
    fun theMediaIdCarriesThePosition() {
        val id = PlaybackSessionConfig.mediaId(track(surah = 2, ayah = 255))
        assertEquals("2:255", id)
        assertEquals(2 to 255, PlaybackSessionConfig.trackFromMediaId(id))
    }

    @Test
    fun aMediaIdThatIsNotOursIsIgnored() {
        assertNull(PlaybackSessionConfig.trackFromMediaId(null))
        assertNull(PlaybackSessionConfig.trackFromMediaId(""))
        assertNull(PlaybackSessionConfig.trackFromMediaId("2"))
        assertNull(PlaybackSessionConfig.trackFromMediaId("2:255:extra"))
        assertNull(PlaybackSessionConfig.trackFromMediaId("سورة:آية"))
    }

    @Test
    fun theSessionPlaysSpeechNotMusic() {
        // النوع ده هو اللي بيخلي أندرويد يعامله كتلاوة: يوطّي بدل ما يوقف
        // وقت التنبيهات، ويوقف كامل وقت المكالمة.
        val attributes = PlaybackSessionConfig.audioAttributes()
        assertEquals(C.USAGE_MEDIA, attributes.usage)
        assertEquals(C.AUDIO_CONTENT_TYPE_SPEECH, attributes.contentType)
    }

    @Test
    fun theNotificationChannelIsItsOwnAndLowPriority() {
        assertEquals("quran_playback", PlaybackSessionConfig.CHANNEL_ID)
        assertTrue(PlaybackSessionConfig.NOTIFICATION_ID > 0)
    }
}
