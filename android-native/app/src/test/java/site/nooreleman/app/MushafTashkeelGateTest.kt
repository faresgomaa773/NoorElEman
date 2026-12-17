package site.nooreleman.app

import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import site.nooreleman.app.data.Ayah
import site.nooreleman.app.data.QuranDatabase

/**
 * بوابة التشكيل الكامل: كل حرف بيتعرض في صفحة المصحف لازم يكون نفس الحرف
 * اللي في `ayahs.text` بالترتيب، **بكود بوينت بكود بوينت** — مش بعد تطبيع
 * ولا بعد شيل علامات.
 *
 * البوابة ليها اتجاهين، وكل واحد بيمسك عيب مختلف:
 *
 * ١) المطابقة: نص الصفحة (`page_lines.word`، وهو نفس العمود اللي بيترسم على
 *    الشاشة) لازم يساوي `ayahs.text` بعد ضمّ كلمات الآية بمسافة. مقارنة
 *    الكود بوينت بتمسك أي حركة ناقصة أو زايدة أو متبدّلة، وأي همزة اتشالت.
 *
 * ٢) الوجود: لو التوليد نفسه شال التشكيل من العمودين مع بعض، المطابقة هتنجح
 *    وهي بتقارن نصّين مقلَّمين. عشان كده الأعداد المطلقة متثبّتة هنا: عدد
 *    الآيات، وعدد الكود بوينت، وعدد العلامات المدمجة (Mn) في المصحف كله،
 *    وإن مفيش آية واحدة من غير تشكيل.
 *
 * الأرقام دي **مقيسة** من `android-native/app/src/main/assets/quran.db`
 * (٦٢٣٦ آية، ٧١٥٠٠١ كود بوينت مخزّن في `ayahs.text`، والمعروض ٧١٥٠٠٠ لأن
 * BOM في ١:١ بيتشال قبل العرض، ٣٠٨٠٢٦ علامة مدمجة، ٠ آية بدون تشكيل، أقل
 * آية ٣ علامات وأكترها ٥١٧). أي إعادة توليد بتغيّرهم لازم تفشل هنا قبل ما
 * توصل الشاشة.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MushafTashkeelGateTest {

    private fun db() = QuranDatabase.open(ApplicationProvider.getApplicationContext())

    /** نص الصفحة كما هو معروض: كلمات `page_lines` بترتيبها، آية آية. */
    private fun displayedVerses(db: QuranDatabase, page: Int): List<Pair<Pair<Int, Int>, String>> {
        val grouped = mutableListOf<Pair<Pair<Int, Int>, StringBuilder>>()
        for (word in db.wordsOnPage(page)) {
            val key = word.surah to word.ayah
            val last = grouped.lastOrNull()
            if (last != null && last.first == key) {
                last.second.append(' ').append(word.word)
            } else {
                grouped.add(key to StringBuilder(word.word))
            }
        }
        return grouped.map { it.first to it.second.toString() }
    }

    private fun sourceText(ayah: Ayah): String =
        if (ayah.surah == 1 && ayah.numberInSurah == 1) ayah.text.removePrefix("\uFEFF") else ayah.text

    @Test
    fun everyDisplayedVerseIsTheStoredVerseCodePointByCodePoint() {
        db().use { database ->
            val canon = database.surahs().flatMap { database.ayahs(it.number) }
            assertEquals("عدد الآيات في القاعدة اتغيّر", AYAHS, canon.size)
            var verses = 0
            var compared = 0L
            for (page in 1..604) {
                val shown = displayedVerses(database, page)
                assertTrue("صفحة $page من غير نص", shown.isNotEmpty())
                for ((key, displayed) in shown) {
                    val index = verses++
                    val source = canon.getOrNull(index)
                        ?: throw AssertionError("صفحة $page: آية زيادة عن المصحف ($key)")
                    assertEquals("ترتيب الآيات اختلف في صفحة $page", source.surah to source.numberInSurah, key)
                    val expected = sourceText(source)
                    val want = expected.codePoints().toArray()
                    val got = displayed.codePoints().toArray()
                    compared += want.size
                    val at = (0 until minOf(want.size, got.size)).firstOrNull { want[it] != got[it] }
                        ?: minOf(want.size, got.size)
                    if (at != want.size || want.size != got.size) {
                        throw AssertionError(
                            "صفحة $page، آية ${key.first}:${key.second}، كود بوينت رقم ${at + 1}: " +
                                "المصدر ${want.getOrNull(at)?.let { cp(it) } ?: "نهاية النص"}، " +
                                "المعروض ${got.getOrNull(at)?.let { cp(it) } ?: "نهاية النص"}",
                        )
                    }
                }
            }
            assertEquals("عدد الآيات اللي اتقارنت", AYAHS, verses)
            assertEquals("مجموع الكود بوينت اللي اتقارنت", CODE_POINTS, compared)
            println("Tashkeel gate: 604 pages, $verses verses, $compared code points matched exactly")
        }
    }

    @Test
    fun everyVerseCarriesItsTashkeel() {
        db().use { database ->
            var verses = 0
            var marks = 0L
            var shortest = Int.MAX_VALUE
            var longest = 0
            for (surah in database.surahs()) {
                for (ayah in database.ayahs(surah.number)) {
                    verses++
                    val text = sourceText(ayah)
                    val count = text.codePoints().toArray().count { isMark(it) }
                    if (count == 0) {
                        throw AssertionError(
                            "آية ${ayah.surah}:${ayah.numberInSurah} من غير أي تشكيل — " +
                                "التوليد قلّم العلامات",
                        )
                    }
                    marks += count
                    shortest = minOf(shortest, count)
                    longest = maxOf(longest, count)
                }
            }
            assertEquals("عدد الآيات", AYAHS, verses)
            assertEquals("مجموع العلامات المدمجة", MARKS, marks)
            assertTrue("أقل آية فيها $shortest علامة، متوقع ≥ 3", shortest >= 3)
            assertEquals("أطول آية في التشكيل اتغيّرت", 517, longest)
            println("Tashkeel marks: $marks combining marks over $verses verses (min $shortest, max $longest)")
        }
    }

    private fun isMark(codePoint: Int): Boolean =
        Character.getType(codePoint) == Character.NON_SPACING_MARK.toInt()

    private fun cp(codePoint: Int): String =
        "U+%04X".format(codePoint) + " (${String(Character.toChars(codePoint))})"

    private companion object {
        const val AYAHS = 6236
        // المخزّن ٧١٥٠٠١؛ المعروض ٧١٥٠٠٠ بعد شيل BOM ١:١.
        const val CODE_POINTS = 715000L
        const val MARKS = 308026L
    }
}
