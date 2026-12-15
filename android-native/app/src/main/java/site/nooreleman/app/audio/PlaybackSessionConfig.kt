package site.nooreleman.app.audio

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.annotation.StringRes
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import site.nooreleman.app.R

/**
 * إعدادات جلسة التشغيل، والحسابات اللي بتتحوّل بين عالمنا وعالم Media3.
 *
 * كل اللي هنا نقي (أرقام ونصوص) عشان يتجرّب على الـJVM من غير خدمة ولا جهاز،
 * وده اللي بيخلي سلوك «بيحمّل» و«فيه خطأ» قابل للاختبار بدل ما يتأكد بالعين.
 */
object PlaybackSessionConfig {

    /** الإشعار بيعرض «بيحمّل» و«فيه خطأ» من الحالة دي. */
    data class Ui(
        val isPlaying: Boolean,
        val isLoading: Boolean,
        val hasError: Boolean,
    )

    const val NOTIFICATION_ID = 1101

    /** قناة الإشعار: منخفضة الأهمية، من غير صوت ولا اهتزاز. */
    const val CHANNEL_ID = "quran_playback"

    @StringRes val CHANNEL_NAME = R.string.playback_channel_name

    /** صوت كلام، مش موسيقى: أندرويد بيستخدم ده في تحديد السلوك مع التركيز الصوتي. */
    fun audioAttributes(): AudioAttributes = AudioAttributes.Builder()
        .setUsage(C.USAGE_MEDIA)
        .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
        .build()

    /**
     * التكرار عندنا تلات حالات، وعند Media3 أرقام.
     * آية = نفس العنصر يتكرر، سورة = القائمة كلها تلف.
     */
    fun repeatModeFor(repeat: RepeatMode): Int = when (repeat) {
        RepeatMode.Off -> Player.REPEAT_MODE_OFF
        RepeatMode.Ayah -> Player.REPEAT_MODE_ONE
        RepeatMode.Surah -> Player.REPEAT_MODE_ALL
    }

    fun repeatFrom(mode: Int): RepeatMode = when (mode) {
        Player.REPEAT_MODE_ONE -> RepeatMode.Ayah
        Player.REPEAT_MODE_ALL -> RepeatMode.Surah
        else -> RepeatMode.Off
    }

    /**
     * معرّف العنصر في الجلسة: «سورة:آية». الواجهة بتقرأ منه مكان التلاوة،
     * فمش محتاجة تحتفظ بقائمة موازية.
     */
    fun mediaId(track: Track): String = "${track.surah}:${track.ayah}"

    fun trackFromMediaId(mediaId: String?): Pair<Int, Int>? {
        val parts = mediaId?.split(":") ?: return null
        if (parts.size != 2) return null
        val surah = parts[0].toIntOrNull() ?: return null
        val ayah = parts[1].toIntOrNull() ?: return null
        return surah to ayah
    }

    /**
     * حالة الواجهة من حالة الجلسة.
     *
     * [Player.STATE_BUFFERING] = بيحمّل (ده اللي كان ناقص في المشغّل القديم،
     * فالمؤشر ما كانش بيبان وقت التوقف)، و[Player.STATE_IDLE] مع
     * [playWhenReady] = لسه بيفتح المصدر. الخطأ بيوصل من `onPlayerError`
     * ومش بيتلغى إلا لما التشغيل يبدأ من جديد.
     */
    fun ui(playbackState: Int, playWhenReady: Boolean, isPlaying: Boolean, hasError: Boolean): Ui {
        if (hasError) return Ui(isPlaying = false, isLoading = false, hasError = true)
        val loading = when (playbackState) {
            Player.STATE_BUFFERING -> true
            Player.STATE_IDLE -> playWhenReady
            else -> false
        }
        return Ui(isPlaying = isPlaying, isLoading = loading, hasError = false)
    }

    // @OptIn مش @UnstableApi: ده بيوطّي التحذير هنا من غير ما يخلي
    // sessionToken نفسها «غير مستقرة» وتنقل المطلب لكل اللي بينادي عليها.
    @androidx.annotation.OptIn(markerClass = [UnstableApi::class])
    fun sessionToken(context: Context) = androidx.media3.session.SessionToken(
        context,
        ComponentName(context, QuranPlaybackService::class.java),
    )

    /** اللي بيحصل لما يضغط على الإشعار أو شاشة القفل: يفتح التطبيق. */
    fun openAppIntent(context: Context): Intent =
        Intent(context, site.nooreleman.app.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
}
