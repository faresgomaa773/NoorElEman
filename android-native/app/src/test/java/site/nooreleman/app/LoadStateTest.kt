package site.nooreleman.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import site.nooreleman.app.data.QuranDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.ui.quran.LoadState
import site.nooreleman.app.ui.quran.QuranData
import site.nooreleman.app.ui.quran.loadState
import site.nooreleman.app.ui.quran.rememberLoaded

/**
 * حالات التحميل: أي فشل في فتح القاعدة لازم يبان كـFailed، مش تحميل أبدي.
 * ودي الحالة اللي بتحصل فعلًا لو الملف اتلف أو المساحة خلصت وقت النسخ.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LoadStateTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun aThrowingLoaderBecomesFailedWithItsReason() {
        var state: LoadState<String>? = null
        rule.setContent {
            state = rememberLoaded("boom") { throw IllegalStateException("القاعدة اتلفت") }
        }
        rule.waitForIdle()
        assertTrue("الحالة: $state", state is LoadState.Failed)
        assertEquals("القاعدة اتلفت", (state as LoadState.Failed).reason)
    }

    @Test
    fun aWorkingLoaderBecomesReady() {
        var state: LoadState<String>? = null
        rule.setContent {
            state = rememberLoaded("ok") { "تمام" }
        }
        rule.waitForIdle()
        assertEquals(LoadState.Ready("تمام"), state)
    }

    @Test
    fun aCorruptDatabaseSurfacesAsFailedInsteadOfHanging() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val path = QuranDatabase.cachePath(context)
        path.parentFile?.mkdirs()
        path.writeText("ده مش ملف SQLite")
        try {
            val state = loadState { QuranData.surahs(context) }
            assertTrue("الحالة: $state", state is LoadState.Failed)
        } finally {
            path.delete()
        }
    }
}
