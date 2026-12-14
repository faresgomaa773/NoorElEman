package site.nooreleman.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import site.nooreleman.app.audio.RecitationStart

/**
 * الحراسة اللي بتمنع تشغيل آية غلط: رقم الآية العام بيتحمّل بشكل غير
 * متزامن وبيبدأ بصفر، فأي محاولة تشغيل قبل ما يوصل لازم تترفض.
 */
class RecitationStartTest {

    @Test
    fun nothingCanPlayBeforeTheGlobalNumberArrives() {
        assertNull(RecitationStart.queue(surah = 2, startAyah = 1, ayahCount = 286, globalStart = 0, reciterId = "ar.husary"))
    }

    @Test
    fun aNegativeGlobalNumberIsRefusedToo() {
        assertNull(RecitationStart.queue(2, 1, 286, -1, "ar.husary"))
    }

    @Test
    fun aSurahWithNoAyahsGivesNothing() {
        assertNull(RecitationStart.queue(1, 1, 0, 1, "ar.husary"))
    }

    @Test
    fun withTheGlobalNumberLoadedTheQueueStartsOnTheRightAyah() {
        val queue = RecitationStart.queue(surah = 2, startAyah = 1, ayahCount = 286, globalStart = 8, reciterId = "ar.husary")
        assertNotNull(queue)
        assertEquals(8, queue!!.first().globalAyahNumber)
        assertEquals(286, queue.size)
    }

    @Test
    fun theFirstSurahStartsAtOne() {
        val queue = RecitationStart.queue(1, 1, 7, 1, "ar.husary")
        assertEquals(1, queue!!.first().globalAyahNumber)
    }
}
