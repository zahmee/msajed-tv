package com.msajed.tv.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.tv.material3.MaterialTheme
import com.msajed.tv.domain.*
import java.time.LocalDate
import java.time.ZoneId

@Composable
private fun DisplayPreview(style: DisplayStyle) {
    val cfg = MosqueConfig(mosqueName = "جامع النور", displayStyle = style)
    val date = LocalDate.of(2026, 11, 2)
    val today = PrayerCalculator.compute(date, cfg)
    val now = date.atTime(10, 30).atZone(ZoneId.of("Asia/Riyadh"))
    MaterialTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            MosqueScreen(now, today, ScreenPhase.Normal(Prayer.DHUHR, today.dhuhr), cfg, Formatters(true))
        }
    }
}

@Preview(name = "التراثية", widthDp = 960, heightDp = 540, locale = "ar")
@Composable private fun ClassicPreview() = DisplayPreview(DisplayStyle.CLASSIC)
@Preview(name = "الليلية", widthDp = 960, heightDp = 540, locale = "ar")
@Composable private fun NightPreview() = DisplayPreview(DisplayStyle.NIGHT)
@Preview(name = "المضيئة", widthDp = 960, heightDp = 540, locale = "ar")
@Composable private fun LightPreview() = DisplayPreview(DisplayStyle.LIGHT)
@Preview(name = "الرواق", widthDp = 960, heightDp = 540, locale = "ar")
@Composable private fun RiwaqPreview() = DisplayPreview(DisplayStyle.RIWAQ)
@Preview(name = "الزليج", widthDp = 960, heightDp = 540, locale = "ar")
@Composable private fun ZellijPreview() = DisplayPreview(DisplayStyle.ZELLIJ)
