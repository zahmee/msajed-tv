package com.msajed.tv.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.msajed.tv.domain.*
import java.time.Duration
import java.time.ZonedDateTime

@Composable
internal fun DisplayHeader(now: ZonedDateTime, cfg: MosqueConfig, f: Formatters, zoneWarning: Boolean) {
    val date = now.toLocalDate()
    fun size(t: HeaderText, base: Int) = (base * cfg.textPercent(t) / 100f).sp
    val tight = 1.3.em // the font's own line height would take the clock's room at the larger sizes
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        MosqueSeal(Modifier.size(44.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(cfg.mosqueName, color = Gold, fontSize = size(HeaderText.MOSQUE, 28), lineHeight = tight, fontWeight = FontWeight.Bold,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            val subtitle = if (PrayerCalculator.isRamadan(date, cfg.hijri)) "رمضان مبارك" else cfg.cityName
            if (subtitle.isNotBlank()) Text(subtitle, color = Soft.copy(alpha = .8f),
                fontSize = size(HeaderText.CITY, 17), lineHeight = tight, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(20.dp))
        // The day belongs to both dates, so it stands beside them rather than inside one.
        Row(Modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
            Text(f.dayName(date), color = Gold, fontSize = size(HeaderText.DAY, 28), lineHeight = tight, fontWeight = FontWeight.Bold, maxLines = 1)
            Spacer(Modifier.padding(horizontal = 14.dp).width(1.dp).fillMaxHeight(.8f).background(Gold.copy(alpha = .5f)))
            Column {
                Text(f.hijri(date, cfg.hijriStyle), color = Soft, fontSize = size(HeaderText.HIJRI, 21), lineHeight = tight, maxLines = 1)
                Text(f.gregorian(date, cfg.gregorianStyle), color = Soft.copy(alpha = .75f),
                    fontSize = size(HeaderText.GREGORIAN, 16), lineHeight = tight, maxLines = 1)
            }
        }
    }
    if (zoneWarning) Text("تحقق من توقيت الجهاز — اضغط موافق لضبطه", color = Gold, fontSize = 17.sp)
}

internal fun nextName(today: DayTimes, phase: ScreenPhase.Normal) =
    if (phase.nextAdhan.toLocalDate() == today.date) today.nameOf(phase.next) else phase.next.arabic

@Composable
internal fun NightLayout(now: ZonedDateTime, today: DayTimes, phase: ScreenPhase.Normal, cfg: MosqueConfig, f: Formatters, zoneWarning: Boolean) {
    Column(Modifier.fillMaxSize().padding(28.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        DisplayHeader(now, cfg, f, zoneWarning)
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            BoxWithConstraints(Modifier.weight(1.1f).fillMaxHeight().background(CardBg, RoundedCornerShape(24.dp)).padding(20.dp), Alignment.Center) {
                // A larger header leaves the card less height: the clock gives way, not the sunrise line.
                val clock = (100 - (345 - maxHeight.value) / 1.5f).toInt().coerceIn(60, 100)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("الوقت الآن", color = Gold, fontSize = 20.sp)
                    BigClock(now, f, clock)
                    Spacer(Modifier.height(8.dp))
                    Text("متبقي على أذان ${nextName(today, phase)}", color = Soft, fontSize = 23.sp)
                    Text(f.remaining(Duration.between(now, phase.nextAdhan)), color = Gold, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("الشروق  ${f.time(today.sunrise)}", color = Soft.copy(alpha = .65f), fontSize = 18.sp)
                }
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
                        Text(iqamaText(p, today, cfg, f), Modifier.weight(1f), color = fg, fontSize = 23.sp)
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
                        if (p != null) Text(if (today.isFriday && p == Prayer.DHUHR) "الخطبة بعد الأذان" else "الإقامة  ${iqamaText(p, today, cfg, f)}", color = fg.copy(alpha = .75f), fontSize = 17.sp)
                    }
                }
            }
        }
    }
}
