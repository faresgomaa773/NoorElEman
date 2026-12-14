package site.nooreleman.app.offline

import android.content.Context
import site.nooreleman.app.audio.AyahAudio
import java.io.File

/**
 * مكان ملفات الصوت المنزّلة، واللي المشغّل بيسأل عليه قبل ما يستخدم النت.
 *
 * لو الملف موجود وكامل، بنشغّله من القرص: التلاوة بتشتغل من غير شبكة خالص.
 */
object OfflineAudio {

    const val ROOT_DIR = "quran-audio"

    fun root(context: Context): File = File(context.filesDir, ROOT_DIR)

    fun store(context: Context, reciterId: String = AyahAudio.DEFAULT_RECITER): AyahStore =
        AyahStore(File(root(context), reciterId))

    fun file(context: Context, globalAyahNumber: Int, reciterId: String = AyahAudio.DEFAULT_RECITER): File =
        File(File(root(context), reciterId), "$globalAyahNumber${AyahStore.MP3_SUFFIX}")

    /** رابط الملف المحلي لو موجود وكامل، وإلا null (يعني هنستخدم النت). */
    fun localUri(context: Context, globalAyahNumber: Int, reciterId: String = AyahAudio.DEFAULT_RECITER): String? {
        val file = file(context, globalAyahNumber, reciterId)
        return if (file.isFile && file.length() > 0) file.toURI().toString() else null
    }
}
