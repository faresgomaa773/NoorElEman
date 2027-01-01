package site.nooreleman.app.ui.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp

/** Artwork stays on the left, opposite the Arabic heading. Only the drawing invalidates. */
@Composable
internal fun Modifier.noorHorizon(quiet: Boolean = false): Modifier {
    val p = NoorTheme.palette
    val motion = LocalReaderOptions.current?.motion != false
    val rise = remember { Animatable(if (motion) 0f else 1f) }
    LaunchedEffect(motion) {
        if (motion) rise.animateTo(1f, tween(720)) else rise.snapTo(1f)
    }
    return drawWithCache {
        val h = minOf(size.height, size.width * 0.66f)
        val gold = p.AccentOnEmerald
        val weight = if (quiet) 0.34f else 1f
        val light = gold.copy(alpha = weight * 0.78f)
        val line = gold.copy(alpha = weight * 0.33f)
        val sky = Brush.radialGradient(listOf(gold.copy(alpha = weight * 0.16f), gold.copy(alpha = 0f)),
            Offset(h * 0.36f, h * 0.61f), h * 0.67f)
        val moon = Path().apply {
            moveTo(0f,-h*.079f)
            cubicTo(-h*.122f,-h*.07f,-h*.087f,h*.108f,h*.039f,h*.061f)
            cubicTo(-h*.039f,h*.061f,-h*.059f,-h*.032f,0f,-h*.079f)
            close()
        }
        val outline = Stroke(1.dp.toPx())
        val city = Path().apply {
            fun tower(x: Float, y: Float) {
                moveTo(x, h)
                lineTo(x,y)
                lineTo(x+.026f*h,y-.095f*h)
                lineTo(x+.052f*h,y)
                lineTo(x+.052f*h,h)
                close()
                moveTo(x-.013f*h, y+.055f*h)
                relativeLineTo(.078f*h, 0f)
            }
            fun dome(x: Float, y: Float, r: Float) {
                moveTo(x-r,h)
                lineTo(x-r,y)
                cubicTo(x-r,y-r*.62f,x-r*.32f,y-r*.58f,x,y-r)
                cubicTo(x+r*.32f,y-r*.58f,x+r,y-r*.62f,x+r,y)
                lineTo(x+r,h)
                close()
                moveTo(x,y-r)
                relativeLineTo(0f,-h*.052f)
                moveTo(x-r,y)
                relativeLineTo(2*r,0f)
            }
            tower(.063f*h,.44f*h)
            dome(.36f*h,.8f*h,.21f*h)
            tower(.61f*h,.55f*h)
            dome(.83f*h,.9f*h,.13f*h)
        }
        onDrawBehind {
            drawRect(sky)
            translate(0f, size.height-h) {
                val t = rise.value
                translate(.37f*h,(.37f + (1f-t)*.095f)*h) { drawPath(moon,light,alpha=t) }
                for (i in 1..11) {
                    val x = h * ((i * 37) % 89 + 4) / 100f
                    val y = h * ((i * 53) % 38 + 8) / 100f
                    val r = h * (if (i % 3 == 0) .011f else .005f) * t
                    drawLine(light,Offset(x-r,y),Offset(x+r,y))
                    drawLine(light,Offset(x,y-r),Offset(x,y+r))
                }
                translate(0f,h*.08f*(1f-t)) {
                    drawPath(city,p.HeroStart,alpha=weight*.32f)
                    drawPath(city,line,style=outline)
                }
            }
        }
    }
}

/** Keep the center clear for the title and leave all measured text bounds untouched. */
internal fun Modifier.illuminatedBand(palette: MushafPalette) = drawWithCache {
    val gold = palette.gold
    val r = minOf(size.height * .23f, size.width * .036f)
    val edge = Stroke(.75.dp.toPx())
    onDrawBehind {
        drawRect(palette.band.copy(alpha = .55f))
        for (left in listOf(true,false)) {
            val x = if (left) size.width * .09f else size.width * .91f
            val center = Offset(x,size.height/2)
            val end = if (left) size.width * .26f else size.width * .74f
            val start = if (left) x+r*1.8f else x-r*1.8f
            for (y in listOf(center.y-r*.26f,center.y+r*.26f)) {
                drawLine(gold,Offset(start,y),Offset(end,y),edge.width)
            }
            for (angle in listOf(0f,45f)) rotate(angle,center) {
                drawRect(gold,center-Offset(r,r),Size(2*r,2*r),style=edge)
            }
            drawCircle(gold,r*.44f,center)
        }
    }
}
