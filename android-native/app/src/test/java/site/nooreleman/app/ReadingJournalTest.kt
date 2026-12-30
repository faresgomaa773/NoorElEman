package site.nooreleman.app

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.data.*
import site.nooreleman.app.ui.profile.ProfileScreen
import site.nooreleman.app.ui.theme.NoorTheme

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReadingJournalTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val day = 21000L

    @Test fun oldDriveWorkCannotRebindAChangedAccount() {
        val drive = DriveSync(rule.activity)
        drive.prefs.edit().clear().putString("email","reader@example.invalid")
            .putString("device","current").putString("id","original").apply()
        drive.updateLink("reader@example.invalid","old","outdated","different")
        drive.updateLink("other@example.invalid","current","outdated","different")
        assertEquals("original", drive.prefs.getString("id",null))
        assertFalse(drive.prefs.contains("status"))
        drive.updateLink("reader@example.invalid","current","ready")
        assertEquals("ready",drive.prefs.getString("status",null))
        drive.prefs.edit().clear().apply()
        drive.updateLink("reader@example.invalid","current","late","different")
        assertTrue(drive.prefs.all.isEmpty())
    }

    @Test fun staleScreenDoesNotEraseBackgroundMarks() {
        val store = JournalStore(rule.activity)
        val j = store.current()
        store.checkpoint(j.mark(12,day))
        store.save(j.mark(13,day))
        assertTrue(store.current().done(12))
        assertTrue(store.current().done(13))
    }

    @Test fun targetsAndRestart() {
        val plan = ReadingJournal().begin(30,day)
        assertEquals(21,plan.remainingToday(day))
        val first = plan.mark(1,day)
        assertEquals(20,first.remainingToday(day))
        assertEquals(first,first.mark(1,day+1))
        assertEquals(603,first.remainingToday(day+30))
        val full = (2..604).fold(first) { j,n -> j.mark(n,day) }
        assertNull(full.next())
        assertEquals(0,full.remainingToday(day))
        val fresh = full.begin(60,day+1)
        assertEquals(604,fresh.marks.size)
        assertEquals(0,fresh.count())
    }

    @Test fun mergeAndValidation() {
        val j = ReadingJournal()
        val a = j.mark(2,day).copy(name="نور", named=55)
        val b = j.mark(2,day+1).mark(3,day).copy(page=5,visited=44)
        val result = a.merge(b)
        assertEquals(result,b.merge(a))
        assertEquals(result,result.merge(a))
        assertEquals(2,result.count())
        assertEquals(5,result.page)
        assertEquals("نور",result.name)
        assertEquals(result,ReadingJournal.parse(result.json()))
        assertTrue(runCatching { a.merge(ReadingJournal()) }.isFailure)
        assertTrue(runCatching { ReadingJournal.parse(j.json().replace("noor.reading.1","unknown")) }.isFailure)
        assertTrue(runCatching { j.mark(605,day) }.isFailure)
    }

    @Test fun planSavedAndOpensFirstUnread() {
        var route = ""
        rule.setContent { NoorTheme { ProfileScreen { route = it } } }
        rule.onNodeWithTag("plan-30").performScrollTo().performClick()
        rule.onNodeWithTag("confirm-plan").performClick()
        rule.onNodeWithTag("plan-next").performScrollTo().performClick()
        rule.runOnIdle {
            assertEquals(30,JournalStore(rule.activity).current().duration)
            assertEquals("mushaf/1",route)
        }
    }
}
