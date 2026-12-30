package site.nooreleman.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File

/**
 * قاعدة بيانات القرآن اللي بتتشحن مع التطبيق (assets/quran.db).
 *
 * الملف بيتولّد من نفس مصدر الموقع بـ scripts/build-quran-db.mjs،
 * فالويب والتطبيق ما يقدروش يختلفوا في النص ولا في ترقيم الأجزاء.
 */
class QuranDatabase private constructor(private val db: SQLiteDatabase) : AutoCloseable {

    fun surahs(): List<Surah> =
        db.rawQuery(
            "SELECT number, name, english_name, ayah_count, revelation_type, slug FROM surahs ORDER BY number",
            null,
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        Surah(
                            number = cursor.getInt(0),
                            name = cursor.getString(1),
                            englishName = cursor.getString(2),
                            ayahCount = cursor.getInt(3),
                            revelationType = cursor.getString(4),
                            slug = cursor.getString(5),
                        ),
                    )
                }
            }
        }

    fun surah(number: Int): Surah? =
        db.rawQuery(
            "SELECT number, name, english_name, ayah_count, revelation_type, slug FROM surahs WHERE number = ?",
            arrayOf(number.toString()),
        ).use { cursor ->
            if (!cursor.moveToFirst()) {
                null
            } else {
                Surah(
                    number = cursor.getInt(0),
                    name = cursor.getString(1),
                    englishName = cursor.getString(2),
                    ayahCount = cursor.getInt(3),
                    revelationType = cursor.getString(4),
                    slug = cursor.getString(5),
                )
            }
        }

    /**
     * رقم الآية في المصحف كله (١..٦٢٣٦)، وده اللي روابط الصوت بتستخدمه.
     * بيتحسب من عدد آيات السور اللي قبله، مش مكتوب بالإيد.
     */
    fun globalAyahNumber(surah: Int, numberInSurah: Int): Int {
        val before = db.rawQuery(
            "SELECT COALESCE(SUM(ayah_count), 0) FROM surahs WHERE number < ?",
            arrayOf(surah.toString()),
        ).use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else 0 }
        return before + numberInSurah
    }

    /** آية واحدة بالرقم، للمحفوظات. */
    fun ayah(surah: Int, numberInSurah: Int): Ayah? =
        db.rawQuery(
            "SELECT surah, number_in_surah, text, juz, page FROM ayahs WHERE surah = ? AND number_in_surah = ?",
            arrayOf(surah.toString(), numberInSurah.toString()),
        ).use { cursor ->
            if (!cursor.moveToFirst()) {
                null
            } else {
                Ayah(
                    surah = cursor.getInt(0),
                    numberInSurah = cursor.getInt(1),
                    text = cursor.getString(2),
                    juz = cursor.getInt(3),
                    page = cursor.getInt(4),
                )
            }
        }

    fun juz(): List<Juz> =
        db.rawQuery(
            "SELECT number, start_surah, start_ayah, ayah_count FROM juz ORDER BY number",
            null,
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(Juz(cursor.getInt(0), cursor.getInt(1), cursor.getInt(2), cursor.getInt(3)))
                }
            }
        }

    fun ayahs(surah: Int): List<Ayah> =
        db.rawQuery(
            "SELECT surah, number_in_surah, text, juz, page FROM ayahs WHERE surah = ? ORDER BY number_in_surah",
            arrayOf(surah.toString()),
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        Ayah(
                            surah = cursor.getInt(0),
                            numberInSurah = cursor.getInt(1),
                            text = cursor.getString(2),
                            juz = cursor.getInt(3),
                            page = cursor.getInt(4),
                        ),
                    )
                }
            }
        }

    /**
     * بحث في نص القرآن كله، بيتجاهل التشكيل واختلاف رسم الألف والياء
     * والتاء المربوطة، عشان «الرحمن» تلاقيها سواء كتبت بالتشكيل أو لأ.
     */
    fun search(query: String, limit: Int = DEFAULT_SEARCH_LIMIT): List<SearchHit> =
        searchIn(column = "search_text", key = ArabicText.normalize(query), limit = limit)

    /**
     * خطة تانية لما البحث العادي ما يلاقيش حاجة: نفس الاستعلام على العمود
     * الفضفاض (من غير همزات ولا حروف مد). بترجّع قائمة فاضية لو الكلمة
     * قصيرة بعد الشيل، عشان ما نغرقش المستخدم في نتايج مالهاش معنى.
     */
    fun searchLoose(query: String, limit: Int = DEFAULT_SEARCH_LIMIT): List<SearchHit> {
        if (!ArabicText.canSearchLoose(query)) return emptyList()
        return searchIn(column = "search_loose", key = ArabicText.normalizeLoose(query), limit = limit)
    }

    /**
     * عدد المطابقات الكلي في العمود ده — بيتعرض في الشاشة («١٥٩ آية») بدل
     * سقف صامت، وبيحدد إذا كان فيه «شوف الباقي».
     */
    fun countSearch(query: String, column: String = "search_text"): Int {
        val key = ArabicText.normalize(query)
        if (key.isEmpty()) return 0
        return db.rawQuery("SELECT COUNT(*) FROM ayahs WHERE $column LIKE ?", arrayOf("%$key%")).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    private fun searchIn(column: String, key: String, limit: Int): List<SearchHit> {
        if (key.isEmpty()) return emptyList()
        return db.rawQuery(
            """
            SELECT a.surah, s.name, a.number_in_surah, a.text, a.juz, a.page
            FROM ayahs a
            JOIN surahs s ON s.number = a.surah
            WHERE a.$column LIKE ?
            ORDER BY a.surah, a.number_in_surah
            LIMIT ?
            """.trimIndent(),
            arrayOf("%$key%", limit.toString()),
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        SearchHit(
                            surah = cursor.getInt(0),
                            surahName = cursor.getString(1),
                            numberInSurah = cursor.getInt(2),
                            text = cursor.getString(3),
                            juz = cursor.getInt(4),
                            page = cursor.getInt(5),
                        ),
                    )
                }
            }
        }
    }

    /** عدد صفوف تخطيط الصفحات (كلمة بكلمة). */
    /**
     * كلمة في تخطيط الصفحة: نصّها ومكانها.
     *
     * النصّ جاي من نفس مصدر التخطيط (`page_lines.word`)، مش من إعادة تقسيم
     * `ayahs.text`. الفرق مهم: نصّنا فيه البسملة جوّه أول آية، والتخطيط
     * مابيحسبهاش، فالتقسيم وقت العرض كان بيزحّ الكلمات وبيعرض كلمة غلط.
     */
    data class PageWordPlace(
        val line: Int,
        val surah: Int,
        val ayah: Int,
        val position: Int,
        val word: String,
        /**
         * آخر موضع (position) للآية في المصحف كله، من `page_lines` نفسها.
         * البسملة مخزّنة كصف واحد بموضع ٠، فعدد كلمات `ayahs.text` مش هو
         * المرجع — المرجع آخر موضع فعلي في التخطيط.
         */
        val ayahLastPosition: Int = 0,
    ) {
        /** آخر كلمة في الآية: هنا بتتحط وردة رقم الآية. */
        val isAyahEnd: Boolean get() = ayahLastPosition > 0 && position == ayahLastPosition
    }

    /** كل كلمات صفحة، بترتيب سطرها وموضعها — نصّها جاهز للعرض. */
    fun wordsOnPage(page: Int): List<PageWordPlace> =
        db.rawQuery(
            "SELECT line, surah, ayah, position, word FROM page_lines WHERE page = ? ORDER BY line, surah, ayah, position",
            arrayOf(page.toString()),
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        PageWordPlace(
                            line = cursor.getInt(0),
                            surah = cursor.getInt(1),
                            ayah = cursor.getInt(2),
                            position = cursor.getInt(3),
                            word = cursor.getString(4),
                        ),
                    )
                }
            }
        }.let { places ->
            val lastPositions = ayahLastPositions(places.map { it.surah to it.ayah }.distinct())
            places.map { it.copy(ayahLastPosition = lastPositions[it.surah to it.ayah] ?: 0) }
        }

    /**
     * آخر موضع لكل آية، من `page_lines` — مش من عدّ كلمات `ayahs.text`،
     * لأن البسملة مخزّنة كصف واحد بموضع ٠ والعدّ بيتلخبط بسببها.
     */
    private fun ayahLastPositions(ayahs: List<Pair<Int, Int>>): Map<Pair<Int, Int>, Int> {
        if (ayahs.isEmpty()) return emptyMap()
        val filter = ayahs.joinToString(" OR ") { "(surah = ? AND ayah = ?)" }
        val args = ayahs.flatMap { listOf(it.first.toString(), it.second.toString()) }.toTypedArray()
        val out = HashMap<Pair<Int, Int>, Int>(ayahs.size)
        db.rawQuery(
            "SELECT surah, ayah, MAX(position) FROM page_lines WHERE $filter GROUP BY surah, ayah",
            args,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                out[cursor.getInt(0) to cursor.getInt(1)] = cursor.getInt(2)
            }
        }
        return out
    }

    /**
     * السطور اللي آخر كلمة فيها آخر آية، في المصحف كله — استعلامين بس.
     *
     * بيستخدمه اختبار عرض السطر مع وردة رقم الآية؛ والحساب نفسه هو نفس
     * اللي [wordsOnPage] بيعمله لصفحة واحدة.
     */
    fun pageLinesEndingAyah(): Set<Pair<Int, Int>> {
        val lastPositions = HashMap<Pair<Int, Int>, Int>()
        db.rawQuery("SELECT surah, ayah, MAX(position) FROM page_lines GROUP BY surah, ayah", null).use { cursor ->
            while (cursor.moveToNext()) {
                lastPositions[cursor.getInt(0) to cursor.getInt(1)] = cursor.getInt(2)
            }
        }
        val out = HashSet<Pair<Int, Int>>()
        var pendingPage = -1
        var pendingLine = -1
        var pendingEnd = false
        db.rawQuery(
            "SELECT page, line, surah, ayah, position FROM page_lines ORDER BY page, line, ayah, position",
            null,
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val page = cursor.getInt(0)
                val line = cursor.getInt(1)
                if (page != pendingPage || line != pendingLine) {
                    if (pendingEnd) out += pendingPage to pendingLine
                    pendingPage = page
                    pendingLine = line
                }
                val key = cursor.getInt(2) to cursor.getInt(3)
                pendingEnd = cursor.getInt(4) == (lastPositions[key] ?: -1)
            }
        }
        if (pendingEnd) out += pendingPage to pendingLine
        return out
    }

    /** كلمات سطر معيّن: (رقم السطر، رقم الآية، ترتيب الكلمة في الآية). */
    fun wordsOnLine(page: Int, line: Int): List<Triple<Int, Int, Int>> =
        db.rawQuery(
            "SELECT line, ayah, position FROM page_lines WHERE page = ? AND line = ? ORDER BY surah, ayah, position",
            arrayOf(page.toString(), line.toString()),
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(Triple(cursor.getInt(0), cursor.getInt(1), cursor.getInt(2)))
            }
        }

    /** صفوف التخطيط اللي نصّها فاضي — لازم تكون صفر. */
    fun pageLineEmptyWordCount(): Int =
        db.rawQuery("SELECT COUNT(*) FROM page_lines WHERE word IS NULL OR TRIM(word) = ''", null).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }

    fun pageLineCount(): Int = db.rawQuery("SELECT COUNT(*) FROM page_lines", null).use { cursor ->
        if (cursor.moveToFirst()) cursor.getInt(0) else 0
    }

    fun pageLinePageCount(): Int =
        db.rawQuery("SELECT COUNT(DISTINCT page) FROM page_lines", null).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }

    /** عدد الآيات اللي ليها مكان في الصفحات. */
    fun pageLineAyahCount(): Int =
        db.rawQuery("SELECT COUNT(*) FROM (SELECT DISTINCT surah, ayah FROM page_lines)", null).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }

    fun linesOnPage(page: Int): Int =
        db.rawQuery("SELECT COUNT(DISTINCT line) FROM page_lines WHERE page = ?", arrayOf(page.toString())).use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }

    /** السطور اللي آية معيّنة بتاخدها في صفحتها. */
    fun linesOf(surah: Int, ayah: Int): List<Int> =
        db.rawQuery(
            "SELECT DISTINCT line FROM page_lines WHERE surah = ? AND ayah = ? ORDER BY line",
            arrayOf(surah.toString(), ayah.toString()),
        ).use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.getInt(0)) }
        }

    fun pageOf(surah: Int, ayah: Int): Int =
        db.rawQuery(
            "SELECT page FROM page_lines WHERE surah = ? AND ayah = ? LIMIT 1",
            arrayOf(surah.toString(), ayah.toString()),
        ).use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else 0 }

    /**
     * أول صفحة لكل سورة، من `page_lines` نفسها — مش من عمود `ayahs.page`
     * ولا من حساب بره القاعدة. سور القرآن ١١٤، والمفتاح رقم السورة.
     */
    fun firstPageOfSurah(): Map<Int, Int> =
        db.rawQuery("SELECT surah, MIN(page) FROM page_lines GROUP BY surah ORDER BY surah", null).use { cursor ->
            buildMap { while (cursor.moveToNext()) put(cursor.getInt(0), cursor.getInt(1)) }
        }

    /**
     * أول صفحة لكل جزء، من `page_lines` مربوطًا بـ`ayahs.juz` — نفس مصدر
     * التخطيط اللي بيترسم منه المصحف.
     */
    fun firstPageOfJuz(): Map<Int, Int> =
        db.rawQuery(
            """
            SELECT a.juz, MIN(p.page)
            FROM page_lines p
            JOIN ayahs a ON a.surah = p.surah AND a.number_in_surah = p.ayah
            GROUP BY a.juz
            ORDER BY a.juz
            """.trimIndent(),
            null,
        ).use { cursor -> buildMap { while (cursor.moveToNext()) put(cursor.getInt(0), cursor.getInt(1)) } }

    /**
     * أول صفحة لكل سورة من عمود `ayahs.page` — مصدر تاني مستقل عن `page_lines`،
     * بيستخدمه الاختبار لمقارنة المصدرين.
     */
    fun firstPageOfSurahFromAyahs(): Map<Int, Int> =
        db.rawQuery("SELECT surah, MIN(page) FROM ayahs GROUP BY surah ORDER BY surah", null).use { cursor ->
            buildMap { while (cursor.moveToNext()) put(cursor.getInt(0), cursor.getInt(1)) }
        }

    /** أول صفحة لكل جزء من عمود `ayahs.page` مباشرة. */
    fun firstPageOfJuzFromAyahs(): Map<Int, Int> =
        db.rawQuery("SELECT juz, MIN(page) FROM ayahs GROUP BY juz ORDER BY juz", null).use { cursor ->
            buildMap { while (cursor.moveToNext()) put(cursor.getInt(0), cursor.getInt(1)) }
        }

    /** هل الصفحة دي فيها سطور للسورة دي؟ */
    fun pageHasSurah(page: Int, surah: Int): Boolean =
        db.rawQuery(
            "SELECT 1 FROM page_lines WHERE page = ? AND surah = ? LIMIT 1",
            arrayOf(page.toString(), surah.toString()),
        ).use { cursor -> cursor.moveToFirst() }

    /** كل الصفحات اللي ليها سطور، مرتّبة. */
    fun pageNumbers(): List<Int> =
        db.rawQuery("SELECT DISTINCT page FROM page_lines ORDER BY page", null).use { cursor ->
            buildList { while (cursor.moveToNext()) add(cursor.getInt(0)) }
        }

    fun firstPage(): Int =
        db.rawQuery("SELECT MIN(page) FROM page_lines", null).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }

    fun lastPage(): Int =
        db.rawQuery("SELECT MAX(page) FROM page_lines", null).use { c -> if (c.moveToFirst()) c.getInt(0) else 0 }

    fun ayahCount(): Int = db.rawQuery("SELECT COUNT(*) FROM ayahs", null).use { cursor ->
        if (cursor.moveToFirst()) cursor.getInt(0) else 0
    }

    override fun close() = db.close()

    companion object {
        /** حد النتائج: البحث بيعرض أول ٥٠ آية، والباقي بيتضيّق بالكلمة. */
        const val DEFAULT_SEARCH_LIMIT = 50

        private const val ASSET_NAME = "quran.db"
        // The immutable layout has changed. Use a new cache path so app upgrades
        // never keep the previously installed database with missing marks.
        private const val DB_NAME = "quran-mushaf-v2.db"

        /**
         * الشاشة الواحدة بتفتح القاعدة أكتر من مرة في نفس اللحظة (فهرس السور
         * وفهرس الأجزاء بيحملوا مع بعض)، فأول نسخ للـassets لازم يبقى محمي،
         * وإلا اتنين هيكتبوا على نفس الملف المؤقت وواحد منهم يلاقيه اتمسح.
         */
        private val openLock = Any()

        internal fun cachePath(context: Context): File = context.getDatabasePath(DB_NAME)

        /** بينسخ الملف من الـassets أول مرة، وبعد كده بيفتحه للقراءة بس. */
        fun open(context: Context): QuranDatabase {
            val target = cachePath(context)
            synchronized(openLock) {
                if (!target.exists()) {
                    target.parentFile?.mkdirs()
                    // اسم مؤقت فريد لكل محاولة: مفيش نسختين بيكتبوا على بعض.
                    val temp = File.createTempFile(DB_NAME, ".tmp", target.parentFile)
                    try {
                        context.assets.open(ASSET_NAME).use { input ->
                            temp.outputStream().use { output ->
                                check(input.copyTo(output) > 0L)
                                output.fd.sync()
                            }
                        }
                        // Both files are in the same private directory. Never publish a partial copy.
                        java.nio.file.Files.move(temp.toPath(), target.toPath(),
                            java.nio.file.StandardCopyOption.ATOMIC_MOVE)
                    } finally {
                        if (temp.exists()) temp.delete()
                    }
                }
            }
            return QuranDatabase(SQLiteDatabase.openDatabase(target.path, null, SQLiteDatabase.OPEN_READONLY))
        }
    }
}
