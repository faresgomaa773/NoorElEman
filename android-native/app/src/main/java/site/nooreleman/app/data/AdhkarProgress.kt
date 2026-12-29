package site.nooreleman.app.data

import java.time.LocalDate
import android.content.Context
import android.content.SharedPreferences

/** Undated counts from older releases cannot establish completion on a particular day. */
class AdhkarProgress(private val prefs: SharedPreferences, private val today: () -> LocalDate = { LocalDate.now() }) {

    private val wird = DailyWird(prefs)
    private fun key(id: String) = "adhkar_$id"
    private fun count(id: String, date: LocalDate): Int =
        if (prefs.getLong("day_$id", Long.MIN_VALUE) == date.toEpochDay())
            prefs.getInt(key(id), 0).coerceAtLeast(0)
        else 0

    fun countOf(id: String) = count(id, today())
    fun isComplete(item: AdhkarItem) = countOf(item.id) >= item.repeatCount.coerceAtLeast(1)

    fun increment(id: String, repeatCount: Int): Int {
        val date = today()
        val limit = repeatCount.coerceAtLeast(1)
        val next = (count(id, date) + 1).coerceAtMost(limit)
        prefs.edit().putLong("day_$id", date.toEpochDay()).putInt(key(id), next).apply()
        if (next == limit) AdhkarData.all.firstOrNull { it.id == id }?.let { update(it.category, date) }
        return next
    }

    fun reset(id: String) {
        prefs.edit().remove(key(id)).remove("day_$id").apply()
        AdhkarData.all.firstOrNull { it.id == id }?.let { update(it.category, today()) }
    }

    fun resetCategory(items: List<AdhkarItem>) {
        val editor = prefs.edit()
        items.forEach { editor.remove(key(it.id)).remove("day_${it.id}") }
        editor.apply()
        items.map { it.category }.distinct().forEach { update(it, today()) }
    }

    private fun update(category: AdhkarCategory, date: LocalDate) {
        val items = AdhkarData.forCategory(category)
        val goal = if (category == AdhkarCategory.Morning) DailyGoal.Morning else DailyGoal.Evening
        wird.mark(goal, items.isNotEmpty() && items.all { count(it.id, date) >= it.repeatCount.coerceAtLeast(1) }, date)
    }

    companion object {
        const val PREFS_NAME = "adhkar_progress"

        fun open(context: Context): AdhkarProgress =
            AdhkarProgress(context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE))
    }
}
