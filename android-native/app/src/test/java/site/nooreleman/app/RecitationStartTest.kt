package site.nooreleman.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import site.nooreleman.app.audio.PlaybackReadiness
import site.nooreleman.app.audio.RecitationStart

/**
 * شرط الجاهزية الواحد: لازم رقم الآية العام **و** بيانات السورة يكونوا
 * وصلوا، وأي واحد ناقص معناها مفيش تشغيل — مش ضغطة على الفاضي.
 */
class RecitationStartTest {

    @Test
    fun theOffsetAloneIsNotEnough() {
        // رقم الآية العام وصل، وعدد الآيات لسه بيتحمّل.
        assertEquals(PlaybackReadiness.NotReady, RecitationStart.readiness(globalStart = 8, ayahCount = 0))
    }

    @Test
    fun theMetadataAloneIsNotEnough() {
        assertEquals(PlaybackReadiness.NotReady, RecitationStart.readiness(globalStart = 0, ayahCount = 286))
    }

    @Test
    fun aNegativeOffsetIsNotReadyEither() {
        assertEquals(PlaybackReadiness.NotReady, RecitationStart.readiness(globalStart = -1, ayahCount = 286))
    }

    @Test
    fun bothPresentMeansReady() {
        assertEquals(PlaybackReadiness.Ready(globalStart = 8, ayahCount = 286), RecitationStart.readiness(8, 286))
    }

    @Test
    fun nothingCanBeQueuedWhileNotReady() {
        assertNull(RecitationStart.queue(PlaybackReadiness.NotReady, surah = 2, startAyah = 1, reciterId = "ar.husary"))
    }

    @Test
    fun aReadyStateQueuesTheRightAyahs() {
        val readiness = RecitationStart.readiness(globalStart = 8, ayahCount = 286)
        val queue = RecitationStart.queue(readiness, surah = 2, startAyah = 1, reciterId = "ar.husary")
        assertNotNull(queue)
        assertEquals(8, queue!!.first().globalAyahNumber)
        assertEquals(286, queue.size)
        assertTrue(queue.first().url.endsWith("/8.mp3"))
    }

    @Test
    fun theFirstSurahStartsAtOne() {
        val readiness = RecitationStart.readiness(globalStart = 1, ayahCount = 7)
        val queue = RecitationStart.queue(readiness, surah = 1, startAyah = 1, reciterId = "ar.husary")
        assertEquals(1, queue!!.first().globalAyahNumber)
    }
}
