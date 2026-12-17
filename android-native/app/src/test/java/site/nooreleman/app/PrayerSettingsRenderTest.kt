package site.nooreleman.app

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import site.nooreleman.app.prayer.CalculationMethodId
import site.nooreleman.app.prayer.CalculationMethods
import site.nooreleman.app.prayer.Prayer
import site.nooreleman.app.prayer.PrayerCities
import site.nooreleman.app.ui.prayer.PrayerScreen
import site.nooreleman.app.ui.prayer.PrayerUi
import site.nooreleman.app.ui.theme.NoorTheme
import java.io.File
import java.time.Instant

/**
 * إعدادات الحساب جوّه شاشة المواقيت: الضغط على «طريقة الحساب» بيلف على
 * الطرق، و«−/+» بيغيّروا الإزاحة، والمواقيت المعروضة بتتغيّر معاهم.
 *
 * اللقطة بتتراجع في جوب الـbuild: الطريقة المختارة، الإزاحة، والمواقيت
 * بعد التطبيق.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w411dp-h891dp-xxhdpi")
class PrayerSettingsRenderTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val riyadh = PrayerCities.all.first { it.id == "riyadh" }
    private val noon = Instant.parse("2026-12-15T10:00:00Z")

    private fun renderWithLiveState(): Triple<() -> CalculationMethodId, () -> Int, () -> List<String>> {
        var method by mutableStateOf(CalculationMethodId.UmmAlQura)
        var offset by mutableIntStateOf(0)
        rule.setContent {
            NoorTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    PrayerScreen(
                        state = PrayerUi.state(
                            location = riyadh,
                            now = noon,
                            params = CalculationMethods.byId(method),
                            adhanOffsetMinutes = offset,
                        ),
                        selected = riyadh,
                        onSelectCity = {},
                        method = method,
                        onMethodChange = { method = it },
                        offsetMinutes = offset,
                        onOffsetChange = { offset = it },
                    )
                }
            }
        }
        rule.waitForIdle()
        return Triple({ method }, { offset }, { Prayer.entries.map { p ->
            site.nooreleman.app.ui.prayer.PrayerFormat.clock(
                PrayerUi.state(riyadh, noon, CalculationMethods.byId(method), offset)!!.day.localTime(p, riyadh.zone),
            )
        } })
    }

    @Test
    fun theMethodRowCyclesThroughEveryMethodAndChangesTheTimes() {
        val (method, _, times) = renderWithLiveState()
        rule.onNodeWithTag("prayer-method").performScrollTo()
        rule.onNodeWithTag("prayer-method-value", useUnmergedTree = true).assertTextEquals("أم القرى")
        val ummAlQuraTimes = times()

        rule.onNodeWithTag("prayer-method").performClick()
        rule.waitForIdle()
        assertEquals(CalculationMethodId.MuslimWorldLeague, method())
        rule.onNodeWithTag("prayer-method-value", useUnmergedTree = true)
            .assertTextEquals(CalculationMethodId.MuslimWorldLeague.label)
        val mwlTimes = times()
        // الفجر بيتغيّر مع الطريقة (زاوية ١٨٫٥ ← ١٨)، والمغرب لأ.
        assertEquals("المغرب مش بيتأثر بالطريقة", ummAlQuraTimes[Prayer.Maghrib.ordinal], mwlTimes[Prayer.Maghrib.ordinal])
        assertTrueDifferent(ummAlQuraTimes[Prayer.Fajr.ordinal], mwlTimes[Prayer.Fajr.ordinal])
        capture("prayer-settings.png")
    }

    @Test
    fun theOffsetButtonsMoveTheDisplayedTimesAndStopAtTheLimits() {
        val (_, offset, times) = renderWithLiveState()
        rule.onNodeWithTag("prayer-offset-value").performScrollTo()
        rule.onNodeWithTag("prayer-offset-value").assertTextEquals("بدون إزاحة")
        val before = times()

        rule.onNodeWithTag("prayer-offset-up").performClick()
        rule.waitForIdle()
        assertEquals(1, offset())
        rule.onNodeWithTag("prayer-offset-value").assertTextEquals("١ دقيقة بعد الوقت")
        val after = times()
        assertTrueDifferent(before[Prayer.Dhuhr.ordinal], after[Prayer.Dhuhr.ordinal])

        // الحد الأعلى: ١٥ دقيقة، والزرار بيتقفل بعده.
        repeat(14) {
            rule.onNodeWithTag("prayer-offset-up").performClick()
            rule.waitForIdle()
        }
        assertEquals(15, offset())
        rule.onNodeWithTag("prayer-offset-up").performClick()
        rule.waitForIdle()
        assertEquals("الزرار لازم يقف عند الحد", 15, offset())
    }

    @Test
    fun theOffsetCanGoBackwardsWithinItsLimit() {
        val (_, offset, _) = renderWithLiveState()
        rule.onNodeWithTag("prayer-offset-down").performScrollTo()
        repeat(5) {
            rule.onNodeWithTag("prayer-offset-down").performClick()
            rule.waitForIdle()
        }
        assertEquals(-5, offset())
        rule.onNodeWithTag("prayer-offset-value").assertTextEquals("٥ دقيقة قبل الوقت")
        rule.onNodeWithTag("prayer-offset-down").performClick()
        rule.waitForIdle()
        assertEquals("الحد الأدنى −٥", -5, offset())
    }

    private fun assertTrueDifferent(a: String, b: String) {
        org.junit.Assert.assertNotEquals("القيمتين متساويتين: $a", a, b)
    }

    private fun capture(fileName: String) {
        val bitmap: Bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        val outDir = File("../../ci-results").absoluteFile.apply { mkdirs() }
        require(outDir.name == "ci-results" && outDir.isDirectory) { "مسار اللقطات غلط: $outDir" }
        File(outDir, fileName).outputStream().use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
    }
}
