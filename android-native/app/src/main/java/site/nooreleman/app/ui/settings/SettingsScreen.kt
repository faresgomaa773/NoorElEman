package site.nooreleman.app.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import site.nooreleman.app.prayer.CalculationMethodId
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorSpacing
import site.nooreleman.app.ui.theme.arabicDigits

/**
 * حالة شاشة الإعدادات كأرقام ونصوص جاهزة للعرض.
 * الشاشة نفسها مش بتقرأ تفضيلات ولا بتكتب: بتستقبل الحالة وترجّع الأحداث.
 */
data class SettingsUiState(
    val method: CalculationMethodId,
    val cityName: String,
    val fontStep: Int,
    val fontStepCount: Int,
    val adhanOffsetMinutes: Int,
) {
    /** «بدون إزاحة» بدل «٠ دقيقة» عشان المستخدم يفهم إن مفيش تعديل. */
    val adhanOffsetLabel: String
        get() = when {
            adhanOffsetMinutes == 0 -> "بدون إزاحة"
            adhanOffsetMinutes > 0 -> "${arabicDigits(adhanOffsetMinutes.toString())} دقيقة بعد الوقت"
            else -> "${arabicDigits((-adhanOffsetMinutes).toString())} دقيقة قبل الوقت"
        }

    val fontStepLabel: String
        get() = "${arabicDigits((fontStep + 1).toString())} من ${arabicDigits(fontStepCount.toString())}"

    val canDecreaseFont: Boolean get() = fontStep > 0
    val canIncreaseFont: Boolean get() = fontStep < fontStepCount - 1
    val canDecreaseOffset: Boolean get() = adhanOffsetMinutes > -15
    val canIncreaseOffset: Boolean get() = adhanOffsetMinutes < 15
}

/** الإجراءات اللي الشاشة بتبلّغ عنها، واللي بيحددها صاحب الشاشة. */
class SettingsActions(
    val onMethodChange: (CalculationMethodId) -> Unit,
    val onCityClick: () -> Unit,
    val onFontStepChange: (Int) -> Unit,
    val onOffsetChange: (Int) -> Unit,
)

/**
 * شاشة الإعدادات: كل صف بيعرض القيمة الحالية، واللي بيتغيّر بيرجع للـcallbacks.
 *
 * الإشعارات مش مفعّلة في النسخة دي، فالصف بيقول كده بصراحة ومش بيقبل ضغط،
 * بدل ما يبقى مفتاح بيكدب إنه بيحفظ حاجة.
 */
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    actions: SettingsActions,
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("screen-settings")
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                // مساحة فوق زيادة: في اللقطة الأولى العنوان كان بيتقص من فوق.
                .padding(start = NoorSpacing.md, end = NoorSpacing.md, top = NoorSpacing.lg, bottom = NoorSpacing.md),
            verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
        ) {
            Spacer(Modifier.height(24.dp))
            Text(
                text = "الإعدادات",
                // includeFontPadding: همزة «الإعدادات» بتطلع فوق صندوق السطر،
                // ومن غير الحشو بتتقص من فوق في اللقطة.
                style = MaterialTheme.typography.headlineSmall.copy(
                    lineHeight = 32.sp,
                    platformStyle = PlatformTextStyle(includeFontPadding = true),
                ),
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.testTag("settings-title"),
            )
            Text(
                text = "كل حاجة هنا بتتحفظ على الجهاز، من غير حساب ولا نت.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            SettingRow(
                tag = "settings-method",
                title = "طريقة الحساب",
                value = state.method.label,
                onClick = {
                    val next = CalculationMethodId.entries[
                        (CalculationMethodId.entries.indexOf(state.method) + 1) % CalculationMethodId.entries.size,
                    ]
                    actions.onMethodChange(next)
                },
            )
            SettingRow(
                tag = "settings-city",
                title = "المدينة",
                value = state.cityName,
                onClick = actions.onCityClick,
            )
            StepperRow(
                tag = "settings-font",
                title = "حجم خط المصحف",
                value = state.fontStepLabel,
                canDecrease = state.canDecreaseFont,
                canIncrease = state.canIncreaseFont,
                onDecrease = { actions.onFontStepChange(state.fontStep - 1) },
                onIncrease = { actions.onFontStepChange(state.fontStep + 1) },
            )
            StepperRow(
                tag = "settings-offset",
                title = "إزاحة الأذان",
                value = state.adhanOffsetLabel,
                canDecrease = state.canDecreaseOffset,
                canIncrease = state.canIncreaseOffset,
                onDecrease = { actions.onOffsetChange(state.adhanOffsetMinutes - 1) },
                onIncrease = { actions.onOffsetChange(state.adhanOffsetMinutes + 1) },
            )
            SettingRow(
                tag = "settings-notifications",
                title = "الإشعارات",
                value = "مش متاحة في النسخة دي",
                onClick = null,
            )

            Text(
                text = "المواقيت محسوبة على الجهاز. الطريقة الافتراضية أم القرى، وتقدر تغيّرها.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = NoorSpacing.md)
                    .testTag("settings-footer"),
            )
        }
    }
}

@Composable
private fun SettingRow(
    tag: String,
    title: String,
    value: String,
    onClick: (() -> Unit)?,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget)
            .clip(RoundedCornerShape(NoorRadius.chip))
            .background(MaterialTheme.colorScheme.surface)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = NoorSpacing.md, vertical = NoorSpacing.sm)
            .testTag(tag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = if (onClick == null) {
                MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                MaterialTheme.colorScheme.primary
            },
            modifier = Modifier.testTag("$tag-value"),
        )
    }
}

@Composable
private fun StepperRow(
    tag: String,
    title: String,
    value: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = MinTouchTarget)
            .clip(RoundedCornerShape(NoorRadius.chip))
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = NoorSpacing.md, vertical = NoorSpacing.sm)
            .testTag(tag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm)) {
            StepButton(tag = "$tag-minus", label = "−", enabled = canDecrease, onClick = onDecrease)
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag("$tag-value"),
            )
            StepButton(tag = "$tag-plus", label = "+", enabled = canIncrease, onClick = onIncrease)
        }
    }
}

@Composable
private fun StepButton(tag: String, label: String, enabled: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .heightIn(min = MinTouchTarget)
            .clip(RoundedCornerShape(NoorRadius.chip))
            .background(
                if (enabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
            )
            .then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = NoorSpacing.md, vertical = NoorSpacing.xs)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = if (enabled) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}
