package site.nooreleman.app.adhan

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import site.nooreleman.app.prayer.Prayer
import java.time.Instant

/**
 * مستقبل المنبّه: بيشتغل في ميعاد الصلاة، بيشغّل خدمة الأذان، وبيثبّت منبّه
 * الصلاة اللي بعدها.
 *
 * إعادة الجدولة هنا (مش في الخدمة) عشان تحصل حتى لو الصوت فشل أو المستخدم
 * وقفه بسرعة: ميعاد الصلاة الجاي مش مرتبط بنجاح اللي قبله.
 */
class AdhanAlarmReceiver : BroadcastReceiver() {

    private companion object {
        const val TAG = "AdhanAlarm"
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != AdhanAlarms.ACTION_FIRE) return
        val prayer = intent.getStringExtra(AdhanAlarms.EXTRA_PRAYER)
            ?.let { name -> Prayer.entries.firstOrNull { it.name == name } }

        if (prayer != null && prayer.isPrayer) {
            try {
                AdhanPlaybackService.start(context, prayer)
            } catch (e: Exception) {
                Log.w(TAG, "تعذّر تشغيل خدمة الأذان", e)
            }
        }
        try {
            AdhanScheduler.scheduleNext(context, Instant.now())
        } catch (e: Exception) {
            Log.w(TAG, "تعذّرت جدولة منبّه الصلاة الجاية", e)
        }
    }
}
