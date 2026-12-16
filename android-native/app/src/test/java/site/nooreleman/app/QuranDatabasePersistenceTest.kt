package site.nooreleman.app

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import site.nooreleman.app.data.QuranDatabase

/**
 * القاعدة بتتشحن كملف جاهز (assets/quran.db) ومفيش Room ولا ترحيل هدّام.
 * الاختبار بيتأكد إن الملف بيفتح على الجهاز وفيه العدد المتوقع.
 */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class QuranDatabasePersistenceTest {

    private val context: Context = ApplicationProvider.getApplicationContext()

    @Test
    fun shippedDatabaseOpensWithAllSurahs() {
        QuranDatabase.open(context).use { db ->
            val surahs = db.surahs()
            assertEquals("عدد السور لازم يكون 114", 114, surahs.size)
            assertEquals("اسم السورة الأولى", "الفاتحة", surahs.first().name)
            assertEquals("عدد آيات البقرة", 286, surahs.first { it.number == 2 }.ayahCount)
        }
    }

    @Test
    fun textIsStoredComplete() {
        QuranDatabase.open(context).use { db ->
            val ayahs = db.ayahs(1)
            assertEquals("سورة الفاتحة 7 آيات", 7, ayahs.size)
            assertTrue("نص الآية الأولى مش فاضي", ayahs.first().text.isNotBlank())
            assertTrue(
                "البسملة موجودة في النص المخزّن للفاتحة",
                ayahs.first().text.contains("بِسْمِ"),
            )
        }
    }
}
