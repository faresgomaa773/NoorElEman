package site.nooreleman.app.audio

import android.app.PendingIntent
import android.content.Intent
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

/**
 * الخدمة اللي شايلة المشغّل. الصوت بيعيش هنا مش في الشاشة، عشان يكمّل لما
 * المستخدم يخرج من التطبيق، والإشعار وشاشة القفل يتحكموا فيه.
 *
 * المسؤوليات: ExoPlayer واحد، جلسة Media3 مربوطة بيه، الإشعار، والتركيز
 * الصوتي. أي أمر من الواجهة (تشغيل، إيقاف، التالي، السرعة، التكرار) بيوصل
 * هنا عن طريق MediaController، فالخدمة هي المصدر الوحيد للحالة.
 */
@UnstableApi
class QuranPlaybackService : MediaSessionService() {

    private var session: MediaSession? = null

    override fun onCreate() {
        super.onCreate()

        val player = ExoPlayer.Builder(this)
            // handleAudioFocus = true: بيوقف لوحده وقت المكالمة ويرجع بعدها.
            .setAudioAttributes(PlaybackSessionConfig.audioAttributes(), true)
            // فصل الهيدفون بيوقف الصوت فورًا بدل ما يشتغل على السماعة.
            .setHandleAudioBecomingNoisy(true)
            .build()

        val openApp = PendingIntent.getActivity(
            this,
            0,
            PlaybackSessionConfig.openAppIntent(this),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        session = MediaSession.Builder(this, player)
            .setSessionActivity(openApp)
            .build()

        // القناة بتتعمل IMPORTANCE_LOW: من غير صوت ولا اهتزاز ولا بانر.
        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this)
                .setChannelId(PlaybackSessionConfig.CHANNEL_ID)
                .setChannelName(PlaybackSessionConfig.CHANNEL_NAME)
                .setNotificationId(PlaybackSessionConfig.NOTIFICATION_ID)
                .build()
                .apply { setSmallIcon(site.nooreleman.app.R.drawable.ic_playback) },
        )
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    /**
     * مسح التطبيق من قائمة المهام: التلاوة تكمّل لو لسه شغالة، والخدمة تقفل
     * لو واقفة، عشان ما تفضلش قاعدة في الخلفية من غير سبب.
     */
    override fun onTaskRemoved(rootIntent: Intent?) {
        if (shouldStopOnTaskRemoved(session?.player)) {
            stopSelf()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        session?.run {
            player.release()
            release()
        }
        session = null
        super.onDestroy()
    }

    companion object {
        /**
         * قرار «الخدمة تقفل نفسها لما المهمة تتمسح؟» — مرفوع برّه onTaskRemoved
         * عشان يتختبر من غير مشغّل حقيقي: مفيش مشغّل، أو مش شغال، أو مفيش عناصر
         * → تقفل. غير كده تكمّل.
         */
        fun shouldStopOnTaskRemoved(player: Player?): Boolean =
            player == null || !player.playWhenReady || player.mediaItemCount == 0
    }
}
