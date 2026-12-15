package site.nooreleman.app.adhan

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import java.time.Instant

/**
 * بعد ريستارت الجهاز أو تحديث التطبيق، كل المنبّهات اللي في النظام بتضيع.
 * المستقبل ده بيثبّت منبّه الصلاة الجاية من جديد، من غير ما يحتاج المستخدم
 * يفتح التطبيق.
 */
class AdhanBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            return
        }
        try {
            AdhanScheduler.scheduleNext(context, Instant.now())
        } catch (e: Exception) {
            Log.w("AdhanBoot", "تعذّرت إعادة جدولة منبّه الصلاة بعد الإقلاع", e)
        }
    }
}
