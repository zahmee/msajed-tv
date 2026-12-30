package com.msajed.tv.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.msajed.tv.R
import com.msajed.tv.domain.*
import java.io.File
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime

private val dayColumns = listOf(Prayer.FAJR, null, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA)

@Composable
internal fun HomeLayout(
    now: ZonedDateTime, today: DayTimes, phase: ScreenPhase.Normal,
    cfg: MosqueConfig, f: Formatters, zoneWarning: Boolean, pictures: List<File> = emptyList(),
) {
    val approach = if (cfg.approachBar) Approach.at(now, today, phase.next, phase.nextAdhan) else null
    WithBars(now, today, cfg, f, approach) {
    WithSlides(now, today, phase, cfg, f, pictures) {
    Box(Modifier.fillMaxSize().homeBackdrop(cfg.displayStyle, Bg, Gold).drift()) {
        when (cfg.displayStyle) {
            DisplayStyle.NIGHT -> NightLayout(now, today, phase, cfg, f, zoneWarning)
            DisplayStyle.LIGHT -> LightLayout(now, today, phase, cfg, f, zoneWarning)
            else -> Column(Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = 20.dp)) {
                DisplayHeader(now, cfg, f, zoneWarning)
                Spacer(Modifier.height(8.dp))
                Rule()
                Spacer(Modifier.height(10.dp))
                val name = nextName(today, phase)
                val timeUntilAdhan = Duration.between(now, phase.nextAdhan)
                when (cfg.displayStyle) {
                    DisplayStyle.CLASSIC -> {
                        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            // Larger header texts leave less height here: the clock gives way, not the line below it.
                            val clock = (84 - (240 - maxHeight.value).coerceAtLeast(0f) / 1.5f).toInt()
                            Column(Modifier.fillMaxHeight().fillMaxWidth(.53f)
                                .archPanel(CardBg, Gold.copy(alpha = .6f)).padding(top = 18.dp),
                                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                                BigClock(now, f, clock)
                                Text("متبقي على أذان $name", color = Soft, fontSize = 18.sp)
                                Text(f.remaining(timeUntilAdhan), color = Gold, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        PrayerArcade(today, phase, cfg, f, arches = false, modifier = Modifier.height(126.dp))
                    }
                    DisplayStyle.RIWAQ -> {
                        Row(Modifier.fillMaxWidth().weight(1f).padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("الوقت الآن", color = Gold, fontSize = 18.sp)
                                BigClock(now, f, 80)
                            }
                            Shamsa(Modifier.size(102.dp))
                            Column(horizontalAlignment = Alignment.End) {
                                Text("الأذان القادم", color = Gold, fontSize = 18.sp)
                                Text("$name   ⁦${f.time(phase.nextAdhan)}⁩", color = Soft,
                                    fontSize = 35.sp, fontWeight = FontWeight.Bold)
                                Text("بعد ${f.remaining(timeUntilAdhan, after = true)}", color = Soft, fontSize = 21.sp)
                            }
                        }
                        PrayerArcade(today, phase, cfg, f, arches = true, modifier = Modifier.weight(1.05f))
                        Spacer(Modifier.height(7.dp))
                        Spacer(Modifier.fillMaxWidth().height(18.dp).tileBand(Gold.copy(alpha = .65f), CardBg, 19))
                    }
                    DisplayStyle.RIWAQ_CRESCENT, DisplayStyle.RIWAQ_MINARET, DisplayStyle.RIWAQ_LANTERN -> {
                        val ornament = when (cfg.displayStyle) {
                            DisplayStyle.RIWAQ_CRESCENT -> R.drawable.riwaq_crescent
                            DisplayStyle.RIWAQ_MINARET -> R.drawable.riwaq_minaret
                            DisplayStyle.RIWAQ_LANTERN -> R.drawable.riwaq_lantern
                        }
                        NightRiwaq(now, phase, name, f, ornament, Modifier.weight(1f))
                        PrayerArcade(today, phase, cfg, f, arches = true, modifier = Modifier.weight(1.05f))
                        Spacer(Modifier.height(7.dp))
                        Spacer(Modifier.fillMaxWidth().height(18.dp).tileBand(Gold.copy(alpha = .45f), Bg, 20))
                    }
                    DisplayStyle.ZELLIJ -> {
                        Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                            Column(Modifier.weight(.92f).fillMaxHeight().background(CardBg)
                                .border(1.dp, Gold.copy(alpha = .55f)),
                                horizontalAlignment = Alignment.CenterHorizontally) {
                                Spacer(Modifier.fillMaxWidth().height(31.dp).tileBand(Gold, CardBg))
                                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center) {
                                    Text("الوقت الآن", color = Soft, fontSize = 18.sp)
                                    BigClock(now, f, 80)
                                    Spacer(Modifier.width(58.dp).height(1.dp).background(Gold))
                                    Spacer(Modifier.height(10.dp))
                                    Text("متبقي على أذان $name", color = Soft, fontSize = 19.sp)
                                    Text(f.remaining(timeUntilAdhan), color = Gold, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.fillMaxWidth().height(31.dp).tileBand(Gold, CardBg))
                            }
                            Ledger(today, phase, cfg, f, Modifier.weight(1.2f))
                        }
                    }
                }
            }
        }
    }
    }
    }
}

@Composable
private fun NightRiwaq(
    now: ZonedDateTime, phase: ScreenPhase.Normal, name: String,
    f: Formatters, ornament: Int, modifier: Modifier,
) {
    // Equal side columns keep the central motif still as the clock and countdown change width.
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("الوقت الآن", color = Gold, fontSize = 20.sp)
            BigClock(now, f, 84)
        }
        Image(
            painter = painterResource(ornament), contentDescription = null,
            colorFilter = ColorFilter.tint(Gold),
            modifier = Modifier.width(232.dp).fillMaxHeight(.90f),
        )
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("الأذان القادم", color = Gold, fontSize = 20.sp)
            Text("$name   \u2066${f.time(phase.nextAdhan)}\u2069", color = Soft,
                fontSize = 38.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            val remaining = f.remaining(Duration.between(now, phase.nextAdhan), after = true)
            Text("بعد $remaining", color = Gold, fontSize = 22.sp, maxLines = 1)
        }
    }
}

@Composable
private fun Rule() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Spacer(Modifier.weight(1f).height(1.dp).background(Gold.copy(alpha = .48f)))
        MosqueSeal(Modifier.size(14.dp))
        Spacer(Modifier.weight(1f).height(1.dp).background(Gold.copy(alpha = .48f)))
    }
}

internal fun iqamaText(p: Prayer, today: DayTimes, cfg: MosqueConfig, f: Formatters): String =
    if (today.isFriday && p == Prayer.DHUHR) "خطبة"
    else f.time(cfg.iqamaAt(p, today))

@Composable
private fun PrayerArcade(today: DayTimes, phase: ScreenPhase.Normal, cfg: MosqueConfig,
                         f: Formatters, arches: Boolean, modifier: Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (arches) 6.dp else 4.dp)) {
        for (p in dayColumns) {
            val active = p == phase.next && today.date == phase.nextAdhan.toLocalDate()
            val fill = if (active) Gold else CardBg
            val fg = if (active) Bg else Soft
            val base = Modifier.weight(1f).fillMaxHeight()
            val panel = if (arches) base.archPanel(fill, Gold.copy(alpha = .68f))
                else base.background(fill).border(1.dp, Gold.copy(alpha = .32f))
            Column(panel.padding(top = if (arches) 16.dp else 0.dp),
                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(p?.let(today::nameOf) ?: "الشروق", color = fg, fontSize = 19.sp, fontWeight = FontWeight.Medium)
                Text(f.time(p?.let(today::adhanOf) ?: today.sunrise), color = fg, fontSize = 31.sp,
                    fontWeight = FontWeight.Bold, maxLines = 1)
                val sub = when {
                    p == null -> " "
                    today.isFriday && p == Prayer.DHUHR -> "الخطبة بعد الأذان"
                    else -> "الإقامة  ${iqamaText(p, today, cfg, f)}"
                }
                Text(sub, color = fg.copy(alpha = .88f), fontSize = 15.sp, maxLines = 1)
            }
        }
    }
}

@Composable
private fun Ledger(today: DayTimes, phase: ScreenPhase.Normal, cfg: MosqueConfig, f: Formatters, modifier: Modifier) {
    Column(modifier.fillMaxHeight()) {
        LedgerLine("الصلاة", "الأذان", "الإقامة", Gold, Modifier.fillMaxWidth().height(34.dp), 16)
        for (p in dayColumns) {
            val active = p == phase.next && today.date == phase.nextAdhan.toLocalDate()
            LedgerLine(p?.let(today::nameOf) ?: "الشروق", f.time(p?.let(today::adhanOf) ?: today.sunrise),
                p?.let { iqamaText(it, today, cfg, f) } ?: "—", if (active) Bg else Soft,
                Modifier.weight(1f).fillMaxWidth().background(if (active) Gold else Bg), 23)
            Spacer(Modifier.fillMaxWidth().height(1.dp).background(Gold.copy(alpha = .32f)))
        }
    }
}

@Composable
private fun LedgerLine(title: String, time: String, iqama: String, color: Color, modifier: Modifier, size: Int) {
    Row(modifier.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1.1f), color = color, fontSize = size.sp, fontWeight = FontWeight.Medium)
        Text(time, Modifier.weight(1f), color = color, fontSize = size.sp, textAlign = TextAlign.Center)
        Text(iqama, Modifier.weight(1f), color = color, fontSize = size.sp, textAlign = TextAlign.Center)
    }
}

/** The actual layout with the settings being edited, at a sample time. */
@Composable
internal fun StylePreview(config: MosqueConfig, modifier: Modifier) {
    val cfg = remember(config) { config.copy(announcements = config.announcements.filter { !it.fullScreen }) }
    val day = remember(cfg) { PrayerCalculator.compute(LocalDate.of(2026, 11, 2), cfg) }
    val now = day.date.atTime(10, 30).atZone(cfg.zoneId)
    val f = remember(cfg) { Formatters(cfg.useArabicDigits, cfg.hijri) }
    DisplayTheme(cfg.displayStyle) {
        Scaled(960, 540, modifier) { HomeLayout(now, day, ScreenPhase.Normal(Prayer.DHUHR, day.dhuhr), cfg, f, false) }
    }
}

/** The top of the display as it will look, while its dates and text sizes are being chosen. */
@Composable
internal fun HeaderPreview(cfg: MosqueConfig, today: LocalDate) {
    val f = remember(cfg) { Formatters(cfg.useArabicDigits, cfg.hijri) }
    Scaled(912, 104, Modifier.fillMaxWidth().border(1.dp, Gold.copy(alpha = .4f))) {
        Box(Modifier.fillMaxSize().background(Bg).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
            DisplayHeader(today.atTime(12, 0).atZone(cfg.zoneId), cfg, f, zoneWarning = false)
        }
    }
}

/** Lays [content] out at its real size on the TV, in dp, and scales the picture down to the width given. */
@Composable
private fun Scaled(width: Int, height: Int, modifier: Modifier, content: @Composable () -> Unit) {
    Layout(content = content, modifier = modifier.aspectRatio(width.toFloat() / height)
        .clipToBounds().clearAndSetSemantics {}) { children, constraints ->
        val w = width.dp.roundToPx()
        val h = height.dp.roundToPx()
        val tv = children.single().measure(Constraints.fixed(w, h))
        layout(constraints.maxWidth, constraints.maxHeight) {
            tv.placeWithLayer(0, 0) {
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = constraints.maxWidth.toFloat() / w
                scaleY = constraints.maxHeight.toFloat() / h
            }
        }
    }
}
