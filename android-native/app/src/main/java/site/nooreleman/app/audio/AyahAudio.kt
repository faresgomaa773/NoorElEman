package site.nooreleman.app.audio

/**
 * مصادر التلاوة: نفس اللي الموقع بيستخدمه (cdn.islamic.network)، فالصوت
 * واحد في المنتجين.
 *
 * الرابط بياخد رقم الآية في المصحف كله (١..٦٢٣٦) مش رقمها جوه السورة.
 */
object AyahAudio {

    data class Reciter(val id: String, val name: String)

    /** القارئين اللي الموقع بيعرضهم، والحسني هو الافتراضي زي الويب. */
    val RECITERS = listOf(
        Reciter("ar.husary", "محمود خليل الحصري"),
        Reciter("ar.alafasy", "مشاري العفاسي"),
        Reciter("ar.minshawi", "محمد صديق المنشاوي"),
        Reciter("ar.abdulbasitmurattal", "عبد الباسط عبد الصمد"),
    )

    val DEFAULT_RECITER = RECITERS.first().id

    const val BITRATE = 128

    fun url(reciterId: String, globalAyahNumber: Int): String =
        "https://cdn.islamic.network/quran/audio/$BITRATE/$reciterId/$globalAyahNumber.mp3"

    fun nameOf(reciterId: String): String =
        RECITERS.firstOrNull { it.id == reciterId }?.name ?: reciterId
}
