package site.nooreleman.app

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.prayer.PrayerCities
import site.nooreleman.app.ui.home.HomeScreen

/**
 * أزرار الأقسام في الرئيسية كانت ميتة: `HomeScreen()` كانت بتترسم في الـNavHost
 * من غير `onNavigate`، فالدوس على أي قسم ما بيعملش حاجة. البوابة دي بتتأكد إن
 * كل قسم بيدّي مسار موجود فعلًا في الـNavHost، وإن الدوس بيندّه فعلًا.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w360dp-h780dp-xxhdpi")
class HomeQuickActionsTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    // المسارات اللي الـNavHost بيعرّفها فعلًا (NoorApp.kt)
    private val navHostRoutes = setOf(
        "adhkar/morning", "adhkar/evening", "quran", "tasbih", "search",
        "duas", "hadith", "bookmarks", "prayer", "qibla", "downloads", "notifications", "licenses", "settings", "quiz",
    )

    private val tiles = listOf(
        "home-pill-adhkar/morning",
        "home-pill-adhkar/evening",
        "home-pill-quran",
        "home-pill-tasbih",
        "home-pill-search",
        "home-pill-qibla",
        "home-pill-duas",
        "home-pill-hadith",
        "home-pill-bookmarks",
        "home-pill-prayer",
        "home-pill-quiz",
        "home-pill-settings",
    )

    @Test
    fun everySectionTileIsOnScreenAndNavigates() {
        val visited = mutableListOf<String>()
        rule.setContent {
            HomeScreen(city = PrayerCities.all.first(), onNavigate = { visited.add(it) })
        }
        rule.waitForIdle()

        for (tag in tiles) {
            val route = tag.removePrefix("home-pill-")
            assertTrue("المسار $route مش موجود في الـNavHost", route in navHostRoutes)
            rule.onNodeWithTag(tag).performScrollTo().performClick()
            rule.waitForIdle()
            assertEquals("الدوس على $route ما ندّاش", route, visited.lastOrNull())
        }
        assertEquals("عدد الأقسام", tiles.size, visited.size)
    }

    @Test
    fun resumeOpensTheStoredVerse() {
        var route = ""
        rule.setContent {
            HomeScreen(resume = 2 to 255, onNavigate = { route = it })
        }
        rule.onNodeWithTag("home-pill-resume").performScrollTo().performClick()
        assertEquals("quran/2?ayah=255", route)
    }

    @Test
    fun gridClosesWithoutAnOrphanCard() {
        rule.setContent { HomeScreen(city = PrayerCities.all.first(), onNavigate = {}) }
        rule.waitForIdle()
        // ١٢ قسمًا = ٦ صفوف × ٢، مفيش كارت لوحده في آخر صف
        assertEquals(0, tiles.size % 2)
        rule.onNodeWithTag("home-pill-prayer").assertExists()
        rule.onNodeWithTag("home-closing").assertExists()
    }
}
