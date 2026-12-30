package site.nooreleman.app.data

import android.content.Context
import android.net.Uri
import androidx.work.*
import java.util.concurrent.TimeUnit

class DocumentWorker(context: Context, params: WorkerParameters) : Worker(context,params) {
    override fun doWork(): Result {
        val id = inputData.getString("profile") ?: return Result.failure()
        val store = JournalStore(applicationContext)
        val uri = store.linked(id) ?: return Result.success()
        val prefs = applicationContext.getSharedPreferences("document-auto",0)
        fun allowed() = !isStopped && store.linked(id) == uri && enabled(applicationContext,id,uri)
        if (!allowed()) return Result.success()
        return try {
            synchronized(documentLock) {
                val file = JournalFile(applicationContext,uri)
                val remote = file.read()
                val merged = requireNotNull(store.find(id)).merge(remote)
                check(allowed())
                store.checkpoint(merged)
                if (merged != remote) {
                    check(file.read() == remote && allowed())
                    file.write(merged)
                }
            }
            prefs.edit().putString("last-$id","تمت المزامنة · "+java.text.DateFormat.getDateTimeInstance().format(java.util.Date())).apply()
            Result.success()
        } catch (_: Exception) {
            prefs.edit().putString("last-$id","تعذّرت المزامنة. راجع الملف وصلاحياته.").apply()
            Result.retry()
        }
    }

    companion object {
        internal val documentLock = Any()
        fun enabled(context: Context,id: String,uri: Uri?) =
            uri != null && context.getSharedPreferences("document-auto",0).getString(id,null) == uri.toString()
        fun set(context: Context,id: String,uri: Uri?) {
            val manager = WorkManager.getInstance(context)
            val name = "document-$id"
            context.getSharedPreferences("document-auto",0).edit().putString(id,uri?.toString()).remove("last-$id").apply()
            if (uri == null) manager.cancelUniqueWork(name)
            else manager.enqueueUniquePeriodicWork(name,ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
                PeriodicWorkRequestBuilder<DocumentWorker>(30,TimeUnit.MINUTES)
                    .setInputData(workDataOf("profile" to id))
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build())
        }
    }
}
