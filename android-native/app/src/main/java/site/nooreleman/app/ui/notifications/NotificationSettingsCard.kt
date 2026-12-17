package site.nooreleman.app.ui.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import site.nooreleman.app.notifications.AlarmPreferences
import site.nooreleman.app.notifications.SoundMode
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorSpacing
import site.nooreleman.app.ui.theme.arabicDigits

/** كل اللي كارت الإشعارات محتاج يعرضه. */
data class NotificationUiState(
    val enabled: Boolean,
    val soundMode: SoundMode,
    val reminderMinutes: Int,
    /** مفيش منبّهات دقيقة: الإشعار ممكن يتأخر. */
    val degraded: Boolean,
    /** إذن الإشعارات نفسه مرفوض/مش مطلوب لسه. */
    val notificationsAllowed: Boolean,
    /** شرح توفير البطارية لسه ما اتقفلش. */
    val showBatteryHint: Boolean,
)

/** أسماء أوضاع الصوت بالعربي. */
fun SoundMode.arabicLabel(): String = when (this) {
    SoundMode.Silent -> "صامت"
    SoundMode.Alert -> "تنبيه"
    SoundMode.Adhan -> "أذان"
}

/** «بدون تذكير» بدل «٠ دقيقة». */
fun reminderLabel(minutes: Int): String =
    if (minutes == 0) "بدون تذكير" else "قبلها ${arabicDigits(minutes.toString())} دقيقة"

/**
 * كارت إعدادات إشعارات الصلاة.
 *
 * ليه البانرات دي موجودة: لو الصلاحية ناقصة، الإشعار ممكن يتأخر أو ميوصلش.
 * بدل ما الصلاة تفوت بصمت، الكارت بيقول للمستخدم بالظبط إيه الناقص وبيديه
 * زرار يوديه للمكان اللي يصلّحه فيه.
 */
@Composable
fun NotificationSettingsCard(
    state: NotificationUiState,
    onEnabledChange: (Boolean) -> Unit = {},
    onSoundModeChange: (SoundMode) -> Unit = {},
    onReminderChange: (Int) -> Unit = {},
    onOpenExactAlarmSettings: () -> Unit = {},
    onRequestNotifications: () -> Unit = {},
    onOpenBatterySettings: () -> Unit = {},
    onDismissBatteryHint: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NoorRadius.card))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(NoorRadius.card))
            .padding(NoorSpacing.lg)
            .testTag("notif-card"),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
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
                color = MaterialTheme.colorScheme.onSurface,
            )
            // المفتاح مايبنش «شغال» وإذن النظام مرفوض: المستخدم ميقدرش يشغّل
            // حاجة النظام مانعها. لمس المفتاح وقتها بيطلب الإذن.
            Switch(
                checked = state.enabled && state.notificationsAllowed,
                onCheckedChange = onEnabledChange,
                modifier = Modifier.heightIn(min = MinTouchTarget).testTag("notif-enabled"),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = MinTouchTarget)
                .clickable {
                    val next = SoundMode.entries[
                        (SoundMode.entries.indexOf(state.soundMode) + 1) % SoundMode.entries.size,
                    ]
                    onSoundModeChange(next)
                }
                .testTag("notif-sound"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("صوت التنبيه", style = MaterialTheme.typography.bodyMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = state.soundMode.arabicLabel(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("notif-sound-value"),
                )
                Spacer(Modifier.width(NoorSpacing.xs))
                Chevron(tag = "notif-sound-chevron")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = MinTouchTarget)
                .clickable {
                    val choices = AlarmPreferences.REMINDER_CHOICES
                    val index = choices.indexOf(state.reminderMinutes).coerceAtLeast(0)
                    onReminderChange(choices[(index + 1) % choices.size])
                }
                .testTag("notif-reminder"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("تذكير قبل الصلاة", style = MaterialTheme.typography.bodyMedium)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = reminderLabel(state.reminderMinutes),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("notif-reminder-value"),
                )
                Spacer(Modifier.width(NoorSpacing.xs))
                Chevron(tag = "notif-reminder-chevron")
            }
        }

        if (state.degraded) {
            Banner(
                text = "الإشعار ممكن يتأخر دقايق — فعّل المنبّهات الدقيقة للتنبيه في وقته.",
                action = "افتح الإعدادات",
                actionTag = "notif-fix-exact",
                onAction = onOpenExactAlarmSettings,
                tag = "notif-degraded",
            )
        }

        if (!state.notificationsAllowed) {
            Banner(
                text = "الإشعارات مقفولة للتطبيق، فمش هيوصلك تنبيه.",
                action = "اسمح بالإشعارات",
                actionTag = "notif-fix-permission",
                onAction = onRequestNotifications,
                tag = "notif-blocked",
            )
        }

        if (state.showBatteryHint) {
            Column(
                modifier = Modifier.fillMaxWidth().testTag("notif-battery-hint"),
                verticalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
            ) {
                Text(
                    text = "توفير البطارية على شاومي وسامسونج بيأخر الإشعارات. لو التنبيه بيتأخر، " +
                        "استثني التطبيق من توفير البطارية.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onOpenBatterySettings,
                        modifier = Modifier.heightIn(min = MinTouchTarget).testTag("notif-battery-settings"),
                    ) { Text("إعدادات التطبيق") }
                    Spacer(Modifier.height(NoorSpacing.xs))
                    TextButton(
                        onClick = onDismissBatteryHint,
                        modifier = Modifier.heightIn(min = MinTouchTarget).testTag("notif-battery-dismiss"),
                    ) { Text("فهمت") }
                }
            }
        }

        Text(
            text = "التنبيهات بتتجدول على الجهاز بدون نت، وبتتظبط تاني بعد إعادة التشغيل.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun Banner(
    text: String,
    action: String,
    actionTag: String,
    onAction: () -> Unit,
    tag: String,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NoorRadius.chip))
            .background(MaterialTheme.colorScheme.errorContainer)
            .padding(NoorSpacing.md)
            .testTag(tag),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
        )
        TextButton(
            onClick = onAction,
            modifier = Modifier.heightIn(min = MinTouchTarget).testTag(actionTag),
        ) { Text(action) }
    }
}

/** سهم صغير في آخر الصفوف اللي بتتغيّر بالضغط (‹ = اتجاه أعمق في RTL). */
@Composable
private fun Chevron(tag: String) {
    Text(
        text = "‹",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.testTag(tag),
    )
}
