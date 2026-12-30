package com.msajed.tv.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.msajed.tv.domain.Approach
import com.msajed.tv.domain.ScreenCare

/** Where the picture stands now, in dp; see [ScreenCare.shift]. Zero in the previews of the settings. */
internal val LocalShift = compositionLocalOf { 0 to 0 }

/** For what stands still for hours. The background behind it stays, so no edge appears. */
@Composable
internal fun Modifier.drift(): Modifier {
    val (x, y) = LocalShift.current
    return absoluteOffset(x.dp, y.dp)
}

/** A background that reaches a little past its edges, for a full-width part that drifts. */
internal fun Modifier.bleed(color: Color, below: Boolean = true) = drawBehind {
    val more = ScreenCare.MAX_SHIFT.dp.toPx()
    drawRect(color, Offset(-more, 0f), Size(size.width + 2 * more, size.height + if (below) more else 0f))
}

internal val APPROACH_HEIGHT = 8.dp

/** Fills from the right until the next adhan. Its end is blue while there is time and red when the adhan is near. */
@Composable
internal fun ApproachBar(approach: Approach) {
    val cold = Cold
    val tip = lerp(cold, Hot, approach.heat)
    val ground = Bg
    val track = Soft.copy(alpha = .14f)
    Spacer(Modifier.fillMaxWidth().height(APPROACH_HEIGHT).drawBehind {
        drawRect(ground)
        drawRect(track)
        val length = size.width * approach.passed
        if (length > 0f) {
            val start = if (layoutDirection == LayoutDirection.Rtl) size.width else 0f
            val end = if (layoutDirection == LayoutDirection.Rtl) size.width - length else length
            drawRect(Brush.horizontalGradient(listOf(cold, tip), start, end), Offset(minOf(start, end), 0f), Size(length, size.height))
        }
    })
}
