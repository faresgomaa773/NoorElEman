package site.nooreleman.app.offline

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * التنزيل الحقيقي لملف آية من نفس الـCDN اللي الموقع بيستخدمه.
 *
 * بيكتب في الملف اللي [DownloadManager] بيديهوله (اللي اسمه `.part`)،
 * وبيرجّع عدد البايتات المكتوبة. أي كود غير 2xx = خطأ، مش ملف فاضي.
 */
object HttpAudioFetcher : AudioFetcher {

    override suspend fun fetch(url: String, target: File): Long = withContext(Dispatchers.IO) {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("Accept", "audio/mpeg,*/*")
        }
        try {
            val code = connection.responseCode
            if (code != 200 || connection.contentType?.startsWith("text/", true) == true) throw IOException("HTTP $code")
            connection.inputStream.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            }
            val length = connection.contentLengthLong
            if (target.length() == 0L || (length >= 0 && target.length() != length)) throw IOException("Incomplete audio")
            target.length()
        } finally {
            connection.disconnect()
        }
    }

    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 30_000
}
