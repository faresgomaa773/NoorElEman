package site.nooreleman.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import site.nooreleman.app.ui.quran.parseMushafPage

class ReadingToolsTest {
    @Test fun pagesAcceptBothNumberSystems() {
        assertEquals(1, parseMushafPage(" ١ "))
        assertEquals(604, parseMushafPage("٦٠٤"))
        assertEquals(302, parseMushafPage("302"))
    }

    @Test fun invalidPagesCannotNavigate() {
        for (input in listOf("", "٠", "-4", "٦٠٥", "١.٢", "9999999999999")) {
            assertNull(parseMushafPage(input))
        }
    }
}
