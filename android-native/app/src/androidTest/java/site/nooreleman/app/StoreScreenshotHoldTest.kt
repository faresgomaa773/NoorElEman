package site.nooreleman.app

import android.os.Build
import android.view.WindowInsets
import android.view.WindowInsetsController
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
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
 * شريط الحالة وشريط الإيماء بيتخفوا من جوه الاختبار ده (مش من التطبيق،
 * ومش بقص الصورة): `policy_control immersive.full` ما بيخفيهمش على
 * API 34، والقري في مكانه بيفضل يقطع في محتوى التطبيق (شاشة الصلاة
 * بترسم كارتها تحت الشريط). والاختبار بيفشل لو الشريط فضل ظاهر، فمفيش
 * صورة بشريط حالة بتعدّي وهي ساكتة.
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
        hideSystemBars()
        rule.waitForIdle()
        // إخفاء الأشرطة بيعيد تخطيط الشاشة؛ بنستنى التخطيط يستقر قبل أي تنقّل.
        Thread.sleep(SETTLE_MILLIS)
        when (screen) {
            "home" -> {
                // الرئيسية أطول من الشاشة: بنزوّحها لحد آخر صف باين في كارت
                // المواقيت، فالحد يقع عند فاصل الصفوف مش في نص سطر.
                rule.onNodeWithTag("screen-home")
                    .performScrollToNode(hasTestTag("home-times-dhuhr"))
            }
            "quran" -> {
                rule.onNodeWithTag("tab-quran").performClick()
                rule.waitForIdle()
                // القايمة عندها سكرول لوحدها (الهيدر ثابت)، فبنزوّحها لحد ما
                // آخر صف باين يبقى صف كامل: عند المقاس ده «سورة الأنفال» كان
                // بيتقطع نصّه عند حد الشاشة.
                rule.onNodeWithTag("surah-list")
                    .performScrollToNode(hasTestTag("surah-6"))
            }
            "adhkar" -> {
                rule.onNodeWithTag("tab-adhkar").performClick()
                rule.waitForIdle()
                // القايمة كلها بتسكرول (العنوان جزء منها). بننزّل لآخرها: بعد آخر
                // كارت في حشو سفلي (16dp)، فآخر حاجة قبل شريط التنقّل فراغ مش
                // حرف مقطوع. آخر القايمة حد ثابت (مفيش سكرول بعده)، فالمقاس
                // مش بيعتمد على طول أي كارت.
                rule.onNodeWithTag("screen-adhkar")
                    .performScrollToNode(hasTestTag("adhkar-card-azkar-m-22"))
                rule.waitForIdle()
                repeat(2) {
                    rule.onNodeWithTag("screen-adhkar").performTouchInput { swipeUp() }
                    rule.waitForIdle()
                }
            }
            "prayer" -> {
                rule.onNodeWithTag("tab-prayer").performClick()
                rule.waitForIdle()
                // آخر صف (العشاء) لازم يبان كامل: بنزوّح القايمة لحد ما توقف
                // عند حد صف، عشان ما يطلعش نص مقطوع عند شريط التنقّل.
                // آخر سطر في الشاشة (ملاحظة طريقة الحساب) لازم يبان كامل:
                // من غير التزويح ده كان بيتقطع أفقيًا عند حد الشاشة.
                rule.onNodeWithTag("screen-prayer")
                    .performScrollToNode(hasTestTag("prayer-footnote"))
            }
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
        assertSystemBarsHidden()
        Thread.sleep(HOLD_MILLIS)
    }

    /** إخفاء أشرطة النظام من غير ما نلمس كود التطبيق نفسه. */
    private fun hideSystemBars() {
        // runOnIdle مش runOnUiThread: تغيير إعدادات النافذة في نص دورة
        // القياس بيرمي «performMeasureAndLayout called during measure layout».
        rule.runOnIdle {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val window = rule.activity.window
                window.setDecorFitsSystemWindows(false)
                window.insetsController?.apply {
                    hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                    systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                }
            } else {
                error("لقطات المتجر محتاجة API 30 أو أعلى عشان إخفاء أشرطة النظام (الجهاز: ${Build.VERSION.SDK_INT})")
            }
        }
    }

    /** صفر صورة بشريط حالة مش نجاح: لو الشريط رجع يبان، الاختبار يفشل. */
    private fun assertSystemBarsHidden() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            error("لقطات المتجر محتاجة API 30 أو أعلى (الجهاز: ${Build.VERSION.SDK_INT})")
        }
        val decor = rule.activity.window.decorView
        val deadline = System.currentTimeMillis() + 5_000
        var lastState = "مفيش insets"
        while (System.currentTimeMillis() < deadline) {
            val insets = decor.rootWindowInsets
            if (insets != null) {
                val statusBars = insets.isVisible(WindowInsets.Type.statusBars())
                val navigationBars = insets.isVisible(WindowInsets.Type.navigationBars())
                if (!statusBars && !navigationBars) return
                lastState = "statusBars=$statusBars navigationBars=$navigationBars"
            }
            Thread.sleep(200)
        }
        error("أشرطة النظام لسه ظاهرة في اللقطة ($lastState)")
    }

    private companion object {
        /** مدة الإمساك: الـCI بياخد اللقطة بعد ٢٥ ثانية من بدء التشغيل. */
        const val HOLD_MILLIS = 40_000L

        /** استراحة بعد إخفاء الأشرطة وقبل التنقّل. */
        const val SETTLE_MILLIS = 800L
    }
}
