package site.nooreleman.app.prayer

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * اتجاه القبلة: زاوية الكعبة من الشمال الحقيقي، ولف السهم.
 *
 * كله حساب نيّ على إحداثيات، مش على أي حساس: الحساس بيدي اتجاه الجهاز بس،
 * والفرق بينه وبين الزاوية دي هو اللي بيلف السهم. عشان كده الاتنين بيتختبروا
 * بأرقام (الرياض ٢٤٣٫٨° · القاهرة ١٣٦٫١° · لندن ١١٩٫٠°).
 *
 * الصيغة: initial great-circle bearing من النقطة لموقع الكعبة.
 * للمقارنة: OneQibla — London 119.0° · New York 58.5° من الشمال الحقيقي.
 */
object Qibla {

    /** موقع الكعبة. */
    const val KAABA_LATITUDE = 21.4224779
    const val KAABA_LONGITUDE = 39.8251832

    /** أقل من كده يعني المستخدم في اتجاه القبلة. */
    const val ALIGN_TOLERANCE_DEGREES = 3.0

    /** الزاوية من الشمال الحقيقي لموقع الكعبة، في المدى [0, 360). */
    fun bearing(latitude: Double, longitude: Double): Double {
        val phi1 = Math.toRadians(latitude)
        val phi2 = Math.toRadians(KAABA_LATITUDE)
        val deltaLambda = Math.toRadians(KAABA_LONGITUDE - longitude)
        val y = sin(deltaLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaLambda)
        return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
    }

    /**
     * الفرق اللي السهم بيلف بيه: أقصر طريق بين اتجاه الجهاز وزاوية القبلة،
     * في المدى (−180, 180]. موجب = مع عقارب الساعة.
     */
    fun turn(azimuthDegrees: Float, bearingDegrees: Double): Float {
        var delta = (bearingDegrees - azimuthDegrees) % 360.0
        if (delta > 180.0) delta -= 360.0
        if (delta <= -180.0) delta += 360.0
        return delta.toFloat()
    }

    /** هل الجهاز في اتجاه القبلة؟ */
    fun isAligned(
        azimuthDegrees: Float,
        bearingDegrees: Double,
        tolerance: Double = ALIGN_TOLERANCE_DEGREES,
    ): Boolean = abs(turn(azimuthDegrees, bearingDegrees)) <= tolerance
}
