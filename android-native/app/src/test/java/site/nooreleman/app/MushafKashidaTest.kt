package site.nooreleman.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import site.nooreleman.app.ui.mushaf.MushafKashida

/**
 * الكشيدة: مواضع صحيحة فقط (بعد حرف موصول وقبل حرف)، وتوزيع متساوي،
 * وعدد الكشيدة اللي بيتحط بيسدّ نقص عرض السطر.
 */
class MushafKashidaTest {

    @Test
    fun noKashidaAfterANonConnectingLetter() {
        // «وَلَمْ يَلِدْ»: الواو والدال ما بيوصلوش باللي بعدهم.
        val spots = MushafKashida.positions("وَلَمْ")
        assertTrue("الكشيدة ما تتحطش بعد واو", spots.none { it == 1 })
        // الموضع المسموح هو قبل الحرف، فالشرط: الحرف اللي قبل الموضع (بعد تخطي
        // الحركات) ما يكونش من الحروف اللي ما بتوصلش.
        val dal = MushafKashida.positions("يَلِدْ")
        for (spot in dal) {
            var j = spot - 1
            while (j >= 0 && "يَلِدْ"[j].code in 0x064B..0x065F) j--
            assertTrue("كشيدة بعد دال عند $spot", "يَلِدْ"[j] != 'د')
        }
    }

    @Test
    fun kashidaGoesBetweenTwoConnectedLetters() {
        // «ٱلرَّحْمَٰنِ»: بين لام ورا مواضع مسموحة.
        val spots = MushafKashida.positions("ٱلرَّحْمَٰنِ")
        assertTrue("متوقع مواضع كشيدة في كلمة متصلة: $spots", spots.isNotEmpty())
        for (spot in spots) {
            val next = "ٱلرَّحْمَٰنِ"[spot]
            assertTrue("الكشيدة قبل حركة عند $spot", next.code !in 0x064B..0x065F)
        }
    }

    @Test
    fun stretchInsertsExactlyTheRequestedNumber() {
        val word = "ٱلرَّحْمَٰنِ"
        for (count in 1..3) {
            val stretched = MushafKashida.stretch(word, count)
            assertEquals("عدد الكشيدة المطلوب $count", count, stretched.count { it == MushafKashida.TATWEEL })
            assertEquals("الكلمة الأصلية اتغيّرت", word, stretched.filter { it != MushafKashida.TATWEEL })
        }
    }

    @Test
    fun aLineIsStretchedEnoughToReachTheTarget() {
        val words = listOf("ٱللَّهُ", "لَآ", "إِلَٰهَ", "هُوَ", "ٱلْحَىُّ", "ٱلْقَيُّومُ")
        val natural = 200f
        val target = 300f
        val kashida = 6f
        val stretched = MushafKashida.justifyLine(words, natural, target, kashida)
        val added = stretched.sumOf { it.count { c -> c == MushafKashida.TATWEEL } }
        // السعة محدودة بأربع كشيدة في الكلمة وبالمواضع المتاحة، فالباقي بعدها
        // بيتسدّ بمسافات (بحد أقصى صغير) في الرسم.
        assertTrue("لازم يتحط أكبر عدد ممكن من الكشيدة: $added", added >= 8)
        assertTrue("مش أكتر من المطلوب", added <= 17)
        assertEquals("عدد الكلمات اتغيّر", words.size, stretched.size)
        stretched.forEachIndexed { index, word ->
            assertEquals("نص الكلمة اتغيّر", words[index], word.filter { it != MushafKashida.TATWEEL })
        }
    }

    @Test
    fun aLineThatAlreadyFitsIsNotTouched() {
        val words = listOf("قُلْ", "هُوَ", "ٱللَّهُ", "أَحَدٌ")
        assertEquals(words, MushafKashida.justifyLine(words, 300f, 300f, 6f))
        assertEquals(words, MushafKashida.justifyLine(words, 320f, 300f, 6f))
    }

    @Test
    fun stretchingIsSpreadOverMoreThanOneWord() {
        val words = listOf("ٱلْحَمْدُ", "لِلَّهِ", "رَبِّ", "ٱلْعَٰلَمِينَ")
        val stretched = MushafKashida.justifyLine(words, 200f, 260f, 5f)
        val wordsWithKashida = stretched.count { it.contains(MushafKashida.TATWEEL) }
        assertTrue("التمدّد اتكدّس في كلمة واحدة: $stretched", wordsWithKashida >= 3)
        assertFalse("مفيش كلمة اتغيّر ترتيب حروفها", stretched.any { it.startsWith(MushafKashida.TATWEEL) })
    }
}
