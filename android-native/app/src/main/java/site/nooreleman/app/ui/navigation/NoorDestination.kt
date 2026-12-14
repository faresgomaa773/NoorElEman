package site.nooreleman.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * وجهات الشريط السفلي. الترتيب هنا هو ترتيب الظهور، من اليمين للشمال.
 */
enum class NoorDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    Home("home", "الرئيسية", Icons.Filled.Home),
    Quran("quran", "القرآن", Icons.Filled.PlayArrow),
    Adhkar("adhkar", "الأذكار", Icons.Filled.Star),
    Prayer("prayer", "المواقيت", Icons.Filled.DateRange),
    Profile("profile", "حسابي", Icons.Filled.Person),
    ;

    companion object {
        /** المسار الافتراضي لما يبقى المسار غير معروف أو فاضي. */
        val START = Home

        fun fromRoute(route: String?): NoorDestination =
            entries.firstOrNull { it.route == route }
                ?: entries.firstOrNull { !route.isNullOrBlank() && route.startsWith(it.route + "/") }
                ?: START
    }
}
