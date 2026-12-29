package site.nooreleman.app

import android.content.Context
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
import site.nooreleman.app.ui.daily.DailyScreen
import site.nooreleman.app.ui.duas.DuasScreen
import site.nooreleman.app.ui.theme.NoorTheme
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w390dp-h844dp-xxhdpi")
class DailyScreenTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun dailyTasksOpenTheirDestinations() {
        val visits = mutableListOf<String>()
        rule.setContent { NoorTheme { DailyScreen({}, { visits.add(it) }) } }
        DailyGoal.entries.forEach { rule.onNodeWithTag("goal-${it.name}").performScrollTo().performClick() }
        assertEquals(DailyGoal.entries.map { it.route }, visits)
        rule.onNodeWithTag("wird-reminders").performScrollTo().assertIsOff()
    }

    @Test fun readButtonUpdatesDailyTaskAndUnreadFilter() {
        val first = DuasHadithData.duas.first()
        val store = DailyWird.open(rule.activity)
        store.prefs.edit().clear().commit()
        rule.setContent { NoorTheme { DuasScreen() } }
        rule.onNodeWithTag("read-${first.id}").performScrollTo().performClick()
        rule.waitForIdle()
        assertTrue(store.isDone(DailyGoal.Dua, LocalDate.now()))
        rule.onNodeWithTag("show-unread").performClick()
        rule.onNodeWithTag("read-${first.id}").assertDoesNotExist()
    }
}
