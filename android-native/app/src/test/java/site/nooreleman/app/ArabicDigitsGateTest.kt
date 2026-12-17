package site.nooreleman.app

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import site.nooreleman.app.data.AdhkarCategory
import site.nooreleman.app.data.AdhkarProgress
import site.nooreleman.app.prayer.PrayerCities
import site.nooreleman.app.ui.adhkar.AdhkarScreen
import site.nooreleman.app.ui.downloads.DownloadsScreen
import site.nooreleman.app.ui.duas.DuasScreen
import site.nooreleman.app.ui.favorites.FavoritesScreen
import site.nooreleman.app.ui.hadith.HadithScreen
import site.nooreleman.app.ui.licenses.LicensesScreen
import site.nooreleman.app.ui.navigation.NoorBottomBar
import site.nooreleman.app.ui.navigation.NoorDestination
import site.nooreleman.app.ui.prayer.PrayerScreen
import site.nooreleman.app.ui.prayer.PrayerUi
import site.nooreleman.app.ui.quran.ReadingScreen
import site.nooreleman.app.ui.quran.SurahIndexScreen
import site.nooreleman.app.ui.search.SearchScreen
import site.nooreleman.app.ui.theme.NoorTheme

/**
 * بوابة الأرقام: مفيش رقم لاتيني (0-9) في أي نص واجهة على أي شاشة.
 *
 * القياس من شجرة الـsemantics بعد ما المحتوى يترسم فعلًا، مش من الكود —
 * فبيغطي الأرقام اللي بتتكوّن وقت العرض (عدد الآيات، أرقام السور، العدّادات).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w390dp-h844dp-xxhdpi")
class ArabicDigitsGateTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val makkah get() = PrayerCities.byId("makkah")!!
    private val now = java.time.Instant.parse("2026-12-15T10:07:42Z")

    private fun unusedScreens(): List<Pair<String, @Composable () -> Unit>> = listOf(
        "quran-index" to { SurahIndexScreen(onOpenSurah = {}, onOpenAyah = { _, _ -> }, onOpenDownloads = {}) },
        "mushaf" to { ReadingScreen(surahNumber = 1, onBack = {}) },
        "adhkar" to { AdhkarScreen(category = AdhkarCategory.Morning, progress = AdhkarProgress.open(rule.activity)) },
        "duas" to { DuasScreen() },
        "hadith" to { HadithScreen() },
        "search" to { SearchScreen() },
        "favorites" to { FavoritesScreen() },
        "licenses" to { LicensesScreen() },
        "prayer" to { PrayerScreen(state = PrayerUi.state(makkah, now), selected = makkah, onSelectCity = {}) },
        "downloads" to { DownloadsScreen(onBack = {}) },
        "bottom-bar" to { NoorBottomBar(current = NoorDestination.Home, onSelect = {}) },
    )

    @Test fun quranIndex() = assertNoDigits("quran-index") { SurahIndexScreen(onOpenSurah = {}, onOpenAyah = { _, _ -> }, onOpenDownloads = {}) }
    @Test fun mushaf() = assertNoDigits("mushaf") { ReadingScreen(surahNumber = 1, onBack = {}) }
    @Test fun adhkar() = assertNoDigits("adhkar") { AdhkarScreen(category = AdhkarCategory.Morning, progress = AdhkarProgress.open(rule.activity)) }
    @Test fun duas() = assertNoDigits("duas") { DuasScreen() }
    @Test fun hadith() = assertNoDigits("hadith") { HadithScreen() }
    @Test fun search() = assertNoDigits("search") { SearchScreen() }
    @Test fun favorites() = assertNoDigits("favorites") { FavoritesScreen() }
    //
    // تراخيص: أسماء التراخيص ومعرّفاتها ونصوص الحقوق نصوص قانونية بتتكتب زي ما هي
    // (CC BY 3.0، OFL-1.1، سنة الحقوق، روابط المستودعات). فالبوابة بتستثني كروت
    // الترخيص بس، وبتفضل صارمة على أي حاجة تانية في الشاشة (العنوان، الأزرار).
    @Test fun licenceIdentifiersStayLatinButUiTextDoesNot() =
        assertNoDigits("licenses", exemptTagPrefixes = listOf("license-")) { LicensesScreen() }
    @Test fun prayer() = assertNoDigits("prayer") { PrayerScreen(state = PrayerUi.state(makkah, now), selected = makkah, onSelectCity = {}) }
    @Test fun downloads() = assertNoDigits("downloads") { DownloadsScreen(onBack = {}) }
    @Test fun bottomBar() = assertNoDigits("bottom-bar") { NoorBottomBar(current = NoorDestination.Home, onSelect = {}) }

    /** الشاشة بتترسم فعلًا، وبعدها بنقرا كل نصوصها وندوّر على [0-9]. */
    private fun assertNoDigits(
        name: String,
        exemptTagPrefixes: List<String> = emptyList(),
        content: @Composable () -> Unit,
    ) {
        rule.setContent {
            NoorTheme { Surface(modifier = Modifier.fillMaxSize()) { content() } }
        }
        rule.waitForIdle()
        runCatching {
            rule.waitUntil(timeoutMillis = 15_000) {
                countTexts(rule.onRoot(useUnmergedTree = true).fetchSemanticsNode()) > 0
            }
        }
        rule.waitForIdle()
        val offenders = mutableListOf<String>()
        var exemptWithDigits = 0
        fun walk(node: SemanticsNode, exempt: Boolean) {
            val tag = node.config.getOrNull(SemanticsProperties.TestTag)
            val inside = exempt || (tag != null && exemptTagPrefixes.any { tag.startsWith(it) })
            val texts = node.config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text }
            if (texts != null && texts.any { it in '0'..'9' }) {
                if (inside) exemptWithDigits++ else offenders += "«${texts.take(70)}»"
            }
            node.children.forEach { walk(it, inside) }
        }
        walk(rule.onRoot(useUnmergedTree = true).fetchSemanticsNode(), exempt = false)
        assertTrue("$name فيها أرقام لاتينية: ${offenders.take(8)}", offenders.isEmpty())
        if (exemptTagPrefixes.isNotEmpty()) {
            // الاستثناء مش لازم يكون فاضي: لو مفيش نص لاتيني جوه الكروت يبقى إحنا
            // بنستثني منطقة غلط أو الاستثناء بقى بلا معنى.
            assertTrue(
                "$name: الاستثناء ${exemptTagPrefixes} مش لاقي أي نص فيه أرقام لاتينية",
                exemptWithDigits > 0,
            )
        }
    }

    private fun countTexts(node: SemanticsNode): Int =
        (if (node.config.getOrNull(SemanticsProperties.Text)?.any { it.text.isNotBlank() } == true) 1 else 0) +
            node.children.sumOf { countTexts(it) }
}
