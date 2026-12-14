package site.nooreleman.app.ui.quran

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import site.nooreleman.app.data.Ayah
import site.nooreleman.app.data.Juz
import site.nooreleman.app.data.QuranDatabase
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

    suspend fun search(context: Context, query: String): List<SearchHit> = withContext(Dispatchers.IO) {
        QuranDatabase.open(context).use { it.search(query) }
    }
}

/** حالة تحميل بسيطة للفهرس. */
sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data class Ready<T>(val value: T) : LoadState<T>
}

@Composable
fun <T> rememberLoaded(key: Any?, load: suspend () -> T): LoadState<T> {
    val state = produceState<LoadState<T>>(initialValue = LoadState.Loading, key1 = key) {
        value = LoadState.Ready(load())
    }
    return state.value
}
