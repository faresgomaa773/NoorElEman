package site.nooreleman.app

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import site.nooreleman.app.data.AdhkarCategory
import site.nooreleman.app.data.AdhkarProgress
import site.nooreleman.app.ui.adhkar.AdhkarScreen
import site.nooreleman.app.ui.duas.DuasScreen
import site.nooreleman.app.ui.favorites.FavoritesScreen
import site.nooreleman.app.ui.hadith.HadithScreen
import site.nooreleman.app.ui.home.HomeScreen
import site.nooreleman.app.ui.licenses.LicensesScreen
import site.nooreleman.app.ui.quran.ReadingScreen
import site.nooreleman.app.ui.quran.SurahIndexScreen
import site.nooreleman.app.ui.search.SearchScreen
import site.nooreleman.app.ui.theme.NoorTheme
import java.io.File

/**
 * لقطات كل شاشة على مقاس تليفون شائع (٣٩٠×٨٤٤dp، عربي RTL) لمراجعة العيوب
 * بالعين. الرسم حقيقي بـCompose (نفس الشاشة اللي بتشتغل على الجهاز)، بس
 * مش من إيموليتور — البيئة هنا مفيهاش جهاز.
 *
 * اللقطات بتتحفظ في `ci-results/shots390-*.png`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w390dp-h844dp-xxhdpi")
class UxShots390Test {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val city get() = site.nooreleman.app.prayer.PrayerCities.byId("makkah")!!

    @Test
    fun home() {
        shot("home") {
            HomeScreen(
                today = java.time.LocalDate.parse("2026-12-15"),
                now = java.time.Instant.parse("2026-12-15T10:07:42Z"),
                city = city,
            )
        }
    }

    @Test
    fun quranIndex() {
        shot("quran-index", waitForTag = "surah-1") {
            SurahIndexScreen(onOpenSurah = {}, onOpenAyah = { _, _ -> }, onOpenDownloads = {})
        }
    }

    @Test
    fun mushafFatiha() {
        shot("mushaf-fatiha", waitForTag = "ayah-1") { ReadingScreen(surahNumber = 1, onBack = {}) }
    }

    @Test
    fun mushafBaqara() {
        shot("mushaf-baqara", waitForTag = "ayah-1") { ReadingScreen(surahNumber = 2, onBack = {}) }
    }

    @Test
    fun mushafKahf() {
        shot("mushaf-kahf", waitForTag = "ayah-1") { ReadingScreen(surahNumber = 18, onBack = {}) }
    }

    @Test
    fun adhkarMorning() {
        shot("adhkar-morning") {
            AdhkarScreen(
                category = AdhkarCategory.Morning,
                progress = AdhkarProgress.open(rule.activity),
            )
        }
    }

    @Test
    fun duas() {
        shot("duas") { DuasScreen() }
    }

    @Test
    fun hadith() {
        shot("hadith") { HadithScreen() }
    }

    @Test
    fun search() {
        shot("search") { SearchScreen() }
    }

    @Test
    fun favorites() {
        shot("favorites") { FavoritesScreen() }
    }

    @Test
    fun licenses() {
        shot("licenses") { LicensesScreen() }
    }

    @Test
    fun bottomBar() {
        shot("bottom-bar") {
            site.nooreleman.app.ui.navigation.NoorBottomBar(
                current = site.nooreleman.app.ui.navigation.NoorDestination.Home,
                onSelect = {},
            )
        }
    }

    private fun shot(
        fileName: String,
        waitForTag: String? = null,
        content: @Composable () -> Unit,
    ) {
        rule.setContent {
            NoorTheme {
                Surface(modifier = Modifier.fillMaxSize()) { content() }
            }
        }
        rule.waitForIdle()
        if (waitForTag != null) {
            // الشاشات اللي بتقرا من قاعدة البيانات لازم نستنى المحتوى فعلًا؛
            // من غير كده اللقطة بتطلع في حالة «ينفتح السورة…» وتبقى كذبة.
            rule.waitUntil(timeoutMillis = 20_000) {
                rule.onAllNodes(androidx.compose.ui.test.hasTestTag(waitForTag))
                    .fetchSemanticsNodes().isNotEmpty()
            }
            rule.waitForIdle()
        }
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val outDir = File("../../ci-results").absoluteFile.apply { mkdirs() }
        require(outDir.name == "ci-results" && outDir.isDirectory) { "مسار اللقطات غلط: $outDir" }
        File(outDir, "shots390-$fileName.png").outputStream().use { stream ->
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, stream)
        }
    }
}
