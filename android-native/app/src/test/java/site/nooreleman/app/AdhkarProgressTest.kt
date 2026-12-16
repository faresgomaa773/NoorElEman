package site.nooreleman.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import site.nooreleman.app.data.AdhkarCategory
import site.nooreleman.app.data.AdhkarData
import site.nooreleman.app.data.AdhkarProgress

/**
 * تقدّم الأذكار: العدّاد بيتحفظ على القرص، بيقف عند سقف الذكر، وبيتصفّر
 * لوحده أو بالمجموعة. البوابة الحقيقية هنا هي «الحفظ»: لو التخزين رجع
 * للذاكرة بس، [countSurvivesANewInstance] بيفشل.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class AdhkarProgressTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    private fun freshProgress(): AdhkarProgress {
        context.getSharedPreferences(AdhkarProgress.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
        return AdhkarProgress.open(context)
    }

    @Test
    fun countSurvivesANewInstance() {
        val progress = freshProgress()
        // ذكر تكراره ٣ على الأقل، عشان العدّاد ما يقفش عند سقفه قبل ٣.
        val item = AdhkarData.all.first { it.repeatCount >= 3 }

        repeat(3) { progress.increment(item.id, item.repeatCount) }

        // كائن جديد على نفس التخزين = نفس اللي بيحصل لما التطبيق يتقفل ويتفتح.
        val reopened = AdhkarProgress.open(context)
        assertEquals(3, reopened.countOf(item.id))
    }

    @Test
    fun countStopsAtTheRepeatCount() {
        val progress = freshProgress()
        val item = AdhkarData.all.first { it.repeatCount > 1 }

        repeat(item.repeatCount + 5) { progress.increment(item.id, item.repeatCount) }

        assertEquals(item.repeatCount, progress.countOf(item.id))
        assertTrue(progress.isComplete(item))
    }

    @Test
    fun resetClearsOneItemAndTheCategoryClearsAll() {
        val progress = freshProgress()
        val morning = AdhkarData.forCategory(AdhkarCategory.Morning)
        val first = morning.first()
        val second = morning[1]

        progress.increment(first.id, first.repeatCount)
        progress.increment(second.id, second.repeatCount)
        progress.reset(first.id)

        assertEquals(0, progress.countOf(first.id))
        assertEquals(1, progress.countOf(second.id))
        assertFalse(progress.isComplete(first))

        progress.resetCategory(morning)
        assertTrue(morning.all { progress.countOf(it.id) == 0 })
    }

    @Test
    fun dataComesFromTheSiteSource() {
        // ٤٤ ذكر في src/data/islamicData.ts: ٢٢ صباح و٢٢ مساء.
        assertEquals(44, AdhkarData.all.size)
        assertEquals(22, AdhkarData.forCategory(AdhkarCategory.Morning).size)
        assertEquals(22, AdhkarData.forCategory(AdhkarCategory.Evening).size)
        assertTrue(AdhkarData.all.all { it.text.isNotBlank() })
        assertTrue(AdhkarData.all.all { it.repeatCount >= 1 })
    }
}
