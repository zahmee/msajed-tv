package com.msajed.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.msajed.tv.domain.*
import java.time.Duration
import java.time.ZonedDateTime

@Composable
private fun DisplayHeader(now: ZonedDateTime, cfg: MosqueConfig, f: Formatters, zoneWarning: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(cfg.mosqueName, color = Gold, fontSize = 28.sp, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(if (PrayerCalculator.isRamadan(now.toLocalDate(), cfg.hijriOffsetDays)) "رمضان مبارك" else "حيّ على الصلاة", color = Soft.copy(alpha = .65f), fontSize = 16.sp)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(f.hijri(now.toLocalDate()), color = Soft, fontSize = 21.sp)
            Text(f.gregorian(now.toLocalDate()), color = Soft.copy(alpha = .7f), fontSize = 16.sp)
        }
    }
    if (zoneWarning) Text("تحقق من توقيت الجهاز — اضغط موافق لضبطه", color = Gold, fontSize = 17.sp)
}

private fun nextName(today: DayTimes, phase: ScreenPhase.Normal) =
    if (phase.nextAdhan.toLocalDate() == today.date) today.nameOf(phase.next) else phase.next.arabic

@Composable
internal fun NightLayout(now: ZonedDateTime, today: DayTimes, phase: ScreenPhase.Normal, cfg: MosqueConfig, f: Formatters, zoneWarning: Boolean) {
    Column(Modifier.fillMaxSize().padding(28.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        DisplayHeader(now, cfg, f, zoneWarning)
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            Column(Modifier.weight(1.1f).fillMaxHeight().background(CardBg, RoundedCornerShape(24.dp)).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Text("الوقت الآن", color = Gold, fontSize = 20.sp)
                BigClock(now, f, 100)
                Spacer(Modifier.height(20.dp))
                Text("متبقي على أذان ${nextName(today, phase)}", color = Soft, fontSize = 23.sp)
                Text(f.remaining(Duration.between(now, phase.nextAdhan)), color = Gold, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(22.dp))
                Text("الشروق  ${f.time(today.sunrise)}", color = Soft.copy(alpha = .65f), fontSize = 18.sp)
            }
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                    Text("الصلاة", Modifier.weight(1f), color = Soft.copy(alpha = .6f), fontSize = 16.sp)
                    Text("الأذان", Modifier.weight(1f), color = Soft.copy(alpha = .6f), fontSize = 16.sp)
                    Text("الإقامة", Modifier.weight(1f), color = Soft.copy(alpha = .6f), fontSize = 16.sp)
                }
                Prayer.entries.forEach { p ->
                    val active = p == phase.next && phase.nextAdhan.toLocalDate() == today.date
                    val fg = if (active) Bg else Soft
                    Row(Modifier.weight(1f).fillMaxWidth().background(if (active) Gold else CardBg, RoundedCornerShape(14.dp)).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(today.nameOf(p), Modifier.weight(1f), color = fg, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                        Text(f.time(today.adhanOf(p)), Modifier.weight(1f), color = fg, fontSize = 25.sp)
                        Text(if (today.isFriday && p == Prayer.DHUHR) "خطبة" else f.time(today.adhanOf(p).plusMinutes(cfg.iqamaOf(p).toLong())), Modifier.weight(1f), color = fg, fontSize = 23.sp)
                    }
                }
            }
        }
    }
}

@Composable
internal fun LightLayout(now: ZonedDateTime, today: DayTimes, phase: ScreenPhase.Normal, cfg: MosqueConfig, f: Formatters, zoneWarning: Boolean) {
    Column(Modifier.fillMaxSize().padding(28.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        DisplayHeader(now, cfg, f, zoneWarning)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            BigClock(now, f, 86)
            Column(Modifier.background(CardBg, RoundedCornerShape(20.dp)).padding(horizontal = 24.dp, vertical = 14.dp)) {
                Text("الأذان القادم • ${nextName(today, phase)}", color = Soft, fontSize = 22.sp)
                Text(f.remaining(Duration.between(now, phase.nextAdhan)), color = Gold, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            }
        }
        val cells: List<Prayer?> = listOf(Prayer.FAJR, null, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA)
        cells.chunked(3).forEach { row ->
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { p ->
                    val active = p != null && p == phase.next && phase.nextAdhan.toLocalDate() == today.date
                    val fg = if (active) Bg else Soft
                    Column(Modifier.weight(1f).fillMaxHeight().background(if (active) Gold else CardBg, RoundedCornerShape(18.dp))
                        .padding(horizontal = 18.dp, vertical = 8.dp), verticalArrangement = Arrangement.Center) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(p?.let { today.nameOf(it) } ?: "الشروق", color = fg, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                            Text(f.time(p?.let { today.adhanOf(it) } ?: today.sunrise), color = fg, fontSize = 29.sp)
                        }
                        if (p != null) Text(if (today.isFriday && p == Prayer.DHUHR) "الخطبة بعد الأذان" else "الإقامة  ${f.time(today.adhanOf(p).plusMinutes(cfg.iqamaOf(p).toLong()))}", color = fg.copy(alpha = .75f), fontSize = 17.sp)
                    }
                }
            }
        }
    }
}

/** Miniature structure preview; illustrative values are explicitly labelled. */
@Composable
internal fun StylePreview(style: DisplayStyle) {
    DisplayTheme(style) {
        Column(Modifier.fillMaxWidth().background(Bg, RoundedCornerShape(16.dp)).border(1.dp, Gold, RoundedCornerShape(16.dp)).padding(18.dp)) {
            Text("معاينة توزيع الواجهة — أوقات توضيحية", color = Gold, fontSize = 16.sp)
            when (style) {
                DisplayStyle.CLASSIC -> {
                    Text("١٢:٣٠", Modifier.align(Alignment.CenterHorizontally), color = Soft, fontSize = 40.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء").forEach {
                            Text(it, Modifier.weight(1f).background(CardBg).padding(6.dp), color = Soft, fontSize = 16.sp)
                        }
                    }
                }
                DisplayStyle.NIGHT -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("١٢:٣٠", Modifier.weight(1f), color = Gold, fontSize = 46.sp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        listOf("الفجر", "الظهر", "العصر", "المغرب", "العشاء").forEach {
                            Text("$it    ٥:٣٠    ٥:٥٠", Modifier.fillMaxWidth().background(CardBg).padding(horizontal = 8.dp), color = Soft, fontSize = 15.sp)
                        }
                    }
                }
                DisplayStyle.LIGHT -> {
                    Text("١٢:٣٠    •    الأذان القادم", color = Soft, fontSize = 28.sp)
                    listOf(listOf("الفجر", "الشروق", "الظهر"), listOf("العصر", "المغرب", "العشاء")).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                            row.forEach { Text(it, Modifier.weight(1f).background(CardBg).padding(8.dp), color = Soft, fontSize = 17.sp) }
                        }
                    }
                }
            }
        }
    }
}
