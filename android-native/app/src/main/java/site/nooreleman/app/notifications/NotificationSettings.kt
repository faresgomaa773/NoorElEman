package site.nooreleman.app.notifications

import android.content.Context
import android.content.SharedPreferences

/** إعدادات الإشعارات محفوظة محليًا (نفس نمط باقي التفضيلات في التطبيق). */
class NotificationSettings(private val prefs: SharedPreferences) {

    var enabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_ENABLED, value).apply()

    var soundMode: SoundMode
        get() = SoundMode.fromId(prefs.getString(KEY_SOUND, null))
        set(value) = prefs.edit().putString(KEY_SOUND, value.id).apply()

    var reminderMinutes: Int
        get() = prefs.getInt(KEY_REMINDER, 0).takeIf { it in AlarmPreferences.REMINDER_CHOICES } ?: 0
        set(value) = prefs.edit().putInt(KEY_REMINDER, value).apply()

    /** المستخدم شاف شرح توفير البطارية وقفله. */
    var batteryHintDismissed: Boolean
        get() = prefs.getBoolean(KEY_BATTERY_HINT, false)
        set(value) = prefs.edit().putBoolean(KEY_BATTERY_HINT, value).apply()

    fun alarmPreferences(): AlarmPreferences = AlarmPreferences(
        enabled = enabled,
        soundMode = soundMode,
        reminderMinutes = reminderMinutes,
    )

    companion object {
        private const val FILE = "prayer_notifications"
        private const val KEY_ENABLED = "enabled"
        private const val KEY_SOUND = "sound_mode"
        private const val KEY_REMINDER = "reminder_minutes"
        private const val KEY_BATTERY_HINT = "battery_hint_dismissed"

        fun open(context: Context): NotificationSettings =
            NotificationSettings(context.getSharedPreferences(FILE, Context.MODE_PRIVATE))
    }
}
