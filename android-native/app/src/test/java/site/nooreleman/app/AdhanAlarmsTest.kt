package site.nooreleman.app

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
import site.nooreleman.app.adhan.AdhanBootReceiver
import site.nooreleman.app.adhan.AdhanPlaybackService
import site.nooreleman.app.adhan.AdhanSchedule
import site.nooreleman.app.adhan.AlarmMode
import site.nooreleman.app.prayer.Prayer
import java.time.Instant

/**
 * المنبّهات والخدمة على أندرويد وهمي (Robolectric):
 * منبّه واحد في الميعاد الصح، إعادة الجدولة بعد ما يضرب، والإقلاع بيرجّعها،
 * والخدمة بتطلع إشعار «تنبيه» وبتقفل نفسها لما مفيش ملف صوت.
 *
 * مسار تشغيل الصوت نفسه مش بيتختبر هنا: مفيش ملف صوت في الريبو، فالحالة
 * الحقيقية الوحيدة دلوقتي هي «تنبيه».
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AdhanAlarmsTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val alarms: AlarmManager = context.getSystemService(AlarmManager::class.java)

    private val trigger = AdhanSchedule.Trigger(Prayer.Asr, Instant.parse("2026-12-15T12:20:00Z"))

    @After
    fun resetPlayerFactory() {
        AdhanPlaybackService.playerFactory = { site.nooreleman.app.adhan.MediaPlayerAdhanPlayer(it) }
    }

    @Test
    fun schedulingAnExactAlarmPutsOneAlarmAtTheTriggerTime() {
        assertTrue(AdhanAlarms.schedule(context, trigger, AlarmMode.Exact))
        val scheduled = shadowOf(alarms).scheduledAlarms
        assertEquals(1, scheduled.size)
        assertEquals(trigger.at.toEpochMilli(), scheduled.first().triggerAtTime)
    }

    @Test
    fun anInexactAlarmIsStillScheduledAtTheTriggerTime() {
        assertTrue(AdhanAlarms.schedule(context, trigger, AlarmMode.Inexact))
        assertEquals(trigger.at.toEpochMilli(), shadowOf(alarms).scheduledAlarms.first().triggerAtTime)
    }

    @Test
    fun cancellingRemovesTheAlarm() {
        AdhanAlarms.schedule(context, trigger, AlarmMode.Exact)
        assertEquals(1, shadowOf(alarms).scheduledAlarms.size)
        AdhanAlarms.cancel(context, trigger.prayer)
        assertTrue(shadowOf(alarms).scheduledAlarms.isEmpty())
    }

    @Test
    fun theAlarmReceiverStartsTheServiceAndSchedulesTheNextPrayer() {
        val intent = AdhanAlarms.fireIntent(context, Prayer.Asr)
        AdhanAlarmReceiver().onReceive(context, intent)

        val started = shadowOf(context as android.app.Application).nextStartedService
        assertNotNull("المستقبل ماشغّلش خدمة الأذان", started)
        assertEquals(AdhanPlaybackService.ACTION_PLAY, started.action)
        assertEquals(Prayer.Asr.name, started.getStringExtra(AdhanPlaybackService.EXTRA_PRAYER))

        // وبعد ما ضرب، لازم يبقى في منبّه للصلاة الجاية.
        assertTrue("مفيش منبّه اتجدول بعد ما المنبّه ضرب", shadowOf(alarms).scheduledAlarms.isNotEmpty())
    }

    @Test
    fun theBootReceiverSchedulesAPrayerAlarm() {
        AdhanBootReceiver().onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))
        assertTrue("مفيش منبّه بعد الإقلاع", shadowOf(alarms).scheduledAlarms.isNotEmpty())
    }

    @Test
    fun theBootReceiverIgnoresOtherBroadcasts() {
        // التطبيق نفسه بيجدول منبّه لما بيتفتح، فالقياس على الفرق مش على الصفر.
        val before = shadowOf(alarms).scheduledAlarms.size
        AdhanBootReceiver().onReceive(context, Intent(Intent.ACTION_AIRPLANE_MODE_CHANGED))
        assertEquals(before, shadowOf(alarms).scheduledAlarms.size)
    }

    @Test
    fun withNoSoundTheServicePostsANotificationWithoutAudioAndStopsItself() {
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

        val controller = Robolectric.buildService(
            AdhanPlaybackService::class.java,
            Intent(context, AdhanPlaybackService::class.java)
                .setAction(AdhanPlaybackService.ACTION_PLAY)
                .putExtra(AdhanPlaybackService.EXTRA_PRAYER, Prayer.Asr.name),
        ).create()
        controller.startCommand(0, 0)

        val manager = context.getSystemService(NotificationManager::class.java)
        val notifications = shadowOf(manager).allNotifications
        assertEquals(1, notifications.size)
        val notification = notifications.first()
        assertTrue(notification.extras.getCharSequence("android.title").toString().contains("العصر"))
        // «تنبيه» مش تشغيل صوت
        assertFalse("اتشغّل صوت مع إن الاختيار «تنبيه»", played)
        assertEquals(0, notification.actions?.size ?: 0)
        assertTrue("الخدمة مقفلتش نفسها بعد الإشعار", shadowOf(controller.get()).isStoppedBySelf)
    }
}
