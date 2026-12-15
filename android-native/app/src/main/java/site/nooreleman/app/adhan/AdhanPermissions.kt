package site.nooreleman.app.adhan

/**
 * مسار الأذونات لخطوة ١٢-ب: إيه اللي ناقص عشان الأذان يشتغل، وإيه اللي بيتأجل.
 *
 * الحساب هنا نقي (من غير أندرويد) عشان يتختبر على الـJVM بكل تركيبة إصدار
 * وأذونات، والواجهة بتقرا منه بس.
 */
enum class AdhanPermissionStep(val label: String) {
    Notifications("إذن الإشعارات"),
    ExactAlarms("منبّهات دقيقة"),
    BatteryOptimization("استثناء من توفير البطارية"),
}

/** نوع المنبّه اللي نقدر نطلبه على الجهاز ده. */
enum class AlarmMode {
    /** منبّه دقيق (`setExactAndAllowWhileIdle`). */
    Exact,

    /** منبّه غير دقيق (`setAndAllowWhileIdle`) — ممكن يتأخر دقايق. */
    Inexact,
}

/** حالة الجهاز كما هي، مش كما نتمناها. */
data class AdhanPermissionState(
    val sdkInt: Int,
    val notificationsGranted: Boolean,
    val canScheduleExactAlarms: Boolean,
    val ignoringBatteryOptimizations: Boolean,
)

data class AdhanReadiness(
    val alarmMode: AlarmMode,
    /** خطوات من غيرها الأذان مش هيشتغل صح. */
    val blocking: List<AdhanPermissionStep>,
    /** تحسينات بتقلل احتمال تأخير المنبّه، مش شرط للتشغيل. */
    val recommended: List<AdhanPermissionStep>,
) {
    val ready: Boolean get() = blocking.isEmpty()

    /** كل الخطوات بترتيب العرض: اللي بيمنع الأول. */
    val steps: List<AdhanPermissionStep> get() = blocking + recommended
}

object AdhanPermissions {

    /** POST_NOTIFICATIONS بقى إذن وقت تشغيل من أندرويد ١٣. */
    const val SDK_NOTIFICATIONS = 33

    /** SCHEDULE_EXACT_ALARM بقى إذن بيتلغى من المستخدم من أندرويد ١٢. */
    const val SDK_EXACT_ALARMS = 31

    fun assess(state: AdhanPermissionState): AdhanReadiness {
        val blocking = buildList {
            if (state.sdkInt >= SDK_NOTIFICATIONS && !state.notificationsGranted) {
                add(AdhanPermissionStep.Notifications)
            }
            if (state.sdkInt >= SDK_EXACT_ALARMS && !state.canScheduleExactAlarms) {
                add(AdhanPermissionStep.ExactAlarms)
            }
        }
        val recommended = buildList {
            if (!state.ignoringBatteryOptimizations) add(AdhanPermissionStep.BatteryOptimization)
        }
        val mode = if (state.sdkInt < SDK_EXACT_ALARMS || state.canScheduleExactAlarms) {
            AlarmMode.Exact
        } else {
            AlarmMode.Inexact
        }
        return AdhanReadiness(alarmMode = mode, blocking = blocking, recommended = recommended)
    }
}
