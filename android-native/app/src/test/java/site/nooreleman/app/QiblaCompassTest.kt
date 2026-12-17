package site.nooreleman.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import site.nooreleman.app.prayer.PrayerCities
import site.nooreleman.app.prayer.Qibla
import site.nooreleman.app.qibla.CompassReading
import site.nooreleman.app.qibla.CompassState
import site.nooreleman.app.ui.qibla.QiblaUi

/**
 * قرار الشاشة من قراءة البوصلة: سهم / «عايز معايرة» / «مفيش بوصلة».
 * القراءة مدخل (مش نتيجة محسوبة)، وزاوية القبلة بتتاخد من الحساب الحقيقي.
 */
class QiblaCompassTest {

    private val riyadh = PrayerCities.byId("riyadh")!!

    @Test
    fun aReliableReadingPointingAtTheQiblaSaysSo() {
        val bearing = Qibla.bearing(riyadh.latitude, riyadh.longitude)
        val state = QiblaUi.state(riyadh, CompassReading(bearing.toFloat(), CompassState.Reliable))
        assertTrue(state.aligned)
        assertEquals("أنت في اتجاه القبلة", state.status)
        assertEquals(0f, state.turnDegrees, 0.01f)
    }

    @Test
    fun aReliableReadingOffByFortyDegreesAsksTheUserToTurn() {
        val bearing = Qibla.bearing(riyadh.latitude, riyadh.longitude)
        val state = QiblaUi.state(riyadh, CompassReading((bearing - 40).toFloat(), CompassState.Reliable))
        assertFalse(state.aligned)
        assertEquals("لف التليفون لحد ما علامة الكعبة تبقى فوق", state.status)
        assertEquals(40f, state.turnDegrees, 0.05f)
    }

    @Test
    fun anUnreliableSensorShowsCalibrationInsteadOfAnArrow() {
        val bearing = Qibla.bearing(riyadh.latitude, riyadh.longitude)
        val state = QiblaUi.state(riyadh, CompassReading(bearing.toFloat(), CompassState.NeedsCalibration))
        assertFalse("قراءة غير موثوقة ما تتقبلش كاتجاه قبلة", state.aligned)
        assertTrue("لازم يقول عايز معايرة: ${state.status}", state.status.contains("معايرة"))
    }

    @Test
    fun noCompassShowsTheBearingInText() {
        val state = QiblaUi.state(riyadh, null)
        assertEquals(CompassState.Unavailable, state.compass)
        assertTrue(state.status.contains("مفيش بوصلة"))
        assertTrue(state.status.contains(state.bearingText))
        assertFalse(state.aligned)
    }

    @Test
    fun theBearingComesFromTheCityCoordinatesNotFromTheReading() {
        val cairo = PrayerCities.byId("cairo")!!
        val other = PrayerCities.all.first { it.id != cairo.id }
        val a = QiblaUi.state(cairo, CompassReading(0f))
        val b = QiblaUi.state(other, CompassReading(0f))
        assertEquals(Qibla.bearing(cairo.latitude, cairo.longitude), a.bearingDegrees, 0.0001)
        assertTrue("مدينتين مختلفتين مش نفس الزاوية", a.bearingDegrees != b.bearingDegrees)
    }
}
