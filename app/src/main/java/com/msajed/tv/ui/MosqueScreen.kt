package com.msajed.tv.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.msajed.tv.data.Content
import com.msajed.tv.data.ContentItem
import com.msajed.tv.domain.DayTimes
import com.msajed.tv.domain.MosqueConfig
import com.msajed.tv.domain.Prayer
import com.msajed.tv.domain.PrayerCalculator
import com.msajed.tv.domain.ScreenPhase
import com.msajed.tv.domain.DisplayStyle
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.ZonedDateTime

@Composable
fun MosqueScreen(
    now: ZonedDateTime,
    today: DayTimes,
    phase: ScreenPhase,
    cfg: MosqueConfig,
    f: Formatters,
    zoneWarning: Boolean = false,
) {
    DisplayTheme(cfg.displayStyle) {
    Box(Modifier.fillMaxSize().background(Bg)) {
        AnimatedContent(
            targetState = phase,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "phase",
        ) { phase ->
            when (phase) {
                is ScreenPhase.Normal -> when (cfg.displayStyle) {
                    DisplayStyle.CLASSIC -> NormalLayout(now, today, phase, cfg, f, zoneWarning)
                    DisplayStyle.NIGHT -> NightLayout(now, today, phase, cfg, f, zoneWarning)
                    DisplayStyle.LIGHT -> LightLayout(now, today, phase, cfg, f, zoneWarning)
                }
                is ScreenPhase.PreAdhan -> MessageLayout(
                    now, f,
                    title = "اقترب أذان صلاة ${today.nameOf(phase.prayer)}",
                    countdown = Duration.between(now, phase.adhanAt),
                    items = Content.preAdhan,
                )
                is ScreenPhase.Adhan -> AdhanLayout(today.nameOf(phase.prayer))
                is ScreenPhase.IqamaCountdown -> MessageLayout(
                    now, f,
                    title = "الإقامة لصلاة ${today.nameOf(phase.prayer)} بعد",
                    countdown = Duration.between(now, phase.iqamaAt),
                    items = Content.betweenAdhanAndIqama,
                )
                is ScreenPhase.Khutbah -> KhutbahLayout(now, f)
                is ScreenPhase.InPrayer -> InPrayerLayout(now, f)
                is ScreenPhase.AfterPrayer -> MessageLayout(
                    now, f,
                    title = "أذكار بعد الصلاة",
                    countdown = null,
                    items = Content.afterPrayer,
                )
            }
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
    zoneWarning: Boolean,
) {
    val date = now.toLocalDate()
    // After Isha the "next" prayer is tomorrow's Fajr; Friday naming follows the next adhan's day.
    val nextName = if (phase.nextAdhan.toLocalDate() == today.date) today.nameOf(phase.next)
    else phase.next.arabic

    Column(
        Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column(Modifier.weight(1f)) {
                Text(cfg.mosqueName, color = Gold, fontSize = 26.sp, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (PrayerCalculator.isRamadan(date, cfg.hijriOffsetDays)) {
                    Text("رمضان مبارك", color = Soft.copy(alpha = .8f), fontSize = 16.sp)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(f.hijri(date), color = Soft, fontSize = 20.sp)
                Text(f.gregorian(date), color = Soft.copy(alpha = .7f), fontSize = 15.sp)
            }
        }
        if (zoneWarning) {
            Text(
                "تنبيه: المنطقة الزمنية في الجهاز ليست توقيت السعودية — اضغط موافق لضبطها",
                color = Gold, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        Spacer(Modifier.weight(1f))
        BigClock(now, f, size = 110)
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("متبقي على أذان $nextName  ", color = Soft, fontSize = 24.sp)
            Text(
                f.remaining(Duration.between(now, phase.nextAdhan)),
                color = Gold, fontSize = 30.sp, fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.weight(1f))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (p in Prayer.entries) {
                val adhan = today.adhanOf(p)
                val jumuah = today.isFriday && p == Prayer.DHUHR
                PrayerCard(
                    name = today.nameOf(p),
                    adhan = f.time(adhan),
                    sub = if (jumuah) "الخطبة بعد الأذان"
                    else "الإقامة ${f.time(adhan.plusMinutes(cfg.iqamaOf(p).toLong()))}",
                    highlighted = p == phase.next && phase.nextAdhan.toLocalDate() == today.date,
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
    sub: String?,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier
            .background(if (highlighted) Gold else CardBg, shape)
            .border(2.dp, Gold.copy(alpha = .5f), shape)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val c = if (highlighted) Bg else Soft
        Text(name, color = c, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(adhan, color = c, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text(sub ?: " ", color = c.copy(alpha = .75f), fontSize = 13.sp)
    }
}

@Composable
internal fun BigClock(now: ZonedDateTime, f: Formatters, size: Int) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(f.clock(now), color = Soft, fontSize = size.sp, fontWeight = FontWeight.Bold)
        Text(
            f.amPm(now), color = Soft.copy(alpha = .7f), fontSize = (size / 4).sp,
            modifier = Modifier.padding(start = 12.dp, bottom = (size / 5).dp),
        )
    }
}

@Composable
private fun MessageLayout(
    now: ZonedDateTime,
    f: Formatters,
    title: String,
    countdown: Duration?,
    items: List<ContentItem>,
) {
    var index by remember(items) { mutableIntStateOf(0) }
    LaunchedEffect(items) {
        while (items.size > 1) {
            delay(15_000)
            index = (index + 1) % items.size
        }
    }
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        Text(title, color = Soft, fontSize = 36.sp)
        if (countdown != null) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(f.countdown(countdown), color = Gold, fontSize = 120.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (countdown.toHours() > 0) "ساعة : دقيقة : ثانية" else "دقيقة : ثانية",
                    color = Soft.copy(alpha = .5f), fontSize = 16.sp,
                )
            }
        }
        items.getOrNull(index)?.let { item ->
            AnimatedContent(targetState = item, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "item") { it ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(it.text, color = Soft, fontSize = 32.sp, textAlign = TextAlign.Center, lineHeight = 50.sp)
                    if (it.source.isNotBlank()) {
                        Text(it.source, color = Soft.copy(alpha = .6f), fontSize = 16.sp)
                    }
                }
            }
        }
        Text(f.clock(now), color = Soft.copy(alpha = .6f), fontSize = 17.sp)
    }
}

@Composable
private fun AdhanLayout(prayerName: String) {
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("حان الآن موعد أذان", color = Soft, fontSize = 44.sp)
        Text("صلاة $prayerName", color = Gold, fontSize = 96.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun KhutbahLayout(now: ZonedDateTime, f: Formatters) {
    Column(
        Modifier.fillMaxSize().background(Color.Black).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        Text("خطبة الجمعة", color = Color(0xFFD4AF37), fontSize = 64.sp, fontWeight = FontWeight.Bold)
        Text(Content.khutbah.text, color = Color.White.copy(alpha = .8f), fontSize = 42.sp)
        Text(Content.khutbah.source, color = Color.White.copy(alpha = .5f), fontSize = 18.sp, textAlign = TextAlign.Center)
        Text(f.clock(now), color = Color.White.copy(alpha = .4f), fontSize = 28.sp)
    }
}

@Composable
private fun InPrayerLayout(now: ZonedDateTime, f: Formatters) {
    // Dimmed, nothing but the clock — avoids distracting worshippers.
    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        Text(f.clock(now), color = Color.White.copy(alpha = .55f), fontSize = 190.sp, fontWeight = FontWeight.Bold)
    }
}

/** Shown when the device clock is clearly wrong (power cut without RTC and no network). */
@Composable
fun ClockInvalidScreen() {
    Column(
        Modifier.fillMaxSize().background(Bg).padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("وقت الجهاز غير صحيح", color = Gold, fontSize = 50.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(24.dp))
        Text(
            "لن تُعرض أوقات الصلاة حتى يُضبط التاريخ والوقت.\nاضغط زر موافق في الريموت لفتح إعدادات الوقت.",
            color = Soft, fontSize = 24.sp, textAlign = TextAlign.Center, lineHeight = 38.sp,
        )
        Spacer(Modifier.height(24.dp))
        Text("القائمة أو الضغط المطوّل على موافق: إعدادات المسجد", color = Soft.copy(alpha = .6f), fontSize = 17.sp)
    }
}
