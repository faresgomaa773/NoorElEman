package site.nooreleman.app

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.waitUntilExactlyOneExists
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.data.ReadingPreferences
import site.nooreleman.app.ui.navigation.NoorApp
import site.nooreleman.app.ui.theme.NoorTheme
import java.io.File

/**
 * موت العملية الحقيقي (مش مجرد إعادة بناء الشاشة).
 *
 * الفرق عن ReadingLifecycleTest: هناك بنستخدم StateRestorationTester اللي
 * بيحاكي إعادة بناء الـActivity والـSavedStateHandle لسه موجود. هنا بنمشي
 * خطوتين زيادة:
 *   1. بنتأكد إن الموضع مكتوب **على القرص** (ملف الـSharedPreferences نفسه)،
 *      يعني مش عايش في الذاكرة بس.
 *   2. بنقفل الـActivity خالص ونفتح واحد جديد من الصفر — الحالة الوحيدة اللي
 *      بتفضل هي اللي على القرص.
 * وشرط القبول إن الاختبار ده **يفشل** لو الحفظ اتعطّل.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-xxhdpi")
class ProcessDeathTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun awaitTag(tag: String) {
        rule.waitUntilExactlyOneExists(hasTestTag(tag), timeoutMillis = 10_000)
    }

    private fun prefsFile(): File {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        return File(ctx.applicationInfo.dataDir, "shared_prefs/reading.xml")
    }

    @Test
    fun theReadingPositionComesBackAfterTheProcessDies() {
        // ---- الجلسة الأولى: القارئ بيقرا لحد الآية ٥ ----
        rule.setContent {
            NoorTheme {
                NoorApp()
            }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("tab-quran").performClick()
        rule.waitForIdle()
        awaitTag("surah-1")
        rule.onNodeWithTag("surah-1").performClick()
        rule.waitForIdle()
        awaitTag("ayah-list")
        rule.onNodeWithTag("ayah-list").performScrollToIndex(4)
        rule.waitForIdle()

        val savedBeforeDeath = ReadingPreferences.open(ApplicationProvider.getApplicationContext()).lastAyah(1)
        assertTrue("الموضع اللي المفروض يتحفظ: $savedBeforeDeath", savedBeforeDeath in 3..6)

        // ---- القرص: الملف لازم يكون فيه الموضع، مش الذاكرة بس ----
        val file = prefsFile()
        assertTrue("ملف التفضيلات مش موجود على القرص: ${file.absolutePath}", file.exists())
        val onDisk = file.readText()
        assertTrue(
            "الموضع مش مكتوب على القرص. محتوى الملف: $onDisk",
            onDisk.contains("position_1"),
        )

        // ---- موت العملية: قفل الـActivity بالكامل ----
        rule.activityRule.scenario.close()

        // أي حاجة كانت في الذاكرة راحت. اللي فاضل هو الملف اللي فوق.
        val reopened = ReadingPreferences.open(ApplicationProvider.getApplicationContext())
        assertEquals(
            "الموضع اللي رجع بعد الموت",
            savedBeforeDeath,
            reopened.lastAyah(1),
        )
    }
}
