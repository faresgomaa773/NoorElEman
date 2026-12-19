package site.nooreleman.app

import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import site.nooreleman.app.ui.quran.QuranData
import site.nooreleman.app.ui.quran.ReadingScreen
import site.nooreleman.app.ui.mushaf.MushafTypography
import site.nooreleman.app.ui.theme.MushafTextStyle
import site.nooreleman.app.ui.theme.NoorTheme
import site.nooreleman.app.ui.theme.QuranTextStyle
import java.io.File
import java.security.MessageDigest

/**
 * بوابتين على شريط القارئ ونصه:
 *
 * ١) نص الآيات لازم يتـرسم بخط المصحف (`amiri_quran`) مش الخط العادي — البوابة
 *    بتقارن البكسلات: نفس الشكل اللي بيرسمه الستايل الحالي لازم يطابق اللي
 *    بيرسمه الخط الصريح، ويختلف عن الخط العادي.
 * ٢) أزرار الشريط العلوي لازم تبقى أيقونات، مش حروف نص — لأن الحروف كانت
 *    بتتقـلب في RTL وتطلع رموز مش مفهومة ("+f"، "−≡").
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w390dp-h844dp-xxhdpi")
class ReaderChromeTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val sample = "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ"
    private val style = mutableStateOf(MushafTextStyle)

    @Test
    fun theAyahTextIsDrawnWithTheMushafFont() {
        rule.setContent {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.White)
                    .padding(16.dp)
            ) {
                Text(text = sample, style = style.value, modifier = Modifier.fillMaxWidth())
            }
        }
        rule.waitForIdle()
        val readerStyle = capture("reader-style")

        rule.runOnUiThread {
            // خط المصحف اللي التطبيق بيرسم بيه فعلًا (نقطة تبديل واحدة).
            style.value = TextStyle(
                fontFamily = MushafTypography.family,
                fontSize = 21.sp,
                lineHeight = 44.sp,
            )
        }
        rule.waitForIdle()
        val explicitMushaf = capture("explicit-mushaf")

        rule.runOnUiThread { style.value = QuranTextStyle }
        rule.waitForIdle()
        val plainAmiri = capture("plain-amiri")

        println("MUSHAF reader=${readerStyle} explicit=${explicitMushaf} plain=${plainAmiri}")

        assertEquals(
            "ستايل نص الآيات مش مرسوم بخط المصحف (amiri_quran)",
            explicitMushaf,
            readerStyle
        )
        assertFalse(
            "ستايل نص الآيات بيرسم بنفس الخط العادي (amiri_regular)",
            readerStyle == plainAmiri
        )
    }

    @Test
    fun theReaderToolbarButtonsAreIconsNotTextGlyphs() {
        rule.setContent {
            NoorTheme {
                ReadingScreen(surahNumber = 1, onBack = {})
            }
        }
        // زرار «عرض المصحف» موجود من أول لحظة لكنه معطّل لحد ما الآيات توصل،
        // فالضغط عليه قبل كده بيروح على زرار معطّل ومفيش حاجة بتحصل. بنستنى
        // حالة المحتوى نفسها (قايمة الآيات) قبل الضغط.
        awaitCondition("قايمة الآيات تتحمّل") {
            rule.onAllNodes(hasTestTag("ayah-list")).fetchSemanticsNodes().isNotEmpty()
        }

        assertToolbarIcons(
            mapOf(
                "reading-font-up" to "تكبير الخط",
                "reading-font-down" to "تصغير الخط",
                "reading-line-up" to "زيادة تباعد الأسطر",
                "reading-line-down" to "تقليل تباعد الأسطر",
            )
        )

        // نفس الشرط على شريط وضع صفحة المصحف — الشريطين منفصلين في الكود،
        // والبوابة القديمة كانت بتشوف الأول بس.
        rule.onNodeWithTag("reading-open-mushaf").performClick()
        // دخول وضع المصحف حالة مستقلة عن تحميل الصفحة: شاشة المصحف بتظهر فورًا،
        // والشريط بيتـرسم قبل ما الصفحة توصل. الشرط هنا على الحالة دي بس —
        // رسم الصفحة نفسها له بواباته (MushafPageRenderTest / ReaderMushafShotTest).
        awaitCondition("وضع صفحة المصحف يفتح") {
            rule.onAllNodes(hasTestTag("screen-mushaf-reader")).fetchSemanticsNodes().isNotEmpty()
        }
        assertToolbarIcons(
            mapOf(
                "reading-font-up" to "تكبير الخط",
                "reading-font-down" to "تصغير الخط",
                "mushaf-close" to "عرض الآيات",
                "mushaf-previous" to "الصفحة السابقة",
                "mushaf-next" to "الصفحة التالية",
            ),
        )
    }

    /**
     * عيب مزروع: تحميل بطيء مقصود للسورة (١.٥ ثانية). لو البوابة بتفترض إن
     * المحتوى وصل بمجرد `waitForIdle`، الضغطة بتروح على زرار معطّل والاختبار
     * بيفشل. البوابة بتستنى حالة المحتوى، فبتعدّي.
     */
    @Test
    fun theMushafGateWaitsForTheContentInsteadOfGuessing() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        rule.setContent {
            NoorTheme {
                ReadingScreen(
                    surahNumber = 1,
                    onBack = {},
                    ayahLoader = {
                        Thread.sleep(1_500)
                        QuranData.ayahs(context, 1)
                    },
                )
            }
        }
        awaitCondition("قايمة الآيات تتحمّل (تحميل بطيء)") {
            rule.onAllNodes(hasTestTag("ayah-list")).fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithTag("reading-open-mushaf").performClick()
        awaitCondition("وضع صفحة المصحف يفتح بعد تحميل بطيء") {
            rule.onAllNodes(hasTestTag("screen-mushaf-reader")).fetchSemanticsNodes().isNotEmpty()
        }
        // والصفحة نفسها بتتحل من القاعدة بعد كده: عدّاد الصفحة بيتكتب لما توصل.
        awaitCondition("رقم الصفحة يتحدد بعد تحميل بطيء") {
            rule.onAllNodes(hasTestTag("mushaf-page-counter")).fetchSemanticsNodes().any { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.any { it.text.isNotBlank() } == true
            }
        }
    }

    /**
     * انتظار على شرط حالة حقيقي. صفحة المصحف وقايمة الآيات بيتقروا من القاعدة
     * على خيط IO حقيقي، و`waitUntil` بتاعة Compose بتلف على الساعة الافتراضية
     * من غير ما تسيب وقت حقيقي للخيط، فبتخلص مهلتها والشغل لسه جاري. الهيلبر ده
     * بيسيب وقت حقيقي بين المحاولات، والمهلة مجرد سقف للفشل — مش حل للمشكلة.
     */
    private fun awaitCondition(what: String, timeoutMs: Long = 20_000, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            rule.waitForIdle()
            if (condition()) return
            Thread.sleep(50)
        }
        rule.waitForIdle()
        assertTrue("مستنيين $what — الشرط ماحصلش قبل نهاية المهلة", condition())
    }

    /** كل زر في شريط: مفيش حروف نص مرسومة، وفيه وصف للقارئ الشاشي. */
    private fun assertToolbarIcons(expected: Map<String, String>) {
        for ((tag, label) in expected) {
            val config = rule.onNodeWithTag(tag).fetchSemanticsNode().config
            assertFalse(
                "الزر $tag بيرسم حروف نص بدل أيقونة: ${config.getOrNull(SemanticsProperties.Text)}",
                config.contains(SemanticsProperties.Text),
            )
            assertTrue(
                "الزر $tag مالوش وصف للقارئ الشاشي",
                config.getOrNull(SemanticsProperties.ContentDescription)?.contains(label) == true,
            )
        }
    }

    private fun capture(name: String): String {
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val outDir = File("../../ci-results").absoluteFile.apply { mkdirs() }
        val file = File(outDir, "shots390-$name.png")
        file.outputStream().use { stream ->
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)
        }
        val digest = MessageDigest.getInstance("MD5").digest(file.readBytes())
        return digest.joinToString("") { "%02x".format(it) }
    }
}
