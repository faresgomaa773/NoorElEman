package site.nooreleman.app

import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import site.nooreleman.app.ui.quran.ReadingScreen
import site.nooreleman.app.ui.theme.NoorTheme

/**
 * بوابة هيدر القارئ: اسم السورة وسطر المقاس لازم يفضلوا **سطر واحد** على
 * أضيق عرضين بنستخدمهم (٣٦٠ و٣٩٠)، ومش بيخرجوا عن حدود الشاشة.
 *
 * السبب: الهيدر فيه زرار رجوع + ٤ أزرار مقاس، والعمود الباقي بيبقى ~١٠٠dp،
 * فالنص كان بيكسر جوّه الكلمة («سور» / «ة») ويبان مقطوع.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReadingHeaderGateTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private fun assertSingleLineHeader(widthDp: Int) {
        rule.setContent { NoorTheme { ReadingScreen(surahNumber = 1, onBack = {}) } }
        rule.waitForIdle()

        val title = rule.onNodeWithTag("reading-surah-title").fetchSemanticsNode()
        val label = rule.onNodeWithTag("reading-font-value").fetchSemanticsNode()
        val screen = rule.onRoot().fetchSemanticsNode()

        val titleText = title.config.getOrNull(SemanticsProperties.Text)?.joinToString("") { it.text }.orEmpty()
        val labelText = label.config.getOrNull(SemanticsProperties.Text)?.joinToString("") { it.text }.orEmpty()
        assertTrue("عنوان السورة فاضي على ${widthDp}dp", titleText.isNotBlank())
        assertTrue("سطر المقاس فاضي على ${widthDp}dp", labelText.isNotBlank())

        // سطر واحد: حد مطلق بالـdp، مش مقارنة بالعقدة نفسها.
        val density = rule.activity.resources.displayMetrics.density
        val titleLimit = 44f * density
        val labelLimit = 26f * density
        assertTrue(
            "عنوان السورة مش سطر واحد على ${widthDp}dp: ارتفاع ${title.size.height}px > حد ${titleLimit.toInt()}px",
            title.size.height <= titleLimit,
        )
        assertTrue(
            "سطر المقاس مش سطر واحد على ${widthDp}dp: ارتفاع ${label.size.height}px > حد ${labelLimit.toInt()}px",
            label.size.height <= labelLimit,
        )
        for ((name, node) in listOf("العنوان" to title, "المقاس" to label)) {
            val right = node.positionInRoot.x + node.size.width
            assertTrue(
                "$name خارج الشاشة على ${widthDp}dp: يمين=$right عرض الشاشة=${screen.size.width}",
                right <= screen.size.width + 1f && node.positionInRoot.x >= -1f,
            )
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w360dp-h780dp-xxhdpi")
    fun headerIsSingleLineAt360() = assertSingleLineHeader(360)

    @Test
    @Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w390dp-h780dp-xxhdpi")
    fun headerIsSingleLineAt390() = assertSingleLineHeader(390)
}
