package site.nooreleman.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import site.nooreleman.app.data.ReadingPreferences

/**
 * حالة القراءة لازم تفضل بعد إغلاق مفاجئ أو إعادة إنشاء للشاشة.
 * الاختبار بيشتغل على جهاز/إيموليتور حقيقي (androidTest).
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class ReadingStateTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun fontStepSurvivesProcessRestart() {
        val name = "instrumented-reading-prefs"
        val first = ReadingPreferences(context.getSharedPreferences(name, Context.MODE_PRIVATE))
        first.fontStep = 2
        first.savePosition(surah = 18, ayah = 10)

        // نسخة جديدة من الكائن = قراءة جديدة من القرص، زي ما بيحصل بعد موت العملية.
        val second = ReadingPreferences(context.getSharedPreferences(name, Context.MODE_PRIVATE))
        assertEquals("حجم الخط ضاع بعد إعادة القراءة من القرص", 2, second.fontStep)
        assertEquals("موضع القراءة ضاع", 10, second.lastAyah(18))
        assertEquals("آخر سورة ضاعت", 18, second.lastSurah())
    }

    @Test
    fun positionIsKeptPerSurah() {
        val name = "instrumented-reading-prefs-2"
        val prefs = ReadingPreferences(context.getSharedPreferences(name, Context.MODE_PRIVATE))
        prefs.savePosition(surah = 2, ayah = 5)
        prefs.savePosition(surah = 3, ayah = 7)
        val fresh = ReadingPreferences(context.getSharedPreferences(name, Context.MODE_PRIVATE))
        assertEquals(5, fresh.lastAyah(2))
        assertEquals(7, fresh.lastAyah(3))
    }
}
