package site.nooreleman.app.audio

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import com.google.common.util.concurrent.ListenableFuture

/**
 * الواجهة بتتكلم مع الخدمة عن طريق [MediaController]، مش بتفتح مشغّل بنفسها.
 *
 * ده الفرق الجوهري عن الخطوة 7: الحالة بقت في الخدمة، فلو الشاشة اتقفلت أو
 * المستخدم خرج من التطبيق التلاوة بتكمّل، والإشعار بيعرض نفس الحالة.
 *
 * الاتصال بالخدمة بيتم **أول ما يبقى فيه حاجة تتشغّل**، مش لما الشاشة تفتح:
 * فتح سورة للقراءة بس مش سبب تربط جلسة صوت. والأوامر اللي تيجي قبل ما
 * الاتصال يخلص بتتنفّذ أول ما يوصل، فمفيش ضغطة بتضيع.
 */
class SessionRecitationController(
    context: Context,
    /** بيرجّع ملف محلي لو الآية متحمّلة — التلاوة بتشتغل من غير نت. */
    private val localSource: (Int) -> String? = { null },
) : RecitationController {

    private val appContext = context.applicationContext
    private var future: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var queue: List<Track> = emptyList()
    private var pendingPlay: Pair<List<Track>, Int>? = null
    private var released = false

    override var state by mutableStateOf(PlayerState())
        private set

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) = sync()

        override fun onPlaybackStateChanged(playbackState: Int) = sync()

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) = sync()

        override fun onPlayerError(error: PlaybackException) {
            if (released) return
            state = state.copy(isPlaying = false, isLoading = false, hasError = true)
        }
    }

    override fun play(queue: List<Track>, startIndex: Int) {
        if (queue.isEmpty()) return
        this.queue = queue
        val index = startIndex.coerceIn(0, queue.lastIndex)
        state = state.copy(
            surah = queue[index].surah,
            ayah = queue[index].ayah,
            isLoading = true,
            hasError = false,
        )
        pendingPlay = queue to index
        connect()
        applyPending()
    }

    override fun toggle() {
        val c = controller ?: return
        if (!state.hasTrack) return
        if (c.isPlaying) c.pause() else c.play()
    }

    override fun next() {
        controller?.seekToNext()
    }

    override fun cycleRepeat() {
        val repeat = PlaybackOptions.nextRepeat(state.options.repeat)
        state = state.copy(options = state.options.copy(repeat = repeat))
        controller?.repeatMode = PlaybackSessionConfig.repeatModeFor(repeat)
    }

    override fun cycleSpeed() {
        val speed = PlaybackOptions.nextSpeed(state.options.speed)
        state = state.copy(options = state.options.copy(speed = speed))
        controller?.setPlaybackSpeed(speed)
    }

    override fun retry() {
        state = state.copy(hasError = false, isLoading = true)
        val c = controller
        if (c == null) {
            connect()
            if (queue.isNotEmpty()) pendingPlay = queue to 0
            return
        }
        if (c.mediaItemCount == 0) {
            if (queue.isNotEmpty()) startPlayback(queue, 0) else state = state.copy(isLoading = false, hasError = true)
            return
        }
        c.prepare()
        c.play()
    }

    /** بيفصل الواجهة عن الخدمة بس. الصوت بيكمّل، وده المقصود. */
    override fun release() {
        released = true
        controller?.removeListener(listener)
        controller = null
        future?.let { MediaController.releaseFuture(it) }
        future = null
    }

    private fun connect() {
        if (released || future != null) return
        val pending = MediaController.Builder(appContext, PlaybackSessionConfig.sessionToken(appContext)).buildAsync()
        future = pending
        pending.addListener(
            {
                val connected = runCatching { pending.get() }.getOrNull()
                // الشاشة اتقفلت قبل ما الاتصال يخلص: بنسيب كل حاجة ومش بنكتب
                // حالة. الكتابة بعد الفك هي اللي كانت بتوقع الشجرة
                // (LayoutNode should be attached to an owner) في اختبارات
                // دورة الحياة وفي الاستخدام الحقيقي برضه.
                if (released) return@addListener
                if (connected == null) {
                    // الخدمة مش متاحة (نادرًا: النظام منع ربطها).
                    state = state.copy(isLoading = false, hasError = true)
                    return@addListener
                }
                controller = connected
                connected.addListener(listener)
                applyPending()
                sync()
            },
            ContextCompat.getMainExecutor(appContext),
        )
    }

    private fun applyPending() {
        val c = controller ?: return
        val (tracks, startIndex) = pendingPlay ?: return
        pendingPlay = null
        startPlayback(tracks, startIndex)
    }

    private fun startPlayback(tracks: List<Track>, startIndex: Int) {
        val c = controller ?: return
        val items = tracks.map { track ->
            MediaItem.Builder()
                .setUri(localSource(track.globalAyahNumber) ?: track.url)
                .setMediaId(PlaybackSessionConfig.mediaId(track))
                .build()
        }
        c.setMediaItems(items, startIndex, 0L)
        c.repeatMode = PlaybackSessionConfig.repeatModeFor(state.options.repeat)
        c.setPlaybackSpeed(state.options.speed)
        c.prepare()
        c.play()
    }

    /** بيقرا الحالة من الجلسة نفسها، فالواجهة ما بتخترعش حالة موازية. */
    private fun sync() {
        if (released) return
        val c = controller ?: return
        val position = PlaybackSessionConfig.trackFromMediaId(c.currentMediaItem?.mediaId)
        val ui = PlaybackSessionConfig.ui(
            playbackState = c.playbackState,
            playWhenReady = c.playWhenReady,
            isPlaying = c.isPlaying,
            hasError = state.hasError && c.playbackState == Player.STATE_IDLE,
        )
        state = state.copy(
            surah = position?.first ?: state.surah,
            ayah = position?.second ?: state.ayah,
            isPlaying = ui.isPlaying,
            isLoading = ui.isLoading,
            hasError = ui.hasError,
            options = state.options.copy(
                repeat = PlaybackSessionConfig.repeatFrom(c.repeatMode),
                speed = c.playbackParameters.speed,
            ),
        )
    }
}
