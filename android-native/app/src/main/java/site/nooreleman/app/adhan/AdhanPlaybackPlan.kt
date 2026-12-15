package site.nooreleman.app.adhan

/** اختيار المستخدم كما هو محفوظ: معرّف صوت من القائمة، أو ملف من جهازه. */
data class AdhanSelection(
    val soundId: String? = null,
    val customFile: String? = null,
)

/**
 * إيه اللي هيحصل بالظبط لما ميعاد الصلاة يجي.
 *
 * مفيش حالة «نلعب ملف مش موجود»: لو الملف اتشال أو اتقفل، بنرجع لـ«تنبيه»
 * وبنقول للمستخدم السبب في الشاشة بدل ما الصلاة تعدي في صمت.
 */
sealed interface AdhanPlayback {

    /** ملف أذان جوه التطبيق، بترخيصه. */
    data class Bundled(val sound: AdhanSound, val file: String) : AdhanPlayback

    /** ملف اختاره المستخدم من جهازه. */
    data class Custom(val file: String) : AdhanPlayback

    /** إشعار بصوت النظام، من غير ملف. */
    data class NotifyOnly(val reason: Reason) : AdhanPlayback

    enum class Reason {
        /** المستخدم مختار «تنبيه» (أو لسه ما اختارش). */
        SelectedNotification,

        /** الصوت المختار ملفه مش موجود على الجهاز. */
        FileMissing,
    }
}

object AdhanPlaybackPlan {

    /**
     * @param selected الصوت المختار من القائمة (أو null لو مفيش اختيار).
     * @param selection الاختيار المحفوظ، وبياخد باله من ملف الجهاز.
     * @param fileExists فحص وجود الملف — بيتنفّذ على الجهاز، وبيتستبدل في الاختبارات.
     */
    fun plan(
        selected: AdhanSound?,
        selection: AdhanSelection,
        fileExists: (String) -> Boolean,
    ): AdhanPlayback {
        val custom = selection.customFile?.takeIf { it.isNotBlank() }
        if (custom != null) {
            return if (fileExists(custom)) {
                AdhanPlayback.Custom(custom)
            } else {
                AdhanPlayback.NotifyOnly(AdhanPlayback.Reason.FileMissing)
            }
        }

        val sound = selected ?: AdhanCatalog.notification
        val file = sound.file?.takeIf { it.isNotBlank() }
            ?: return AdhanPlayback.NotifyOnly(AdhanPlayback.Reason.SelectedNotification)

        return if (fileExists(file)) {
            AdhanPlayback.Bundled(sound, file)
        } else {
            AdhanPlayback.NotifyOnly(AdhanPlayback.Reason.FileMissing)
        }
    }
}
