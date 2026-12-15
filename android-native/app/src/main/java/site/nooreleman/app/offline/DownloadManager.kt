package site.nooreleman.app.offline

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/** تنزيل ملف واحد. بيتعمل حقن عشان الاختبار ما يحتاجش نت. */
fun interface AudioFetcher {
    /** بينزّل [url] ويكتبه في [target]، وبيرجّع عدد البايتات المكتوبة. */
    suspend fun fetch(url: String, target: File): Long
}

/**
 * مدير التحميل: بينزّل آيات وحدة واحدة (سورة أو جزء) بالترتيب.
 *
 * الحالات اللي بيتعامل معاها:
 *  - **التخزين خلص**: بيتأكد من المساحة قبل كل ملف، وبيقف بسبب مفهوم
 *    ([DownloadError.NoSpace]) من غير ما يمسح اللي اتحمّل خلاص.
 *  - **التحميل اتقطع**: الملف الناقص اسمه `.part`، فبيتمسح في أول محاولة
 *    جديدة، واللي خلص بيتخطّاه (استكمال من غير ما يعيد تنزيل حاجة).
 *  - **التطبيق اتقفل في النص**: نفس الحكاية — الحالة على القرص هي المصدر.
 *  - **الإلغاء**: المستخدم يقدر يوقف، والملفات اللي خلصت بتفضل.
 *
 * وحدتين في نفس الوقت: [mutex] بيخلّيهم ورا بعض، فمفيش ملفين بيكتبوا على
 * نفس المسار ولا تقدّم بيتلخبط.
 */
class DownloadManager(
    private val store: AyahStore,
    private val fetcher: AudioFetcher,
    /** المساحة المتاحة. بتتعمل حقن عشان حالة «التخزين خلص» تتجرّب. */
    private val spaceAvailable: () -> Long = store::usableBytes,
) {

    private val mutex = Mutex()
    private val cancelled = ConcurrentHashMap.newKeySet<String>()

    suspend fun download(
        unit: DownloadUnit,
        items: List<DownloadItem>,
        onProgress: (DownloadProgress) -> Unit = {},
    ): DownloadProgress = mutex.withLock {
        cancelled.remove(unit.key)
        // بقايا تحميل قديم اتقطع: مش ملفات صالحة، بتتمسح.
        store.clearPartials()

        val total = items.size
        if (total == 0) {
            val empty = DownloadProgress(unit = unit, status = DownloadStatus.Done, total = 0)
            onProgress(empty)
            return@withLock empty
        }

        var completed = items.count { store.has(it) }
        var bytes = items.filter { store.has(it) }.sumOf { store.file(it).length() }
        val estimate = DownloadPlanner.estimateBytes(total)

        var progress = DownloadProgress(
            unit = unit,
            status = DownloadStatus.Downloading,
            completed = completed,
            total = total,
            bytesOnDisk = bytes,
            bytesTotal = estimate,
        )
        onProgress(progress)

        for (item in items) {
            if (store.has(item)) continue

            if (cancelled.contains(unit.key)) {
                progress = progress.copy(status = DownloadStatus.Cancelled)
                onProgress(progress)
                return@withLock progress
            }

            // مساحة قبل كل ملف، مش مرة واحدة في الأول: الملفات بتتحمّل
            // واحدة واحدة والمتاح بيقل في النص.
            val available = spaceAvailable()
            val needed = DownloadPlanner.AVERAGE_AYAH_BYTES + DownloadPlanner.SPACE_MARGIN_BYTES
            if (available < needed) {
                progress = progress.copy(status = DownloadStatus.Failed, error = DownloadError.NoSpace(needed, available))
                onProgress(progress)
                return@withLock progress
            }

            val part = store.partFile(item)
            part.parentFile?.mkdirs()
            val written = try {
                fetcher.fetch(item.url, part)
            } catch (t: Throwable) {
                part.delete()
                progress = progress.copy(
                    status = DownloadStatus.Failed,
                    error = DownloadError.Network(t.message ?: "تعذّر التنزيل"),
                )
                onProgress(progress)
                return@withLock progress
            }

            if (written <= 0L || !part.isFile || part.length() <= 0L) {
                part.delete()
                progress = progress.copy(status = DownloadStatus.Failed, error = DownloadError.Corrupt(part.name))
                onProgress(progress)
                return@withLock progress
            }

            // الاسم النهائي بيتكتب بس بعد ما الملف يكتمل.
            if (!part.renameTo(store.file(item))) {
                part.delete()
                progress = progress.copy(status = DownloadStatus.Failed, error = DownloadError.Corrupt(part.name))
                onProgress(progress)
                return@withLock progress
            }

            completed += 1
            bytes += store.file(item).length()
            progress = progress.copy(completed = completed, bytesOnDisk = bytes)
            onProgress(progress)
        }

        progress = progress.copy(status = DownloadStatus.Done, bytesTotal = bytes)
        onProgress(progress)
        progress
    }

    /** بيمسح ملفات الوحدة ويرجّع المساحة اللي اتحررت. */
    fun delete(items: List<DownloadItem>): Long = store.delete(items)

    fun cancel(unit: DownloadUnit) {
        cancelled.add(unit.key)
    }

    /** اللي محتاج يتنزّل فعلاً (الملفات الموجودة بتتخطّى). */
    fun missing(items: List<DownloadItem>): List<DownloadItem> = items.filterNot { store.has(it) }

    fun bytesOnDisk(items: List<DownloadItem>): Long = items.filter { store.has(it) }.sumOf { store.file(it).length() }

    fun isComplete(items: List<DownloadItem>): Boolean = items.isNotEmpty() && items.all { store.has(it) }
}
