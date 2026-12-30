package site.nooreleman.app

import android.app.PendingIntent
import android.appwidget.*
import android.content.*
import android.widget.RemoteViews
import site.nooreleman.app.data.*
import site.nooreleman.app.notifications.WirdReminders
import site.nooreleman.app.prayer.CalculationMethods
import site.nooreleman.app.ui.prayer.*
import site.nooreleman.app.ui.theme.arabicDigits
import java.time.*

class PrayerWidget : NoorWidget() {
    companion object { const val OPEN = "site.nooreleman.app.OPEN_PRAYER" }
}
class WirdWidget : NoorWidget()

open class NoorWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        if (ids.isEmpty()) return
        val prayer = this is PrayerWidget
        val view = RemoteViews(context.packageName, R.layout.noor_widget)
        val intent = Intent(context, MainActivity::class.java)
            .setAction(if (prayer) PrayerWidget.OPEN else WirdReminders.OPEN)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        view.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(context,0,intent,PendingIntent.FLAG_IMMUTABLE))
        if (prayer) {
            val city = PrayerPreferences.open(context).location(ZoneId.systemDefault())
            val prefs = SettingsPreferences.open(context)
            val next = PrayerUi.state(city, Instant.now(), CalculationMethods.byId(prefs.calculationMethod),prefs.adhanOffsetMinutes)?.next
            view.setTextViewText(R.id.widget_title, "الصلاة القادمة · "+city.name)
            view.setTextViewText(R.id.widget_value, if (next == null) "عرض المواقيت" else
                PrayerFormat.name(next.prayer)+"  "+PrayerFormat.clock(next.at.atZone(city.zone).toLocalTime()))
        } else {
            val summary = DailyWird.open(context).summary(LocalDate.now())
            view.setTextViewText(R.id.widget_title,"وردي اليومي")
            view.setTextViewText(R.id.widget_value, if (summary.complete) "اكتمل الورد ✓" else
                arabicDigits("${summary.completed.size} من ${DailyGoal.entries.size} مهام"))
        }
        manager.updateAppWidget(ids,view)
    }
    companion object {
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            for (provider in listOf(PrayerWidget(),WirdWidget())) {
                provider.onUpdate(context,manager,manager.getAppWidgetIds(ComponentName(context,provider.javaClass)))
            }
        }
    }
}
