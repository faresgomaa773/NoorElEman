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
        rule.waitForIdle()
        rule.waitUntil(timeoutMillis = 20_000) {
            rule.onAllNodes(hasTestTag("reading-font-up")).fetchSemanticsNodes().isNotEmpty()
        }

        val expected = mapOf(
            "reading-font-up" to "تكبير الخط",
            "reading-font-down" to "تصغير الخط",
            "reading-line-up" to "زيادة تباعد الأسطر",
            "reading-line-down" to "تقليل تباعد الأسطر",
        )

        assertToolbarIcons(expected)

        // نفس الشرط على شريط وضع صفحة المصحف — الشريطين منفصلين في الكود،
        // والبوابة القديمة كانت بتشوف الأول بس.
        rule.onNodeWithTag("reading-open-mushaf").performClick()
        awaitTag("mushaf-page-number-1")
        rule.waitForIdle()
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
     * صفحة المصحف بتتقرا من القاعدة على خيط IO حقيقي، و`waitUntil` بتاعة
     * Compose بتلف على الساعة الافتراضية من غير ما تسيب وقت حقيقي للخيط،
     * فبتخلص مهلتها والصفحة لسه بتتحمّل. الهيلبر ده بيسيب وقت حقيقي بين
     * المحاولات (نفس اللي بيحصل على الجهاز) وبعدين بيأكّد إن العنصر موجود.
     */
    private fun awaitTag(tag: String, timeoutMs: Long = 20_000) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            rule.waitForIdle()
            if (rule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty()) return
            Thread.sleep(100)
        }
        rule.waitForIdle()
        rule.onNodeWithTag(tag).assertExists()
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
