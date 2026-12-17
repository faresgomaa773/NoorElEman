package site.nooreleman.app.qibla

import site.nooreleman.app.prayer.Qibla
import kotlin.math.abs

/**
 * تنعيم زاوية البوصلة.
 *
 * قراءة الحساس بترجف، ولو حرّكنا الواجهة بالقراءة الخام الشكل بيبقى رخيص.
 * المرشّح هنا أسّي على **أقصر فرق** مش على الرقم نفسه: ٣٥٩° ← ١° فرقها ٢° مش
 * ٣٥٨°، فالبوصلة بتلف خطوة صغيرة بدل لفة كاملة.
 */
class CompassSmoother(private val alpha: Float = DEFAULT_ALPHA) {

    private var smoothed: Float? = null

    /** الزاوية الناعمة بعد إدخال قراءة جديدة. */
    fun push(azimuthDegrees: Float): Float {
        val current = smoothed
        val next = if (current == null) {
            normalize(azimuthDegrees)
        } else {
            normalize(current + alpha * Qibla.turn(current, azimuthDegrees.toDouble()))
        }
        smoothed = next
        return next
    }

    fun reset() {
        smoothed = null
    }

    companion object {
        /** ٠٫٢ ≈ استجابة سريعة مع تنعيم واضح. */
        const val DEFAULT_ALPHA = 0.2f

        fun normalize(degrees: Float): Float = ((degrees % 360f) + 360f) % 360f
    }
}

/**
 * هندسة الواجهة المدرّجة.
 *
 * الفكرة: الواجهة (العلامات والاتجاهات) بتلف **مع** اتجاه الجهاز، وعلامة
 * الكعبة مرسومة على الواجهة عند زاوية القبلة. يعني زاوية الكعبة على الشاشة =
 * زاوية القبلة − اتجاه الجهاز = `Qibla.turn`. لما المستخدم يلف التليفون لحد
 * ما العلامة تيجي فوق، يبقى هو على القبلة.
 */
object QiblaDial {

    /** العلامات كل ٣٠°، والطويلة/المكتوبة كل ٩٠°. */
    const val TICK_STEP_DEGREES = 30
    const val MAJOR_STEP_DEGREES = 90

    /**
     * الاتجاهات الأصلية بالكلمات الكاملة مش بالحروف: «شمال» و«شرق» بيبدأوا
     * بنفس الحرف «ش»، فالحرف الواحد على حلقة صغيرة لبس مش معلومة.
     */
    val CARDINALS = listOf(
        0 to "شمال",
        90 to "شرق",
        180 to "جنوب",
        270 to "غرب",
    )

    /** زاوية علامة الكعبة على الواجهة = زاوية القبلة نفسها. */
    fun markerAngle(bearingDegrees: Double): Float = CompassSmoother.normalize(bearingDegrees.toFloat())

    /** زاوية دوران الواجهة = عكس اتجاه الجهاز. */
    fun bezelRotation(azimuthDegrees: Float): Float = -azimuthDegrees

    /** زاوية علامة الكعبة على الشاشة (٠ = فوق). */
    fun markerScreenAngle(azimuthDegrees: Float, bearingDegrees: Double): Float =
        Qibla.turn(azimuthDegrees, bearingDegrees)

    /** زاوية الاصطفاف: جوه ±٣° من القبلة. */
    fun isAligned(azimuthDegrees: Float, bearingDegrees: Double): Boolean =
        abs(markerScreenAngle(azimuthDegrees, bearingDegrees)) <= Qibla.ALIGN_TOLERANCE_DEGREES
}
