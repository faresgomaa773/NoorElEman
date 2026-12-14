package site.nooreleman.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.data.Bookmarks

/** المحفوظات: التعلم والفك، الترتيب، والبقاء بعد إغلاق التطبيق. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BookmarksTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val bookmarks = Bookmarks.open(context)

    @Test
    fun nothingIsSavedAtFirst() {
        assertTrue(bookmarks.keys().isEmpty())
        assertTrue(bookmarks.ordered().isEmpty())
        assertFalse(bookmarks.isBookmarked(1, 1))
    }

    @Test
    fun togglingSavesAndUnsaves() {
        assertTrue(bookmarks.toggle(1, 1))
        assertTrue(bookmarks.isBookmarked(1, 1))
        assertFalse(bookmarks.toggle(1, 1))
        assertFalse(bookmarks.isBookmarked(1, 1))
    }

    @Test
    fun everyAyahIsSeparate() {
        bookmarks.toggle(1, 1)
        bookmarks.toggle(2, 255)
        assertTrue(bookmarks.isBookmarked(1, 1))
        assertTrue(bookmarks.isBookmarked(2, 255))
        assertFalse(bookmarks.isBookmarked(1, 2))
        assertEquals(2, bookmarks.keys().size)
    }

    @Test
    fun theListIsOrderedBySurahThenAyah() {
        bookmarks.toggle(2, 255)
        bookmarks.toggle(1, 7)
        bookmarks.toggle(1, 1)
        assertEquals(listOf(1 to 1, 1 to 7, 2 to 255), bookmarks.ordered())
    }

    @Test
    fun removingAnAyahWorks() {
        bookmarks.toggle(3, 5)
        bookmarks.remove(3, 5)
        assertFalse(bookmarks.isBookmarked(3, 5))
        bookmarks.remove(3, 5)
        assertTrue(bookmarks.keys().isEmpty())
    }

    @Test
    fun theBookmarksSurviveANewInstance() {
        bookmarks.toggle(18, 10)
        val reopened = Bookmarks.open(context)
        assertTrue(reopened.isBookmarked(18, 10))
        assertEquals(listOf(18 to 10), reopened.ordered())
    }

    @Test
    fun clearingRemovesEverything() {
        bookmarks.toggle(1, 1)
        bookmarks.toggle(2, 2)
        bookmarks.clear()
        assertTrue(bookmarks.keys().isEmpty())
    }
}
