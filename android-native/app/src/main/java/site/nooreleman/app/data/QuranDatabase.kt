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

    fun ayahCount(): Int = db.rawQuery("SELECT COUNT(*) FROM ayahs", null).use { cursor ->
        if (cursor.moveToFirst()) cursor.getInt(0) else 0
    }

    override fun close() = db.close()

    companion object {
        private const val ASSET_NAME = "quran.db"
        private const val DB_NAME = "quran.db"

        /**
         * الشاشة الواحدة بتفتح القاعدة أكتر من مرة في نفس اللحظة (فهرس السور
         * وفهرس الأجزاء بيحملوا مع بعض)، فأول نسخ للـassets لازم يبقى محمي،
         * وإلا اتنين هيكتبوا على نفس الملف المؤقت وواحد منهم يلاقيه اتمسح.
         */
        private val openLock = Any()

        /** بينسخ الملف من الـassets أول مرة، وبعد كده بيفتحه للقراءة بس. */
        fun open(context: Context): QuranDatabase {
            val target = context.getDatabasePath(DB_NAME)
            synchronized(openLock) {
                if (!target.exists()) {
                    target.parentFile?.mkdirs()
                    // اسم مؤقت فريد لكل محاولة: مفيش نسختين بيكتبوا على بعض.
                    val temp = File.createTempFile(DB_NAME, ".tmp", target.parentFile)
                    try {
                        context.assets.open(ASSET_NAME).use { input ->
                            temp.outputStream().use { output -> input.copyTo(output) }
                        }
                        // renameTo ذرّي: يا إما الملف اتنقل كامل، يا إما حد تاني سبقنا.
                        if (!temp.renameTo(target) && !target.exists()) {
                            temp.copyTo(target, overwrite = true)
                        }
                    } finally {
                        if (temp.exists()) temp.delete()
                    }
                }
            }
            return QuranDatabase(SQLiteDatabase.openDatabase(target.path, null, SQLiteDatabase.OPEN_READONLY))
        }
    }
}
