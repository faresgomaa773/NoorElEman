package site.nooreleman.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import site.nooreleman.app.prayer.Qibla

/**
 * زاوية القبلة بالحساب: great-circle initial bearing من إحداثيات المدينة
 * لموقع الكعبة.
 *
 * المصدر للمقارنة: OneQibla (https://oneqibla.org/qibla-direction/) —
 * London 119.0° · New York 58.5° من الشمال الحقيقي. والباقي القيم المعروفة:
 * الرياض ٢٤٣٫٨ · القاهرة ١٣٦٫١ · الدمام ٢٤٤٫١.
 */
class QiblaBearingTest {

    private fun assertBearing(name: String, lat: Double, lon: Double, expected: Double) {
        val actual = Qibla.bearing(lat, lon)
        assertEquals("$name: $actual مقابل $expected", expected, actual, 0.1)
        assertTrue("$name لازم تبقى في [0,360)", actual >= 0.0 && actual < 360.0)
    }

    @Test
    fun riyadhIsAbout243Point8() = assertBearing("الرياض", 24.7136, 46.6753, 243.8)

    @Test
    fun cairoIsAbout136Point1() = assertBearing("القاهرة", 30.0444, 31.2357, 136.1)

    @Test
    fun londonIs119MatchingOneQibla() = assertBearing("لندن", 51.5074, -0.1278, 119.0)

    @Test
    fun newYorkIs58Point5MatchingOneQibla() = assertBearing("نيويورك", 40.7128, -74.0060, 58.5)

    @Test
    fun dammamIsAbout244Point1() = assertBearing("الدمام", 26.4207, 50.0888, 244.1)

    @Test
    fun theTurnIsTheShortestWayAround() {
        assertEquals(-20f, Qibla.turn(10f, 350.0), 0.01f)
        assertEquals(20f, Qibla.turn(350f, 10.0), 0.01f)
        assertEquals(180f, Qibla.turn(0f, 180.0), 0.01f)
        assertEquals(180f, Qibla.turn(180f, 0.0), 0.01f)
        assertEquals(0f, Qibla.turn(243.8f, 243.8), 0.01f)
        assertTrue(Qibla.turn(10f, 350.0) < 0f)
    }

    @Test
    fun alignedOnlyInsideTheTolerance() {
        assertTrue(Qibla.isAligned(243.8f, 243.8))
        assertTrue(Qibla.isAligned(246f, 243.8))
        assertFalse(Qibla.isAligned(250f, 243.8))
    }
}
