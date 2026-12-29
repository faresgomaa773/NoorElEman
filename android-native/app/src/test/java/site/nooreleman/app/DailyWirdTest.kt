package site.nooreleman.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import site.nooreleman.app.data.*
import site.nooreleman.app.notifications.WirdReminders
import java.time.LocalDate
import java.time.ZonedDateTime

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class DailyWirdTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val prefs = context.getSharedPreferences("test-wird", Context.MODE_PRIVATE).also { it.edit().clear().commit() }
    private val store = DailyWird(prefs)
    private val day = LocalDate.of(2026, 12, 29)
    private val morning = ZonedDateTime.parse("2026-12-29T08:00:00+03:00[Asia/Riyadh]")

    @Test fun allFourTasksAndMidnight() {
        var date = day
        val tracker = AdhkarProgress(prefs) { date }
        for (item in AdhkarData.all) repeat(item.repeatCount) { tracker.increment(item.id, item.repeatCount) }
        assertEquals(2, store.summary(day).completed.size)
        store.toggle(DailyGoal.Dua, "a", day)
        store.toggle(DailyGoal.Hadith, "b", day)
        assertTrue(DailyWird(prefs).summary(day).complete)
        date = day.plusDays(1)
        assertEquals(0, tracker.countOf(AdhkarData.all.first().id))
        assertTrue(store.readings(DailyGoal.Dua, date).isEmpty())
        assertTrue(store.summary(date).completed.isEmpty())
        assertEquals(1, store.summary(date).streak)
        assertEquals(0, store.summary(date.plusDays(1)).streak)
    }

    @Test fun resettingOneDhikrReopensOnlyThatGoal() {
        val tracker = AdhkarProgress(prefs) { day }
        val items = AdhkarData.forCategory(AdhkarCategory.Evening)
        items.forEach { item -> repeat(item.repeatCount) { tracker.increment(item.id, item.repeatCount) } }
        assertTrue(store.isDone(DailyGoal.Evening, day))
        tracker.reset(items.first().id)
        assertFalse(store.isDone(DailyGoal.Evening, day))
        assertTrue(tracker.isComplete(items.last()))
    }

    @Test fun undoAndRepeatedReadingsDoNotInflateStreaks() {
        for (offset in 0L..6L) DailyGoal.entries.forEach { store.mark(it, true, day.minusDays(6L-offset)) }
        store.toggle(DailyGoal.Dua, "a", day)
        store.toggle(DailyGoal.Dua, "b", day)
        store.toggle(DailyGoal.Dua, "a", day)
        assertEquals(7, store.summary(day).best)
        assertEquals(7, store.summary(day).streak)
        store.toggle(DailyGoal.Dua, "b", day)
        assertFalse(store.summary(day).complete)
        assertEquals(6, store.summary(day).best)
    }

    @Test fun remindersAreOptionalAndSkipCompletedOrStaleTasks() {
        assertFalse(prefs.getBoolean(WirdReminders.ENABLED, false))
        assertEquals(listOf(DailyGoal.Morning), WirdReminders.pending(store, morning, 8))
        store.mark(DailyGoal.Morning, true, day)
        assertTrue(WirdReminders.pending(store, morning, 8).isEmpty())
        assertTrue(WirdReminders.pending(store, morning.plusHours(3), 8).isEmpty())
        store.mark(DailyGoal.Evening, true, day)
        store.toggle(DailyGoal.Dua, "a", day)
        assertEquals(listOf(DailyGoal.Hadith), WirdReminders.pending(store, morning.plusHours(11), 19))
        store.toggle(DailyGoal.Hadith, "h", day)
        assertTrue(WirdReminders.pending(store, morning.plusHours(11), 19).isEmpty())
    }

    @Test fun nextReminderUsesLocalClockAndRollsIntoTomorrow() {
        assertEquals(morning.plusHours(11), WirdReminders.next(morning, 8 to 19))
        assertEquals(morning.plusDays(1), WirdReminders.next(morning.plusHours(11), 8 to 19))
        val spring = ZonedDateTime.parse("2026-03-07T21:00:00-05:00[America/New_York]")
        assertEquals(8, WirdReminders.next(spring, 8 to 19).hour)
        assertEquals(-14400, WirdReminders.next(spring, 8 to 19).offset.totalSeconds)
    }
}
