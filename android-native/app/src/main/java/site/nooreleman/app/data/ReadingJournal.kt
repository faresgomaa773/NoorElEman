package site.nooreleman.app.data

import android.content.Context
import android.net.Uri
import org.json.JSONObject
import java.util.UUID
import java.time.LocalDate

private fun uniqueId() = UUID.randomUUID().toString()
private fun checkedId(value: String) = UUID.fromString(value).toString().also { require(it == value) }
private val dates = LocalDate.of(2000,1,1).toEpochDay()..LocalDate.of(2200,1,1).toEpochDay()

internal data class ReadingJournal(
    val id: String = uniqueId(),
    val name: String = "قارئ نور الإيمان",
    val named: Long = 0,
    val plan: String = id,
    val start: Long = 0,
    val duration: Int = 0,
    val planned: Long = 0,
    val page: Int = 1,
    val visited: Long = 0,
    val marks: Map<String, Long> = emptyMap(),
) {
    init {
        checkedId(id)
        checkedId(plan)
        require(name.isNotBlank() && name.length <= 40 && name.none { it.isISOControl() })
        require(duration == 0 && start == 0L || duration in listOf(15,30,60,90) && start in dates)
        require(page in 1..604 && listOf(named, planned, visited).all { it in 0..7258118400000L })
    }

    fun done(n: Int) = "$plan/$n" in marks
    fun next() = (1..604).firstOrNull { !done(it) }
    fun count() = (1..604).count { done(it) }
    fun mark(n: Int, day: Long): ReadingJournal {
        require(n in 1..604 && day in dates)
        return if (done(n)) this else copy(marks = marks + ("$plan/$n" to day))
    }
    fun begin(days: Int, day: Long) = copy(
        plan = uniqueId(), start = day, duration = days, planned = System.currentTimeMillis(),
    )
    fun remainingToday(day: Long): Int {
        if (duration == 0) return 0
        val days = (start + duration - day).coerceIn(1L, duration.toLong()).toInt()
        val today = marks.count { it.key.startsWith("$plan/") && it.value == day }
        return ((604 - count() + today + days - 1) / days - today).coerceAtLeast(0)
    }
    fun merge(other: ReadingJournal): ReadingJournal {
        require(id == other.id)
        val profile = maxOf(this, other, compareBy({ it.named }, { it.name }))
        val latest = maxOf(this, other, compareBy({ it.visited }, { it.page }))
        val active = maxOf(this, other, compareBy({ it.planned }, { it.plan }))
        val all = marks.toMutableMap()
        other.marks.forEach { (k, v) -> all[k] = minOf(v, all[k] ?: v) }
        return active.copy(name = profile.name, named = profile.named, page = latest.page,
            visited = latest.visited, marks = all)
    }
    fun json() = JSONObject().put("schema","noor.reading.1").put("id",id).put("name",name)
        .put("named",named).put("plan",plan).put("start",start).put("duration",duration)
        .put("planned",planned).put("page",page).put("visited",visited).put("marks",JSONObject(marks)).toString()

    companion object {
        fun parse(raw: String): ReadingJournal = with(JSONObject(raw)) {
            require(getString("schema") == "noor.reading.1")
            val data = getJSONObject("marks")
            val history = data.keys().asSequence().associateWith { key ->
                checkedId(key.substringBefore('/'))
                val n = key.substringAfter('/').toInt()
                require(n in 1..604 && key.endsWith("/$n"))
                data.getString(key).toLong().also { require(it in dates) }
            }
            ReadingJournal(getString("id"),getString("name"),getString("named").toLong(),
                getString("plan"),getString("start").toLong(),getString("duration").toInt(),
                getString("planned").toLong(),getString("page").toInt(),getString("visited").toLong(),history)
        }
    }
}

internal class JournalStore(context: Context) {
    private val prefs = context.getSharedPreferences("reading-v1", Context.MODE_PRIVATE)
    private companion object { val lock = Any() }
    private fun combine(j: ReadingJournal) = find(j.id)?.merge(j) ?: j
    fun find(id: String) = prefs.getString("record-$id", null)?.let { ReadingJournal.parse(it) }
    fun current() = prefs.getString("active", null)?.let(::find) ?: ReadingJournal().also { save(it) }
    fun checkpoint(j: ReadingJournal) = synchronized(lock) {
        check(prefs.edit().putString("record-"+j.id, combine(j).json()).commit())
    }
    fun save(j: ReadingJournal) = synchronized(lock) {
        prefs.edit().putString("record-"+j.id, combine(j).json()).putString("active", j.id).apply()
    }
    fun profiles() = prefs.all.keys.filter { it.startsWith("record-") }.mapNotNull { find(it.removePrefix("record-")) }
    fun link(id: String, uri: Uri?) = prefs.edit().putString("link-$id", uri?.toString()).apply()
    fun linked(id: String) = prefs.getString("link-$id", null)?.let { Uri.parse(it) }
}

internal class JournalFile(context: Context, private val uri: Uri) {
    private val resolver = context.contentResolver
    init { require(uri.scheme == "content") }
    fun read(): ReadingJournal {
        val raw = requireNotNull(resolver.openInputStream(uri)).use { input ->
            val out = java.io.ByteArrayOutputStream()
            val buf = ByteArray(8192)
            while (true) {
                val n = input.read(buf)
                if (n < 0) break
                require(out.size() + n <= 4194304)
                out.write(buf,0,n)
            }
            out.toString("UTF-8")
        }
        return ReadingJournal.parse(raw)
    }
    fun write(j: ReadingJournal) {
        val bytes = j.json().toByteArray()
        require(bytes.size <= 4194304)
        requireNotNull(resolver.openOutputStream(uri,"wt")).use { it.write(bytes) }
        check(read() == j)
    }
}
