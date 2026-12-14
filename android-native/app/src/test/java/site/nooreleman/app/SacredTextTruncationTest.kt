package site.nooreleman.app

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * حاجز ضد رجوع تقطيع النص القرآني: أي Composable بيرندر نص بخط القرآن
 * (QuranTextStyle) ممنوع يكون فيه maxLines أو TextOverflow جوه نفس الـText.
 */
class SacredTextTruncationTest {

    private val sourceRoot = File("src/main/java/site/nooreleman/app/ui")

    /** أسماء أنماط النص القرآني المستخدمة في الشاشات. */
    private val QURAN_STYLES = listOf("QuranTextStyle", "ayahStyle")

    @Test
    fun quranTextIsNeverTruncated() {
        assertTrue("مجلد المصادر مش موجود: ${sourceRoot.absolutePath}", sourceRoot.isDirectory)
        val offenders = mutableListOf<String>()

        sourceRoot.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .forEach { file ->
                val lines = file.readLines()
                lines.forEachIndexed { index, line ->
                    val trimmed = line.trim()
                    if (trimmed.startsWith("import") || trimmed.startsWith("//") || trimmed.startsWith("*")) {
                        return@forEachIndexed
                    }
                    if (!QURAN_STYLES.any { line.contains(it) }) return@forEachIndexed
                    val window = lines.drop(maxOf(0, index - 6)).take(13)
                        .filterNot { it.trim().startsWith("import") }
                    if (window.any { it.contains("maxLines") || it.contains("TextOverflow") }) {
                        offenders += "${file.path}:${index + 1}"
                    }
                }
            }

        assertTrue("نص قرآني بيتقطع في: ${offenders.joinToString(", ")}", offenders.isEmpty())
    }
}
