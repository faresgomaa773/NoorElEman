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
import site.nooreleman.app.ui.theme.MushafPalette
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
                // السطر بقى نص واحد، فبنقارن حروف السطور نفسها بحروف المصدر.
                // الهدف من الاختبار هو إن كل حرف في المصدر موجود زي ما هو،
                // فالمقارنة بلا مسافات ولا كشيدة ولا علامات رقم الآية.
                awaitLines(page, words.map { it.line }.distinct())
                val lineNodes = rule.onAllNodes(
                    SemanticsMatcher("Mushaf line") { node ->
                        node.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("mushaf-line-") == true
                    }, useUnmergedTree = true,
                ).fetchSemanticsNodes()
                val lineTexts = rule.runOnIdle {
                    lineNodes.sortedBy {
                        it.config[SemanticsProperties.TestTag].removePrefix("mushaf-line-").toInt()
                    }.map { it.config[SemanticsProperties.Text].joinToString("") { part -> part.text } }
                }
                // عدد الكلمات من نص السطر الخام (المسافات هي الفواصل)، والعلامات
                // اللي مالهاش حروف بتتحسب مع كلمتها زي القاعدة.
                val drawnWords = lineTexts.sumOf { line -> countWords(line) }
                // عدد الكلمات المتوقع من القاعدة نفسها: صف الكلمة في `page_lines`
                // ساعات بيشيل أكتر من كلمة (البسملة في أول البقرة صف واحد فيه ٤
                // كلمات)، فالمقارنة بعدد الصفوف كانت بتفشل على الصفحة ٢. القياس
                // الصح: كلمات نص القاعدة المسطّرة مقابل كلمات النص المرسوم.
                val expectedWords = words.sumOf { word -> countWords(word.text) }
                assertEquals("Wrong number of rendered words on page $page", expectedWords, drawnWords)
                checkedWords += drawnWords
                val actual = lineTexts.joinToString(" ")
                val actualChars = strip(actual)
                val expectedChars = strip(expected)
                if (actualChars != expectedChars) {
                    val at = (0 until minOf(actualChars.length, expectedChars.length))
                        .firstOrNull { actualChars[it] != expectedChars[it] }
                        ?: minOf(actualChars.length, expectedChars.length)
                    var base = 0
                    val part = expectedParts.indices.firstOrNull {
                        val end = base + expectedParts[it].length + 1
                        (at < end).also { found -> if (!found) base = end }
                    } ?: expectedParts.lastIndex
                    val ayah = expectedAyahs[part]
                    throw AssertionError(
                        "Page $page, ayah ${ayah.surah}:${ayah.numberInSurah}, char ${at - base + 1}: " +
                            "expected ${expectedChars.getOrNull(at)?.code}, got ${actualChars.getOrNull(at)?.code}",
                    )
                }
            }
            if (lastPage == 604) assertEquals(canon.size, consumed)
            println("Exact rendered text: pages $firstPage..$lastPage, ${consumed - start} verses, $checkedWords drawn units")
        }
    }
    /**
     * نص للمقارنة: من غير الكشيدة اللي بنضيفها للتسوية، ومن غير علامة نهاية
     * الآية (U+06DD + أرقام)، ومن غير المسافات — الاختبار عن الحروف نفسها.
     */
    private fun strip(text: String): String =
        text.replace("\u0640", "")
            .replace(Regex("\u06DD[\u0660-\u0669]*"), "")
            .replace("\u06DE", "")
            .filterNot { it == ' ' || it == '\u00A0' }

    /** عدد كلمات سطر مرسوم: الكشيدة وعلامة الآية بيتشالوا، والعلامة مع كلمتها. */
    /**
     * بعد تبديل الصفحة، الشجرة ممكن تكون لسه شايلة سطور الصفحة القديمة (نفس
     * أرقام السطور، فالتكرار بيزوّد عدد الكلمات المرسومة). بنستنى لحد ما الشجرة
     * تبقى سطور الصفحة الجديدة بالظبط: نفس العدد ونفس الأرقام، من غير تكرار.
     */
    private fun awaitLines(page: Int, expected: List<Int>, timeoutMs: Long = 20_000) {
        val want = expected.sorted()
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            rule.waitForIdle()
            if (lineTags() == want) return
            Thread.sleep(50)
        }
        rule.waitForIdle()
        assertEquals("سطور الصفحة $page المرسومة", want, lineTags())
    }

    private fun lineTags(): List<Int> = rule.onAllNodes(
        SemanticsMatcher("Mushaf line") { node ->
            node.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("mushaf-line-") == true
        }, useUnmergedTree = true,
    ).fetchSemanticsNodes()
        .map { it.config[SemanticsProperties.TestTag].removePrefix("mushaf-line-").toInt() }
        .sorted()

    private fun countWords(line: String): Int {        val cleaned = line.replace("\u0640", "")
            .replace(Regex("\u06DD[\u0660-\u0669]*"), "")
            .replace("\u06DE", "")
        return cleaned.split(' ').filter { token -> token.any { it.isLetter() } }.size
    }

}
