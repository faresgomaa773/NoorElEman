package site.nooreleman.app.adhan

/**
 * صوت الأذان اللي المستخدم بيختاره.
 *
 * [file] فاضي معناه «تنبيه»: إشعار بصوت النظام من غير ملف صوت في التطبيق.
 * [license] و[attribution] لازم يكونوا مكتوبين لأي ملف، وإلا الملف مش بيتعرض
 * في القائمة خالص (شوف [AdhanCatalog]).
 */
data class AdhanSound(
    val id: String,
    val name: String,
    val file: String? = null,
    val license: String? = null,
    val attribution: String? = null,
) {
    /** «تنبيه»: مفيش ملف صوت، الإشعار هو اللي بينبّه. */
    val isNotificationOnly: Boolean get() = file == null
}
