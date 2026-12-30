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
        tabChange() -> fade + scaleIn(tween(240), initialScale = 0.98f)
        back -> fade + scaleIn(tween(220), initialScale = 0.99f)
        else -> fade + slideInVertically(tween(250)) { it / 24 }
    }
}

internal fun AnimatedContentTransitionScope<NavBackStackEntry>.leave(back: Boolean): ExitTransition {
    val fade = fadeOut(tween(135))
    return if (back && !tabChange()) fade + slideOutVertically(tween(180)) { it / 28 } else fade
}
