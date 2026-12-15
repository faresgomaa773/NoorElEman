package site.nooreleman.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import site.nooreleman.app.adhan.AdhanCatalog
import site.nooreleman.app.adhan.AdhanPlayback
import site.nooreleman.app.adhan.AdhanPlaybackPlan
import site.nooreleman.app.adhan.AdhanSelection
import site.nooreleman.app.adhan.AdhanSound

/**
 * خطة التشغيل: صوت مرخّص، أو ملف من جهاز المستخدم، أو رجوع لـ«تنبيه» بسبب
 * مفهوم. مفيش حالة «نحاول نلعب ملف مش موجود».
 */
class AdhanPlaybackPlanTest {

    private val rifat = AdhanSound(
        id = "rifat",
        name = "أذان الشيخ محمد رفعت",
        file = "adhan/rifat.m4a",
        license = "CC BY 4.0",
        attribution = "مصدر",
    )

    @Test
    fun defaultSelectionNotifiesOnly() {
        val plan = AdhanPlaybackPlan.plan(
            selected = AdhanCatalog.notification,
            selection = AdhanSelection(),
            fileExists = { true },
        )
        assertEquals(AdhanPlayback.NotifyOnly(AdhanPlayback.Reason.SelectedNotification), plan)
    }

    @Test
    fun aBundledSoundWithItsFilePlays() {
        val plan = AdhanPlaybackPlan.plan(
            selected = rifat,
            selection = AdhanSelection(soundId = "rifat"),
            fileExists = { it == "adhan/rifat.m4a" },
        )
        assertEquals(AdhanPlayback.Bundled(rifat, "adhan/rifat.m4a"), plan)
    }

    @Test
    fun aMissingBundledFileFallsBackToNotificationWithAReason() {
        val plan = AdhanPlaybackPlan.plan(
            selected = rifat,
            selection = AdhanSelection(soundId = "rifat"),
            fileExists = { false },
        )
        assertEquals(AdhanPlayback.NotifyOnly(AdhanPlayback.Reason.FileMissing), plan)
    }

    @Test
    fun aCustomFileWinsOverTheListedSound() {
        val plan = AdhanPlaybackPlan.plan(
            selected = rifat,
            selection = AdhanSelection(soundId = "rifat", customFile = "content://adhan/my.m4a"),
            fileExists = { it == "content://adhan/my.m4a" },
        )
        assertTrue(plan is AdhanPlayback.Custom)
        assertEquals("content://adhan/my.m4a", (plan as AdhanPlayback.Custom).file)
    }

    @Test
    fun aCustomFileThatIsGoneFallsBackToNotification() {
        val plan = AdhanPlaybackPlan.plan(
            selected = AdhanCatalog.notification,
            selection = AdhanSelection(customFile = "content://adhan/gone.m4a"),
            fileExists = { false },
        )
        assertEquals(AdhanPlayback.NotifyOnly(AdhanPlayback.Reason.FileMissing), plan)
    }
}
