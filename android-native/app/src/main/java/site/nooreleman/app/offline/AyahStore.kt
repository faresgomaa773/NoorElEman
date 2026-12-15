package site.nooreleman.app.offline

import java.io.File

/**
 * مكان ملفات الصوت على القرص: `files/quran-audio/<القارئ>/<رقم الآية>.mp3`.
 *
 * قاعدة واحدة بتحمي من كل حالات القطع: الملف بيتكتب باسم `.part` وبعد ما
 * يكتمل بيتغيّر اسمه. يعني أي `.part` على القرص = تحميل اتقطع (تطبيق اتقفل
 * أو الشبكة قطعت)، وبيتمسح في أول تشغيل تاني. والملف اللي اسمه `.mp3`
 * بيبقى كامل دايمًا، فمفيش تشغيل لملف نصّه ناقص.
 */
class AyahStore(private val root: File) {

    constructor(baseDir: File, reciterId: String) : this(File(baseDir, reciterId))

    fun file(item: DownloadItem): File = File(root, DownloadPlanner.fileName(item))

    fun partFile(item: DownloadItem): File = File(root, DownloadPlanner.fileName(item) + PART_SUFFIX)

    /** ملف آية برقمها في المصحف كله، من غير ما نعرف سورتها. */
    fun fileForGlobal(globalAyahNumber: Int): File = File(root, "$globalAyahNumber$MP3_SUFFIX")

    fun has(item: DownloadItem): Boolean {
        val file = file(item)
        return file.isFile && file.length() > 0
    }

    fun sizeBytes(): Long = root.listFiles()?.filter { it.isFile && it.name.endsWith(MP3_SUFFIX) }?.sumOf { it.length() } ?: 0L

    fun count(): Int = root.listFiles()?.count { it.isFile && it.name.endsWith(MP3_SUFFIX) } ?: 0

    /** بيمسح ملفات الوحدة دي بس، وبيرجّع المساحة اللي اتحررت. */
    fun delete(items: List<DownloadItem>): Long {
        var freed = 0L
        items.forEach { item ->
            listOf(file(item), partFile(item)).forEach { f ->
                if (f.isFile) {
                    freed += f.length()
                    f.delete()
                }
            }
        }
        return freed
    }

    /** بيمسح بقايا التحميلات اللي اتقطعت. بيرجّع عدد الملفات اللي اتمسحت. */
    fun clearPartials(): Int {
        val parts = root.listFiles()?.filter { it.isFile && it.name.endsWith(PART_SUFFIX) } ?: return 0
        parts.forEach { it.delete() }
        return parts.size
    }

    /** المساحة المتاحة على نفس القسم اللي بنكتب فيه. */
    fun usableBytes(): Long {
        root.mkdirs()
        return root.usableSpace
    }

    fun exists(): Boolean = root.isDirectory

    companion object {
        const val MP3_SUFFIX = ".mp3"
        const val PART_SUFFIX = ".part"
    }
}
