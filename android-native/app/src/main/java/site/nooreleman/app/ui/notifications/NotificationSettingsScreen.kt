package site.nooreleman.app.ui.notifications

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.core.app.NotificationManagerCompat
import site.nooreleman.app.notifications.NotificationSettings
import site.nooreleman.app.notifications.PrayerAlarmScheduler
import site.nooreleman.app.notifications.PrayerNotificationScheduler
import site.nooreleman.app.notifications.SoundMode
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorSpacing

/** شاشة إعدادات إشعارات الصلاة (بدون منطق: العرض بس، عشان تتختبر). */
@Composable
fun NotificationSettingsScreen(
    state: NotificationUiState,
    onEnabledChange: (Boolean) -> Unit = {},
    onSoundModeChange: (SoundMode) -> Unit = {},
    onReminderChange: (Int) -> Unit = {},
    onOpenExactAlarmSettings: () -> Unit = {},
    onRequestNotifications: () -> Unit = {},
    onOpenBatterySettings: () -> Unit = {},
    onDismissBatteryHint: () -> Unit = {},
    onBack: () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(NoorSpacing.screen)
            .testTag("screen-notifications"),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.md),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "إشعارات الصلاة",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            TextButton(
                onClick = onBack,
                modifier = Modifier.heightIn(min = MinTouchTarget).testTag("notif-back"),
            ) { Text("رجوع") }
        }

        NotificationSettingsCard(
            state = state,
            onEnabledChange = onEnabledChange,
            onSoundModeChange = onSoundModeChange,
            onReminderChange = onReminderChange,
            onOpenExactAlarmSettings = onOpenExactAlarmSettings,
            onRequestNotifications = onRequestNotifications,
            onOpenBatterySettings = onOpenBatterySettings,
            onDismissBatteryHint = onDismissBatteryHint,
        )
    }
}

/** قراءة الحالة من التفضيلات + النظام. */
internal fun notificationUiState(context: Context, settings: NotificationSettings): NotificationUiState {
    // «متدهور» بيتاخد من نتيجة الجدولة الفعلية (ScheduleReport) مش من تفضيل
    // محفوظ: لو النظام رفض المنبّهات الدقيقة، الجدولة نفسها هي اللي بتقول.
    val report = PrayerNotificationScheduler.refresh(context)
    return NotificationUiState(
        enabled = settings.enabled,
        soundMode = settings.soundMode,
        reminderMinutes = settings.reminderMinutes,
        degraded = settings.enabled && report.degraded,
        notificationsAllowed = NotificationManagerCompat.from(context).areNotificationsEnabled(),
        showBatteryHint = !settings.batteryHintDismissed,
    )
}

/**
 * المسار: بيقرا التفضيلات، بيحفظ أي تغيير، وبيعيد الجدولة فورًا.
 *
 * إذن الإشعارات بيتطلب **لما المستخدم يشغّل الإشعارات** (سياق واضح)، ولو
 * رفضه الشاشة بتفضل تقول إن الإشعارات مقفولة وإزاي يفعّلها من إعدادات النظام.
 */
@Composable
fun NotificationSettingsRoute(
    settings: NotificationSettings? = null,
    onBack: () -> Unit = {},
) {
    val context = LocalContext.current
    val store = remember(context) { settings ?: NotificationSettings.open(context) }
    var state by remember(store) { mutableStateOf(notificationUiState(context, store)) }

    // notificationUiState بيعيد الجدولة بنفسه وبيقرا النتيجة، فمفيش جدولة مكررة.
    fun refresh() {
        state = notificationUiState(context, store)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { refresh() }

    NotificationSettingsScreen(
        state = state,
        onEnabledChange = { enabled ->
            store.enabled = enabled
            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !NotificationManagerCompat.from(context).areNotificationsEnabled()
            ) {
                permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
            refresh()
        },
        onSoundModeChange = { mode ->
            store.soundMode = mode
            refresh()
        },
        onReminderChange = { minutes ->
            store.reminderMinutes = minutes
            refresh()
        },
        onOpenExactAlarmSettings = {
            openSystemSettings(
                context,
                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")),
            )
        },
        onRequestNotifications = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            } else {
                openSystemSettings(
                    context,
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                )
            }
        },
        onOpenBatterySettings = {
            openSystemSettings(
                context,
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")),
            )
        },
        onDismissBatteryHint = {
            store.batteryHintDismissed = true
            state = notificationUiState(context, store)
        },
        onBack = onBack,
    )
}

/** فتح إعدادات النظام، ومن غير كراش لو الشاشة مش موجودة على الجهاز. */
private fun openSystemSettings(context: Context, intent: Intent) {
    runCatching {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }.onFailure {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }
}
