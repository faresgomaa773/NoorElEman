package site.nooreleman.app.data

data class Surah(
    val number: Int,
    val name: String,
    val englishName: String,
    val ayahCount: Int,
    val revelationType: String,
    val slug: String,
)

data class Juz(
    val number: Int,
    val startSurah: Int,
    val startAyah: Int,
    val ayahCount: Int,
)

data class Ayah(
    val surah: Int,
    val numberInSurah: Int,
    val text: String,
    val juz: Int,
    val page: Int,
)

/** نتيجة بحث: الآية والسورة اللي هي فيها. */
data class SearchHit(
    val surah: Int,
    val surahName: String,
    val numberInSurah: Int,
    val text: String,
    val juz: Int,
    val page: Int,
)
