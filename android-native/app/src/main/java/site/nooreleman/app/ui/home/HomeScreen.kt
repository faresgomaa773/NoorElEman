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
import androidx.compose.ui.text.style.TextOverflow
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
import site.nooreleman.app.ui.theme.QuranTextStyle
import java.util.Date

/**
 * الشاشة الأولى في التطبيق الأصلي: نفس شكل بانر الويب، بنفس التوكنز.
 * الغرض منها إثبات إن البناء شغال على تليفونه قبل أي شاشة حقيقية.
 */
@Composable
fun HomeScreen() {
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
            HeroBanner()
            QuickTiles()
            NextStepCard()
            Spacer(Modifier.height(NoorSpacing.xl))
        }
    }
}

@Composable
private fun HeroBanner() {
    val hijri = remember { hijriToday() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NoorRadius.banner))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        NoorColors.Emerald800,
                        NoorColors.Emerald600,
                        MaterialTheme.colorScheme.primary,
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
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.22f),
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
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f),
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
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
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
                color = NoorColors.PanelForeground,
            )

            Text(
                text = "أذكار الصباح والمساء، الأدعية المأثورة، والقرآن الكريم، في مكان واحد منظّم.",
                style = MaterialTheme.typography.bodySmall,
                color = NoorColors.PanelForeground.copy(alpha = 0.82f),
            )

            Spacer(Modifier.height(NoorSpacing.xs))

            Button(
                onClick = { },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = MinTouchTarget),
                shape = RoundedCornerShape(NoorRadius.button),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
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
                    contentColor = NoorColors.PanelForeground,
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
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .padding(vertical = NoorSpacing.md),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(NoorRadius.chip))
                .background(MaterialTheme.colorScheme.primaryContainer)
                .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.18f), RoundedCornerShape(NoorRadius.chip)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.height(NoorSpacing.xs))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun NextStepCard() {
    val steps = listOf(
        "الصوت في الخلفية مع تحكم من شاشة القفل",
        "نص المصحف والفهرس أوفلاين",
        "إشعارات مواقيت الصلاة",
        "شاشات الأذكار والقرآن بنفس الثيم",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(NoorRadius.card))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(NoorRadius.card))
            .padding(NoorSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
    ) {
        Text(
            text = "الخطوة الجاية",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.tertiary,
        )
        Text(
            text = "السكيليتون ده بيختبر البناء على تليفونك",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        steps.forEach { step ->
            Row(
                modifier = Modifier.padding(top = NoorSpacing.xs),
                horizontalArrangement = Arrangement.spacedBy(NoorSpacing.sm),
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 7.dp)
                        .size(5.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.secondary),
                )
                Text(
                    text = step,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(NoorSpacing.xs))
        Text(
            text = "نسخة 0.1.0",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** التاريخ الهجري بأم القرى، بيتحسب على الجهاز. */
private fun hijriToday(): String = try {
    val hijri = IslamicCalendar(TimeZone.getDefault(), ULocale("ar", "SA")).apply {
        setCalculationType(IslamicCalendar.CalculationType.ISLAMIC_UMALQURA)
    }
    val formatter = SimpleDateFormat("EEEE، d MMMM yyyy هـ", ULocale("ar", "SA"))
    formatter.calendar = hijri
    formatter.format(Date())
} catch (t: Throwable) {
    ""
}
