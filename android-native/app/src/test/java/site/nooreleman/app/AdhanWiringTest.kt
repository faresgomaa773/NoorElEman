package site.nooreleman.app

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import site.nooreleman.app.adhan.AdhanAlarmReceiver
import site.nooreleman.app.adhan.AdhanAlarms
import site.nooreleman.app.adhan.AdhanAudioPlayer
import site.nooreleman.app.adhan.AdhanAudioSource
import site.nooreleman.app.adhan.AdhanPlaybackService
import site.nooreleman.app.adhan.AdhanScheduler
import site.nooreleman.app.adhan.MediaPlayerAdhanPlayer
import site.nooreleman.app.data.AdhanPreferences
import site.nooreleman.app.prayer.Prayer
import site.nooreleman.app.ui.adhan.AdhanPermissionRow
import site.nooreleman.app.ui.adhan.AdhanPermissionsUi
import site.nooreleman.app.ui.adhan.AdhanSettingsAction
import site.nooreleman.app.ui.adhan.AdhanSettingsIntents
import site.nooreleman.app.adhan.AdhanPermissionState
import site.nooreleman.app.adhan.AdhanPermissions
import site.nooreleman.app.adhan.AdhanPermissionStep
import java.time.Instant

/**
 * الربط من طرف لطرف على أندرويد وهمي: التطبيق بيتفتح → المنبّه بيتظبط →
 * الاختيار الافتراضي «تنبيه» → المنبّه بيضرب → الإشعار بيطلع باسم الصلاة
 * العربي من غير صوت.
 *
 * ده بديل اختبار الجهاز الحقيقي، وبيغطي نفس السلسلة ما عدا تشغيل ملف صوت
 * فعلي (مفيش ملف صوت في الريبو بالتصميم).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AdhanWiringTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val alarms: AlarmManager = context.getSystemService(AlarmManager::class.java)
    private val now: Instant = Instant.parse("2026-12-15T10:07:42Z")

    @After
    fun resetPlayerFactory() {
        AdhanPlaybackService.playerFactory = { MediaPlayerAdhanPlayer(it) }
    }

    @Test
    fun openingTheAppSchedulesTheNextPrayerAlarm() {
        val trigger = AdhanScheduler.scheduleNext(context, now)
        assertTrue("مفيش منبّه اتظبط لما التطبيق فتح", trigger != null)
        assertEquals(trigger!!.at.toEpochMilli(), shadowOf(alarms).scheduledAlarms.first().triggerAtTime)
    }

    @Test
    fun theDefaultChoiceIsNotificationAndNothingIsPlayed() {
        val preferences = AdhanPreferences.open(context)
        assertEquals(null, preferences.selectedSoundId)

        var played = false
        AdhanPlaybackService.playerFactory = { _ ->
            object : AdhanAudioPlayer {
                override fun play(source: AdhanAudioSource) {
                    played = true
                }

                override fun stop() = Unit
                override val isPlaying: Boolean get() = false
            }
        }

        val next = AdhanScheduler.nextTrigger(
            context,
            site.nooreleman.app.prayer.PrayerCities.byId("makkah")!!,
            now,
        )!!
        AdhanAlarmReceiver().onReceive(context, AdhanAlarms.fireIntent(context, next.prayer))

        val controller = Robolectric.buildService(
            AdhanPlaybackService::class.java,
            Intent(context, AdhanPlaybackService::class.java)
                .setAction(AdhanPlaybackService.ACTION_PLAY)
                .putExtra(AdhanPlaybackService.EXTRA_PRAYER, next.prayer.name),
        ).create()
        controller.startCommand(0, 0)

        val notifications = shadowOf(context.getSystemService(NotificationManager::class.java)).allNotifications
        assertEquals(1, notifications.size)
        val title = notifications.first().extras.getCharSequence("android.title").toString()
        assertTrue("العنوان مش بالعربي: $title", title.contains("العصر"))
        assertFalse("اتشغّل صوت والاختيار «تنبيه»", played)
    }

    @Test
    fun permissionRowsShowOnlyWhatIsMissingAndInBlockingOrder() {
        val readiness = AdhanPermissions.assess(
            AdhanPermissionState(sdkInt = 34, notificationsGranted = false, canScheduleExactAlarms = true, ignoringBatteryOptimizations = false),
        )
        val rows = AdhanPermissionsUi.rows(readiness)
        assertEquals(
            listOf(AdhanPermissionStep.Notifications, AdhanPermissionStep.BatteryOptimization),
            rows.map { it.step },
        )
        assertTrue(rows.first().blocking)
        assertFalse(rows.last().blocking)
        rows.forEach { row: AdhanPermissionRow ->
            assertTrue("شرح فاضي لـ${row.step}", row.explanation.isNotBlank())
            assertTrue("عنوان فاضي لـ${row.step}", row.title.isNotBlank())
        }
    }

    @Test
    fun aReadyDeviceSaysSo() {
        val readiness = AdhanPermissions.assess(
            AdhanPermissionState(sdkInt = 34, notificationsGranted = true, canScheduleExactAlarms = true, ignoringBatteryOptimizations = true),
        )
        assertTrue(AdhanPermissionsUi.rows(readiness).isEmpty())
        assertEquals("كل حاجة جاهزة، والأذان هيشتغل في وقته.", AdhanPermissionsUi.summary(readiness))
    }

    @Test
    fun eachPermissionButtonOpensItsOwnSystemScreen() {
        assertEquals(
            Settings.ACTION_APP_NOTIFICATION_SETTINGS,
            AdhanSettingsIntents.intent(context, AdhanSettingsAction.Notifications).action,
        )
        assertEquals(
            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
            AdhanSettingsIntents.intent(context, AdhanSettingsAction.ExactAlarms).action,
        )
        assertEquals(
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            AdhanSettingsIntents.intent(context, AdhanSettingsAction.BatteryOptimization).action,
        )
        AdhanSettingsAction.entries.forEach { action ->
            val intent = AdhanSettingsIntents.intent(context, action)
            // شاشة الإشعارات بتاخد اسم الحزمة في extra، والتانيتين في data.
            val targeted = intent.data?.schemeSpecificPart == context.packageName ||
                intent.getStringExtra(Settings.EXTRA_APP_PACKAGE) == context.packageName
            assertTrue("النية مش موجّهة للتطبيق: $action", targeted)
        }
    }
}
