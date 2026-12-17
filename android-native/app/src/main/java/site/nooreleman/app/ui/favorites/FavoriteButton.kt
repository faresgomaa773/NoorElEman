package site.nooreleman.app.ui.favorites

import android.content.Context
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import site.nooreleman.app.data.BookmarkType
import site.nooreleman.app.data.Bookmarks
import site.nooreleman.app.ui.theme.MinTouchTarget

/**
 * زر حفظ واحد لكل العناصر: بيوري حالته من التخزين، والضغط التاني بيشيل
 * العنصر بأثر حذف (مش مسح صامت).
 *
 * الهوية هي نفس معرّف المصدر (`azkar-m-1`, `dua-1`, `hadith-1`)، فالعنصر
 * اللي بيتحفظ في التطبيق هو نفسه اللي في الموقع.
 */
@Composable
fun FavoriteButton(
    bookmarks: Bookmarks,
    type: BookmarkType,
    refId: String,
    tag: String,
) {
    var saved by remember(refId) { mutableStateOf(bookmarks.isBookmarked(type, refId)) }

    TextButton(
        onClick = { saved = bookmarks.toggle(type, refId) },
        modifier = Modifier
            .heightIn(min = MinTouchTarget)
            .testTag(tag),
    ) {
        Text(if (saved) "محفوظ ✓" else "حفظ")
    }
}

/** نفس الزر بس بيتنادى من الشاشات اللي بتفتح التخزين بنفسها. */
fun openBookmarks(context: Context): Bookmarks = Bookmarks.open(context)
