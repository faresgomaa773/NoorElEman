package site.nooreleman.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * أيقونات التطبيق المرسومة هنا بنفسه.
 *
 * السبب: `material-icons-core` فيه ٤٩ أيقونة بس (Add, Menu, Star…) ومفيهاش
 * تكبير الخط ولا تباعد الأسطر، و`material-icons-extended` بيضيف ميجابايتات
 * على APK حدّه ٢٠ ميجا. قبل كده الأربعة كانوا حروف نص ("أ+" و"≡-")، وفي RTL
 * الـbidi كان بيقلبهم لرموز مش مفهومة ("+f" و"−≡").
 *
 * كل أيقونة على شبكة ٢٤×٢٤، بخطوط سميكة ٢dp، بنفس الوزن البصري — عشان
 * الشريط كله يبان طقم واحد.
 */
object NoorIcons {

    private fun icon(name: String, block: androidx.compose.ui.graphics.vector.PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            path(fill = SolidColor(Color.Black)) { block() }
        }.build()

    private fun androidx.compose.ui.graphics.vector.PathBuilder.bar(x: Float, y: Float, w: Float, h: Float) {
        moveTo(x, y)
        lineTo(x + w, y)
        lineTo(x + w, y + h)
        lineTo(x, y + h)
        close()
    }

    /** حرف T كبير + علامة زائد: تكبير الخط. */
    val TextLarger: ImageVector = icon("TextLarger") {
        bar(2f, 4f, 12f, 2f)
        bar(7f, 6f, 2f, 12f)
        bar(14f, 15f, 8f, 2f)
        bar(17f, 12f, 2f, 8f)
    }

    /** حرف T كبير + علامة ناقص: تصغير الخط. */
    val TextSmaller: ImageVector = icon("TextSmaller") {
        bar(2f, 4f, 12f, 2f)
        bar(7f, 6f, 2f, 12f)
        bar(14f, 15f, 8f, 2f)
    }

    /** تلات سطور وسهم لبره: توسيع تباعد الأسطر. */
    val LineWider: ImageVector = icon("LineWider") {
        bar(2f, 6f, 10f, 2f)
        bar(2f, 11f, 10f, 2f)
        bar(2f, 16f, 10f, 2f)
        bar(17f, 3f, 2f, 18f)
        moveTo(13f, 3f); lineTo(19.5f, 0f); lineTo(19.5f, 6f); close()
        moveTo(13f, 21f); lineTo(19.5f, 24f); lineTo(19.5f, 18f); close()
    }

    /** تلات سطور وسهمين لجوه: تضييق تباعد الأسطر. */
    val LineTighter: ImageVector = icon("LineTighter") {
        bar(2f, 4f, 10f, 2f)
        bar(2f, 11f, 10f, 2f)
        bar(2f, 18f, 10f, 2f)
        moveTo(19.5f, 0f); lineTo(13f, 3f); lineTo(19.5f, 6f); close()
        moveTo(19.5f, 24f); lineTo(13f, 21f); lineTo(19.5f, 18f); close()
    }

    // ===== أيقونات شريط التنقل =====
    // كلها شبكة ٢٤×٢٤ بنفس الوزن، ومسمّاة Noor… عشان تتفرّق عن أيقونات
    // Material اللي كانت مستخدمة بالغلط (قلم = PlayArrow، أذكار = نجمة).

    /** بيت: سقف مثلث وجسم بباب. */
    val Home: ImageVector = icon("NoorHome") {
        moveTo(12f, 2.5f); lineTo(22f, 11f); lineTo(20.6f, 12.6f); lineTo(12f, 5.3f)
        lineTo(3.4f, 12.6f); lineTo(2f, 11f); close()
        bar(4.5f, 11.5f, 2f, 10f)
        bar(17.5f, 11.5f, 2f, 10f)
        bar(4.5f, 19.5f, 15f, 2f)
        bar(10.5f, 14.5f, 3f, 7f)
    }

    /** مصحف مفتوح: صفحتين بينهم كعب. */
    val Quran: ImageVector = icon("NoorQuran") {
        moveTo(11.2f, 4.2f); lineTo(11.2f, 18.4f); lineTo(1.5f, 20.6f); lineTo(1.5f, 6.4f); close()
        moveTo(12.8f, 4.2f); lineTo(12.8f, 18.4f); lineTo(22.5f, 20.6f); lineTo(22.5f, 6.4f); close()
    }

    /**
     * سبحة: خرزات في حلقة وخيط. مش رمز مستخدم في أي شاشة تانية —
     * القلب والنجمة والعلامة محجوزين للمفضلة.
     */
    val Adhkar: ImageVector = icon("NoorTasbih") {
        bar(10.7f, 1.9f, 2.6f, 2.6f)
        bar(14.81f, 3.24f, 2.6f, 2.6f)
        bar(17.36f, 6.74f, 2.6f, 2.6f)
        bar(17.36f, 11.06f, 2.6f, 2.6f)
        bar(14.81f, 14.56f, 2.6f, 2.6f)
        bar(10.7f, 15.9f, 2.6f, 2.6f)
        bar(6.59f, 14.56f, 2.6f, 2.6f)
        bar(4.04f, 11.06f, 2.6f, 2.6f)
        bar(4.04f, 6.74f, 2.6f, 2.6f)
        bar(6.59f, 3.24f, 2.6f, 2.6f)
        // الخيط والحبّة الكبيرة تحت
        bar(11.1f, 17.6f, 1.8f, 2.6f)
        bar(10.2f, 20.1f, 3.6f, 2.6f)
    }

    /** مسجد: قبة وجسم ومآذن. */
    val Prayer: ImageVector = icon("NoorPrayer") {
        moveTo(5f, 11f)
        curveTo(5f, 7f, 7.33f, 5f, 12f, 5f)
        curveTo(16.67f, 5f, 19f, 7f, 19f, 11f)
        close()
        bar(5f, 11.5f, 2f, 8.5f)
        bar(17f, 11.5f, 2f, 8.5f)
        bar(5f, 18f, 14f, 2f)
        bar(10.5f, 13.5f, 3f, 4.5f)
        bar(2f, 6f, 1.6f, 14f)
        bar(20.4f, 6f, 1.6f, 14f)
    }

    /** شخص: رأس وكتفين. */
    val Profile: ImageVector = icon("NoorProfile") {
        moveTo(12f, 3.5f)
        curveTo(14.4f, 3.5f, 15.6f, 6.23f, 15.6f, 7.6f)
        curveTo(15.6f, 10.33f, 13.2f, 11.7f, 12f, 11.7f)
        curveTo(9.6f, 11.7f, 8.4f, 8.97f, 8.4f, 7.6f)
        curveTo(8.4f, 4.97f, 10.8f, 3.5f, 12f, 3.5f)
        close()
        moveTo(4f, 21f)
        curveTo(4f, 16.47f, 9.33f, 14.2f, 12f, 14.2f)
        curveTo(14.67f, 14.2f, 20f, 18.73f, 20f, 21f)
        close()
    }
}
