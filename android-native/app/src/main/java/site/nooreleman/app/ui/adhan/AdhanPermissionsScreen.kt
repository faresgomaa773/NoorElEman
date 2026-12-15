package site.nooreleman.app.ui.adhan

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import site.nooreleman.app.adhan.AdhanReadiness
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorSpacing

/**
 * شاشة المشي على الأذونات: كل إذن ناقص بشرحه وزرار بيفتح إعدادات النظام
 * المخصوصة بيه — مش زرار عام بيرمي المستخدم في إعدادات التطبيق ويسيبه يدوّر.
 */
@Composable
fun AdhanPermissionsScreen(
    readiness: AdhanReadiness,
    onOpen: (AdhanSettingsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows = AdhanPermissionsUi.rows(readiness)
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(NoorSpacing.screen)
            .testTag("screen-adhan-permissions"),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.md),
    ) {
        Text(
            text = "أذونات الأذان",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.testTag("adhan-permissions-title"),
        )
        Text(
            text = AdhanPermissionsUi.summary(readiness),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.testTag("adhan-permissions-summary"),
        )

        rows.forEach { row ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(NoorRadius.card))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(NoorRadius.card))
                    .padding(NoorSpacing.md)
                    .testTag("adhan-permission-${row.step.name.lowercase()}"),
                verticalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
            ) {
                Text(
                    text = row.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = row.explanation,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(NoorSpacing.xs))
                Button(
                    onClick = { onOpen(row.action) },
                    modifier = Modifier
                        .heightIn(min = MinTouchTarget)
                        .testTag("adhan-permission-open-${row.step.name.lowercase()}"),
                ) {
                    Text(if (row.blocking) "افتح الإعدادات" else "تحسين اختياري")
                }
            }
        }
    }
}

/**
 * نوايا إعدادات النظام لكل إذن. مفصولة عن الكومبوزبل عشان تتقرا وتتختبر.
 *
 * كل نية بتودّي المستخدم على الشاشة اللي فيها المفتاح بالظبط، ومعاها fallback
 * لإعدادات التطبيق لو الشاشة دي مش موجودة على الجهاز.
 */
object AdhanSettingsIntents {

    fun intent(context: Context, action: AdhanSettingsAction): Intent {
        val packageUri = Uri.fromParts("package", context.packageName, null)
        return when (action) {
            AdhanSettingsAction.Notifications ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                } else {
                    appDetails(context)
                }

            AdhanSettingsAction.ExactAlarms ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).setData(packageUri)
                } else {
                    appDetails(context)
                }

            AdhanSettingsAction.BatteryOptimization ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).setData(packageUri)
                } else {
                    appDetails(context)
                }
        }
    }

    /** بيفتح الإعدادات، وبيرجع false لو مفيش شاشة تقبل النية. */
    fun open(context: Context, action: AdhanSettingsAction): Boolean = try {
        context.startActivity(intent(context, action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        try {
            context.startActivity(appDetails(context).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (e2: ActivityNotFoundException) {
            false
        }
    }

    private fun appDetails(context: Context): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            .setData(Uri.fromParts("package", context.packageName, null))
}
