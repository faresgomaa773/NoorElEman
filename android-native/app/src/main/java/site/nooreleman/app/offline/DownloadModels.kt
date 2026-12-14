package site.nooreleman.app.offline

import site.nooreleman.app.audio.AyahAudio
import site.nooreleman.app.audio.Track

/**
 * التحميل للأوفلاين: إيه اللي بيتحمّل، وحالة التحميل.
 *
 * كل حاجة هنا نقيّة (من غير أندرويد) عشان الحالات الصعبة — التخزين خلص،
 * التحميل اتقطع، التطبيق اتقفل في النص — تتجرّب على الـJVM بدل ما تتأكد
 * بالتجربة اليدوية.
 */

/** الوحدة اللي المستخدم بيحمّلها: سورة كاملة أو جزء. */
sealed interface DownloadUnit {
    /** معرّف ثابت بيتخزن على القرص ومعاه الحالة. */
    val key: String

    data class Surah(val number: Int) : DownloadUnit {
        override val key: String get() = "surah:$number"
    }

    data class Juz(val number: Int) : DownloadUnit {
        override val key: String get() = "juz:$number"
    }
}

/** آية واحدة محتاجة تتحمّل. */
data class DownloadItem(
    val surah: Int,
    val ayah: Int,
    val globalAyahNumber: Int,
    val url: String,
)

/** حدود سورة في المصحف، اللي بنحسب بيها آيات الجزء. */
data class SurahSpan(
    val surah: Int,
    val ayahCount: Int,
    val globalStart: Int,
)

enum class DownloadStatus {
    /** لسه ما بدأش. */
    Queued,

    /** بيتحمّل دلوقتي. */
    Downloading,

    /** كل الملفات موجودة. */
    Done,

    /** وقف بسبب خطأ (شبكة أو تخزين). الملفات اللي خلصت بتفضل. */
    Failed,

    /** المستخدم وقفه. */
    Cancelled,
}

/**
 * تقدّم التحميل. [bytesOnDisk] هو الحجم الفعلي على القرص، و[bytesTotal]
 * تقدير من متوسط حجم الآية — التقدير بيتم تصحيحه مع كل ملف بيخلص.
 */
data class DownloadProgress(
    val unit: DownloadUnit,
    val status: DownloadStatus,
    val completed: Int = 0,
    val total: Int = 0,
    val bytesOnDisk: Long = 0,
    val bytesTotal: Long = 0,
    val error: DownloadError? = null,
) {
    val fraction: Float
        get() = when {
            total > 0 -> completed.toFloat() / total
            bytesTotal > 0 -> (bytesOnDisk.toFloat() / bytesTotal).coerceIn(0f, 1f)
            else -> 0f
        }

    val isActive: Boolean get() = status == DownloadStatus.Queued || status == DownloadStatus.Downloading
}

/** أسباب الفشل اللي المستخدم بيفهمها، مش رسالة استثناء. */
sealed interface DownloadError {
    /** التخزين خلص: [needed] بايت زيادة على [available]. */
    data class NoSpace(val needed: Long, val available: Long) : DownloadError

    /** الشبكة قطعت أو السيرفر رفض. */
    data class Network(val reason: String) : DownloadError

    /** ملف وصل ناقص/تالف. */
    data class Corrupt(val file: String) : DownloadError
}

object DownloadPlanner {

    /** آيات سورة كاملة، من أول آية لآخرها. */
    fun forSurah(span: SurahSpan, reciterId: String): List<DownloadItem> {
        if (span.ayahCount <= 0) return emptyList()
        return (1..span.ayahCount).map { ayah -> item(span.surah, ayah, span.globalStart, reciterId) }
    }

    /**
     * آيات جزء. الجزء بيبدأ في سورة وينتهي في سورة تانية، فاللازم جدول
     * السور كلها (عدد الآيات ورقم أول آية في المصحف) عشان نطلّع الآيات
     * بالترتيب الصح.
     */
    fun forJuz(
        juzNumber: Int,
        startSurah: Int,
        startAyah: Int,
        ayahCount: Int,
        spans: List<SurahSpan>,
        reciterId: String,
    ): List<DownloadItem> {
        if (ayahCount <= 0) return emptyList()
        val bySurah = spans.associateBy { it.surah }
        val items = ArrayList<DownloadItem>(ayahCount)
        var surah = startSurah
        var ayah = startAyah
        while (items.size < ayahCount) {
            val span = bySurah[surah] ?: return emptyList()
            if (ayah > span.ayahCount) {
                surah += 1
                ayah = 1
                if (surah > 114) return emptyList()
                continue
            }
            items += item(surah, ayah, span.globalStart, reciterId)
            ayah += 1
        }
        return items
    }

    private fun item(surah: Int, ayah: Int, globalStart: Int, reciterId: String): DownloadItem {
        val global = globalStart + ayah - 1
        return DownloadItem(
            surah = surah,
            ayah = ayah,
            globalAyahNumber = global,
            url = AyahAudio.url(reciterId, global),
        )
    }

    /** تقدير الحجم قبل التحميل: متوسط [averageAyahBytes] × عدد الآيات. */
    fun estimateBytes(count: Int, averageAyahBytes: Long = AVERAGE_AYAH_BYTES): Long =
        count.coerceAtLeast(0) * averageAyahBytes

    /** متوسط تقريبي لملف آية واحدة بجودة 128k (بين ٢٠ و٦٠ ثانية). */
    const val AVERAGE_AYAH_BYTES = 400_000L

    /** هامش أمان قبل ما نبدأ: ما نملاش التخزين لآخره. */
    const val SPACE_MARGIN_BYTES = 50L * 1024 * 1024

    /** المسار اللي بيتخزن فيه الملف بعد ما يكتمل. */
    fun fileName(item: DownloadItem): String = "${item.globalAyahNumber}.mp3"

    /** الآية في صيغة المسار اللي المشغّل بيستخدمه. */
    fun track(item: DownloadItem): Track = Track(
        surah = item.surah,
        ayah = item.ayah,
        globalAyahNumber = item.globalAyahNumber,
        url = item.url,
    )
}
