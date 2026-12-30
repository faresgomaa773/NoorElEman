package site.nooreleman.app.ui.profile

import android.app.Activity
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
    val resolution = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {
        try {
            check(it.resultCode == Activity.RESULT_OK && pending.isNotEmpty() && profile == j.id)
            val result = Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(it.data)
            check(result.accessToken != null)
            drive.connect(pending,profile)
        } catch (_: Exception) { message = "لم يتم ربط الحساب." }
        pending = ""
    }
    if (account != null) {
        Text(account.orEmpty())
        Text(status ?: "بانتظار الاتصال للمزامنة")
        Text("ملف المزامنة · "+drive.prefs.getString("id","").orEmpty().take(6))
        TextButton({
            drive.disconnect()
            account = null
            scope.launch { runCatching { CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest()) } }
            message = "تم فصل الجهاز. النسخة السحابية باقية في Drive."
        }) { Text("تسجيل الخروج وإيقاف المزامنة") }
    } else if (client == "disabled") {
        Text("دخول Google غير مفعّل في نسخة التجربة. يمكنك استخدام خيار المزامنة بملف أدناه.")
    } else {
        Text("بالربط تسمح بمزامنة الاسم والختمة وسجل القراءة تلقائيًا مع مجلد التطبيق الخاص في Google Drive. لو فيه ملف سابق هنسترجعه بشكل منفصل.")
        OutlinedButton({
            signingIn = true
            profile = j.id
            scope.launch {
                try {
                    message = ""
                    val option = GetSignInWithGoogleOption.Builder(client).build()
                    val credential = CredentialManager.create(context).getCredential(context,
                        GetCredentialRequest.Builder().addCredentialOption(option).build()).credential as CustomCredential
                    check(currentProfile == profile)
                    pending = GoogleIdTokenCredential.createFrom(credential.data).id
                    val result = Identity.getAuthorizationClient(context).authorize(driveRequest(pending)).await()
                    check(currentProfile == profile)
                    if (result.hasResolution()) {
                        resolution.launch(IntentSenderRequest.Builder(requireNotNull(result.pendingIntent)).build())
                    } else {
                        check(result.accessToken != null && j.id == profile)
                        drive.connect(pending,profile)
                        pending = ""
                    }
                } catch (_: Exception) { pending = ""; message = "لم يكتمل الدخول. تحقق من حساب Google وإذن Drive." }
                finally { signingIn = false }
            }
        },enabled = !signingIn && pending.isEmpty()) { Text("تسجيل الدخول باستخدام Google") }
    }
    if (message.isNotEmpty()) Text(message)
}
