package site.nooreleman.app.ui.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.navigation.NavBackStackEntry

/** Tab changes stay on one plane. Detail screens rise from the bottom, including RTL. */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.tabChange(): Boolean =
    listOf(initialState, targetState).all { entry ->
        NoorDestination.entries.any { it.route == entry.destination.route }
    }

internal fun AnimatedContentTransitionScope<NavBackStackEntry>.arrive(back: Boolean): EnterTransition {
    val fade = fadeIn(tween(180))
    return when {
        tabChange() -> {
            val from = NoorDestination.entries.indexOfFirst { it.route == initialState.destination.route }
            val to = NoorDestination.entries.indexOfFirst { it.route == targetState.destination.route }
            fade + slideInHorizontally(tween(260)) { it * from.compareTo(to) / 15 }
        }
        back -> fade + scaleIn(tween(220), initialScale = 0.99f)
        else -> fade + slideInVertically(tween(250)) { it / 24 }
    }
}

internal fun AnimatedContentTransitionScope<NavBackStackEntry>.leave(back: Boolean): ExitTransition {
    val fade = fadeOut(tween(135))
    return if (back && !tabChange()) fade + slideOutVertically(tween(180)) { it / 28 } else fade
}
