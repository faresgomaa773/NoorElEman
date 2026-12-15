package site.nooreleman.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import site.nooreleman.app.data.QuranDatabase
import site.nooreleman.app.ui.mushaf.MushafPage
import site.nooreleman.app.ui.mushaf.MushafPalette
import site.nooreleman.app.ui.mushaf.PageWord
import site.nooreleman.app.ui.mushaf.pageWords

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "en-rUS-ldltr-w390dp-h844dp-xxhdpi")
class MushafTextRenderTest {
    @get:Rule val rule = createComposeRule()

    private data class Page(val number: Int, val words: List<PageWord>)
    private data class DrawnWord(val line: Int, val x: Float, val text: String)

    @Test
    fun actualRtlRenderPreservesEverySourceCharacter() {
        // Ordinary unit runs exercise one real page; the CI matrix runs all eight shards.
        val shard = System.getenv("MUSHAF_RENDER_SHARD")?.toInt() ?: -1
        require(shard in -1..7)
        val firstPage = if (shard < 0) 1 else shard * 76 + 1
        val lastPage = if (shard < 0) 1 else minOf(firstPage + 75, 604)
        val context = ApplicationProvider.getApplicationContext<Context>()
        QuranDatabase.open(context).use { db ->
            val canon = db.surahs().flatMap { db.ayahs(it.number) }
            val firstWords = db.pageWords(firstPage)
            var shown by mutableStateOf(Page(firstPage, firstWords))
            val firstWord = firstWords.first()
            val start = canon.indexOfFirst { it.surah == firstWord.surah && it.numberInSurah == firstWord.ayah }
            assertTrue(start >= 0)
            rule.setContent {
                val page = shown
                MushafPage(
                        page = page.number,
                        surahName = "",
                        juzNumber = 1,
                        hizbNumber = null,
                        words = page.words,
                        playingAyah = null,
                        palette = MushafPalette.Light,
                        onAyahTap = null,
                )
            }

            var consumed = start
            var checkedWords = 0
            for (page in firstPage..lastPage) {
                val words = db.pageWords(page)
                assertTrue("Page $page has no words", words.isNotEmpty())
                val keys = words.map { it.surah to it.ayah }.distinct()
                val expectedAyahs = canon.subList(consumed, consumed + keys.size)
                assertEquals("Wrong page sequence on page $page", expectedAyahs.map { it.surah to it.numberInSurah }, keys)
                consumed += keys.size
                val expectedParts = expectedAyahs.map {
                    if (it.surah == 1 && it.numberInSurah == 1) it.text.removePrefix("\uFEFF") else it.text
                }
                val expected = expectedParts.joinToString(" ")

                rule.runOnIdle { shown = Page(page, words) }
                val nodes = rule.onAllNodes(
                    SemanticsMatcher("Mushaf word") { node ->
                        node.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("mushaf-word-") == true
                    }, useUnmergedTree = true,
                ).fetchSemanticsNodes()
                val drawn = rule.runOnIdle {
                    nodes.map { node ->
                        val line = generateSequence(node.parent) { it.parent }
                            .mapNotNull { it.config.getOrNull(SemanticsProperties.TestTag) }
                            .first { it.startsWith("mushaf-line-") }.removePrefix("mushaf-line-").toInt()
                        DrawnWord(line, node.positionInRoot.x, node.config[SemanticsProperties.Text].single().text)
                    }
                }.sortedWith(compareBy<DrawnWord> { it.line }.thenByDescending { it.x })
                assertEquals("Wrong number of rendered words on page $page", words.size, drawn.size)
                checkedWords += drawn.size
                val actual = drawn.joinToString(" ") { it.text }
                if (actual != expected) {
                    val at = (0 until minOf(actual.length, expected.length)).firstOrNull { actual[it] != expected[it] }
                        ?: minOf(actual.length, expected.length)
                    var base = 0
                    val part = expectedParts.indices.firstOrNull {
                        val end = base + expectedParts[it].length + 1
                        (at < end).also { found -> if (!found) base = end }
                    } ?: expectedParts.lastIndex
                    val ayah = expectedAyahs[part]
                    throw AssertionError(
                        "Page $page, ayah ${ayah.surah}:${ayah.numberInSurah}, char ${at - base + 1}: " +
                            "expected ${expected.getOrNull(at)?.code}, got ${actual.getOrNull(at)?.code}",
                    )
                }
            }
            if (lastPage == 604) assertEquals(canon.size, consumed)
            println("Exact rendered text: pages $firstPage..$lastPage, ${consumed - start} verses, $checkedWords drawn units")
        }
    }
}
