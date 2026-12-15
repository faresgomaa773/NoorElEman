package site.nooreleman.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.adhan.AdhanCatalog
import site.nooreleman.app.data.AdhanPreferences

/** اختيار الصوت محفوظ، والافتراضي «تنبيه»، والاختيار القديم اللي اتشال ما بيكسرش الشاشة. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AdhanPreferencesTest {

    private fun prefs(): AdhanPreferences {
        val context: Context = ApplicationProvider.getApplicationContext()
        return AdhanPreferences.open(context)
    }

    @Test
    fun defaultIsNoSelectionWhichMeansNotification() {
        val p = prefs()
        assertNull(p.selectedSoundId)
        assertNull(p.customFile)
        assertFalse(p.isStale(AdhanCatalog.parse("""{"sounds": []}""").sounds))
    }

    @Test
    fun selectingASoundPersists() {
        val p = prefs()
        p.selectSound("rifat")
        assertEquals("rifat", AdhanPreferences.open(ApplicationProvider.getApplicationContext()).selectedSoundId)
        assertTrue(p.selection.customFile == null)
    }

    @Test
    fun aCustomFileIsStoredAndCanBeCleared() {
        val p = prefs()
        p.selectCustomFile("content://adhan/my.m4a")
        assertEquals("content://adhan/my.m4a", p.customFile)
        p.clearCustomFile()
        assertNull(p.customFile)
    }

    @Test
    fun aSelectionThatIsNoLongerListedIsReportedAsStale() {
        val p = prefs()
        p.selectSound("withdrawn")
        assertTrue(p.isStale(AdhanCatalog.parse("""{"sounds": []}""").sounds))
        // «تنبيه» مش صوت في الملف، ومش بيتحسب اختيار قديم.
        p.selectSound(AdhanCatalog.NOTIFICATION_ID)
        assertFalse(p.isStale(AdhanCatalog.parse("""{"sounds": []}""").sounds))
    }
}
