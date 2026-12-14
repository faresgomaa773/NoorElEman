package site.nooreleman.app.audio

/**
 * بناء قائمة التشغيل عند الضغط على «شغّل».
 *
 * رقم أول آية في السورة في المصحف كله بيتحمّل بشكل غير متزامن من قاعدة
 * البيانات، وبيبدأ بصفر. لو بنينا القائمة قبل ما يوصل الرقم، الروابط
 * بتشاور على آيات تانية خالص (البقرة تبقى بصوت الفاتحة). عشان كده
 * الدالة دي بترجّع null بدل قائمة غلط، والزر بيفضل معطّل لحد ما الرقم يوصل.
 */
object RecitationStart {

    fun queue(
        surah: Int,
        startAyah: Int,
        ayahCount: Int,
        globalStart: Int,
        reciterId: String,
    ): List<Track>? {
        if (globalStart <= 0 || ayahCount <= 0) return null
        return PlaybackQueue.from(
            surah = surah,
            startAyah = startAyah,
            ayahCount = ayahCount,
            globalStart = globalStart,
            reciterId = reciterId,
        ).ifEmpty { null }
    }
}
