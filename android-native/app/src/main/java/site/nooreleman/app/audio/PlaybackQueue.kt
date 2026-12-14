package site.nooreleman.app.audio

/**
 * قائمة التشغيل لسورة: من آية معيّنة لآخر السورة، مع روابط الصوت جاهزة.
 *
 * المنطق هنا نقي (من غير أندرويد) عشان يتجرّب على الـJVM، والتكرار
 * والسرعة بيتحسبوا في [PlaybackOptions].
 */
data class Track(
    val surah: Int,
    val ayah: Int,
    val globalAyahNumber: Int,
    val url: String,
)

enum class RepeatMode {
    Off,
    Ayah,
    Surah,
}

data class PlaybackOptions(
    val repeat: RepeatMode = RepeatMode.Off,
    val speed: Float = 1.0f,
) {
    companion object {
        /** السرعات اللي بتتعرض: نص، عادي، مرة ونص. */
        val SPEEDS = listOf(0.75f, 1.0f, 1.25f, 1.5f)

        fun nextSpeed(current: Float): Float {
            val index = SPEEDS.indexOfFirst { it == current }.let { if (it < 0) 1 else it }
            return SPEEDS[(index + 1) % SPEEDS.size]
        }

        fun nextRepeat(current: RepeatMode): RepeatMode = when (current) {
            RepeatMode.Off -> RepeatMode.Ayah
            RepeatMode.Ayah -> RepeatMode.Surah
            RepeatMode.Surah -> RepeatMode.Off
        }
    }
}

object PlaybackQueue {

    /**
     * من الآية المختارة لآخر السورة، بترتيب المصحف.
     *
     * [globalStart] هو رقم أول آية في السورة في المصحف كله (الفاتحة ١،
     * البقرة ٨، الناس ٦٢٣١)، فالآية رقم ن في السورة = globalStart + ن - ١.
     */
    fun from(
        surah: Int,
        startAyah: Int,
        ayahCount: Int,
        globalStart: Int,
        reciterId: String,
    ): List<Track> {
        if (ayahCount <= 0) return emptyList()
        val first = startAyah.coerceIn(1, ayahCount)
        return (first..ayahCount).map { ayah ->
            val global = globalStart + ayah - 1
            Track(surah = surah, ayah = ayah, globalAyahNumber = global, url = AyahAudio.url(reciterId, global))
        }
    }

    /**
     * اللي بيتشغّل بعد المسار الحالي حسب وضع التكرار:
     * تكرار آية = نفس المسار، تكرار سورة = يرجع لأول القائمة، وغير كده اللي بعده.
     */
    fun nextIndex(currentIndex: Int, size: Int, repeat: RepeatMode): Int? {
        if (size <= 0) return null
        return when (repeat) {
            RepeatMode.Ayah -> currentIndex
            RepeatMode.Surah -> (currentIndex + 1) % size
            RepeatMode.Off -> if (currentIndex + 1 < size) currentIndex + 1 else null
        }
    }
}
