package com.msajed.tv.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.msajed.tv.data.Content
import com.msajed.tv.data.ContentItem
import com.msajed.tv.domain.DayTimes
import com.msajed.tv.domain.MosqueConfig
import com.msajed.tv.domain.Prayer
import com.msajed.tv.domain.ScreenPhase
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.ZonedDateTime

private val Bg = Color(0xFF061A14)
private val Gold = Color(0xFFD4AF37)
private val Soft = Color(0xFFE8E2D0)
private val CardBg = Color(0xFF0B2E23)

@Composable
fun MosqueScreen(
    now: ZonedDateTime,
    today: DayTimes,
    phase: ScreenPhase,
    cfg: MosqueConfig,
    f: Formatters,
) {
    Box(Modifier.fillMaxSize().background(Bg)) {
        AnimatedContent(targetState = phase::class, label = "phase") { _ ->
            when (phase) {
                is ScreenPhase.Normal -> NormalLayout(now, today, phase, cfg, f)
                is ScreenPhase.PreAdhan -> MessageLayout(
                    now, f,
                    title = "اقترب أذان صلاة ${phase.prayer.arabic}",
                    countdown = Duration.between(now, phase.adhanAt),
                    items = Content.preAdhan,
                )
                is ScreenPhase.Adhan -> AdhanLayout(phase.prayer)
                is ScreenPhase.IqamaCountdown -> MessageLayout(
                    now, f,
                    title = "الإقامة لصلاة ${phase.prayer.arabic} بعد",
                    countdown = Duration.between(now, phase.iqamaAt),
                    items = Content.betweenAdhanAndIqama,
                )
                is ScreenPhase.InPrayer -> InPrayerLayout(now, f)
            }
        }
    }
}

@Composable
private fun NormalLayout(
    now: ZonedDateTime,
    today: DayTimes,
    phase: ScreenPhase.Normal,
    cfg: MosqueConfig,
    f: Formatters,
) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 48.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(cfg.mosqueName, color = Gold, fontSize = 34.sp, fontWeight = FontWeight.Bold)
            Column(horizontalAlignment = Alignment.End) {
                Text(f.hijri(now.toLocalDate()), color = Soft, fontSize = 26.sp)
                Text(f.gregorian(now.toLocalDate()), color = Soft.copy(alpha = .7f), fontSize = 20.sp)
            }
        }

        Spacer(Modifier.weight(1f))
        BigClock(now, f, size = 150)
        Spacer(Modifier.height(12.dp))
        Text(
            "متبقي على أذان ${phase.next.arabic}  ${f.countdown(Duration.between(now, phase.nextAdhan))}",
            color = Gold, fontSize = 40.sp,
        )
        Spacer(Modifier.weight(1f))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            for (p in Prayer.entries) {
                val adhan = today.adhanOf(p)
                PrayerCard(
                    name = p.arabic,
                    adhan = f.time(adhan),
                    iqama = f.time(adhan.plusMinutes((cfg.iqamaMinutes[p] ?: 20).toLong())),
                    highlighted = p == phase.next,
                    modifier = Modifier.weight(1f),
                )
                if (p == Prayer.FAJR) {
                    PrayerCard("الشروق", f.time(today.sunrise), null, false, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PrayerCard(
    name: String,
    adhan: String,
    iqama: String?,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier
            .background(if (highlighted) Gold else CardBg, shape)
            .border(2.dp, Gold.copy(alpha = .5f), shape)
            .padding(vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val c = if (highlighted) Bg else Soft
        Text(name, color = c, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        Text(adhan, color = c, fontSize = 40.sp, fontWeight = FontWeight.Bold)
        Text(iqama?.let { "الإقامة $it" } ?: " ", color = c.copy(alpha = .75f), fontSize = 20.sp)
    }
}

@Composable
private fun BigClock(now: ZonedDateTime, f: Formatters, size: Int) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(f.clock(now), color = Soft, fontSize = size.sp, fontWeight = FontWeight.Bold)
        Column(Modifier.padding(start = 12.dp, bottom = (size / 6).dp)) {
            Text(f.seconds(now), color = Gold, fontSize = (size / 3).sp)
            Text(f.amPm(now), color = Soft.copy(alpha = .7f), fontSize = (size / 5).sp)
        }
    }
}

@Composable
private fun MessageLayout(
    now: ZonedDateTime,
    f: Formatters,
    title: String,
    countdown: Duration,
    items: List<ContentItem>,
) {
    var index by remember { mutableIntStateOf(0) }
    LaunchedEffect(items) {
        while (items.isNotEmpty()) {
            delay(15_000)
            index = (index + 1) % items.size
        }
    }
    Column(
        Modifier.fillMaxSize().padding(48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        Text(title, color = Soft, fontSize = 48.sp)
        Text(f.countdown(countdown), color = Gold, fontSize = 160.sp, fontWeight = FontWeight.Bold)
        items.getOrNull(index)?.let { item ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(item.text, color = Soft, fontSize = 44.sp, textAlign = TextAlign.Center)
                if (item.source.isNotBlank()) {
                    Text(item.source, color = Soft.copy(alpha = .6f), fontSize = 22.sp)
                }
            }
        }
        Text(f.clock(now), color = Soft.copy(alpha = .6f), fontSize = 36.sp)
    }
}

@Composable
private fun AdhanLayout(prayer: Prayer) {
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("حان الآن موعد أذان", color = Soft, fontSize = 64.sp)
        Text("صلاة ${prayer.arabic}", color = Gold, fontSize = 140.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun InPrayerLayout(now: ZonedDateTime, f: Formatters) {
    // Dimmed, nothing but the clock — avoids distracting worshippers.
    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        Text(f.clock(now), color = Soft.copy(alpha = .55f), fontSize = 260.sp, fontWeight = FontWeight.Bold)
    }
}
