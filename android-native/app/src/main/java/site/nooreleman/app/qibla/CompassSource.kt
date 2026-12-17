package site.nooreleman.app.qibla

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager

/** حالة البوصلة زي ما المستخدم لازم يشوفها. */
enum class CompassState {
    /** قراءة موثوقة: ينفع نلف السهم. */
    Reliable,

    /** الحساس بيقول إنه مش معاير: بنقول للمستخدم يعاير، مش بنلف سهم غلط. */
    NeedsCalibration,

    /** مفيش حساس اتجاه في الجهاز (أو مفيش SensorManager). */
    Unavailable,
}

/** قراءة واحدة: اتجاه الجهاز من الشمال الحقيقي + حالة البوصلة. */
data class CompassReading(
    val azimuthDegrees: Float,
    val state: CompassState = CompassState.Reliable,
)

/**
 * مصدر قراءات البوصلة. الواجهة دي هي الحد اللي بيسمح بالاختبار: الحساس
 * الحقيقي مش موجود في اختبارات الـJVM، فالاختبار بيدي قراءة مزيفة ويتحقق من
 * القرار (سهم / «عايز معايرة» / «مفيش بوصلة») مش من قراءة الحساس.
 */
interface CompassSource {
    /** يبدأ الاستماع، وبيرجع دالة توقّف. */
    fun start(onReading: (CompassReading) -> Unit): () -> Unit
}

/**
 * البوصلة بمكتبة أندرويد نفسها: `SensorManager` مع `TYPE_ROTATION_VECTOR`،
 * و`remapCoordinateSystem` عشان التليفون ماسكه في إيده مش محطوط على طربيزة.
 *
 * `SENSOR_STATUS_UNRELIABLE` و`SENSOR_STATUS_NO_CONTACT` بيبقوا
 * `NeedsCalibration` — الواجهة بتقول «عايز معايرة» بدل ما تعرض سهم غلط.
 * `ACCURACY_LOW` بيفضل موثوق (تليفونات كتير بتبلّغ LOW وهي شغالة).
 */
class SensorCompassSource(private val context: Context) : CompassSource {

    override fun start(onReading: (CompassReading) -> Unit): () -> Unit {
        val manager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = manager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (manager == null || sensor == null) {
            onReading(CompassReading(azimuthDegrees = 0f, state = CompassState.Unavailable))
            return {}
        }

        val rotationMatrix = FloatArray(9)
        val remapped = FloatArray(9)
        val orientation = FloatArray(3)
        var state = CompassState.Reliable

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                // التليفون ممسوك طولي: X بيفضل زي ما هو وZ بياخد مكان Y.
                SensorManager.remapCoordinateSystem(
                    rotationMatrix,
                    SensorManager.AXIS_X,
                    SensorManager.AXIS_Z,
                    remapped,
                )
                SensorManager.getOrientation(remapped, orientation)
                val azimuth = ((Math.toDegrees(orientation[0].toDouble()) + 360.0) % 360.0).toFloat()
                onReading(CompassReading(azimuthDegrees = azimuth, state = state))
            }

            override fun onAccuracyChanged(sensor: Sensor, newAccuracy: Int) {
                state = when (newAccuracy) {
                    SensorManager.SENSOR_STATUS_UNRELIABLE,
                    SensorManager.SENSOR_STATUS_NO_CONTACT,
                    -> CompassState.NeedsCalibration

                    else -> CompassState.Reliable
                }
            }
        }
        manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        return { manager.unregisterListener(listener) }
    }
}
