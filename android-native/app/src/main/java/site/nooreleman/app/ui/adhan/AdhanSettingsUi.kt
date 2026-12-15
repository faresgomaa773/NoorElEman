package site.nooreleman.app.ui.adhan

import site.nooreleman.app.adhan.AdhanCatalog
import site.nooreleman.app.adhan.AdhanPlayback
import site.nooreleman.app.adhan.AdhanPlaybackPlan
import site.nooreleman.app.adhan.AdhanSelection
import site.nooreleman.app.adhan.AdhanSound

/** صف في «اختار أذانك». */
data class AdhanSoundRow(
    val sound: AdhanSound,
    val selected: Boolean,
) {
    val stateLabel: String get() = if (selected) "مختار" else "متاح"
}

/**
 * حالة شاشة «اختار أذانك» — نقيّة عشان تتختبر من غير واجهة.
 *
 * الشاشة بتعرض: «تنبيه» + كل صوت مرخّص + صف «اختار من جهازك». ولو الاختيار
 * الحالي ملفه مش موجود، بيطلع سطر تحذير بيقول إن «تنبيه» هو اللي هيشتغل.
 */
data class AdhanSettingsUiState(
    val rows: List<AdhanSoundRow>,
    val customFile: String?,
    val customSelected: Boolean,
    val warning: String?,
    val licences: List<AdhanSound>,
) {
    val selectedId: String? get() = rows.firstOrNull { it.selected }?.sound?.id
}

object AdhanSettingsUi {

    /** سطر تحت العنوان. */
    const val SUBTITLE = "الصوت اللي هيشتغل وقت الصلاة. الافتراضي: تنبيه."

    /** سطر تحت القائمة عن الترخيص. */
    const val LICENCE_NOTE =
        "الأصوات في القائمة كلها بترخيص مكتوب ونسبة لمؤلفها. أي صوت مالوش ترخيص مسجّل مش بيظهر."

    const val MISSING_FILE_WARNING =
        "الملف اللي اخترته مش موجود على الجهاز، فهيشتغل «تنبيه» لحد ما تختار صوت تاني."

    /** كل النصوص الثابتة في الشاشة — الاختبار بيتأكد إنها جمل كاملة. */
    val TEXTS: List<String> = listOf(SUBTITLE, LICENCE_NOTE, MISSING_FILE_WARNING)

    fun state(
        sounds: List<AdhanSound>,
        selection: AdhanSelection,
        fileExists: (String) -> Boolean,
    ): AdhanSettingsUiState {
        val custom = selection.customFile?.takeIf { it.isNotBlank() }
        val plan = AdhanPlaybackPlan.plan(
            selected = AdhanCatalog.resolve(sounds, selection.soundId),
            selection = selection,
            fileExists = fileExists,
        )
        val selectedId = when (plan) {
            is AdhanPlayback.Custom -> null
            is AdhanPlayback.Bundled -> plan.sound.id
            is AdhanPlayback.NotifyOnly -> AdhanCatalog.NOTIFICATION_ID
        }
        val rows = sounds.map { sound -> AdhanSoundRow(sound, selected = sound.id == selectedId) }
        val warning = if (plan is AdhanPlayback.NotifyOnly && plan.reason == AdhanPlayback.Reason.FileMissing) {
            MISSING_FILE_WARNING
        } else {
            null
        }
        return AdhanSettingsUiState(
            rows = rows,
            customFile = custom,
            customSelected = plan is AdhanPlayback.Custom,
            warning = warning,
            licences = sounds.filter { !it.isNotificationOnly },
        )
    }
}
