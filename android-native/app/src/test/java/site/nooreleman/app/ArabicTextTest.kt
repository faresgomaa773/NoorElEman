package site.nooreleman.app

import org.junit.Assert.assertEquals
import org.junit.Test
import site.nooreleman.app.data.ArabicText

/**
 * تطبيع النص للبحث. نفس الأمثلة دي موجودة في scripts/build-quran-db.mjs،
 * فلو القواعد اختلفت بين المولّد والتطبيق، الاختبارات دي بتكشفه.
 */
class ArabicTextTest {

    @Test
    fun theDiacriticsAreRemoved() {
        assertEquals("بسم الله", ArabicText.normalize("بِسْمِ اللَّهِ"))
        assertEquals("الرحمن", ArabicText.normalize("الرَّحْمَٰنِ"))
    }

    @Test
    fun theAlefFormsBecomeOne() {
        assertEquals("ابراهيم", ArabicText.normalize("إبراهيم"))
        assertEquals("اخر", ArabicText.normalize("آخر"))
        assertEquals("الله", ArabicText.normalize("ٱللَّه"))
    }

    @Test
    fun theYaAndTaMarbutaAreUnified() {
        assertEquals("موسي", ArabicText.normalize("مُوسَى"))
        assertEquals("الصلاة", ArabicText.normalize("الصلاه").replace("ه", "ة"))
        assertEquals(ArabicText.normalize("الصلاة"), ArabicText.normalize("الصلاه"))
    }

    @Test
    fun theTatweelIsDropped() {
        assertEquals("رحمن", ArabicText.normalize("رحمـــن"))
    }

    @Test
    fun theWhitespaceIsCollapsed() {
        assertEquals("نص عربي", ArabicText.normalize("  نَصٌّ   عَرَبِيٌّ  "))
    }

    @Test
    fun anEmptyQueryStaysEmpty() {
        assertEquals("", ArabicText.normalize(""))
        assertEquals("", ArabicText.normalize("   "))
        assertEquals("", ArabicText.normalize("ًٌٍَ"))
    }

    @Test
    fun theLooseFormDropsHamzaAndMaddLetters() {
        // الرسم العثماني بيكتب «الصلوة» و«إبرهيم»، والمستخدم بيكتب بالهمزة
        // والألف. بعد الشيل الاتنين بيتقابلوا.
        assertEquals("لصله", ArabicText.normalizeLoose("الصلاة"))
        assertEquals("صله", ArabicText.normalizeLoose("صلاة"))
        assertEquals("لزكه", ArabicText.normalizeLoose("الزكاة"))
        assertEquals("برهم", ArabicText.normalizeLoose("إبراهيم"))
        assertEquals("لرحمن", ArabicText.normalizeLoose("الرحمن"))
    }

    @Test
    fun aShortWordIsNotWorthASecondAttempt() {
        // «موسى» تبقى «مس»: البحث بيها بيرجع مئات الآيات اللي مالهاش علاقة.
        assertEquals("مس", ArabicText.normalizeLoose("موسى"))
        assertEquals(false, ArabicText.canSearchLoose("موسى"))
        assertEquals(false, ArabicText.canSearchLoose("دم"))
        assertEquals(true, ArabicText.canSearchLoose("صلاة"))
        assertEquals(true, ArabicText.canSearchLoose("الصلاة"))
    }
}
