package site.nooreleman.app.ui.tasbih

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import site.nooreleman.app.data.TasbihCounter
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorSpacing

/**
 * شاشة السبحة: نفس [TasbihCounterCard] المستخدمة في التصميم، بس في شاشة
 * كاملة بمسار خاص بيها. العدّاد بيتحفظ في SharedPreferences
 * ([TasbihCounter]) فمش بيضيع لو الشاشة اتقفلت أو العملية اتقتلت.
 */
@Composable
fun TasbihScreen(
    counter: TasbihCounter,
    onBack: () -> Unit = {},
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("screen-tasbih")
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = NoorSpacing.screen),
            verticalArrangement = Arrangement.spacedBy(NoorSpacing.md),
        ) {
            Text(
                text = "السبحة",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .padding(top = NoorSpacing.xxl)
                    .testTag("tasbih-title"),
            )
            TextButton(
                onClick = onBack,
                modifier = Modifier
                    .heightIn(min = MinTouchTarget)
                    .testTag("tasbih-back"),
            ) { Text("رجوع") }
            TasbihCounterCard(
                counter = counter,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = NoorSpacing.xl),
            )
        }
    }
}
