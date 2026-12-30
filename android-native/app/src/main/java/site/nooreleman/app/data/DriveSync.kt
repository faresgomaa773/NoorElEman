package site.nooreleman.app.data

import android.accounts.Account
import android.content.Context
import androidx.work.*
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import com.google.android.gms.tasks.Tasks
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.net.ssl.HttpsURLConnection

private val transfer = Mutex()
internal const val DRIVE_SCOPE = "https://www.googleapis.com/auth/drive.appdata"

internal fun chooseDriveAccount() = AuthorizationRequest.builder()
    .setRequestedScopes(listOf(Scope(DRIVE_SCOPE), Scope("openid"), Scope("https://www.googleapis.com/auth/userinfo.email")))
    .build()

internal suspend fun verifiedDriveEmail(token: String): String = withContext(Dispatchers.IO) {
    val connection = URL("https://openidconnect.googleapis.com/v1/userinfo").openConnection() as HttpsURLConnection
    try {
        connection.instanceFollowRedirects = false
        connection.connectTimeout = 15000
        connection.readTimeout = 15000
        connection.setRequestProperty("Authorization","Bearer $token")
        check(connection.responseCode == 200)
        val info = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        check(info.getBoolean("email_verified"))
        info.getString("email").also { require(it.isNotBlank()) }
    } finally { connection.disconnect() }
}

internal fun driveRequest(email: String) = AuthorizationRequest.builder()
    .setAccount(Account(email,"com.google"))
    .setRequestedScopes(listOf(Scope(DRIVE_SCOPE)))
    .build()

internal class DriveSync(private val context: Context) {
    val prefs = context.getSharedPreferences("google-link",Context.MODE_PRIVATE)
    val email get() = prefs.getString("email",null)
    private val store = JournalStore(context)

    companion object { private val linkLock = Any() }

    fun updateLink(account: String, device: String, status: String, restoredId: String? = null) {
        synchronized(linkLock) {
            if (email != account || prefs.getString("device",null) != device) return
            val edit = prefs.edit().putString("status",status)
            if (restoredId != null) edit.putString("id",restoredId)
            edit.apply()
        }
    }

    fun disconnect() = synchronized(linkLock) {
        prefs.edit().clear().apply()
        WorkManager.getInstance(context).cancelUniqueWork("reading-sync-now")
        WorkManager.getInstance(context).cancelUniqueWork("reading-sync")
    }

    fun requestSync() = synchronized(linkLock) {
        val device = prefs.getString("device",null) ?: return@synchronized
        val account = email ?: return@synchronized
        val network = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        updateLink(account,device,"المزامنة في الانتظار حتى يتوفر الاتصال")
        WorkManager.getInstance(context).enqueueUniqueWork("reading-sync-now", ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<ReadingWorker>().setConstraints(network)
                .setInputData(workDataOf("device" to device)).build())
        Unit
    }

    fun connect(account: String, id: String) = synchronized(linkLock) {
        require(account.isNotBlank() && store.find(id) != null)
        prefs.edit().clear().putString("email",account).putString("id",id)
            .putString("device",UUID.randomUUID().toString()).apply()
        val network = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork("reading-sync",
            ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
            PeriodicWorkRequestBuilder<ReadingWorker>(30,TimeUnit.MINUTES).setConstraints(network)
                .setInitialDelay(30,TimeUnit.MINUTES).build())
        requestSync()
    }

    // One snapshot per installation. A simultaneous writer cannot replace a different device's snapshot.
    fun sync(account: String, token: String, device: String) {
        fun active() = email == account && prefs.getString("device",null) == device
        fun request(path: String, body: String? = null, mime: String = "application/json"): String {
            check(active())
            val c = URL("https://www.googleapis.com/"+path).openConnection() as HttpsURLConnection
            try {
                c.instanceFollowRedirects = false
                c.connectTimeout = 15000
                c.readTimeout = 30000
                c.setRequestProperty("Authorization","Bearer $token")
                if (body != null) {
                    c.requestMethod = "POST"
                    if (path.contains("/files/")) c.setRequestProperty("X-HTTP-Method-Override","PATCH")
                    c.doOutput = true
                    c.setRequestProperty("Content-Type",mime)
                    c.outputStream.use { it.write(body.toByteArray()) }
                }
                check(c.responseCode in 200..299)
                return c.inputStream.bufferedReader().use { reader ->
                    val result = StringBuilder()
                    val buf = CharArray(8192)
                    while (true) {
                        val n = reader.read(buf)
                        if (n < 0) break
                        require(result.length + n <= 4194304)
                        result.append(buf,0,n)
                    }
                    result.toString()
                }
            } finally { c.disconnect() }
        }
        val id = requireNotNull(prefs.getString("id",null))
        val name = "noor-$device.json"
        val index = JSONObject(request("drive/v3/files?spaces=appDataFolder&q=trashed%3Dfalse&pageSize=1000&fields=nextPageToken,files(id,name)"))
        check(!index.has("nextPageToken"))
        val files = index.getJSONArray("files")
        var own: String? = null
        var previous: ReadingJournal? = null
        var remote: ReadingJournal? = null
        for (i in 0 until files.length()) {
            val f = files.getJSONObject(i)
            if (!f.getString("name").matches(Regex("noor-[a-f0-9-]{36}\\.json"))) continue
            val file = f.getString("id")
            require(file.matches(Regex("[A-Za-z0-9_-]+")))
            val data = ReadingJournal.parse(request("drive/v3/files/$file?alt=media"))
            if (f.getString("name") == name) { own = file; previous = data }
            remote = remote?.merge(data) ?: data
        }
        check(active())
        val source = remote
        if (source != null && source.id != id) {
            // New device: keep its original profile, store the cloud profile separately.
            val restored = store.find(source.id)?.merge(source) ?: source
            store.checkpoint(restored)
            check(active())
            updateLink(account,device,"تم استرجاع "+restored.name+"، اختره من تبديل ملف القراءة",source.id)
            return
        }
        val local = requireNotNull(store.find(id))
        val merged = source?.let { local.merge(it) } ?: local
        if (merged != previous) {
            val raw = merged.json()
            require(raw.length <= 4194304)
            if (own == null) {
                val boundary = UUID.randomUUID().toString()
                val meta = JSONObject().put("name",name).put("parents",org.json.JSONArray().put("appDataFolder"))
                val body = "--$boundary\r\nContent-Type: application/json; charset=UTF-8\r\n\r\n$meta\r\n--$boundary\r\nContent-Type: application/json\r\n\r\n$raw\r\n--$boundary--\r\n"
                request("upload/drive/v3/files?uploadType=multipart",body,"multipart/related; boundary=$boundary")
            } else request("upload/drive/v3/files/$own?uploadType=media",raw)
        }
        check(active())
        val latest = requireNotNull(store.find(id))
        if (latest != latest.merge(merged)) store.checkpoint(latest.merge(merged))
        updateLink(account,device,"آخر مزامنة · "+java.text.DateFormat.getDateTimeInstance().format(java.util.Date()))
    }
}

class ReadingWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context,params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        transfer.withLock { runTransfer() }
    }

    private fun runTransfer(): Result {
        val drive = DriveSync(applicationContext)
        val account = drive.email ?: return Result.success()
        val device = drive.prefs.getString("device",null) ?: return Result.success()
        val requested = inputData.getString("device")
        if (requested != null && requested != device) return Result.success()
        drive.updateLink(account,device,"جارٍ مزامنة ملف القراءة…")
        return try {
            val auth = Tasks.await(Identity.getAuthorizationClient(applicationContext).authorize(driveRequest(account)),45,TimeUnit.SECONDS)
            if (auth.hasResolution() || DRIVE_SCOPE !in auth.grantedScopes) {
                drive.updateLink(account,device,"أعد ربط Google لتجديد الإذن")
                Result.success()
            } else {
                drive.sync(account,requireNotNull(auth.accessToken),device)
                Result.success()
            }
        } catch (e: kotlinx.coroutines.CancellationException) { throw e }
        catch (_: Exception) {
            drive.updateLink(account,device,"تعذّرت المزامنة، سنعيد المحاولة")
            Result.retry()
        }
    }
}
