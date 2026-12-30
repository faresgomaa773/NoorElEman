package site.nooreleman.app.ui.quran

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.TransformOrigin

// Scale the finished sheet as one unit. Reflowing its lines would change page boundaries.
@Composable
internal fun WholePage(content: @Composable () -> Unit) {
    val density = LocalDensity.current.density
    CompositionLocalProvider(LocalDensity provides Density(density, 1f)) {
        Layout(content = content, modifier = Modifier) { children, limits ->
            val w = limits.maxWidth
            val h = limits.maxHeight
            val sheetW = 390.dp.roundToPx()
            val sheetH = 710.dp.roundToPx()
            val scale = minOf(w.toFloat() / sheetW, h.toFloat() / sheetH)
            val sheet = children.single().measure(Constraints.fixed(sheetW, sheetH))
            layout(w,h) {
                sheet.placeWithLayer(((w - sheetW * scale)/2).toInt(), ((h - sheetH * scale)/2).toInt()) {
                    transformOrigin = TransformOrigin(0f,0f)
                    scaleX = scale
                    scaleY = scale
                }
            }
        }
    }
}
