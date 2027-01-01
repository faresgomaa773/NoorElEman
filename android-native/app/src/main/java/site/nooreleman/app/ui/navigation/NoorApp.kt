package site.nooreleman.app.ui.navigation

import site.nooreleman.app.ui.daily.DailyScreen
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import site.nooreleman.app.data.AdhkarCategory
import site.nooreleman.app.data.AdhkarProgress
import site.nooreleman.app.data.TasbihCounter
import site.nooreleman.app.ui.adhkar.AdhkarScreen
import site.nooreleman.app.ui.downloads.DownloadsScreen
import site.nooreleman.app.ui.duas.DuasScreen
import site.nooreleman.app.ui.hadith.HadithScreen
import site.nooreleman.app.ui.home.HomeRoute
import site.nooreleman.app.ui.licenses.LicensesScreen
import androidx.navigation.NavType
import androidx.navigation.navArgument
import site.nooreleman.app.ui.profile.ProfileScreen
import site.nooreleman.app.ui.notifications.NotificationSettingsRoute
import site.nooreleman.app.ui.mushaf.MushafIndexScreen
import site.nooreleman.app.ui.prayer.PrayerRoute
import site.nooreleman.app.ui.search.SearchScreen
import site.nooreleman.app.ui.qibla.QiblaRoute
import site.nooreleman.app.ui.quran.ReadingScreen
import site.nooreleman.app.ui.quran.IndexTab
import site.nooreleman.app.ui.quran.SurahIndexScreen
import site.nooreleman.app.ui.favorites.FavoritesScreen
import site.nooreleman.app.ui.tasbih.TasbihScreen
import site.nooreleman.app.ui.theme.MinTouchTarget

/**
 * هيكل التطبيق: شريط سفلي + مساحة للشاشات. الرجوع بيتمشي في الـback stack
 * بتاع النظام، والمساحات الآمنة متعالجة في الشريط والشاشات.
 */
@Composable
fun NoorApp(modifier: Modifier = Modifier, openWird: Int = 0, onOpened: () -> Unit = {}) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val current = NoorDestination.fromRoute(backStackEntry?.destination?.route)

    LaunchedEffect(openWird) {
        if (openWird != 0) {
            navController.navigate(if (openWird < 0) NoorDestination.Prayer.route else "wird") { launchSingleTop = true }
            onOpened()
        }
    }
    val motion = site.nooreleman.app.ui.theme.LocalReaderOptions.current?.motion != false
    val routeName = backStackEntry?.destination?.route.orEmpty()
    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0),
        bottomBar = {
            if (!routeName.startsWith("mushaf/") && !routeName.startsWith("quran/")) NoorBottomBar(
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
            enterTransition = { if (motion) arrive(false) else androidx.compose.animation.EnterTransition.None },
            exitTransition = { if (motion) leave(false) else androidx.compose.animation.ExitTransition.None },
            popEnterTransition = { if (motion) arrive(true) else androidx.compose.animation.EnterTransition.None },
            popExitTransition = { if (motion) leave(true) else androidx.compose.animation.ExitTransition.None },
            startDestination = NoorDestination.START.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(NoorDestination.Home.route) {
                HomeRoute(
                    onNavigate = { route ->
                        navController.navigate(route) { launchSingleTop = true }
                    },
                )
            }
            composable("wird") {
                DailyScreen(onBack = { navController.popBackStack() }, navigate = { route ->
                    navController.navigate(route) { launchSingleTop = true }
                })
            }
            composable("downloads") {
                DownloadsScreen(onBack = { navController.popBackStack() })
            }
            composable(NoorDestination.Quran.route) {
                SurahIndexScreen(
                    onOpenDownloads = { navController.navigate("downloads") },
                    onOpenPage = { page -> navController.navigate("mushaf/$page") },
                    onOpenMushafIndex = { navController.navigate("mushaf-index") },
                    onOpenSurah = { surah -> navController.navigate("quran/$surah") },
                    onOpenAyah = { surah, ayah -> navController.navigate("quran/$surah?ayah=$ayah") },
                )
            }
            composable(
                route = "quran/{surah}?ayah={ayah}",
                arguments = listOf(
                    navArgument("surah") { type = NavType.IntType },
                    navArgument("ayah") {
                        type = NavType.IntType
                        defaultValue = 0
                    },
                ),
            ) { entry ->
                val ayah = entry.arguments?.getInt("ayah") ?: 0
                ReadingScreen(
                    surahNumber = entry.arguments?.getInt("surah") ?: 1,
                    onBack = { navController.popBackStack() },
                    startAyah = ayah.takeIf { it > 0 },
                )
            }
            composable("mushaf-index") {
                MushafIndexScreen(
                    onBack = { navController.popBackStack() },
                    onOpenPage = { page -> navController.navigate("mushaf/$page") },
                )
            }
            composable(
                route = "mushaf/{page}",
                arguments = listOf(navArgument("page") { type = NavType.IntType }),
            ) { entry ->
                ReadingScreen(
                    surahNumber = 1,
                    onBack = { navController.popBackStack() },
                    startPage = entry.arguments?.getInt("page") ?: 1,
                )
            }
            composable("adhkar/{period}") { entry ->
                val period = entry.arguments?.getString("period")
                AdhkarScreen(
                    category = if (period == "evening") AdhkarCategory.Evening else AdhkarCategory.Morning,
                    progress = AdhkarProgress.open(LocalContext.current),
                    onBack = { navController.popBackStack() },
                )
            }
            composable(NoorDestination.Adhkar.route) {
                AdhkarScreen(
                    category = AdhkarCategory.Morning,
                    progress = AdhkarProgress.open(LocalContext.current),
                    onBack = { navController.popBackStack() },
                )
            }
            composable("tasbih") {
                TasbihScreen(
                    counter = TasbihCounter.open(LocalContext.current),
                    onBack = { navController.popBackStack() },
                )
            }
            composable("search") {
                SearchScreen(
                    onBack = { navController.popBackStack() },
                    onOpen = { route -> navController.navigate(route) },
                )
            }
            composable("duas") {
                DuasScreen(onBack = { navController.popBackStack() })
            }
            composable("hadith") {
                HadithScreen(onBack = { navController.popBackStack() })
            }
            composable("bookmarks") {
                FavoritesScreen(onBack = { navController.popBackStack() })
            }
            composable(NoorDestination.Prayer.route) {
                PrayerRoute(
                    onOpenQibla = { navController.navigate("qibla") },
                    onOpenNotifications = { navController.navigate("notifications") },
                )
            }
            composable("qibla") { QiblaRoute(onBack = { navController.popBackStack() }) }
            composable("notifications") {
                NotificationSettingsRoute(onBack = { navController.popBackStack() })
            }
            composable(NoorDestination.Profile.route) {
                ProfileScreen { route -> navController.navigate(route) }
            }
            composable("quiz") {
                site.nooreleman.app.ui.quran.QuizScreen { navController.popBackStack() }
            }
            composable("settings") {
                site.nooreleman.app.ui.profile.SettingsScreen({ navController.popBackStack() }) {
                    navController.navigate(it) { launchSingleTop = true }
                }
            }
            composable("licenses") { LicensesScreen() }
        }
    }
}
