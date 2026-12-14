package site.nooreleman.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import site.nooreleman.app.audio.PlaybackOptions
import site.nooreleman.app.audio.PlaybackQueue
import site.nooreleman.app.audio.RepeatMode

/** قائمة التشغيل: من الآية لآخر السورة، والتكرار، والسرعة. */
class PlaybackQueueTest {

    @Test
    fun theQueueRunsFromTheChosenAyahToTheEndOfTheSurah() {
        // الفاتحة: ٧ آيات، وأول آية فيها رقمها ١ في المصحف كله.
        val queue = PlaybackQueue.from(surah = 1, startAyah = 1, ayahCount = 7, globalStart = 1, reciterId = "ar.husary")
        assertEquals(7, queue.size)
        assertEquals(1, queue.first().ayah)
        assertEquals(7, queue.last().ayah)
        assertEquals(1, queue.first().globalAyahNumber)
        assertEquals(7, queue.last().globalAyahNumber)
        assertTrue(queue.first().url.endsWith("/1.mp3"))
    }

    @Test
    fun startingFromTheMiddleSkipsWhatCameBefore() {
        // البقرة: أول آية فيها رقمها ٨ في المصحف كله.
        val queue = PlaybackQueue.from(surah = 2, startAyah = 142, ayahCount = 286, globalStart = 8, reciterId = "ar.husary")
        assertEquals(286 - 142 + 1, queue.size)
        assertEquals(142, queue.first().ayah)
        assertEquals(149, queue.first().globalAyahNumber)
    }

    @Test
    fun anImpossibleStartIsClamped() {
        val queue = PlaybackQueue.from(surah = 1, startAyah = 99, ayahCount = 7, globalStart = 1, reciterId = "ar.husary")
        assertEquals(1, queue.size)
        assertEquals(7, queue.last().ayah)
    }

    @Test
    fun anEmptySurahGivesAnEmptyQueue() {
        assertTrue(PlaybackQueue.from(1, 1, 0, 1, "ar.husary").isEmpty())
    }

    @Test
    fun theNextTrackDependsOnTheRepeatMode() {
        // بدون تكرار: لآخر السورة بيقف
        assertEquals(1, PlaybackQueue.nextIndex(0, 3, RepeatMode.Off))
        assertNull(PlaybackQueue.nextIndex(2, 3, RepeatMode.Off))
        // تكرار آية: نفس المكان
        assertEquals(1, PlaybackQueue.nextIndex(1, 3, RepeatMode.Ayah))
        // تكرار سورة: بيرجع للأول
        assertEquals(0, PlaybackQueue.nextIndex(2, 3, RepeatMode.Surah))
        assertNull(PlaybackQueue.nextIndex(0, 0, RepeatMode.Surah))
    }

    @Test
    fun theRepeatModesCycle() {
        assertEquals(RepeatMode.Ayah, PlaybackOptions.nextRepeat(RepeatMode.Off))
        assertEquals(RepeatMode.Surah, PlaybackOptions.nextRepeat(RepeatMode.Ayah))
        assertEquals(RepeatMode.Off, PlaybackOptions.nextRepeat(RepeatMode.Surah))
    }

    @Test
    fun theSpeedsCycleAndComeBack() {
        assertEquals(1.25f, PlaybackOptions.nextSpeed(1.0f), 0.001f)
        assertEquals(0.75f, PlaybackOptions.nextSpeed(1.5f), 0.001f)
        assertEquals(1.0f, PlaybackOptions.nextSpeed(0.75f), 0.001f)
    }
}
