package site.nooreleman.app

import org.junit.Test
import org.junit.Assert.*
import site.nooreleman.app.audio.SleepTimer
import site.nooreleman.app.data.ReadingJournal

class ConnectedTest {
    @Test fun sleepUsesElapsedTimeAndRoundsUp() {
        assertEquals(60,SleepTimer.remaining(61000,1000))
        assertEquals(1,SleepTimer.remaining(61000,60999))
        assertEquals(0,SleepTimer.remaining(61000,71000))
    }

    @Test fun concurrentSnapshotsConverge() {
        val origin = ReadingJournal().begin(30,21000L)
        val first = origin.mark(1,21000L)
        val second = origin.mark(2,21001L)
        val third = origin.mark(1,21001L).mark(3,21001L)
        assertEquals(first.merge(second).merge(third),third.merge(first).merge(second))
        assertEquals(3,first.merge(second).merge(third).count())
    }
}
