package site.nooreleman.app.adhan

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import site.nooreleman.app.MainActivity
import site.nooreleman.app.prayer.Prayer
import site.nooreleman.app.ui.prayer.PrayerFormat

/**
 * خدمة تشغيل الأذان.
 *
 * ليه خدمة مش تشغيل من المستقبل على طول: الصوت لازم يكمّل والمستخدم بره
 * التطبيق، والإشعار لازم يبقى معاه زر إيقاف حقيقي. الخدمة الأمامية بتضمن
 * الاتنين، والنظام مش بيقتلها وهي شغالة.
 *
 * الحالة الوحيدة اللي مفيش فيها صوت هي «تنبيه» (أو ملف مختفي): بنعمل إشعار
 * عادي، بنفصل عنه، وبنقفل الخدمة — بدل ما نسيب خدمة شغالة من غير شغل.
 */
class AdhanPlaybackService : Service() {

    private lateinit var player: AdhanAudioPlayer

    override fun onCreate() {
        super.onCreate()
        player = playerFactory(this)
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopEverything(removeNotification = true)
            return START_NOT_STICKY
        }

        // الاسم جاي من المستقبل كاسم الـenum، والواجهة عايزة الاسم العربي.
        // الاسم جاي من المستقبل كاسم الـenum، والواجهة عايزة الاسم العربي.
        val prayerName = intent?.getStringExtra(EXTRA_PRAYER)
            ?.let { name -> Prayer.entries.firstOrNull { it.name == name } }
            ?.let { PrayerFormat.name(it) }
            .orEmpty()
        val plan = AdhanScheduler.playback(this) { exists(it) }
        when (plan) {
            is AdhanPlayback.Bundled -> {
                startForeground(NOTIFICATION_ID, notification(prayerName, plan.sound.name, playing = true))
                player.play(AdhanAudioSource(plan.file, fromAssets = true))
            }

            is AdhanPlayback.Custom -> {
                startForeground(NOTIFICATION_ID, notification(prayerName, "ملف من جهازك", playing = true))
                player.play(AdhanAudioSource(plan.file, fromAssets = false))
            }

            is AdhanPlayback.NotifyOnly -> {
                // إشعار بس: بنطلعه، بنفصل عنه عشان يفضل بعد قفل الخدمة، وبنقفل.
                startForeground(NOTIFICATION_ID, notification(prayerName, "تنبيه", playing = false))
                stopForeground(STOP_FOREGROUND_DETACH)
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        player.stop()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun stopEverything(removeNotification: Boolean) {
        player.stop()
        stopForeground(if (removeNotification) STOP_FOREGROUND_REMOVE else STOP_FOREGROUND_DETACH)
        stopSelf()
    }

    /** هل الملف موجود فعلًا على الجهاز؟ (أصول التطبيق أو ملف المستخدم). */
    private fun exists(path: String): Boolean = if (path.startsWith("content://") || path.startsWith("file://")) {
        runCatching {
            contentResolver.openAssetFileDescriptor(android.net.Uri.parse(path), "r")?.use { true } ?: false
        }.getOrDefault(false)
    } else {
        runCatching { assets.openFd(path).use { true } }.getOrDefault(false)
    }

    private fun ensureChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "الأذان", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "أذان الصلوات الخمس"
                setSound(null, null)
                enableVibration(true)
            },
        )
    }

    private fun notification(prayerName: String, soundName: String, playing: Boolean): Notification {
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(if (prayerName.isBlank()) "حان وقت الصلاة" else "حان وقت صلاة $prayerName")
            .setContentText(if (playing) "الأذان: $soundName" else "تنبيه — الأذان مش مشغّل")
            .setContentIntent(open)
            .setOngoing(playing)
            .setAutoCancel(!playing)

        if (playing) {
            builder.addAction(
                Notification.Action.Builder(
                    null,
                    "إيقاف الأذان",
                    stopIntent(this),
                ).build(),
            )
        }
        return builder.build()
    }

    companion object {
        const val ACTION_PLAY = "site.nooreleman.app.adhan.PLAY"
        const val ACTION_STOP = "site.nooreleman.app.adhan.STOP"
        const val EXTRA_PRAYER = "prayer"
        const val CHANNEL_ID = "adhan"
        const val NOTIFICATION_ID = 1210

        /** الاختبارات بتحط بديل هنا عشان مفيش صوت حقيقي على الـJVM. */
        internal var playerFactory: (Context) -> AdhanAudioPlayer = { MediaPlayerAdhanPlayer(it) }

        fun start(context: Context, prayer: Prayer) {
            val intent = Intent(context, AdhanPlaybackService::class.java)
                .setAction(ACTION_PLAY)
                .putExtra(EXTRA_PRAYER, prayer.name)
            context.startForegroundService(intent)
        }

        fun stopIntent(context: Context): PendingIntent =
            PendingIntent.getService(
                context,
                0,
                Intent(context, AdhanPlaybackService::class.java).setAction(ACTION_STOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
    }
}
