package com.msajed.tv.ui.phone

import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Text
import com.msajed.tv.data.DeviceClock
import com.msajed.tv.domain.Approach
import com.msajed.tv.domain.DayTimes
import com.msajed.tv.domain.MosqueConfig
import com.msajed.tv.domain.NextEvent
import com.msajed.tv.domain.PhaseEngine
import com.msajed.tv.domain.Prayer
import com.msajed.tv.domain.PrayerCalculator
import com.msajed.tv.domain.Reminders
import com.msajed.tv.ui.Alert
import com.msajed.tv.ui.Bg
import com.msajed.tv.ui.Cold
import com.msajed.tv.ui.Focus
import com.msajed.tv.ui.Formatters
import com.msajed.tv.ui.Gold
import com.msajed.tv.ui.Hot
import com.msajed.tv.ui.MosqueSeal
import com.msajed.tv.ui.Soft
import com.msajed.tv.ui.text
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime

/** How far ahead and back the days can be turned. */
private val DAYS = -30..365
private val rows = listOf(Prayer.FAJR, null, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA)

@Composable
internal fun PhoneTimes(
    now: ZonedDateTime, cfg: MosqueConfig, f: Formatters, checkClock: Boolean, onPlace: () -> Unit, onDisplay: () -> Unit,
) {
    val context = LocalContext.current
    val clock = remember { DeviceClock(context) }
    if (!PhaseEngine.isClockPlausible(now)) {
        PhonePage("تاريخ الجوال غير صحيح", onBack = null) { ClockButton("لا يمكن حساب المواقيت قبل ضبط التاريخ والوقت.") }
        return
    }
    val date = now.toLocalDate()
    val today = remember(date, cfg) { PrayerCalculator.compute(date, cfg) }
    val tomorrowFajr = remember(date, cfg) { PrayerCalculator.compute(date.plusDays(1), cfg).fajr }
    val event = NextEvent.at(now, today, tomorrowFajr, cfg)
    // Counted from today, so after midnight the page follows by itself.
    var dayOffset by rememberSaveable { mutableIntStateOf(0) }
    val shownDate = date.plusDays(dayOffset.toLong())
    val shown = remember(shownDate, cfg) { PrayerCalculator.compute(shownDate, cfg) }

    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        val wide = maxWidth >= 640.dp
        val top: @Composable () -> Unit = {
            Header(now, cfg, f, onPlace)
            if (checkClock && clock.disagreesWithNetwork()) PhoneCard { ClockButton("ساعة الجوال تخالف وقت الشبكة، فقد تكون المواقيت المعروضة غير صحيحة.") }
            if (!PhaseEngine.isDeviceZoneCorrect(now, ZoneId.systemDefault())) PhoneCard {
                PhoneNote("المواقيت والساعة هنا بتوقيت السعودية، وجوالك مضبوط على توقيت آخر.")
            }
            Countdown(now, today, event, f)
        }
        val rest: @Composable () -> Unit = {
            Timetable(shown, dayOffset, event.takeIf { dayOffset == 0 }, cfg, f) { dayOffset = it.coerceIn(DAYS) }
            val reminders = remember(now.minute, today, cfg) { Reminders.at(now, today, cfg).map { it.text(f) } }
            if (reminders.isNotEmpty()) PhoneCard { reminders.forEach { PhoneNote(it, color = Soft) } }
            PhoneButton("عرض شاشة المسجد", Modifier.fillMaxWidth(), primary = false, icon = Icon.SCREEN, onClick = onDisplay)
            PhoneNote("هي الشاشة التي تظهر على تلفزيون المسجد. قارن المواقيت بتقويم أم القرى قبل الاعتماد عليها.",
                Modifier.fillMaxWidth().padding(bottom = 8.dp))
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp)) {
            if (wide) Row(Modifier.widthIn(max = 1000.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) { top() }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(14.dp)) { rest() }
            } else Column(Modifier.widthIn(max = PAGE_WIDTH), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                top()
                rest()
            }
        }
    }
}

@Composable
private fun ClockButton(message: String) {
    val context = LocalContext.current
    PhoneNote(message, color = Soft)
    PhoneButton("ضبط التاريخ والوقت", primary = false) {
        try { context.startActivity(Intent(Settings.ACTION_DATE_SETTINGS)) } catch (_: ActivityNotFoundException) { }
    }
}

@Composable
private fun Header(now: ZonedDateTime, cfg: MosqueConfig, f: Formatters, onPlace: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        MosqueSeal(Modifier.size(52.dp))
        Column(Modifier.weight(1f)) {
            Row(
                Modifier.heightIn(min = TOUCH).clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button, onClickLabel = "تغيير المكان", onClick = onPlace)
                    .padding(end = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(cfg.cityName.ifEmpty { "موقعك" }, Modifier.weight(1f, fill = false), color = Gold, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                PhoneIcon(Icon.PLACE, Gold, 20.dp)
            }
            val date = now.toLocalDate()
            Text("${f.dayName(date)} ${f.hijri(date, cfg.hijriStyle)}", color = Soft, fontSize = 17.sp)
            Text(f.gregorian(date, cfg.gregorianStyle), color = Soft.copy(alpha = .75f), fontSize = 15.sp)
        }
    }
}

@Composable
private fun Countdown(now: ZonedDateTime, today: DayTimes, event: NextEvent, f: Formatters) {
    val name = today.nameOf(event.prayer)
    val left = Duration.between(now, event.at)
    val title: String
    val passed: Float
    val ink = when (event) {
        is NextEvent.Adhan -> {
            title = "أذان ${if (event.at.toLocalDate() == today.date) name else event.prayer.arabic} بعد"
            val approach = Approach.at(now, today, event.prayer, event.at)
            passed = approach.passed
            lerp(Cold, Hot, approach.heat)
        }
        is NextEvent.Iqama -> {
            title = if (today.isFriday && event.prayer == Prayer.DHUHR) "صلاة الجمعة بعد" else "إقامة صلاة $name بعد"
            passed = event.passed
            if (left.seconds < 90) Alert else Gold
        }
    }
    PhoneCard {
        Column(
            // Read as one sentence; a countdown read out every second would be of no use.
            Modifier.fillMaxWidth().padding(vertical = 6.dp).clearAndSetSemantics { contentDescription = "$title ${f.remaining(left)}" },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(title, color = Soft, fontSize = 19.sp)
            Text(f.countdown(left), color = if (event is NextEvent.Iqama && left.seconds < 90) Alert else Gold, fontSize = 56.sp, fontWeight = FontWeight.Bold)
            Text("الساعة ${f.timeOfDay(event.at.toLocalTime())}", color = Soft.copy(alpha = .85f), fontSize = 16.sp)
            Box(Modifier.padding(top = 12.dp).fillMaxWidth().height(8.dp).clip(CircleShape).background(Bg)) {
                Box(Modifier.fillMaxWidth(passed).fillMaxHeight().background(ink, CircleShape))
            }
        }
    }
}

@Composable
private fun Timetable(day: DayTimes, offset: Int, event: NextEvent?, cfg: MosqueConfig, f: Formatters, onDay: (Int) -> Unit) {
    PhoneCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            DayButton(Icon.BACK, "اليوم السابق") { onDay(offset - 1) }
            Column(
                Modifier.weight(1f).heightIn(min = TOUCH).clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = offset != 0, onClickLabel = "العودة إلى اليوم") { onDay(0) },
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
            ) {
                Text(when (offset) { 0 -> "مواقيت اليوم"; 1 -> "مواقيت الغد"; else -> f.dayMonth(day.date) }, color = Gold, fontSize = 18.sp,
                    fontWeight = FontWeight.Bold)
                if (offset != 0) Text("${f.hijri(day.date)} • المس للعودة إلى اليوم", color = Soft.copy(alpha = .8f), fontSize = 13.sp, textAlign = TextAlign.Center)
            }
            DayButton(Icon.FORWARD, "اليوم التالي") { onDay(offset + 1) }
        }
        TimeRow("الصلاة", "الأذان", "الإقامة", head = true)
        rows.forEach { p ->
            if (p == null) TimeRow("الشروق", f.time(day.sunrise), "")
            else TimeRow(day.nameOf(p), f.time(day.adhanOf(p)), f.time(cfg.iqamaAt(p, day)),
                marked = event?.prayer == p && event.at.toLocalDate() == day.date)
        }
    }
}

@Composable
private fun DayButton(icon: Icon, description: String, onClick: () -> Unit) {
    Box(
        Modifier.size(TOUCH).clip(CircleShape).clickable(role = Role.Button, onClick = onClick).semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) { PhoneIcon(icon, Gold, 20.dp) }
}

@Composable
private fun TimeRow(name: String, adhan: String, iqama: String, head: Boolean = false, marked: Boolean = false) {
    val ink = if (head) Soft.copy(alpha = .7f) else if (marked) Gold else Soft
    val size = if (head) 14.sp else 20.sp
    val weight = if (head) FontWeight.Normal else FontWeight.Bold
    Row(
        Modifier.fillMaxWidth().background(if (marked) Focus else Color.Transparent, RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = if (head) 0.dp else 4.dp)
            .then(if (head) Modifier.clearAndSetSemantics { } else Modifier.clearAndSetSemantics {
                contentDescription = "$name، ${if (iqama.isEmpty()) "" else "الأذان "}$adhan${if (iqama.isEmpty()) "" else "، الإقامة $iqama"}"
            }),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, Modifier.weight(1.2f), color = ink, fontSize = size, fontWeight = weight)
        Text(adhan, Modifier.weight(1f), color = ink, fontSize = size, fontWeight = weight, textAlign = TextAlign.Center)
        Text(iqama, Modifier.weight(1f), color = ink, fontSize = size, fontWeight = weight, textAlign = TextAlign.Center)
    }
}
