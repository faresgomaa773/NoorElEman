package site.nooreleman.app.adhan

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log

/**
 * مصدر صوت الأذان: ملف جوه أصول التطبيق، أو ملف على جهاز المستخدم.
 *
 * ملفات الأصول لازم تكون مخزّنة من غير ضغط (noCompress) عشان `openFd` تشتغل.
 */
data class AdhanAudioSource(val path: String, val fromAssets: Boolean)

/** اللي الخدمة بتحتاجه من مشغّل الصوت. مفصول عشان الاختبارات تحط بديل. */
interface AdhanAudioPlayer {
    fun play(source: AdhanAudioSource)
    fun stop()
    val isPlaying: Boolean
}

/**
 * مشغّل حقيقي بـ[MediaPlayer].
 *
 * الأذان بيتعامل كصوت منبّه (`USAGE_ALARM`) مش موسيقى: بيطلع على مسار صوت
 * المنبّه، وبيكمّل لو المستخدم عامل التطبيق في الخلفية، ومش بيتأثر بوضع
 * الصامت للموسيقى.
 */
class MediaPlayerAdhanPlayer(private val context: Context) : AdhanAudioPlayer {

    private var player: MediaPlayer? = null

    override val isPlaying: Boolean
        get() = player?.let { runCatching { it.isPlaying }.getOrDefault(false) } == true

    override fun play(source: AdhanAudioSource) {
        stop()
        val media = MediaPlayer()
        try {
            if (source.fromAssets) {
                context.assets.openFd(source.path).use { fd ->
                    media.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                }
            } else {
                media.setDataSource(context, Uri.parse(source.path))
            }
            media.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build(),
            )
            media.setOnCompletionListener { stop() }
            media.setOnErrorListener { _, _, _ ->
                stop()
                true
            }
            media.prepare()
            media.start()
            player = media
        } catch (e: Exception) {
            Log.w(TAG, "تعذّر تشغيل الأذان من ${source.path}", e)
            releaseQuietly(media)
            player = null
        }
    }

    override fun stop() {
        player?.let { media ->
            try {
                if (media.isPlaying) media.stop()
            } catch (e: IllegalStateException) {
                Log.w(TAG, "إيقاف الأذان على حالة غير متوقعة", e)
            }
            releaseQuietly(media)
        }
        player = null
    }

    private fun releaseQuietly(media: MediaPlayer) {
        try {
            media.release()
        } catch (e: IllegalStateException) {
            Log.w(TAG, "تحرير مشغّل الصوت على حالة غير متوقعة", e)
        }
    }

    private companion object {
        const val TAG = "AdhanAudio"
    }
}
