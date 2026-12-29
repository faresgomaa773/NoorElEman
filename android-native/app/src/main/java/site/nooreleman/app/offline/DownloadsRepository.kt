package site.nooreleman.app.offline

import android.content.Context
import site.nooreleman.app.audio.AyahAudio
import site.nooreleman.app.data.QuranDatabase

/** اسم سورة للعرض في شاشة التحميلات. */
data class SurahLabel(val number: Int, val name: String)

/** صف الجدول `juz` في القاعدة. */
data class JuzRow(
    val number: Int,
    val startSurah: Int,
    val startAyah: Int,
    val ayahCount: Int,
)

/**
 * الواجهة اللي الشاشة بتستخدمها للتحميل: آيات إيه، الحجم، الحذف، والتشغيل
 * من القرص.
 *
 * كل حاجة بتتحوّل لآيات هنا، فالشاشة مش عارفة حاجة عن الملفات، والاختبار
 * بيشتغل من غير أندرويد (المجلد مؤقت والتنزيل بديل مزيّف).
 */
class DownloadsRepository(
    private val store: AyahStore,
    private val manager: DownloadManager,
    private val reciterId: String,
    private val spanOf: (Int) -> SurahSpan?,
    private val allSpans: () -> List<SurahSpan>,
    private val juzRow: (Int) -> JuzRow?,
    /** أسماء السور وأرقام الأجزاء للعرض. بتتعبّى من القاعدة في [open]. */
    val surahLabels: List<SurahLabel> = emptyList(),
    val juzNumbers: List<Int> = emptyList(),
) {

    fun items(unit: DownloadUnit): List<DownloadItem> = when (unit) {
        is DownloadUnit.Surah -> spanOf(unit.number)?.let { DownloadPlanner.forSurah(it, reciterId) }.orEmpty()
        is DownloadUnit.Juz -> juzRow(unit.number)?.let {
            DownloadPlanner.forJuz(it.number, it.startSurah, it.startAyah, it.ayahCount, allSpans(), reciterId)
        }.orEmpty()
    }

    suspend fun download(
        unit: DownloadUnit,
        onProgress: (DownloadProgress) -> Unit = {},
    ): DownloadProgress = manager.download(unit, items(unit), onProgress)

    fun offlineQueue(unit: DownloadUnit): List<site.nooreleman.app.audio.Track> =
        items(unit).map { item ->
            val uri = localUri(item.globalAyahNumber) ?: return emptyList()
            site.nooreleman.app.audio.Track(item.surah, item.ayah, item.globalAyahNumber, uri)
        }

    fun cancel(unit: DownloadUnit) = manager.cancel(unit)

    /** بيمسح ملفات الوحدة ويرجّع المساحة اللي اتحررت. */
    fun delete(unit: DownloadUnit): Long = manager.delete(items(unit))

    fun bytes(unit: DownloadUnit): Long = manager.bytesOnDisk(items(unit))

    fun isComplete(unit: DownloadUnit): Boolean = manager.isComplete(items(unit))

    /** المساحة الكلية اللي التحميلات واخداها على الجهاز. */
    fun totalBytes(): Long = store.sizeBytes()

    fun downloadedFiles(): Int = store.count()

    /** مساحة متاحة على القسم اللي بنكتب فيه. */
    fun freeBytes(): Long = store.usableBytes()

    /** المساحة اللي محتاجها التحميل قبل ما يبدأ. */
    fun estimatedBytes(unit: DownloadUnit): Long = DownloadPlanner.estimateBytes(items(unit).size)

    /** الملف المحلي لآية، لو موجود: ده اللي بيخلي التشغيل يشتغل من غير نت. */
    fun localUri(globalAyahNumber: Int): String? {
        val file = store.fileForGlobal(globalAyahNumber)
        return if (file.isFile && file.length() > 0) file.toURI().toString() else null
    }

    companion object {
        /**
         * بيفتح القاعدة مرة واحدة وبيحسب حدود كل سورة (عدد الآيات ورقم أول
         * آية في المصحف كله)، لأن الجزء بيمتد على أكتر من سورة.
         *
         * بيتنده من الـIO dispatcher: أول فتح بينسخ ملف القاعدة من الـassets.
         */
        fun open(context: Context, reciterId: String = AyahAudio.DEFAULT_RECITER): DownloadsRepository {
            val database = QuranDatabase.open(context)
            var next = 1
            val spans = database.surahs().map { surah ->
                SurahSpan(surah = surah.number, ayahCount = surah.ayahCount, globalStart = next)
                    .also { next += surah.ayahCount }
            }
            val bySurah = spans.associateBy { it.surah }
            val juzRows = database.juz().associate {
                it.number to JuzRow(it.number, it.startSurah, it.startAyah, it.ayahCount)
            }
            val labels = database.surahs().map { SurahLabel(it.number, it.name) }
            val store = OfflineAudio.store(context, reciterId)
            return DownloadsRepository(
                store = store,
                manager = DownloadManager(store, HttpAudioFetcher),
                reciterId = reciterId,
                spanOf = { bySurah[it] },
                allSpans = { spans },
                juzRow = { juzRows[it] },
                surahLabels = labels,
                juzNumbers = juzRows.keys.sorted(),
            )
        }
    }
}
