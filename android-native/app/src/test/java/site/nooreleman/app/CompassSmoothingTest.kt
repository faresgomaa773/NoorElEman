package site.nooreleman.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import site.nooreleman.app.prayer.PrayerCities
import site.nooreleman.app.prayer.Qibla
import site.nooreleman.app.qibla.CompassSmoother
import site.nooreleman.app.qibla.QiblaDial
import kotlin.math.abs

/**
 * تنعيم البوصلة وهندسة الواجهة المدرّجة — بأرقام.
 *
 * التنعيم: بنغذّي سلسلة زوايا مهزوزة (٢٠٠° ± ٦°) وبنقيس أقصى قفزة بين قراءتين
 * متتاليتين في الداخل والخارج. لو التنعيم اتشال، القفزة في الخرج تبقى زي
 * الداخل (١٢°)؛ ومع التنعيم بتقل لأقل من نصها.
 */
class CompassSmoothingTest {

    private fun noisySeries(): List<Float> =
        (0 until 60).map { i -> 200f + if (i % 2 == 0) 6f else -6f }

    private fun maxStep(values: List<Float>): Float =
        values.zipWithNext().maxOf { (a, b) -> abs(Qibla.turn(a, b.toDouble())) }

    @Test
    fun smoothingCutsTheJitterByMoreThanHalf() {
        val input = noisySeries()
        val smoother = CompassSmoother(alpha = CompassSmoother.DEFAULT_ALPHA)
        val output = input.map { smoother.push(it) }

        val inputStep = maxStep(input)
        val outputStep = maxStep(output)
        println("أقصى قفزة: الداخل=$inputStep° الخارج=$outputStep°")
        assertEquals("ذبذبة الداخل ١٢°", 12f, inputStep, 0.01f)
        assertTrue(
            "الخرج لازم يبقى أهدى من نص الداخل: $outputStep مقابل $inputStep",
            outputStep < inputStep / 2f,
        )
        // وفي الآخر بيستقر قريب من المتوسط (٢٠٠°).
        assertEquals(200f, output.last(), 2f)
    }

    @Test
    fun smoothingDoesNotSnapAcrossNorth() {
        val smoother = CompassSmoother(alpha = 0.5f)
        smoother.push(359f)
        val next = smoother.push(1f)
        // ٣٥٩ ← ١ قفزة ٢°، فالزاوية الناعمة لازم تفضل حوالين ٠/٣٦٠ مش ١٨٠.
        assertTrue("الانتقال عبر الشمال لازم يبقى قصير: $next", next < 5f || next > 355f)
    }

    @Test
    fun theKaabaMarkerSitsAtTheBearingOnTheDial() {
        val riyadh = PrayerCities.byId("riyadh")!!
        val bearing = Qibla.bearing(riyadh.latitude, riyadh.longitude)
        assertEquals("زاوية العلامة على الواجهة = زاوية القبلة", bearing.toFloat(), QiblaDial.markerAngle(bearing), 0.5f)
        // والواجهة بتلف عكس اتجاه الجهاز.
        assertEquals(-30f, QiblaDial.bezelRotation(30f), 0.001f)
    }

    @Test
    fun theMarkerScreenAngleIsTheTurnAndZeroWhenAligned() {
        val riyadh = PrayerCities.byId("riyadh")!!
        val bearing = Qibla.bearing(riyadh.latitude, riyadh.longitude)
        val screenAngle = QiblaDial.markerScreenAngle(bearing.toFloat(), bearing)
        assertEquals("على القبلة ⇒ الزاوية على الشاشة صفر", 0f, screenAngle, 0.5f)
        assertTrue(QiblaDial.isAligned(bearing.toFloat(), bearing))
        assertTrue(QiblaDial.isAligned((bearing + 2).toFloat(), bearing))
        assertTrue(!QiblaDial.isAligned((bearing + 5).toFloat(), bearing))
        // ولو الجهاز بيفرق ٤٠°، العلامة على الشاشة بتبقى ٤٠° في الاتجاه التاني.
        assertEquals(40f, QiblaDial.markerScreenAngle((bearing - 40).toFloat(), bearing), 0.5f)
    }

    @Test
    fun theDialHasFourWrittenCardinalsThatAreNotAmbiguous() {
        val labels = QiblaDial.CARDINALS.map { it.second }
        assertEquals(4, labels.size)
        assertTrue("لازم كلمات كاملة مش حروف: $labels", labels.all { it.length >= 3 })
        assertEquals("مفيش كلمتين متطابقتين", 4, labels.distinct().size)
        assertEquals(listOf(0, 90, 180, 270), QiblaDial.CARDINALS.map { it.first })
    }
}
