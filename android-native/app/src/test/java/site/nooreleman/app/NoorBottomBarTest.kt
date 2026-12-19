package site.nooreleman.app

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import site.nooreleman.app.ui.navigation.NoorBottomBar
import site.nooreleman.app.ui.navigation.NoorDestination
import site.nooreleman.app.ui.theme.MinTouchTarget
import site.nooreleman.app.ui.theme.NoorTheme

/**
 * شريط التنقل: أيقونات من طقم التطبيق نفسه (مش أيقونات Material بالغلط)،
 * مؤشر نشاط واحد بس، وكل هدف لمس ٤٨dp على الأقل.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w390dp-h844dp-xxhdpi")
class NoorBottomBarTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun everyDestinationUsesAnAppIconNotAMaterialOne() {
        val names = NoorDestination.entries.map { it.icon.name }
        assertTrue("أسماء الأيقونات: $names", names.all { it.startsWith("Noor") })
        assertEquals("أيقونات مكررة: $names", names.size, names.distinct().size)
    }

    /**
     * رموز محجوزة لمعاني تانية في التطبيق: القلب والنجمة والعلامة معناها
     * «مفضل» في القارئ والمفضلة. لو ظهرت في الناف بار يبقى نفس الرمز لمعنيين.
     */
    @Test
    fun theNavBarDoesNotBorrowFavouriteSymbols() {
        val banned = setOf("NoorHeart", "NoorStar", "NoorBookmark", "NoorFavorite")
        val names = NoorDestination.entries.map { it.icon.name }
        assertTrue("الناف بار فيه رمز محجوز للمفضلة: ${names.filter { it in banned }}", names.none { it in banned })
        assertEquals(
            "طقم الناف بار اتغيّر من غير مراجعة: $names",
            listOf("NoorHome", "NoorQuran", "NoorTasbih", "NoorPrayer", "NoorProfile"),
            names,
        )
    }

    @Test
    fun onlyOneActiveIndicatorIsDrawn() {
        val current = mutableStateOf(NoorDestination.Home)
        rule.setContent {
            NoorTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    NoorBottomBar(current = current.value, onSelect = { current.value = it })
                }
            }
        }
        rule.waitForIdle()
        assertEquals(
            "عدد مؤشرات النشاط",
            1,
            rule.onAllNodesWithTag("nav-active-indicator", useUnmergedTree = true).fetchSemanticsNodes().size,
        )
    }

    @Test
    fun everyTabIsAReachableTouchTarget() {
        rule.setContent {
            NoorTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    NoorBottomBar(current = NoorDestination.Home, onSelect = {})
                }
            }
        }
        rule.waitForIdle()
        val density = rule.activity.resources.displayMetrics.density
        for (destination in NoorDestination.entries) {
            val node = rule.onNodeWithTag("tab-${destination.route}").fetchSemanticsNode()
            val heightDp = node.boundsInRoot.height / density
            val widthDp = node.boundsInRoot.width / density
            assertTrue(
                "تبويب ${destination.label}: ${widthDp}×${heightDp}dp",
                heightDp + 0.5f >= MinTouchTarget.value && widthDp + 0.5f >= MinTouchTarget.value,
            )
            val description = node.config.getOrNull(SemanticsProperties.ContentDescription)
            assertTrue("تبويب ${destination.label} مالوش وصف", description != null && description.isNotEmpty())
        }
    }
}
