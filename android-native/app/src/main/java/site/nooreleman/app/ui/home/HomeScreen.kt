package site.nooreleman.app.ui.home

import android.icu.text.SimpleDateFormat
import android.icu.util.IslamicCalendar
import android.icu.util.TimeZone
import android.icu.util.ULocale
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorColors
import site.nooreleman.app.ui.theme.NoorRadius
import site.nooreleman.app.ui.theme.NoorSpacing
import site.nooreleman.app.ui.theme.arabicDigits
import site.nooreleman.app.prayer.HijriDates
import java.time.LocalDate
import site.nooreleman.app.ui.theme.QuranTextStyle
import java.util.Date

/**
 * الشاشة الأولى في التطبيق الأصلي: نفس شكل بانر الويب، بنفس التوكنز.
 * الغرض منها إثبات إن البناء شغال على تليفونه قبل أي شاشة حقيقية.
 */
@Composable
fun HomeScreen(today: LocalDate = LocalDate.now()) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .testTag("screen-home")
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .padding(horizontal = NoorSpacing.screen, vertical = NoorSpacing.md),
            verticalArrangement = Arrangement.spacedBy(NoorSpacing.lg),
        ) {
            HeroBanner(today)
            QuickTiles()
            Spacer(Modifier.height(NoorSpacing.xl))
        }
    }
}

@Composable
private fun HeroBanner(today: LocalDate) {
    val hijri = remember(today) { hijriLine(today) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NoorRadius.banner))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        NoorColors.Emerald800,
                        NoorColors.Emerald600,
                        NoorColors.Emerald500,
                    ),
                ),
            )
            .padding(NoorSpacing.xl),
    ) {
        // الإطار الذهبي الرفيع اللي جوه البانر، زي الويب
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(6.dp)
                .border(
                    width = 1.dp,
                    color = NoorColors.Gold500.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(NoorRadius.banner - 6.dp),
                ),
        )

        Column(verticalArrangement = Arrangement.spacedBy(NoorSpacing.md)) {
            if (hijri.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(
                            width = 1.dp,
                            color = NoorColors.Gold500.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(999.dp),
                        )
                        .padding(horizontal = NoorSpacing.md, vertical = NoorSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(NoorSpacing.xs),
                ) {
                    Text(
                        text = hijri,
                        style = MaterialTheme.typography.labelSmall,
                        color = NoorColors.AccentOnEmerald,
                    )
                }
            }

            Text(
                text = "﴿ وَذَكِّرْ فَإِنَّ الذِّكْرَىٰ تَنفَعُ الْمُؤْمِنِينَ ﴾",
                style = QuranTextStyle.copy(fontSize = 18.sp, lineHeight = 34.sp),
                color = NoorColors.AccentOnEmerald,
            )

            Text(
                text = "نور الإيمان",
                style = MaterialTheme.typography.displayLarge,
                color = NoorColors.PrimaryForeground,
            )

            Text(
                text = "أذكار الصباح والمساء، الأدعية المأثورة، والقرآن الكريم، في مكان واحد منظّم.",
                style = MaterialTheme.typography.bodySmall,
                color = NoorColors.PrimaryForeground.copy(alpha = 0.78f),
            )

            Spacer(Modifier.height(NoorSpacing.xs))

            Button(
                onClick = { },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = MinTouchTarget),
                shape = RoundedCornerShape(NoorRadius.button),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NoorColors.Gold500,
                    contentColor = NoorColors.AccentInk,
                ),
            ) {
                Text(
                    text = "أذكار الصباح والمساء",
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            OutlinedButton(
                onClick = { },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = MinTouchTarget),
                shape = RoundedCornerShape(NoorRadius.button),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.White.copy(alpha = 0.10f),
                    contentColor = NoorColors.PrimaryForeground,
                ),
            ) {
                Text(
                    text = "تصفح المصحف الشريف",
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

@Composable
private fun QuickTiles() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
    ) {
        QuickTile(Icons.Filled.PlayArrow, "القرآن", Modifier.weight(1f))
        QuickTile(Icons.Filled.DateRange, "المواقيت", Modifier.weight(1f))
        QuickTile(Icons.Filled.Star, "المفضلة", Modifier.weight(1f))
        QuickTile(Icons.Filled.Person, "حسابي", Modifier.weight(1f))
    }
}

@Composable
private fun QuickTile(icon: ImageVector, label: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(NoorRadius.button)

    Column(
        modifier = modifier
            .heightIn(min = 84.dp)
            .clip(shape)
            .background(NoorColors.Surface)
            .border(1.dp, NoorColors.Border, shape)
            .padding(vertical = NoorSpacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(NoorRadius.chip))
                .background(NoorColors.Emerald50)
                .border(1.dp, NoorColors.Emerald500.copy(alpha = 0.12f), RoundedCornerShape(NoorRadius.chip)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = NoorColors.Emerald500,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.height(NoorSpacing.xs))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = NoorColors.InkSoft,
            textAlign = TextAlign.Center,
        )
    }
}


/** التاريخ الهجري بأم القرى، بيتحسب على الجهاز. */
/**
 * سطر التاريخ الهجري: «الثلاثاء، ٦ رجب ١٤٤٨ هـ».
 *
 * قبل كده كان SimpleDateFormat بـar-SA مع IslamicCalendar، وده بيرجع لأسماء
 * الشهور الميلادية فيطبع «٦ يوليو ١٤٤٨». دلوقتي بنستخدم نفس أسماء الشهور
 * والأيام اللي شاشة المواقيت بتستخدمها، وهي متأكدة ضد مرجع خارجي.
 */
internal fun hijriLine(today: LocalDate): String {
    val label = HijriDates.label(today) ?: return ""
    return "${HijriDates.weekday(today)}، ${arabicDigits(label)} هـ"
}
