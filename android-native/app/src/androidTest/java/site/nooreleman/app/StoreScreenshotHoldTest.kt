package site.nooreleman.app

import android.os.Build
import android.view.WindowInsets
import android.view.WindowInsetsController
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.performSemanticsAction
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
import kotlin.math.roundToInt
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
                // الشريحتين بيتقاسوا والشاشة لسه في أولها — بعد السكرول
                // بيلزقوا في الهيرو اللي بيطلع بره الشاشة.
                assertHeroChipsLookLikeSurfaces()
                // بنسحب لآخر مدى السكرول بأكشن السكرول نفسه، مش بالتزوّح لعنصر:
                // التزوّح لعنصر بيقف أول ما يبان، فالحشو اللي تحت السطر بيفضل
                // بره الشاشة والسطر بيلزق في الشريط.
                repeat(SCROLL_STEPS) {
                    rule.onNodeWithTag("screen-prayer").performSemanticsAction(SemanticsActions.ScrollBy) {
                        scroll -> scroll(0f, SCROLL_STEP_PX)
                    }
                    rule.waitForIdle()
                }
                assertPlainBandAboveNavBar()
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

    /**
     * بوابة لقطة المواقيت: بتقيس **نفس الصورة** اللي الـCI بيحفظها بالـscreencap،
     * مش بتبصّ بعينها.
     *
     * ١) آخر ٥٠ بكسل فوق شريط التنقّل لازم تكون لون واحد سادة — يعني آخر سطر
     *    في الشاشة بعيد عن الشريط، مش لازق فيه ولا مقطوع.
     * ٢) شريحتا «اتجاه القبلة» و«إشعارات الصلاة» لازم يبانوا كسطح فوق الهيرو:
     *    التباين بين لون الشريحة ولون الهيرو حوالين ١٫٣:١. قبل الإصلاح كان
     *    ١٫٠٤:١ في الداكن، فالشريحة كانت بتختفي.
     *
     * الاتنين بيتقاسوا على البكسل، فالاختبار بيحمر لو الشكل رجع.
     */
    private fun assertPlainBandAboveNavBar() {
        val shot = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
            ?: error("مقدرتش آخد لقطة شاشة من الجهاز")
        val density = rule.density.density
        val navTop = (rule.onNodeWithTag("bottom-nav").getUnclippedBoundsInRoot().top.value * density)
            .roundToInt()

        // الشريط السادة فوق شريط التنقّل
        val bandTop = navTop - PLAIN_BAND_PX
        check(bandTop > 0) { "شريط التنقّل مش في مكانه: navTop=$navTop" }
        val bandColour = shot.getPixel(2, bandTop)
        var different = 0
        var firstDifferent = ""
        for (y in bandTop until navTop) {
            for (x in 0 until shot.width step 3) {
                if (shot.getPixel(x, y) != bandColour) {
                    different++
                    if (firstDifferent.isEmpty()) firstDifferent = "x=$x y=$y"
                }
            }
        }
        val footnote = rule.onNodeWithTag("prayer-footnote").getUnclippedBoundsInRoot()
        val end = rule.onNodeWithTag("prayer-end").getUnclippedBoundsInRoot()
        val numbers = "navTop=$navTop band=$bandTop..${navTop - 1} " +
            "footnoteBottom=${(footnote.bottom.value * density).roundToInt()} " +
            "endBottom=${(end.bottom.value * density).roundToInt()} " +
            "different=$different first=$firstDifferent colour=#${Integer.toHexString(bandColour)}"
        println("bar-gate: $numbers")
        check(different == 0) {
            "آخر $PLAIN_BAND_PX بكسل فوق شريط التنقّل مش سادة ($numbers)"
        }

    }

    /** الشريحتين لازم يبانوا كسطح فوق الهيرو، في الفاتح والداكن. */
    private fun assertHeroChipsLookLikeSurfaces() {
        val shot = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
            ?: error("مقدرتش آخد لقطة شاشة من الجهاز")
        val density = rule.density.density
        for (tag in listOf("open-qibla", "open-notifications")) {
            val bounds = rule.onNodeWithTag(tag).getUnclippedBoundsInRoot()
            val left = (bounds.left.value * density).roundToInt() + CHIP_EDGE_INSET_PX
            val midY = ((bounds.top.value + bounds.bottom.value) / 2f * density).roundToInt()
            val aboveChip = (bounds.top.value * density).roundToInt() - CHIP_EDGE_INSET_PX
            check(midY in 0 until shot.height && aboveChip in 0 until shot.height) {
                "الشريحة $tag بره الشاشة (top=${aboveChip} mid=${midY} height=${shot.height})"
            }
            val chip = shot.getPixel(left, midY)
            val hero = shot.getPixel(left, aboveChip)
            val ratio = contrastRatio(chip, hero)
            println(
                "chip-gate[$tag]: chip=#${Integer.toHexString(chip)} hero=#${Integer.toHexString(hero)} " +
                    "ratio=%.2f".format(ratio),
            )
            check(ratio >= CHIP_MIN_CONTRAST) {
                "الشريحة $tag مش باينة كسطح: التباين %.2f أقل من $CHIP_MIN_CONTRAST ".format(ratio) +
                    "(chip=#${Integer.toHexString(chip)} hero=#${Integer.toHexString(hero)})"
            }
        }
    }

    /** تباين WCAG بين لونين. */
    private fun contrastRatio(first: Int, second: Int): Double {
        val a = relativeLuminance(first)
        val b = relativeLuminance(second)
        return (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)
    }

    private fun relativeLuminance(colour: Int): Double {
        fun channel(value: Int): Double {
            val s = value / 255.0
            return if (s <= 0.03928) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4)
        }
        val r = channel((colour shr 16) and 0xFF)
        val g = channel((colour shr 8) and 0xFF)
        val b = channel(colour and 0xFF)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    private companion object {
        /** مدة الإمساك: الـCI بياخد اللقطة بعد ٢٥ ثانية من بدء التشغيل. */
        const val HOLD_MILLIS = 40_000L

        /** استراحة بعد إخفاء الأشرطة وقبل التنقّل. */
        const val SETTLE_MILLIS = 800L

        /** الشريط اللي لازم يبقى سادة فوق شريط التنقّل. */
        const val PLAIN_BAND_PX = 50

        /** أقل تباين بين سطح الشريحة والهيرو عشان تبان زرار. */
        const val CHIP_MIN_CONTRAST = 1.25

        /** مسافة أخذ العيّنة من حد الشريحة، بعيد عن الحرف وعن الحد المدوّر. */
        const val CHIP_EDGE_INSET_PX = 8

        /** سحب لآخر القايمة: خطوة أكبر من الشاشة، مكرّرة، فبتثبت عند آخر مدى. */
        const val SCROLL_STEPS = 3
        const val SCROLL_STEP_PX = 2_000f
    }
}
