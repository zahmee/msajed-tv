package com.msajed.tv.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.tv.material3.LocalTextStyle
import androidx.tv.material3.Text
import com.msajed.tv.data.Content
import com.msajed.tv.data.ContentItem
import com.msajed.tv.domain.DayTimes
import com.msajed.tv.domain.MosqueConfig
import com.msajed.tv.domain.ScreenPhase
import kotlinx.coroutines.delay
import java.io.File
import java.time.Duration
import java.time.ZonedDateTime

/** The countdown to the iqama turns red, and the sound for the phones is heard. */
private val LAST_MOMENTS = Duration.ofSeconds(90)
private val PHONES_OFF = Duration.ofSeconds(60)

@Composable
fun MosqueScreen(
    now: ZonedDateTime,
    today: DayTimes,
    phase: ScreenPhase,
    cfg: MosqueConfig,
    f: Formatters,
    zoneWarning: Boolean = false,
    pictures: List<File> = emptyList(),
) {
    DisplayTheme(cfg.displayStyle) {
    Box(Modifier.fillMaxSize().background(Bg)) {
        AnimatedContent(
            targetState = phase,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "phase",
        ) { phase ->
            when (phase) {
                is ScreenPhase.Normal -> HomeLayout(now, today, phase, cfg, f, zoneWarning, pictures)
                is ScreenPhase.PreAdhan -> MessageLayout(
                    now, f,
                    title = "اقترب أذان صلاة ${today.nameOf(phase.prayer)}",
                    countdown = Duration.between(now, phase.adhanAt),
                    items = Content.preAdhan,
                )
                is ScreenPhase.Adhan -> AdhanLayout(today.nameOf(phase.prayer))
                is ScreenPhase.IqamaCountdown -> {
                    val left = Duration.between(now, phase.iqamaAt)
                    val lifecycle = LocalLifecycleOwner.current.lifecycle
                    if (cfg.phoneChime) LaunchedEffect(phase.iqamaAt) {
                        val wait = left.minus(PHONES_OFF).toMillis()
                        if (wait >= 0) { // otherwise the app was opened after that moment
                            delay(wait)
                            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) playChime() // not over another app
                        }
                    }
                    WithAnnouncements(now, today, cfg, f) {
                        MessageLayout(
                            now, f,
                            title = "الإقامة لصلاة ${today.nameOf(phase.prayer)} بعد",
                            countdown = left,
                            items = Content.betweenAdhanAndIqama,
                            countdownColor = if (left <= LAST_MOMENTS) Alert else Gold,
                        )
                    }
                }
                is ScreenPhase.Khutbah -> KhutbahLayout(now, f)
                is ScreenPhase.InPrayer -> InPrayerLayout(now, f)
                is ScreenPhase.AfterPrayer -> MessageLayout(
                    now, f,
                    title = "أذكار بعد الصلاة",
                    countdown = null,
                    items = Content.afterPrayer(phase.prayer),
                )
                is ScreenPhase.DayAdhkar -> MessageLayout(
                    now, f,
                    title = if (phase.morning) "أذكار الصباح" else "أذكار المساء",
                    countdown = null,
                    items = remember(phase.morning) { Content.dayAdhkar(phase.morning) },
                )
                is ScreenPhase.Rest -> RestLayout(now, today, phase, f)
            }
        }
    }
    }
}

@Composable
internal fun BigClock(now: ZonedDateTime, f: Formatters, size: Int) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(f.clock(now), color = Soft, fontSize = size.sp, fontWeight = FontWeight.Bold)
        Text(
            f.amPm(now), color = Soft.copy(alpha = .7f), fontSize = (size / 4).sp,
            modifier = Modifier.padding(start = 8.dp),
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
    countdownColor: Color = Gold,
) {
    var index by remember(items) { mutableIntStateOf(0) }
    LaunchedEffect(items) {
        while (items.size > 1) {
            delay(items[index].seconds * 1000L)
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
                Text(f.countdown(countdown), color = countdownColor, fontSize = 120.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (countdown.toHours() > 0) "ساعة : دقيقة : ثانية" else "دقيقة : ثانية",
                    color = Soft.copy(alpha = .5f), fontSize = 16.sp,
                )
            }
        }
        items.getOrNull(index)?.let { item ->
            AnimatedContent(targetState = item, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "item") { it ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    // A surah shown verse by verse gets smaller letters, not two screens.
                    val long = it.text.count { c -> c == '\n' } > 4
                    Text(it.text, color = Soft, fontSize = (if (long) 28 else 32).sp, textAlign = TextAlign.Center,
                        lineHeight = (if (long) 44 else 50).sp, style = LocalTextStyle.current.copy(lineBreak = LineBreak.Heading))
                    if (it.note.isNotBlank()) Text(it.note, color = Gold, fontSize = 24.sp, fontWeight = FontWeight.Bold)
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

/** Nobody is there. The clock moves every five minutes, so that it leaves no mark on the screen over the months. */
@Composable
private fun RestLayout(now: ZonedDateTime, today: DayTimes, phase: ScreenPhase.Rest, f: Formatters) {
    val place = (now.toEpochSecond() / 300 * 7 % 25).toInt()
    Box(
        Modifier.fillMaxSize().background(Color.Black).padding(32.dp),
        contentAlignment = BiasAlignment((place % 5 - 2) * .5f, (place / 5 - 2) * .5f),
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(f.clock(now), color = Color.White.copy(alpha = .4f), fontSize = 72.sp, fontWeight = FontWeight.Bold)
            Text("أذان ${today.nameOf(phase.next)} ${f.time(phase.nextAdhan)}", color = Color.White.copy(alpha = .35f), fontSize = 22.sp)
        }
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
