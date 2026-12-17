package site.nooreleman.app

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.data.SettingsPreferences
import site.nooreleman.app.prayer.CalculationMethodId
import site.nooreleman.app.prayer.CalculationMethods
import site.nooreleman.app.prayer.Prayer
import site.nooreleman.app.prayer.PrayerCities
import site.nooreleman.app.ui.prayer.PrayerUi
import java.time.Duration
import java.time.Instant

/**
 * الطريقة والإزاحة: تخزين حقيقي + تطبيق فعلي على المواقيت المعروضة
 * والعدّاد.
 *
 * الأرقام المرجعية للطرق نفسها متحققة من مكتبة adhan-js في
 * [PrayerMethodsTest]؛ هنا بنتحقق من السلوك: الإزاحة بتزيد كل وقت بعدد
 * الدقايق بالظبط، والتخزين بيرجّع اللي اتحفظ وبيمنع القيم بره المدى.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PrayerSettingsTest {

    private val riyadh = PrayerCities.all.first { it.id == "riyadh" }
    private val noon = Instant.parse("2026-12-15T10:00:00Z")

    @Test
    fun theOffsetMovesEveryDisplayedTimeByExactlyThatManyMinutes() {
        val base = PrayerUi.state(riyadh, noon)!!
        for (offset in listOf(-5, -1, 1, 7, 15)) {
            val shifted = PrayerUi.state(riyadh, noon, adhanOffsetMinutes = offset)!!
            Prayer.entries.forEach { prayer ->
                val delta = Duration.between(base.day[prayer], shifted.day[prayer]).toMinutes()
                assertEquals("إزاحة $offset دقيقة على $prayer", offset.toLong(), delta)
            }
        }
    }

    @Test
    fun theCountdownFollowsTheShiftedTime() {
        // لو الإزاحة ما اتطبقتش على العدّاد، العدّاد هيعدّ لوقت مش اللي في
        // الجدول. الفرق لازم يساوي الإزاحة بالظبط.
        val base = PrayerUi.state(riyadh, noon)!!
        val shifted = PrayerUi.state(riyadh, noon, adhanOffsetMinutes = 10)!!
        val baseNext = base.next ?: error("مفيش صلاة قادمة")
        val shiftedNext = shifted.next ?: error("مفيش صلاة قادمة")
        assertEquals(baseNext.prayer, shiftedNext.prayer)
        assertEquals(
            "الصلاة القادمة لازم تكون متأخرة ١٠ دقايق",
            10L,
            Duration.between(baseNext.at, shiftedNext.at).toMinutes(),
        )
    }

    @Test
    fun choosingAMethodChangesTheTimesItIsSupposedToChange() {
        val umm = PrayerUi.state(riyadh, noon, CalculationMethods.byId(CalculationMethodId.UmmAlQura))!!
        val isna = PrayerUi.state(riyadh, noon, CalculationMethods.byId(CalculationMethodId.NorthAmerica))!!
        // فجر ISNA (١٥°) بعد فجر أم القرى (١٨٫٥°)، وعشاء ISNA (١٥°) قبل
        // عشاء أم القرى (٩٠ دقيقة بعد المغرب).
        assertTrue("فجر ISNA المفروض يكون بعد أم القرى", isna.day[Prayer.Fajr].isAfter(umm.day[Prayer.Fajr]))
        assertTrue("عشاء ISNA المفروض يكون قبل أم القرى", isna.day[Prayer.Isha].isBefore(umm.day[Prayer.Isha]))
        // المغرب والفجر الاتنين مش بيتأثرو بالطريقة.
        assertEquals(umm.day[Prayer.Maghrib], isna.day[Prayer.Maghrib])
    }

    @Test
    fun theStoredMethodAndOffsetRoundTripAndClamp() {
        val prefs = SettingsPreferences.open(ApplicationProvider.getApplicationContext())
        prefs.calculationMethod = CalculationMethodId.UmmAlQura
        prefs.adhanOffsetMinutes = 0
        assertEquals(CalculationMethodId.UmmAlQura, prefs.calculationMethod)
        assertEquals(0, prefs.adhanOffsetMinutes)

        prefs.calculationMethod = CalculationMethodId.Egyptian
        prefs.adhanOffsetMinutes = 7
        assertEquals(CalculationMethodId.Egyptian, prefs.calculationMethod)
        assertEquals(7, prefs.adhanOffsetMinutes)

        // بره المدى بيرجع للحد، مش بيتحفظ زي ما هو.
        prefs.adhanOffsetMinutes = 999
        assertEquals(SettingsPreferences.MAX_OFFSET, prefs.adhanOffsetMinutes)
        prefs.adhanOffsetMinutes = -999
        assertEquals(SettingsPreferences.MIN_OFFSET, prefs.adhanOffsetMinutes)

        // قيمة محفوظة مش معروفة (نسخة قديمة) بترجع للافتراضي.
        ApplicationProvider.getApplicationContext<android.content.Context>()
            .getSharedPreferences("settings", android.content.Context.MODE_PRIVATE)
            .edit().putString("calculation_method", "طريقة_قديمة").commit()
        assertEquals(CalculationMethodId.UmmAlQura, prefs.calculationMethod)
    }

    @Test
    fun theDefaultIsUmmAlQuraWithoutOffset() {
        ApplicationProvider.getApplicationContext<android.content.Context>()
            .getSharedPreferences("settings", android.content.Context.MODE_PRIVATE).edit().clear().commit()
        val prefs = SettingsPreferences.open(ApplicationProvider.getApplicationContext())
        assertEquals(CalculationMethodId.UmmAlQura, prefs.calculationMethod)
        assertEquals(0, prefs.adhanOffsetMinutes)
        assertNotEquals(CalculationMethodId.Egyptian, prefs.calculationMethod)
    }
}
