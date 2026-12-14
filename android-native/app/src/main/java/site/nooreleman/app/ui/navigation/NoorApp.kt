package site.nooreleman.app.ui.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import site.nooreleman.app.ui.home.HomeScreen
import site.nooreleman.app.ui.placeholder.PlaceholderScreen

/**
 * هيكل التطبيق: شريط سفلي + مساحة للشاشات. الرجوع بيتمشي في الـback stack
 * بتاع النظام، والمساحات الآمنة متعالجة في الشريط والشاشات.
 */
@Composable
fun NoorApp(modifier: Modifier = Modifier) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val current = NoorDestination.fromRoute(backStackEntry?.destination?.route)

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            NoorBottomBar(
                current = current,
                onSelect = { destination ->
                    if (destination != current) {
                        navController.navigate(destination.route) {
                            popUpTo(NoorDestination.START.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = NoorDestination.START.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(NoorDestination.Home.route) { HomeScreen() }
            composable(NoorDestination.Quran.route) {
                PlaceholderScreen(tag = "screen-quran", title = "القرآن الكريم", description = "فهرس السور والقراءة بخط أميري في الخطوة الجاية.")
            }
            composable(NoorDestination.Adhkar.route) {
                PlaceholderScreen(tag = "screen-adhkar", title = "الأذكار", description = "أذكار الصباح والمساء بعدّادات محلية في الخطوة الجاية.")
            }
            composable(NoorDestination.Prayer.route) {
                PlaceholderScreen(tag = "screen-prayer", title = "مواقيت الصلاة", description = "المواقيت والإشعارات في الخطوة الجاية.")
            }
            composable(NoorDestination.Profile.route) {
                PlaceholderScreen(tag = "screen-profile", title = "حسابي", description = "تسجيل الدخول ومزامنة الورد في الخطوة الجاية.")
            }
        }
    }
}
