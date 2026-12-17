package site.nooreleman.app

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.font.FontWeight
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.data.PrayerPreferences
import site.nooreleman.app.prayer.Prayer
import site.nooreleman.app.prayer.PrayerCities
import site.nooreleman.app.prayer.PrayerLocation
import site.nooreleman.app.ui.prayer.PrayerRoute
import site.nooreleman.app.ui.prayer.PrayerFormat
import site.nooreleman.app.ui.prayer.PrayerScreen
import site.nooreleman.app.ui.prayer.PrayerUi
import site.nooreleman.app.ui.theme.NoorTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * اختبارات واجهة حقيقية لشاشة المواقيت على الـJVM (Robolectric)، بساعة ثابتة
 * عشان العدّاد ما يتغيّرش بين التشغيلات.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w411dp-h891dp-xxhdpi")
class PrayerScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val dammam = PrayerCities.byId("dammam")!!

    /** ١٣:٠٠ بتوقيت الدمام يوم ٢٠٢٦-١٢-١٥، فالصلاة القادمة العصر ١٤:٣٠. */
    private val noon = Instant.parse("2026-12-15T10:00:00Z")

    private fun renderScreen(instant: Instant = noon) {
        val state = PrayerUi.state(dammam, instant)
        rule.setContent {
            NoorTheme {
                PrayerScreen(state = state, selected = dammam, onSelectCity = {})
            }
        }
        rule.waitForIdle()
    }

    @Test
    fun showsTheSixPrayerRows() {
        renderScreen()
        Prayer.entries.forEach { prayer ->
            rule.onNodeWithTag("prayer-row-${prayer.name.lowercase()}").assertIsDisplayed()
        }
    }

    @Test
    fun showsTheNextPrayerWithItsTimeAndCountdown() {
        renderScreen()
        rule.onNodeWithTag("prayer-next-name").assertTextEquals("العصر")
        rule.onNodeWithTag("prayer-next-time").assertTextEquals("٢:٣٠ م")
        rule.onNodeWithTag("prayer-countdown").assertTextEquals("٠١:٣٠:٠٠")
        rule.onNodeWithTag("prayer-progress").assertIsDisplayed()
    }

    @Test
    fun showsTheCityTheHijriDateAndTheMethod() {
        renderScreen()
        rule.onNodeWithTag("prayer-city").assertTextEquals("الدمام")
        rule.onNodeWithTag("prayer-hijri").assertTextContains("رجب", substring = true)
        rule.onNodeWithTag("prayer-gregorian").assertTextEquals("١٥ ديسمبر ٢٠٢٦")
        rule.onNodeWithTag("prayer-method").assertTextContains("أم القرى", substring = true)
    }

    @Test
    fun afterIshaTheCountdownMovesToTomorrowFajr() {
        // ٢١:٠٠ بتوقيت الدمام، أي بعد العشاء.
        renderScreen(Instant.parse("2026-12-15T18:00:00Z"))
        rule.onNodeWithTag("prayer-next-name").assertTextEquals("الفجر")
        rule.onNodeWithTag("prayer-next-time").assertTextEquals("٤:٥٥ ص")
    }

    @Test
    fun pickingACitySavesItAndRedraws() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val preferences = PrayerPreferences.open(context)
        rule.setContent {
            NoorTheme {
                PrayerRoute(
                    preferences = preferences,
                    clock = { noon },
                    tickMillis = 0L,
                )
            }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("prayer-city").performClick()
        rule.onNodeWithTag("prayer-city-cairo").performClick()
        rule.waitForIdle()

        assertEquals("cairo", preferences.selectedCityId)
        rule.onNodeWithTag("prayer-city").assertTextEquals("القاهرة")
    }

    @Test
    fun unavailablePlaceSaysSoInsteadOfShowingNumbers() {
        val tromso = PrayerLocation("tromso", "ترومسو", 69.6492, 18.9553, ZoneId.of("Europe/Oslo"))
        rule.setContent {
            NoorTheme {
                PrayerScreen(state = PrayerUi.state(tromso, noon), selected = tromso, onSelectCity = {})
            }
        }
        rule.waitForIdle()
        rule.onNodeWithTag("prayer-unavailable").assertTextContains("تعذّر حساب المواقيت", substring = true)
    }

    @Test
    fun theDateLineShowsTheHijriDateInArabicDigits() {
        renderScreen()
        // نفس الساعة اللي بتغذّي الميلادي والعدّاد: الثلاثاء ١٥ ديسمبر ٢٠٢٦ = ٦ رجب ١٤٤٨.
        rule.onNodeWithTag("prayer-hijri").assertTextEquals("الثلاثاء · ٦ رجب ١٤٤٨")
        rule.onNodeWithTag("prayer-gregorian").assertTextEquals("١٥ ديسمبر ٢٠٢٦")
    }

    /**
     * السطر اللي بيقول إن الهجري تقويم أم القرى: موجود، نصه ثابت، وأصغر من
     * سطر التاريخ فعلًا (بالقياس على `TextLayoutResult` مش بالعين)، ومش عريض.
     */
    @Test
    fun theHijriLineSaysItFollowsTheUmmAlQuraCalendarInSmallerText() {
        renderScreen()
        rule.onNodeWithTag("prayer-hijri-source").assertTextEquals("حسب تقويم أم القرى")

        val hijri = textStyle("prayer-hijri")
        val note = textStyle("prayer-hijri-source")
        assertTrue(
            "خط السطر (${note.fontSize}) لازم يكون أصغر من خط الهجري (${hijri.fontSize})",
            note.fontSize.value < hijri.fontSize.value,
        )
        assertEquals(
            "السطر ده مش عنوان: وزن الخط عادي مش عريض",
            FontWeight.Normal,
            note.fontWeight,
        )
        // والسطر مش مطبوع لما مفيش تاريخ هجري أصلًا.
        assertEquals(12f, hijri.fontSize.value, 0.01f)
        assertEquals(11f, note.fontSize.value, 0.01f)
    }

    private fun textStyle(tag: String): androidx.compose.ui.text.TextStyle {
        val node = rule.onNodeWithTag(tag).fetchSemanticsNode()
        val results = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        node.config[androidx.compose.ui.semantics.SemanticsActions.GetTextLayoutResult]
            .action!!.invoke(results)
        return results.first().layoutInput.style
    }

    @Test
    fun sunriseHasNoPrayerDotAndIsNotStyledLikeAPrayer() {
        renderScreen()
        Prayer.entries.filter { it.isPrayer }.forEach { prayer ->
            rule.onNodeWithTag("prayer-dot-${prayer.name.lowercase()}").assertExists()
        }
        rule.onNodeWithTag("prayer-dot-sunrise").assertDoesNotExist()
    }

    @Test
    fun afterIshaAcrossADstChangeTheCardShowsTheClockOfThePrayersOwnDay() {
        val cairo = PrayerCities.byId("cairo")!!
        // ٢٠:٣٠ بتوقيت القاهرة يوم ٢٩ أبريل ٢٠٢٧: بعد العشاء، والصلاة الجاية فجر
        // ٣٠ أبريل — الليلة اللي بيبدأ فيها التوقيت الصيفي في مصر.
        val state = PrayerUi.state(cairo, Instant.parse("2027-04-29T18:30:00Z"))!!
        assertEquals(Prayer.Fajr, state.next!!.prayer)
        assertEquals(LocalDate.parse("2027-04-30"), state.nextDay!!.date)

        val expected = PrayerFormat.clock(state.nextDay!!.localTime(Prayer.Fajr, cairo.zone))
        val todayFajr = PrayerFormat.clock(state.day.localTime(Prayer.Fajr, cairo.zone))
        assertNotEquals("الاختبار مش هيقيس حاجة لو فجر بكرة بنفس ساعة فجر النهارده", todayFajr, expected)

        rule.setContent { NoorTheme { PrayerScreen(state = state, selected = cairo, onSelectCity = {}) } }
        rule.waitForIdle()
        rule.onNodeWithTag("prayer-next-time").assertTextEquals(expected)
    }

    @Test
    fun theRouteOpensPreferencesOnceAcrossRecompositionsAndKeepsTheChosenCity() {
        var opened = 0
        var bump by mutableStateOf(0)
        val context: Context = ApplicationProvider.getApplicationContext()
        PrayerPreferences.open(context).select(PrayerCities.byId("cairo")!!)

        rule.setContent {
            NoorTheme {
                // قراءة bump جوه الكومبوزبل بتخلي أي تغيير فيه يعيد تركيب PrayerRoute
                // — نفس اللي بيحصل كل ثانية في التشغيل الحقيقي.
                bump
                PrayerRoute(
                    clock = { noon },
                    tickMillis = 0L,
                    openPreferences = { ctx ->
                        opened += 1
                        PrayerPreferences.open(ctx)
                    },
                )
            }
        }
        rule.waitForIdle()
        repeat(5) {
            rule.runOnUiThread { bump += 1 }
            rule.waitForIdle()
        }

        assertEquals(1, opened)
        rule.onNodeWithTag("prayer-city").assertTextEquals("القاهرة")
    }
}
