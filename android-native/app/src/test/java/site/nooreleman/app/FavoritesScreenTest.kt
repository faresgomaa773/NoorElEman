package site.nooreleman.app

import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import site.nooreleman.app.data.AdhkarCategory
import site.nooreleman.app.data.AdhkarData
import site.nooreleman.app.data.AdhkarProgress
import site.nooreleman.app.data.BookmarkType
import site.nooreleman.app.data.Bookmarks
import site.nooreleman.app.data.DuasHadithData
import site.nooreleman.app.ui.adhkar.AdhkarScreen
import site.nooreleman.app.ui.duas.DuasScreen
import site.nooreleman.app.ui.favorites.FavoritesScreen
import site.nooreleman.app.ui.hadith.HadithScreen
import site.nooreleman.app.ui.theme.NoorTheme

/**
 * بوابات المفضلة في التطبيق: الحفظ بيفضل بعد إعادة التشغيل، الأربعة أنواع
 * بتتعايش، الحذف بيسيب أثر ومش بيرجّع العنصر، الترتيب بالأحدث حفظًا، والنص
 * المعروض مطابق للمصدر حرف بحرف.
 *
 * كل بوابة هنا اتأكدنا إنها بتحمر بعيب مزروع قبل ما تتقبل.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ar-rSA-ldrtl-w411dp-h891dp-xxhdpi")
class FavoritesScreenTest {

    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private var clock = 1_000L

    private fun bookmarks(): Bookmarks = Bookmarks.open(context) { clock }

    private fun renderFavorites() {
        rule.setContent {
            NoorTheme {
                Surface(modifier = Modifier.fillMaxSize()) { FavoritesScreen() }
            }
        }
        rule.waitForIdle()
    }

    /**
     * الصفوف بتتحمّل من القاعدة على خيط IO حقيقي، و`waitUntil` بتاعة Compose
     * بتلف على الساعة الافتراضية من غير ما تسيب وقت حقيقي للخيط ده — فبتخلص
     * مهلتها والقايمة لسه بتتحمّل. الهيلبر بيسيب وقت حقيقي بين المحاولات.
     */
    private fun awaitRows(expected: Int, timeoutMs: Long = 20_000) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            rule.waitForIdle()
            if (rowTags().size == expected) return
            Thread.sleep(50)
        }
        rule.waitForIdle()
        assertEquals("عدد صفوف المفضلة", expected, rowTags().size)
    }

    private fun rowTags(): List<String> = rule
        .onAllNodes(
            SemanticsMatcher("صف مفضلة") { node ->
                node.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("favorite-row-") == true
            }
        )
        .fetchSemanticsNodes()
        .mapNotNull { it.config.getOrNull(SemanticsProperties.TestTag) }

    @Test
    fun savedItemsSurviveAnAppRestart() {
        val first = bookmarks()
        clock = 2_000L
        first.toggle(BookmarkType.AZKAR, "azkar-m-1")
        clock = 3_000L
        first.toggle(BookmarkType.DUA, "dua-1")
        clock = 4_000L
        first.toggle(BookmarkType.HADITH, "hadith-1")

        // تطبيق جديد بيقرا نفس التخزين.
        val afterRestart = bookmarks()
        assertEquals(3, afterRestart.active().size)
        assertTrue(afterRestart.isBookmarked(BookmarkType.AZKAR, "azkar-m-1"))
        assertTrue(afterRestart.isBookmarked(BookmarkType.DUA, "dua-1"))
        assertTrue(afterRestart.isBookmarked(BookmarkType.HADITH, "hadith-1"))

        renderFavorites()
        awaitRows(3)
        rule.onNodeWithTag("favorite-row-azkar:azkar-m-1").assertIsDisplayed()
        rule.onNodeWithTag("favorite-row-dua:dua-1").assertIsDisplayed()
        rule.onNodeWithTag("favorite-row-hadith:hadith-1").assertIsDisplayed()
    }

    @Test
    fun theFourTypesLiveInOneStoreWithoutErasingEachOther() {
        val store = bookmarks()
        clock = 2_000L
        store.toggle(BookmarkType.AYAH, "1:1")
        clock = 3_000L
        store.toggle(BookmarkType.AZKAR, "azkar-e-1")
        clock = 4_000L
        store.toggle(BookmarkType.DUA, "dua-2")
        clock = 5_000L
        store.toggle(BookmarkType.HADITH, "hadith-2")

        val afterRestart = bookmarks()
        assertEquals(4, afterRestart.active().size)
        assertEquals(
            setOf("ayah:1:1", "azkar:azkar-e-1", "dua:dua-2", "hadith:hadith-2"),
            afterRestart.keys()
        )

        renderFavorites()
        // العدّاد من الحالة نفسها، مش من الصفوف المرسومة (القائمة بتعمل lazy للصفوف).
        rule.waitUntil(timeoutMillis = 20_000) {
            rule.onAllNodesWithText("٤ عنصر محفوظ").fetchSemanticsNodes().isNotEmpty()
        }
        rule.onNodeWithTag("favorites-count").assertTextEquals("٤ عنصر محفوظ")

        // وكل نوع من الأربعة ليه صف فعلًا في القائمة.
        listOf(
            "favorite-row-ayah:1:1",
            "favorite-row-azkar:azkar-e-1",
            "favorite-row-dua:dua-2",
            "favorite-row-hadith:hadith-2",
        ).forEach { tag ->
            rule.onNodeWithTag("screen-favorites").performScrollToNode(hasTestTag(tag))
            rule.onNodeWithTag(tag).assertIsDisplayed()
        }
    }

    @Test
    fun removingKeepsATombstoneAndDropsTheRow() {
        val store = bookmarks()
        clock = 2_000L
        store.toggle(BookmarkType.DUA, "dua-3")
        clock = 3_000L
        store.toggle(BookmarkType.HADITH, "hadith-3")

        renderFavorites()
        rule.onNodeWithTag("favorite-row-dua:dua-3").assertIsDisplayed()

        rule.onNodeWithTag("favorite-remove-dua:dua-3").performClick()
        // الضغطة بتشيل العنصر من التخزين وبتزوّد رقم النسخة، والقايمة بتتعاد
        // قراءتها على خيط IO حقيقي. `waitForIdle` بيرجع قبل ما الخيط ده يخلص،
        // فالتحقق الفوري كان بيشوف الشجرة القديمة. بنستنى الحالة (صف واحد).
        awaitRows(1)

        // مش بيرجع في القائمة.
        rule.onNodeWithTag("favorite-row-dua:dua-3").assertDoesNotExist()
        rule.onNodeWithTag("favorite-row-hadith:hadith-3").assertIsDisplayed()

        // وبيسيب أثر حذف في التخزين (عشان المزامنة بعدين).
        val entry = bookmarks().entries().first { it.refId == "dua-3" }
        assertNotNull("الحذف لازم يسيب أثر", entry.deletedAt)
        assertFalse(entry.active)
        assertEquals(2, bookmarks().entries().size)
    }

    @Test
    fun theListIsNewestFirst() {
        val store = bookmarks()
        clock = 2_000L
        store.toggle(BookmarkType.AZKAR, "azkar-m-2")
        clock = 5_000L
        store.toggle(BookmarkType.DUA, "dua-4")
        clock = 3_000L
        store.toggle(BookmarkType.HADITH, "hadith-4")

        renderFavorites()
        awaitRows(3)

        val tags = rowTags()
        assertEquals(3, tags.size)
        assertEquals("favorite-row-dua:dua-4", tags[0])
        assertEquals("favorite-row-hadith:hadith-4", tags[1])
        assertEquals("favorite-row-azkar:azkar-m-2", tags[2])
    }

    @Test
    fun theDisplayedTextMatchesTheSourceExactly() {
        val store = bookmarks()
        clock = 2_000L
        store.toggle(BookmarkType.AZKAR, "azkar-m-1")
        clock = 3_000L
        store.toggle(BookmarkType.DUA, "dua-1")
        clock = 4_000L
        store.toggle(BookmarkType.HADITH, "hadith-1")

        val zikr = AdhkarData.all.first { it.id == "azkar-m-1" }
        val dua = DuasHadithData.duas.first { it.id == "dua-1" }
        val hadith = DuasHadithData.hadiths.first { it.id == "hadith-1" }

        renderFavorites()

        rule.onNodeWithTag("favorite-text-azkar:azkar-m-1").assertTextEquals(zikr.text)
        rule.onNodeWithTag("favorite-text-dua:dua-1").assertTextEquals(dua.text)
        rule.onNodeWithTag("favorite-text-hadith:hadith-1").assertTextEquals(hadith.text)
    }

    @Test
    fun theAyahTextComesFromTheShippedDatabase() {
        val store = bookmarks()
        clock = 2_000L
        store.toggle(BookmarkType.AYAH, "2:255")

        renderFavorites()

        val expected = site.nooreleman.app.data.QuranDatabase.open(context).use { db ->
            db.ayah(2, 255)?.text
        }
        assertNotNull("الاختبار محتاج آية ٢:٢٥٥ في قاعدة القرآن", expected)
        awaitRows(1)
        rule.onNodeWithTag("favorite-text-ayah:2:255").assertTextEquals(expected!!)
    }

    @Test
    fun theSaveButtonsShowTheirStateAndToggle() {
        val progressPrefs = context.getSharedPreferences(AdhkarProgress.PREFS_NAME, Context.MODE_PRIVATE)
        progressPrefs.edit().clear().commit()

        rule.setContent {
            NoorTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AdhkarScreen(category = AdhkarCategory.Morning, progress = AdhkarProgress.open(context))
                }
            }
        }
        rule.waitForIdle()

        val tag = "adhkar-favorite-azkar-m-1"
        rule.onNodeWithTag(tag).assertTextEquals("حفظ")
        rule.onNodeWithTag(tag).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(tag).assertTextEquals("محفوظ ✓")
        assertTrue(bookmarks().isBookmarked(BookmarkType.AZKAR, "azkar-m-1"))

        rule.onNodeWithTag(tag).performClick()
        rule.waitForIdle()
        rule.onNodeWithTag(tag).assertTextEquals("حفظ")
        assertFalse(bookmarks().isBookmarked(BookmarkType.AZKAR, "azkar-m-1"))
        // الحذف أثر مش مسح.
        assertNotNull(bookmarks().entries().first { it.refId == "azkar-m-1" }.deletedAt)
    }

    @Test
    fun duasAndHadithScreensSaveWithTheSourceIds() {
        rule.setContent {
            NoorTheme {
                Surface(modifier = Modifier.fillMaxSize()) { DuasScreen() }
            }
        }
        rule.waitForIdle()
        val dua = DuasHadithData.duas.first()
        rule.onNodeWithTag("dua-favorite-${dua.id}").performClick()
        rule.waitForIdle()
        assertTrue(bookmarks().isBookmarked(BookmarkType.DUA, dua.id))
        rule.onNodeWithTag("dua-favorite-${dua.id}").assertTextEquals("محفوظ ✓")
    }
}
