package site.nooreleman.app.ui.quran

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import site.nooreleman.app.ui.theme.*
import kotlin.random.Random

/** A practice round uses the bundled database only and never submits account points. */
@Composable
internal fun QuizScreen(back: () -> Unit) {
    val context = LocalContext.current
    var seed by rememberSaveable { mutableIntStateOf(Random.nextInt()) }
    var index by rememberSaveable(seed) { mutableIntStateOf(0) }
    var correct by rememberSaveable(seed) { mutableIntStateOf(0) }
    var answer by rememberSaveable(seed,index) { mutableIntStateOf(-1) }
    val data = rememberLoaded(seed) { QuranData.surahs(context) }
    val palette = NoorTheme.palette
    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(NoorSpacing.screen),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.md)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("مسابقة السور",Modifier.weight(1f),style = MaterialTheme.typography.headlineSmall)
            TextButton(onClick = back) { Text("رجوع") }
        }
        when(data) {
            LoadState.Loading -> CircularProgressIndicator()
            is LoadState.Failed -> Button({ seed++ }) { Text("إعادة المحاولة") }
            is LoadState.Ready -> {
                val deck = remember(seed,data) { data.value.shuffled(Random(seed)).take(5) }
                if (index >= deck.size) {
                    Text(arabicDigits("نتيجتك $correct من ${deck.size}"), style = MaterialTheme.typography.headlineMedium)
                    Button({ seed++ },Modifier.fillMaxWidth()) { Text("جولة جديدة") }
                } else {
                    val question = deck[index]
                    val options = remember(seed,index,data) {
                        val rng = Random(seed + index)
                        (data.value.map { it.ayahCount }.distinct().filter { it != question.ayahCount }
                            .shuffled(rng).take(3) + question.ayahCount).shuffled(rng)
                    }
                    Column(Modifier.fillMaxWidth().background(Brush.horizontalGradient(listOf(palette.HeroEnd,palette.HeroStart)),
                        RoundedCornerShape(NoorRadius.card)).padding(NoorSpacing.xl), verticalArrangement = Arrangement.spacedBy(NoorSpacing.md)) {
                        Text(arabicDigits("السؤال ${index+1} من ${deck.size}"), color = palette.AccentOnEmerald)
                        LinearProgressIndicator(progress = { (index+1f)/deck.size },modifier = Modifier.fillMaxWidth(),color = palette.AccentOnEmerald)
                        Text("كم عدد آيات ${question.name}؟",color = palette.OnPanel,style = MaterialTheme.typography.titleLarge)
                    }
                    options.forEach { value ->
                        OutlinedButton({
                            if (answer == -1) {
                                answer = value
                                if (value == question.ayahCount) correct++
                            }
                        }, Modifier.fillMaxWidth().heightIn(min = MinTouchTarget), enabled = answer == -1) {
                            Text(arabicDigits(value.toString()) + when {
                                answer == -1 -> ""
                                value == question.ayahCount -> "  ✓"
                                value == answer -> "  ×"
                                else -> ""
                            })
                        }
                    }
                    if (answer != -1) {
                        Text(if (answer == question.ayahCount) "إجابة صحيحة" else arabicDigits("الإجابة الصحيحة ${question.ayahCount}"))
                        Button({ index++ },Modifier.fillMaxWidth()) { Text(if (index == deck.lastIndex) "النتيجة" else "السؤال التالي") }
                    }
                }
            }
        }
        Text("تدريب دون إنترنت، لا تُضاف النتيجة إلى نقاط الحساب.",style = MaterialTheme.typography.bodySmall)
    }
}
