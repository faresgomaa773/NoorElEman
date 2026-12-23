package site.nooreleman.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import site.nooreleman.app.ui.navigation.NoorDestination

class NoorDestinationTest {

    @Test
    fun startDestinationIsHome() {
        assertEquals(NoorDestination.Home, NoorDestination.START)
    }

    @Test
    fun routesAreUniqueAndStable() {
        val routes = NoorDestination.entries.map { it.route }
        assertEquals(routes.size, routes.toSet().size)
        assertEquals(listOf("home", "quran", "adhkar", "prayer", "profile"), routes)
    }

    @Test
    fun unknownRouteFallsBackToStart() {
        assertEquals(NoorDestination.START, NoorDestination.fromRoute(null))
        assertEquals(NoorDestination.START, NoorDestination.fromRoute("nope"))
    }

    @Test
    fun nestedRoutesKeepTheirTabSelected() {
        assertEquals(NoorDestination.Quran, NoorDestination.fromRoute("quran/2"))
        assertEquals(NoorDestination.Quran, NoorDestination.fromRoute("quran/114"))
    }

    @Test
    fun mushafRoutesKeepTheQuranTabSelected() {
        // الشاشات دي بتتفتح من تاب القرآن، وكان الشريط بيعلم «الرئيسية» وهو واقف فيها.
        assertEquals(NoorDestination.Quran, NoorDestination.fromRoute("mushaf-index"))
        assertEquals(NoorDestination.Quran, NoorDestination.fromRoute("mushaf/604"))
        assertEquals(NoorDestination.Quran, NoorDestination.fromRoute("mushaf/1"))
        assertEquals(NoorDestination.Quran, NoorDestination.fromRoute("downloads"))
        assertEquals(NoorDestination.Adhkar, NoorDestination.fromRoute("adhkar/evening"))
    }

    @Test
    fun everyRouteMapsBackToItsDestination() {
        NoorDestination.entries.forEach { destination ->
            assertEquals(destination, NoorDestination.fromRoute(destination.route))
            assertTrue(destination.label.isNotBlank())
        }
    }
}
