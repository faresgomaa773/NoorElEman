package site.nooreleman.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.data.BookmarkType
import site.nooreleman.app.data.Bookmarks

/** المحفوظات: التعلم والفك، الترتيب، الوقت، آثار الحذف، والبقاء بعد إغلاق التطبيق. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BookmarksTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    /** ساعة ثابتة عشان الوقت المحفوظ يبقى رقم نقدر نتأكد منه. */
    private var clock = 1_000L
    private val bookmarks = Bookmarks.open(context) { clock }

    @Test
    fun nothingIsSavedAtFirst() {
        assertTrue(bookmarks.keys().isEmpty())
        assertTrue(bookmarks.ordered().isEmpty())
        assertTrue(bookmarks.entries().isEmpty())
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
        val reopened = Bookmarks.open(context) { clock }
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

    @Test
    fun theEntryRemembersWhenItWasSaved() {
        clock = 1_700_000_000_000L
        bookmarks.toggle(2, 255)

        val entry = bookmarks.entries().single()
        assertEquals(BookmarkType.AYAH, entry.type)
        assertEquals("2:255", entry.refId)
        assertEquals("ayah:2:255", entry.id)
        assertEquals(1_700_000_000_000L, entry.savedAt)
        assertNull(entry.deletedAt)
    }

    @Test
    fun removingKeepsATombstoneForSync() {
        clock = 2_000L
        bookmarks.toggle(2, 255)
        clock = 3_000L
        bookmarks.remove(2, 255)

        // السجل بيفضل موجود كأثر حذف، عشان المزامنة تعرف تنقل الحذف بعدين.
        val entry = bookmarks.entries().single()
        assertEquals(3_000L, entry.deletedAt)
        assertFalse(entry.active)
        assertTrue(bookmarks.active().isEmpty())
        assertTrue(bookmarks.keys().isEmpty())
    }

    @Test
    fun savingAgainClearsTheTombstone() {
        clock = 2_000L
        bookmarks.toggle(2, 255)
        bookmarks.remove(2, 255)
        clock = 5_000L
        assertTrue(bookmarks.toggle(2, 255))

        val entry = bookmarks.entries().single()
        assertNull(entry.deletedAt)
        assertEquals(5_000L, entry.savedAt)
        assertTrue(bookmarks.isBookmarked(2, 255))
    }

    @Test
    fun theFourTypesAreSeparate() {
        bookmarks.toggle(BookmarkType.AYAH, "1:1")
        bookmarks.toggle(BookmarkType.HADITH, "1:1")
        bookmarks.toggle(BookmarkType.AZKAR, "azkar-m-1")
        bookmarks.toggle(BookmarkType.DUA, "dua-1")

        assertEquals(4, bookmarks.active().size)
        assertTrue(bookmarks.isBookmarked(BookmarkType.AYAH, "1:1"))
        assertTrue(bookmarks.isBookmarked(BookmarkType.HADITH, "1:1"))
        assertTrue(bookmarks.isBookmarked(BookmarkType.AZKAR, "azkar-m-1"))
        assertTrue(bookmarks.isBookmarked(BookmarkType.DUA, "dua-1"))
        // الآيات وحدها هي اللي بتظهر في قائمة المحفوظات المرتبة.
        assertEquals(listOf(1 to 1), bookmarks.ordered())
    }

    @Test
    fun clearingKeepsTheRecordsAsDeleted() {
        clock = 7_000L
        bookmarks.toggle(1, 1)
        bookmarks.toggle(2, 2)
        clock = 9_000L
        bookmarks.clear()

        assertTrue(bookmarks.active().isEmpty())
        assertEquals(2, bookmarks.entries().size)
        assertTrue(bookmarks.entries().all { it.deletedAt == 9_000L })
    }

    @Test
    fun entriesComeBackNewestFirst() {
        clock = 1_000L
        bookmarks.toggle(1, 1)
        clock = 3_000L
        bookmarks.toggle(2, 2)
        clock = 2_000L
        bookmarks.toggle(3, 3)

        assertEquals(
            listOf("2:2", "3:3", "1:1"),
            bookmarks.entries().map { it.refId }
        )
    }

    @Test
    fun aBrokenEntriesFileDoesNotCrashTheReader() {
        context.getSharedPreferences("bookmarks", Context.MODE_PRIVATE)
            .edit()
            .putString(Bookmarks.ENTRIES_KEY, "{not json")
            .commit()

        val reopened = Bookmarks.open(context) { clock }
        assertTrue(reopened.entries().isEmpty())
        // ومش بنمسح الملف التالف: الكتابة الجديدة هي اللي بتحل مكانه.
        assertNotNull(
            context.getSharedPreferences("bookmarks", Context.MODE_PRIVATE)
                .getString(Bookmarks.ENTRIES_KEY, null)
        )
    }
}
