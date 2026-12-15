package site.nooreleman.app

import android.app.Application
import android.content.pm.ApplicationInfo
import android.os.StrictMode
import site.nooreleman.app.adhan.AdhanScheduler
import java.time.Instant
import java.util.concurrent.atomic.AtomicInteger

/** عدّاد انتهاكات StrictMode في نسخ الـdebug، يقراه اختبار الـinstrumented. */
object StrictModeReport {
    private val count = AtomicInteger(0)
    val violations: Int get() = count.get()
    fun reset() = count.set(0)
    fun record() = count.incrementAndGet()
}

/**
 * StrictMode في debug بس: أي قراءة/كتابة قرص أو شبكة على الـmain thread بتتسجل.
 * في release مفيش أي تأثير.
 */
class NoorApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        // فتح التطبيق بيثبّت منبّه الصلاة الجاية — قبل أي بوابة debug، عشان
        // ده يحصل في نسخة المستخدم كمان.
        try {
            AdhanScheduler.scheduleNext(this, Instant.now())
        } catch (e: Exception) {
            // لو فشلت (مفيش أذونات لسه مثلًا) هتتحاول تاني من الشاشة أو بعد المنبّه الجاي.
        }

        val debuggable = applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        if (!debuggable) return

        StrictMode.setThreadPolicy(
            StrictMode.ThreadPolicy.Builder()
                .detectDiskReads()
                .detectDiskWrites()
                .detectNetwork()
                .penaltyLog()
                .build(),
        )
        StrictMode.setVmPolicy(
            StrictMode.VmPolicy.Builder()
                .detectLeakedClosableObjects()
                .detectActivityLeaks()
                .penaltyLog()
                .build(),
        )
    }
}
