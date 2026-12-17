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
}
