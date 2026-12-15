package site.nooreleman.app.ui.adhan

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import site.nooreleman.app.adhan.AdhanCatalog
import site.nooreleman.app.adhan.AdhanDevice
import site.nooreleman.app.adhan.AdhanScheduler
import site.nooreleman.app.adhan.AdhanSound
import site.nooreleman.app.data.AdhanPreferences
import java.time.Instant

/**
 * مسار «اختار أذانك»: بيقرا القائمة والاختيار المحفوظ، وبيحفظ أي تغيير،
 * وبيجدول المنبّه من جديد بعد أي تغيير في الاختيار.
 *
 * الملف من جهاز المستخدم بيتاخد بإذن قراءة دائم (`takePersistableUriPermission`)،
 * عشان يفضل شغال بعد ما التطبيق يتقفل ويتفتح.
 */
@Composable
fun AdhanSettingsRoute(
    preferences: AdhanPreferences = AdhanPreferences.open(LocalContext.current),
    onOpenPermissions: () -> Unit = {},
) {
    val context = LocalContext.current
    var sounds by remember { mutableStateOf(AdhanCatalog.load(context).sounds) }
    var selection by remember { mutableStateOf(preferences.selection) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (e: SecurityException) {
                // بعض المنتقيات مش بتدي إذن دائم؛ بنكمل بالـURI زي ما هو.
            }
            preferences.selectCustomFile(uri.toString())
            selection = preferences.selection
            reschedule(context)
        }
    }

    val state = AdhanSettingsUi.state(
        sounds = sounds,
        selection = selection,
        fileExists = { exists(context, it) },
    )

    AdhanSettingsScreen(
        state = state,
        onSelect = { id ->
            preferences.selectSound(id)
            selection = preferences.selection
            reschedule(context)
        },
        onPickFromDevice = { picker.launch(arrayOf("audio/*")) },
        onClearCustom = {
            preferences.clearCustomFile()
            selection = preferences.selection
            reschedule(context)
        },
        onOpenPermissions = onOpenPermissions,
    )
}

/** مسار شاشة الأذونات: بيقرا حالة الجهاز دلوقتي، والزرار بيفتح إعدادات النظام. */
@Composable
fun AdhanPermissionsRoute() {
    val context = LocalContext.current
    var readiness by remember { mutableStateOf(AdhanDevice.readiness(context)) }
    AdhanPermissionsScreen(
        readiness = readiness,
        onOpen = { action ->
            AdhanSettingsIntents.open(context, action)
            readiness = AdhanDevice.readiness(context)
        },
    )
}

/** أي تغيير في الاختيار بيعيد جدولة المنبّه الجاي فورًا. */
private fun reschedule(context: Context) {
    try {
        AdhanScheduler.scheduleNext(context, Instant.now())
    } catch (e: Exception) {
        // الجدولة بتتحاول تاني لما التطبيق يتفتح أو بعد المنبّه الجاي.
    }
}

/** هل الملف موجود: أصل من أصول التطبيق، أو ملف على الجهاز. */
internal fun exists(context: Context, path: String): Boolean =
    if (path.startsWith("content://") || path.startsWith("file://")) {
        try {
            context.contentResolver.openAssetFileDescriptor(Uri.parse(path), "r")?.use { true } ?: false
        } catch (e: Exception) {
            false
        }
    } else {
        try {
            context.assets.openFd(path).use { true }
        } catch (e: Exception) {
            false
        }
    }

/** الأصوات المعروضة في الشاشة من غير الأصول. */
internal fun displayable(sounds: List<AdhanSound>): List<AdhanSound> = sounds
