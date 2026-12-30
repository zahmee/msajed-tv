package com.msajed.tv.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import com.msajed.tv.domain.DisplayStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Eight kite-shaped petals, interlaced squares and the small star at their centre. */
private fun rosette(radius: Float): Path {
    fun point(step: Int, r: Float): Offset {
        val angle = step * PI / 8
        return Offset(cos(angle).toFloat() * r, sin(angle).toFloat() * r)
    }
    return Path().apply {
        for (i in 0 until 8) {
            val axis = i * 2
            val root = point(axis, radius * .24f)
            val left = point(axis - 1, radius * .60f)
            val tip = point(axis, radius)
            val right = point(axis + 1, radius * .60f)
            moveTo(root.x, root.y)
            lineTo(left.x, left.y)
            lineTo(tip.x, tip.y)
            lineTo(right.x, right.y)
            close()
        }
        for (start in listOf(0, 2)) {
            for (i in 0..3) {
                val corner = point(start + 4 * i, radius * .82f)
                if (i == 0) moveTo(corner.x, corner.y) else lineTo(corner.x, corner.y)
            }
            close()
        }
    }
}

@Composable
internal fun MosqueSeal(modifier: Modifier) {
    val ink = Gold
    Spacer(modifier.drawWithCache {
        val r = size.minDimension * .48f
        val flower = rosette(r)
        onDrawBehind {
            translate(center.x, center.y) {
                drawPath(flower, ink, style = Stroke(1.25.dp.toPx()))
                drawCircle(ink, r * .095f, Offset.Zero)
            }
        }
    })
}

/** A stamped shamsa in terracotta ink, centred between the clock and the next adhan. */
@Composable
internal fun Shamsa(modifier: Modifier) {
    val ink = Gold
    Spacer(modifier.drawWithCache {
        val r = size.minDimension * .46f
        val petals = rosette(r * .80f)
        val inner = rosette(r * .42f)
        val stroke = Stroke(1.dp.toPx())
        onDrawBehind {
            translate(center.x, center.y) {
                drawCircle(ink.copy(alpha = .06f), r, Offset.Zero)
                drawCircle(ink.copy(alpha = .52f), r, Offset.Zero, style = stroke)
                drawCircle(ink.copy(alpha = .64f), r * .92f, Offset.Zero, style = stroke)
                for (i in 0 until 32) {
                    rotate(i * 11.25f, Offset.Zero) {
                        drawCircle(ink.copy(alpha = .7f), r * .012f, Offset(0f, r * .96f))
                    }
                }
                rotate(22.5f, Offset.Zero) { drawPath(petals, ink.copy(alpha = .40f), style = stroke) }
                drawPath(petals, ink.copy(alpha = .72f), style = stroke)
                drawPath(inner, ink.copy(alpha = .16f))
                drawPath(inner, ink, style = stroke)
                drawCircle(ink, r * .06f, Offset.Zero)
            }
        }
    })
}

/** Cache the geometry so the one-second display tick never rebuilds the ornament. */
internal fun Modifier.tileBand(ink: Color, ground: Color, tileDp: Int = 28) = clipToBounds().drawWithCache {
    val tile = tileDp.dp.toPx()
    val motif = rosette(tile * .48f)
    val pen = Stroke(.85.dp.toPx())
    onDrawBehind {
        drawRect(ground)
        var x = size.width / 2 % tile
        while (x < size.width + tile / 2) {
            translate(x, center.y) { drawPath(motif, ink, style = pen) }
            x += tile
        }
        drawLine(ink, Offset.Zero, Offset(size.width, 0f), pen.width)
        drawLine(ink, Offset(0f, size.height), Offset(size.width, size.height), pen.width)
    }
}

private fun arch(left: Float, top: Float, width: Float, height: Float, rise: Float): Path = Path().apply {
    val right = left + width
    val middle = left + width * .5f
    moveTo(left, top + height)
    lineTo(left, top + rise)
    cubicTo(left, top + rise * .36f, middle - width * .14f, top + rise * .43f, middle, top)
    cubicTo(middle + width * .14f, top + rise * .43f, right, top + rise * .36f, right, top + rise)
    lineTo(right, top + height)
    close()
}

internal fun Modifier.archPanel(fill: Color, ink: Color) = drawWithCache {
    val inset = 4.dp.toPx()
    val outline = arch(1f, 1f, size.width - 2, size.height - 2, size.height * .24f)
    val inner = arch(inset, inset * 1.4f, size.width - 2 * inset, size.height - 2.4f * inset, size.height * .24f)
    onDrawBehind {
        drawPath(outline, fill)
        drawPath(outline, ink, style = Stroke(1.dp.toPx()))
        drawPath(inner, ink.copy(alpha = ink.alpha * .60f), style = Stroke(.7.dp.toPx()))
    }
}

internal fun Modifier.homeBackdrop(style: DisplayStyle, ground: Color, ink: Color) = drawWithCache {
    val classic = style == DisplayStyle.CLASSIC
    val wash = when (style) {
        DisplayStyle.CLASSIC -> Brush.radialGradient(
            listOf(Color(0xFF1A5145), ground, Color(0xFF061E1B)),
            Offset(size.width / 2, size.height * .46f), size.width * .72f
        )
        DisplayStyle.RIWAQ_CRESCENT, DisplayStyle.RIWAQ_MINARET, DisplayStyle.RIWAQ_LANTERN ->
            Brush.radialGradient(
                listOf(ink.copy(alpha = .16f), ink.copy(alpha = .035f), ink.copy(alpha = 0f)),
                Offset(size.width / 2, size.height * .41f), size.width * .36f
            )
        else -> null
    }
    val unit = 54.dp.toPx()
    val motif = rosette(unit * .49f)
    val pen = Stroke(.9.dp.toPx())
    onDrawBehind {
        drawRect(ground)
        if (wash != null) drawRect(wash)
        for (row in -1..(size.height / unit).toInt() + 1) {
            for (col in 0 until 3) {
                val x = (col + (row and 1) * .5f) * unit
                val color = ink.copy(alpha = (.23f - col * .085f) * if (classic) 1f else .48f)
                for (edge in listOf(x, size.width - x)) {
                    translate(edge, row * unit) { drawPath(motif, color, style = pen) }
                }
            }
        }
    }
}
