package site.nooreleman.app.data

import android.content.Context
import android.content.SharedPreferences
import java.time.LocalDate

enum class DailyGoal(val title: String, val route: String) {
    Morning("أذكار الصباح", "adhkar/morning"),
    Evening("أذكار المساء", "adhkar/evening"),
    Dua("قراءة دعاء", "duas"),
    Hadith("قراءة حديث", "hadith"),
}

data class DailySummary(val date: LocalDate, val completed: Set<DailyGoal>, val days: Set<Long>) {
    val complete get() = completed.size == DailyGoal.entries.size
    val streak: Int get() {
        val last = date.toEpochDay() - if (complete) 0 else 1
        var length = 0
        while (last - length in days) length++
        return length
    }
    val best: Int get() {
        var longest = 0
        for (first in days) {
            if (first - 1 in days) continue
            var next = first + 1
            while (next in days) next++
            longest = maxOf(longest, (next - first).toInt())
        }
        return longest
    }
}

// Only completed dates are kept long term. Reading IDs and counters refer to one local day.
class DailyWird(val prefs: SharedPreferences) {
    private fun idsKey(goal: DailyGoal) = "read-${goal.name}"
    fun readings(goal: DailyGoal, day: LocalDate): Set<String> =
        if (prefs.getString("date-${goal.name}", null) == day.toString())
            prefs.getStringSet(idsKey(goal), emptySet()).orEmpty().toSet()
        else emptySet()

    fun toggle(goal: DailyGoal, id: String, day: LocalDate) {
        require(goal == DailyGoal.Dua || goal == DailyGoal.Hadith)
        val ids = readings(goal, day).toMutableSet()
        if (!ids.add(id)) ids.remove(id)
        prefs.edit().putString("date-${goal.name}", day.toString()).putStringSet(idsKey(goal), ids).apply()
        mark(goal, ids.isNotEmpty(), day)
    }

    internal fun mark(goal: DailyGoal, done: Boolean, day: LocalDate) {
        val key = "goal-${goal.name}"
        val stamp = day.toEpochDay()
        if ((prefs.getLong(key, Long.MIN_VALUE) == stamp) == done) return
        val dates = prefs.getStringSet("full-days", emptySet()).orEmpty().toMutableSet()
        val editor = prefs.edit()
        if (done) editor.putLong(key, stamp) else editor.remove(key)
        if (done && DailyGoal.entries.all { it == goal || isDone(it, day) }) dates.add(stamp.toString())
        else dates.remove(stamp.toString())
        editor.putStringSet("full-days", dates).apply()
    }

    fun isDone(goal: DailyGoal, day: LocalDate) =
        prefs.getLong("goal-${goal.name}", Long.MIN_VALUE) == day.toEpochDay()

    fun summary(day: LocalDate) = DailySummary(
        day, DailyGoal.entries.filter { isDone(it, day) }.toSet(),
        prefs.getStringSet("full-days", emptySet()).orEmpty().mapNotNull { it.toLongOrNull() }
            .filter { it <= day.toEpochDay() }.toSet(),
    )

    companion object {
        fun open(context: Context) = DailyWird(context.getSharedPreferences(AdhkarProgress.PREFS_NAME, Context.MODE_PRIVATE))
    }
}
