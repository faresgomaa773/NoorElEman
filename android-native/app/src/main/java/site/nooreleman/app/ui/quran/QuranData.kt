package site.nooreleman.app.ui.quran

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import site.nooreleman.app.data.Ayah
import site.nooreleman.app.data.Juz
import site.nooreleman.app.data.Bookmarks
import site.nooreleman.app.data.QuranDatabase
import site.nooreleman.app.data.SavedAyah
import site.nooreleman.app.data.SearchHit
import site.nooreleman.app.data.Surah

/** تحميل الفهرس والنص بعيد عن الـmain thread. */
object QuranData {
    suspend fun surahs(context: Context): List<Surah> = withContext(Dispatchers.IO) {
        QuranDatabase.open(context).use { it.surahs() }
    }

    suspend fun juz(context: Context): List<Juz> = withContext(Dispatchers.IO) {
        QuranDatabase.open(context).use { it.juz() }
    }

    suspend fun surah(context: Context, number: Int): Surah? = withContext(Dispatchers.IO) {
        QuranDatabase.open(context).use { it.surah(number) }
    }

    suspend fun ayahs(context: Context, surah: Int): List<Ayah> = withContext(Dispatchers.IO) {
        QuranDatabase.open(context).use { it.ayahs(surah) }
    }

    /** آية واحدة بشكل نتيجة بحث — بتستخدمها أسماء الآيات في البحث الموحّد. */
    suspend fun ayahHit(context: Context, surah: Int, ayah: Int): SearchHit? = withContext(Dispatchers.IO) {
        QuranDatabase.open(context).use { db ->
            val found = db.ayah(surah, ayah) ?: return@use null
            SearchHit(
                surah = found.surah,
                surahName = db.surah(found.surah)?.name.orEmpty(),
                numberInSurah = found.numberInSurah,
                text = found.text,
                juz = found.juz,
                page = found.page,
            )
        }
    }

    /**
     * البحث: الأول صارم، ولو ما لاقاش حاجة والكلمة تنفع للبحث الفضفاض
     * (٣ حروف على الأقل بعد شيل الهمزة وحروف المد) بيجرّب الخطة التانية.
     *
     * ملاحظة: الشاشة ما بتقولش للمستخدم إن دي نتايج «تقريبية» — ده لسه
     * ناقص، ومحتاج علامة تطلع من هنا للواجهة.
     */
    suspend fun search(context: Context, query: String, limit: Int = 50): List<SearchHit> =
        withContext(Dispatchers.IO) {
            QuranDatabase.open(context).use { db ->
                val strict = db.search(query, limit = limit)
                if (strict.isNotEmpty()) strict else db.searchLoose(query, limit = limit)
            }
        }

    /** عدد مطابقات الاستعلام في الآيات — بيتعرض في شاشة البحث. */
    suspend fun searchCount(context: Context, query: String): Int = withContext(Dispatchers.IO) {
        QuranDatabase.open(context).use { db -> db.countSearch(query) }
    }

    /** المحفوظات كاملة، بترتيب السورة والآية، ومعاها اسم السورة. */
    suspend fun bookmarks(context: Context): List<SavedAyah> = withContext(Dispatchers.IO) {
        val ordered = Bookmarks.open(context).ordered()
        if (ordered.isEmpty()) return@withContext emptyList()
        QuranDatabase.open(context).use { db ->
            ordered.mapNotNull { (surahNumber, ayahNumber) ->
                val ayah = db.ayah(surahNumber, ayahNumber) ?: return@mapNotNull null
                val surah = db.surah(surahNumber) ?: return@mapNotNull null
                SavedAyah(
                    surah = ayah.surah,
                    surahName = surah.name,
                    numberInSurah = ayah.numberInSurah,
                    text = ayah.text,
                )
            }
        }
    }
}

/**
 * حالة تحميل بسيطة للفهرس.
 *
 * [Failed] موجودة لأن فتح القاعدة ممكن يفشل فعلًا: الملف اتلف، أو المساحة
 * خلصت وقت نسخ الـassets، أو الملف اتمسح. قبل كده كان الاستثناء بيتوه جوه
 * الكوروتين والشاشة تفضل «بنفتح…» للأبد من غير أي رسالة.
 */
sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data class Ready<T>(val value: T) : LoadState<T>
    data class Failed(val reason: String) : LoadState<Nothing>
}

/** بيحوّل نتيجة التحميل لحالة، وأي استثناء بيبقى Failed مش تحميل أبدي. */
suspend fun <T> loadState(load: suspend () -> T): LoadState<T> =
    try {
        LoadState.Ready(load())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Throwable) {
        LoadState.Failed(error.message ?: error::class.simpleName ?: "خطأ غير معروف")
    }

@Composable
fun <T> rememberLoaded(key: Any?, load: suspend () -> T): LoadState<T> {
    val state = produceState<LoadState<T>>(initialValue = LoadState.Loading, key1 = key) {
        value = loadState(load)
    }
    return state.value
}
