package site.nooreleman.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import site.nooreleman.app.adhan.AdhanPermissionState
import site.nooreleman.app.adhan.AdhanPermissionStep
import site.nooreleman.app.adhan.AdhanPermissions
import site.nooreleman.app.adhan.AlarmMode

/**
 * مسار الأذونات على كل إصدار أندرويد: إيه اللي بيمنع، إيه اللي بيتحسّن، وهل
 * المنبّه هيبقى دقيق ولا لأ. الحساب نقي، فالاختبار على الـJVM.
 */
class AdhanPermissionsTest {

    private fun state(
        sdk: Int,
        notifications: Boolean = true,
        exact: Boolean = true,
        battery: Boolean = true,
    ) = AdhanPermissionState(sdk, notifications, exact, battery)

    @Test
    fun androidTwelveWithEverythingGrantedIsReadyAndExact() {
        val readiness = AdhanPermissions.assess(state(sdk = 31))
        assertTrue(readiness.ready)
        assertEquals(AlarmMode.Exact, readiness.alarmMode)
        assertTrue(readiness.steps.isEmpty())
    }

    @Test
    fun androidElevenNeedsNoRuntimePermissions() {
        val readiness = AdhanPermissions.assess(state(sdk = 30, notifications = false, exact = false))
        assertTrue(readiness.ready)
        assertEquals(AlarmMode.Exact, readiness.alarmMode)
        assertEquals(emptyList<AdhanPermissionStep>(), readiness.blocking)
    }

    @Test
    fun androidThirteenWithoutNotificationPermissionIsBlocked() {
        val readiness = AdhanPermissions.assess(state(sdk = 33, notifications = false))
        assertFalse(readiness.ready)
        assertEquals(listOf(AdhanPermissionStep.Notifications), readiness.blocking)
        assertEquals(AlarmMode.Exact, readiness.alarmMode)
    }

    @Test
    fun exactAlarmRevokedFallsBackToInexactAndAsksForIt() {
        val readiness = AdhanPermissions.assess(state(sdk = 34, exact = false))
        assertFalse(readiness.ready)
        assertEquals(listOf(AdhanPermissionStep.ExactAlarms), readiness.blocking)
        assertEquals(AlarmMode.Inexact, readiness.alarmMode)
    }

    @Test
    fun batteryOptimizationIsRecommendedNotBlocking() {
        val readiness = AdhanPermissions.assess(state(sdk = 34, battery = false))
        assertTrue(readiness.ready)
        assertEquals(emptyList<AdhanPermissionStep>(), readiness.blocking)
        assertEquals(listOf(AdhanPermissionStep.BatteryOptimization), readiness.recommended)
        assertEquals(listOf(AdhanPermissionStep.BatteryOptimization), readiness.steps)
    }

    @Test
    fun blockingStepsComeBeforeRecommendedOnes() {
        val readiness = AdhanPermissions.assess(
            state(sdk = 34, notifications = false, exact = false, battery = false),
        )
        assertEquals(
            listOf(
                AdhanPermissionStep.Notifications,
                AdhanPermissionStep.ExactAlarms,
                AdhanPermissionStep.BatteryOptimization,
            ),
            readiness.steps,
        )
    }
}
