package site.nooreleman.app

import site.nooreleman.app.prayer.PrayerLocation
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** صف من ملفات المرجع: مدينة وتاريخ وست مواقيت بالساعة المحلية. */
data class ReferenceRow(
    val city: String,
    val date: String,
    val times: List<String>,
    val source: String? = null,
    /** لحظات UTC بالثواني لما الملف بيخزّن أرقام بدل ساعة محلية (مرجع المكتبة). */
    val instants: List<Long> = emptyList(),
)

/**
 * قارئ ملفات المرجع اللي في test/resources.
 * كل ملف قسمين: `# cities:` (المدن بإحداثياتها) و`# rows:` (المواقيت).
 */
object PrayerTestData {

    private val CLOCK: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun parse(name: String): Pair<Map<String, PrayerLocation>, List<ReferenceRow>> {
        val cities = linkedMapOf<String, PrayerLocation>()
        val rows = mutableListOf<ReferenceRow>()
        var section = ""
        lines(name).forEach { raw ->
            val line = raw.trimEnd()
            if (line.isBlank()) return@forEach
            if (line.startsWith("#")) {
                if (line.contains("cities:")) section = "cities"
                if (line.contains("rows:")) section = "rows"
                return@forEach
            }
            val cells = line.split('\t')
            if (section == "cities" && cells.size >= 5) {
                cities[cells[0]] = PrayerLocation(
                    id = cells[0],
                    name = cells[1],
                    latitude = cells[2].toDouble(),
                    longitude = cells[3].toDouble(),
                    zone = ZoneId.of(cells[4]),
                )
            } else if (cells.size >= 8) {
                val times = cells.subList(2, 8)
                rows += ReferenceRow(
                    city = cells[0],
                    date = cells[1],
                    times = times,
                    source = cells.getOrNull(8),
                    instants = if (times.all { it.toLongOrNull() != null }) times.map { it.toLong() } else emptyList(),
                )
            }
        }
        return cities to rows
    }

    fun clock(instant: Instant, zone: ZoneId): String = CLOCK.format(instant.atZone(zone))

    private fun lines(name: String): List<String> {
        val stream = PrayerTestData::class.java.getResourceAsStream("/$name")
            ?: error("ملف المرجع مش موجود في الاختبارات: $name")
        return stream.bufferedReader().use { it.readLines() }
    }
}
