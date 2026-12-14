package site.nooreleman.app.audio

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

/** حالة المشغّل اللي الواجهة بتقراها. */
data class PlayerState(
    val surah: Int? = null,
    val ayah: Int? = null,
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val reciterId: String = AyahAudio.DEFAULT_RECITER,
    val options: PlaybackOptions = PlaybackOptions(),
) {
    val hasTrack: Boolean get() = surah != null && ayah != null
}

/** اللي الواجهة بتحتاجه من المشغّل، عشان تتجرّب ببديل مزيف. */
interface RecitationController {
    val state: PlayerState
    fun play(queue: List<Track>, startIndex: Int)
    fun toggle()
    fun next()
    fun cycleRepeat()
    fun cycleSpeed()
    fun release()
}

/**
 * المشغّل الحقيقي: ExoPlayer بيقرأ من نفس مصدر الموقع.
 *
 * التشغيل في الخلفية لسه مش هنا — ده خطوة 8، وفيها خدمة وإشعار.
 */
class ExoRecitationController(context: Context) : RecitationController {

    private val player: ExoPlayer = ExoPlayer.Builder(context).build()
    private var queue: List<Track> = emptyList()
    private var index = 0

    override var state by mutableStateOf(PlayerState())
        private set

    init {
        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                state = state.copy(isPlaying = isPlaying)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_READY -> state = state.copy(isLoading = false)
                    Player.STATE_ENDED -> {
                        state = state.copy(isLoading = false)
                        onTrackEnded()
                    }
                }
            }
        })
    }

    override fun play(queue: List<Track>, startIndex: Int) {
        if (queue.isEmpty()) return
        this.queue = queue
        index = startIndex.coerceIn(0, queue.lastIndex)
        loadCurrent()
        player.playWhenReady = true
    }

    override fun toggle() {
        if (!state.hasTrack) return
        player.playWhenReady = !player.playWhenReady
        state = state.copy(isPlaying = player.playWhenReady)
    }

    override fun next() {
        val nextIndex = PlaybackQueue.nextIndex(index, queue.size, state.options.repeat) ?: return
        index = nextIndex
        loadCurrent()
        player.playWhenReady = true
    }

    override fun cycleRepeat() {
        state = state.copy(options = state.options.copy(repeat = PlaybackOptions.nextRepeat(state.options.repeat)))
    }

    override fun cycleSpeed() {
        val speed = PlaybackOptions.nextSpeed(state.options.speed)
        player.setPlaybackSpeed(speed)
        state = state.copy(options = state.options.copy(speed = speed))
    }

    override fun release() {
        player.release()
    }

    private fun onTrackEnded() {
        val nextIndex = PlaybackQueue.nextIndex(index, queue.size, state.options.repeat)
        if (nextIndex == null) {
            state = state.copy(isPlaying = false)
            return
        }
        index = nextIndex
        loadCurrent()
        player.playWhenReady = true
    }

    private fun loadCurrent() {
        val track = queue.getOrNull(index) ?: return
        player.setMediaItem(MediaItem.fromUri(track.url))
        player.prepare()
        state = state.copy(surah = track.surah, ayah = track.ayah, isLoading = true)
    }
}
