package site.nooreleman.app

import android.content.Context
import android.content.SharedPreferences
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.data.Bookmarks
import site.nooreleman.app.data.PrefsSchema

/**
 * ترحيل بيانات المستخدم: بيانات قديمة من غير رقم إصدار لازم تتسجّل نسخة 1
 * وتفضل موجودة زي ما هي، والنسخة الأعلى من المعروفة لازم ت تتسايب في حالها.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PrefsSchemaTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun prefs(name: String): SharedPreferences =
        context.getSharedPreferences(name, Context.MODE_PRIVATE)

    @Test
    fun oldDataWithoutVersionBecomesVersionOneAndKeepsEverything() {
        val p = prefs("migration_old")
        p.edit()
            .putStringSet(Bookmarks.KEY, setOf("2-255", "3:7"))
            .putInt("font_step", 1)
            .putInt("line_step", 1)
            .commit()
        assertFalse("الاختبار محتاج ملف من غير schema_version", p.contains(PrefsSchema.KEY_VERSION))

        assertEquals(1, PrefsSchema.migrate(p))

        assertEquals(1, p.getInt(PrefsSchema.KEY_VERSION, -1))
        assertEquals(setOf("2:255", "3:7"), p.getStringSet(Bookmarks.KEY, emptySet()))
        assertEquals(1, p.getInt("font_step", -1))
        assertEquals(1, p.getInt("line_step", -1))
    }

    @Test
    fun aNewerVersionIsLeftAloneAndNothingIsDeleted() {
        val p = prefs("migration_newer")
        p.edit()
            .putInt(PrefsSchema.KEY_VERSION, 99)
            .putStringSet(Bookmarks.KEY, setOf("2-255"))
            .commit()

        assertEquals(99, PrefsSchema.migrate(p))

        assertEquals(99, p.getInt(PrefsSchema.KEY_VERSION, -1))
        assertEquals("الترحيل مسح المحفوظات", setOf("2-255"), p.getStringSet(Bookmarks.KEY, emptySet()))
    }

    @Test
    fun aFreshInstallEndsAtVersionOne() {
        val p = prefs("migration_fresh")
        assertEquals(1, PrefsSchema.migrate(p))
        assertEquals(1, p.getInt(PrefsSchema.KEY_VERSION, -1))
    }

    @Test
    fun outOfRangeStepsAreClampedNotDropped() {
        val p = prefs("migration_steps")
        p.edit().putInt("font_step", 99).putInt("line_step", 99).commit()
        PrefsSchema.migrate(p)
        assertEquals(site.nooreleman.app.data.ReadingPreferences.FONT_STEPS.lastIndex, p.getInt("font_step", -1))
        assertEquals(site.nooreleman.app.data.ReadingPreferences.LINE_STEPS.lastIndex, p.getInt("line_step", -1))
    }
}
