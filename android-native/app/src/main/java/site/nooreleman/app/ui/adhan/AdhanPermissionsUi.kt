package site.nooreleman.app.ui.adhan

import site.nooreleman.app.adhan.AdhanPermissionStep
import site.nooreleman.app.adhan.AdhanReadiness

/** الإعدادات اللي المستخدم بيفتحها لكل إذن ناقص. */
enum class AdhanSettingsAction {
    Notifications,
    ExactAlarms,
    BatteryOptimization,
}

/** صف في شاشة الأذونات: إيه الناقص، وليه، وإيه زراره. */
data class AdhanPermissionRow(
    val step: AdhanPermissionStep,
    val title: String,
    val explanation: String,
    val action: AdhanSettingsAction,
    val blocking: Boolean,
)

/**
 * من [AdhanReadiness] لصفوف الشاشة: المانع الأول، وبعده التحسينات، وكل صف
 * بشرح سطر واحد وزرار بيفتح إعدادات النظام الصح.
 *
 * نقي عشان يتختبر على الـJVM؛ فتح الإعدادات نفسه في الشاشة.
 */
object AdhanPermissionsUi {

    fun rows(readiness: AdhanReadiness): List<AdhanPermissionRow> =
        readiness.blocking.map { row(it, blocking = true) } +
            readiness.recommended.map { row(it, blocking = false) }

    private fun row(step: AdhanPermissionStep, blocking: Boolean): AdhanPermissionRow = when (step) {
        AdhanPermissionStep.Notifications -> AdhanPermissionRow(
            step = step,
            title = "إذن الإشعارات",
            explanation = "من غيره الإشعار مش هيظهر، والأذان مش هيبقى ليه إشارة على الشاشة.",
            action = AdhanSettingsAction.Notifications,
            blocking = blocking,
        )

        AdhanPermissionStep.ExactAlarms -> AdhanPermissionRow(
            step = step,
            title = "منبّهات دقيقة",
            explanation = "من غيره النظام ممكن يأخّر المنبّه دقايق، فالوقت مش هيبقى مظبوط.",
            action = AdhanSettingsAction.ExactAlarms,
            blocking = blocking,
        )

        AdhanPermissionStep.BatteryOptimization -> AdhanPermissionRow(
            step = step,
            title = "استثناء من توفير البطارية",
            explanation = "توصية مش شرط: بتقلل احتمال إن النظام يأجّل المنبّه وهو نايم.",
            action = AdhanSettingsAction.BatteryOptimization,
            blocking = blocking,
        )
    }

    /** سطر واحد فوق الشاشة بيوصف الحالة. */
    fun summary(readiness: AdhanReadiness): String = when {
        readiness.ready && readiness.recommended.isEmpty() ->
            "كل حاجة جاهزة، والأذان هيشتغل في وقته."

        readiness.ready ->
            "الأذان شغال. فيه تحسين اختياري تحت بيقلل احتمال التأخير."

        else ->
            "محتاج إذن واحد على الأقل عشان الأذان يشتغل في وقته."
    }
}
