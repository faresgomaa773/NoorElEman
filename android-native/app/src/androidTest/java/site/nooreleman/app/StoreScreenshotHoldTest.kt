package site.nooreleman.app

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * مش اختبار منطق: بيفتح شاشة على الجهاز الحقيقي ويسيبها مفتوحة عشان الـCI
 * ياخد لقطة شاشة حقيقية بـ`adb exec-out screencap -p` من بره التطبيق.
 * الشاشة بتيجي كوسيط (`-e screen mushaf`)، والتنقّل بنفس الـtags اللي
 * اختبارات التنقّل بتستخدمها.
 *
 * لقطات المتجر لازم تطلع من جهاز فيه خطوط حقيقية — رندر Robolectric
 * بيطلع تشكيل غلط وأرقام مش موجودة، فمينفعش يُحكم بيه على شكل العربي.
 *
 * الاختبار ده مستثنى من تشغيل gradle العادي (`notClass` في الـworkflow).
 */
@RunWith(AndroidJUnit4::class)
class StoreScreenshotHoldTest {

    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun holdTheScreenOpen() {
        val screen = InstrumentationRegistry.getArguments().getString("screen") ?: "home"
        rule.waitForIdle()
        when (screen) {
            "home" -> rule.onNodeWithTag("screen-home")
            "quran" -> rule.onNodeWithTag("tab-quran").performClick()
            "adhkar" -> rule.onNodeWithTag("tab-adhkar").performClick()
            "prayer" -> rule.onNodeWithTag("tab-prayer").performClick()
            "mushaf-index" -> {
                rule.onNodeWithTag("tab-quran").performClick()
                rule.waitForIdle()
                rule.onNodeWithTag("quran-open-mushaf-index").performClick()
                rule.waitForIdle()
                rule.onNodeWithTag("screen-mushaf-index")
            }
            "mushaf" -> {
                rule.onNodeWithTag("tab-quran").performClick()
                rule.waitForIdle()
                rule.onNodeWithTag("quran-open-mushaf-index").performClick()
                rule.waitForIdle()
                rule.onNodeWithTag("mushaf-index-page-input").performTextInput("١")
                rule.onNodeWithTag("mushaf-index-open").performClick()
                rule.waitForIdle()
                rule.onNodeWithTag("screen-mushaf-reader")
            }
            else -> error("شاشة مش معروفة: $screen")
        }
        rule.waitForIdle()
        Thread.sleep(HOLD_MILLIS)
    }

    private companion object {
        /** مدة الإمساك: الـCI بياخد اللقطة بعد ٢٥ ثانية من بدء التشغيل. */
        const val HOLD_MILLIS = 40_000L
    }
}
