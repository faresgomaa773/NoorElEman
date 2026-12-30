package site.nooreleman.app.ui.profile

import android.app.Activity
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.google.android.gms.auth.api.identity.AuthorizationResult
import android.content.SharedPreferences
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.*
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.*
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import site.nooreleman.app.R
import site.nooreleman.app.data.*

@Composable
internal fun GooglePanel(j: ReadingJournal) {
    val context = LocalContext.current
    val client = androidx.compose.ui.res.stringResource(R.string.google_web_id)
    val drive = remember { DriveSync(context.applicationContext) }
    val scope = rememberCoroutineScope()
    val currentProfile by rememberUpdatedState(j.id)
    var signingIn by remember { mutableStateOf(false) }
    var pending by rememberSaveable { mutableStateOf("") }
    var profile by rememberSaveable { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var account by remember { mutableStateOf(drive.email) }
    var status by remember { mutableStateOf(drive.prefs.getString("status",null)) }
    DisposableEffect(drive) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { prefs,_ ->
            account = drive.email
            status = prefs.getString("status",null)
        }
        drive.prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { drive.prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val direct = client == "disabled"

    suspend fun finish(result: AuthorizationResult) {
        check(DRIVE_SCOPE in result.grantedScopes)
        val token = requireNotNull(result.accessToken)
        val address = if (direct) verifiedDriveEmail(token) else pending
        check(currentProfile == profile && drive.email == null && address.isNotBlank())
        drive.connect(address, profile)
        message = ""
    }

    fun attempt(action: suspend () -> Unit) {
        signingIn = true
        message = ""
        scope.launch {
            try {
                action()
            } catch (cancel: kotlinx.coroutines.CancellationException) {
                throw cancel
            } catch (failure: Exception) {
                pending = ""
                message = if ((failure as? com.google.android.gms.common.api.ApiException)?.statusCode == 10)
                    "يتطلب الربط تسجيل حزمة التطبيق وشهادة التوقيع في Google Cloud."
                else "لم يكتمل الربط. تحقق من اتصالك وإذن Google Drive ثم أعد المحاولة."
            } finally { signingIn = false }
        }
    }

    val resolution = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { response ->
        if (response.resultCode != Activity.RESULT_OK) {
            pending = ""
            message = "أُلغي الربط. ملفك المحلي لم يتغير."
        } else attempt {
            check(pending.isNotEmpty() && currentProfile == profile)
            finish(Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(response.data))
            pending = ""
        }
    }
    if (account != null) {
        Text(account.orEmpty(), style = MaterialTheme.typography.titleMedium)
        Text(status ?: "بانتظار الاتصال للمزامنة", color = MaterialTheme.colorScheme.primary)
        val linked = drive.prefs.getString("id",null)
        Text(if (linked == j.id) "تتم مزامنة هذا الملف تلقائيًا كل نصف ساعة تقريبًا"
            else "المزامنة مرتبطة بملف آخر على الجهاز. اختر الملف المرتبط من حسابي.")
        val busy = status?.startsWith("جارٍ") == true
        if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
        OutlinedButton({ drive.requestSync() }, Modifier.fillMaxWidth().testTag("sync-now"),
            enabled = !busy && linked == j.id) { Text("مزامنة الآن") }
        TextButton({
            drive.disconnect()
            account = null
            scope.launch { runCatching { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) } }
            message = "تم فصل الجهاز. النسخة السحابية باقية في Drive."
        }) { Text("تسجيل الخروج وإيقاف المزامنة") }
    } else {
        Text("اختر حساب Google لمزامنة الاسم والختمة وسجل القراءة في مجلد التطبيق الخاص على Drive. نستخدم بريدك لتحديد الحساب، ونستعيد الملف السابق بشكل منفصل.")
        Button({
            profile = j.id
            attempt {
                val request = if (direct) {
                    pending = "drive"
                    chooseDriveAccount()
                } else {
                    val option = GetSignInWithGoogleOption.Builder(client).build()
                    val credential = CredentialManager.create(context).getCredential(context,
                        GetCredentialRequest.Builder().addCredentialOption(option).build()).credential as CustomCredential
                    pending = GoogleIdTokenCredential.createFrom(credential.data).id
                    driveRequest(pending)
                }
                check(currentProfile == profile)
                val result = Identity.getAuthorizationClient(context).authorize(request).await()
                check(currentProfile == profile)
                if (result.hasResolution()) {
                    resolution.launch(IntentSenderRequest.Builder(requireNotNull(result.pendingIntent)).build())
                } else {
                    finish(result)
                    pending = ""
                }
            }
        },Modifier.fillMaxWidth().testTag("google-connect"), enabled = !signingIn && pending.isEmpty()) {
            Text(when {
                signingIn -> "جارٍ الاتصال…"
                direct -> "ربط حساب Google Drive"
                else -> "تسجيل الدخول باستخدام Google"
            })
        }
    }
    if (message.isNotEmpty()) Text(message)
}
