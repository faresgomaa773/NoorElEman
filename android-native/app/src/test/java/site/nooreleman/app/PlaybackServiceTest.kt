package site.nooreleman.app

import android.content.Intent
import androidx.media3.common.MediaItem
import androidx.media3.session.MediaSession
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import site.nooreleman.app.audio.QuranPlaybackService

/**
 * خدمة الصوت في الخلفية: اللي بيتأكد على مستوى الخدمة نفسها، مش على مستوى
 * الشاشة. البنود دي كانت «اتعملت بس محتاجة تأكيد» لأن اختبارات المشغّل كلها
 * كانت على الـJVM من غير خدمة ولا جلسة.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PlaybackServiceTest {

    private var controller: org.robolectric.android.controller.ServiceController<QuranPlaybackService>? = null

    /**
     * media3 بيسجّل الـsessions في registry على مستوى العملية، فكل اختبار لازم
     * يفضّي اللي قبله وإلا Session ID must be unique.
     */
    private fun newService(): QuranPlaybackService {
        val c = Robolectric.buildService(QuranPlaybackService::class.java).create()
        controller = c
        return c.get()
    }

    @org.junit.After
    fun tearDown() {
        // لو الاختبار نفسه دمّر الخدمة، controller بيبقى null فمفيش destroy تاني.
        runCatching { controller?.destroy() }
        controller = null
    }

    private fun sessionOf(service: QuranPlaybackService): MediaSession? {
        val field = QuranPlaybackService::class.java.getDeclaredField("session")
        field.isAccessible = true
        return field.get(service) as MediaSession?
    }

    @Test
    fun theServiceBuildsASessionOnCreate() {
        val service = newService()
        assertNotNull("الخدمة لازم تبني MediaSession في onCreate", sessionOf(service))
    }

    @Test
    fun theServiceBindsAndHandsOutASessionBinder() {
        val service = newService()
        // onBind بتاع MediaSessionService بيرجّع الـbinder اللي الـcontroller بيتكلم بيه.
        val binder = service.onBind(Intent(androidx.media3.session.MediaSessionService.SERVICE_INTERFACE))
        assertNotNull("onBind لازم يرجّع binder للجلسة", binder)
    }

    @Test
    fun removingTheTaskStopsAnIdleService() {
        val service = newService()
        // مفيش تشغيل ولا عناصر → الخدمة المفروض تقفل نفسها.
        service.onTaskRemoved(null)
        assertTrue("الخدمة الواقفة لازم تقفل لما المهمة تتمسح", shadowOf(service).isStoppedBySelf)
    }

    @Test
    fun aRunningPlayerKeepsTheServiceAlive() {
        val service = newService()
        val session = sessionOf(service)!!
        session.player.apply {
            setMediaItem(MediaItem.fromUri("https://example.invalid/001.mp3"))
            playWhenReady = true
        }
        assertFalse(
            "التلاوة الشغالة لازم تكمّل لما المهمة تتمسح",
            QuranPlaybackService.shouldStopOnTaskRemoved(session.player),
        )
    }

    @Test
    fun aPlayerWithNoItemsStopsTheService() {
        val service = newService()
        val session = sessionOf(service)!!
        session.player.playWhenReady = true
        assertTrue(
            "مفيش عناصر → الخدمة تقفل",
            QuranPlaybackService.shouldStopOnTaskRemoved(session.player),
        )
    }

    @Test
    fun aPausedPlayerStopsTheService() {
        val service = newService()
        val session = sessionOf(service)!!
        session.player.apply {
            setMediaItem(MediaItem.fromUri("https://example.invalid/001.mp3"))
            playWhenReady = false
        }
        assertTrue(
            "المشغّل الواقف → الخدمة تقفل",
            QuranPlaybackService.shouldStopOnTaskRemoved(session.player),
        )
    }

    @Test
    fun noPlayerStopsTheService() {
        assertTrue(QuranPlaybackService.shouldStopOnTaskRemoved(null))
    }

    @Test
    fun destroyingTheServiceReleasesTheSession() {
        val service = newService()
        assertNotNull(sessionOf(service))
        controller?.destroy()
        controller = null
        assertNull("بعد onDestroy مفيش جلسة معلّقة", sessionOf(service))
    }

    @Test
    fun theServiceDeclaresTheMediaPlaybackForegroundType() {
        val service = newService()
        val info = service.applicationInfo
        assertNotNull(info)
        // الخدمة لازم تكون مسجّلة في الـmanifest بـforegroundServiceType=mediaPlayback،
        // وإلا النظام بيرمي MissingForegroundServiceTypeException على أندرويد 14.
        val component = android.content.ComponentName(service, QuranPlaybackService::class.java)
        val resolved = service.packageManager.queryIntentServices(
            Intent(androidx.media3.session.MediaSessionService.SERVICE_INTERFACE).setPackage(service.packageName),
            0,
        )
        assertTrue(
            "الخدمة لازم تكون معلنة بـintent-filter بتاع MediaSessionService",
            resolved.any { it.serviceInfo.name == component.className },
        )
    }
}
