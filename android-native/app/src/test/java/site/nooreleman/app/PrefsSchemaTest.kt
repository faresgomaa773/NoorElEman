package site.nooreleman.app

import android.content.Context
import android.content.SharedPreferences
import androidx.test.core.app.ApplicationProvider
import org.json.JSONArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.data.Bookmarks
import site.nooreleman.app.data.PrefsSchema

/**
 * ترحيل بيانات المستخدم: بيانات قديمة من غير رقم إصدار لازم تتسجّل وتترقّى،
 * وكل اللي كان موجود قبل الترقية لازم يفضل موجود بعدها. والنسخة الأعلى من
 * المعروفة لازم تتسايب في حالها.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PrefsSchemaTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val clock = 1_760_000_000_000L

    private fun prefs(name: String): SharedPreferences =
        context.getSharedPreferences(name, Context.MODE_PRIVATE)

    private fun entriesOf(p: SharedPreferences): JSONArray =
        JSONArray(p.getString(Bookmarks.ENTRIES_KEY, "[]"))

    @Test
    fun oldDataWithoutVersionIsUpgradedAndKeepsEverything() {
        val p = prefs("migration_old")
        p.edit()
            .putStringSet(Bookmarks.KEY, setOf("2-255", "3:7"))
            .putInt("font_step", 1)
            .putInt("line_step", 1)
            .commit()
        assertFalse("الاختبار محتاج ملف من غير schema_version", p.contains(PrefsSchema.KEY_VERSION))

        assertEquals(PrefsSchema.CURRENT_VERSION, PrefsSchema.migrate(p) { clock })

        assertEquals(PrefsSchema.CURRENT_VERSION, p.getInt(PrefsSchema.KEY_VERSION, -1))
        // المفتاح القديم بيفضل زي ما هو (بعد تطبيع شكله) — مفيش فقدان.
        assertEquals(setOf("2:255", "3:7"), p.getStringSet(Bookmarks.KEY, emptySet()))
        assertEquals(1, p.getInt("font_step", -1))
        assertEquals(1, p.getInt("line_step", -1))
    }

    @Test
    fun everySavedAyahBeforeTheUpgradeIsStillThereAfterIt() {
        val p = prefs("migration_lossless")
        p.edit().putStringSet(Bookmarks.KEY, setOf("2-255", "1:1", "18:10")).commit()

        PrefsSchema.migrate(p) { clock }

        val entries = entriesOf(p)
        val refs = (0 until entries.length())
            .map { entries.getJSONObject(it) }
            .filter { it.getString("type") == "ayah" }
            .map { it.getString("refId") }
            .toSet()

        assertEquals(setOf("1:1", "2:255", "18:10"), refs)
        assertEquals(setOf("2:255", "1:1", "18:10"), p.getStringSet(Bookmarks.KEY, emptySet()))

        // والسجلات الجديدة بتقراها طبقة المحفوظات نفسها.
        val bookmarks = Bookmarks(p) { clock }
        assertEquals(listOf(1 to 1, 2 to 255, 18 to 10), bookmarks.ordered())
        assertTrue(bookmarks.isBookmarked(2, 255))
    }

    @Test
    fun theUpgradeStampsTheSavedTimeAndKeepsItOnASecondRun() {
        val p = prefs("migration_stamp")
        p.edit().putStringSet(Bookmarks.KEY, setOf("2:255")).commit()

        PrefsSchema.migrate(p) { clock }
        val first = entriesOf(p).getJSONObject(0).getLong("savedAt")
        assertEquals(clock, first)

        // تشغيل تاني ما يعملش حاجة ولا يغيّر الوقت المحفوظ.
        assertEquals(PrefsSchema.CURRENT_VERSION, PrefsSchema.migrate(p) { clock + 5_000L })
        assertEquals(first, entriesOf(p).getJSONObject(0).getLong("savedAt"))
        assertEquals(1, entriesOf(p).length())
    }

    @Test
    fun junkInTheOldSetIsDroppedButRealAyahsSurvive() {
        val p = prefs("migration_junk")
        p.edit().putStringSet(Bookmarks.KEY, setOf("2-255", "كتاب", "0:1", "115:1", "3_7")).commit()

        PrefsSchema.migrate(p) { clock }

        val refs = (0 until entriesOf(p).length())
            .map { entriesOf(p).getJSONObject(it).getString("refId") }
            .toSet()
        assertEquals(setOf("2:255", "3:7"), refs)
    }

    @Test
    fun aNewerVersionIsLeftAloneAndNothingIsDeleted() {
        val p = prefs("migration_newer")
        p.edit()
            .putInt(PrefsSchema.KEY_VERSION, 99)
            .putStringSet(Bookmarks.KEY, setOf("2-255"))
            .commit()

        assertEquals(99, PrefsSchema.migrate(p) { clock })

        assertEquals(99, p.getInt(PrefsSchema.KEY_VERSION, -1))
        assertEquals("الترحيل مسح المحفوظات", setOf("2-255"), p.getStringSet(Bookmarks.KEY, emptySet()))
        assertFalse(p.contains(Bookmarks.ENTRIES_KEY))
    }

    @Test
    fun aFreshInstallEndsAtTheCurrentVersion() {
        val p = prefs("migration_fresh")
        assertEquals(PrefsSchema.CURRENT_VERSION, PrefsSchema.migrate(p) { clock })
        assertEquals(PrefsSchema.CURRENT_VERSION, p.getInt(PrefsSchema.KEY_VERSION, -1))
        assertNotNull(p)
    }

    @Test
    fun outOfRangeStepsAreClampedNotDropped() {
        val p = prefs("migration_steps")
        p.edit().putInt("font_step", 99).putInt("line_step", 99).commit()
        PrefsSchema.migrate(p) { clock }
        assertEquals(site.nooreleman.app.data.ReadingPreferences.FONT_STEPS.lastIndex, p.getInt("font_step", -1))
        assertEquals(site.nooreleman.app.data.ReadingPreferences.LINE_STEPS.lastIndex, p.getInt("line_step", -1))
    }
}
