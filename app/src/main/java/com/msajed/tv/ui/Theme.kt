package com.msajed.tv.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.msajed.tv.domain.DisplayStyle

internal data class DisplayPalette(val bg: Color, val accent: Color, val text: Color, val card: Color, val focus: Color)
internal fun palette(style: DisplayStyle) = when (style) {
    DisplayStyle.CLASSIC -> DisplayPalette(Color(0xFF061A14), Color(0xFFD4AF37), Color(0xFFE8E2D0), Color(0xFF0B2E23), Color(0xFF1F5C46))
    DisplayStyle.NIGHT -> DisplayPalette(Color(0xFF080F22), Color(0xFF7DD3FC), Color(0xFFE8F0FF), Color(0xFF14223B), Color(0xFF244165))
    DisplayStyle.LIGHT -> DisplayPalette(Color(0xFFF5F1E7), Color(0xFF465C3D), Color(0xFF202B24), Color(0xFFE5E7DA), Color(0xFFCCD5C1))
}
private val LocalDisplayPalette = staticCompositionLocalOf { palette(DisplayStyle.CLASSIC) }
@Composable internal fun DisplayTheme(style: DisplayStyle, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalDisplayPalette provides palette(style), content = content)
}
internal val Bg: Color @Composable get() = LocalDisplayPalette.current.bg
internal val Gold: Color @Composable get() = LocalDisplayPalette.current.accent
internal val Soft: Color @Composable get() = LocalDisplayPalette.current.text
internal val CardBg: Color @Composable get() = LocalDisplayPalette.current.card
internal val Focus: Color @Composable get() = LocalDisplayPalette.current.focus
