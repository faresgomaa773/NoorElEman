package site.nooreleman.app.audio

/**
 * جاهزية التشغيل: شرط واحد بس بيستخدمه زر التشغيل وقائمة التشغيل مع بعض،
 * عشان ما يحصلش إن الزر يبان شغال وهو ما بيعملش حاجة.
 *
 * محتاج حاجتين مع بعض:
 *  - [globalStart]: رقم أول آية في السورة في المصحف كله، وبيتحمّل من القاعدة.
 *  - [ayahCount]: عدد آيات السورة، وبيتحمّل من بيانات السورة (تحميل تاني).
 *
 * لو أي واحد منهم لسه ما وصلش، الحالة NotReady: الزر معطّل ومفيش تشغيل.
 */
sealed interface PlaybackReadiness {
    data object NotReady : PlaybackReadiness
    data class Ready(val globalStart: Int, val ayahCount: Int) : PlaybackReadiness
}

object RecitationStart {

    /** الشرط الوحيد للجاهزية. */
    fun readiness(globalStart: Int, ayahCount: Int): PlaybackReadiness =
        if (globalStart > 0 && ayahCount > 0) {
            PlaybackReadiness.Ready(globalStart = globalStart, ayahCount = ayahCount)
        } else {
            PlaybackReadiness.NotReady
        }

    /**
     * بتبني القائمة من نفس شرط الجاهزية، وبترجّع null لو لسه مش جاهز،
     * فمستحيل نشغّل آية غلط ولا ضغطة تروح على الفاضي من غير ما الزر يبان معطّل.
     */
    fun queue(
        readiness: PlaybackReadiness,
        surah: Int,
        startAyah: Int,
        reciterId: String,
    ): List<Track>? = when (readiness) {
        PlaybackReadiness.NotReady -> null
        is PlaybackReadiness.Ready -> PlaybackQueue.from(
            surah = surah,
            startAyah = startAyah,
            ayahCount = readiness.ayahCount,
            globalStart = readiness.globalStart,
            reciterId = reciterId,
        ).ifEmpty { null }
    }
}
