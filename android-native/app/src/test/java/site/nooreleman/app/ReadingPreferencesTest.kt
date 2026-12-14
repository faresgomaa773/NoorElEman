package site.nooreleman.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.data.ReadingPreferences

/**
 * حراسة موضع القراءة وحجم الخط: أي سورة بتفتح على أول آية لحد ما يقف
 * في مكان، والموضع بيتحفظ لكل سورة لوحدها، والخط بينزل ويطلع في حدوده.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ReadingPreferencesTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val preferences = ReadingPreferences.open(context)

    @Test
    fun aNewSurahOpensAtTheFirstAyah() {
        assertEquals(1, preferences.lastAyah(2))
        assertEquals(1, preferences.lastAyah(114))
    }

    @Test
    fun theSavedPositionIsReadBack() {
        preferences.savePosition(2, 142)
        assertEquals(142, preferences.lastAyah(2))
    }

    @Test
    fun positionsAreSeparatePerSurah() {
        preferences.savePosition(2, 142)
        preferences.savePosition(18, 10)
        assertEquals(142, preferences.lastAyah(2))
        assertEquals(10, preferences.lastAyah(18))
        assertEquals(1, preferences.lastAyah(3))
    }

    @Test
    fun anImpossiblePositionFallsBackToTheFirstAyah() {
        preferences.savePosition(3, 0)
        assertEquals(1, preferences.lastAyah(3))
        preferences.savePosition(3, -7)
        assertEquals(1, preferences.lastAyah(3))
    }

    @Test
    fun theLastSurahIsTheOneHeWasIn() {
        assertEquals(0, preferences.lastSurah())
        preferences.savePosition(36, 12)
        assertEquals(36, preferences.lastSurah())
        preferences.savePosition(2, 3)
        assertEquals(2, preferences.lastSurah())
    }

    @Test
    fun theFontStartsAtTheBaseSize() {
        assertEquals(0, preferences.fontStep)
        assertEquals(1.0f, preferences.fontScale, 0.001f)
        assertEquals(4, ReadingPreferences.FONT_STEPS.size)
    }

    @Test
    fun theFontStopsAtTheLargestStep() {
        repeat(10) { preferences.largerFont() }
        assertEquals(ReadingPreferences.FONT_STEPS.lastIndex, preferences.fontStep)
        assertEquals(1.6f, preferences.fontScale, 0.001f)
    }

    @Test
    fun theFontStopsAtTheSmallestStep() {
        repeat(10) { preferences.smallerFont() }
        assertEquals(0, preferences.fontStep)
        assertEquals(1.0f, preferences.fontScale, 0.001f)
    }

    @Test
    fun theFontSizeSurvivesANewInstance() {
        preferences.largerFont()
        preferences.largerFont()
        val reopened = ReadingPreferences.open(context)
        assertEquals(2, reopened.fontStep)
        assertEquals(1.3f, reopened.fontScale, 0.001f)
    }

    @Test
    fun theLabelIsThePercentage() {
        assertEquals("100%", ReadingPreferences.label(1.0f))
        assertEquals("115%", ReadingPreferences.label(1.15f))
        assertEquals("130%", ReadingPreferences.label(1.3f))
        assertEquals("160%", ReadingPreferences.label(1.6f))
    }
}
