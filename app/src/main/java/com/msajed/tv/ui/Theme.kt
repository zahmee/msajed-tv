package com.msajed.tv.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.MaterialTheme
import com.msajed.tv.R
import com.msajed.tv.domain.DisplayStyle

/** In the app itself: devices come with different Arabic fonts, and the layouts are measured for this one. */
internal val AppFont = FontFamily(Font(R.font.noto_naskh_arabic_regular), Font(R.font.noto_naskh_arabic_bold, FontWeight.Bold))

@Composable
internal fun AppTheme(content: @Composable () -> Unit) = MaterialTheme {
    CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = AppFont), content = content)
}

/** [alert]: the last moments before the iqama. [cold] and [hot]: the bar that fills until the next adhan. */
internal data class DisplayPalette(
    val bg: Color, val accent: Color, val text: Color, val card: Color, val focus: Color, val alert: Color = Color(0xFFFF7A6B),
    val cold: Color = Color(0xFF4A90E2), val hot: Color = Color(0xFFE8413C),
)
internal fun palette(style: DisplayStyle) = when (style) {
    DisplayStyle.CLASSIC -> DisplayPalette(Color(0xFF0A2925), Color(0xFFE7C585), Color(0xFFFBF3DF), Color(0xFF143D35), Color(0xFF1F5C46))
    DisplayStyle.NIGHT -> DisplayPalette(Color(0xFF080F22), Color(0xFF7DD3FC), Color(0xFFE8F0FF), Color(0xFF14223B), Color(0xFF244165))
    DisplayStyle.LIGHT -> DisplayPalette(Color(0xFFF5F1E7), Color(0xFF465C3D), Color(0xFF202B24), Color(0xFFE5E7DA), Color(0xFFCCD5C1), Color(0xFFC0161C),
        cold = Color(0xFF2B6CB8), hot = Color(0xFFC0161C))
    DisplayStyle.RIWAQ -> DisplayPalette(Color(0xFFF4E7D2), Color(0xFF8A402B), Color(0xFF39291F), Color(0xFFEBDBC2), Color(0xFFE1C5A5), Color(0xFFC0161C),
        cold = Color(0xFF2B6CB8), hot = Color(0xFFC0161C))
    DisplayStyle.RIWAQ_CRESCENT -> DisplayPalette(Color(0xFF080F24), Color(0xFFAFD9FF), Color(0xFFEAF2FF), Color(0xFF142748), Color(0xFF27456D))
    DisplayStyle.RIWAQ_MINARET -> DisplayPalette(Color(0xFF031917), Color(0xFFF2CB7F), Color(0xFFFFF5DD), Color(0xFF0B352D), Color(0xFF195548))
    DisplayStyle.RIWAQ_LANTERN -> DisplayPalette(Color(0xFF1B1022), Color(0xFFFFB887), Color(0xFFFFEFE2), Color(0xFF372038), Color(0xFF5B334A))
    DisplayStyle.ZELLIJ -> DisplayPalette(Color(0xFF102C46), Color(0xFFF1CB83), Color(0xFFFAF0DA), Color(0xFF185359), Color(0xFF265774))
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
internal val Alert: Color @Composable get() = LocalDisplayPalette.current.alert
internal val Cold: Color @Composable get() = LocalDisplayPalette.current.cold
internal val Hot: Color @Composable get() = LocalDisplayPalette.current.hot
