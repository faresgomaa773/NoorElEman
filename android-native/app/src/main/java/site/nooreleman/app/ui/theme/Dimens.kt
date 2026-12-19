package site.nooreleman.app.ui.theme

import androidx.compose.ui.unit.dp

/** ملف مولّد من design/tokens.json. متعدّلوش بإيد. */
object NoorSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 28.dp
    val screen = 16.dp
}

object NoorRadius {
    val chip = 12.dp
    val button = 16.dp
    val card = 24.dp
    val banner = 28.dp
}

/** مقاسات الأيقونات المتكررة. */
object NoorIconSize {
    val sm = 18.dp
    val md = 20.dp
    val lg = 22.dp
}

/**
 * أقل مساحة لمس في التطبيق. الانحراف عن الويب مقصود وموثّق:
 * الويب بيستخدم touchTargetDp = 44px (إرشاد الويب)، وأندرويد بيطلب 48dp
 * كحد أدنى لإمكانية الوصول، فالتطبيق بياخد touchTargetDpAndroid.
 */
val MinTouchTarget = 48.dp
