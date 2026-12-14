package site.nooreleman.app.audio

/** حالة المشغّل اللي الواجهة بتقراها. */
data class PlayerState(
    val surah: Int? = null,
    val ayah: Int? = null,
    val isPlaying: Boolean = false,
    val isLoading: Boolean = false,
    val hasError: Boolean = false,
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

    /** بعد خطأ شبكة: يعيد التحضير من نفس الموضع بدل ما يفضل واقف. */
    fun retry()

    fun release()
}

/*
 * المشغّل الحقيقي بقى في QuranPlaybackService (خطوة 8)، والواجهة بتتكلم معاه
 * عن طريق SessionRecitationController. مفيش مشغّل جوه الشاشة خلاص، عشان
 * الصوت ما يقفش لما التطبيق يتقفل.
 */
